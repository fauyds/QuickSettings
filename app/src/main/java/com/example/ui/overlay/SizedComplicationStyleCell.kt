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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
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
import com.example.model.ResolvedComplicationElementsConfig
import com.example.model.TileState
import com.example.model.isActionRailStyle
import com.example.model.isSplitContainersStyle
import com.example.ui.theme.LocalIsDarkTheme
import kotlin.math.roundToInt

/**
 * Renders any complication tile using its selected size-specific [ComplicationLayoutStyle]
 * (all buckets: 1×1, 2×1, 1×2, 2×2, Wide 3×1/4×1, and Large Custom 3×2/4×2/etc.).
 * Every layout adapts dynamically to `(cardWidth, cardHeight)` and honors per-complication
 * inside-element toggles (`showIcon`, `showTitle`, `showValue`, `showIndicator`, `showSecondaryMeta`)
 * as well as style-specific tuning (`indicatorThickness`, `flipArrangement`, `accentFillStyle`, `innerScale`).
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
    onAdjustBrightness: ((Float) -> Unit)? = null,
    onAdjustVolume: ((Float) -> Unit)? = null,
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
    val cfg = remember(largeTileStyle) {
        resolveComplicationElementsConfig(largeTileStyle, null)
    }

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
            useTransparentOuterSurface = style.isSplitContainersStyle,
            modifier = Modifier
                .size(width = cardW, height = cardH)
                .semantics { stateDescription = "complication_style_${style.id}" }
        ) {
            when (style) {
                // ── 1×1 Compact ────────────────────────────────────────────
                ComplicationLayoutStyle.COMPACT_RING_BADGE ->
                    CompactRingBadgeContent(tile.id, iconVector, valueText, animatedProgress, palette, cfg)
                ComplicationLayoutStyle.CORNER_DIAL ->
                    CornerDialContent(tile.id, iconVector, valueText, animatedProgress, palette, cfg)
                ComplicationLayoutStyle.LIQUID_FILL ->
                    LiquidFillContent(tile.id, iconVector, valueText, animatedProgress, palette, cfg)
                ComplicationLayoutStyle.SPLIT_METER ->
                    SplitMeterContent(tile.id, iconVector, valueText, animatedProgress, palette, cfg)
                ComplicationLayoutStyle.SPLIT_CONTAINERS_1X1 ->
                    SplitContainers1x1Content(tile.id, iconVector, valueText, animatedProgress, cornerDp, palette, cfg)

                // ── 2×1 Pill ───────────────────────────────────────────────
                ComplicationLayoutStyle.METRO_SPLIT ->
                    MetroSplit2x1Content(tile.id, iconVector, titleText, valueText, animatedProgress, palette, cfg)
                ComplicationLayoutStyle.CAPSULE_GAUGE ->
                    CapsuleGauge2x1Content(tile.id, iconVector, titleText, valueText, animatedProgress, palette, cfg)
                ComplicationLayoutStyle.DUAL_PILL_HEADER ->
                    DualPillHeader2x1Content(tile.id, iconVector, titleText, valueText, animatedProgress, palette, cfg)
                ComplicationLayoutStyle.SPLIT_CONTAINERS_2X1 ->
                    SplitContainers2x1Content(tile.id, iconVector, titleText, valueText, animatedProgress, cornerDp, palette, cfg)

                // ── 1×2 Column ─────────────────────────────────────────────
                ComplicationLayoutStyle.VERTICAL_TOWER ->
                    VerticalTower1x2Content(tile.id, iconVector, titleText, valueText, animatedProgress, palette, cfg)
                ComplicationLayoutStyle.TOP_VALUE_STACK ->
                    TopValueStack1x2Content(tile.id, iconVector, titleText, valueText, animatedProgress, palette, cfg)
                ComplicationLayoutStyle.FLOATING_ORBIT ->
                    FloatingOrbit1x2Content(tile.id, iconVector, titleText, valueText, animatedProgress, palette, cfg)
                ComplicationLayoutStyle.THERMOMETER_FILL ->
                    ThermometerFill1x2Content(tile.id, iconVector, titleText, valueText, animatedProgress, palette, cfg)
                ComplicationLayoutStyle.SPLIT_CONTAINERS_1X2 ->
                    SplitContainers1x2Content(tile.id, iconVector, titleText, valueText, animatedProgress, cornerDp, palette, cfg)

                // ── 2×2 Hero ───────────────────────────────────────────────
                ComplicationLayoutStyle.EDITORIAL_HERO ->
                    EditorialHero2x2Content(tile.id, iconVector, titleText, valueText, animatedProgress, palette, cfg)
                ComplicationLayoutStyle.RING_DASHBOARD ->
                    RingDashboard2x2Content(tile.id, iconVector, titleText, valueText, animatedProgress, palette, cfg)
                ComplicationLayoutStyle.BENTO_QUAD ->
                    BentoQuad2x2Content(tile.id, iconVector, titleText, valueText, animatedProgress, palette, cfg)
                ComplicationLayoutStyle.RADIAL_CORNER_ACCENT ->
                    RadialCornerAccent2x2Content(tile.id, iconVector, titleText, valueText, animatedProgress, palette, cfg)
                ComplicationLayoutStyle.SPLIT_CONTAINERS_2X2 ->
                    SplitContainers2x2Content(tile.id, iconVector, titleText, valueText, animatedProgress, cornerDp, palette, cfg)

                // ── Wide Strip (3×1 / 4×1) ─────────────────────────────────
                ComplicationLayoutStyle.HORIZON_DASH ->
                    HorizonDashWideContent(tile.id, iconVector, titleText, valueText, animatedProgress, palette, cfg)
                ComplicationLayoutStyle.TICKER_PILLS ->
                    TickerPillsWideContent(tile.id, iconVector, titleText, valueText, animatedProgress, palette, cfg)
                ComplicationLayoutStyle.SPLIT_TELEMETRY ->
                    SplitTelemetryWideContent(tile.id, iconVector, titleText, valueText, animatedProgress, palette, cfg)
                ComplicationLayoutStyle.SPLIT_CONTAINERS_WIDE ->
                    SplitContainersWideContent(tile.id, iconVector, titleText, valueText, animatedProgress, cornerDp, palette, cfg)

                // ── Large Custom (3×2, 4×2, 2×3, etc.) ─────────────────────
                ComplicationLayoutStyle.COMMAND_DECK ->
                    CommandDeckCustomContent(tile.id, iconVector, titleText, valueText, animatedProgress, palette, cfg)
                ComplicationLayoutStyle.GLASS_KPI ->
                    GlassKpiCustomContent(tile.id, iconVector, titleText, valueText, animatedProgress, palette, cfg)
                ComplicationLayoutStyle.SIDE_RAIL_METRIC ->
                    SideRailMetricCustomContent(tile.id, iconVector, titleText, valueText, animatedProgress, palette, cfg)
                ComplicationLayoutStyle.SPLIT_CANVAS ->
                    SplitCanvasCustomContent(tile.id, iconVector, titleText, valueText, animatedProgress, palette, cfg)
                ComplicationLayoutStyle.SPLIT_CONTAINERS_LARGE ->
                    SplitContainersLargeContent(tile.id, iconVector, titleText, valueText, animatedProgress, cornerDp, palette, cfg)

                else -> if (style.isActionRailStyle) {
                    ActionRailComplicationContent(
                        tile = tile,
                        fallbackIcon = iconVector,
                        fallbackTitle = titleText,
                        fallbackValue = valueText,
                        fallbackProgress = animatedProgress,
                        palette = palette,
                        cfg = cfg,
                        isInteractive = isInteractive,
                        onCardClick = onClick,
                        onAdjustBrightness = onAdjustBrightness,
                        onAdjustVolume = onAdjustVolume
                    )
                } else {
                    MetroSplit2x1Content(tile.id, iconVector, titleText, valueText, animatedProgress, palette, cfg)
                }
            }
        }
    }
}

// ============================================================================
// Shared Responsive Primitives
// ============================================================================

@Composable
private fun ComplicationIconChip(
    tileId: String,
    icon: ImageVector,
    tint: Color,
    bgColor: Color,
    chipSize: Dp,
    iconSize: Dp,
    shape: Shape,
    showChipBg: Boolean,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(chipSize)
            .clip(shape)
            .then(if (showChipBg) Modifier.background(bgColor) else Modifier)
            .testTag("sized_comp_icon_$tileId"),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
private fun ComplicationMiniArcRing(
    tileId: String,
    progress: Float,
    fillColor: Color,
    trackColor: Color,
    strokeWidth: Dp,
    showRing: Boolean = true,
    openBottom: Boolean = false,
    modifier: Modifier = Modifier,
    centerContent: @Composable () -> Unit
) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        if (showRing) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("sized_comp_indicator_$tileId")
            ) {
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
        }
        centerContent()
    }
}

@Composable
private fun ComplicationSteppedBlocks(
    tileId: String,
    progress: Float,
    segments: Int,
    fillColor: Color,
    trackColor: Color,
    modifier: Modifier = Modifier
) {
    val safeSegments = segments.coerceIn(4, 16)
    val litCount = (progress.coerceIn(0f, 1f) * safeSegments + 0.25f).toInt().coerceIn(0, safeSegments)
    Row(
        modifier = modifier.testTag("sized_comp_indicator_$tileId"),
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
    tileId: String,
    icon: ImageVector,
    value: String,
    progress: Float,
    palette: ComplicationWidgetPalette,
    cfg: ResolvedComplicationElementsConfig
) {
    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        val rawMinDim = minOf(maxWidth, maxHeight)
        val isCompactTile = rawMinDim < 52.dp
        val outerPad = if (isCompactTile) 3.dp else 5.dp
        val minDim = (rawMinDim - outerPad * 2).coerceAtLeast(24.dp)
        val showPill = cfg.showValue && maxHeight >= 28.dp
        val showTopUnit = cfg.showIcon || cfg.showIndicator
        val scale = cfg.innerScale
        val ringSide = if (showPill) {
            (minDim * (if (isCompactTile) 0.50f else 0.54f) * scale).coerceIn(16.dp, 44.dp)
        } else {
            (minDim * 0.72f * scale).coerceIn(22.dp, 48.dp)
        }
        val iconSide = (ringSide * 0.54f).coerceIn(10.dp, 26.dp)
        val fontSp = (minDim.value * (if (isCompactTile) 0.19f else 0.16f) * scale).coerceIn(7.5f, 13.5f)
        val stroke = (ringSide * 0.11f * cfg.indicatorThickness.strokeMultiplier).coerceIn(1.8.dp, 5.5.dp)
        val pillPadH = if (isCompactTile) 4.dp else 6.dp
        val pillPadV = if (isCompactTile) 1.dp else 2.dp
        val stackGap = if (isCompactTile) 1.5.dp else 3.dp

        val ringNode: @Composable () -> Unit = {
            if (showTopUnit) {
                ComplicationMiniArcRing(
                    tileId = tileId,
                    progress = progress,
                    fillColor = palette.primaryFill,
                    trackColor = palette.trackFill,
                    strokeWidth = stroke,
                    showRing = cfg.showIndicator,
                    modifier = Modifier.size(ringSide)
                ) {
                    if (cfg.showIcon) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = palette.primaryFill,
                            modifier = Modifier
                                .size(iconSide)
                                .testTag("sized_comp_icon_$tileId")
                        )
                    }
                }
            }
        }
        val pillNode: @Composable () -> Unit = {
            if (showPill) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(percent = 50))
                        .then(if (cfg.showSecondaryMeta) Modifier.background(palette.iconContainerBg) else Modifier)
                        .padding(horizontal = pillPadH, vertical = pillPadV),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = value,
                        color = palette.titleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = tabularTextStyle(fontSp, FontWeight.Bold),
                        modifier = Modifier.testTag("sized_comp_value_$tileId")
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(outerPad),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(stackGap, Alignment.CenterVertically)
        ) {
            if (cfg.flipArrangement) {
                pillNode()
                ringNode()
            } else {
                ringNode()
                pillNode()
            }
        }
    }
}

@Composable
private fun CornerDialContent(
    tileId: String,
    icon: ImageVector,
    value: String,
    progress: Float,
    palette: ComplicationWidgetPalette,
    cfg: ResolvedComplicationElementsConfig
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val minDim = minOf(maxWidth, maxHeight)
        val scale = cfg.innerScale
        val pad = (minDim * 0.12f).coerceIn(5.dp, 10.dp)
        val chipSize = (minDim * 0.38f * scale).coerceIn(16.dp, 32.dp)
        val valueSp = (minDim.value * 0.25f * scale).coerceIn(10f, 20f)
        val barH = (4.dp * cfg.indicatorThickness.strokeMultiplier).coerceIn(2.5.dp, 6.5.dp)

        if (cfg.showIndicator) {
            Canvas(
                modifier = Modifier
                    .align(if (cfg.flipArrangement) Alignment.TopCenter else Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(barH)
                    .testTag("sized_comp_indicator_$tileId")
            ) {
                drawRect(color = palette.trackFill, size = size)
                val fillW = (size.width * progress.coerceIn(0f, 1f)).coerceIn(0f, size.width)
                if (fillW > 1f) {
                    drawRect(color = palette.primaryFill, size = Size(fillW, size.height))
                }
            }
        }

        if (cfg.showIcon) {
            ComplicationIconChip(
                tileId = tileId,
                icon = icon,
                tint = palette.primaryFill,
                bgColor = palette.iconContainerBg,
                chipSize = chipSize,
                iconSize = (chipSize * 0.58f).coerceIn(10.dp, 19.dp),
                shape = CircleShape,
                showChipBg = cfg.showSecondaryMeta,
                modifier = Modifier
                    .align(if (cfg.flipArrangement) Alignment.TopStart else Alignment.TopEnd)
                    .padding(
                        top = pad + if (cfg.flipArrangement && cfg.showIndicator) barH else 0.dp,
                        start = if (cfg.flipArrangement) pad else 0.dp,
                        end = if (cfg.flipArrangement) 0.dp else pad
                    )
            )
        }

        if (cfg.showValue) {
            Text(
                text = value,
                color = palette.titleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = tabularTextStyle(valueSp, FontWeight.ExtraBold),
                modifier = Modifier
                    .align(if (cfg.flipArrangement) Alignment.BottomEnd else Alignment.BottomStart)
                    .padding(
                        start = pad,
                        end = pad,
                        bottom = pad + if (!cfg.flipArrangement && cfg.showIndicator) barH else 0.dp
                    )
                    .testTag("sized_comp_value_$tileId")
            )
        }
    }
}

@Composable
private fun LiquidFillContent(
    tileId: String,
    icon: ImageVector,
    value: String,
    progress: Float,
    palette: ComplicationWidgetPalette,
    cfg: ResolvedComplicationElementsConfig
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val minDim = minOf(maxWidth, maxHeight)
        val isCompactTile = minDim < 50.dp
        val scale = cfg.innerScale
        val iconSide = (minDim * 0.34f * scale).coerceIn(13.dp, 28.dp)
        val valueSp = (minDim.value * 0.19f * scale).coerceIn(8f, 16f)
        val showValue = cfg.showValue && maxHeight >= 28.dp
        val fillAlpha = cfg.accentFillAlpha(0.24f)
        val crestDp = (2.dp * cfg.indicatorThickness.strokeMultiplier).coerceIn(1.2.dp, 4.dp)

        if (cfg.showIndicator) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("sized_comp_indicator_$tileId")
            ) {
                val h = (size.height * progress.coerceIn(0f, 1f)).coerceIn(0f, size.height)
                if (h > 1f) {
                    val topY = if (cfg.flipArrangement) 0f else size.height - h
                    val crestY = if (cfg.flipArrangement) h else size.height - h
                    drawRect(
                        color = palette.primaryFill.copy(alpha = fillAlpha),
                        topLeft = Offset(0f, topY),
                        size = Size(size.width, h)
                    )
                    drawLine(
                        color = palette.primaryFill.copy(alpha = 0.85f),
                        start = Offset(0f, crestY),
                        end = Offset(size.width, crestY),
                        strokeWidth = crestDp.toPx()
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(if (isCompactTile) 3.dp else 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (isCompactTile) 1.5.dp else 3.dp, Alignment.CenterVertically)
        ) {
            if (cfg.showIcon) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = palette.primaryFill,
                    modifier = Modifier
                        .size(iconSide)
                        .testTag("sized_comp_icon_$tileId")
                )
            }
            if (showValue) {
                Text(
                    text = value,
                    color = palette.titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = tabularTextStyle(valueSp, FontWeight.Bold),
                    modifier = Modifier.testTag("sized_comp_value_$tileId")
                )
            }
        }
    }
}

@Composable
private fun SplitMeterContent(
    tileId: String,
    icon: ImageVector,
    value: String,
    progress: Float,
    palette: ComplicationWidgetPalette,
    cfg: ResolvedComplicationElementsConfig
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val minDim = minOf(maxWidth, maxHeight)
        val scale = cfg.innerScale
        val iconSide = (minDim * 0.32f * scale).coerceIn(13.dp, 26.dp)
        val valueSp = (minDim.value * 0.20f * scale).coerceIn(9.5f, 16f)
        val barH = (3.5.dp * cfg.indicatorThickness.strokeMultiplier).coerceIn(2.dp, 6.dp)

        val iconZone: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit = {
            if (cfg.showIcon) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .then(
                            if (cfg.showSecondaryMeta) {
                                Modifier.background(palette.iconContainerBg.copy(alpha = cfg.accentFillAlpha(0.7f).coerceAtMost(0.9f)))
                            } else Modifier
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = palette.primaryFill,
                        modifier = Modifier
                            .size(iconSide)
                            .testTag("sized_comp_icon_$tileId")
                    )
                }
            }
        }
        val valueZone: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit = {
            if (cfg.showValue) {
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
                        style = tabularTextStyle(valueSp, FontWeight.Bold),
                        modifier = Modifier.testTag("sized_comp_value_$tileId")
                    )
                }
            }
        }

        Column(modifier = Modifier.fillMaxSize()) {
            if (cfg.flipArrangement) {
                valueZone()
            } else {
                iconZone()
            }
            if (cfg.showIndicator) {
                LinearMetricBar(
                    progress = progress,
                    fillColor = palette.primaryFill,
                    trackColor = palette.trackFill,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(barH)
                        .testTag("sized_comp_indicator_$tileId")
                )
            }
            if (cfg.flipArrangement) {
                iconZone()
            } else {
                valueZone()
            }
        }
    }
}

// ============================================================================
// 2×1 PILL STYLES
// ============================================================================

@Composable
private fun MetroSplit2x1Content(
    tileId: String,
    icon: ImageVector,
    title: String,
    value: String,
    progress: Float,
    palette: ComplicationWidgetPalette,
    cfg: ResolvedComplicationElementsConfig
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 10.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        val compact = maxHeight < 46.dp
        val scale = cfg.innerScale
        val chipSize = (maxHeight * 0.64f * scale).coerceIn(22.dp, 40.dp)
        val titleSp = (if (compact) 10.5f else 12f) * scale
        val valueSp = (maxHeight.value * 0.27f * scale).coerceIn(11.5f, 21f)
        val barH = ((if (compact) 4f else 5f) * cfg.indicatorThickness.strokeMultiplier).coerceIn(2.5f, 8.5f).dp

        val iconNode: @Composable () -> Unit = {
            if (cfg.showIcon) {
                ComplicationIconChip(
                    tileId = tileId,
                    icon = icon,
                    tint = palette.primaryFill,
                    bgColor = palette.iconContainerBg,
                    chipSize = chipSize,
                    iconSize = (chipSize * 0.56f).coerceIn(13.dp, 23.dp),
                    shape = RoundedCornerShape((chipSize * 0.34f).coerceIn(8.dp, 12.dp)),
                    showChipBg = cfg.showSecondaryMeta
                )
            }
        }
        val middleNode: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {
            if (cfg.showTitle || cfg.showIndicator) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(if (compact) 3.dp else 5.dp)
                ) {
                    if (cfg.showTitle) {
                        Text(
                            text = title,
                            color = palette.titleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = crispTextStyle(titleSp.coerceIn(9f, 16f), FontWeight.SemiBold),
                            modifier = Modifier.testTag("sized_comp_title_$tileId")
                        )
                    }
                    if (cfg.showIndicator) {
                        LinearMetricBar(
                            progress = progress,
                            fillColor = palette.primaryFill,
                            trackColor = palette.trackFill,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(barH)
                                .testTag("sized_comp_indicator_$tileId")
                        )
                    }
                }
            } else {
                Spacer(modifier = Modifier.weight(1f))
            }
        }
        val valueNode: @Composable () -> Unit = {
            if (cfg.showValue) {
                Text(
                    text = value,
                    color = palette.primaryFill,
                    maxLines = 1,
                    overflow = TextOverflow.Clip,
                    style = tabularTextStyle(valueSp, FontWeight.ExtraBold),
                    modifier = Modifier.testTag("sized_comp_value_$tileId")
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (cfg.flipArrangement) {
                valueNode()
                middleNode()
                iconNode()
            } else {
                iconNode()
                middleNode()
                valueNode()
            }
        }
    }
}

@Composable
private fun CapsuleGauge2x1Content(
    tileId: String,
    icon: ImageVector,
    title: String,
    value: String,
    progress: Float,
    palette: ComplicationWidgetPalette,
    cfg: ResolvedComplicationElementsConfig
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val compact = maxHeight < 46.dp
        val scale = cfg.innerScale
        val iconSize = (maxHeight * 0.42f * scale).coerceIn(14.dp, 28.dp)
        val titleSp = ((if (compact) 11f else 12.5f) * scale).coerceIn(9.5f, 16f)
        val valueSp = ((if (compact) 10.5f else 11.5f) * scale).coerceIn(9f, 15f)
        val fillAlpha = cfg.accentFillAlpha(0.22f)
        val edgeDp = (2.5f * cfg.indicatorThickness.strokeMultiplier).coerceIn(1.5f, 5f).dp

        if (cfg.showIndicator) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("sized_comp_indicator_$tileId")
            ) {
                val fillW = (size.width * progress.coerceIn(0f, 1f)).coerceIn(0f, size.width)
                if (fillW > 1f) {
                    val leftX = if (cfg.flipArrangement) size.width - fillW else 0f
                    val edgeX = if (cfg.flipArrangement) leftX else (fillW - edgeDp.toPx()).coerceAtLeast(0f)
                    drawRect(
                        color = palette.primaryFill.copy(alpha = fillAlpha),
                        topLeft = Offset(leftX, 0f),
                        size = Size(fillW, size.height)
                    )
                    drawRect(
                        color = palette.primaryFill,
                        topLeft = Offset(edgeX, 0f),
                        size = Size(edgeDp.toPx(), size.height)
                    )
                }
            }
        }

        val iconNode: @Composable () -> Unit = {
            if (cfg.showIcon) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = palette.primaryFill,
                    modifier = Modifier
                        .size(iconSize)
                        .testTag("sized_comp_icon_$tileId")
                )
            }
        }
        val titleNode: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {
            if (cfg.showTitle) {
                Text(
                    text = title,
                    color = palette.titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = crispTextStyle(titleSp, FontWeight.Bold),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("sized_comp_title_$tileId")
                )
            } else {
                Spacer(modifier = Modifier.weight(1f))
            }
        }
        val valueNode: @Composable () -> Unit = {
            if (cfg.showValue) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(percent = 50))
                        .then(if (cfg.showSecondaryMeta) Modifier.background(palette.primaryFill) else Modifier)
                        .padding(horizontal = if (cfg.showSecondaryMeta) 8.dp else 2.dp, vertical = if (compact) 2.dp else 3.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = value,
                        color = if (cfg.showSecondaryMeta) palette.onFillColor else palette.primaryFill,
                        maxLines = 1,
                        style = tabularTextStyle(valueSp, FontWeight.Bold),
                        modifier = Modifier.testTag("sized_comp_value_$tileId")
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (cfg.flipArrangement) {
                valueNode()
                titleNode()
                iconNode()
            } else {
                iconNode()
                titleNode()
                valueNode()
            }
        }
    }
}

@Composable
private fun DualPillHeader2x1Content(
    tileId: String,
    icon: ImageVector,
    title: String,
    value: String,
    progress: Float,
    palette: ComplicationWidgetPalette,
    cfg: ResolvedComplicationElementsConfig
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 11.dp, vertical = 6.dp)
    ) {
        val compact = maxHeight < 48.dp
        val scale = cfg.innerScale
        val segments = (maxWidth.value / 16f).roundToInt().coerceIn(5, 10)
        val iconSize = ((if (compact) 14f else 16f) * scale).coerceIn(12f, 22f).dp
        val titleSp = ((if (compact) 10.5f else 12f) * scale).coerceIn(9f, 15f)
        val valueSp = ((if (compact) 10.5f else 11.5f) * scale).coerceIn(9f, 15f)
        val blocksH = ((if (compact) 6f else 8f) * cfg.indicatorThickness.strokeMultiplier).coerceIn(4f, 12f).dp

        val headerRow: @Composable () -> Unit = {
            if (cfg.showIcon || cfg.showTitle || cfg.showValue) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (cfg.showIcon || cfg.showTitle) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            if (cfg.showIcon) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = palette.primaryFill,
                                    modifier = Modifier
                                        .size(iconSize)
                                        .testTag("sized_comp_icon_$tileId")
                                )
                            }
                            if (cfg.showTitle) {
                                Text(
                                    text = title,
                                    color = palette.titleColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = crispTextStyle(titleSp, FontWeight.SemiBold),
                                    modifier = Modifier.testTag("sized_comp_title_$tileId")
                                )
                            }
                        }
                    }
                    if (cfg.showValue) {
                        if (cfg.showIcon || cfg.showTitle) Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = value,
                            color = palette.primaryFill,
                            maxLines = 1,
                            style = tabularTextStyle(valueSp, FontWeight.ExtraBold),
                            modifier = Modifier.testTag("sized_comp_value_$tileId")
                        )
                    }
                }
            }
        }
        val blocksNode: @Composable () -> Unit = {
            if (cfg.showIndicator) {
                ComplicationSteppedBlocks(
                    tileId = tileId,
                    progress = progress,
                    segments = segments,
                    fillColor = palette.primaryFill,
                    trackColor = palette.trackFill,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(blocksH)
                )
            }
        }

        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = if (cfg.showIndicator && (cfg.showIcon || cfg.showTitle || cfg.showValue)) {
                Arrangement.SpaceBetween
            } else {
                Arrangement.Center
            }
        ) {
            if (cfg.flipArrangement) {
                blocksNode()
                headerRow()
            } else {
                headerRow()
                blocksNode()
            }
        }
    }
}

// ============================================================================
// 1×2 COLUMN STYLES
// ============================================================================

@Composable
private fun VerticalTower1x2Content(
    tileId: String,
    icon: ImageVector,
    title: String,
    value: String,
    progress: Float,
    palette: ComplicationWidgetPalette,
    cfg: ResolvedComplicationElementsConfig
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 8.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        val scale = cfg.innerScale
        val chipSize = (maxWidth * 0.52f * scale).coerceIn(22.dp, 42.dp)
        val showTitle = cfg.showTitle && maxHeight >= 104.dp
        val barW = (maxWidth * 0.24f * cfg.indicatorThickness.strokeMultiplier).coerceIn(7.dp, 24.dp)
        val valueSp = (maxWidth.value * 0.22f * scale).coerceIn(10.5f, 18f)

        val iconNode: @Composable () -> Unit = {
            if (cfg.showIcon) {
                ComplicationIconChip(
                    tileId = tileId,
                    icon = icon,
                    tint = palette.primaryFill,
                    bgColor = palette.iconContainerBg,
                    chipSize = chipSize,
                    iconSize = (chipSize * 0.56f).coerceIn(13.dp, 23.dp),
                    shape = CircleShape,
                    showChipBg = cfg.showSecondaryMeta
                )
            }
        }
        val textNode: @Composable () -> Unit = {
            if (cfg.showValue || showTitle) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (cfg.showValue) {
                        Text(
                            text = value,
                            color = palette.titleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = tabularTextStyle(valueSp, FontWeight.ExtraBold),
                            modifier = Modifier.testTag("sized_comp_value_$tileId")
                        )
                    }
                    if (showTitle) {
                        Text(
                            text = title,
                            color = palette.subtitleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = crispTextStyle((9.5f * scale).coerceIn(8.5f, 13f), FontWeight.Medium),
                            modifier = Modifier.testTag("sized_comp_title_$tileId")
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = if (cfg.showIndicator) Arrangement.spacedBy(6.dp) else Arrangement.spacedBy(6.dp, Alignment.CenterVertically)
        ) {
            if (cfg.flipArrangement) textNode() else iconNode()
            if (cfg.showIndicator) {
                LinearMetricBar(
                    progress = progress,
                    fillColor = palette.primaryFill,
                    trackColor = palette.trackFill,
                    isVertical = true,
                    modifier = Modifier
                        .width(barW)
                        .weight(1f)
                        .testTag("sized_comp_indicator_$tileId")
                )
            }
            if (cfg.flipArrangement) iconNode() else textNode()
        }
    }
}

@Composable
private fun TopValueStack1x2Content(
    tileId: String,
    icon: ImageVector,
    title: String,
    value: String,
    progress: Float,
    palette: ComplicationWidgetPalette,
    cfg: ResolvedComplicationElementsConfig
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 8.dp, vertical = 10.dp)
    ) {
        val scale = cfg.innerScale
        val chipSize = (maxWidth * 0.44f * scale).coerceIn(20.dp, 36.dp)
        val valueSp = (maxWidth.value * 0.24f * scale).coerceIn(11f, 19f)
        val showTitle = cfg.showTitle && maxHeight >= 104.dp
        val railW = (6.dp * cfg.indicatorThickness.strokeMultiplier).coerceIn(3.5.dp, 10.dp)

        val contentCol: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                if (cfg.showValue || showTitle) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        if (cfg.showValue) {
                            Text(
                                text = value,
                                color = palette.titleColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = tabularTextStyle(valueSp, FontWeight.ExtraBold),
                                modifier = Modifier.testTag("sized_comp_value_$tileId")
                            )
                        }
                        if (showTitle) {
                            Text(
                                text = title,
                                color = palette.subtitleColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = crispTextStyle((9.5f * scale).coerceIn(8.5f, 13f), FontWeight.Medium),
                                modifier = Modifier.testTag("sized_comp_title_$tileId")
                            )
                        }
                    }
                }
                if (cfg.showIcon) {
                    ComplicationIconChip(
                        tileId = tileId,
                        icon = icon,
                        tint = palette.primaryFill,
                        bgColor = palette.iconContainerBg,
                        chipSize = chipSize,
                        iconSize = (chipSize * 0.56f).coerceIn(12.dp, 20.dp),
                        shape = RoundedCornerShape(10.dp),
                        showChipBg = cfg.showSecondaryMeta
                    )
                }
            }
        }
        val railNode: @Composable () -> Unit = {
            if (cfg.showIndicator) {
                LinearMetricBar(
                    progress = progress,
                    fillColor = palette.primaryFill,
                    trackColor = palette.trackFill,
                    isVertical = true,
                    modifier = Modifier
                        .width(railW)
                        .fillMaxHeight()
                        .testTag("sized_comp_indicator_$tileId")
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (cfg.flipArrangement) {
                railNode()
                contentCol()
            } else {
                contentCol()
                railNode()
            }
        }
    }
}

@Composable
private fun FloatingOrbit1x2Content(
    tileId: String,
    icon: ImageVector,
    title: String,
    value: String,
    progress: Float,
    palette: ComplicationWidgetPalette,
    cfg: ResolvedComplicationElementsConfig
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(8.dp),
        contentAlignment = Alignment.Center
    ) {
        val scale = cfg.innerScale
        val ringSide = (minOf(maxWidth * 0.78f, maxHeight * 0.46f) * scale).coerceIn(28.dp, 60.dp)
        val valueSp = (maxWidth.value * 0.22f * scale).coerceIn(10.5f, 18f)
        val showTitle = cfg.showTitle && maxHeight >= 104.dp
        val stroke = (4.dp * cfg.indicatorThickness.strokeMultiplier).coerceIn(2.5.dp, 6.5.dp)

        val ringNode: @Composable () -> Unit = {
            if (cfg.showIcon || cfg.showIndicator) {
                ComplicationMiniArcRing(
                    tileId = tileId,
                    progress = progress,
                    fillColor = palette.primaryFill,
                    trackColor = palette.trackFill,
                    strokeWidth = stroke,
                    showRing = cfg.showIndicator,
                    openBottom = true,
                    modifier = Modifier.size(ringSide)
                ) {
                    if (cfg.showIcon) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = palette.primaryFill,
                            modifier = Modifier
                                .size((ringSide * 0.48f).coerceIn(14.dp, 28.dp))
                                .testTag("sized_comp_icon_$tileId")
                        )
                    }
                }
            }
        }
        val textNode: @Composable () -> Unit = {
            if (cfg.showValue) {
                Text(
                    text = value,
                    color = palette.titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = tabularTextStyle(valueSp, FontWeight.ExtraBold),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("sized_comp_value_$tileId")
                )
            }
            if (showTitle) {
                Text(
                    text = title,
                    color = palette.subtitleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = crispTextStyle((10f * scale).coerceIn(8.5f, 13f), FontWeight.Medium),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("sized_comp_title_$tileId")
                )
            }
        }

        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically)
        ) {
            if (cfg.flipArrangement) {
                textNode()
                ringNode()
            } else {
                ringNode()
                textNode()
            }
        }
    }
}

@Composable
private fun ThermometerFill1x2Content(
    tileId: String,
    icon: ImageVector,
    title: String,
    value: String,
    progress: Float,
    palette: ComplicationWidgetPalette,
    cfg: ResolvedComplicationElementsConfig
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val scale = cfg.innerScale
        val chipSize = (maxWidth * 0.48f * scale).coerceIn(22.dp, 38.dp)
        val valueSp = (maxWidth.value * 0.23f * scale).coerceIn(11f, 19f)
        val showTitle = cfg.showTitle && maxHeight >= 100.dp
        val fillAlpha = cfg.accentFillAlpha(0.26f)
        val crestDp = (2.5.dp * cfg.indicatorThickness.strokeMultiplier).coerceIn(1.5.dp, 4.5.dp)

        if (cfg.showIndicator) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("sized_comp_indicator_$tileId")
            ) {
                val h = (size.height * progress.coerceIn(0f, 1f)).coerceIn(0f, size.height)
                if (h > 1f) {
                    val topY = if (cfg.flipArrangement) 0f else size.height - h
                    val crestY = if (cfg.flipArrangement) h else size.height - h
                    drawRect(
                        color = palette.primaryFill.copy(alpha = fillAlpha),
                        topLeft = Offset(0f, topY),
                        size = Size(size.width, h)
                    )
                    drawLine(
                        color = palette.primaryFill,
                        start = Offset(0f, crestY),
                        end = Offset(size.width, crestY),
                        strokeWidth = crestDp.toPx()
                    )
                }
            }
        }

        val iconNode: @Composable () -> Unit = {
            if (cfg.showIcon) {
                ComplicationIconChip(
                    tileId = tileId,
                    icon = icon,
                    tint = palette.primaryFill,
                    bgColor = palette.iconContainerBg,
                    chipSize = chipSize,
                    iconSize = (chipSize * 0.56f).coerceIn(13.dp, 22.dp),
                    shape = CircleShape,
                    showChipBg = cfg.showSecondaryMeta
                )
            }
        }
        val textNode: @Composable () -> Unit = {
            if (cfg.showValue || showTitle) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (cfg.showValue) {
                        Text(
                            text = value,
                            color = palette.titleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = tabularTextStyle(valueSp, FontWeight.ExtraBold),
                            modifier = Modifier.testTag("sized_comp_value_$tileId")
                        )
                    }
                    if (showTitle) {
                        Text(
                            text = title,
                            color = palette.subtitleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = crispTextStyle((10f * scale).coerceIn(8.5f, 13f), FontWeight.Medium),
                            modifier = Modifier.testTag("sized_comp_title_$tileId")
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            if (cfg.flipArrangement) {
                textNode()
                iconNode()
            } else {
                iconNode()
                textNode()
            }
        }
    }
}

// ============================================================================
// 2×2 HERO STYLES
// ============================================================================

@Composable
private fun EditorialHero2x2Content(
    tileId: String,
    icon: ImageVector,
    title: String,
    value: String,
    progress: Float,
    palette: ComplicationWidgetPalette,
    cfg: ResolvedComplicationElementsConfig
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp)
    ) {
        val minDim = minOf(maxWidth, maxHeight)
        val scale = cfg.innerScale
        val chipSize = (minDim * 0.24f * scale).coerceIn(24.dp, 44.dp)
        val valueSp = (minDim.value * 0.22f * scale).coerceIn(18f, 38f)
        val titleSp = (minDim.value * 0.09f * scale).coerceIn(10f, 16f)
        val barH = (7.dp * cfg.indicatorThickness.strokeMultiplier).coerceIn(4.dp, 11.dp)

        val headerNode: @Composable () -> Unit = {
            if (cfg.showIcon || cfg.showTitle) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (cfg.showIcon) {
                        ComplicationIconChip(
                            tileId = tileId,
                            icon = icon,
                            tint = palette.primaryFill,
                            bgColor = palette.iconContainerBg,
                            chipSize = chipSize,
                            iconSize = (chipSize * 0.56f).coerceIn(14.dp, 25.dp),
                            shape = RoundedCornerShape(11.dp),
                            showChipBg = cfg.showSecondaryMeta
                        )
                    }
                    if (cfg.showTitle) {
                        Text(
                            text = title,
                            color = palette.subtitleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = crispTextStyle(titleSp, FontWeight.SemiBold),
                            textAlign = if (cfg.showIcon) TextAlign.End else TextAlign.Start,
                            modifier = Modifier
                                .weight(1f)
                                .padding(start = if (cfg.showIcon) 8.dp else 0.dp)
                                .testTag("sized_comp_title_$tileId")
                        )
                    }
                }
            }
        }
        val footerNode: @Composable () -> Unit = {
            if (cfg.showValue || cfg.showIndicator) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (cfg.showValue) {
                        Text(
                            text = value,
                            color = palette.titleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = tabularTextStyle(valueSp, FontWeight.ExtraBold),
                            modifier = Modifier.testTag("sized_comp_value_$tileId")
                        )
                    }
                    if (cfg.showIndicator) {
                        LinearMetricBar(
                            progress = progress,
                            fillColor = palette.primaryFill,
                            trackColor = palette.trackFill,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(barH)
                                .testTag("sized_comp_indicator_$tileId")
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            if (cfg.flipArrangement) {
                footerNode()
                headerNode()
            } else {
                headerNode()
                footerNode()
            }
        }
    }
}

@Composable
private fun RingDashboard2x2Content(
    tileId: String,
    icon: ImageVector,
    title: String,
    value: String,
    progress: Float,
    palette: ComplicationWidgetPalette,
    cfg: ResolvedComplicationElementsConfig
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(10.dp),
        contentAlignment = Alignment.Center
    ) {
        val minDim = minOf(maxWidth, maxHeight)
        val scale = cfg.innerScale
        val showBottomTitle = cfg.showTitle && maxHeight >= 104.dp
        val ringSide = (minDim * (if (showBottomTitle) 0.68f else 0.78f) * scale).coerceIn(54.dp, 128.dp)
        val valueSp = (ringSide.value * 0.24f).coerceIn(12f, 26f)
        val iconSide = (ringSide * 0.26f).coerceIn(13.dp, 26.dp)
        val stroke = (ringSide * 0.10f * cfg.indicatorThickness.strokeMultiplier).coerceIn(3.5.dp, 12.dp)

        val ringBox: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit = {
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.Center
            ) {
                ComplicationMiniArcRing(
                    tileId = tileId,
                    progress = progress,
                    fillColor = palette.primaryFill,
                    trackColor = palette.trackFill,
                    strokeWidth = stroke,
                    showRing = cfg.showIndicator,
                    openBottom = true,
                    modifier = Modifier.size(ringSide)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        if (cfg.showIcon) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = palette.primaryFill,
                                modifier = Modifier
                                    .size(iconSide)
                                    .testTag("sized_comp_icon_$tileId")
                            )
                        }
                        if (cfg.showValue) {
                            Text(
                                text = value,
                                color = palette.titleColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = tabularTextStyle(valueSp, FontWeight.ExtraBold),
                                modifier = Modifier.testTag("sized_comp_value_$tileId")
                            )
                        }
                    }
                }
            }
        }
        val titleNode: @Composable () -> Unit = {
            if (showBottomTitle) {
                Text(
                    text = title,
                    color = palette.subtitleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = crispTextStyle((11.5f * scale).coerceIn(9.5f, 15f), FontWeight.SemiBold),
                    modifier = Modifier.testTag("sized_comp_title_$tileId")
                )
            }
        }

        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            if (cfg.flipArrangement) {
                titleNode()
                ringBox()
            } else {
                ringBox()
                titleNode()
            }
        }
    }
}

@Composable
private fun BentoQuad2x2Content(
    tileId: String,
    icon: ImageVector,
    title: String,
    value: String,
    progress: Float,
    palette: ComplicationWidgetPalette,
    cfg: ResolvedComplicationElementsConfig
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(10.dp)
    ) {
        val minDim = minOf(maxWidth, maxHeight)
        val scale = cfg.innerScale
        val valueSp = (minDim.value * 0.21f * scale).coerceIn(15f, 34f)
        val pctSp = (minDim.value * 0.085f * scale).coerceIn(9.5f, 15f)
        val barW = (16.dp * cfg.indicatorThickness.strokeMultiplier).coerceIn(10.dp, 24.dp)

        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (cfg.showIcon || cfg.showTitle) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .then(
                            if (cfg.showSecondaryMeta) {
                                Modifier.background(palette.iconContainerBg.copy(alpha = 0.72f))
                            } else Modifier
                        )
                        .padding(horizontal = if (cfg.showSecondaryMeta) 8.dp else 2.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (cfg.showIcon) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = palette.primaryFill,
                            modifier = Modifier
                                .size((16f * scale).coerceIn(13f, 22f).dp)
                                .testTag("sized_comp_icon_$tileId")
                        )
                    }
                    if (cfg.showTitle) {
                        Text(
                            text = title,
                            color = palette.titleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = crispTextStyle((12f * scale).coerceIn(10f, 15f), FontWeight.Bold),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("sized_comp_title_$tileId")
                        )
                    }
                }
            }

            val statsCol: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    if (cfg.showSecondaryMeta) {
                        Text(
                            text = "${(progress * 100f).roundToInt()}%",
                            color = palette.primaryFill,
                            maxLines = 1,
                            style = tabularTextStyle(pctSp, FontWeight.Bold)
                        )
                    } else {
                        Spacer(modifier = Modifier.height(1.dp))
                    }
                    if (cfg.showValue) {
                        Text(
                            text = value,
                            color = palette.titleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = tabularTextStyle(valueSp, FontWeight.ExtraBold),
                            modifier = Modifier.testTag("sized_comp_value_$tileId")
                        )
                    }
                }
            }
            val barNode: @Composable () -> Unit = {
                if (cfg.showIndicator) {
                    LinearMetricBar(
                        progress = progress,
                        fillColor = palette.primaryFill,
                        trackColor = palette.trackFill,
                        isVertical = true,
                        modifier = Modifier
                            .width(barW)
                            .fillMaxHeight()
                            .testTag("sized_comp_indicator_$tileId")
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                if (cfg.flipArrangement) {
                    barNode()
                    statsCol()
                } else {
                    statsCol()
                    barNode()
                }
            }
        }
    }
}

@Composable
private fun RadialCornerAccent2x2Content(
    tileId: String,
    icon: ImageVector,
    title: String,
    value: String,
    progress: Float,
    palette: ComplicationWidgetPalette,
    cfg: ResolvedComplicationElementsConfig
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val minDim = minOf(maxWidth, maxHeight)
        val scale = cfg.innerScale
        val watermarkSize = (minDim * 0.56f * scale).coerceIn(44.dp, 96.dp)
        val valueSp = (minDim.value * 0.24f * scale).coerceIn(18f, 38f)
        val titleSp = (minDim.value * 0.10f * scale).coerceIn(10.5f, 17f)
        val barH = (5.dp * cfg.indicatorThickness.strokeMultiplier).coerceIn(3.dp, 8.dp)

        if (cfg.showIcon && cfg.showSecondaryMeta) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = palette.primaryFill,
                modifier = Modifier
                    .align(if (cfg.flipArrangement) Alignment.TopEnd else Alignment.BottomEnd)
                    .padding(8.dp)
                    .size(watermarkSize)
                    .alpha(cfg.accentFillAlpha(0.16f).coerceIn(0.08f, 0.34f))
                    .testTag("sized_comp_icon_$tileId")
            )
        } else if (cfg.showIcon) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = palette.primaryFill,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(12.dp)
                    .size((24f * scale).coerceIn(18f, 32f).dp)
                    .testTag("sized_comp_icon_$tileId")
            )
        }

        if (cfg.showIndicator) {
            Canvas(
                modifier = Modifier
                    .align(if (cfg.flipArrangement) Alignment.BottomCenter else Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(barH)
                    .testTag("sized_comp_indicator_$tileId")
            ) {
                drawRect(color = palette.trackFill, size = size)
                val fillW = (size.width * progress.coerceIn(0f, 1f)).coerceIn(0f, size.width)
                if (fillW > 1f) {
                    drawRect(color = palette.primaryFill, size = Size(fillW, size.height))
                }
            }
        }

        if (cfg.showTitle || cfg.showValue) {
            Column(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 14.dp, end = 14.dp, top = if (!cfg.flipArrangement && cfg.showIndicator) 16.dp else 12.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (cfg.showTitle) {
                    Text(
                        text = title,
                        color = palette.subtitleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = crispTextStyle(titleSp, FontWeight.SemiBold),
                        modifier = Modifier.testTag("sized_comp_title_$tileId")
                    )
                }
                if (cfg.showValue) {
                    Text(
                        text = value,
                        color = palette.titleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = tabularTextStyle(valueSp, FontWeight.ExtraBold),
                        modifier = Modifier.testTag("sized_comp_value_$tileId")
                    )
                }
            }
        }
    }
}

// ============================================================================
// WIDE STRIP (3×1 / 4×1) STYLES
// ============================================================================

@Composable
private fun HorizonDashWideContent(
    tileId: String,
    icon: ImageVector,
    title: String,
    value: String,
    progress: Float,
    palette: ComplicationWidgetPalette,
    cfg: ResolvedComplicationElementsConfig
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        val compact = maxHeight < 48.dp
        val scale = cfg.innerScale
        val chipSize = (maxHeight * 0.68f * scale).coerceIn(24.dp, 46.dp)
        val titleSp = ((if (compact) 11.5f else 13f) * scale).coerceIn(10f, 16.5f)
        val valueSp = (maxHeight.value * 0.30f * scale).coerceIn(13f, 25f)
        val barH = ((if (compact) 5f else 7f) * cfg.indicatorThickness.strokeMultiplier).coerceIn(3f, 11f).dp

        val iconNode: @Composable () -> Unit = {
            if (cfg.showIcon) {
                ComplicationIconChip(
                    tileId = tileId,
                    icon = icon,
                    tint = palette.primaryFill,
                    bgColor = palette.iconContainerBg,
                    chipSize = chipSize,
                    iconSize = (chipSize * 0.54f).coerceIn(14.dp, 25.dp),
                    shape = CircleShape,
                    showChipBg = cfg.showSecondaryMeta
                )
            }
        }
        val midNode: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {
            if (cfg.showTitle || cfg.showIndicator) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp)
                ) {
                    if (cfg.showTitle) {
                        Text(
                            text = title,
                            color = palette.titleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = crispTextStyle(titleSp, FontWeight.Bold),
                            modifier = Modifier.testTag("sized_comp_title_$tileId")
                        )
                    }
                    if (cfg.showIndicator) {
                        LinearMetricBar(
                            progress = progress,
                            fillColor = palette.primaryFill,
                            trackColor = palette.trackFill,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(barH)
                                .testTag("sized_comp_indicator_$tileId")
                        )
                    }
                }
            } else {
                Spacer(modifier = Modifier.weight(1f))
            }
        }
        val valueNode: @Composable () -> Unit = {
            if (cfg.showValue) {
                Text(
                    text = value,
                    color = palette.primaryFill,
                    maxLines = 1,
                    style = tabularTextStyle(valueSp, FontWeight.ExtraBold),
                    modifier = Modifier.testTag("sized_comp_value_$tileId")
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (cfg.flipArrangement) {
                valueNode()
                midNode()
                iconNode()
            } else {
                iconNode()
                midNode()
                valueNode()
            }
        }
    }
}

@Composable
private fun TickerPillsWideContent(
    tileId: String,
    icon: ImageVector,
    title: String,
    value: String,
    progress: Float,
    palette: ComplicationWidgetPalette,
    cfg: ResolvedComplicationElementsConfig
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        val compact = maxHeight < 48.dp
        val scale = cfg.innerScale
        val segments = (maxWidth.value / 26f).roundToInt().coerceIn(6, 14)
        val blocksH = ((if (compact) 8f else 11f) * cfg.indicatorThickness.strokeMultiplier).coerceIn(5f, 15f).dp

        val leadNode: @Composable () -> Unit = {
            if (cfg.showIcon || cfg.showTitle) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (cfg.showIcon) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = palette.primaryFill,
                            modifier = Modifier
                                .size(((if (compact) 16f else 20f) * scale).coerceIn(13f, 26f).dp)
                                .testTag("sized_comp_icon_$tileId")
                        )
                    }
                    if (cfg.showTitle) {
                        Text(
                            text = title,
                            color = palette.titleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = crispTextStyle(((if (compact) 11.5f else 13f) * scale).coerceIn(10f, 16f), FontWeight.Bold),
                            modifier = Modifier.testTag("sized_comp_title_$tileId")
                        )
                    }
                }
            }
        }
        val blocksNode: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {
            if (cfg.showIndicator) {
                ComplicationSteppedBlocks(
                    tileId = tileId,
                    progress = progress,
                    segments = segments,
                    fillColor = palette.primaryFill,
                    trackColor = palette.trackFill,
                    modifier = Modifier
                        .weight(1f)
                        .height(blocksH)
                )
            } else {
                Spacer(modifier = Modifier.weight(1f))
            }
        }
        val pillNode: @Composable () -> Unit = {
            if (cfg.showValue) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(percent = 50))
                        .then(if (cfg.showSecondaryMeta) Modifier.background(palette.primaryFill) else Modifier)
                        .padding(horizontal = if (cfg.showSecondaryMeta) 10.dp else 2.dp, vertical = if (compact) 3.dp else 5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = value,
                        color = if (cfg.showSecondaryMeta) palette.onFillColor else palette.primaryFill,
                        maxLines = 1,
                        style = tabularTextStyle(((if (compact) 11f else 12.5f) * scale).coerceIn(9.5f, 16f), FontWeight.ExtraBold),
                        modifier = Modifier.testTag("sized_comp_value_$tileId")
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (cfg.flipArrangement) {
                pillNode()
                blocksNode()
                leadNode()
            } else {
                leadNode()
                blocksNode()
                pillNode()
            }
        }
    }
}

@Composable
private fun SplitTelemetryWideContent(
    tileId: String,
    icon: ImageVector,
    title: String,
    value: String,
    progress: Float,
    palette: ComplicationWidgetPalette,
    cfg: ResolvedComplicationElementsConfig
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        val compact = maxHeight < 48.dp
        val scale = cfg.innerScale
        val ringSide = (maxHeight * 0.72f * scale).coerceIn(26.dp, 48.dp)
        val valueSp = (maxHeight.value * 0.28f * scale).coerceIn(12f, 23f)
        val barWidth = (maxWidth * 0.22f).coerceIn(36.dp, 72.dp)
        val stroke = (3.5.dp * cfg.indicatorThickness.strokeMultiplier).coerceIn(2.dp, 6.dp)
        val barH = (4.dp * cfg.indicatorThickness.strokeMultiplier).coerceIn(2.5.dp, 7.dp)

        val ringNode: @Composable () -> Unit = {
            if (cfg.showIcon || cfg.showIndicator) {
                ComplicationMiniArcRing(
                    tileId = tileId,
                    progress = progress,
                    fillColor = palette.primaryFill,
                    trackColor = palette.trackFill,
                    strokeWidth = stroke,
                    showRing = cfg.showIndicator,
                    modifier = Modifier.size(ringSide)
                ) {
                    if (cfg.showIcon) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = palette.primaryFill,
                            modifier = Modifier
                                .size((ringSide * 0.48f).coerceIn(12.dp, 22.dp))
                                .testTag("sized_comp_icon_$tileId")
                        )
                    }
                }
            }
        }
        val titleCol: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                if (cfg.showTitle) {
                    Text(
                        text = title,
                        color = palette.titleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = crispTextStyle(((if (compact) 11.5f else 13f) * scale).coerceIn(10f, 16f), FontWeight.Bold),
                        modifier = Modifier.testTag("sized_comp_title_$tileId")
                    )
                }
                if (!compact && cfg.showSecondaryMeta) {
                    Text(
                        text = "${(progress * 100f).roundToInt()}%",
                        color = palette.subtitleColor,
                        maxLines = 1,
                        style = tabularTextStyle((10.5f * scale).coerceIn(9f, 13.5f), FontWeight.SemiBold)
                    )
                }
            }
        }
        val valueCol: @Composable () -> Unit = {
            if (cfg.showValue || cfg.showIndicator) {
                Column(
                    horizontalAlignment = if (cfg.flipArrangement) Alignment.Start else Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    if (cfg.showValue) {
                        Text(
                            text = value,
                            color = palette.primaryFill,
                            maxLines = 1,
                            style = tabularTextStyle(valueSp, FontWeight.ExtraBold),
                            modifier = Modifier.testTag("sized_comp_value_$tileId")
                        )
                    }
                    if (cfg.showIndicator) {
                        LinearMetricBar(
                            progress = progress,
                            fillColor = palette.primaryFill,
                            trackColor = palette.trackFill,
                            modifier = Modifier
                                .width(barWidth)
                                .height(barH)
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (cfg.flipArrangement) {
                valueCol()
                titleCol()
                ringNode()
            } else {
                ringNode()
                titleCol()
                valueCol()
            }
        }
    }
}

// ============================================================================
// LARGE CUSTOM (3×2, 4×2, 2×3, etc.) STYLES
// ============================================================================

@Composable
private fun CommandDeckCustomContent(
    tileId: String,
    icon: ImageVector,
    title: String,
    value: String,
    progress: Float,
    palette: ComplicationWidgetPalette,
    cfg: ResolvedComplicationElementsConfig
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp)
    ) {
        val isTall = maxHeight > maxWidth * 1.15f
        val minDim = minOf(maxWidth, maxHeight)
        val scale = cfg.innerScale
        val ringSide = (minDim * 0.66f * scale).coerceIn(50.dp, 126.dp)
        val valueSp = (minDim.value * 0.19f * scale).coerceIn(16f, 36f)
        val stroke = (7.dp * cfg.indicatorThickness.strokeMultiplier).coerceIn(4.dp, 11.dp)
        val barH = (8.dp * cfg.indicatorThickness.strokeMultiplier).coerceIn(4.5.dp, 12.dp)

        if (isTall) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                if (cfg.showIcon || cfg.showIndicator) {
                    ComplicationMiniArcRing(
                        tileId = tileId,
                        progress = progress,
                        fillColor = palette.primaryFill,
                        trackColor = palette.trackFill,
                        strokeWidth = stroke,
                        showRing = cfg.showIndicator,
                        openBottom = true,
                        modifier = Modifier.size(ringSide)
                    ) {
                        if (cfg.showIcon) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = palette.primaryFill,
                                modifier = Modifier
                                    .size((ringSide * 0.36f).coerceIn(18.dp, 38.dp))
                                    .testTag("sized_comp_icon_$tileId")
                            )
                        }
                    }
                }
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (cfg.showValue) {
                        Text(
                            text = value,
                            color = palette.titleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = tabularTextStyle(valueSp, FontWeight.ExtraBold),
                            modifier = Modifier.testTag("sized_comp_value_$tileId")
                        )
                    }
                    if (cfg.showTitle) {
                        Text(
                            text = title,
                            color = palette.subtitleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = crispTextStyle((12.5f * scale).coerceIn(10f, 16f), FontWeight.SemiBold),
                            modifier = Modifier.testTag("sized_comp_title_$tileId")
                        )
                    }
                    if (cfg.showIndicator) {
                        LinearMetricBar(
                            progress = progress,
                            fillColor = palette.primaryFill,
                            trackColor = palette.trackFill,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(barH)
                        )
                    }
                }
            }
        } else {
            val gaugeNode: @Composable () -> Unit = {
                if (cfg.showIcon || cfg.showIndicator || cfg.showSecondaryMeta) {
                    ComplicationMiniArcRing(
                        tileId = tileId,
                        progress = progress,
                        fillColor = palette.primaryFill,
                        trackColor = palette.trackFill,
                        strokeWidth = stroke,
                        showRing = cfg.showIndicator,
                        openBottom = true,
                        modifier = Modifier.size(ringSide)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            if (cfg.showIcon) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = palette.primaryFill,
                                    modifier = Modifier
                                        .size((ringSide * 0.32f).coerceIn(16.dp, 30.dp))
                                        .testTag("sized_comp_icon_$tileId")
                                )
                            }
                            if (cfg.showSecondaryMeta) {
                                Text(
                                    text = "${(progress * 100f).roundToInt()}%",
                                    color = palette.primaryFill,
                                    maxLines = 1,
                                    style = tabularTextStyle((11.5f * scale).coerceIn(9.5f, 14f), FontWeight.Bold)
                                )
                            }
                        }
                    }
                }
            }
            val panelCol: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (cfg.showTitle) {
                        Text(
                            text = title,
                            color = palette.subtitleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = crispTextStyle((13f * scale).coerceIn(10.5f, 16.5f), FontWeight.SemiBold),
                            modifier = Modifier.testTag("sized_comp_title_$tileId")
                        )
                    }
                    if (cfg.showValue) {
                        Text(
                            text = value,
                            color = palette.titleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = tabularTextStyle(valueSp, FontWeight.ExtraBold),
                            modifier = Modifier.testTag("sized_comp_value_$tileId")
                        )
                    }
                    if (cfg.showIndicator) {
                        LinearMetricBar(
                            progress = progress,
                            fillColor = palette.primaryFill,
                            trackColor = palette.trackFill,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(barH)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (cfg.flipArrangement) {
                    panelCol()
                    gaugeNode()
                } else {
                    gaugeNode()
                    panelCol()
                }
            }
        }
    }
}

@Composable
private fun GlassKpiCustomContent(
    tileId: String,
    icon: ImageVector,
    title: String,
    value: String,
    progress: Float,
    palette: ComplicationWidgetPalette,
    cfg: ResolvedComplicationElementsConfig
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp)
    ) {
        val minDim = minOf(maxWidth, maxHeight)
        val scale = cfg.innerScale
        val valueSp = (minDim.value * 0.25f * scale).coerceIn(20f, 44f)
        val segments = (maxWidth.value / 24f).roundToInt().coerceIn(8, 16)
        val blocksH = (10.dp * cfg.indicatorThickness.strokeMultiplier).coerceIn(6.dp, 15.dp)

        val headerRow: @Composable () -> Unit = {
            if (cfg.showIcon || cfg.showTitle || cfg.showSecondaryMeta) {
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
                        if (cfg.showIcon) {
                            ComplicationIconChip(
                                tileId = tileId,
                                icon = icon,
                                tint = palette.primaryFill,
                                bgColor = palette.iconContainerBg,
                                chipSize = (32f * scale).coerceIn(24f, 40f).dp,
                                iconSize = (18f * scale).coerceIn(14f, 24f).dp,
                                shape = CircleShape,
                                showChipBg = cfg.showSecondaryMeta
                            )
                        }
                        if (cfg.showTitle) {
                            Text(
                                text = title,
                                color = palette.titleColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = crispTextStyle((13.5f * scale).coerceIn(11f, 17f), FontWeight.Bold),
                                modifier = Modifier.testTag("sized_comp_title_$tileId")
                            )
                        }
                    }
                    if (cfg.showSecondaryMeta) {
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
                                style = tabularTextStyle((11f * scale).coerceIn(9.5f, 14f), FontWeight.Bold)
                            )
                        }
                    }
                }
            }
        }
        val valueNode: @Composable () -> Unit = {
            if (cfg.showValue) {
                Text(
                    text = value,
                    color = palette.titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = tabularTextStyle(valueSp, FontWeight.ExtraBold),
                    modifier = Modifier.testTag("sized_comp_value_$tileId")
                )
            }
        }
        val blocksNode: @Composable () -> Unit = {
            if (cfg.showIndicator) {
                ComplicationSteppedBlocks(
                    tileId = tileId,
                    progress = progress,
                    segments = segments,
                    fillColor = palette.primaryFill,
                    trackColor = palette.trackFill,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(blocksH)
                )
            }
        }

        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            if (cfg.flipArrangement) {
                blocksNode()
                valueNode()
                headerRow()
            } else {
                headerRow()
                valueNode()
                blocksNode()
            }
        }
    }
}

@Composable
private fun SideRailMetricCustomContent(
    tileId: String,
    icon: ImageVector,
    title: String,
    value: String,
    progress: Float,
    palette: ComplicationWidgetPalette,
    cfg: ResolvedComplicationElementsConfig
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp)
    ) {
        val minDim = minOf(maxWidth, maxHeight)
        val scale = cfg.innerScale
        val valueSp = (minDim.value * 0.24f * scale).coerceIn(18f, 40f)
        val chipSize = (minDim * 0.24f * scale).coerceIn(26.dp, 44.dp)
        val railW = (12.dp * cfg.indicatorThickness.strokeMultiplier).coerceIn(7.dp, 18.dp)

        val railNode: @Composable () -> Unit = {
            if (cfg.showIndicator) {
                LinearMetricBar(
                    progress = progress,
                    fillColor = palette.primaryFill,
                    trackColor = palette.trackFill,
                    isVertical = true,
                    modifier = Modifier
                        .width(railW)
                        .fillMaxHeight()
                        .testTag("sized_comp_indicator_$tileId")
                )
            }
        }
        val bodyCol: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                if (cfg.showTitle || cfg.showIcon) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (cfg.showTitle) {
                            Text(
                                text = title,
                                color = palette.subtitleColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = crispTextStyle((13f * scale).coerceIn(10.5f, 16.5f), FontWeight.SemiBold),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("sized_comp_title_$tileId")
                            )
                        } else {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                        if (cfg.showIcon) {
                            ComplicationIconChip(
                                tileId = tileId,
                                icon = icon,
                                tint = palette.primaryFill,
                                bgColor = palette.iconContainerBg,
                                chipSize = chipSize,
                                iconSize = (chipSize * 0.54f).coerceIn(14.dp, 24.dp),
                                shape = RoundedCornerShape(11.dp),
                                showChipBg = cfg.showSecondaryMeta
                            )
                        }
                    }
                }
                if (cfg.showValue) {
                    Text(
                        text = value,
                        color = palette.titleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = tabularTextStyle(valueSp, FontWeight.ExtraBold),
                        modifier = Modifier.testTag("sized_comp_value_$tileId")
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (cfg.flipArrangement) {
                bodyCol()
                railNode()
            } else {
                railNode()
                bodyCol()
            }
        }
    }
}

@Composable
private fun SplitCanvasCustomContent(
    tileId: String,
    icon: ImageVector,
    title: String,
    value: String,
    progress: Float,
    palette: ComplicationWidgetPalette,
    cfg: ResolvedComplicationElementsConfig
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val minDim = minOf(maxWidth, maxHeight)
        val scale = cfg.innerScale
        val valueSp = (minDim.value * 0.26f * scale).coerceIn(20f, 46f)
        val fillAlpha = cfg.accentFillAlpha(0.24f)
        val lineDp = (3.dp * cfg.indicatorThickness.strokeMultiplier).coerceIn(1.8.dp, 6.dp)

        if (cfg.showIndicator) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("sized_comp_indicator_$tileId")
            ) {
                val splitX = (size.width * progress.coerceIn(0f, 1f)).coerceIn(0f, size.width)
                if (splitX > 1f) {
                    val leftX = if (cfg.flipArrangement) size.width - splitX else 0f
                    val dividerX = if (cfg.flipArrangement) leftX else splitX
                    drawRect(
                        color = palette.primaryFill.copy(alpha = fillAlpha),
                        topLeft = Offset(leftX, 0f),
                        size = Size(splitX, size.height)
                    )
                    drawLine(
                        color = palette.primaryFill,
                        start = Offset(dividerX, 0f),
                        end = Offset(dividerX, size.height),
                        strokeWidth = lineDp.toPx()
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            if (cfg.showIcon || cfg.showTitle) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (cfg.showIcon) {
                        ComplicationIconChip(
                            tileId = tileId,
                            icon = icon,
                            tint = if (cfg.showSecondaryMeta) palette.onFillColor else palette.primaryFill,
                            bgColor = palette.primaryFill,
                            chipSize = (34f * scale).coerceIn(26f, 42f).dp,
                            iconSize = (19f * scale).coerceIn(15f, 25f).dp,
                            shape = CircleShape,
                            showChipBg = cfg.showSecondaryMeta
                        )
                    }
                    if (cfg.showTitle) {
                        Text(
                            text = title,
                            color = palette.titleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = crispTextStyle((14f * scale).coerceIn(11f, 18f), FontWeight.Bold),
                            modifier = Modifier.testTag("sized_comp_title_$tileId")
                        )
                    }
                }
            }

            if (cfg.showSecondaryMeta || cfg.showValue) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    if (cfg.showSecondaryMeta) {
                        Text(
                            text = "${(progress * 100f).roundToInt()}%",
                            color = palette.primaryFill,
                            maxLines = 1,
                            style = tabularTextStyle((13f * scale).coerceIn(10.5f, 16f), FontWeight.Bold)
                        )
                    } else {
                        Spacer(modifier = Modifier.width(1.dp))
                    }
                    if (cfg.showValue) {
                        Text(
                            text = value,
                            color = palette.titleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = tabularTextStyle(valueSp, FontWeight.ExtraBold),
                            modifier = Modifier.testTag("sized_comp_value_$tileId")
                        )
                    }
                }
            }
        }
    }
}
