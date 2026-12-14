package com.example.ui.overlay

import android.content.Context
import android.media.AudioManager
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.LargeTileCustomStyle
import com.example.model.QsTileModel
import com.example.model.ResolvedVisualizerConfig
import com.example.model.VisualizerComplicationStyle
import com.example.model.VisualizerDensityLevel
import com.example.service.MediaSessionManagerHelper
import com.example.ui.theme.LocalIsDarkTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Pure helper computing responsive spectrum bar count from available width and density level.
 */
fun computeVisualizerBarCount(
    widthDp: Float,
    density: VisualizerDensityLevel,
    isRadial: Boolean = false
): Int {
    if (isRadial) {
        val base = when (density) {
            VisualizerDensityLevel.MINIMAL -> 14
            VisualizerDensityLevel.BALANCED -> 22
            VisualizerDensityLevel.DENSE -> 30
        }
        return if (widthDp < 72f) (base * 0.72f).roundToInt().coerceIn(10, 24) else base
    }
    val stepDp = when (density) {
        VisualizerDensityLevel.MINIMAL -> 15f
        VisualizerDensityLevel.BALANCED -> 10.5f
        VisualizerDensityLevel.DENSE -> 7.5f
    }
    return (widthDp / stepDp).roundToInt().coerceIn(5, 32)
}

/**
 * Deterministic multi-harmonic amplitude envelope in `[0.12f, 1.0f]` for bar/sample index [index]
 * at animation clock [phaseRad] and [amplitudeBoost]. Produces natural musical cadence without
 * needing dangerous microphone permissions.
 */
fun sampleVisualizerHarmonic(
    index: Int,
    count: Int,
    phaseRad: Float,
    amplitudeBoost: Float = 1.0f
): Float {
    val norm = if (count <= 1) 0.5f else index.toFloat() / (count - 1).toFloat()
    val centerWeight = 1f - 0.36f * abs(norm * 2f - 1f)
    val w1 = sin(phaseRad * 1.35f + index * 0.72f)
    val w2 = sin(phaseRad * 2.45f - index * 1.18f + 1.1f) * 0.62f
    val w3 = cos(phaseRad * 3.70f + index * 1.95f) * 0.38f
    val beatPulse = 0.82f + 0.18f * sin(phaseRad * 0.9f)
    val combined = ((w1 + w2 + w3) / 2.0f + 0.5f).coerceIn(0f, 1f)
    val shaped = (0.14f + 0.86f * combined * centerWeight * beatPulse * amplitudeBoost)
    return shaped.coerceIn(0.10f, 1.0f)
}

/**
 * Grid-cell wrapper for the brand-new Visualizer Complication (`comp_visualizer`).
 * Works seamlessly at `1x1`, `2x1`, `1x2`, `2x2`, `3x1`, `4x1`, and all custom sizes.
 */
@Composable
fun VisualizerComplicationGridCell(
    tile: QsTileModel,
    config: ResolvedVisualizerConfig,
    cornerDp: Float,
    accentColor: Color,
    inactiveTrackColor: Color,
    isInteractive: Boolean,
    largeTileStyle: LargeTileCustomStyle?,
    tileWidth: Dp,
    tileHeight: Dp,
    shapeWidth: Dp,
    shapeHeight: Dp,
    isPlayingOverride: Boolean? = null,
    trackTitleOverride: String? = null,
    onClick: () -> Unit = {},
    onLongClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val mediaState by MediaSessionManagerHelper.mediaState.collectAsState()
    var audioManagerPlaying by remember { mutableStateOf(false) }

    // Poll lightweight AudioManager.isMusicActive only when no explicit override is supplied
    // and MediaSession isn't already reporting active playback.
    LaunchedEffect(isPlayingOverride, mediaState?.isPlaying) {
        if (isPlayingOverride != null) return@LaunchedEffect
        val audioManager = runCatching {
            context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        }.getOrNull()
        while (isActive) {
            audioManagerPlaying = runCatching { audioManager?.isMusicActive == true }.getOrDefault(false)
            delay(if (audioManagerPlaying || mediaState?.isPlaying == true) 1000L else 1800L)
        }
    }

    val isPlaying = isPlayingOverride ?: (mediaState?.isPlaying == true || audioManagerPlaying)
    val activeTrackTitle = trackTitleOverride?.takeIf { it.isNotBlank() }
        ?: mediaState?.title?.takeIf { it.isNotBlank() }
        ?: if (isPlaying) "Now Playing" else ""

    val subtitleText = if (isPlaying) {
        activeTrackTitle.ifBlank { "Playing" }
    } else {
        "Idle"
    }

    ComplicationWidgetGridCellWrapper(
        tile = tile,
        fallbackLabel = "Visualizer",
        subtitleOverride = subtitleText,
        accentColor = accentColor,
        tileWidth = tileWidth,
        tileHeight = tileHeight,
        shapeWidth = shapeWidth,
        shapeHeight = shapeHeight,
        modifier = modifier
    ) { cardW, cardH, _ ->
        VisualizerComplicationCard(
            tileId = tile.id,
            config = config,
            isPlaying = isPlaying,
            trackTitle = activeTrackTitle,
            cornerDp = cornerDp,
            accentColor = accentColor,
            inactiveTrackColor = inactiveTrackColor,
            isInteractive = isInteractive,
            largeTileStyle = largeTileStyle,
            onClick = onClick,
            onLongClick = onLongClick,
            modifier = Modifier.size(width = cardW, height = cardH)
        )
    }
}

/**
 * Core Visualizer Complication surface.
 * - When [isPlaying] is false (including idle/default preview state): renders a calm, non-playing
 *   state with a centered visualizer icon (`Icons.Default.GraphicEq`) inside a soft tonal halo.
 * - When [isPlaying] is true: animates dynamically with the selected [VisualizerComplicationStyle].
 */
@Composable
fun VisualizerComplicationCard(
    tileId: String,
    config: ResolvedVisualizerConfig,
    isPlaying: Boolean,
    trackTitle: String = "",
    cornerDp: Float,
    accentColor: Color,
    inactiveTrackColor: Color,
    isInteractive: Boolean,
    largeTileStyle: LargeTileCustomStyle?,
    onClick: () -> Unit = {},
    onLongClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val palette = rememberComplicationWidgetPalette(
        accentColor = accentColor,
        inactiveTrackColor = inactiveTrackColor,
        largeTileStyle = largeTileStyle,
        isDark = isDark,
        isActive = isPlaying
    )

    var phaseRad by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(isPlaying, config.energy) {
        if (!isPlaying) return@LaunchedEffect
        var lastNanos = 0L
        val speedRadPerSec = 3.2f * config.energy.speedMultiplier
        while (isActive) {
            withFrameNanos { now ->
                if (lastNanos != 0L) {
                    val dtSec = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.06f)
                    phaseRad = (phaseRad + dtSec * speedRadPerSec) % (PI.toFloat() * 200f)
                }
                lastNanos = now
            }
        }
    }

    val stateDesc = if (isPlaying) {
        "visualizer_playing_${config.style.id}"
    } else {
        "visualizer_idle"
    }

    ComplicationWidgetCardSurface(
        palette = palette,
        cornerDp = cornerDp,
        isInteractive = isInteractive,
        semanticDescription = if (isPlaying) "Visualizer Playing $trackTitle".trim() else "Visualizer Idle",
        tag = "visualizer_complication_card_$tileId",
        onClick = onClick,
        onLongClick = onLongClick,
        modifier = modifier.semantics { stateDescription = stateDesc }
    ) {
        AnimatedContent(
            targetState = isPlaying,
            modifier = Modifier.fillMaxSize(),
            transitionSpec = {
                fadeIn(animationSpec = tween(240)) togetherWith fadeOut(animationSpec = tween(200))
            },
            label = "visualizer_playback_state_$tileId"
        ) { playing ->
            if (!playing) {
                VisualizerIdleStateContent(
                    tileId = tileId,
                    palette = palette,
                    showLabel = config.showTrackInfo
                )
            } else {
                VisualizerActiveCanvasContent(
                    tileId = tileId,
                    config = config,
                    phaseRad = phaseRad,
                    trackTitle = trackTitle,
                    palette = palette
                )
            }
        }
    }
}

@Composable
private fun VisualizerIdleStateContent(
    tileId: String,
    palette: ComplicationWidgetPalette,
    showLabel: Boolean
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .testTag("visualizer_idle_state_$tileId"),
        contentAlignment = Alignment.Center
    ) {
        val minDim = minOf(maxWidth, maxHeight)
        val haloSize = (minDim * 0.56f).coerceIn(28.dp, 58.dp)
        val iconSize = (haloSize * 0.56f).coerceIn(16.dp, 32.dp)
        val showIdleCaption = showLabel && maxHeight >= 76.dp && maxWidth >= 80.dp

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
            modifier = Modifier.padding(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(haloSize)
                    .clip(CircleShape)
                    .background(palette.iconContainerBg.copy(alpha = 0.72f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.GraphicEq,
                    contentDescription = "Visualizer idle",
                    tint = palette.titleColor.copy(alpha = 0.78f),
                    modifier = Modifier
                        .size(iconSize)
                        .testTag("visualizer_idle_icon_$tileId")
                )
            }
            if (showIdleCaption) {
                Text(
                    text = "Idle",
                    color = palette.subtitleColor,
                    maxLines = 1,
                    style = TextStyle(
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium,
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    )
                )
            }
        }
    }
}

@Composable
private fun VisualizerActiveCanvasContent(
    tileId: String,
    config: ResolvedVisualizerConfig,
    phaseRad: Float,
    trackTitle: String,
    palette: ComplicationWidgetPalette
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .testTag("visualizer_active_state_${config.style.id}_$tileId")
    ) {
        val minDim = minOf(maxWidth, maxHeight)
        val padH = (maxWidth * 0.08f).coerceIn(6.dp, 14.dp)
        val padV = (maxHeight * 0.12f).coerceIn(6.dp, 14.dp)
        val showOverlayChip = config.showTrackInfo &&
            trackTitle.isNotBlank() &&
            maxWidth >= 108.dp &&
            maxHeight >= 52.dp

        val canvasWidthDp = (maxWidth - padH * 2).value.coerceAtLeast(24f)
        val barCount = computeVisualizerBarCount(
            widthDp = canvasWidthDp,
            density = config.density,
            isRadial = config.style == VisualizerComplicationStyle.RADIAL_ARC
        )
        val secondaryTint = palette.primaryFill.copy(alpha = 0.42f)
        val dimTrack = palette.trackFill
        val primaryTint = palette.primaryFill
        val ampBoost = config.energy.amplitudeBoost
        val rounded = config.roundedCaps

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = padH,
                    end = padH,
                    top = padV,
                    bottom = if (showOverlayChip && maxHeight >= 86.dp) padV + 18.dp else padV
                )
                .testTag("visualizer_canvas_${config.style.id}_$tileId")
        ) {
            when (config.style) {
                VisualizerComplicationStyle.VERTICAL_BARS -> drawVerticalBarsVisualizer(
                    barCount = barCount,
                    phaseRad = phaseRad,
                    ampBoost = ampBoost,
                    rounded = rounded,
                    primaryColor = primaryTint,
                    secondaryColor = secondaryTint,
                    trackColor = dimTrack
                )

                VisualizerComplicationStyle.SMOOTH_WAVEFORM -> drawSmoothWaveformVisualizer(
                    phaseRad = phaseRad,
                    density = config.density,
                    ampBoost = ampBoost,
                    primaryColor = primaryTint,
                    secondaryColor = secondaryTint
                )

                VisualizerComplicationStyle.EQUALIZER_BLOCKS -> drawEqualizerBlocksVisualizer(
                    barCount = barCount.coerceAtMost(20),
                    phaseRad = phaseRad,
                    ampBoost = ampBoost,
                    rounded = rounded,
                    primaryColor = primaryTint,
                    secondaryColor = secondaryTint,
                    trackColor = dimTrack
                )

                VisualizerComplicationStyle.RADIAL_ARC -> drawRadialMeterVisualizer(
                    rayCount = barCount,
                    phaseRad = phaseRad,
                    ampBoost = ampBoost,
                    rounded = rounded,
                    primaryColor = primaryTint,
                    secondaryColor = secondaryTint,
                    trackColor = dimTrack
                )

                VisualizerComplicationStyle.MIRRORED_PULSE -> drawMirroredPulseVisualizer(
                    barCount = barCount,
                    phaseRad = phaseRad,
                    ampBoost = ampBoost,
                    rounded = rounded,
                    primaryColor = primaryTint,
                    secondaryColor = secondaryTint,
                    trackColor = dimTrack
                )
            }
        }

        if (showOverlayChip) {
            Row(
                modifier = Modifier
                    .align(if (maxHeight >= 86.dp) Alignment.BottomStart else Alignment.TopStart)
                    .padding(horizontal = 8.dp, vertical = 6.dp)
                    .clip(RoundedCornerShape(percent = 50))
                    .background(palette.containerBg.copy(alpha = 0.78f))
                    .padding(horizontal = 8.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(palette.primaryFill)
                )
                Text(
                    text = trackTitle,
                    color = palette.titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = TextStyle(
                        fontSize = (minDim.value * 0.14f).coerceIn(9.5f, 11.5f).sp,
                        fontWeight = FontWeight.SemiBold,
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    )
                )
            }
        }
    }
}

// ============================================================================
// 5 Distinct Canvas Visualizer Renderers
// ============================================================================

private fun DrawScope.drawVerticalBarsVisualizer(
    barCount: Int,
    phaseRad: Float,
    ampBoost: Float,
    rounded: Boolean,
    primaryColor: Color,
    secondaryColor: Color,
    trackColor: Color
) {
    if (size.width <= 1f || size.height <= 1f || barCount <= 0) return
    val gap = (size.width * 0.24f / barCount.coerceAtLeast(1)).coerceIn(2.dp.toPx(), 6.dp.toPx())
    val barW = ((size.width - gap * (barCount - 1)) / barCount).coerceAtLeast(2.dp.toPx())
    val corner = if (rounded) CornerRadius(barW / 2f, barW / 2f) else CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx())
    val peakCapH = (barW * 0.45f).coerceIn(2.dp.toPx(), 4.dp.toPx())
    val brush = Brush.verticalGradient(colors = listOf(primaryColor, secondaryColor))

    for (i in 0 until barCount) {
        val x = i * (barW + gap)
        val level = sampleVisualizerHarmonic(i, barCount, phaseRad, ampBoost)
        val barH = (size.height * 0.86f * level).coerceIn(barW.coerceAtMost(size.height * 0.25f), size.height)
        val topY = size.height - barH

        // Subtle background rail
        drawRoundRect(
            color = trackColor.copy(alpha = 0.45f),
            topLeft = Offset(x, 0f),
            size = Size(barW, size.height),
            cornerRadius = corner
        )
        // Live bar
        drawRoundRect(
            brush = brush,
            topLeft = Offset(x, topY),
            size = Size(barW, barH),
            cornerRadius = corner
        )
        // Floating peak cap
        val peakY = (topY - peakCapH - 2.dp.toPx()).coerceAtLeast(0f)
        if (size.height >= 28.dp.toPx() && topY > peakCapH + 3.dp.toPx()) {
            drawRoundRect(
                color = primaryColor,
                topLeft = Offset(x, peakY),
                size = Size(barW, peakCapH),
                cornerRadius = corner
            )
        }
    }
}

private fun DrawScope.drawSmoothWaveformVisualizer(
    phaseRad: Float,
    density: VisualizerDensityLevel,
    ampBoost: Float,
    primaryColor: Color,
    secondaryColor: Color
) {
    if (size.width <= 2f || size.height <= 2f) return
    val samples = when (density) {
        VisualizerDensityLevel.MINIMAL -> 16
        VisualizerDensityLevel.BALANCED -> 26
        VisualizerDensityLevel.DENSE -> 38
    }
    val midY = size.height * 0.54f
    val maxAmp = (size.height * 0.40f * ampBoost).coerceAtMost(size.height * 0.45f)

    fun buildWavePath(phaseShift: Float, freqScale: Float, ampScale: Float, closeToBottom: Boolean): Path {
        val path = Path()
        val stepX = size.width / samples.toFloat()
        var prevX = 0f
        var prevY = midY
        for (i in 0..samples) {
            val t = i.toFloat() / samples.toFloat()
            val envelope = sin(t * PI.toFloat())
            val wave = sin((t * 2f * PI.toFloat() * freqScale) + phaseRad + phaseShift) * 0.68f +
                sin((t * 4f * PI.toFloat() * freqScale) - phaseRad * 1.4f + phaseShift) * 0.32f
            val x = i * stepX
            val y = (midY - wave * maxAmp * ampScale * envelope).coerceIn(2f, size.height - 2f)
            if (i == 0) {
                path.moveTo(x, y)
            } else {
                val cx = (prevX + x) * 0.5f
                path.cubicTo(cx, prevY, cx, y, x, y)
            }
            prevX = x
            prevY = y
        }
        if (closeToBottom) {
            path.lineTo(size.width, size.height)
            path.lineTo(0f, size.height)
            path.close()
        }
        return path
    }

    // Back translucent harmonic ribbon
    val backFill = buildWavePath(phaseShift = 1.6f, freqScale = 1.65f, ampScale = 0.78f, closeToBottom = true)
    drawPath(
        path = backFill,
        brush = Brush.verticalGradient(
            colors = listOf(secondaryColor.copy(alpha = 0.36f), Color.Transparent)
        )
    )
    // Primary filled wave
    val frontFill = buildWavePath(phaseShift = 0f, freqScale = 2.15f, ampScale = 1.0f, closeToBottom = true)
    drawPath(
        path = frontFill,
        brush = Brush.verticalGradient(
            colors = listOf(primaryColor.copy(alpha = 0.42f), primaryColor.copy(alpha = 0.04f))
        )
    )
    // Secondary crisp contour
    val backStroke = buildWavePath(phaseShift = 1.6f, freqScale = 1.65f, ampScale = 0.78f, closeToBottom = false)
    drawPath(
        path = backStroke,
        color = primaryColor.copy(alpha = 0.45f),
        style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round)
    )
    // Primary crisp crest
    val frontStroke = buildWavePath(phaseShift = 0f, freqScale = 2.15f, ampScale = 1.0f, closeToBottom = false)
    drawPath(
        path = frontStroke,
        color = primaryColor,
        style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
    )
}

private fun DrawScope.drawEqualizerBlocksVisualizer(
    barCount: Int,
    phaseRad: Float,
    ampBoost: Float,
    rounded: Boolean,
    primaryColor: Color,
    secondaryColor: Color,
    trackColor: Color
) {
    if (size.width <= 1f || size.height <= 1f || barCount <= 0) return
    val cols = barCount.coerceIn(4, 20)
    val rows = (size.height / 7.5.dp.toPx()).roundToInt().coerceIn(4, 12)
    val hGap = (size.width * 0.22f / cols).coerceIn(2.dp.toPx(), 5.dp.toPx())
    val vGap = 2.dp.toPx()
    val cellW = ((size.width - hGap * (cols - 1)) / cols).coerceAtLeast(3.dp.toPx())
    val cellH = ((size.height - vGap * (rows - 1)) / rows).coerceAtLeast(2.dp.toPx())
    val corner = if (rounded) {
        CornerRadius((minOf(cellW, cellH) * 0.45f), (minOf(cellW, cellH) * 0.45f))
    } else {
        CornerRadius(1.dp.toPx(), 1.dp.toPx())
    }

    for (c in 0 until cols) {
        val x = c * (cellW + hGap)
        val level = sampleVisualizerHarmonic(c, cols, phaseRad, ampBoost)
        val litRows = (level * rows + 0.35f).toInt().coerceIn(1, rows)
        for (r in 0 until rows) {
            val rowFromBottom = r
            val y = size.height - (rowFromBottom + 1) * cellH - rowFromBottom * vGap
            val color = when {
                rowFromBottom == litRows - 1 -> primaryColor
                rowFromBottom < litRows -> primaryColor.copy(alpha = 0.65f + 0.25f * (rowFromBottom.toFloat() / rows))
                else -> trackColor.copy(alpha = 0.45f)
            }
            drawRoundRect(
                color = color,
                topLeft = Offset(x, y),
                size = Size(cellW, cellH),
                cornerRadius = corner
            )
        }
    }
}

private fun DrawScope.drawRadialMeterVisualizer(
    rayCount: Int,
    phaseRad: Float,
    ampBoost: Float,
    rounded: Boolean,
    primaryColor: Color,
    secondaryColor: Color,
    trackColor: Color
) {
    if (size.width <= 1f || size.height <= 1f || rayCount <= 0) return
    val minDim = minOf(size.width, size.height)
    val center = Offset(size.width / 2f, size.height / 2f)
    val innerR = minDim * 0.22f
    val maxOuterR = minDim * 0.48f
    val strokeW = (minDim * 0.055f).coerceIn(2.dp.toPx(), 4.5.dp.toPx())
    val cap = if (rounded) StrokeCap.Round else StrokeCap.Butt

    // Soft core halo
    drawCircle(
        color = trackColor.copy(alpha = 0.55f),
        radius = innerR * 0.86f,
        center = center
    )
    drawCircle(
        color = primaryColor.copy(alpha = 0.32f),
        radius = innerR * (0.58f + 0.16f * sin(phaseRad * 1.6f)),
        center = center
    )

    val stepAngle = (2.0 * PI / rayCount.toDouble()).toFloat()
    for (i in 0 until rayCount) {
        val angle = i * stepAngle - (PI.toFloat() / 2f)
        val level = sampleVisualizerHarmonic(i, rayCount, phaseRad, ampBoost)
        val rayLen = (maxOuterR - innerR) * level
        val start = Offset(
            center.x + cos(angle) * innerR,
            center.y + sin(angle) * innerR
        )
        val end = Offset(
            center.x + cos(angle) * (innerR + rayLen),
            center.y + sin(angle) * (innerR + rayLen)
        )
        drawLine(
            color = if (level > 0.65f) primaryColor else secondaryColor.copy(alpha = 0.85f),
            start = start,
            end = end,
            strokeWidth = strokeW,
            cap = cap
        )
    }

    // If wide rectangular aspect ratio, add subtle symmetrical side pulse accent bars so space feels intentional
    if (size.width > size.height * 1.85f) {
        val sideSpace = (size.width - minDim) * 0.42f
        val sideBars = (sideSpace / 10.dp.toPx()).roundToInt().coerceIn(2, 6)
        val barW = 3.dp.toPx()
        val gap = (sideSpace - sideBars * barW) / (sideBars + 1)
        val corner = if (rounded) CornerRadius(barW / 2f, barW / 2f) else CornerRadius.Zero
        for (i in 0 until sideBars) {
            val level = sampleVisualizerHarmonic(i + 2, sideBars + 4, phaseRad * 1.1f, ampBoost)
            val h = (size.height * 0.66f * level).coerceAtLeast(4.dp.toPx())
            val y = (size.height - h) / 2f
            val leftX = gap + i * (barW + gap)
            val rightX = size.width - leftX - barW
            drawRoundRect(
                color = primaryColor.copy(alpha = 0.6f),
                topLeft = Offset(leftX, y),
                size = Size(barW, h),
                cornerRadius = corner
            )
            drawRoundRect(
                color = primaryColor.copy(alpha = 0.6f),
                topLeft = Offset(rightX, y),
                size = Size(barW, h),
                cornerRadius = corner
            )
        }
    }
}

private fun DrawScope.drawMirroredPulseVisualizer(
    barCount: Int,
    phaseRad: Float,
    ampBoost: Float,
    rounded: Boolean,
    primaryColor: Color,
    secondaryColor: Color,
    trackColor: Color
) {
    if (size.width <= 1f || size.height <= 1f || barCount <= 0) return
    val midY = size.height / 2f
    val gap = (size.width * 0.24f / barCount.coerceAtLeast(1)).coerceIn(2.dp.toPx(), 6.dp.toPx())
    val barW = ((size.width - gap * (barCount - 1)) / barCount).coerceAtLeast(2.dp.toPx())
    val corner = if (rounded) CornerRadius(barW / 2f, barW / 2f) else CornerRadius(1.dp.toPx(), 1.dp.toPx())

    // Subtle centerline horizon
    drawLine(
        color = trackColor,
        start = Offset(0f, midY),
        end = Offset(size.width, midY),
        strokeWidth = 1.5.dp.toPx(),
        cap = StrokeCap.Round
    )

    for (i in 0 until barCount) {
        val x = i * (barW + gap)
        val level = sampleVisualizerHarmonic(i, barCount, phaseRad, ampBoost)
        val halfH = (midY * 0.88f * level).coerceAtLeast(2.dp.toPx())
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(primaryColor, secondaryColor, primaryColor),
                startY = midY - halfH,
                endY = midY + halfH
            ),
            topLeft = Offset(x, midY - halfH),
            size = Size(barW, halfH * 2f),
            cornerRadius = corner
        )
    }
}
