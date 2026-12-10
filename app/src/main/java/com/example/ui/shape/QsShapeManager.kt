package com.example.ui.shape

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.drawable.Drawable
import android.net.Uri
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.graphics.PathParser
import com.example.R
import com.example.data.PanelPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.roundToInt

data class QsShapeItem(
    val id: String,
    val label: String,
    val description: String,
    val pathData: String,
    val viewportWidth: Float = 100f,
    val viewportHeight: Float = 100f,
    @DrawableRes val drawableRes: Int? = null,
    val isCustom: Boolean = false,
    val rawXml: String? = null
)

/**
 * Compose Shape implementation backed by Android Vector Path data.
 * Scales dynamically to any component dimensions.
 */
class VectorPathShape(
    val pathData: String,
    val viewportWidth: Float = 100f,
    val viewportHeight: Float = 100f
) : Shape {
    private val basePath: android.graphics.Path by lazy {
        try {
            PathParser.createPathFromPathData(pathData)
        } catch (_: Exception) {
            android.graphics.Path()
        }
    }

    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        if (size.width <= 0f || size.height <= 0f || basePath.isEmpty) {
            return Outline.Rectangle(androidx.compose.ui.geometry.Rect(0f, 0f, size.width.coerceAtLeast(0f), size.height.coerceAtLeast(0f)))
        }
        return try {
            val safeVpW = viewportWidth.takeIf { it.isFinite() && it > 0f } ?: 100f
            val safeVpH = viewportHeight.takeIf { it.isFinite() && it > 0f } ?: 100f
            val outPath = android.graphics.Path()
            val matrix = Matrix().apply {
                setScale(size.width / safeVpW, size.height / safeVpH)
            }
            basePath.transform(matrix, outPath)
            Outline.Generic(outPath.asComposePath())
        } catch (_: Throwable) {
            Outline.Rectangle(androidx.compose.ui.geometry.Rect(0f, 0f, size.width, size.height))
        }
    }
}

/**
 * Drawable implementation backed by Android Vector Path data for traditional Views (like QsTileViewHelper).
 */
class QsPathDrawable(
    private val pathData: String,
    private val viewportWidth: Float = 100f,
    private val viewportHeight: Float = 100f,
    color: Int = Color.WHITE
) : Drawable() {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        style = Paint.Style.FILL
    }
    private val basePath: android.graphics.Path by lazy {
        try {
            PathParser.createPathFromPathData(pathData)
        } catch (_: Exception) {
            android.graphics.Path()
        }
    }
    private val scaledPath = android.graphics.Path()
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
    }
    private val topBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val topRimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    var strokeWidth: Float = 0f
        set(value) {
            field = value
            invalidateSelf()
        }

    var strokeColor: Int = Color.TRANSPARENT
        set(value) {
            field = value
            invalidateSelf()
        }

    var enableTopRim: Boolean = false
        set(value) {
            if (field != value) {
                field = value
                invalidateSelf()
            }
        }

    var topRimStrokeWidthPx: Float = 2f
        set(value) {
            if (field != value) {
                field = value
                invalidateSelf()
            }
        }

    var topRimAlpha: Float = 0.20f
        set(value) {
            val clamped = value.coerceIn(0.05f, 0.30f)
            if (field != clamped) {
                field = clamped
                if (bounds.height() > 0) updateTopRimShaders(bounds)
                invalidateSelf()
            }
        }

    fun setColor(color: Int) {
        if (paint.color != color) {
            paint.color = color
            if (bounds.height() > 0) updateTopRimShaders(bounds)
            invalidateSelf()
        }
    }

    var gradientColors: IntArray? = null
        set(value) {
            field = value
            if (bounds.height() > 0) updateTopRimShaders(bounds)
            invalidateSelf()
        }

    private fun updateTopRimShaders(bounds: Rect) {
        if (bounds.height() <= 0) {
            topBgPaint.shader = null
            topRimPaint.shader = null
            return
        }
        val refColor = if (Color.alpha(paint.color) == 0) {
            paint.color
        } else {
            gradientColors?.firstOrNull() ?: paint.color
        }
        val alpha = Color.alpha(refColor)
        val lum = if (alpha >= 64) {
            0.2126f * (Color.red(refColor) / 255f) +
                0.7152f * (Color.green(refColor) / 255f) +
                0.0722f * (Color.blue(refColor) / 255f)
        } else {
            0f
        }
        val effectiveRimAlpha = topRimAlpha.coerceIn(0.05f, 0.30f)
        val scale = effectiveRimAlpha / 0.20f
        val (bgTopColor, bgBottomColor, rimTopAlpha) = when {
            lum > 0.85f -> Triple(
                Color.argb((13f * scale).roundToInt().coerceIn(0, 255), 0, 0, 0),
                Color.argb((36f * scale).roundToInt().coerceIn(0, 255), 0, 0, 0),
                (166f * scale).roundToInt().coerceIn(0, 255)
            )
            lum > 0.30f -> Triple(
                Color.argb((46f * scale).roundToInt().coerceIn(0, 255), 255, 255, 255),
                Color.argb((38f * scale).roundToInt().coerceIn(0, 255), 0, 0, 0),
                (133f * scale).roundToInt().coerceIn(0, 255)
            )
            else -> Triple(
                Color.argb((26f * scale).roundToInt().coerceIn(0, 255), 255, 255, 255),
                Color.argb(0, 255, 255, 255),
                (effectiveRimAlpha * 255f).roundToInt().coerceIn(0, 255)
            )
        }
        topBgPaint.shader = android.graphics.LinearGradient(
            bounds.left.toFloat(),
            bounds.top.toFloat(),
            bounds.left.toFloat(),
            bounds.bottom.toFloat(),
            bgTopColor,
            bgBottomColor,
            android.graphics.Shader.TileMode.CLAMP
        )
        topRimPaint.shader = android.graphics.LinearGradient(
            bounds.left.toFloat(),
            bounds.top.toFloat(),
            bounds.left.toFloat(),
            bounds.bottom.toFloat(),
            Color.argb(rimTopAlpha, 255, 255, 255),
            Color.argb(0, 255, 255, 255),
            android.graphics.Shader.TileMode.CLAMP
        )
    }

    override fun onBoundsChange(bounds: Rect) {
        super.onBoundsChange(bounds)
        if (bounds.width() > 0 && bounds.height() > 0 && !basePath.isEmpty) {
            scaledPath.reset()
            val safeVpW = viewportWidth.takeIf { it.isFinite() && it > 0f } ?: 100f
            val safeVpH = viewportHeight.takeIf { it.isFinite() && it > 0f } ?: 100f
            val matrix = Matrix()
            matrix.setScale(bounds.width().toFloat() / safeVpW, bounds.height().toFloat() / safeVpH)
            basePath.transform(matrix, scaledPath)
            scaledPath.offset(bounds.left.toFloat(), bounds.top.toFloat())

            val colors = gradientColors
            if (colors != null && colors.size >= 2) {
                paint.shader = android.graphics.LinearGradient(
                    bounds.left.toFloat(),
                    bounds.top.toFloat(),
                    bounds.right.toFloat(),
                    bounds.bottom.toFloat(),
                    colors,
                    null,
                    android.graphics.Shader.TileMode.CLAMP
                )
            } else {
                paint.shader = null
            }
            updateTopRimShaders(bounds)
        }
    }

    override fun draw(canvas: Canvas) {
        if (Color.alpha(paint.color) > 0) {
            canvas.drawPath(scaledPath, paint)
        }
        if (enableTopRim && !scaledPath.isEmpty && bounds.height() > 0) {
            if (topBgPaint.shader == null) updateTopRimShaders(bounds)
            canvas.drawPath(scaledPath, topBgPaint)
        }
        if (strokeWidth > 0f && strokeColor != Color.TRANSPARENT) {
            canvas.save()
            canvas.clipPath(scaledPath)
            strokePaint.strokeWidth = strokeWidth * 2f
            strokePaint.color = strokeColor
            canvas.drawPath(scaledPath, strokePaint)
            canvas.restore()
        }
        if (enableTopRim && !scaledPath.isEmpty && bounds.height() > 0) {
            if (topRimPaint.shader == null) updateTopRimShaders(bounds)
            canvas.save()
            canvas.clipPath(scaledPath)
            topRimPaint.strokeWidth = topRimStrokeWidthPx * 2f
            canvas.drawPath(scaledPath, topRimPaint)
            canvas.restore()
        }
    }

    override fun setAlpha(alpha: Int) {
        paint.alpha = alpha
        topBgPaint.alpha = alpha
        topRimPaint.alpha = alpha
        invalidateSelf()
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        paint.colorFilter = colorFilter
        topBgPaint.colorFilter = colorFilter
        topRimPaint.colorFilter = colorFilter
        invalidateSelf()
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}

/**
 * Draws a stroke strictly inside [shape]'s bounds rather than centered across the boundary.
 */
fun Modifier.insideShapeBorder(
    width: Dp,
    color: androidx.compose.ui.graphics.Color,
    shape: Shape
): Modifier = insideShapeBorder(width = width, brush = SolidColor(color), shape = shape)

fun Modifier.insideShapeBorder(
    width: Dp,
    brush: Brush,
    shape: Shape
): Modifier = this.drawWithContent {
    drawContent()
    val strokePx = width.toPx()
    if (strokePx <= 0f || size.width <= 0f || size.height <= 0f) return@drawWithContent
    val clampedStroke = strokePx.coerceAtMost(minOf(size.width, size.height) / 2f)
    when (val outline = shape.createOutline(size, layoutDirection, this)) {
        is Outline.Rectangle -> {
            val half = clampedStroke / 2f
            drawRect(
                brush = brush,
                topLeft = Offset(half, half),
                size = Size(size.width - clampedStroke, size.height - clampedStroke),
                style = Stroke(width = clampedStroke)
            )
        }
        is Outline.Rounded -> {
            val rrPath = androidx.compose.ui.graphics.Path().apply { addRoundRect(outline.roundRect) }
            clipPath(rrPath) {
                drawPath(
                    path = rrPath,
                    brush = brush,
                    style = Stroke(width = clampedStroke * 2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }
        }
        is Outline.Generic -> {
            clipPath(outline.path) {
                drawPath(
                    path = outline.path,
                    brush = brush,
                    style = Stroke(width = clampedStroke * 2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }
        }
    }
}

private fun calculateBaseColorLuminance(color: androidx.compose.ui.graphics.Color?): Float {
    if (color == null || color.alpha < 0.25f) return 0f
    return 0.2126f * color.red + 0.7152f * color.green + 0.0722f * color.blue
}

/**
 * Draws a subtle inner rim ON TOP of content with a vertical gradient from
 * top alpha down to 0% alpha at the bottom, adapting intensity for bright enabled tiles.
 */
@Composable
fun Modifier.panelTopRim(
    enabled: Boolean,
    shape: Shape,
    width: Dp = 1.dp,
    rimColor: androidx.compose.ui.graphics.Color = androidx.compose.ui.graphics.Color.White,
    baseColor: androidx.compose.ui.graphics.Color? = null,
    rimAlpha: Float? = null
): Modifier {
    if (!enabled) return this
    val prefAlpha by PanelPreferences.topRimAlpha.collectAsState()
    val effectiveRimAlpha = (rimAlpha ?: prefAlpha).coerceIn(0.05f, 0.30f)
    val scale = effectiveRimAlpha / 0.20f
    val lum = calculateBaseColorLuminance(baseColor)
    val resolvedTopAlpha = when {
        lum > 0.85f -> (0.65f * scale).coerceIn(0f, 1f)
        lum > 0.30f -> (0.52f * scale).coerceIn(0f, 1f)
        else -> effectiveRimAlpha
    }
    return insideShapeBorder(
        width = width,
        brush = Brush.verticalGradient(
            colors = listOf(
                rimColor.copy(alpha = resolvedTopAlpha),
                rimColor.copy(alpha = 0.0f)
            )
        ),
        shape = shape
    )
}

/**
 * Draws a subtle top-to-bottom vertical gradient sheen on top of the surface's
 * background fill (behind child content), adapting contrast for bright enabled tiles.
 */
@Composable
fun Modifier.panelTopRimBackground(
    enabled: Boolean,
    rimColor: androidx.compose.ui.graphics.Color = androidx.compose.ui.graphics.Color.White,
    topAlpha: Float? = null,
    baseColor: androidx.compose.ui.graphics.Color? = null,
    rimAlpha: Float? = null
): Modifier {
    if (!enabled) return this
    val prefAlpha by PanelPreferences.topRimAlpha.collectAsState()
    val effectiveRimAlpha = (rimAlpha ?: prefAlpha).coerceIn(0.05f, 0.30f)
    val scale = effectiveRimAlpha / 0.20f
    val lum = calculateBaseColorLuminance(baseColor)
    val gradientColors = when {
        lum > 0.85f -> listOf(
            androidx.compose.ui.graphics.Color.Black.copy(alpha = (0.05f * scale).coerceIn(0f, 1f)),
            androidx.compose.ui.graphics.Color.Black.copy(alpha = (0.14f * scale).coerceIn(0f, 1f))
        )
        lum > 0.30f -> listOf(
            rimColor.copy(alpha = (0.18f * scale).coerceIn(0f, 1f)),
            androidx.compose.ui.graphics.Color.Black.copy(alpha = (0.15f * scale).coerceIn(0f, 1f))
        )
        else -> listOf(
            rimColor.copy(alpha = (topAlpha ?: (0.10f * scale)).coerceIn(0f, 1f)),
            androidx.compose.ui.graphics.Color.Transparent
        )
    }
    return this.background(
        brush = Brush.verticalGradient(colors = gradientColors)
    )
}

/**
 * Draws an inner accent line strictly along the bottom edge and curving cleanly around the
 * bottom-left and bottom-right rounded corners of the panel surface.
 */
@Composable
fun Modifier.panelBottomAccentLine(
    enabled: Boolean,
    shape: Shape,
    accentColor: androidx.compose.ui.graphics.Color,
    thicknessDp: Dp? = null,
    lengthFraction: Float? = null,
    sideExtensionDp: Dp? = null,
    lineAlpha: Float? = null,
    endTaperFraction: Float? = null
): Modifier {
    if (!enabled) return this
    val prefThickness by PanelPreferences.panelBottomAccentThickness.collectAsState()
    val prefLength by PanelPreferences.panelBottomAccentLength.collectAsState()
    val prefSideExt by PanelPreferences.panelBottomAccentSideExt.collectAsState()
    val prefEndTaper by PanelPreferences.panelBottomAccentEndTaper.collectAsState()
    val prefAlpha by PanelPreferences.panelBottomAccentAlpha.collectAsState()

    val effectiveThickness = thicknessDp ?: prefThickness.coerceIn(1.0f, 14.0f).dp
    val effectiveLength = (lengthFraction ?: prefLength).coerceIn(0.20f, 1.0f)
    val effectiveSideExt = sideExtensionDp ?: prefSideExt.coerceIn(0.0f, 32.0f).dp
    val effectiveEndTaper = (endTaperFraction ?: prefEndTaper).coerceIn(0.0f, 1.0f)
    val effectiveAlpha = (lineAlpha ?: prefAlpha).coerceIn(0.10f, 1.0f)
    val resolvedColor = accentColor.copy(alpha = (accentColor.alpha * effectiveAlpha).coerceIn(0f, 1f))

    return this.drawWithContent {
        drawContent()
        val strokePx = effectiveThickness.toPx()
        if (strokePx <= 0f || size.width <= 0f || size.height <= 0f) return@drawWithContent
        val clampedStroke = strokePx.coerceAtMost(minOf(size.width, size.height) / 2f)
        val sideExtPx = effectiveSideExt.toPx().coerceAtLeast(0f)

        fun buildTrimmedPath(fullPath: androidx.compose.ui.graphics.Path): androidx.compose.ui.graphics.Path {
            if (effectiveLength >= 0.999f) return fullPath
            val measure = androidx.compose.ui.graphics.PathMeasure()
            measure.setPath(fullPath, false)
            val totalLen = measure.length
            if (totalLen <= 0.5f) return fullPath
            val trim = (totalLen * (1f - effectiveLength) / 2f).coerceIn(0f, totalLen / 2f)
            val segment = androidx.compose.ui.graphics.Path()
            measure.getSegment(trim, (totalLen - trim).coerceAtLeast(trim), segment, startWithMoveTo = true)
            return segment
        }

        fun buildTaperedRibbonPath(segPath: androidx.compose.ui.graphics.Path): androidx.compose.ui.graphics.Path {
            val segMeasure = androidx.compose.ui.graphics.PathMeasure()
            segMeasure.setPath(segPath, false)
            val segLen = segMeasure.length
            if (segLen <= 1f) return segPath

            val steps = (segLen / 3f).toInt().coerceIn(60, 220)
            val outX = FloatArray(steps + 1)
            val outY = FloatArray(steps + 1)
            val inX = FloatArray(steps + 1)
            val inY = FloatArray(steps + 1)
            val taperStart = (1f - effectiveEndTaper).coerceIn(0f, 1f)

            for (i in 0..steps) {
                val frac = i.toFloat() / steps.toFloat()
                val rawS = (segLen * frac).coerceIn(0f, segLen)
                val safeS = rawS.coerceIn(0.5f, (segLen - 0.5f).coerceAtLeast(0.5f))
                val pos = segMeasure.getPosition(rawS)
                val tan = segMeasure.getTangent(safeS)
                val tanLen = kotlin.math.hypot(tan.x.toDouble(), tan.y.toDouble()).toFloat()
                val nxIn = if (tanLen > 1e-4f) tan.y / tanLen else 0f
                val nyIn = if (tanLen > 1e-4f) -tan.x / tanLen else -1f

                val u = kotlin.math.abs(2f * frac - 1f)
                val t = if (effectiveEndTaper > 0.001f) ((u - taperStart) / effectiveEndTaper).coerceIn(0f, 1f) else 0f
                val scale = (1f - t * t).coerceIn(0f, 1f)
                val outerBleed = 1.5f * scale
                val innerDepth = clampedStroke * scale

                outX[i] = pos.x - nxIn * outerBleed
                outY[i] = pos.y - nyIn * outerBleed
                inX[i] = pos.x + nxIn * innerDepth
                inY[i] = pos.y + nyIn * innerDepth
            }

            return androidx.compose.ui.graphics.Path().apply {
                moveTo(outX[0], outY[0])
                for (i in 1..steps) {
                    lineTo(outX[i], outY[i])
                }
                for (i in steps downTo 0) {
                    lineTo(inX[i], inY[i])
                }
                close()
            }
        }

        when (val outline = shape.createOutline(size, layoutDirection, this)) {
            is Outline.Rectangle -> {
                val rectPath = androidx.compose.ui.graphics.Path().apply {
                    addRect(androidx.compose.ui.geometry.Rect(0f, 0f, size.width, size.height))
                }
                clipPath(rectPath) {
                    if (sideExtPx <= 0.5f && effectiveLength >= 0.999f && effectiveEndTaper <= 0.005f) {
                        drawRect(
                            color = resolvedColor,
                            topLeft = Offset(0f, size.height - clampedStroke),
                            size = Size(size.width, clampedStroke)
                        )
                    } else {
                        val bottomPath = androidx.compose.ui.graphics.Path().apply {
                            val clampedExt = sideExtPx.coerceAtMost(size.height * 0.45f)
                            if (clampedExt > 0.5f) {
                                moveTo(0f, size.height - clampedExt)
                                lineTo(0f, size.height)
                            } else {
                                moveTo(0f, size.height)
                            }
                            lineTo(size.width, size.height)
                            if (clampedExt > 0.5f) {
                                lineTo(size.width, size.height - clampedExt)
                            }
                        }
                        if (effectiveEndTaper > 0.005f) {
                            drawPath(
                                path = buildTaperedRibbonPath(buildTrimmedPath(bottomPath)),
                                color = resolvedColor
                            )
                        } else {
                            drawPath(
                                path = buildTrimmedPath(bottomPath),
                                color = resolvedColor,
                                style = Stroke(
                                    width = clampedStroke * 2f,
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round
                                )
                            )
                        }
                    }
                }
            }
            is Outline.Rounded -> {
                val rr = outline.roundRect
                val rrPath = androidx.compose.ui.graphics.Path().apply { addRoundRect(rr) }
                val blRx = rr.bottomLeftCornerRadius.x.coerceIn(0f, rr.width / 2f)
                val blRy = rr.bottomLeftCornerRadius.y.coerceIn(0f, rr.height / 2f)
                val brRx = rr.bottomRightCornerRadius.x.coerceIn(0f, rr.width / 2f)
                val brRy = rr.bottomRightCornerRadius.y.coerceIn(0f, rr.height / 2f)
                val tlRy = rr.topLeftCornerRadius.y.coerceIn(0f, rr.height / 2f)
                val trRy = rr.topRightCornerRadius.y.coerceIn(0f, rr.height / 2f)
                val maxLeftExt = (rr.height - blRy - tlRy).coerceAtLeast(0f)
                val maxRightExt = (rr.height - brRy - trRy).coerceAtLeast(0f)
                val leftExt = sideExtPx.coerceAtMost(maxLeftExt)
                val rightExt = sideExtPx.coerceAtMost(maxRightExt)

                clipPath(rrPath) {
                    if (blRx <= 0.5f && brRx <= 0.5f && sideExtPx <= 0.5f && effectiveLength >= 0.999f && effectiveEndTaper <= 0.005f) {
                        drawRect(
                            color = resolvedColor,
                            topLeft = Offset(rr.left, rr.bottom - clampedStroke),
                            size = Size(rr.width, clampedStroke)
                        )
                    } else {
                        val bottomPath = androidx.compose.ui.graphics.Path().apply {
                            if (leftExt > 0.5f) {
                                moveTo(rr.left, rr.bottom - blRy - leftExt)
                                lineTo(rr.left, rr.bottom - blRy)
                            }
                            if (blRx > 0.5f && blRy > 0.5f) {
                                arcTo(
                                    rect = androidx.compose.ui.geometry.Rect(
                                        left = rr.left,
                                        top = rr.bottom - 2f * blRy,
                                        right = rr.left + 2f * blRx,
                                        bottom = rr.bottom
                                    ),
                                    startAngleDegrees = 180f,
                                    sweepAngleDegrees = -90f,
                                    forceMoveTo = leftExt <= 0.5f
                                )
                            } else if (leftExt <= 0.5f) {
                                moveTo(rr.left, rr.bottom)
                            } else {
                                lineTo(rr.left, rr.bottom)
                            }
                            lineTo(rr.right - brRx, rr.bottom)
                            if (brRx > 0.5f && brRy > 0.5f) {
                                arcTo(
                                    rect = androidx.compose.ui.geometry.Rect(
                                        left = rr.right - 2f * brRx,
                                        top = rr.bottom - 2f * brRy,
                                        right = rr.right,
                                        bottom = rr.bottom
                                    ),
                                    startAngleDegrees = 90f,
                                    sweepAngleDegrees = -90f,
                                    forceMoveTo = false
                                )
                            } else {
                                lineTo(rr.right, rr.bottom)
                            }
                            if (rightExt > 0.5f) {
                                lineTo(rr.right, rr.bottom - brRy - rightExt)
                            }
                        }
                        if (effectiveEndTaper > 0.005f) {
                            drawPath(
                                path = buildTaperedRibbonPath(buildTrimmedPath(bottomPath)),
                                color = resolvedColor
                            )
                        } else {
                            drawPath(
                                path = buildTrimmedPath(bottomPath),
                                color = resolvedColor,
                                style = Stroke(
                                    width = clampedStroke * 2f,
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round
                                )
                            )
                        }
                    }
                }
            }
            is Outline.Generic -> {
                clipPath(outline.path) {
                    val widthSpan = (size.width * effectiveLength).coerceAtLeast(clampedStroke)
                    val startX = (size.width - widthSpan) / 2f
                    if (effectiveEndTaper > 0.005f) {
                        val steps = 64
                        val outX = FloatArray(steps + 1)
                        val inY = FloatArray(steps + 1)
                        val taperStart = (1f - effectiveEndTaper).coerceIn(0f, 1f)
                        for (i in 0..steps) {
                            val frac = i.toFloat() / steps.toFloat()
                            val u = kotlin.math.abs(2f * frac - 1f)
                            val t = ((u - taperStart) / effectiveEndTaper).coerceIn(0f, 1f)
                            val scale = (1f - t * t).coerceIn(0f, 1f)
                            outX[i] = startX + widthSpan * frac
                            inY[i] = size.height - clampedStroke * scale
                        }
                        val ribbon = androidx.compose.ui.graphics.Path().apply {
                            moveTo(outX[0], size.height)
                            for (i in 1..steps) {
                                lineTo(outX[i], size.height)
                            }
                            for (i in steps downTo 0) {
                                lineTo(outX[i], inY[i])
                            }
                            close()
                        }
                        drawPath(path = ribbon, color = resolvedColor)
                    } else {
                        drawRect(
                            color = resolvedColor,
                            topLeft = Offset(startX, size.height - clampedStroke),
                            size = Size(widthSpan, clampedStroke)
                        )
                    }
                }
            }
        }
    }
}

object QsShapeManager {
    private const val PREFS_NAME = "qs_custom_shapes_prefs"
    private const val KEY_IMPORTED_SHAPES = "imported_shapes_json"

    // 13 Built-in shapes, backed by res/drawable/qs_shape_*.xml
    val BUILT_IN_SHAPES: List<QsShapeItem> = listOf(
        QsShapeItem(
            id = "circle",
            label = "Circle",
            description = "Classic round tile shape",
            pathData = "M 50,0 C 77.614,0 100,22.386 100,50 C 100,77.614 77.614,100 50,100 C 22.386,100 0,77.614 0,50 C 0,22.386 22.386,0 50,0 Z",
            viewportWidth = 100f,
            viewportHeight = 100f,
            drawableRes = R.drawable.qs_shape_circle
        ),
        QsShapeItem(
            id = "squircle",
            label = "Squircle",
            description = "Continuous curvature squircle",
            pathData = "M50,0 C10,0 0,10 0,50 0,90 10,100 50,100 90,100 100,90 100,50 100,10 90,0 50,0 Z",
            viewportWidth = 100f,
            viewportHeight = 100f,
            drawableRes = R.drawable.qs_shape_squircle
        ),
        QsShapeItem(
            id = "square",
            label = "Square",
            description = "Sharp square with 4dp corners",
            pathData = "M 8,0 L 92,0 C 96.418,0 100,3.582 100,8 L 100,92 C 100,96.418 96.418,100 92,100 L 8,100 C 3.582,100 0,96.418 0,92 L 0,8 C 0,3.582 3.582,0 8,0 Z",
            viewportWidth = 100f,
            viewportHeight = 100f,
            drawableRes = R.drawable.qs_shape_square
        ),
        QsShapeItem(
            id = "teardrop",
            label = "Teardrop",
            description = "Asymmetric teardrop style",
            pathData = "M50,0A50,50,0,0 1 100,50 L100,85 A15,15,0,0 1 85,100 L50,100 A50,50,0,0 1 50,0z",
            viewportWidth = 100f,
            viewportHeight = 100f,
            drawableRes = R.drawable.qs_shape_teardrop
        ),
        QsShapeItem(
            id = "pill",
            label = "12dp Square",
            description = "Square with 12dp rounded corners",
            pathData = "M 24,0 L 76,0 C 89.255,0 100,10.745 100,24 L 100,76 C 100,89.255 89.255,100 76,100 L 24,100 C 10.745,100 0,89.255 0,76 L 0,24 C 0,10.745 10.745,0 24,0 Z",
            viewportWidth = 100f,
            viewportHeight = 100f,
            drawableRes = R.drawable.qs_shape_pill
        ),
        QsShapeItem(
            id = "custom_1",
            label = "Leaf",
            description = "Leaf shape with diagonal rounded corners",
            pathData = "M 48,0 L 88,0 C 94.627,0 100,5.373 100,12 L 100,52 C 100,78.51 78.51,100 52,100 L 12,100 C 5.373,100 0,94.627 0,88 L 0,48 C 0,21.49 21.49,0 48,0 Z",
            viewportWidth = 100f,
            viewportHeight = 100f,
            drawableRes = R.drawable.qs_shape_custom_1
        ),
        QsShapeItem(
            id = "custom_3",
            label = "Arch",
            description = "Arch / dome with rounded top corners",
            pathData = "M 48,0 L 52,0 C 78.51,0 100,21.49 100,48 L 100,88 C 100,94.627 94.627,100 88,100 L 12,100 C 5.373,100 0,94.627 0,88 L 0,48 C 0,21.49 21.49,0 48,0 Z",
            viewportWidth = 100f,
            viewportHeight = 100f,
            drawableRes = R.drawable.qs_shape_custom_3
        ),
        QsShapeItem(
            id = "custom_8",
            label = "Hexagon",
            description = "Six-sided regular hexagon",
            pathData = "M4.8 33V67c0 5.8 3 11 8 13.7l29.4 17c4.9 2.7 11 2.7 15.9 0l29.4 -17c4.9 -2.7 8 -8 8 -13.7V33c0 -5.8 -3 -11 -8 -13.7l-29.4 -17c-4.9 -2.7 -11 -2.7 -15.9 0l-29.7 17C7.8 22.2 4.8 27.5 4.8 33z",
            viewportWidth = 100f,
            viewportHeight = 100f,
            drawableRes = R.drawable.qs_shape_custom_8
        ),
        QsShapeItem(
            id = "cloud",
            label = "Cloud",
            description = "Fluffy cloud shape with rounded bumps",
            pathData = "M4,50 C2,45 0,39 0,33 C0,15 15,0 33,0 C39,0 45,2 50,4 C55,2 61,0 67,0 C85,0 100,15 100,33 C100,39 98,45 96,50 C98,55 100,61 100,66 C100,85 85,100 66,100 C61,100 55,98 50,96 C45,98 39,100 33,100 C15,100 0,85 0,66 C0,61 2,55 3,50 Z",
            viewportWidth = 100f,
            viewportHeight = 100f,
            drawableRes = R.drawable.qs_shape_cloud
        ),
        QsShapeItem(
            id = "octagon",
            label = "Octagon",
            description = "Eight-sided symmetrical polygon",
            pathData = "M20,0 80,0 100,20 100,80 80,100 20,100 0,80 0,20 20,0 Z",
            viewportWidth = 100f,
            viewportHeight = 100f,
            drawableRes = R.drawable.qs_shape_octagon
        ),
        QsShapeItem(
            id = "stamp",
            label = "Stamp",
            description = "Postage stamp style with scalloped edges",
            pathData = "M12.97,0 C8.41,0 4.14,2.55 2.21,6.68 -1.03,13.61 -0.71,21.78 3.16,28.46 4.89,31.46 4.89,35.2 3.16,38.2 -1.05,45.48 -1.05,54.52 3.16,61.8 4.89,64.8 4.89,68.54 3.16,71.54 -0.71,78.22 -1.03,86.39 2.21,93.32 4.14,97.45 8.41,100 12.97,100 21.38,100 78.62,100 87.03,100 91.59,100 95.85,97.45 97.79,93.32 101.02,86.39 100.71,78.22 96.84,71.54 95.1,68.54 95.1,64.8 96.84,61.8 101.05,54.52 101.05,45.48 96.84,38.2 95.1,35.2 95.1,31.46 96.84,28.46 100.71,21.78 101.02,13.61 97.79,6.68 95.85,2.55 91.59,0 87.03,0 78.62,0 21.38,0 12.97,0 Z",
            viewportWidth = 100f,
            viewportHeight = 100f,
            drawableRes = R.drawable.qs_shape_stamp
        )
    )

    private val _allShapes = MutableStateFlow<List<QsShapeItem>>(BUILT_IN_SHAPES)
    val allShapes: StateFlow<List<QsShapeItem>> = _allShapes.asStateFlow()

    private val shapeCache = ConcurrentHashMap<String, VectorPathShape>()

    fun init(context: Context) {
        loadImportedShapes(context)
    }

    private fun getPrefs(context: Context): SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun loadImportedShapes(context: Context) {
        val jsonStr = getPrefs(context).getString(KEY_IMPORTED_SHAPES, null)
        val importedList = mutableListOf<QsShapeItem>()
        if (!jsonStr.isNullOrBlank()) {
            try {
                val array = JSONArray(jsonStr)
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    importedList.add(
                        QsShapeItem(
                            id = obj.getString("id"),
                            label = obj.getString("label"),
                            description = obj.optString("description", "User imported XML shape"),
                            pathData = obj.getString("pathData"),
                            viewportWidth = obj.optDouble("viewportWidth", 100.0).toFloat(),
                            viewportHeight = obj.optDouble("viewportHeight", 100.0).toFloat(),
                            isCustom = true,
                            rawXml = obj.optString("rawXml", null)
                        )
                    )
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        _allShapes.value = BUILT_IN_SHAPES + importedList
    }

    private fun saveImportedShapes(context: Context, imported: List<QsShapeItem>) {
        val array = JSONArray()
        imported.forEach { item ->
            val obj = JSONObject().apply {
                put("id", item.id)
                put("label", item.label)
                put("description", item.description)
                put("pathData", item.pathData)
                put("viewportWidth", item.viewportWidth.toDouble())
                put("viewportHeight", item.viewportHeight.toDouble())
                put("rawXml", item.rawXml)
            }
            array.put(obj)
        }
        getPrefs(context).edit().putString(KEY_IMPORTED_SHAPES, array.toString()).apply()
        _allShapes.value = BUILT_IN_SHAPES + imported
    }

    /**
     * Generates a standard Android VectorDrawable XML from path data and viewport dimensions.
     */
    fun generateVectorXml(pathData: String, viewportWidth: Float = 100f, viewportHeight: Float = 100f): String {
        return """<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="${viewportWidth.toInt()}dp"
    android:height="${viewportHeight.toInt()}dp"
    android:viewportWidth="$viewportWidth"
    android:viewportHeight="$viewportHeight">
    <path
        android:fillColor="#FFFFFFFF"
        android:pathData="$pathData" />
</vector>""".trimIndent()
    }

    /**
     * Cleans up pasted path data if the user included attribute wrappers like android:pathData="..." or quotes.
     */
    fun cleanPathData(rawInput: String): String {
        val trimmed = rawInput.trim()
        val attrRegex = Regex("""(?:android:pathData|pathData|\bd)\s*=\s*["']([^"']+)["']""")
        val match = attrRegex.find(trimmed)
        if (match != null) {
            return match.groupValues[1].trim()
        }
        if ((trimmed.startsWith("\"") && trimmed.endsWith("\"")) ||
            (trimmed.startsWith("'") && trimmed.endsWith("'"))) {
            return trimmed.substring(1, trimmed.length - 1).trim()
        }
        return trimmed
    }

    /**
     * Parses raw path data (e.g. SVG/Vector path like "M 50,0 C ... Z") into a QsShapeItem.
     * Computes bounds if default 100x100 is specified but coordinates differ.
     */
    fun parsePathData(
        rawPathData: String,
        fallbackLabel: String = "Custom Shape",
        viewportWidth: Float = 100f,
        viewportHeight: Float = 100f
    ): QsShapeItem {
        val clean = cleanPathData(rawPathData)
        if (clean.isBlank()) {
            throw IllegalArgumentException("Path data cannot be empty")
        }

        val path: android.graphics.Path
        try {
            path = PathParser.createPathFromPathData(clean)
        } catch (e: Exception) {
            throw IllegalArgumentException("Invalid path data syntax: ${e.message}")
        }

        var finalVpWidth = viewportWidth
        var finalVpHeight = viewportHeight

        val bounds = android.graphics.RectF()
        path.computeBounds(bounds, true)
        if (viewportWidth == 100f && viewportHeight == 100f && bounds.width() > 0 && bounds.height() > 0) {
            val maxBound = maxOf(bounds.right, bounds.bottom)
            if (maxBound > 105f || (maxBound in 1f..32f)) {
                val ceilMax = kotlin.math.ceil(maxBound)
                finalVpWidth = ceilMax
                finalVpHeight = ceilMax
            }
        }

        val id = "imported_" + System.currentTimeMillis()
        val rawXml = generateVectorXml(clean, finalVpWidth, finalVpHeight)

        return QsShapeItem(
            id = id,
            label = fallbackLabel.trim().ifBlank { "Custom Shape" },
            description = "User custom path shape",
            pathData = clean,
            viewportWidth = finalVpWidth,
            viewportHeight = finalVpHeight,
            isCustom = true,
            rawXml = rawXml
        )
    }

    /**
     * Parses an XML Vector Drawable string and returns a QsShapeItem.
     * Throws IllegalArgumentException on invalid XML or missing pathData.
     */
    fun parseXmlDrawable(xmlContent: String, fallbackLabel: String = "Imported Shape"): QsShapeItem {
        val trimmed = xmlContent.trim()
        if (trimmed.isEmpty()) {
            throw IllegalArgumentException("XML content cannot be empty")
        }

        // Viewport dimensions
        val vpWidthRegex = Regex("""(?:android:)?viewportWidth\s*=\s*["']([0-9.]+)["']""")
        val vpHeightRegex = Regex("""(?:android:)?viewportHeight\s*=\s*["']([0-9.]+)["']""")
        val vpWidth = vpWidthRegex.find(trimmed)?.groupValues?.get(1)?.toFloatOrNull() ?: 100f
        val vpHeight = vpHeightRegex.find(trimmed)?.groupValues?.get(1)?.toFloatOrNull() ?: 100f

        // Path data
        val pathRegex = Regex("""(?:android:pathData|pathData|\bd)\s*=\s*["']([^"']+)["']""")
        val pathMatches = pathRegex.findAll(trimmed).map { it.groupValues[1].trim() }.filter { it.isNotEmpty() }.toList()

        if (pathMatches.isEmpty()) {
            throw IllegalArgumentException("No pathData or vector path found in the provided XML")
        }

        val combinedPath = pathMatches.joinToString(" ")

        // Validate path with PathParser
        try {
            PathParser.createPathFromPathData(combinedPath)
        } catch (e: Exception) {
            throw IllegalArgumentException("Invalid path data syntax in XML: ${e.message}")
        }

        // Try extracting label from android:name
        val nameRegex = Regex("""(?:android:)?name\s*=\s*["']([^"']+)["']""")
        val detectedName = nameRegex.find(trimmed)?.groupValues?.get(1)?.trim()
        val label = if (!detectedName.isNullOrBlank() && detectedName.length <= 25) {
            detectedName
        } else {
            fallbackLabel
        }

        val id = "imported_" + System.currentTimeMillis()

        return QsShapeItem(
            id = id,
            label = label,
            description = "User imported XML drawable shape",
            pathData = combinedPath,
            viewportWidth = vpWidth,
            viewportHeight = vpHeight,
            isCustom = true,
            rawXml = trimmed
        )
    }

    /**
     * Intelligently parses input that can be either full XML (<vector>) or raw path data ("M 50,0...").
     */
    fun parseShapeInput(
        input: String,
        fallbackLabel: String = "Custom Shape",
        defaultVpWidth: Float = 100f,
        defaultVpHeight: Float = 100f
    ): QsShapeItem {
        val trimmed = input.trim()
        return if (trimmed.startsWith("<") || trimmed.contains("<vector") || trimmed.contains("<path")) {
            parseXmlDrawable(trimmed, fallbackLabel)
        } else {
            parsePathData(trimmed, fallbackLabel, defaultVpWidth, defaultVpHeight)
        }
    }

    /**
     * Imports a shape directly from a raw path string (e.g. SVG path data).
     */
    fun importShapeFromPathData(
        context: Context,
        pathData: String,
        customLabel: String? = null,
        viewportWidth: Float = 100f,
        viewportHeight: Float = 100f
    ): Result<QsShapeItem> {
        return try {
            val labelToUse = customLabel?.trim()?.takeIf { it.isNotEmpty() } ?: "Custom Shape"
            val shape = parsePathData(pathData, labelToUse, viewportWidth, viewportHeight)
            val finalShape = if (!customLabel.isNullOrBlank()) shape.copy(label = customLabel.trim()) else shape

            val currentCustom = _allShapes.value.filter { it.isCustom }
            saveImportedShapes(context, currentCustom + finalShape)
            Result.success(finalShape)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun importShapeFromXml(
        context: Context,
        xmlContent: String,
        customLabel: String? = null
    ): Result<QsShapeItem> {
        return try {
            val labelToUse = customLabel?.trim()?.takeIf { it.isNotEmpty() } ?: "Custom Shape"
            val shape = parseXmlDrawable(xmlContent, labelToUse)
            val finalShape = if (!customLabel.isNullOrBlank()) shape.copy(label = customLabel.trim()) else shape

            val currentCustom = _allShapes.value.filter { it.isCustom }
            saveImportedShapes(context, currentCustom + finalShape)
            Result.success(finalShape)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Universal import method: accepts either XML or raw path data.
     */
    fun importShape(
        context: Context,
        input: String,
        customLabel: String? = null,
        viewportWidth: Float = 100f,
        viewportHeight: Float = 100f
    ): Result<QsShapeItem> {
        val trimmed = input.trim()
        return if (trimmed.startsWith("<") || trimmed.contains("<vector") || trimmed.contains("<path")) {
            importShapeFromXml(context, trimmed, customLabel)
        } else {
            importShapeFromPathData(context, trimmed, customLabel, viewportWidth, viewportHeight)
        }
    }

    fun importShapeFromUri(
        context: Context,
        uri: Uri,
        customLabel: String? = null
    ): Result<QsShapeItem> {
        return try {
            val contentResolver = context.contentResolver
            val inputStream = contentResolver.openInputStream(uri)
                ?: return Result.failure(IllegalArgumentException("Unable to read selected file"))
            val xml = BufferedReader(InputStreamReader(inputStream)).use { it.readText() }

            val derivedName = customLabel?.takeIf { it.isNotBlank() } ?: run {
                var fileName: String? = null
                contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val nameIndex = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                        if (nameIndex >= 0) {
                            fileName = cursor.getString(nameIndex)
                        }
                    }
                }
                fileName?.removeSuffix(".xml") ?: "Imported Shape"
            }

            importShapeFromXml(context, xml, derivedName)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun deleteImportedShape(context: Context, shapeId: String): Boolean {
        val currentCustom = _allShapes.value.filter { it.isCustom }
        val updated = currentCustom.filterNot { it.id == shapeId }
        if (updated.size != currentCustom.size) {
            saveImportedShapes(context, updated)
            shapeCache.remove(shapeId)
            return true
        }
        return false
    }

    fun getShapeItem(shapeId: String?): QsShapeItem {
        val shapes = _allShapes.value
        return shapes.firstOrNull { 
            it.id.equals(shapeId, ignoreCase = true) || 
            (it.id == "pill" && (
                shapeId.equals("12dp_square", true) || 
                shapeId.equals("12dp square", true) ||
                shapeId.equals("12dp", true) ||
                shapeId.equals("8dp_square", true) || 
                shapeId.equals("8dp square", true) ||
                shapeId.equals("8dp", true) ||
                shapeId.equals("16dp_square", true) || 
                shapeId.equals("16dp square", true)
            ))
        }
            ?: shapes.firstOrNull { it.id == "circle" }
            ?: BUILT_IN_SHAPES.first()
    }

    fun getComposeShape(shapeId: String?): Shape {
        val item = getShapeItem(shapeId)
        return shapeCache.getOrPut(item.id) {
            VectorPathShape(item.pathData, item.viewportWidth, item.viewportHeight)
        }
    }

    fun createDrawable(shapeId: String?, color: Int = Color.WHITE): QsPathDrawable {
        val item = getShapeItem(shapeId)
        return QsPathDrawable(item.pathData, item.viewportWidth, item.viewportHeight, color)
    }

    fun createGradientDrawable(shapeId: String?, startColor: Int, endColor: Int): QsPathDrawable {
        val item = getShapeItem(shapeId)
        val drawable = QsPathDrawable(item.pathData, item.viewportWidth, item.viewportHeight, startColor)
        drawable.gradientColors = intArrayOf(startColor, endColor)
        return drawable
    }

    fun exportBackupJson(context: Context): JSONArray {
        init(context)
        val array = JSONArray()
        _allShapes.value.filter { it.isCustom }.forEach { item ->
            val obj = JSONObject().apply {
                put("id", item.id)
                put("label", item.label)
                put("description", item.description)
                put("pathData", item.pathData)
                put("viewportWidth", item.viewportWidth.toDouble())
                put("viewportHeight", item.viewportHeight.toDouble())
                if (item.rawXml != null) {
                    put("rawXml", item.rawXml)
                }
            }
            array.put(obj)
        }
        return array
    }

    fun importBackupJson(context: Context, shapesArray: JSONArray) {
        val appCtx = context.applicationContext
        val validArray = JSONArray()
        for (i in 0 until shapesArray.length()) {
            val obj = shapesArray.optJSONObject(i) ?: continue
            val id = obj.optString("id", "").ifBlank { continue }
            val label = obj.optString("label", "").ifBlank { id }
            val pathData = obj.optString("pathData", "").ifBlank { continue }
            val normalized = JSONObject().apply {
                put("id", id)
                put("label", label)
                put("description", obj.optString("description", "User imported XML shape"))
                put("pathData", pathData)
                put("viewportWidth", obj.optDouble("viewportWidth", 100.0))
                put("viewportHeight", obj.optDouble("viewportHeight", 100.0))
                val rawXml = obj.optString("rawXml", "")
                if (rawXml.isNotBlank()) {
                    put("rawXml", rawXml)
                }
            }
            validArray.put(normalized)
        }
        getPrefs(appCtx).edit()
            .putString(KEY_IMPORTED_SHAPES, validArray.toString())
            .commit()
        shapeCache.clear()
        init(appCtx)
    }
}
