package com.example.ui.overlay

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DataUsage
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ComplicationLayoutStyle
import com.example.model.LargeTileCustomStyle
import com.example.model.QsTileModel
import com.example.model.TileState
import com.example.ui.theme.LocalIsDarkTheme
import kotlin.math.roundToInt

/**
 * Renders any complication tile using its selected size-specific [ComplicationLayoutStyle]
 * (all buckets: 1×1, 2×1, 1×2, 2×2, Wide 3×1/4×1, and Large Custom 3×2/4×2/etc.).
 * Every layout adapts dynamically to `(cardWidth, cardHeight)` so elements never squish or overflow.
 */
@Composable
fun SizedComplicationStyleGridCell(
    tile: QsTileModel,
    style: ComplicationLayoutStyle,
    cornerDp: Float,
    accentColor: Color,
    inactiveTrackColor: Color,
    isInteractive: Boolean,
    largeTileStyle: LargeTileCustomStyle?,
    tileWidth: Dp,
    tileHeight: Dp,
    shapeWidth: Dp,
    shapeHeight: Dp,
    progressOverride: Float? = null,
    sublineOverride: String? = null,
    onClick: () -> Unit = {},
    onLongClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val isActive = tile.state == TileState.ACTIVE
    val spec = tile.complicationSpec

    val rawProgress = (progressOverride ?: spec?.progress ?: if (isActive) 1f else 0f).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = rawProgress,
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "sized_comp_progress_${tile.id}"
    )
    val titleText = tile.label.ifBlank { spec?.title ?: "Complication" }
    val valueText = sublineOverride?.takeIf { it.isNotBlank() }
        ?: spec?.subline?.takeIf { it.isNotBlank() }
        ?: tile.subtitle.takeIf { it.isNotBlank() }
        ?: "${(rawProgress * 100f).roundToInt()}%"
    val iconVector = spec?.icon ?: tile.iconVector ?: Icons.Default.DataUsage

    val palette = rememberComplicationWidgetPalette(
        accentColor = accentColor,
        inactiveTrackColor = inactiveTrackColor,
        largeTileStyle = largeTileStyle,
        isDark = isDark,
        isActive = isActive,
        semanticAccentOverride = spec?.accentColor
    )

    ComplicationWidgetGridCellWrapper(
        tile = tile,
        fallbackLabel = titleText,
        subtitleOverride = valueText,
        accentColor = palette.primaryFill,
        tileWidth = tileWidth,
        tileHeight = tileHeight,
        shapeWidth = shapeWidth,
        shapeHeight = shapeHeight,
        modifier = modifier
    ) { cardW, cardH, _ ->
        ComplicationWidgetCardSurface(
            palette = palette,
            cornerDp = cornerDp,
            isInteractive = isInteractive,
            semanticDescription = "$titleText $valueText",
            tag = "sized_complication_${style.id}_${tile.id}",
            onClick = onClick,
            onLongClick = onLongClick,
            modifier = Modifier
                .size(width = cardW, height = cardH)
                .semantics { stateDescription = "complication_style_${style.id}" }
        ) {
            when (style) {
                // ── 1×1 Compact ────────────────────────────────────────────
                ComplicationLayoutStyle.COMPACT_RING_BADGE ->
                    CompactRingBadgeContent(iconVector, valueText, animatedProgress, palette)
                ComplicationLayoutStyle.CORNER_DIAL ->
                    CornerDialContent(iconVector, valueText, animatedProgress, palette)
                ComplicationLayoutStyle.LIQUID_FILL ->
                    LiquidFillContent(iconVector, valueText, animatedProgress, palette)
                ComplicationLayoutStyle.SPLIT_METER ->
                    SplitMeterContent(iconVector, valueText, animatedProgress, palette)

                // ── 2×1 Pill ───────────────────────────────────────────────
                ComplicationLayoutStyle.METRO_SPLIT ->
                    MetroSplit2x1Content(iconVector, titleText, valueText, animatedProgress, palette)
                ComplicationLayoutStyle.CAPSULE_GAUGE ->
                    CapsuleGauge2x1Content(iconVector, titleText, valueText, animatedProgress, palette)
                ComplicationLayoutStyle.DUAL_PILL_HEADER ->
                    DualPillHeader2x1Content(iconVector, titleText, valueText, animatedProgress, palette)

                // ── 1×2 Column ─────────────────────────────────────────────
                ComplicationLayoutStyle.VERTICAL_TOWER ->
                    VerticalTower1x2Content(iconVector, titleText, valueText, animatedProgress, palette)
                ComplicationLayoutStyle.TOP_VALUE_STACK ->
                    TopValueStack1x2Content(iconVector, titleText, valueText, animatedProgress, palette)
                ComplicationLayoutStyle.FLOATING_ORBIT ->
                    FloatingOrbit1x2Content(iconVector, titleText, valueText, animatedProgress, palette)
                ComplicationLayoutStyle.THERMOMETER_FILL ->
                    ThermometerFill1x2Content(iconVector, titleText, valueText, animatedProgress, palette)

                // ── 2×2 Hero ───────────────────────────────────────────────
                ComplicationLayoutStyle.EDITORIAL_HERO ->
                    EditorialHero2x2Content(iconVector, titleText, valueText, animatedProgress, palette)
                ComplicationLayoutStyle.RING_DASHBOARD ->
                    RingDashboard2x2Content(iconVector, titleText, valueText, animatedProgress, palette)
                ComplicationLayoutStyle.BENTO_QUAD ->
                    BentoQuad2x2Content(iconVector, titleText, valueText, animatedProgress, palette)
                ComplicationLayoutStyle.RADIAL_CORNER_ACCENT ->
                    RadialCornerAccent2x2Content(iconVector, titleText, valueText, animatedProgress, palette)

                // ── Wide Strip (3×1 / 4×1) ─────────────────────────────────
                ComplicationLayoutStyle.HORIZON_DASH ->
                    HorizonDashWideContent(iconVector, titleText, valueText, animatedProgress, palette)
                ComplicationLayoutStyle.TICKER_PILLS ->
                    TickerPillsWideContent(iconVector, titleText, valueText, animatedProgress, palette)
                ComplicationLayoutStyle.WAVE_BANNER ->
                    WaveBannerWideContent(iconVector, titleText, valueText, animatedProgress, palette)
                ComplicationLayoutStyle.SPLIT_TELEMETRY ->
                    SplitTelemetryWideContent(iconVector, titleText, valueText, animatedProgress, palette)

                // ── Large Custom (3×2, 4×2, 2×3, etc.) ─────────────────────
                ComplicationLayoutStyle.COMMAND_DECK ->
                    CommandDeckCustomContent(iconVector, titleText, valueText, animatedProgress, palette)
                ComplicationLayoutStyle.GLASS_KPI ->
                    GlassKpiCustomContent(iconVector, titleText, valueText, animatedProgress, palette)
                ComplicationLayoutStyle.SIDE_RAIL_METRIC ->
                    SideRailMetricCustomContent(iconVector, titleText, valueText, animatedProgress, palette)
                ComplicationLayoutStyle.SPLIT_CANVAS ->
                    SplitCanvasCustomContent(iconVector, titleText, valueText, animatedProgress, palette)

                // Fallback (DEFAULT or QQS_ROW_2X1 routed elsewhere)
                else ->
                    MetroSplit2x1Content(iconVector, titleText, valueText, animatedProgress, palette)
            }
        }
    }
}

// ============================================================================
// Shared Responsive Primitives
// ============================================================================

@Composable
private fun ComplicationMiniArcRing(
    progress: Float,
    fillColor: Color,
    trackColor: Color,
    strokeWidth: Dp,
    openBottom: Boolean = false,
    modifier: Modifier = Modifier,
    centerContent: @Composable () -> Unit
) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = strokeWidth.toPx().coerceAtLeast(1.5f)
            val inset = strokePx / 2f
            val arcSize = Size(
                (size.width - strokePx).coerceAtLeast(1f),
                (size.height - strokePx).coerceAtLeast(1f)
            )
            val startAngle = if (openBottom) 135f else -90f
            val fullSweep = if (openBottom) 270f else 360f
            val stroke = Stroke(width = strokePx, cap = StrokeCap.Round)
            drawArc(
                color = trackColor,
                startAngle = startAngle,
                sweepAngle = fullSweep,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = stroke
            )
            val sweep = fullSweep * progress.coerceIn(0f, 1f)
            if (sweep > 1f) {
                drawArc(
                    color = fillColor,
                    startAngle = startAngle,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = stroke
                )
            }
        }
        centerContent()
    }
}

@Composable
private fun ComplicationSteppedBlocks(
    progress: Float,
    segments: Int,
    fillColor: Color,
    trackColor: Color,
    modifier: Modifier = Modifier
) {
    val safeSegments = segments.coerceIn(4, 16)
    val litCount = (progress.coerceIn(0f, 1f) * safeSegments + 0.25f).toInt().coerceIn(0, safeSegments)
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (idx in 0 until safeSegments) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(percent = 50))
                    .background(if (idx < litCount) fillColor else trackColor)
            )
        }
    }
}

private fun crispTextStyle(fontSizeSp: Float, weight: FontWeight = FontWeight.SemiBold): TextStyle =
    TextStyle(
        fontSize = fontSizeSp.sp,
        fontWeight = weight,
        platformStyle = PlatformTextStyle(includeFontPadding = false)
    )

// ============================================================================
// 1×1 COMPACT STYLES
// ============================================================================

@Composable
private fun CompactRingBadgeContent(
    icon: ImageVector,
    value: String,
    progress: Float,
    palette: ComplicationWidgetPalette
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(5.dp),
        contentAlignment = Alignment.Center
    ) {
        val minDim = minOf(maxWidth, maxHeight)
        val showPill = maxHeight >= 46.dp
        val ringSide = if (showPill) (minDim * 0.54f).coerceIn(22.dp, 40.dp) else (minDim * 0.72f).coerceIn(24.dp, 44.dp)
        val iconSide = (ringSide * 0.54f).coerceIn(12.dp, 22.dp)
        val fontSp = (minDim.value * 0.16f).coerceIn(8.5f, 11.5f)

        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically)
        ) {
            ComplicationMiniArcRing(
                progress = progress,
                fillColor = palette.primaryFill,
                trackColor = palette.trackFill,
                strokeWidth = (ringSide * 0.11f).coerceIn(2.5.dp, 4.dp),
                modifier = Modifier.size(ringSide)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = palette.primaryFill,
                    modifier = Modifier.size(iconSide)
                )
            }
            if (showPill) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(percent = 50))
                        .background(palette.iconContainerBg)
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = value,
                        color = palette.titleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = tabularTextStyle(fontSp, FontWeight.Bold)
                    )
                }
            }
        }
    }
}

@Composable
private fun CornerDialContent(
    icon: ImageVector,
    value: String,
    progress: Float,
    palette: ComplicationWidgetPalette
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val minDim = minOf(maxWidth, maxHeight)
        val pad = (minDim * 0.12f).coerceIn(5.dp, 10.dp)
        val chipSize = (minDim * 0.38f).coerceIn(18.dp, 28.dp)
        val valueSp = (minDim.value * 0.25f).coerceIn(10.5f, 17f)

        // Bottom edge progress track
        Canvas(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(4.dp)
        ) {
            drawRect(color = palette.trackFill, size = size)
            val fillW = (size.width * progress.coerceIn(0f, 1f)).coerceIn(0f, size.width)
            if (fillW > 1f) {
                drawRect(color = palette.primaryFill, size = Size(fillW, size.height))
            }
        }

        // Top-right icon chip
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = pad, end = pad)
                .size(chipSize)
                .clip(CircleShape)
                .background(palette.iconContainerBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = palette.primaryFill,
                modifier = Modifier.size((chipSize * 0.58f).coerceIn(11.dp, 16.dp))
            )
        }

        // Bottom-left bold value
        Text(
            text = value,
            color = palette.titleColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = tabularTextStyle(valueSp, FontWeight.ExtraBold),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = pad, end = pad, bottom = pad + 3.dp)
        )
    }
}

@Composable
private fun LiquidFillContent(
    icon: ImageVector,
    value: String,
    progress: Float,
    palette: ComplicationWidgetPalette
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val minDim = minOf(maxWidth, maxHeight)
        val iconSide = (minDim * 0.34f).coerceIn(15.dp, 24.dp)
        val valueSp = (minDim.value * 0.19f).coerceIn(9.5f, 13.5f)
        val showValue = maxHeight >= 44.dp

        // Rising vertical tonal fill
        Canvas(modifier = Modifier.fillMaxSize()) {
            val h = (size.height * progress.coerceIn(0f, 1f)).coerceIn(0f, size.height)
            if (h > 1f) {
                drawRect(
                    color = palette.primaryFill.copy(alpha = 0.24f),
                    topLeft = Offset(0f, size.height - h),
                    size = Size(size.width, h)
                )
                drawLine(
                    color = palette.primaryFill.copy(alpha = 0.85f),
                    start = Offset(0f, size.height - h),
                    end = Offset(size.width, size.height - h),
                    strokeWidth = 2.dp.toPx()
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = palette.primaryFill,
                modifier = Modifier.size(iconSide)
            )
            if (showValue) {
                Text(
                    text = value,
                    color = palette.titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = tabularTextStyle(valueSp, FontWeight.Bold)
                )
            }
        }
    }
}

@Composable
private fun SplitMeterContent(
    icon: ImageVector,
    value: String,
    progress: Float,
    palette: ComplicationWidgetPalette
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val minDim = minOf(maxWidth, maxHeight)
        val iconSide = (minDim * 0.32f).coerceIn(14.dp, 22.dp)
        val valueSp = (minDim.value * 0.20f).coerceIn(9.5f, 13.5f)

        Column(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(palette.iconContainerBg.copy(alpha = 0.7f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = palette.primaryFill,
                    modifier = Modifier.size(iconSide)
                )
            }
            LinearMetricBar(
                progress = progress,
                fillColor = palette.primaryFill,
                trackColor = palette.trackFill,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.5.dp)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = value,
                    color = palette.titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = tabularTextStyle(valueSp, FontWeight.Bold)
                )
            }
        }
    }
}

// ============================================================================
// 2×1 PILL STYLES
// ============================================================================

@Composable
private fun MetroSplit2x1Content(
    icon: ImageVector,
    title: String,
    value: String,
    progress: Float,
    palette: ComplicationWidgetPalette
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 10.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        val compact = maxHeight < 46.dp
        val chipSize = (maxHeight * 0.64f).coerceIn(24.dp, 36.dp)
        val titleSp = if (compact) 10.5f else 12f
        val valueSp = (maxHeight.value * 0.27f).coerceIn(12f, 18f)

        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(chipSize)
                    .clip(RoundedCornerShape((chipSize * 0.34f).coerceIn(8.dp, 12.dp)))
                    .background(palette.iconContainerBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = palette.primaryFill,
                    modifier = Modifier.size((chipSize * 0.56f).coerceIn(14.dp, 20.dp))
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(if (compact) 3.dp else 5.dp)
            ) {
                Text(
                    text = title,
                    color = palette.titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = crispTextStyle(titleSp, FontWeight.SemiBold)
                )
                LinearMetricBar(
                    progress = progress,
                    fillColor = palette.primaryFill,
                    trackColor = palette.trackFill,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (compact) 4.dp else 5.dp)
                )
            }
            Text(
                text = value,
                color = palette.primaryFill,
                maxLines = 1,
                overflow = TextOverflow.Clip,
                style = tabularTextStyle(valueSp, FontWeight.ExtraBold)
            )
        }
    }
}

@Composable
private fun CapsuleGauge2x1Content(
    icon: ImageVector,
    title: String,
    value: String,
    progress: Float,
    palette: ComplicationWidgetPalette
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val compact = maxHeight < 46.dp
        val iconSize = (maxHeight * 0.42f).coerceIn(16.dp, 24.dp)
        val titleSp = if (compact) 11f else 12.5f
        val valueSp = if (compact) 10.5f else 11.5f

        // Full-bleed horizontal tonal fill
        Canvas(modifier = Modifier.fillMaxSize()) {
            val fillW = (size.width * progress.coerceIn(0f, 1f)).coerceIn(0f, size.width)
            if (fillW > 1f) {
                drawRect(
                    color = palette.primaryFill.copy(alpha = 0.22f),
                    size = Size(fillW, size.height)
                )
                drawRect(
                    color = palette.primaryFill,
                    topLeft = Offset((fillW - 2.5.dp.toPx()).coerceAtLeast(0f), 0f),
                    size = Size(2.5.dp.toPx(), size.height)
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = palette.primaryFill,
                modifier = Modifier.size(iconSize)
            )
            Text(
                text = title,
                color = palette.titleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = crispTextStyle(titleSp, FontWeight.Bold),
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(percent = 50))
                    .background(palette.primaryFill)
                    .padding(horizontal = 8.dp, vertical = if (compact) 2.dp else 3.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = value,
                    color = palette.onFillColor,
                    maxLines = 1,
                    style = tabularTextStyle(valueSp, FontWeight.Bold)
                )
            }
        }
    }
}

@Composable
private fun DualPillHeader2x1Content(
    icon: ImageVector,
    title: String,
    value: String,
    progress: Float,
    palette: ComplicationWidgetPalette
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 11.dp, vertical = 6.dp)
    ) {
        val compact = maxHeight < 48.dp
        val segments = (maxWidth.value / 16f).roundToInt().coerceIn(5, 10)
        val iconSize = if (compact) 14.dp else 16.dp
        val titleSp = if (compact) 10.5f else 12f
        val valueSp = if (compact) 10.5f else 11.5f

        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = palette.primaryFill,
                        modifier = Modifier.size(iconSize)
                    )
                    Text(
                        text = title,
                        color = palette.titleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = crispTextStyle(titleSp, FontWeight.SemiBold)
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = value,
                    color = palette.primaryFill,
                    maxLines = 1,
                    style = tabularTextStyle(valueSp, FontWeight.ExtraBold)
                )
            }
            ComplicationSteppedBlocks(
                progress = progress,
                segments = segments,
                fillColor = palette.primaryFill,
                trackColor = palette.trackFill,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (compact) 6.dp else 8.dp)
            )
        }
    }
}

// ============================================================================
// 1×2 COLUMN STYLES
// ============================================================================

@Composable
private fun VerticalTower1x2Content(
    icon: ImageVector,
    title: String,
    value: String,
    progress: Float,
    palette: ComplicationWidgetPalette
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 8.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        val chipSize = (maxWidth * 0.52f).coerceIn(24.dp, 36.dp)
        val showTitle = maxHeight >= 112.dp
        val barW = (maxWidth * 0.24f).coerceIn(10.dp, 18.dp)
        val valueSp = (maxWidth.value * 0.22f).coerceIn(11f, 15f)

        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(chipSize)
                    .clip(CircleShape)
                    .background(palette.iconContainerBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = palette.primaryFill,
                    modifier = Modifier.size((chipSize * 0.56f).coerceIn(14.dp, 20.dp))
                )
            }
            LinearMetricBar(
                progress = progress,
                fillColor = palette.primaryFill,
                trackColor = palette.trackFill,
                isVertical = true,
                modifier = Modifier
                    .width(barW)
                    .weight(1f)
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = value,
                    color = palette.titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = tabularTextStyle(valueSp, FontWeight.ExtraBold)
                )
                if (showTitle) {
                    Text(
                        text = title,
                        color = palette.subtitleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = crispTextStyle(9.5f, FontWeight.Medium)
                    )
                }
            }
        }
    }
}

@Composable
private fun TopValueStack1x2Content(
    icon: ImageVector,
    title: String,
    value: String,
    progress: Float,
    palette: ComplicationWidgetPalette
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 8.dp, vertical = 10.dp)
    ) {
        val chipSize = (maxWidth * 0.44f).coerceIn(22.dp, 32.dp)
        val valueSp = (maxWidth.value * 0.24f).coerceIn(11.5f, 16.5f)
        val showTitle = maxHeight >= 108.dp

        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = value,
                        color = palette.titleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = tabularTextStyle(valueSp, FontWeight.ExtraBold)
                    )
                    if (showTitle) {
                        Text(
                            text = title,
                            color = palette.subtitleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = crispTextStyle(9.5f, FontWeight.Medium)
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .size(chipSize)
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.iconContainerBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = palette.primaryFill,
                        modifier = Modifier.size((chipSize * 0.56f).coerceIn(13.dp, 18.dp))
                    )
                }
            }

            LinearMetricBar(
                progress = progress,
                fillColor = palette.primaryFill,
                trackColor = palette.trackFill,
                isVertical = true,
                modifier = Modifier
                    .width(6.dp)
                    .fillMaxHeight()
            )
        }
    }
}

@Composable
private fun FloatingOrbit1x2Content(
    icon: ImageVector,
    title: String,
    value: String,
    progress: Float,
    palette: ComplicationWidgetPalette
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(8.dp),
        contentAlignment = Alignment.Center
    ) {
        val ringSide = (minOf(maxWidth * 0.78f, maxHeight * 0.46f)).coerceIn(30.dp, 54.dp)
        val valueSp = (maxWidth.value * 0.22f).coerceIn(11f, 15.5f)
        val showTitle = maxHeight >= 106.dp

        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically)
        ) {
            ComplicationMiniArcRing(
                progress = progress,
                fillColor = palette.primaryFill,
                trackColor = palette.trackFill,
                strokeWidth = 4.dp,
                openBottom = true,
                modifier = Modifier.size(ringSide)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = palette.primaryFill,
                    modifier = Modifier.size((ringSide * 0.48f).coerceIn(15.dp, 24.dp))
                )
            }
            Text(
                text = value,
                color = palette.titleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = tabularTextStyle(valueSp, FontWeight.ExtraBold),
                textAlign = TextAlign.Center
            )
            if (showTitle) {
                Text(
                    text = title,
                    color = palette.subtitleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = crispTextStyle(10f, FontWeight.Medium),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun ThermometerFill1x2Content(
    icon: ImageVector,
    title: String,
    value: String,
    progress: Float,
    palette: ComplicationWidgetPalette
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val chipSize = (maxWidth * 0.48f).coerceIn(24.dp, 34.dp)
        val valueSp = (maxWidth.value * 0.23f).coerceIn(11.5f, 16f)
        val showTitle = maxHeight >= 104.dp

        Canvas(modifier = Modifier.fillMaxSize()) {
            val h = (size.height * progress.coerceIn(0f, 1f)).coerceIn(0f, size.height)
            if (h > 1f) {
                drawRect(
                    color = palette.primaryFill.copy(alpha = 0.26f),
                    topLeft = Offset(0f, size.height - h),
                    size = Size(size.width, h)
                )
                drawLine(
                    color = palette.primaryFill,
                    start = Offset(0f, size.height - h),
                    end = Offset(size.width, size.height - h),
                    strokeWidth = 2.5.dp.toPx()
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(chipSize)
                    .clip(CircleShape)
                    .background(palette.iconContainerBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = palette.primaryFill,
                    modifier = Modifier.size((chipSize * 0.56f).coerceIn(14.dp, 20.dp))
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = value,
                    color = palette.titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = tabularTextStyle(valueSp, FontWeight.ExtraBold)
                )
                if (showTitle) {
                    Text(
                        text = title,
                        color = palette.subtitleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = crispTextStyle(10f, FontWeight.Medium)
                    )
                }
            }
        }
    }
}

// ============================================================================
// 2×2 HERO STYLES
// ============================================================================

@Composable
private fun EditorialHero2x2Content(
    icon: ImageVector,
    title: String,
    value: String,
    progress: Float,
    palette: ComplicationWidgetPalette
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp)
    ) {
        val minDim = minOf(maxWidth, maxHeight)
        val chipSize = (minDim * 0.24f).coerceIn(28.dp, 38.dp)
        val valueSp = (minDim.value * 0.22f).coerceIn(20f, 34f)
        val titleSp = (minDim.value * 0.09f).coerceIn(11f, 14f)

        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(chipSize)
                        .clip(RoundedCornerShape(11.dp))
                        .background(palette.iconContainerBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = palette.primaryFill,
                        modifier = Modifier.size((chipSize * 0.56f).coerceIn(16.dp, 22.dp))
                    )
                }
                Text(
                    text = title,
                    color = palette.subtitleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = crispTextStyle(titleSp, FontWeight.SemiBold),
                    textAlign = TextAlign.End,
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 8.dp)
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = value,
                    color = palette.titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = tabularTextStyle(valueSp, FontWeight.ExtraBold)
                )
                LinearMetricBar(
                    progress = progress,
                    fillColor = palette.primaryFill,
                    trackColor = palette.trackFill,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                )
            }
        }
    }
}

@Composable
private fun RingDashboard2x2Content(
    icon: ImageVector,
    title: String,
    value: String,
    progress: Float,
    palette: ComplicationWidgetPalette
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(10.dp),
        contentAlignment = Alignment.Center
    ) {
        val minDim = minOf(maxWidth, maxHeight)
        val showBottomTitle = maxHeight >= 110.dp
        val ringSide = (minDim * if (showBottomTitle) 0.68f else 0.78f).coerceIn(58.dp, 120.dp)
        val valueSp = (ringSide.value * 0.24f).coerceIn(13f, 24f)
        val iconSide = (ringSide * 0.26f).coerceIn(14.dp, 24.dp)

        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.Center
            ) {
                ComplicationMiniArcRing(
                    progress = progress,
                    fillColor = palette.primaryFill,
                    trackColor = palette.trackFill,
                    strokeWidth = (ringSide * 0.10f).coerceIn(5.dp, 9.dp),
                    openBottom = true,
                    modifier = Modifier.size(ringSide)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = palette.primaryFill,
                            modifier = Modifier.size(iconSide)
                        )
                        Text(
                            text = value,
                            color = palette.titleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = tabularTextStyle(valueSp, FontWeight.ExtraBold)
                        )
                    }
                }
            }
            if (showBottomTitle) {
                Text(
                    text = title,
                    color = palette.subtitleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = crispTextStyle(11.5f, FontWeight.SemiBold)
                )
            }
        }
    }
}

@Composable
private fun BentoQuad2x2Content(
    icon: ImageVector,
    title: String,
    value: String,
    progress: Float,
    palette: ComplicationWidgetPalette
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(10.dp)
    ) {
        val minDim = minOf(maxWidth, maxHeight)
        val valueSp = (minDim.value * 0.21f).coerceIn(16f, 30f)
        val pctSp = (minDim.value * 0.085f).coerceIn(10f, 13f)

        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.iconContainerBg.copy(alpha = 0.72f))
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = palette.primaryFill,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = title,
                    color = palette.titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = crispTextStyle(12f, FontWeight.Bold),
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${(progress * 100f).roundToInt()}%",
                        color = palette.primaryFill,
                        maxLines = 1,
                        style = tabularTextStyle(pctSp, FontWeight.Bold)
                    )
                    Text(
                        text = value,
                        color = palette.titleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = tabularTextStyle(valueSp, FontWeight.ExtraBold)
                    )
                }
                LinearMetricBar(
                    progress = progress,
                    fillColor = palette.primaryFill,
                    trackColor = palette.trackFill,
                    isVertical = true,
                    modifier = Modifier
                        .width(16.dp)
                        .fillMaxHeight()
                )
            }
        }
    }
}

@Composable
private fun RadialCornerAccent2x2Content(
    icon: ImageVector,
    title: String,
    value: String,
    progress: Float,
    palette: ComplicationWidgetPalette
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val minDim = minOf(maxWidth, maxHeight)
        val watermarkSize = (minDim * 0.56f).coerceIn(48.dp, 88.dp)
        val valueSp = (minDim.value * 0.24f).coerceIn(20f, 34f)
        val titleSp = (minDim.value * 0.10f).coerceIn(11.5f, 15f)

        // Subtle decorative corner watermark icon
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = palette.primaryFill,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(8.dp)
                .size(watermarkSize)
                .alpha(0.14f)
        )

        // Top progress accent bar
        Canvas(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(5.dp)
        ) {
            drawRect(color = palette.trackFill, size = size)
            val fillW = (size.width * progress.coerceIn(0f, 1f)).coerceIn(0f, size.width)
            if (fillW > 1f) {
                drawRect(color = palette.primaryFill, size = Size(fillW, size.height))
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 14.dp, end = 14.dp, top = 16.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = title,
                color = palette.subtitleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = crispTextStyle(titleSp, FontWeight.SemiBold)
            )
            Text(
                text = value,
                color = palette.titleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = tabularTextStyle(valueSp, FontWeight.ExtraBold)
            )
        }
    }
}

// ============================================================================
// WIDE STRIP (3×1 / 4×1) STYLES
// ============================================================================

@Composable
private fun HorizonDashWideContent(
    icon: ImageVector,
    title: String,
    value: String,
    progress: Float,
    palette: ComplicationWidgetPalette
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        val compact = maxHeight < 48.dp
        val chipSize = (maxHeight * 0.68f).coerceIn(28.dp, 42.dp)
        val titleSp = if (compact) 11.5f else 13f
        val valueSp = (maxHeight.value * 0.30f).coerceIn(14f, 22f)

        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(chipSize)
                    .clip(CircleShape)
                    .background(palette.iconContainerBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = palette.primaryFill,
                    modifier = Modifier.size((chipSize * 0.54f).coerceIn(15.dp, 22.dp))
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp)
            ) {
                Text(
                    text = title,
                    color = palette.titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = crispTextStyle(titleSp, FontWeight.Bold)
                )
                LinearMetricBar(
                    progress = progress,
                    fillColor = palette.primaryFill,
                    trackColor = palette.trackFill,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (compact) 5.dp else 7.dp)
                )
            }
            Text(
                text = value,
                color = palette.primaryFill,
                maxLines = 1,
                style = tabularTextStyle(valueSp, FontWeight.ExtraBold)
            )
        }
    }
}

@Composable
private fun TickerPillsWideContent(
    icon: ImageVector,
    title: String,
    value: String,
    progress: Float,
    palette: ComplicationWidgetPalette
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        val compact = maxHeight < 48.dp
        val segments = (maxWidth.value / 26f).roundToInt().coerceIn(6, 14)

        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = palette.primaryFill,
                    modifier = Modifier.size(if (compact) 16.dp else 20.dp)
                )
                Text(
                    text = title,
                    color = palette.titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = crispTextStyle(if (compact) 11.5f else 13f, FontWeight.Bold)
                )
            }
            ComplicationSteppedBlocks(
                progress = progress,
                segments = segments,
                fillColor = palette.primaryFill,
                trackColor = palette.trackFill,
                modifier = Modifier
                    .weight(1f)
                    .height(if (compact) 8.dp else 11.dp)
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(percent = 50))
                    .background(palette.primaryFill)
                    .padding(horizontal = 10.dp, vertical = if (compact) 3.dp else 5.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = value,
                    color = palette.onFillColor,
                    maxLines = 1,
                    style = tabularTextStyle(if (compact) 11f else 12.5f, FontWeight.ExtraBold)
                )
            }
        }
    }
}

@Composable
private fun WaveBannerWideContent(
    icon: ImageVector,
    title: String,
    value: String,
    progress: Float,
    palette: ComplicationWidgetPalette
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val compact = maxHeight < 48.dp
        val valueSp = (maxHeight.value * 0.32f).coerceIn(15f, 24f)

        Canvas(modifier = Modifier.fillMaxSize()) {
            val fillW = (size.width * progress.coerceIn(0f, 1f)).coerceIn(0f, size.width)
            if (fillW > 1f) {
                drawRect(
                    color = palette.primaryFill.copy(alpha = 0.22f),
                    size = Size(fillW, size.height)
                )
                drawRect(
                    color = palette.primaryFill,
                    topLeft = Offset((fillW - 3.dp.toPx()).coerceAtLeast(0f), 0f),
                    size = Size(3.dp.toPx(), size.height)
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = palette.primaryFill,
                modifier = Modifier.size(if (compact) 18.dp else 24.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = title,
                    color = palette.titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = crispTextStyle(if (compact) 11.5f else 13f, FontWeight.Bold)
                )
                if (!compact) {
                    Text(
                        text = "${(progress * 100f).roundToInt()}% level",
                        color = palette.subtitleColor,
                        maxLines = 1,
                        style = tabularTextStyle(10.5f, FontWeight.Medium)
                    )
                }
            }
            Text(
                text = value,
                color = palette.titleColor,
                maxLines = 1,
                style = tabularTextStyle(valueSp, FontWeight.ExtraBold)
            )
        }
    }
}

@Composable
private fun SplitTelemetryWideContent(
    icon: ImageVector,
    title: String,
    value: String,
    progress: Float,
    palette: ComplicationWidgetPalette
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        val compact = maxHeight < 48.dp
        val ringSide = (maxHeight * 0.72f).coerceIn(28.dp, 44.dp)
        val valueSp = (maxHeight.value * 0.28f).coerceIn(13f, 20f)
        val barWidth = (maxWidth * 0.22f).coerceIn(36.dp, 72.dp)

        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ComplicationMiniArcRing(
                progress = progress,
                fillColor = palette.primaryFill,
                trackColor = palette.trackFill,
                strokeWidth = 3.5.dp,
                modifier = Modifier.size(ringSide)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = palette.primaryFill,
                    modifier = Modifier.size((ringSide * 0.48f).coerceIn(13.dp, 20.dp))
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    color = palette.titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = crispTextStyle(if (compact) 11.5f else 13f, FontWeight.Bold)
                )
                if (!compact) {
                    Text(
                        text = "${(progress * 100f).roundToInt()}%",
                        color = palette.subtitleColor,
                        maxLines = 1,
                        style = tabularTextStyle(10.5f, FontWeight.SemiBold)
                    )
                }
            }
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = value,
                    color = palette.primaryFill,
                    maxLines = 1,
                    style = tabularTextStyle(valueSp, FontWeight.ExtraBold)
                )
                LinearMetricBar(
                    progress = progress,
                    fillColor = palette.primaryFill,
                    trackColor = palette.trackFill,
                    modifier = Modifier
                        .width(barWidth)
                        .height(4.dp)
                )
            }
        }
    }
}

// ============================================================================
// LARGE CUSTOM (3×2, 4×2, 2×3, etc.) STYLES
// ============================================================================

@Composable
private fun CommandDeckCustomContent(
    icon: ImageVector,
    title: String,
    value: String,
    progress: Float,
    palette: ComplicationWidgetPalette
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp)
    ) {
        val isTall = maxHeight > maxWidth * 1.15f
        val minDim = minOf(maxWidth, maxHeight)
        val ringSide = (minDim * 0.66f).coerceIn(54.dp, 118.dp)
        val valueSp = (minDim.value * 0.19f).coerceIn(18f, 32f)

        if (isTall) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                ComplicationMiniArcRing(
                    progress = progress,
                    fillColor = palette.primaryFill,
                    trackColor = palette.trackFill,
                    strokeWidth = 7.dp,
                    openBottom = true,
                    modifier = Modifier.size(ringSide)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = palette.primaryFill,
                        modifier = Modifier.size((ringSide * 0.36f).coerceIn(20.dp, 36.dp))
                    )
                }
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = value,
                        color = palette.titleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = tabularTextStyle(valueSp, FontWeight.ExtraBold)
                    )
                    Text(
                        text = title,
                        color = palette.subtitleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = crispTextStyle(12.5f, FontWeight.SemiBold)
                    )
                    LinearMetricBar(
                        progress = progress,
                        fillColor = palette.primaryFill,
                        trackColor = palette.trackFill,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                ComplicationMiniArcRing(
                    progress = progress,
                    fillColor = palette.primaryFill,
                    trackColor = palette.trackFill,
                    strokeWidth = 7.dp,
                    openBottom = true,
                    modifier = Modifier.size(ringSide)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = palette.primaryFill,
                            modifier = Modifier.size((ringSide * 0.32f).coerceIn(18.dp, 28.dp))
                        )
                        Text(
                            text = "${(progress * 100f).roundToInt()}%",
                            color = palette.primaryFill,
                            maxLines = 1,
                            style = tabularTextStyle(11.5f, FontWeight.Bold)
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = title,
                        color = palette.subtitleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = crispTextStyle(13f, FontWeight.SemiBold)
                    )
                    Text(
                        text = value,
                        color = palette.titleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = tabularTextStyle(valueSp, FontWeight.ExtraBold)
                    )
                    LinearMetricBar(
                        progress = progress,
                        fillColor = palette.primaryFill,
                        trackColor = palette.trackFill,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun GlassKpiCustomContent(
    icon: ImageVector,
    title: String,
    value: String,
    progress: Float,
    palette: ComplicationWidgetPalette
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp)
    ) {
        val minDim = minOf(maxWidth, maxHeight)
        val valueSp = (minDim.value * 0.25f).coerceIn(22f, 40f)
        val segments = (maxWidth.value / 24f).roundToInt().coerceIn(8, 16)

        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(palette.iconContainerBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = palette.primaryFill,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = title,
                        color = palette.titleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = crispTextStyle(13.5f, FontWeight.Bold)
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(percent = 50))
                        .background(palette.iconContainerBg)
                        .padding(horizontal = 9.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "${(progress * 100f).roundToInt()}%",
                        color = palette.primaryFill,
                        maxLines = 1,
                        style = tabularTextStyle(11f, FontWeight.Bold)
                    )
                }
            }

            Text(
                text = value,
                color = palette.titleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = tabularTextStyle(valueSp, FontWeight.ExtraBold)
            )

            ComplicationSteppedBlocks(
                progress = progress,
                segments = segments,
                fillColor = palette.primaryFill,
                trackColor = palette.trackFill,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
            )
        }
    }
}

@Composable
private fun SideRailMetricCustomContent(
    icon: ImageVector,
    title: String,
    value: String,
    progress: Float,
    palette: ComplicationWidgetPalette
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp)
    ) {
        val minDim = minOf(maxWidth, maxHeight)
        val valueSp = (minDim.value * 0.24f).coerceIn(20f, 36f)
        val chipSize = (minDim * 0.24f).coerceIn(28.dp, 40.dp)

        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            LinearMetricBar(
                progress = progress,
                fillColor = palette.primaryFill,
                trackColor = palette.trackFill,
                isVertical = true,
                modifier = Modifier
                    .width(12.dp)
                    .fillMaxHeight()
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        color = palette.subtitleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = crispTextStyle(13f, FontWeight.SemiBold),
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .size(chipSize)
                            .clip(RoundedCornerShape(11.dp))
                            .background(palette.iconContainerBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = palette.primaryFill,
                            modifier = Modifier.size((chipSize * 0.54f).coerceIn(16.dp, 22.dp))
                        )
                    }
                }
                Text(
                    text = value,
                    color = palette.titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = tabularTextStyle(valueSp, FontWeight.ExtraBold)
                )
            }
        }
    }
}

@Composable
private fun SplitCanvasCustomContent(
    icon: ImageVector,
    title: String,
    value: String,
    progress: Float,
    palette: ComplicationWidgetPalette
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val minDim = minOf(maxWidth, maxHeight)
        val valueSp = (minDim.value * 0.26f).coerceIn(22f, 42f)

        Canvas(modifier = Modifier.fillMaxSize()) {
            val splitX = (size.width * progress.coerceIn(0f, 1f)).coerceIn(0f, size.width)
            if (splitX > 1f) {
                drawRect(
                    color = palette.primaryFill.copy(alpha = 0.24f),
                    size = Size(splitX, size.height)
                )
                drawLine(
                    color = palette.primaryFill,
                    start = Offset(splitX, 0f),
                    end = Offset(splitX, size.height),
                    strokeWidth = 3.dp.toPx()
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(palette.primaryFill),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = palette.onFillColor,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Text(
                    text = title,
                    color = palette.titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = crispTextStyle(14f, FontWeight.Bold)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Text(
                    text = "${(progress * 100f).roundToInt()}%",
                    color = palette.primaryFill,
                    maxLines = 1,
                    style = tabularTextStyle(13f, FontWeight.Bold)
                )
                Text(
                    text = value,
                    color = palette.titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = tabularTextStyle(valueSp, FontWeight.ExtraBold)
                )
            }
        }
    }
}
