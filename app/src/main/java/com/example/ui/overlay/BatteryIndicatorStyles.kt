package com.example.ui.overlay

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.luminance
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
import com.example.data.BatteryIndicatorStyle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val TabularStyle = TextStyle(
    platformStyle = PlatformTextStyle(includeFontPadding = false),
    fontFeatureSettings = "tnum"
)

@Composable
fun BatteryIndicatorDisplay(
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
    baseFontSize: TextUnit = 12.sp,
    baseFontWeight: FontWeight = FontWeight.Bold,
    iconFirst: Boolean = false,
    useSpaceBeforePercent: Boolean = false,
    isPreview: Boolean = false,
    modifier: Modifier = Modifier
) {
    val pct = percentage.coerceIn(0, 100)
    val fraction = pct / 100f
    val scale = sizeScale.coerceIn(0.65f, 1.50f)
    val scaledSp = (baseFontSize.value * scale).sp
    val pctText = if (useSpaceBeforePercent) "$pct %" else "$pct%"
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

    Box(
        modifier = modifier.semantics {
            contentDescription = "Battery $pct%${if (isCharging) ", charging" else ""}"
        },
        contentAlignment = Alignment.Center
    ) {
        when (style) {
            // 1. DEFAULT: Standard Material battery icon + percentage
            BatteryIndicatorStyle.DEFAULT -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(d(4f))
                ) {
                    if (iconFirst) {
                        Icon(
                            imageVector = if (isCharging) Icons.Default.BatteryChargingFull else Icons.Default.BatteryFull,
                            contentDescription = null,
                            tint = stateTint,
                            modifier = Modifier.size(d(15.5f))
                        )
                    }
                    if (showPercentage) {
                        Text(
                            text = pctText,
                            fontSize = scaledSp,
                            fontWeight = baseFontWeight,
                            style = TabularStyle,
                            color = contentColor,
                            maxLines = 1
                        )
                    }
                    if (!iconFirst) {
                        Icon(
                            imageVector = if (isCharging) Icons.Default.BatteryChargingFull else Icons.Default.BatteryFull,
                            contentDescription = null,
                            tint = stateTint,
                            modifier = Modifier.size(d(15.5f))
                        )
                    }
                }
            }

            // 2. IOS_PILL: Horizontal capsule cell with terminal nub & centered contrasting text
            BatteryIndicatorStyle.IOS_PILL -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(d(2f))
                ) {
                    val cellW = d(if (showPercentage) 28f else 22f)
                    val cellH = d(14.5f)
                    Box(
                        modifier = Modifier
                            .width(cellW)
                            .height(cellH),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.matchParentSize()) {
                            val r = size.height * 0.34f
                            drawRoundRect(
                                color = contentColor.copy(alpha = 0.24f),
                                cornerRadius = CornerRadius(r, r)
                            )
                            val fillW = (size.width * fraction).coerceAtLeast(if (pct > 0) size.height * 0.36f else 0f)
                            if (fillW > 0f) {
                                drawRoundRect(
                                    color = if (isCharging) chargingColor else if (pct <= 15) lowColor else accentColor,
                                    size = Size(fillW, size.height),
                                    cornerRadius = CornerRadius(r, r)
                                )
                            }
                        }
                        if (showPercentage) {
                            val txtColor = if (fraction > 0.52f) onAccentColor else contentColor
                            Text(
                                text = "$pct",
                                fontSize = (baseFontSize.value * 0.78f * scale).sp,
                                fontWeight = FontWeight.ExtraBold,
                                style = TabularStyle,
                                color = txtColor,
                                maxLines = 1
                            )
                        } else if (isCharging) {
                            Icon(
                                imageVector = Icons.Default.Bolt,
                                contentDescription = null,
                                tint = onAccentColor,
                                modifier = Modifier.size(d(10f))
                            )
                        }
                    }
                    // Positive terminal nub
                    Box(
                        modifier = Modifier
                            .width(d(2.2f))
                            .height(d(6f))
                            .clip(RoundedCornerShape(topEnd = d(2f), bottomEnd = d(2f)))
                            .background(contentColor.copy(alpha = 0.55f))
                    )
                    if (isCharging && showPercentage) {
                        Icon(
                            imageVector = Icons.Default.Bolt,
                            contentDescription = null,
                            tint = chargingColor,
                            modifier = Modifier.size(d(12f))
                        )
                    }
                }
            }

            // 3. VERTICAL_TUBE: Upright cylinder battery tube + percentage beside it
            BatteryIndicatorStyle.VERTICAL_TUBE -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(d(5f))
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .width(d(5f))
                                .height(d(2f))
                                .clip(RoundedCornerShape(topStart = d(1.5f), topEnd = d(1.5f)))
                                .background(contentColor.copy(alpha = 0.65f))
                        )
                        Box(
                            modifier = Modifier
                                .width(d(10f))
                                .height(d(15f))
                        ) {
                            Canvas(modifier = Modifier.matchParentSize()) {
                                val r = size.width * 0.30f
                                drawRoundRect(
                                    color = contentColor.copy(alpha = 0.24f),
                                    cornerRadius = CornerRadius(r, r)
                                )
                                drawRoundRect(
                                    color = contentColor.copy(alpha = 0.55f),
                                    cornerRadius = CornerRadius(r, r),
                                    style = Stroke(width = 1.dp.toPx())
                                )
                                val pad = 1.6.dp.toPx()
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
                                Icon(
                                    imageVector = Icons.Default.Bolt,
                                    contentDescription = null,
                                    tint = if (fraction > 0.45f) onAccentColor else chargingColor,
                                    modifier = Modifier
                                        .size(d(9f))
                                        .align(Alignment.Center)
                                )
                            }
                        }
                    }
                    if (showPercentage) {
                        Text(
                            text = pctText,
                            fontSize = scaledSp,
                            fontWeight = baseFontWeight,
                            style = TabularStyle,
                            color = contentColor,
                            maxLines = 1
                        )
                    }
                }
            }

            // 4. SOLID_BLOCK: Stroked rectangular battery body with internal fill and percent overlay
            BatteryIndicatorStyle.SOLID_BLOCK -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(d(2f))
                ) {
                    val bodyW = d(if (showPercentage) 31f else 22f)
                    val bodyH = d(16f)
                    Box(
                        modifier = Modifier
                            .width(bodyW)
                            .height(bodyH),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.matchParentSize()) {
                            val r = 3.5.dp.toPx() * scale
                            drawRoundRect(
                                color = contentColor.copy(alpha = 0.16f),
                                cornerRadius = CornerRadius(r, r)
                            )
                            val fillW = (size.width * fraction).coerceAtLeast(0f)
                            if (fillW > 0f) {
                                drawRoundRect(
                                    color = gaugeFillTint,
                                    size = Size(fillW, size.height),
                                    cornerRadius = CornerRadius(r, r)
                                )
                            }
                            drawRoundRect(
                                color = contentColor.copy(alpha = 0.65f),
                                cornerRadius = CornerRadius(r, r),
                                style = Stroke(width = 1.2.dp.toPx() * scale)
                            )
                        }
                        if (showPercentage) {
                            Text(
                                text = if (isCharging) "⚡$pct" else "$pct%",
                                fontSize = (baseFontSize.value * 0.74f * scale).sp,
                                fontWeight = FontWeight.Bold,
                                style = TabularStyle,
                                color = if (fraction > 0.5f) onAccentColor else contentColor,
                                maxLines = 1
                            )
                        } else if (isCharging) {
                            Icon(
                                imageVector = Icons.Default.Bolt,
                                contentDescription = null,
                                tint = if (fraction > 0.45f) onAccentColor else chargingColor,
                                modifier = Modifier.size(d(11f))
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .width(d(2.5f))
                            .height(d(7f))
                            .clip(RoundedCornerShape(topEnd = d(1.5f), bottomEnd = d(1.5f)))
                            .background(contentColor.copy(alpha = 0.65f))
                    )
                }
            }

            // 5. SOLID_PILL: Monet accent filled capsule housing mini cell & high-contrast %
            BatteryIndicatorStyle.SOLID_PILL -> {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(gaugeFillTint)
                        .padding(horizontal = d(7.5f), vertical = d(3f)),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(d(3.5f))
                ) {
                    Icon(
                        imageVector = if (isCharging) Icons.Default.Bolt else Icons.Default.BatteryFull,
                        contentDescription = null,
                        tint = onAccentColor,
                        modifier = Modifier.size(d(12.5f))
                    )
                    if (showPercentage) {
                        Text(
                            text = "$pct%",
                            fontSize = (baseFontSize.value * 0.90f * scale).sp,
                            fontWeight = FontWeight.Bold,
                            style = TabularStyle,
                            color = onAccentColor,
                            maxLines = 1
                        )
                    }
                }
            }

            // 6. OUTLINE_CAPSULE: Stroked pill with mini bar + percentage
            BatteryIndicatorStyle.OUTLINE_CAPSULE -> {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .border(d(1.3f), gaugeFillTint.copy(alpha = 0.85f), CircleShape)
                        .padding(horizontal = d(7.5f), vertical = d(2.8f)),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(d(4f))
                ) {
                    Icon(
                        imageVector = if (isCharging) Icons.Default.Bolt else Icons.Default.BatteryFull,
                        contentDescription = null,
                        tint = if (isCharging) chargingColor else if (pct <= 15) lowColor else accentColor,
                        modifier = Modifier.size(d(12.5f))
                    )
                    if (showPercentage) {
                        Text(
                            text = "$pct%",
                            fontSize = (baseFontSize.value * 0.88f * scale).sp,
                            fontWeight = FontWeight.Bold,
                            style = TabularStyle,
                            color = contentColor,
                            maxLines = 1
                        )
                    }
                }
            }

            // 7. DUAL_BADGE: Docked Monet glyph pill next to translucent percentage chip
            BatteryIndicatorStyle.DUAL_BADGE -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(d(2.5f))
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(topStart = d(10f), bottomStart = d(10f), topEnd = d(3f), bottomEnd = d(3f)))
                            .background(gaugeFillTint)
                            .padding(horizontal = d(5.5f), vertical = d(3f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isCharging) Icons.Default.Bolt else Icons.Default.BatteryFull,
                            contentDescription = null,
                            tint = onAccentColor,
                            modifier = Modifier.size(d(12.5f))
                        )
                    }
                    if (showPercentage) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(topStart = d(3f), bottomStart = d(3f), topEnd = d(10f), bottomEnd = d(10f)))
                                .background(contentColor.copy(alpha = 0.14f))
                                .padding(horizontal = d(6.5f), vertical = d(3f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "$pct%",
                                fontSize = (baseFontSize.value * 0.88f * scale).sp,
                                fontWeight = FontWeight.Bold,
                                style = TabularStyle,
                                color = contentColor,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // 8. DOT_INDICATOR: Capsule with concentric Monet dot + percentage
            BatteryIndicatorStyle.DOT_INDICATOR -> {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(contentColor.copy(alpha = 0.13f))
                        .padding(horizontal = d(7.5f), vertical = d(3f)),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(d(5f))
                ) {
                    Box(
                        modifier = Modifier
                            .size(d(10f))
                            .clip(CircleShape)
                            .background(gaugeFillTint.copy(alpha = 0.28f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(d(5.5f))
                                .clip(CircleShape)
                                .background(gaugeFillTint)
                        )
                    }
                    if (showPercentage) {
                        Text(
                            text = "$pct%",
                            fontSize = (baseFontSize.value * 0.90f * scale).sp,
                            fontWeight = FontWeight.Bold,
                            style = TabularStyle,
                            color = contentColor,
                            maxLines = 1
                        )
                    }
                    if (isCharging) {
                        Icon(
                            imageVector = Icons.Default.Bolt,
                            contentDescription = null,
                            tint = chargingColor,
                            modifier = Modifier.size(d(11.5f))
                        )
                    }
                }
            }

            // 9. PERCENT_CHIP: Vertical accent bar anchored beside tabular battery tag
            BatteryIndicatorStyle.PERCENT_CHIP -> {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(d(7f)))
                        .background(contentColor.copy(alpha = 0.11f))
                        .padding(end = d(6.5f)),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(d(5.5f))
                ) {
                    Box(
                        modifier = Modifier
                            .width(d(3.5f))
                            .height(d(18f))
                            .background(gaugeFillTint)
                    )
                    if (showPercentage) {
                        Text(
                            text = "$pct%",
                            fontSize = (baseFontSize.value * 0.92f * scale).sp,
                            fontWeight = FontWeight.Bold,
                            style = TabularStyle,
                            color = contentColor,
                            maxLines = 1
                        )
                    }
                    Icon(
                        imageVector = if (isCharging) Icons.Default.Bolt else Icons.Default.BatteryFull,
                        contentDescription = null,
                        tint = gaugeFillTint,
                        modifier = Modifier.size(d(12f))
                    )
                }
            }

            // 10. LEAF_BADGE: Asymmetric Expressive leaf badge (12dp / 3dp) with mini bar
            BatteryIndicatorStyle.LEAF_BADGE -> {
                val leafShape = RoundedCornerShape(
                    topStart = d(11f),
                    topEnd = d(3f),
                    bottomEnd = d(11f),
                    bottomStart = d(3f)
                )
                Row(
                    modifier = Modifier
                        .clip(leafShape)
                        .background(gaugeFillTint.copy(alpha = 0.18f))
                        .border(d(1f), gaugeFillTint.copy(alpha = 0.65f), leafShape)
                        .padding(horizontal = d(8f), vertical = d(3f)),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(d(4.5f))
                ) {
                    Canvas(
                        modifier = Modifier
                            .width(d(12f))
                            .height(d(4.5f))
                    ) {
                        val r = size.height / 2f
                        drawRoundRect(
                            color = contentColor.copy(alpha = 0.25f),
                            cornerRadius = CornerRadius(r, r)
                        )
                        drawRoundRect(
                            color = gaugeFillTint,
                            size = Size(size.width * fraction, size.height),
                            cornerRadius = CornerRadius(r, r)
                        )
                    }
                    if (showPercentage) {
                        Text(
                            text = "$pct%",
                            fontSize = (baseFontSize.value * 0.88f * scale).sp,
                            fontWeight = FontWeight.Bold,
                            style = TabularStyle,
                            color = contentColor,
                            maxLines = 1
                        )
                    }
                    if (isCharging) {
                        Icon(
                            imageVector = Icons.Default.Bolt,
                            contentDescription = null,
                            tint = chargingColor,
                            modifier = Modifier.size(d(11f))
                        )
                    }
                }
            }

            // 11. TERMINAL_BRACKET: Monospace [ 85% ] bracketed style
            BatteryIndicatorStyle.TERMINAL_BRACKET -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(d(1.5f))
                ) {
                    Text(
                        text = "[",
                        fontSize = (baseFontSize.value * 0.96f * scale).sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = FontFamily.Monospace,
                        style = TabularStyle,
                        color = gaugeFillTint
                    )
                    if (isCharging) {
                        Icon(
                            imageVector = Icons.Default.Bolt,
                            contentDescription = null,
                            tint = chargingColor,
                            modifier = Modifier.size(d(11f))
                        )
                    }
                    Text(
                        text = if (showPercentage) "$pct%" else "${(fraction * 10).toInt()}/10",
                        fontSize = (baseFontSize.value * 0.90f * scale).sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        style = TabularStyle,
                        color = contentColor,
                        maxLines = 1
                    )
                    Text(
                        text = "]",
                        fontSize = (baseFontSize.value * 0.96f * scale).sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = FontFamily.Monospace,
                        style = TabularStyle,
                        color = gaugeFillTint
                    )
                }
            }

            // 12. SPLIT_VALUE: Heavy numeric readout with stacked micro % and accent dot/bar
            BatteryIndicatorStyle.SPLIT_VALUE -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(d(3f))
                ) {
                    if (showPercentage) {
                        Text(
                            text = "$pct",
                            fontSize = (baseFontSize.value * 1.15f * scale).sp,
                            fontWeight = FontWeight.Black,
                            style = TabularStyle,
                            color = contentColor,
                            maxLines = 1
                        )
                    }
                    Column(
                        verticalArrangement = Arrangement.spacedBy(d(1f)),
                        horizontalAlignment = Alignment.Start
                    ) {
                        Text(
                            text = if (isCharging) "⚡" else "%",
                            fontSize = (baseFontSize.value * 0.65f * scale).sp,
                            fontWeight = FontWeight.Bold,
                            style = TabularStyle,
                            color = gaugeFillTint
                        )
                        Box(
                            modifier = Modifier
                                .width(d(10f))
                                .height(d(2.5f))
                                .clip(CircleShape)
                                .background(contentColor.copy(alpha = 0.2f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(d(10f * fraction))
                                    .height(d(2.5f))
                                    .clip(CircleShape)
                                    .background(gaugeFillTint)
                            )
                        }
                    }
                }
            }

            // 13. ARC_RING: Crisp circular progress ring around percentage or bolt
            BatteryIndicatorStyle.ARC_RING -> {
                val ringSize = d(if (showPercentage) 22f else 18f)
                Box(
                    modifier = Modifier.size(ringSize),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.matchParentSize()) {
                        val sw = 2.1.dp.toPx() * scale
                        val pad = sw / 2f
                        drawArc(
                            color = contentColor.copy(alpha = 0.22f),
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
                    if (isCharging && !showPercentage) {
                        Icon(
                            imageVector = Icons.Default.Bolt,
                            contentDescription = null,
                            tint = chargingColor,
                            modifier = Modifier.size(d(11f))
                        )
                    } else if (showPercentage) {
                        Text(
                            text = "$pct",
                            fontSize = (baseFontSize.value * 0.66f * scale).sp,
                            fontWeight = FontWeight.ExtraBold,
                            style = TabularStyle,
                            color = contentColor,
                            maxLines = 1
                        )
                    }
                }
            }

            // 14. DASHED_RING: 10 radial tick marks lighting up proportionally around %
            BatteryIndicatorStyle.DASHED_RING -> {
                val ringSize = d(23f)
                Box(
                    modifier = Modifier.size(ringSize),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.matchParentSize()) {
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val outerR = size.minDimension / 2f
                        val innerR = outerR * 0.66f
                        val ticks = 10
                        val activeTicks = ((pct + 5) / 10).coerceIn(0, ticks)
                        val strokeW = 1.6.dp.toPx() * scale
                        for (i in 0 until ticks) {
                            val angleRad = ((-90.0 + (360.0 / ticks) * i) * PI / 180.0)
                            val cosA = cos(angleRad).toFloat()
                            val sinA = sin(angleRad).toFloat()
                            drawLine(
                                color = if (i < activeTicks) gaugeFillTint else contentColor.copy(alpha = 0.22f),
                                start = Offset(cx + cosA * innerR, cy + sinA * innerR),
                                end = Offset(cx + cosA * outerR, cy + sinA * outerR),
                                strokeWidth = strokeW,
                                cap = StrokeCap.Round
                            )
                        }
                    }
                    if (showPercentage) {
                        Text(
                            text = "$pct",
                            fontSize = (baseFontSize.value * 0.62f * scale).sp,
                            fontWeight = FontWeight.ExtraBold,
                            style = TabularStyle,
                            color = contentColor,
                            maxLines = 1
                        )
                    } else if (isCharging) {
                        Icon(
                            imageVector = Icons.Default.Bolt,
                            contentDescription = null,
                            tint = chargingColor,
                            modifier = Modifier.size(d(10f))
                        )
                    }
                }
            }

            // 15. THICK_GAUGE: Heavy rounded-cap donut ring paired beside bold %
            BatteryIndicatorStyle.THICK_GAUGE -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(d(5f))
                ) {
                    Box(
                        modifier = Modifier.size(d(16.5f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.matchParentSize()) {
                            val sw = 3.2.dp.toPx() * scale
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
                        if (isCharging) {
                            Icon(
                                imageVector = Icons.Default.Bolt,
                                contentDescription = null,
                                tint = chargingColor,
                                modifier = Modifier.size(d(8.5f))
                            )
                        }
                    }
                    if (showPercentage) {
                        Text(
                            text = pctText,
                            fontSize = scaledSp,
                            fontWeight = baseFontWeight,
                            style = TabularStyle,
                            color = contentColor,
                            maxLines = 1
                        )
                    }
                }
            }

            // 16. ORBIT_DIAL: Orbital ring with a highlighted charge marker dot along its orbit
            BatteryIndicatorStyle.ORBIT_DIAL -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(d(5f))
                ) {
                    Box(
                        modifier = Modifier.size(d(18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.matchParentSize()) {
                            val sw = 1.5.dp.toPx() * scale
                            val r = (size.minDimension / 2f) - 2.4.dp.toPx() * scale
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
                                radius = 2.6.dp.toPx() * scale,
                                center = dotCenter
                            )
                        }
                        if (isCharging) {
                            Icon(
                                imageVector = Icons.Default.Bolt,
                                contentDescription = null,
                                tint = chargingColor,
                                modifier = Modifier.size(d(8.5f))
                            )
                        }
                    }
                    if (showPercentage) {
                        Text(
                            text = pctText,
                            fontSize = scaledSp,
                            fontWeight = baseFontWeight,
                            style = TabularStyle,
                            color = contentColor,
                            maxLines = 1
                        )
                    }
                }
            }

            // 17. SEMI_ARC: 240-degree speedometer arc meter with numeric level centered
            BatteryIndicatorStyle.SEMI_ARC -> {
                val dialSize = d(23f)
                Box(
                    modifier = Modifier.size(dialSize),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.matchParentSize()) {
                        val sw = 2.3.dp.toPx() * scale
                        val pad = sw / 2f
                        drawArc(
                            color = contentColor.copy(alpha = 0.22f),
                            startAngle = 150f,
                            sweepAngle = 240f,
                            useCenter = false,
                            topLeft = Offset(pad, pad),
                            size = Size(size.width - sw, size.height - sw),
                            style = Stroke(width = sw, cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = gaugeFillTint,
                            startAngle = 150f,
                            sweepAngle = 240f * fraction,
                            useCenter = false,
                            topLeft = Offset(pad, pad),
                            size = Size(size.width - sw, size.height - sw),
                            style = Stroke(width = sw, cap = StrokeCap.Round)
                        )
                    }
                    if (showPercentage) {
                        Text(
                            text = "$pct",
                            fontSize = (baseFontSize.value * 0.68f * scale).sp,
                            fontWeight = FontWeight.Bold,
                            style = TabularStyle,
                            color = contentColor,
                            maxLines = 1
                        )
                    } else if (isCharging) {
                        Icon(
                            imageVector = Icons.Default.Bolt,
                            contentDescription = null,
                            tint = chargingColor,
                            modifier = Modifier.size(d(10f))
                        )
                    }
                }
            }

            // 18. EXPRESSIVE_PILL: Material 3 Expressive pill badge with dynamic asymmetrical corners
            BatteryIndicatorStyle.EXPRESSIVE_PILL -> {
                val exprShape = RoundedCornerShape(
                    topStart = d(14f),
                    topEnd = d(4f),
                    bottomEnd = d(14f),
                    bottomStart = d(4f)
                )
                Row(
                    modifier = Modifier
                        .clip(exprShape)
                        .background(gaugeFillTint.copy(alpha = 0.16f))
                        .border(d(1.1f), gaugeFillTint.copy(alpha = 0.75f), exprShape)
                        .padding(horizontal = d(8.5f), vertical = d(3f)),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(d(4.5f))
                ) {
                    Canvas(
                        modifier = Modifier
                            .width(d(11f))
                            .height(d(5f))
                    ) {
                        val r = size.height / 2f
                        drawRoundRect(
                            color = contentColor.copy(alpha = 0.22f),
                            cornerRadius = CornerRadius(r, r)
                        )
                        drawRoundRect(
                            color = gaugeFillTint,
                            size = Size(size.width * fraction, size.height),
                            cornerRadius = CornerRadius(r, r)
                        )
                    }
                    if (showPercentage) {
                        Text(
                            text = "$pct%",
                            fontSize = (baseFontSize.value * 0.88f * scale).sp,
                            fontWeight = FontWeight.ExtraBold,
                            style = TabularStyle,
                            color = contentColor,
                            maxLines = 1
                        )
                    }
                    if (isCharging) {
                        Icon(
                            imageVector = Icons.Default.Bolt,
                            contentDescription = null,
                            tint = chargingColor,
                            modifier = Modifier.size(d(11f))
                        )
                    }
                }
            }

            // 19. DOUBLE_RING: Concentric double ring gauge beside %
            BatteryIndicatorStyle.DOUBLE_RING -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(d(5f))
                ) {
                    Box(
                        modifier = Modifier.size(d(17.5f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.matchParentSize()) {
                            val outerSw = 1.9.dp.toPx() * scale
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
                            val inset = 4.2.dp.toPx() * scale
                            val innerSw = 1.4.dp.toPx() * scale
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
                        if (isCharging) {
                            Icon(
                                imageVector = Icons.Default.Bolt,
                                contentDescription = null,
                                tint = chargingColor,
                                modifier = Modifier.size(d(7.5f))
                            )
                        }
                    }
                    if (showPercentage) {
                        Text(
                            text = pctText,
                            fontSize = scaledSp,
                            fontWeight = baseFontWeight,
                            style = TabularStyle,
                            color = contentColor,
                            maxLines = 1
                        )
                    }
                }
            }

            // 20. RADAR_PIE: Solid pie sector disk paired with percentage
            BatteryIndicatorStyle.RADAR_PIE -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(d(5f))
                ) {
                    Canvas(modifier = Modifier.size(d(15.5f))) {
                        drawCircle(color = contentColor.copy(alpha = 0.20f))
                        drawArc(
                            color = gaugeFillTint,
                            startAngle = -90f,
                            sweepAngle = 360f * fraction,
                            useCenter = true
                        )
                    }
                    if (showPercentage) {
                        Text(
                            text = pctText,
                            fontSize = scaledSp,
                            fontWeight = baseFontWeight,
                            style = TabularStyle,
                            color = contentColor,
                            maxLines = 1
                        )
                    }
                    if (isCharging) {
                        Icon(
                            imageVector = Icons.Default.Bolt,
                            contentDescription = null,
                            tint = chargingColor,
                            modifier = Modifier.size(d(11f))
                        )
                    }
                }
            }

            // 21. SEGMENTED_BAR: 5 stepped equalizer signal-style bars + percentage
            BatteryIndicatorStyle.SEGMENTED_BAR -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(d(5f))
                ) {
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(d(2f))
                    ) {
                        val barCount = 5
                        val filledBars = ((pct + 10) / 20).coerceIn(if (pct > 0) 1 else 0, barCount)
                        for (i in 0 until barCount) {
                            val h = d(5.5f + i * 2.1f)
                            Box(
                                modifier = Modifier
                                    .width(d(2.6f))
                                    .height(h)
                                    .clip(RoundedCornerShape(d(1.5f)))
                                    .background(if (i < filledBars) gaugeFillTint else contentColor.copy(alpha = 0.22f))
                            )
                        }
                    }
                    if (showPercentage) {
                        Text(
                            text = pctText,
                            fontSize = scaledSp,
                            fontWeight = baseFontWeight,
                            style = TabularStyle,
                            color = contentColor,
                            maxLines = 1
                        )
                    }
                    if (isCharging) {
                        Icon(
                            imageVector = Icons.Default.Bolt,
                            contentDescription = null,
                            tint = chargingColor,
                            modifier = Modifier.size(d(11f))
                        )
                    }
                }
            }

            // 22. HORIZONTAL_SLIM: Compact M3 slim progress bar with % beside it
            BatteryIndicatorStyle.HORIZONTAL_SLIM -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(d(5.5f))
                ) {
                    if (showPercentage) {
                        Text(
                            text = pctText,
                            fontSize = scaledSp,
                            fontWeight = baseFontWeight,
                            style = TabularStyle,
                            color = contentColor,
                            maxLines = 1
                        )
                    }
                    Canvas(
                        modifier = Modifier
                            .width(d(if (isPreview) 24f else 28f))
                            .height(d(5.5f))
                    ) {
                        val r = size.height / 2f
                        drawRoundRect(
                            color = contentColor.copy(alpha = 0.22f),
                            cornerRadius = CornerRadius(r, r)
                        )
                        val fillW = (size.width * fraction).coerceAtLeast(if (pct > 0) size.height else 0f)
                        if (fillW > 0f) {
                            drawRoundRect(
                                color = gaugeFillTint,
                                size = Size(fillW, size.height),
                                cornerRadius = CornerRadius(r, r)
                            )
                        }
                    }
                    if (isCharging) {
                        Icon(
                            imageVector = Icons.Default.Bolt,
                            contentDescription = null,
                            tint = chargingColor,
                            modifier = Modifier.size(d(11f))
                        )
                    }
                }
            }

            // 23. WAVE_BAR: Undulating M3 Expressive wavy meter + percentage
            BatteryIndicatorStyle.WAVE_BAR -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(d(5f))
                ) {
                    Canvas(
                        modifier = Modifier
                            .width(d(26f))
                            .height(d(8.5f))
                    ) {
                        val midY = size.height / 2f
                        val amp = size.height * 0.28f
                        val sw = 1.9.dp.toPx() * scale
                        val splitX = size.width * fraction
                        // Inactive straight track from splitX to end
                        if (splitX < size.width) {
                            drawLine(
                                color = contentColor.copy(alpha = 0.26f),
                                start = Offset(splitX, midY),
                                end = Offset(size.width, midY),
                                strokeWidth = sw * 0.85f,
                                cap = StrokeCap.Round
                            )
                        }
                        // Active wavy path from 0 to splitX
                        if (splitX > 1f) {
                            val path = Path()
                            val steps = 20
                            for (i in 0..steps) {
                                val x = (splitX * i) / steps
                                val phase = (x / size.width) * 2.5f * (2f * PI.toFloat())
                                val y = midY + sin(phase) * amp
                                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                            }
                            drawPath(
                                path = path,
                                color = gaugeFillTint,
                                style = Stroke(width = sw, cap = StrokeCap.Round)
                            )
                        }
                    }
                    if (showPercentage) {
                        Text(
                            text = pctText,
                            fontSize = scaledSp,
                            fontWeight = baseFontWeight,
                            style = TabularStyle,
                            color = contentColor,
                            maxLines = 1
                        )
                    }
                    if (isCharging) {
                        Icon(
                            imageVector = Icons.Default.Bolt,
                            contentDescription = null,
                            tint = chargingColor,
                            modifier = Modifier.size(d(11f))
                        )
                    }
                }
            }

            // 24. TEXT_UNDERLINE: Editorial typography anchored on two-tone horizontal charge bar
            BatteryIndicatorStyle.TEXT_UNDERLINE -> {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(d(2f))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(d(2f))
                    ) {
                        if (showPercentage) {
                            Text(
                                text = "$pct%",
                                fontSize = scaledSp,
                                fontWeight = FontWeight.ExtraBold,
                                style = TabularStyle,
                                color = contentColor,
                                maxLines = 1
                            )
                        }
                        if (isCharging || !showPercentage) {
                            Icon(
                                imageVector = if (isCharging) Icons.Default.Bolt else Icons.Default.BatteryFull,
                                contentDescription = null,
                                tint = gaugeFillTint,
                                modifier = Modifier.size(d(11.5f))
                            )
                        }
                    }
                    val barW = d(if (showPercentage) 28f else 20f)
                    Box(
                        modifier = Modifier
                            .width(barW)
                            .height(d(3f))
                            .clip(CircleShape)
                            .background(contentColor.copy(alpha = 0.22f))
                    ) {
                        Box(
                            modifier = Modifier
                                .width(barW * fraction)
                                .height(d(3f))
                                .clip(CircleShape)
                                .background(gaugeFillTint)
                        )
                    }
                }
            }

            // 25. HORIZONTAL_CELL: Sleek landscape outlined cell + external % readout
            BatteryIndicatorStyle.HORIZONTAL_CELL -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(d(5f))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(d(1.5f))
                    ) {
                        Box(
                            modifier = Modifier
                                .width(d(21f))
                                .height(d(11.5f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.matchParentSize()) {
                                val r = size.height * 0.28f
                                val sw = 1.2.dp.toPx() * scale
                                drawRoundRect(
                                    color = contentColor.copy(alpha = 0.65f),
                                    cornerRadius = CornerRadius(r, r),
                                    style = Stroke(width = sw)
                                )
                                val pad = 2.dp.toPx() * scale
                                val maxFillW = (size.width - pad * 2f).coerceAtLeast(1f)
                                val fillW = maxFillW * fraction
                                if (fillW > 0f) {
                                    drawRoundRect(
                                        color = gaugeFillTint,
                                        topLeft = Offset(pad, pad),
                                        size = Size(fillW, (size.height - pad * 2f).coerceAtLeast(1f)),
                                        cornerRadius = CornerRadius(r * 0.6f, r * 0.6f)
                                    )
                                }
                            }
                            if (isCharging) {
                                Icon(
                                    imageVector = Icons.Default.Bolt,
                                    contentDescription = null,
                                    tint = if (fraction > 0.45f) onAccentColor else chargingColor,
                                    modifier = Modifier.size(d(8.5f))
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .width(d(2f))
                                .height(d(5f))
                                .clip(RoundedCornerShape(topEnd = d(1.5f), bottomEnd = d(1.5f)))
                                .background(contentColor.copy(alpha = 0.6f))
                        )
                    }
                    if (showPercentage) {
                        Text(
                            text = pctText,
                            fontSize = scaledSp,
                            fontWeight = baseFontWeight,
                            style = TabularStyle,
                            color = contentColor,
                            maxLines = 1
                        )
                    }
                }
            }

            // 26. SEGMENTED_CELL: Horizontal battery casing divided into 4 solid blocks
            BatteryIndicatorStyle.SEGMENTED_CELL -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(d(5f))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(d(1.5f))
                    ) {
                        Canvas(
                            modifier = Modifier
                                .width(d(23.5f))
                                .height(d(12f))
                        ) {
                            val r = 2.8.dp.toPx() * scale
                            val sw = 1.2.dp.toPx() * scale
                            drawRoundRect(
                                color = contentColor.copy(alpha = 0.62f),
                                cornerRadius = CornerRadius(r, r),
                                style = Stroke(width = sw)
                            )
                            val pad = 2.dp.toPx() * scale
                            val gap = 1.3.dp.toPx() * scale
                            val cellW = ((size.width - pad * 2f - gap * 3f) / 4f).coerceAtLeast(1f)
                            val cellH = (size.height - pad * 2f).coerceAtLeast(1f)
                            val litCells = ((pct + 12) / 25).coerceIn(if (pct > 0) 1 else 0, 4)
                            for (i in 0 until 4) {
                                drawRoundRect(
                                    color = if (i < litCells) gaugeFillTint else contentColor.copy(alpha = 0.18f),
                                    topLeft = Offset(pad + i * (cellW + gap), pad),
                                    size = Size(cellW, cellH),
                                    cornerRadius = CornerRadius(1.dp.toPx() * scale, 1.dp.toPx() * scale)
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .width(d(2f))
                                .height(d(5.2f))
                                .clip(RoundedCornerShape(topEnd = d(1.5f), bottomEnd = d(1.5f)))
                                .background(contentColor.copy(alpha = 0.62f))
                        )
                    }
                    if (showPercentage) {
                        Text(
                            text = pctText,
                            fontSize = scaledSp,
                            fontWeight = baseFontWeight,
                            style = TabularStyle,
                            color = contentColor,
                            maxLines = 1
                        )
                    }
                    if (isCharging) {
                        Icon(
                            imageVector = Icons.Default.Bolt,
                            contentDescription = null,
                            tint = chargingColor,
                            modifier = Modifier.size(d(11f))
                        )
                    }
                }
            }

            // 27. RETRO_CELL: Chamfered industrial frame with vertical tick fill
            BatteryIndicatorStyle.RETRO_CELL -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(d(5f))
                ) {
                    Canvas(
                        modifier = Modifier
                            .width(d(24f))
                            .height(d(12.5f))
                    ) {
                        val sw = 1.3.dp.toPx() * scale
                        val c = 2.6.dp.toPx() * scale
                        val nubW = 2.2.dp.toPx() * scale
                        val bodyW = size.width - nubW
                        val h = size.height
                        val path = Path().apply {
                            moveTo(c, 0f)
                            lineTo(bodyW - c, 0f)
                            lineTo(bodyW, c)
                            lineTo(bodyW, h * 0.28f)
                            lineTo(size.width, h * 0.28f)
                            lineTo(size.width, h * 0.72f)
                            lineTo(bodyW, h * 0.72f)
                            lineTo(bodyW, h - c)
                            lineTo(bodyW - c, h)
                            lineTo(c, h)
                            lineTo(0f, h - c)
                            lineTo(0f, c)
                            close()
                        }
                        drawPath(
                            path = path,
                            color = contentColor.copy(alpha = 0.14f)
                        )
                        drawPath(
                            path = path,
                            color = contentColor.copy(alpha = 0.68f),
                            style = Stroke(width = sw, join = StrokeJoin.Miter)
                        )
                        val padX = 2.8.dp.toPx() * scale
                        val padY = 2.6.dp.toPx() * scale
                        val usableW = (bodyW - padX * 2f).coerceAtLeast(2f)
                        val bars = 6
                        val lit = ((pct * bars + 50) / 100).coerceIn(if (pct > 0) 1 else 0, bars)
                        val gap = usableW * 0.08f
                        val barW = ((usableW - gap * (bars - 1)) / bars).coerceAtLeast(1f)
                        for (i in 0 until bars) {
                            drawRect(
                                color = if (i < lit) gaugeFillTint else contentColor.copy(alpha = 0.20f),
                                topLeft = Offset(padX + i * (barW + gap), padY),
                                size = Size(barW, (h - padY * 2f).coerceAtLeast(1f))
                            )
                        }
                    }
                    if (showPercentage) {
                        Text(
                            text = pctText,
                            fontSize = scaledSp,
                            fontWeight = baseFontWeight,
                            fontFamily = FontFamily.Monospace,
                            style = TabularStyle,
                            color = contentColor,
                            maxLines = 1
                        )
                    }
                    if (isCharging) {
                        Icon(
                            imageVector = Icons.Default.Bolt,
                            contentDescription = null,
                            tint = chargingColor,
                            modifier = Modifier.size(d(11f))
                        )
                    }
                }
            }

            // 28. VERTICAL_SPLIT: Tall upright rounded battery shell with dual-tone split fill
            BatteryIndicatorStyle.VERTICAL_SPLIT -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(d(4.5f))
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .width(d(4.5f))
                                .height(d(1.8f))
                                .clip(RoundedCornerShape(topStart = d(1f), topEnd = d(1f)))
                                .background(contentColor.copy(alpha = 0.6f))
                        )
                        Box(
                            modifier = Modifier
                                .width(d(10.5f))
                                .height(d(15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.matchParentSize()) {
                                val r = size.width * 0.26f
                                drawRoundRect(
                                    color = contentColor.copy(alpha = 0.20f),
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
                                            strokeWidth = 1.dp.toPx() * scale
                                        )
                                    }
                                }
                                drawRoundRect(
                                    color = contentColor.copy(alpha = 0.55f),
                                    cornerRadius = CornerRadius(r, r),
                                    style = Stroke(width = 1.dp.toPx() * scale)
                                )
                            }
                            if (isCharging) {
                                Icon(
                                    imageVector = Icons.Default.Bolt,
                                    contentDescription = null,
                                    tint = if (fraction > 0.45f) onAccentColor else chargingColor,
                                    modifier = Modifier.size(d(8.5f))
                                )
                            }
                        }
                    }
                    if (showPercentage) {
                        Text(
                            text = pctText,
                            fontSize = scaledSp,
                            fontWeight = baseFontWeight,
                            style = TabularStyle,
                            color = contentColor,
                            maxLines = 1
                        )
                    }
                }
            }

            // 29. PROGRESS_PILL: Translucent bordered pill whose live background fills with charge
            BatteryIndicatorStyle.PROGRESS_PILL -> {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .border(d(1.1f), gaugeFillTint.copy(alpha = 0.78f), CircleShape)
                        .background(contentColor.copy(alpha = 0.11f)),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.matchParentSize()) {
                        val w = size.width * fraction
                        if (w > 0f) {
                            drawRect(
                                color = gaugeFillTint.copy(alpha = 0.30f),
                                size = Size(w, size.height)
                            )
                            drawLine(
                                color = gaugeFillTint,
                                start = Offset(0f, size.height - 1.dp.toPx() * scale),
                                end = Offset(w, size.height - 1.dp.toPx() * scale),
                                strokeWidth = 2.2.dp.toPx() * scale
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.padding(horizontal = d(8f), vertical = d(3f)),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(d(3.5f))
                    ) {
                        Icon(
                            imageVector = if (isCharging) Icons.Default.Bolt else Icons.Default.BatteryFull,
                            contentDescription = null,
                            tint = gaugeFillTint,
                            modifier = Modifier.size(d(11.5f))
                        )
                        if (showPercentage) {
                            Text(
                                text = "$pct%",
                                fontSize = (baseFontSize.value * 0.88f * scale).sp,
                                fontWeight = FontWeight.Bold,
                                style = TabularStyle,
                                color = contentColor,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // 30. HEX_TAG: Chamfered cut-corner tag badge with accent fill & mini level dot
            BatteryIndicatorStyle.HEX_TAG -> {
                Box(contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.matchParentSize()) {
                        val cut = 4.5.dp.toPx() * scale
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
                    Row(
                        modifier = Modifier.padding(horizontal = d(8.5f), vertical = d(3f)),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(d(4f))
                    ) {
                        Box(
                            modifier = Modifier
                                .width(d(3f))
                                .height(d(9f))
                                .clip(CircleShape)
                                .background(contentColor.copy(alpha = 0.22f)),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(d(3f))
                                    .height(d(9f * fraction))
                                    .clip(CircleShape)
                                    .background(gaugeFillTint)
                            )
                        }
                        if (showPercentage) {
                            Text(
                                text = "$pct%",
                                fontSize = (baseFontSize.value * 0.88f * scale).sp,
                                fontWeight = FontWeight.Bold,
                                style = TabularStyle,
                                color = contentColor,
                                maxLines = 1
                            )
                        }
                        if (isCharging) {
                            Icon(
                                imageVector = Icons.Default.Bolt,
                                contentDescription = null,
                                tint = chargingColor,
                                modifier = Modifier.size(d(10.5f))
                            )
                        }
                    }
                }
            }

            // 31. MICRO_PILLS: Paired circular icon orb + outlined percent pill
            BatteryIndicatorStyle.MICRO_PILLS -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(d(3f))
                ) {
                    Box(
                        modifier = Modifier
                            .size(d(16.5f))
                            .clip(CircleShape)
                            .background(gaugeFillTint),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isCharging) Icons.Default.Bolt else Icons.Default.BatteryFull,
                            contentDescription = null,
                            tint = onAccentColor,
                            modifier = Modifier.size(d(10.5f))
                        )
                    }
                    if (showPercentage) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .border(d(1.1f), gaugeFillTint.copy(alpha = 0.65f), CircleShape)
                                .padding(horizontal = d(6f), vertical = d(2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "$pct%",
                                fontSize = (baseFontSize.value * 0.85f * scale).sp,
                                fontWeight = FontWeight.Bold,
                                style = TabularStyle,
                                color = contentColor,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // 32. GLASS_CHIP: Frosted glass capsule with diagonal specular border rim
            BatteryIndicatorStyle.GLASS_CHIP -> {
                Row(
                    modifier = Modifier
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
                        .padding(horizontal = d(7.5f), vertical = d(2.8f)),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(d(4f))
                ) {
                    Box(
                        modifier = Modifier
                            .size(d(7f))
                            .clip(CircleShape)
                            .background(gaugeFillTint)
                    )
                    if (showPercentage) {
                        Text(
                            text = "$pct%",
                            fontSize = (baseFontSize.value * 0.88f * scale).sp,
                            fontWeight = FontWeight.SemiBold,
                            style = TabularStyle,
                            color = contentColor,
                            maxLines = 1
                        )
                    }
                    if (isCharging) {
                        Icon(
                            imageVector = Icons.Default.Bolt,
                            contentDescription = null,
                            tint = chargingColor,
                            modifier = Modifier.size(d(10.5f))
                        )
                    }
                }
            }

            // 33. HEX_RING: 6-sided hexagonal perimeter progress trace
            BatteryIndicatorStyle.HEX_RING -> {
                val hexSize = d(23f)
                Box(
                    modifier = Modifier.size(hexSize),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.matchParentSize()) {
                        val sw = 2.dp.toPx() * scale
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val r = (size.minDimension / 2f) - sw
                        val hexPath = Path().apply {
                            for (i in 0 until 6) {
                                val angle = (-90.0 + i * 60.0) * PI / 180.0
                                val x = cx + (cos(angle) * r).toFloat()
                                val y = cy + (sin(angle) * r).toFloat()
                                if (i == 0) moveTo(x, y) else lineTo(x, y)
                            }
                            close()
                        }
                        drawPath(
                            path = hexPath,
                            color = contentColor.copy(alpha = 0.22f),
                            style = Stroke(width = sw, join = StrokeJoin.Round)
                        )
                        val measure = PathMeasure()
                        measure.setPath(hexPath, forceClosed = true)
                        val activePath = Path()
                        measure.getSegment(0f, measure.length * fraction, activePath, startWithMoveTo = true)
                        drawPath(
                            path = activePath,
                            color = gaugeFillTint,
                            style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                    }
                    if (isCharging && !showPercentage) {
                        Icon(
                            imageVector = Icons.Default.Bolt,
                            contentDescription = null,
                            tint = chargingColor,
                            modifier = Modifier.size(d(10f))
                        )
                    } else if (showPercentage) {
                        Text(
                            text = "$pct",
                            fontSize = (baseFontSize.value * 0.64f * scale).sp,
                            fontWeight = FontWeight.ExtraBold,
                            style = TabularStyle,
                            color = contentColor,
                            maxLines = 1
                        )
                    }
                }
            }

            // 34. CLOCK_DIAL: 12 circular dots forming a watch-dial battery meter
            BatteryIndicatorStyle.CLOCK_DIAL -> {
                val dialSize = d(23f)
                Box(
                    modifier = Modifier.size(dialSize),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.matchParentSize()) {
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val dotRadius = 1.4.dp.toPx() * scale
                        val ringRadius = (size.minDimension / 2f) - dotRadius * 1.3f
                        val activeDots = ((pct * 12 + 50) / 100).coerceIn(if (pct > 0) 1 else 0, 12)
                        for (i in 0 until 12) {
                            val angle = (-90.0 + i * 30.0) * PI / 180.0
                            val dx = cx + (cos(angle) * ringRadius).toFloat()
                            val dy = cy + (sin(angle) * ringRadius).toFloat()
                            drawCircle(
                                color = if (i < activeDots) gaugeFillTint else contentColor.copy(alpha = 0.22f),
                                radius = if (i < activeDots) dotRadius else dotRadius * 0.78f,
                                center = Offset(dx, dy)
                            )
                        }
                    }
                    if (isCharging && !showPercentage) {
                        Icon(
                            imageVector = Icons.Default.Bolt,
                            contentDescription = null,
                            tint = chargingColor,
                            modifier = Modifier.size(d(10f))
                        )
                    } else if (showPercentage) {
                        Text(
                            text = "$pct",
                            fontSize = (baseFontSize.value * 0.62f * scale).sp,
                            fontWeight = FontWeight.ExtraBold,
                            style = TabularStyle,
                            color = contentColor,
                            maxLines = 1
                        )
                    }
                }
            }

            // 35. SPLIT_HALVES: Twin balanced top and bottom arcs around bold percentage
            BatteryIndicatorStyle.SPLIT_HALVES -> {
                val ringSize = d(23f)
                Box(
                    modifier = Modifier.size(ringSize),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.matchParentSize()) {
                        val sw = 2.2.dp.toPx() * scale
                        val pad = sw / 2f
                        val arcSize = Size(size.width - sw, size.height - sw)
                        // Left & Right background arcs (140 deg each)
                        drawArc(
                            color = contentColor.copy(alpha = 0.22f),
                            startAngle = 110f,
                            sweepAngle = 140f,
                            useCenter = false,
                            topLeft = Offset(pad, pad),
                            size = arcSize,
                            style = Stroke(width = sw, cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = contentColor.copy(alpha = 0.22f),
                            startAngle = -70f,
                            sweepAngle = 140f,
                            useCenter = false,
                            topLeft = Offset(pad, pad),
                            size = arcSize,
                            style = Stroke(width = sw, cap = StrokeCap.Round)
                        )
                        // Active symmetrical fills upward
                        drawArc(
                            color = gaugeFillTint,
                            startAngle = 110f,
                            sweepAngle = 140f * fraction,
                            useCenter = false,
                            topLeft = Offset(pad, pad),
                            size = arcSize,
                            style = Stroke(width = sw, cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = gaugeFillTint,
                            startAngle = 70f,
                            sweepAngle = -140f * fraction,
                            useCenter = false,
                            topLeft = Offset(pad, pad),
                            size = arcSize,
                            style = Stroke(width = sw, cap = StrokeCap.Round)
                        )
                    }
                    if (isCharging && !showPercentage) {
                        Icon(
                            imageVector = Icons.Default.Bolt,
                            contentDescription = null,
                            tint = chargingColor,
                            modifier = Modifier.size(d(10f))
                        )
                    } else if (showPercentage) {
                        Text(
                            text = "$pct",
                            fontSize = (baseFontSize.value * 0.65f * scale).sp,
                            fontWeight = FontWeight.ExtraBold,
                            style = TabularStyle,
                            color = contentColor,
                            maxLines = 1
                        )
                    }
                }
            }

            // 36. DIAMOND_GAUGE: Rotated diamond perimeter progress gauge around %
            BatteryIndicatorStyle.DIAMOND_GAUGE -> {
                val diaSize = d(24f)
                Box(
                    modifier = Modifier.size(diaSize),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.matchParentSize()) {
                        val sw = 1.9.dp.toPx() * scale
                        val pad = sw * 1.1f
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val diamondPath = Path().apply {
                            moveTo(cx, pad)
                            lineTo(size.width - pad, cy)
                            lineTo(cx, size.height - pad)
                            lineTo(pad, cy)
                            close()
                        }
                        drawPath(
                            path = diamondPath,
                            color = contentColor.copy(alpha = 0.22f),
                            style = Stroke(width = sw, join = StrokeJoin.Round)
                        )
                        val measure = PathMeasure()
                        measure.setPath(diamondPath, forceClosed = true)
                        val activePath = Path()
                        measure.getSegment(0f, measure.length * fraction, activePath, startWithMoveTo = true)
                        drawPath(
                            path = activePath,
                            color = gaugeFillTint,
                            style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                    }
                    if (isCharging && !showPercentage) {
                        Icon(
                            imageVector = Icons.Default.Bolt,
                            contentDescription = null,
                            tint = chargingColor,
                            modifier = Modifier.size(d(9.5f))
                        )
                    } else if (showPercentage) {
                        Text(
                            text = "$pct",
                            fontSize = (baseFontSize.value * 0.60f * scale).sp,
                            fontWeight = FontWeight.ExtraBold,
                            style = TabularStyle,
                            color = contentColor,
                            maxLines = 1
                        )
                    }
                }
            }

            // 37. DOT_MATRIX: 5 circular LED dot nodes lighting up proportionally + %
            BatteryIndicatorStyle.DOT_MATRIX -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(d(5f))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(d(2.5f))
                    ) {
                        val dots = 5
                        val litDots = ((pct + 10) / 20).coerceIn(if (pct > 0) 1 else 0, dots)
                        for (i in 0 until dots) {
                            val active = i < litDots
                            Box(
                                modifier = Modifier
                                    .size(d(if (active) 5.2f else 4.2f))
                                    .clip(CircleShape)
                                    .background(if (active) gaugeFillTint else contentColor.copy(alpha = 0.22f))
                            )
                        }
                    }
                    if (showPercentage) {
                        Text(
                            text = pctText,
                            fontSize = scaledSp,
                            fontWeight = baseFontWeight,
                            style = TabularStyle,
                            color = contentColor,
                            maxLines = 1
                        )
                    }
                    if (isCharging) {
                        Icon(
                            imageVector = Icons.Default.Bolt,
                            contentDescription = null,
                            tint = chargingColor,
                            modifier = Modifier.size(d(11f))
                        )
                    }
                }
            }

            // 38. STEPPED_RULER: Precision scale ticks filling horizontally + %
            BatteryIndicatorStyle.STEPPED_RULER -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(d(5f))
                ) {
                    Canvas(
                        modifier = Modifier
                            .width(d(27f))
                            .height(d(11f))
                    ) {
                        val ticks = 9
                        val lit = ((pct * ticks + 50) / 100).coerceIn(if (pct > 0) 1 else 0, ticks)
                        val sw = 1.6.dp.toPx() * scale
                        val stepX = (size.width - sw) / (ticks - 1)
                        for (i in 0 until ticks) {
                            val isMajor = i % 2 == 0
                            val x = sw / 2f + i * stepX
                            val topY = if (isMajor) 0f else size.height * 0.34f
                            drawLine(
                                color = if (i < lit) gaugeFillTint else contentColor.copy(alpha = 0.24f),
                                start = Offset(x, topY),
                                end = Offset(x, size.height),
                                strokeWidth = sw,
                                cap = StrokeCap.Round
                            )
                        }
                    }
                    if (showPercentage) {
                        Text(
                            text = pctText,
                            fontSize = scaledSp,
                            fontWeight = baseFontWeight,
                            style = TabularStyle,
                            color = contentColor,
                            maxLines = 1
                        )
                    }
                    if (isCharging) {
                        Icon(
                            imageVector = Icons.Default.Bolt,
                            contentDescription = null,
                            tint = chargingColor,
                            modifier = Modifier.size(d(11f))
                        )
                    }
                }
            }

            // 39. SIGNAL_WEDGES: Ascending diagonal triangle wedge ramp + %
            BatteryIndicatorStyle.SIGNAL_WEDGES -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(d(5.5f))
                ) {
                    Canvas(
                        modifier = Modifier
                            .width(d(25f))
                            .height(d(11.5f))
                    ) {
                        val wedge = Path().apply {
                            moveTo(0f, size.height)
                            lineTo(size.width, size.height)
                            lineTo(size.width, 0f)
                            close()
                        }
                        drawPath(
                            path = wedge,
                            color = contentColor.copy(alpha = 0.22f)
                        )
                        val splitX = size.width * fraction
                        if (splitX > 0f) {
                            clipRect(right = splitX) {
                                drawPath(
                                    path = wedge,
                                    color = gaugeFillTint
                                )
                            }
                        }
                    }
                    if (showPercentage) {
                        Text(
                            text = pctText,
                            fontSize = scaledSp,
                            fontWeight = baseFontWeight,
                            style = TabularStyle,
                            color = contentColor,
                            maxLines = 1
                        )
                    }
                    if (isCharging) {
                        Icon(
                            imageVector = Icons.Default.Bolt,
                            contentDescription = null,
                            tint = chargingColor,
                            modifier = Modifier.size(d(11f))
                        )
                    }
                }
            }

            // 40. DUAL_RAIL: Symmetric top and bottom meter rails sandwiching %
            BatteryIndicatorStyle.DUAL_RAIL -> {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(d(1.8f))
                ) {
                    val railW = d(if (showPercentage) 28f else 20f)
                    Box(
                        modifier = Modifier
                            .width(railW)
                            .height(d(2.4f))
                            .clip(CircleShape)
                            .background(contentColor.copy(alpha = 0.22f))
                    ) {
                        Box(
                            modifier = Modifier
                                .width(railW * fraction)
                                .height(d(2.4f))
                                .clip(CircleShape)
                                .background(gaugeFillTint)
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(d(2f))
                    ) {
                        if (showPercentage) {
                            Text(
                                text = "$pct%",
                                fontSize = (baseFontSize.value * 0.90f * scale).sp,
                                fontWeight = FontWeight.ExtraBold,
                                style = TabularStyle,
                                color = contentColor,
                                maxLines = 1
                            )
                        }
                        if (isCharging || !showPercentage) {
                            Icon(
                                imageVector = if (isCharging) Icons.Default.Bolt else Icons.Default.BatteryFull,
                                contentDescription = null,
                                tint = gaugeFillTint,
                                modifier = Modifier.size(d(10.5f))
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .width(railW)
                            .height(d(2.4f))
                            .clip(CircleShape)
                            .background(contentColor.copy(alpha = 0.22f))
                    ) {
                        Box(
                            modifier = Modifier
                                .width(railW * fraction)
                                .height(d(2.4f))
                                .clip(CircleShape)
                                .background(gaugeFillTint)
                        )
                    }
                }
            }

            // 41. ICON_INSIDE: Upright classic battery icon with percentage inside body
            BatteryIndicatorStyle.ICON_INSIDE -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(d(2.5f))
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .width(d(5.5f))
                                .height(d(2f))
                                .clip(RoundedCornerShape(topStart = d(1.2f), topEnd = d(1.2f)))
                                .background(contentColor.copy(alpha = 0.65f))
                        )
                        Box(
                            modifier = Modifier
                                .width(d(15f))
                                .height(d(18.5f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.matchParentSize()) {
                                val r = 3.dp.toPx() * scale
                                drawRoundRect(
                                    color = contentColor.copy(alpha = 0.22f),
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
                                drawRoundRect(
                                    color = contentColor.copy(alpha = 0.58f),
                                    cornerRadius = CornerRadius(r, r),
                                    style = Stroke(width = 1.dp.toPx() * scale)
                                )
                            }
                            if (showPercentage) {
                                Text(
                                    text = "$pct",
                                    fontSize = (baseFontSize.value * 0.68f * scale).sp,
                                    fontWeight = FontWeight.Black,
                                    style = TabularStyle,
                                    color = if (fraction > 0.45f) onAccentColor else contentColor,
                                    maxLines = 1
                                )
                            } else if (isCharging) {
                                Icon(
                                    imageVector = Icons.Default.Bolt,
                                    contentDescription = null,
                                    tint = if (fraction > 0.45f) onAccentColor else chargingColor,
                                    modifier = Modifier.size(d(9.5f))
                                )
                            }
                        }
                    }
                    if (isCharging && showPercentage) {
                        Icon(
                            imageVector = Icons.Default.Bolt,
                            contentDescription = null,
                            tint = chargingColor,
                            modifier = Modifier.size(d(11.5f))
                        )
                    }
                }
            }

            // 42. SLANT_CELL: Forward-tilted parallelogram horizontal battery cell + %
            BatteryIndicatorStyle.SLANT_CELL -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(d(5f))
                ) {
                    Canvas(
                        modifier = Modifier
                            .width(d(25f))
                            .height(d(12f))
                    ) {
                        val skew = 3.6.dp.toPx() * scale
                        val nubW = 2.dp.toPx() * scale
                        val nubGap = 1.6.dp.toPx() * scale
                        val bodyW = size.width - nubW - nubGap - skew
                        val h = size.height
                        val bodyPath = Path().apply {
                            moveTo(skew, 0f)
                            lineTo(skew + bodyW, 0f)
                            lineTo(bodyW, h)
                            lineTo(0f, h)
                            close()
                        }
                        drawPath(
                            path = bodyPath,
                            color = contentColor.copy(alpha = 0.16f)
                        )
                        val fillLimit = (skew + bodyW) * fraction
                        if (fillLimit > 0f) {
                            clipRect(right = fillLimit) {
                                drawPath(
                                    path = bodyPath,
                                    color = gaugeFillTint
                                )
                            }
                        }
                        drawPath(
                            path = bodyPath,
                            color = contentColor.copy(alpha = 0.68f),
                            style = Stroke(width = 1.2.dp.toPx() * scale, join = StrokeJoin.Round)
                        )
                        // Slanted positive nub
                        val nubTopY = h * 0.25f
                        val nubBotY = h * 0.75f
                        val nubOffsetTop = skew * (1f - nubTopY / h) + bodyW + nubGap
                        val nubOffsetBot = skew * (1f - nubBotY / h) + bodyW + nubGap
                        val nubPath = Path().apply {
                            moveTo(nubOffsetTop, nubTopY)
                            lineTo(nubOffsetTop + nubW, nubTopY)
                            lineTo(nubOffsetBot + nubW, nubBotY)
                            lineTo(nubOffsetBot, nubBotY)
                            close()
                        }
                        drawPath(
                            path = nubPath,
                            color = contentColor.copy(alpha = 0.65f)
                        )
                    }
                    if (showPercentage) {
                        Text(
                            text = pctText,
                            fontSize = scaledSp,
                            fontWeight = baseFontWeight,
                            style = TabularStyle,
                            color = contentColor,
                            maxLines = 1
                        )
                    }
                    if (isCharging) {
                        Icon(
                            imageVector = Icons.Default.Bolt,
                            contentDescription = null,
                            tint = chargingColor,
                            modifier = Modifier.size(d(11f))
                        )
                    }
                }
            }

            // 43. DETACHED_CAP: Outlined battery shell with floating air-gapped terminal cap
            BatteryIndicatorStyle.DETACHED_CAP -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(d(5f))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(d(2.2f))
                    ) {
                        Box(
                            modifier = Modifier
                                .width(d(21f))
                                .height(d(12f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.matchParentSize()) {
                                val r = size.height * 0.36f
                                val sw = 1.2.dp.toPx() * scale
                                val pad = 2.3.dp.toPx() * scale
                                val innerW = (size.width - pad * 2f).coerceAtLeast(1f)
                                val innerH = (size.height - pad * 2f).coerceAtLeast(1f)
                                drawRoundRect(
                                    color = contentColor.copy(alpha = 0.62f),
                                    cornerRadius = CornerRadius(r, r),
                                    style = Stroke(width = sw)
                                )
                                drawRoundRect(
                                    color = contentColor.copy(alpha = 0.14f),
                                    topLeft = Offset(pad, pad),
                                    size = Size(innerW, innerH),
                                    cornerRadius = CornerRadius(r * 0.55f, r * 0.55f)
                                )
                                val fillW = (innerW * fraction).coerceAtLeast(0f)
                                if (fillW > 0f) {
                                    drawRoundRect(
                                        color = gaugeFillTint,
                                        topLeft = Offset(pad, pad),
                                        size = Size(fillW, innerH),
                                        cornerRadius = CornerRadius(r * 0.55f, r * 0.55f)
                                    )
                                }
                            }
                            if (isCharging) {
                                Icon(
                                    imageVector = Icons.Default.Bolt,
                                    contentDescription = null,
                                    tint = if (fraction > 0.45f) onAccentColor else chargingColor,
                                    modifier = Modifier.size(d(8.5f))
                                )
                            }
                        }
                        // Floating detached capsule terminal cap
                        Box(
                            modifier = Modifier
                                .width(d(2.4f))
                                .height(d(5.8f))
                                .clip(CircleShape)
                                .background(gaugeFillTint)
                        )
                    }
                    if (showPercentage) {
                        Text(
                            text = pctText,
                            fontSize = scaledSp,
                            fontWeight = baseFontWeight,
                            style = TabularStyle,
                            color = contentColor,
                            maxLines = 1
                        )
                    }
                }
            }

            // 44. TEXT_ONLY: Clean minimal numeric percentage with subtle status accent
            BatteryIndicatorStyle.TEXT_ONLY -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(d(3f))
                ) {
                    if (isCharging) {
                        Icon(
                            imageVector = Icons.Default.Bolt,
                            contentDescription = null,
                            tint = chargingColor,
                            modifier = Modifier.size(d(12f))
                        )
                    }
                    Text(
                        text = if (showPercentage) pctText else "$pct",
                        fontSize = (baseFontSize.value * 1.05f * scale).sp,
                        fontWeight = FontWeight.ExtraBold,
                        style = TabularStyle,
                        color = if (pct <= 15) lowColor else contentColor,
                        maxLines = 1
                    )
                    if (!isCharging) {
                        Box(
                            modifier = Modifier
                                .size(d(4.2f))
                                .clip(CircleShape)
                                .background(gaugeFillTint)
                        )
                    }
                }
            }
        }
    }
}
