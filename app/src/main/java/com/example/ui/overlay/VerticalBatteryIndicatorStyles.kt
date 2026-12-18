package com.example.ui.overlay

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BatteryIndicatorCategory
import com.example.data.BatteryIndicatorStyle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val VerticalTabularStyle = TextStyle(
    platformStyle = PlatformTextStyle(includeFontPadding = false),
    fontFeatureSettings = "tnum"
)

/**
 * Unscaled (scale = 1.0f) reference width & height (in dp) for each [BatteryIndicatorStyle]
 * when rendered in vertical orientation inside a tall vertical Battery complication (1x2, 1x3, etc.).
 */
internal fun verticalIndicatorReferenceBoxDp(
    style: BatteryIndicatorStyle,
    showPercentage: Boolean
): Pair<Float, Float> {
    return when (style.category) {
        BatteryIndicatorCategory.RINGS -> when (style) {
            BatteryIndicatorStyle.THICK_GAUGE,
            BatteryIndicatorStyle.ORBIT_DIAL,
            BatteryIndicatorStyle.DOUBLE_RING,
            BatteryIndicatorStyle.RADAR_PIE -> 34f to (if (showPercentage) 54f else 32f)
            BatteryIndicatorStyle.EXPRESSIVE_PILL -> 34f to 58f
            BatteryIndicatorStyle.SEMI_ARC -> 36f to 34f
            else -> 34f to 34f
        }
        BatteryIndicatorCategory.CLASSIC -> when (style) {
            BatteryIndicatorStyle.IOS_PILL,
            BatteryIndicatorStyle.SOLID_BLOCK,
            BatteryIndicatorStyle.ICON_INSIDE -> 28f to 54f
            BatteryIndicatorStyle.TEXT_ONLY -> 36f to 42f
            BatteryIndicatorStyle.DEFAULT -> 36f to (if (showPercentage) 48f else 30f)
            else -> 34f to (if (showPercentage) 62f else 42f)
        }
        BatteryIndicatorCategory.CAPSULES -> when (style) {
            BatteryIndicatorStyle.DUAL_BADGE,
            BatteryIndicatorStyle.MICRO_PILLS -> 36f to (if (showPercentage) 58f else 32f)
            BatteryIndicatorStyle.TERMINAL_BRACKET -> 36f to 52f
            else -> 36f to 58f
        }
        BatteryIndicatorCategory.BARS -> when (style) {
            BatteryIndicatorStyle.DUAL_RAIL -> 40f to 52f
            BatteryIndicatorStyle.TEXT_UNDERLINE -> 36f to 56f
            else -> 34f to (if (showPercentage) 62f else 44f)
        }
    }
}

/**
 * Dedicated vertical orientation renderer for all 44 [BatteryIndicatorStyle] header styles
 * when displayed inside a vertical battery complication (e.g., 1x2, 1x3, 1x4, 2x3).
 *
 * Horizontal battery cells, capsules, and meters are rebuilt as true vertical bottom-to-top
 * gauges with positive caps on top and upright readable percentage typography.
 */
@Composable
fun VerticalBatteryIndicatorDisplay(
    percentage: Int,
    isCharging: Boolean,
    style: BatteryIndicatorStyle,
    contentColor: Color,
    accentColor: Color,
    onAccentColor: Color = if (accentColor.luminance() > 0.5f) Color(0xFF141414) else Color.White,
    chargingColor: Color = Color(0xFF4CAF50),
    lowColor: Color = Color(0xFFFF5252),
    showPercentage: Boolean = true,
    sizeScale: Float = 1.0f,
    maxScale: Float = 2.85f,
    heightScale: Float = 1.0f,
    baseFontSize: TextUnit = 12.sp,
    baseFontWeight: FontWeight = FontWeight.Bold,
    iconFirst: Boolean = false,
    modifier: Modifier = Modifier
) {
    val pct = percentage.coerceIn(0, 100)
    val fraction = pct / 100f
    val scale = sizeScale.coerceIn(0.65f, maxScale.coerceAtLeast(0.65f))
    val hScale = heightScale.coerceIn(0.40f, 1.80f)
    val scaledSp = (baseFontSize.value * scale).sp
    val pctText = "$pct%"
    val stateTint = when {
        isCharging -> chargingColor
        pct <= 15 -> lowColor
        else -> contentColor
    }
    val gaugeFillTint = when {
        isCharging -> chargingColor
        pct <= 15 -> lowColor
        else -> accentColor
    }
    val d: (Float) -> Dp = { v -> (v * scale).dp }
    val dh: (Float) -> Dp = { v -> (v * scale * hScale).dp }

    @Composable
    fun PctLabel(
        text: String = pctText,
        sizeFactor: Float = 1f,
        weight: FontWeight = baseFontWeight,
        color: Color = contentColor,
        fontFamily: FontFamily? = null
    ) {
        Text(
            text = text,
            fontSize = (baseFontSize.value * sizeFactor * scale).sp,
            fontWeight = weight,
            fontFamily = fontFamily,
            style = VerticalTabularStyle,
            color = color,
            maxLines = 1
        )
    }

    @Composable
    fun ChargingBolt(sizeDp: Float = 11f, tint: Color = contentColor) {
        Icon(
            imageVector = Icons.Default.Bolt,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(d(sizeDp))
        )
    }

    @Composable
    fun StackedVisualAndPct(
        spacingDp: Float = 5f,
        visual: @Composable () -> Unit,
        extraBelow: (@Composable () -> Unit)? = null
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(d(spacingDp), Alignment.CenterVertically)
        ) {
            if (!iconFirst) {
                visual()
                if (showPercentage) PctLabel()
                extraBelow?.invoke()
            } else {
                if (showPercentage) PctLabel()
                visual()
                extraBelow?.invoke()
            }
        }
    }

    Box(
        modifier = modifier
            .semantics {
                contentDescription = "Battery $pct%${if (isCharging) ", charging" else ""}"
            }
            .testTag("battery_vertical_indicator_${style.id}"),
        contentAlignment = Alignment.Center
    ) {
        when (style) {
            // ── Circular / symmetric rings with percentage already centered inside ──
            BatteryIndicatorStyle.ARC_RING,
            BatteryIndicatorStyle.DASHED_RING,
            BatteryIndicatorStyle.SEMI_ARC,
            BatteryIndicatorStyle.HEX_RING,
            BatteryIndicatorStyle.CLOCK_DIAL,
            BatteryIndicatorStyle.SPLIT_HALVES,
            BatteryIndicatorStyle.DIAMOND_GAUGE -> {
                BatteryIndicatorDisplay(
                    percentage = pct,
                    isCharging = isCharging,
                    style = style,
                    contentColor = contentColor,
                    accentColor = accentColor,
                    onAccentColor = onAccentColor,
                    chargingColor = chargingColor,
                    lowColor = lowColor,
                    showPercentage = showPercentage,
                    sizeScale = scale,
                    maxScale = maxScale,
                    heightScale = hScale,
                    baseFontSize = baseFontSize,
                    baseFontWeight = baseFontWeight,
                    iconFirst = iconFirst
                )
            }

            // ── CLASSIC VERTICAL STYLES ─────────────────────────────────────────────
            BatteryIndicatorStyle.DEFAULT -> {
                StackedVisualAndPct(
                    spacingDp = 4f,
                    visual = {
                        Icon(
                            imageVector = if (isCharging) Icons.Default.BatteryChargingFull else Icons.Default.BatteryFull,
                            contentDescription = null,
                            tint = stateTint,
                            modifier = Modifier.size(dh(19f))
                        )
                    }
                )
            }

            BatteryIndicatorStyle.IOS_PILL -> {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(d(2.5f))
                ) {
                    // Positive terminal nub on TOP
                    Box(
                        modifier = Modifier
                            .width(d(8.5f))
                            .height(d(2.6f))
                            .clip(RoundedCornerShape(topStart = d(2f), topEnd = d(2f)))
                            .background(contentColor.copy(alpha = 0.55f))
                    )
                    val cellW = d(19f)
                    val cellH = dh(34f)
                    Box(
                        modifier = Modifier
                            .width(cellW)
                            .height(cellH),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.matchParentSize()) {
                            val r = size.width * 0.34f
                            drawRoundRect(
                                color = contentColor.copy(alpha = 0.24f),
                                cornerRadius = CornerRadius(r, r)
                            )
                            val fillH = (size.height * fraction).coerceAtLeast(if (pct > 0) size.width * 0.36f else 0f)
                            if (fillH > 0f) {
                                clipRect(top = size.height - fillH) {
                                    drawRoundRect(
                                        color = gaugeFillTint,
                                        cornerRadius = CornerRadius(r, r)
                                    )
                                }
                            }
                        }
                        if (showPercentage) {
                            PctLabel(
                                text = "$pct",
                                sizeFactor = 0.78f,
                                weight = FontWeight.ExtraBold,
                                color = if (fraction > 0.52f) onAccentColor else contentColor
                            )
                        } else if (isCharging) {
                            ChargingBolt(
                                sizeDp = 11f,
                                tint = if (fraction > 0.52f) onAccentColor else contentColor
                            )
                        }
                    }
                    if (isCharging && showPercentage) {
                        ChargingBolt(sizeDp = 11.5f)
                    }
                }
            }

            BatteryIndicatorStyle.VERTICAL_TUBE -> {
                StackedVisualAndPct(
                    spacingDp = 5f,
                    visual = {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                modifier = Modifier
                                    .width(d(7.5f))
                                    .height(d(2.5f))
                                    .clip(RoundedCornerShape(topStart = d(1.5f), topEnd = d(1.5f)))
                                    .background(contentColor.copy(alpha = 0.65f))
                            )
                            Box(
                                modifier = Modifier
                                    .width(d(15f))
                                    .height(dh(28f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(modifier = Modifier.matchParentSize()) {
                                    val r = size.width * 0.30f
                                    drawRoundRect(
                                        color = contentColor.copy(alpha = 0.24f),
                                        cornerRadius = CornerRadius(r, r)
                                    )
                                    val pad = 1.8.dp.toPx() * scale
                                    val innerW = (size.width - pad * 2).coerceAtLeast(1f)
                                    val innerMaxH = (size.height - pad * 2).coerceAtLeast(1f)
                                    val fillH = innerMaxH * fraction
                                    if (fillH > 0f) {
                                        drawRoundRect(
                                            color = gaugeFillTint,
                                            topLeft = Offset(pad, pad + (innerMaxH - fillH)),
                                            size = Size(innerW, fillH),
                                            cornerRadius = CornerRadius(r * 0.6f, r * 0.6f)
                                        )
                                    }
                                }
                                if (isCharging) {
                                    ChargingBolt(
                                        sizeDp = 10f,
                                        tint = if (fraction > 0.45f) onAccentColor else contentColor
                                    )
                                }
                            }
                        }
                    }
                )
            }

            BatteryIndicatorStyle.SOLID_BLOCK -> {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(d(2f))
                ) {
                    Box(
                        modifier = Modifier
                            .width(d(9f))
                            .height(d(2.6f))
                            .clip(RoundedCornerShape(topStart = d(1.5f), topEnd = d(1.5f)))
                            .background(contentColor.copy(alpha = 0.65f))
                    )
                    Box(
                        modifier = Modifier
                            .width(d(22f))
                            .height(dh(36f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.matchParentSize()) {
                            val r = 4.dp.toPx() * scale
                            drawRoundRect(
                                color = contentColor.copy(alpha = 0.24f),
                                cornerRadius = CornerRadius(r, r)
                            )
                            val fillH = (size.height * fraction).coerceAtLeast(0f)
                            if (fillH > 0f) {
                                clipRect(top = size.height - fillH) {
                                    drawRoundRect(
                                        color = gaugeFillTint,
                                        cornerRadius = CornerRadius(r, r)
                                    )
                                }
                            }
                        }
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(d(1.5f))
                        ) {
                            if (isCharging) {
                                ChargingBolt(
                                    sizeDp = 10f,
                                    tint = if (fraction > 0.55f) onAccentColor else contentColor
                                )
                            }
                            if (showPercentage) {
                                PctLabel(
                                    text = "$pct%",
                                    sizeFactor = 0.72f,
                                    weight = FontWeight.Bold,
                                    color = if (fraction > 0.48f) onAccentColor else contentColor
                                )
                            }
                        }
                    }
                }
            }

            BatteryIndicatorStyle.HORIZONTAL_CELL -> {
                StackedVisualAndPct(
                    spacingDp = 5f,
                    visual = {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(d(1.6f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(d(7f))
                                    .height(d(2.2f))
                                    .clip(RoundedCornerShape(topStart = d(1.5f), topEnd = d(1.5f)))
                                    .background(contentColor.copy(alpha = 0.6f))
                            )
                            Box(
                                modifier = Modifier
                                    .width(d(15.5f))
                                    .height(dh(27f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(modifier = Modifier.matchParentSize()) {
                                    val r = size.width * 0.28f
                                    drawRoundRect(
                                        color = contentColor.copy(alpha = 0.24f),
                                        cornerRadius = CornerRadius(r, r)
                                    )
                                    val pad = 2.dp.toPx() * scale
                                    val maxFillH = (size.height - pad * 2f).coerceAtLeast(1f)
                                    val fillH = maxFillH * fraction
                                    if (fillH > 0f) {
                                        drawRoundRect(
                                            color = gaugeFillTint,
                                            topLeft = Offset(pad, pad + (maxFillH - fillH)),
                                            size = Size((size.width - pad * 2f).coerceAtLeast(1f), fillH),
                                            cornerRadius = CornerRadius(r * 0.6f, r * 0.6f)
                                        )
                                    }
                                }
                                if (isCharging) {
                                    ChargingBolt(
                                        sizeDp = 9.5f,
                                        tint = if (fraction > 0.45f) onAccentColor else contentColor
                                    )
                                }
                            }
                        }
                    }
                )
            }

            BatteryIndicatorStyle.SEGMENTED_CELL -> {
                StackedVisualAndPct(
                    spacingDp = 5f,
                    visual = {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(d(1.6f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(d(7.2f))
                                    .height(d(2.2f))
                                    .clip(RoundedCornerShape(topStart = d(1.5f), topEnd = d(1.5f)))
                                    .background(contentColor.copy(alpha = 0.62f))
                            )
                            Canvas(
                                modifier = Modifier
                                    .width(d(16f))
                                    .height(dh(28f))
                            ) {
                                val r = 3.dp.toPx() * scale
                                drawRoundRect(
                                    color = contentColor.copy(alpha = 0.22f),
                                    cornerRadius = CornerRadius(r, r)
                                )
                                val pad = 2.2.dp.toPx() * scale
                                val gap = 1.5.dp.toPx() * scale
                                val cellW = (size.width - pad * 2f).coerceAtLeast(1f)
                                val cellH = ((size.height - pad * 2f - gap * 3f) / 4f).coerceAtLeast(1f)
                                val litCells = ((pct + 12) / 25).coerceIn(if (pct > 0) 1 else 0, 4)
                                // Fill bottom-to-top
                                for (i in 0 until 4) {
                                    val fromBottom = 3 - i
                                    val isLit = fromBottom < litCells
                                    drawRoundRect(
                                        color = if (isLit) gaugeFillTint else contentColor.copy(alpha = 0.18f),
                                        topLeft = Offset(pad, pad + i * (cellH + gap)),
                                        size = Size(cellW, cellH),
                                        cornerRadius = CornerRadius(1.2.dp.toPx() * scale, 1.2.dp.toPx() * scale)
                                    )
                                }
                            }
                        }
                    },
                    extraBelow = if (isCharging) ({ ChargingBolt(sizeDp = 10.5f) }) else null
                )
            }

            BatteryIndicatorStyle.RETRO_CELL -> {
                StackedVisualAndPct(
                    spacingDp = 5f,
                    visual = {
                        Canvas(
                            modifier = Modifier
                                .width(d(16.5f))
                                .height(dh(29f))
                        ) {
                            val c = 2.6.dp.toPx() * scale
                            val nubH = 2.4.dp.toPx() * scale
                            val w = size.width
                            val bodyTop = nubH
                            val h = size.height
                            val path = Path().apply {
                                moveTo(w * 0.28f, 0f)
                                lineTo(w * 0.72f, 0f)
                                lineTo(w * 0.72f, bodyTop)
                                lineTo(w - c, bodyTop)
                                lineTo(w, bodyTop + c)
                                lineTo(w, h - c)
                                lineTo(w - c, h)
                                lineTo(c, h)
                                lineTo(0f, h - c)
                                lineTo(0f, bodyTop + c)
                                lineTo(c, bodyTop)
                                lineTo(w * 0.28f, bodyTop)
                                close()
                            }
                            drawPath(path = path, color = contentColor.copy(alpha = 0.24f))
                            val padX = 2.6.dp.toPx() * scale
                            val padY = 2.8.dp.toPx() * scale
                            val usableH = (h - bodyTop - padY * 2f).coerceAtLeast(2f)
                            val bars = 6
                            val lit = ((pct * bars + 50) / 100).coerceIn(if (pct > 0) 1 else 0, bars)
                            val gap = usableH * 0.08f
                            val barH = ((usableH - gap * (bars - 1)) / bars).coerceAtLeast(1f)
                            for (i in 0 until bars) {
                                val fromBottom = (bars - 1) - i
                                drawRect(
                                    color = if (fromBottom < lit) gaugeFillTint else contentColor.copy(alpha = 0.20f),
                                    topLeft = Offset(padX, bodyTop + padY + i * (barH + gap)),
                                    size = Size((w - padX * 2f).coerceAtLeast(1f), barH)
                                )
                            }
                        }
                    },
                    extraBelow = if (isCharging) ({ ChargingBolt(sizeDp = 10.5f) }) else null
                )
            }

            BatteryIndicatorStyle.VERTICAL_SPLIT -> {
                StackedVisualAndPct(
                    spacingDp = 5f,
                    visual = {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                modifier = Modifier
                                    .width(d(7f))
                                    .height(d(2.2f))
                                    .clip(RoundedCornerShape(topStart = d(1.2f), topEnd = d(1.2f)))
                                    .background(contentColor.copy(alpha = 0.6f))
                            )
                            Box(
                                modifier = Modifier
                                    .width(d(15.5f))
                                    .height(dh(27f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(modifier = Modifier.matchParentSize()) {
                                    val r = size.width * 0.26f
                                    drawRoundRect(
                                        color = contentColor.copy(alpha = 0.24f),
                                        cornerRadius = CornerRadius(r, r)
                                    )
                                    val fillH = size.height * fraction
                                    if (fillH > 0f) {
                                        clipRect(top = size.height - fillH) {
                                            drawRoundRect(
                                                color = gaugeFillTint,
                                                cornerRadius = CornerRadius(r, r)
                                            )
                                        }
                                        if (pct in 5..95) {
                                            val y = size.height - fillH
                                            drawLine(
                                                color = onAccentColor.copy(alpha = 0.5f),
                                                start = Offset(0f, y),
                                                end = Offset(size.width, y),
                                                strokeWidth = 1.2.dp.toPx() * scale
                                            )
                                        }
                                    }
                                }
                                if (isCharging) {
                                    ChargingBolt(
                                        sizeDp = 9.5f,
                                        tint = if (fraction > 0.45f) onAccentColor else contentColor
                                    )
                                }
                            }
                        }
                    }
                )
            }

            BatteryIndicatorStyle.ICON_INSIDE -> {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(d(2.5f))
                ) {
                    Box(
                        modifier = Modifier
                            .width(d(8.5f))
                            .height(d(2.6f))
                            .clip(RoundedCornerShape(topStart = d(1.4f), topEnd = d(1.4f)))
                            .background(contentColor.copy(alpha = 0.65f))
                    )
                    Box(
                        modifier = Modifier
                            .width(d(21f))
                            .height(dh(32f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.matchParentSize()) {
                            val r = 3.8.dp.toPx() * scale
                            drawRoundRect(
                                color = contentColor.copy(alpha = 0.24f),
                                cornerRadius = CornerRadius(r, r)
                            )
                            val fillH = size.height * fraction
                            if (fillH > 0f) {
                                clipRect(top = size.height - fillH) {
                                    drawRoundRect(
                                        color = gaugeFillTint,
                                        cornerRadius = CornerRadius(r, r)
                                    )
                                }
                            }
                        }
                        if (showPercentage) {
                            PctLabel(
                                text = "$pct",
                                sizeFactor = 0.76f,
                                weight = FontWeight.Black,
                                color = if (fraction > 0.45f) onAccentColor else contentColor
                            )
                        } else if (isCharging) {
                            ChargingBolt(
                                sizeDp = 11f,
                                tint = if (fraction > 0.45f) onAccentColor else contentColor
                            )
                        }
                    }
                    if (isCharging && showPercentage) {
                        ChargingBolt(sizeDp = 11.5f)
                    }
                }
            }

            BatteryIndicatorStyle.SLANT_CELL -> {
                StackedVisualAndPct(
                    spacingDp = 5f,
                    visual = {
                        Canvas(
                            modifier = Modifier
                                .width(d(16.5f))
                                .height(dh(30f))
                        ) {
                            val skewY = 3.6.dp.toPx() * scale
                            val nubH = 2.4.dp.toPx() * scale
                            val nubGap = 1.6.dp.toPx() * scale
                            val w = size.width
                            val bodyTop = nubH + nubGap
                            val bodyH = (size.height - bodyTop - skewY).coerceAtLeast(4f)
                            val bodyPath = Path().apply {
                                moveTo(0f, bodyTop + skewY)
                                lineTo(w, bodyTop)
                                lineTo(w, bodyTop + bodyH)
                                lineTo(0f, bodyTop + bodyH + skewY)
                                close()
                            }
                            drawPath(path = bodyPath, color = contentColor.copy(alpha = 0.24f))
                            val totalBodyBottom = bodyTop + bodyH + skewY
                            val fillTop = totalBodyBottom - (bodyH + skewY) * fraction
                            if (fraction > 0f) {
                                clipRect(top = fillTop) {
                                    drawPath(path = bodyPath, color = gaugeFillTint)
                                }
                            }
                            // Slanted positive nub on TOP
                            val nubLeftX = w * 0.25f
                            val nubRightX = w * 0.75f
                            val nubSlopeL = skewY * (1f - nubLeftX / w)
                            val nubSlopeR = skewY * (1f - nubRightX / w)
                            val nubPath = Path().apply {
                                moveTo(nubLeftX, nubSlopeL)
                                lineTo(nubRightX, nubSlopeR)
                                lineTo(nubRightX, nubSlopeR + nubH)
                                lineTo(nubLeftX, nubSlopeL + nubH)
                                close()
                            }
                            drawPath(path = nubPath, color = contentColor.copy(alpha = 0.65f))
                        }
                    },
                    extraBelow = if (isCharging) ({ ChargingBolt(sizeDp = 10.5f) }) else null
                )
            }

            BatteryIndicatorStyle.DETACHED_CAP -> {
                StackedVisualAndPct(
                    spacingDp = 5f,
                    visual = {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(d(2.6f))
                        ) {
                            // Floating detached capsule terminal cap on TOP
                            Box(
                                modifier = Modifier
                                    .width(d(7.6f))
                                    .height(d(2.6f))
                                    .clip(CircleShape)
                                    .background(gaugeFillTint)
                            )
                            Box(
                                modifier = Modifier
                                    .width(d(16f))
                                    .height(dh(27f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(modifier = Modifier.matchParentSize()) {
                                    val r = size.width * 0.36f
                                    val pad = 2.dp.toPx() * scale
                                    val innerW = (size.width - pad * 2f).coerceAtLeast(1f)
                                    val innerH = (size.height - pad * 2f).coerceAtLeast(1f)
                                    drawRoundRect(
                                        color = contentColor.copy(alpha = 0.24f),
                                        cornerRadius = CornerRadius(r, r)
                                    )
                                    val fillH = (innerH * fraction).coerceAtLeast(0f)
                                    if (fillH > 0f) {
                                        drawRoundRect(
                                            color = gaugeFillTint,
                                            topLeft = Offset(pad, pad + (innerH - fillH)),
                                            size = Size(innerW, fillH),
                                            cornerRadius = CornerRadius(r * 0.55f, r * 0.55f)
                                        )
                                    }
                                }
                                if (isCharging) {
                                    ChargingBolt(
                                        sizeDp = 9.5f,
                                        tint = if (fraction > 0.45f) onAccentColor else contentColor
                                    )
                                }
                            }
                        }
                    }
                )
            }

            BatteryIndicatorStyle.TEXT_ONLY -> {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(d(4f))
                ) {
                    if (isCharging) {
                        ChargingBolt(
                            sizeDp = 13f,
                            tint = if (pct <= 15) lowColor else contentColor
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(dh(5.2f))
                                .clip(CircleShape)
                                .background(gaugeFillTint)
                        )
                    }
                    PctLabel(
                        text = if (showPercentage) pctText else "$pct",
                        sizeFactor = 1.05f * hScale.coerceIn(0.70f, 1.35f),
                        weight = FontWeight.ExtraBold,
                        color = if (pct <= 15) lowColor else contentColor
                    )
                }
            }

            // ── CAPSULES VERTICAL STYLES ────────────────────────────────────────────
            BatteryIndicatorStyle.SOLID_PILL -> {
                Column(
                    modifier = Modifier
                        .heightIn(min = dh(42f))
                        .clip(CircleShape)
                        .background(gaugeFillTint)
                        .padding(horizontal = d(6.5f), vertical = dh(9.5f)),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(d(4.5f), Alignment.CenterVertically)
                ) {
                    Icon(
                        imageVector = if (isCharging) Icons.Default.Bolt else Icons.Default.BatteryFull,
                        contentDescription = null,
                        tint = onAccentColor,
                        modifier = Modifier.size(d(14f))
                    )
                    if (showPercentage) {
                        PctLabel(text = "$pct%", sizeFactor = 0.85f, color = onAccentColor)
                    }
                }
            }

            BatteryIndicatorStyle.OUTLINE_CAPSULE -> {
                Column(
                    modifier = Modifier
                        .heightIn(min = dh(42f))
                        .clip(CircleShape)
                        .border(d(1.3f), gaugeFillTint.copy(alpha = 0.85f), CircleShape)
                        .padding(horizontal = d(6.5f), vertical = dh(9.5f)),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(d(4.5f), Alignment.CenterVertically)
                ) {
                    Icon(
                        imageVector = if (isCharging) Icons.Default.Bolt else Icons.Default.BatteryFull,
                        contentDescription = null,
                        tint = if (isCharging) contentColor else if (pct <= 15) lowColor else accentColor,
                        modifier = Modifier.size(d(14f))
                    )
                    if (showPercentage) {
                        PctLabel(text = "$pct%", sizeFactor = 0.85f)
                    }
                }
            }

            BatteryIndicatorStyle.DUAL_BADGE -> {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(d(2.5f))
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(topStart = d(10f), topEnd = d(10f), bottomStart = d(3f), bottomEnd = d(3f)))
                            .background(gaugeFillTint)
                            .padding(horizontal = d(8f), vertical = dh(6f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isCharging) Icons.Default.Bolt else Icons.Default.BatteryFull,
                            contentDescription = null,
                            tint = onAccentColor,
                            modifier = Modifier.size(d(13.5f))
                        )
                    }
                    if (showPercentage) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(topStart = d(3f), topEnd = d(3f), bottomStart = d(10f), bottomEnd = d(10f)))
                                .background(contentColor.copy(alpha = 0.14f))
                                .padding(horizontal = d(6f), vertical = dh(5.5f)),
                            contentAlignment = Alignment.Center
                        ) {
                            PctLabel(text = "$pct%", sizeFactor = 0.84f)
                        }
                    }
                }
            }

            BatteryIndicatorStyle.DOT_INDICATOR -> {
                Column(
                    modifier = Modifier
                        .heightIn(min = dh(42f))
                        .clip(CircleShape)
                        .background(contentColor.copy(alpha = 0.13f))
                        .padding(horizontal = d(6.5f), vertical = dh(9f)),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(d(5.5f), Alignment.CenterVertically)
                ) {
                    Box(
                        modifier = Modifier
                            .size(d(11f))
                            .clip(CircleShape)
                            .background(gaugeFillTint.copy(alpha = 0.28f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(d(6f))
                                .clip(CircleShape)
                                .background(gaugeFillTint)
                        )
                    }
                    if (showPercentage) {
                        PctLabel(text = "$pct%", sizeFactor = 0.85f)
                    }
                    if (isCharging) {
                        ChargingBolt(sizeDp = 11.5f)
                    }
                }
            }

            BatteryIndicatorStyle.PERCENT_CHIP -> {
                Column(
                    modifier = Modifier
                        .heightIn(min = dh(42f))
                        .clip(RoundedCornerShape(d(8f)))
                        .background(contentColor.copy(alpha = 0.11f))
                        .padding(bottom = dh(7f)),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(d(5f))
                ) {
                    // Top horizontal accent ribbon bar (vertical transposition of left bar)
                    Box(
                        modifier = Modifier
                            .width(d(26f))
                            .height(dh(3.8f))
                            .background(gaugeFillTint)
                    )
                    if (showPercentage) {
                        PctLabel(text = "$pct%", sizeFactor = 0.86f)
                    }
                    Icon(
                        imageVector = if (isCharging) Icons.Default.Bolt else Icons.Default.BatteryFull,
                        contentDescription = null,
                        tint = if (isCharging) contentColor else gaugeFillTint,
                        modifier = Modifier.size(d(13f))
                    )
                }
            }

            BatteryIndicatorStyle.LEAF_BADGE -> {
                val leafShape = RoundedCornerShape(
                    topStart = d(11f),
                    topEnd = d(3f),
                    bottomEnd = d(11f),
                    bottomStart = d(3f)
                )
                Column(
                    modifier = Modifier
                        .clip(leafShape)
                        .background(gaugeFillTint.copy(alpha = 0.18f))
                        .border(d(1f), gaugeFillTint.copy(alpha = 0.65f), leafShape)
                        .padding(horizontal = d(6.5f), vertical = dh(8.5f)),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(d(5.5f))
                ) {
                    Canvas(
                        modifier = Modifier
                            .width(d(5f))
                            .height(dh(16f))
                    ) {
                        val r = size.width / 2f
                        drawRoundRect(
                            color = contentColor.copy(alpha = 0.25f),
                            cornerRadius = CornerRadius(r, r)
                        )
                        val fillH = size.height * fraction
                        if (fillH > 0f) {
                            drawRoundRect(
                                color = gaugeFillTint,
                                topLeft = Offset(0f, size.height - fillH),
                                size = Size(size.width, fillH),
                                cornerRadius = CornerRadius(r, r)
                            )
                        }
                    }
                    if (showPercentage) {
                        PctLabel(text = "$pct%", sizeFactor = 0.84f)
                    }
                    if (isCharging) {
                        ChargingBolt(sizeDp = 10.5f)
                    }
                }
            }

            BatteryIndicatorStyle.TERMINAL_BRACKET -> {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(dh(3f))
                ) {
                    // Top monospace cap bracket
                    Canvas(modifier = Modifier.width(d(22f)).height(dh(5f))) {
                        val sw = 1.8.dp.toPx() * scale
                        val path = Path().apply {
                            moveTo(sw / 2f, size.height)
                            lineTo(sw / 2f, sw / 2f)
                            lineTo(size.width - sw / 2f, sw / 2f)
                            lineTo(size.width - sw / 2f, size.height)
                        }
                        drawPath(path, color = gaugeFillTint, style = Stroke(width = sw, cap = StrokeCap.Round))
                    }
                    if (isCharging) {
                        ChargingBolt(sizeDp = 10.5f)
                    }
                    PctLabel(
                        text = if (showPercentage) "$pct%" else "${(fraction * 10).toInt()}/10",
                        sizeFactor = 0.86f,
                        fontFamily = FontFamily.Monospace
                    )
                    // Bottom monospace cap bracket
                    Canvas(modifier = Modifier.width(d(22f)).height(dh(5f))) {
                        val sw = 1.8.dp.toPx() * scale
                        val path = Path().apply {
                            moveTo(sw / 2f, 0f)
                            lineTo(sw / 2f, size.height - sw / 2f)
                            lineTo(size.width - sw / 2f, size.height - sw / 2f)
                            lineTo(size.width - sw / 2f, 0f)
                        }
                        drawPath(path, color = gaugeFillTint, style = Stroke(width = sw, cap = StrokeCap.Round))
                    }
                }
            }

            BatteryIndicatorStyle.SPLIT_VALUE -> {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(d(3.5f))
                ) {
                    if (showPercentage) {
                        PctLabel(text = "$pct", sizeFactor = 1.12f, weight = FontWeight.Black)
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(d(4f))
                    ) {
                        PctLabel(
                            text = if (isCharging) "⚡" else "%",
                            sizeFactor = 0.70f,
                            color = if (isCharging) contentColor else gaugeFillTint
                        )
                        Box(
                            modifier = Modifier
                                .width(d(3.4f))
                                .height(dh(16f))
                                .clip(CircleShape)
                                .background(contentColor.copy(alpha = 0.22f)),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(d(3.4f))
                                    .height(dh(16f * fraction))
                                    .clip(CircleShape)
                                    .background(gaugeFillTint)
                            )
                        }
                    }
                }
            }

            BatteryIndicatorStyle.PROGRESS_PILL -> {
                Box(
                    modifier = Modifier
                        .heightIn(min = dh(42f))
                        .clip(CircleShape)
                        .border(d(1.1f), gaugeFillTint.copy(alpha = 0.78f), CircleShape)
                        .background(contentColor.copy(alpha = 0.11f)),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.matchParentSize()) {
                        val h = size.height * fraction
                        if (h > 0f) {
                            val topY = size.height - h
                            drawRect(
                                color = gaugeFillTint.copy(alpha = 0.30f),
                                topLeft = Offset(0f, topY),
                                size = Size(size.width, h)
                            )
                            drawLine(
                                color = gaugeFillTint,
                                start = Offset(0f, topY),
                                end = Offset(size.width, topY),
                                strokeWidth = 2.dp.toPx() * scale
                            )
                        }
                    }
                    Column(
                        modifier = Modifier.padding(horizontal = d(6.5f), vertical = dh(9.5f)),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(d(4.5f))
                    ) {
                        Icon(
                            imageVector = if (isCharging) Icons.Default.Bolt else Icons.Default.BatteryFull,
                            contentDescription = null,
                            tint = if (isCharging) contentColor else gaugeFillTint,
                            modifier = Modifier.size(d(13f))
                        )
                        if (showPercentage) {
                            PctLabel(text = "$pct%", sizeFactor = 0.84f)
                        }
                    }
                }
            }

            BatteryIndicatorStyle.HEX_TAG -> {
                Box(contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.matchParentSize()) {
                        val cut = 5.dp.toPx() * scale
                        val w = size.width
                        val h = size.height
                        val p = Path().apply {
                            moveTo(cut, 0f)
                            lineTo(w - cut, 0f)
                            lineTo(w, cut)
                            lineTo(w, h - cut)
                            lineTo(w - cut, h)
                            lineTo(cut, h)
                            lineTo(0f, h - cut)
                            lineTo(0f, cut)
                            close()
                        }
                        drawPath(p, color = gaugeFillTint.copy(alpha = 0.16f))
                        drawPath(p, color = gaugeFillTint.copy(alpha = 0.85f), style = Stroke(width = 1.2.dp.toPx() * scale))
                    }
                    Column(
                        modifier = Modifier.padding(horizontal = d(6.5f), vertical = dh(9f)),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(d(4.5f))
                    ) {
                        Box(
                            modifier = Modifier
                                .width(d(3.8f))
                                .height(dh(15f))
                                .clip(CircleShape)
                                .background(contentColor.copy(alpha = 0.22f)),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(d(3.8f))
                                    .height(dh(15f * fraction))
                                    .clip(CircleShape)
                                    .background(gaugeFillTint)
                            )
                        }
                        if (showPercentage) {
                            PctLabel(text = "$pct%", sizeFactor = 0.84f)
                        }
                        if (isCharging) {
                            ChargingBolt(sizeDp = 10.5f)
                        }
                    }
                }
            }

            BatteryIndicatorStyle.MICRO_PILLS -> {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(d(4.5f))
                ) {
                    Box(
                        modifier = Modifier
                            .size(dh(19f))
                            .clip(CircleShape)
                            .background(gaugeFillTint),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isCharging) Icons.Default.Bolt else Icons.Default.BatteryFull,
                            contentDescription = null,
                            tint = onAccentColor,
                            modifier = Modifier.size(d(11.5f))
                        )
                    }
                    if (showPercentage) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .border(d(1.1f), gaugeFillTint.copy(alpha = 0.65f), CircleShape)
                                .padding(horizontal = d(6f), vertical = dh(2.8f)),
                            contentAlignment = Alignment.Center
                        ) {
                            PctLabel(text = "$pct%", sizeFactor = 0.82f)
                        }
                    }
                }
            }

            BatteryIndicatorStyle.GLASS_CHIP -> {
                Column(
                    modifier = Modifier
                        .heightIn(min = dh(42f))
                        .clip(CircleShape)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    contentColor.copy(alpha = 0.18f),
                                    contentColor.copy(alpha = 0.08f)
                                )
                            )
                        )
                        .border(
                            width = d(1.1f),
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.55f),
                                    gaugeFillTint.copy(alpha = 0.70f)
                                )
                            ),
                            shape = CircleShape
                        )
                        .padding(horizontal = d(6.5f), vertical = dh(9.5f)),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(d(5.5f), Alignment.CenterVertically)
                ) {
                    Box(
                        modifier = Modifier
                            .size(d(8f))
                            .clip(CircleShape)
                            .background(gaugeFillTint)
                    )
                    if (showPercentage) {
                        PctLabel(text = "$pct%", sizeFactor = 0.84f, weight = FontWeight.SemiBold)
                    }
                    if (isCharging) {
                        ChargingBolt(sizeDp = 10.5f)
                    }
                }
            }

            // ── RINGS PAIRED STYLES (STACKED VERTICALLY) ────────────────────────────
            BatteryIndicatorStyle.THICK_GAUGE -> {
                StackedVisualAndPct(
                    spacingDp = 5f,
                    visual = {
                        Box(modifier = Modifier.size(dh(22f)), contentAlignment = Alignment.Center) {
                            Canvas(modifier = Modifier.matchParentSize()) {
                                val sw = 3.8.dp.toPx() * scale
                                val pad = sw / 2f
                                drawArc(
                                    color = contentColor.copy(alpha = 0.20f),
                                    startAngle = -90f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    topLeft = Offset(pad, pad),
                                    size = Size(size.width - sw, size.height - sw),
                                    style = Stroke(width = sw, cap = StrokeCap.Round)
                                )
                                drawArc(
                                    color = gaugeFillTint,
                                    startAngle = -90f,
                                    sweepAngle = 360f * fraction,
                                    useCenter = false,
                                    topLeft = Offset(pad, pad),
                                    size = Size(size.width - sw, size.height - sw),
                                    style = Stroke(width = sw, cap = StrokeCap.Round)
                                )
                            }
                            if (isCharging) ChargingBolt(sizeDp = 10f)
                        }
                    }
                )
            }

            BatteryIndicatorStyle.ORBIT_DIAL -> {
                StackedVisualAndPct(
                    spacingDp = 5f,
                    visual = {
                        Box(modifier = Modifier.size(dh(23f)), contentAlignment = Alignment.Center) {
                            Canvas(modifier = Modifier.matchParentSize()) {
                                val sw = 1.8.dp.toPx() * scale
                                val r = (size.minDimension / 2f) - 2.8.dp.toPx() * scale
                                val cx = size.width / 2f
                                val cy = size.height / 2f
                                drawCircle(
                                    color = contentColor.copy(alpha = 0.24f),
                                    radius = r,
                                    style = Stroke(width = sw)
                                )
                                val rad = ((-90f + 360f * fraction) * PI / 180.0)
                                val dotCenter = Offset(
                                    x = cx + cos(rad).toFloat() * r,
                                    y = cy + sin(rad).toFloat() * r
                                )
                                drawArc(
                                    color = gaugeFillTint.copy(alpha = 0.7f),
                                    startAngle = -90f,
                                    sweepAngle = 360f * fraction,
                                    useCenter = false,
                                    topLeft = Offset(cx - r, cy - r),
                                    size = Size(r * 2f, r * 2f),
                                    style = Stroke(width = sw, cap = StrokeCap.Round)
                                )
                                drawCircle(
                                    color = gaugeFillTint,
                                    radius = 3.dp.toPx() * scale,
                                    center = dotCenter
                                )
                            }
                            if (isCharging) ChargingBolt(sizeDp = 9.5f)
                        }
                    }
                )
            }

            BatteryIndicatorStyle.EXPRESSIVE_PILL -> {
                val exprShape = RoundedCornerShape(
                    topStart = d(14f),
                    topEnd = d(4f),
                    bottomEnd = d(14f),
                    bottomStart = d(4f)
                )
                Column(
                    modifier = Modifier
                        .clip(exprShape)
                        .background(gaugeFillTint.copy(alpha = 0.16f))
                        .border(d(1.1f), gaugeFillTint.copy(alpha = 0.75f), exprShape)
                        .padding(horizontal = d(6.5f), vertical = dh(9f)),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(d(5.5f))
                ) {
                    Canvas(
                        modifier = Modifier
                            .width(d(5.5f))
                            .height(dh(16f))
                    ) {
                        val r = size.width / 2f
                        drawRoundRect(
                            color = contentColor.copy(alpha = 0.22f),
                            cornerRadius = CornerRadius(r, r)
                        )
                        val fillH = size.height * fraction
                        if (fillH > 0f) {
                            drawRoundRect(
                                color = gaugeFillTint,
                                topLeft = Offset(0f, size.height - fillH),
                                size = Size(size.width, fillH),
                                cornerRadius = CornerRadius(r, r)
                            )
                        }
                    }
                    if (showPercentage) {
                        PctLabel(text = "$pct%", sizeFactor = 0.84f, weight = FontWeight.ExtraBold)
                    }
                    if (isCharging) {
                        ChargingBolt(sizeDp = 10.5f)
                    }
                }
            }

            BatteryIndicatorStyle.DOUBLE_RING -> {
                StackedVisualAndPct(
                    spacingDp = 5f,
                    visual = {
                        Box(modifier = Modifier.size(dh(22.5f)), contentAlignment = Alignment.Center) {
                            Canvas(modifier = Modifier.matchParentSize()) {
                                val outerSw = 2.2.dp.toPx() * scale
                                val padOuter = outerSw / 2f
                                drawArc(
                                    color = contentColor.copy(alpha = 0.20f),
                                    startAngle = -90f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    topLeft = Offset(padOuter, padOuter),
                                    size = Size(size.width - outerSw, size.height - outerSw),
                                    style = Stroke(width = outerSw, cap = StrokeCap.Round)
                                )
                                drawArc(
                                    color = gaugeFillTint,
                                    startAngle = -90f,
                                    sweepAngle = 360f * fraction,
                                    useCenter = false,
                                    topLeft = Offset(padOuter, padOuter),
                                    size = Size(size.width - outerSw, size.height - outerSw),
                                    style = Stroke(width = outerSw, cap = StrokeCap.Round)
                                )
                                val inset = (5.dp.toPx() * scale * hScale).coerceAtMost(size.minDimension * 0.35f)
                                val innerSw = 1.6.dp.toPx() * scale
                                drawArc(
                                    color = gaugeFillTint.copy(alpha = 0.45f),
                                    startAngle = -90f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    topLeft = Offset(inset, inset),
                                    size = Size(size.width - inset * 2f, size.height - inset * 2f),
                                    style = Stroke(width = innerSw)
                                )
                            }
                            if (isCharging) ChargingBolt(sizeDp = 9f)
                        }
                    }
                )
            }

            BatteryIndicatorStyle.RADAR_PIE -> {
                StackedVisualAndPct(
                    spacingDp = 5f,
                    visual = {
                        Canvas(modifier = Modifier.size(dh(20.5f))) {
                            drawCircle(color = contentColor.copy(alpha = 0.20f))
                            drawArc(
                                color = gaugeFillTint,
                                startAngle = -90f,
                                sweepAngle = 360f * fraction,
                                useCenter = true
                            )
                        }
                    },
                    extraBelow = if (isCharging) ({ ChargingBolt(sizeDp = 10.5f) }) else null
                )
            }

            // ── BARS / METERS VERTICAL STYLES (BOTTOM-TO-TOP) ──────────────────────
            BatteryIndicatorStyle.SEGMENTED_BAR -> {
                StackedVisualAndPct(
                    spacingDp = 5.5f,
                    visual = {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(dh(2.4f))
                        ) {
                            val barCount = 5
                            val filledBars = ((pct + 10) / 20).coerceIn(if (pct > 0) 1 else 0, barCount)
                            for (i in 0 until barCount) {
                                val fromBottom = (barCount - 1) - i
                                val w = d(8.5f + fromBottom * 2.4f)
                                Box(
                                    modifier = Modifier
                                        .width(w)
                                        .height(dh(3.2f))
                                        .clip(RoundedCornerShape(d(1.6f)))
                                        .background(if (fromBottom < filledBars) gaugeFillTint else contentColor.copy(alpha = 0.22f))
                                )
                            }
                        }
                    },
                    extraBelow = if (isCharging) ({ ChargingBolt(sizeDp = 10.5f) }) else null
                )
            }

            BatteryIndicatorStyle.HORIZONTAL_SLIM -> {
                StackedVisualAndPct(
                    spacingDp = 5.5f,
                    visual = {
                        Canvas(
                            modifier = Modifier
                                .width(d(7f))
                                .height(dh(30f))
                        ) {
                            val r = size.width / 2f
                            drawRoundRect(
                                color = contentColor.copy(alpha = 0.22f),
                                cornerRadius = CornerRadius(r, r)
                            )
                            val fillH = (size.height * fraction).coerceAtLeast(if (pct > 0) size.width else 0f)
                            if (fillH > 0f) {
                                drawRoundRect(
                                    color = gaugeFillTint,
                                    topLeft = Offset(0f, size.height - fillH),
                                    size = Size(size.width, fillH),
                                    cornerRadius = CornerRadius(r, r)
                                )
                            }
                        }
                    },
                    extraBelow = if (isCharging) ({ ChargingBolt(sizeDp = 10.5f) }) else null
                )
            }

            BatteryIndicatorStyle.WAVE_BAR -> {
                StackedVisualAndPct(
                    spacingDp = 5.5f,
                    visual = {
                        Canvas(
                            modifier = Modifier
                                .width(d(10.5f))
                                .height(dh(30f))
                        ) {
                            val midX = size.width / 2f
                            val amp = size.width * 0.28f
                            val sw = 2.dp.toPx() * scale
                            val splitY = size.height * (1f - fraction)
                            // Inactive straight track from top (0) to splitY
                            if (splitY > 0f) {
                                drawLine(
                                    color = contentColor.copy(alpha = 0.26f),
                                    start = Offset(midX, 0f),
                                    end = Offset(midX, splitY),
                                    strokeWidth = sw * 0.85f,
                                    cap = StrokeCap.Round
                                )
                            }
                            // Active vertical wavy path rising from bottom to splitY
                            val activeH = size.height - splitY
                            if (activeH > 1f) {
                                val path = Path()
                                val steps = 24
                                for (i in 0..steps) {
                                    val y = size.height - (activeH * i) / steps
                                    val phase = ((size.height - y) / size.height) * 2.5f * (2f * PI.toFloat())
                                    val x = midX + sin(phase) * amp
                                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                                }
                                drawPath(
                                    path = path,
                                    color = gaugeFillTint,
                                    style = Stroke(width = sw, cap = StrokeCap.Round)
                                )
                            }
                        }
                    },
                    extraBelow = if (isCharging) ({ ChargingBolt(sizeDp = 10.5f) }) else null
                )
            }

            BatteryIndicatorStyle.TEXT_UNDERLINE -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(d(4.5f))
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(d(2.5f))
                    ) {
                        if (showPercentage) {
                            PctLabel(text = "$pct%", sizeFactor = 0.94f, weight = FontWeight.ExtraBold)
                        }
                        if (isCharging || !showPercentage) {
                            Icon(
                                imageVector = if (isCharging) Icons.Default.Bolt else Icons.Default.BatteryFull,
                                contentDescription = null,
                                tint = if (isCharging) contentColor else gaugeFillTint,
                                modifier = Modifier.size(d(12f))
                            )
                        }
                    }
                    val barH = dh(30f)
                    Box(
                        modifier = Modifier
                            .width(d(3.8f))
                            .height(barH)
                            .clip(CircleShape)
                            .background(contentColor.copy(alpha = 0.22f)),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Box(
                            modifier = Modifier
                                .width(d(3.8f))
                                .height(barH * fraction)
                                .clip(CircleShape)
                                .background(gaugeFillTint)
                        )
                    }
                }
            }

            BatteryIndicatorStyle.DOT_MATRIX -> {
                StackedVisualAndPct(
                    spacingDp = 5.5f,
                    visual = {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(dh(2.8f))
                        ) {
                            val dots = 5
                            val litDots = ((pct + 10) / 20).coerceIn(if (pct > 0) 1 else 0, dots)
                            for (i in 0 until dots) {
                                val fromBottom = (dots - 1) - i
                                val active = fromBottom < litDots
                                Box(
                                    modifier = Modifier
                                        .size(dh(if (active) 5.8f else 4.6f))
                                        .clip(CircleShape)
                                        .background(if (active) gaugeFillTint else contentColor.copy(alpha = 0.22f))
                                )
                            }
                        }
                    },
                    extraBelow = if (isCharging) ({ ChargingBolt(sizeDp = 10.5f) }) else null
                )
            }

            BatteryIndicatorStyle.STEPPED_RULER -> {
                StackedVisualAndPct(
                    spacingDp = 5.5f,
                    visual = {
                        Canvas(
                            modifier = Modifier
                                .width(d(13.5f))
                                .height(dh(30f))
                        ) {
                            val ticks = 9
                            val lit = ((pct * ticks + 50) / 100).coerceIn(if (pct > 0) 1 else 0, ticks)
                            val sw = 1.7.dp.toPx() * scale
                            val stepY = (size.height - sw) / (ticks - 1)
                            for (i in 0 until ticks) {
                                val fromBottom = (ticks - 1) - i
                                val isMajor = fromBottom % 2 == 0
                                val y = sw / 2f + i * stepY
                                val leftX = if (isMajor) 0f else size.width * 0.34f
                                drawLine(
                                    color = if (fromBottom < lit) gaugeFillTint else contentColor.copy(alpha = 0.24f),
                                    start = Offset(leftX, y),
                                    end = Offset(size.width, y),
                                    strokeWidth = sw,
                                    cap = StrokeCap.Round
                                )
                            }
                        }
                    },
                    extraBelow = if (isCharging) ({ ChargingBolt(sizeDp = 10.5f) }) else null
                )
            }

            BatteryIndicatorStyle.SIGNAL_WEDGES -> {
                StackedVisualAndPct(
                    spacingDp = 5.5f,
                    visual = {
                        Canvas(
                            modifier = Modifier
                                .width(d(14f))
                                .height(dh(29f))
                        ) {
                            val wedge = Path().apply {
                                moveTo(size.width, size.height)
                                lineTo(0f, size.height)
                                lineTo(size.width, 0f)
                                close()
                            }
                            drawPath(path = wedge, color = contentColor.copy(alpha = 0.22f))
                            val splitY = size.height * (1f - fraction)
                            if (fraction > 0f) {
                                clipRect(top = splitY) {
                                    drawPath(path = wedge, color = gaugeFillTint)
                                }
                            }
                        }
                    },
                    extraBelow = if (isCharging) ({ ChargingBolt(sizeDp = 10.5f) }) else null
                )
            }

            BatteryIndicatorStyle.DUAL_RAIL -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(d(4f))
                ) {
                    val railH = dh(32f)
                    Box(
                        modifier = Modifier
                            .width(d(2.8f))
                            .height(railH)
                            .clip(CircleShape)
                            .background(contentColor.copy(alpha = 0.22f)),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Box(
                            modifier = Modifier
                                .width(d(2.8f))
                                .height(railH * fraction)
                                .clip(CircleShape)
                                .background(gaugeFillTint)
                        )
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(d(2.5f))
                    ) {
                        if (showPercentage) {
                            PctLabel(text = "$pct%", sizeFactor = 0.86f, weight = FontWeight.ExtraBold)
                        }
                        if (isCharging || !showPercentage) {
                            Icon(
                                imageVector = if (isCharging) Icons.Default.Bolt else Icons.Default.BatteryFull,
                                contentDescription = null,
                                tint = if (isCharging) contentColor else gaugeFillTint,
                                modifier = Modifier.size(d(11f))
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .width(d(2.8f))
                            .height(railH)
                            .clip(CircleShape)
                            .background(contentColor.copy(alpha = 0.22f)),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Box(
                            modifier = Modifier
                                .width(d(2.8f))
                                .height(railH * fraction)
                                .clip(CircleShape)
                                .background(gaugeFillTint)
                        )
                    }
                }
            }
        }
    }
}
