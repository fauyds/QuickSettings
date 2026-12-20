package com.example.ui.overlay

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ComplicationAccentFillStyle
import com.example.model.ResolvedComplicationElementsConfig
import com.example.ui.shape.insideShapeBorder
import com.example.ui.shape.panelTopRim
import com.example.ui.shape.panelTopRimBackground
import kotlin.math.roundToInt

private val CompSplitGap = 4.dp
private val CompSplitInnerCorner = 4.dp

@Composable
private fun SplitContainerSubCard(
    palette: ComplicationWidgetPalette,
    shape: Shape,
    modifier: Modifier = Modifier,
    useAccentBg: Boolean = false,
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .panelTopRim(enabled = palette.topRimEnabled, shape = shape, baseColor = palette.rimBaseColor)
            .let { m ->
                when {
                    useAccentBg -> m
                    palette.containerOutlineBrush != null ->
                        m.insideShapeBorder(palette.containerOutlineWidth, palette.containerOutlineBrush, shape)
                    palette.containerOutlineColor != null ->
                        m.insideShapeBorder(palette.containerOutlineWidth, palette.containerOutlineColor, shape)
                    else -> m
                }
            }
            .clip(shape)
            .let { m ->
                when {
                    useAccentBg -> m.background(palette.primaryFill)
                    palette.containerBrush != null -> m.background(palette.containerBrush)
                    else -> m.background(palette.containerBg)
                }
            }
            .panelTopRimBackground(enabled = palette.topRimEnabled, baseColor = palette.rimBaseColor),
        contentAlignment = contentAlignment,
        content = content
    )
}

private fun splitCardTextStyle(fontSizeSp: Float, weight: FontWeight, tabular: Boolean = false): TextStyle =
    TextStyle(
        fontSize = fontSizeSp.sp,
        fontWeight = weight,
        fontFeatureSettings = if (tabular) "tnum" else null,
        platformStyle = PlatformTextStyle(includeFontPadding = false)
    )

@Composable
private fun SplitHorizontalProgressBar(
    tileId: String,
    progress: Float,
    fillColor: Color,
    trackColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier.testTag("sized_comp_indicator_$tileId")
    ) {
        val clamped = progress.coerceIn(0f, 1f)
        val r = CornerRadius(size.height * 0.5f, size.height * 0.5f)
        drawRoundRect(
            color = trackColor,
            topLeft = Offset.Zero,
            size = size,
            cornerRadius = r
        )
        val fillW = (size.width * clamped).coerceIn(0f, size.width)
        if (fillW > 1f) {
            drawRoundRect(
                color = fillColor,
                topLeft = Offset.Zero,
                size = Size(fillW, size.height),
                cornerRadius = r
            )
        }
    }
}

@Composable
private fun SplitVerticalProgressBar(
    tileId: String,
    progress: Float,
    fillColor: Color,
    trackColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier.testTag("sized_comp_indicator_$tileId")
    ) {
        val clamped = progress.coerceIn(0f, 1f)
        val r = CornerRadius(size.width * 0.5f, size.width * 0.5f)
        drawRoundRect(
            color = trackColor,
            topLeft = Offset.Zero,
            size = size,
            cornerRadius = r
        )
        val fillH = (size.height * clamped).coerceIn(0f, size.height)
        if (fillH > 1f) {
            drawRoundRect(
                color = fillColor,
                topLeft = Offset(0f, size.height - fillH),
                size = Size(size.width, fillH),
                cornerRadius = r
            )
        }
    }
}

private fun ResolvedComplicationElementsConfig.usesVividAccentCard(): Boolean =
    accentFillStyle == ComplicationAccentFillStyle.VIVID

/**
 * 1×1 Split Containers: Top icon card + Bottom value/progress card separated by a 4dp gap.
 */
@Composable
internal fun SplitContainers1x1Content(
    tileId: String,
    icon: ImageVector,
    value: String,
    progress: Float,
    cornerDp: Float,
    palette: ComplicationWidgetPalette,
    cfg: ResolvedComplicationElementsConfig
) {
    val outer = cornerDp.coerceIn(10f, 28f).dp
    val topShape = RoundedCornerShape(
        topStart = outer,
        topEnd = outer,
        bottomStart = CompSplitInnerCorner,
        bottomEnd = CompSplitInnerCorner
    )
    val bottomShape = RoundedCornerShape(
        topStart = CompSplitInnerCorner,
        topEnd = CompSplitInnerCorner,
        bottomStart = outer,
        bottomEnd = outer
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val minDim = minOf(maxWidth, maxHeight)
        val scale = cfg.innerScale
        val iconSide = (minDim * 0.28f * scale).coerceIn(13.dp, 24.dp)
        val valueSp = (minDim.value * 0.21f * scale).coerceIn(9.5f, 16f)
        val barH = (4.dp * cfg.indicatorThickness.strokeMultiplier).coerceIn(2.5.dp, 7.dp)

        val iconCard: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit = {
            SplitContainerSubCard(
                palette = palette,
                shape = if (cfg.flipArrangement) bottomShape else topShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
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
        val valueCard: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit = {
            SplitContainerSubCard(
                palette = palette,
                shape = if (cfg.flipArrangement) topShape else bottomShape,
                useAccentBg = cfg.usesVividAccentCard(),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 6.dp, vertical = 4.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
                    modifier = Modifier.fillMaxSize()
                ) {
                    if (cfg.showValue) {
                        Text(
                            text = value,
                            color = if (cfg.usesVividAccentCard()) palette.onFillColor else palette.titleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = splitCardTextStyle(valueSp, FontWeight.ExtraBold, tabular = true),
                            modifier = Modifier.testTag("sized_comp_value_$tileId")
                        )
                    }
                    if (cfg.showIndicator) {
                        SplitHorizontalProgressBar(
                            tileId = tileId,
                            progress = progress,
                            fillColor = if (cfg.usesVividAccentCard()) palette.onFillColor else palette.primaryFill,
                            trackColor = if (cfg.usesVividAccentCard()) palette.onFillColor.copy(alpha = 0.28f) else palette.trackFill,
                            modifier = Modifier
                                .fillMaxWidth(0.84f)
                                .height(barH)
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(CompSplitGap)
        ) {
            if (cfg.flipArrangement) {
                valueCard()
                iconCard()
            } else {
                iconCard()
                valueCard()
            }
        }
    }
}

/**
 * 2×1 Split Containers: Separated icon card beside title/value/progress card with 4dp gap.
 */
@Composable
internal fun SplitContainers2x1Content(
    tileId: String,
    icon: ImageVector,
    title: String,
    value: String,
    progress: Float,
    cornerDp: Float,
    palette: ComplicationWidgetPalette,
    cfg: ResolvedComplicationElementsConfig
) {
    val outer = cornerDp.coerceIn(10f, 32f).dp
    val leftShape = RoundedCornerShape(
        topStart = outer,
        bottomStart = outer,
        topEnd = CompSplitInnerCorner,
        bottomEnd = CompSplitInnerCorner
    )
    val rightShape = RoundedCornerShape(
        topStart = CompSplitInnerCorner,
        bottomStart = CompSplitInnerCorner,
        topEnd = outer,
        bottomEnd = outer
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val compact = maxHeight < 50.dp
        val scale = cfg.innerScale
        val iconPaneW = (maxHeight * 0.92f).coerceIn(42.dp, maxWidth * 0.34f)
        val iconSize = ((if (compact) 18f else 22f) * scale).coerceIn(14f, 28f).dp
        val titleSp = ((if (compact) 10.5f else 12f) * scale).coerceIn(9f, 15f)
        val valueSp = ((if (compact) 11f else 12.5f) * scale).coerceIn(9.5f, 16f)
        val barH = ((if (compact) 4.5f else 6f) * cfg.indicatorThickness.strokeMultiplier).coerceIn(3f, 9f).dp

        val iconPane: @Composable () -> Unit = {
            SplitContainerSubCard(
                palette = palette,
                shape = if (cfg.flipArrangement) rightShape else leftShape,
                useAccentBg = cfg.usesVividAccentCard(),
                modifier = Modifier
                    .width(iconPaneW)
                    .fillMaxHeight()
            ) {
                if (cfg.showIcon) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (cfg.usesVividAccentCard()) palette.onFillColor else palette.primaryFill,
                        modifier = Modifier
                            .size(iconSize)
                            .testTag("sized_comp_icon_$tileId")
                    )
                }
            }
        }
        val infoPane: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {
            SplitContainerSubCard(
                palette = palette,
                shape = if (cfg.flipArrangement) leftShape else rightShape,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 11.dp, vertical = if (compact) 6.dp else 8.dp),
                    verticalArrangement = if (cfg.showIndicator && (cfg.showTitle || cfg.showValue)) {
                        Arrangement.SpaceBetween
                    } else {
                        Arrangement.Center
                    }
                ) {
                    if (cfg.showTitle || cfg.showValue) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (cfg.showTitle) {
                                Text(
                                    text = title,
                                    color = palette.titleColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = splitCardTextStyle(titleSp, FontWeight.SemiBold),
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 6.dp)
                                        .testTag("sized_comp_title_$tileId")
                                )
                            } else {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                            if (cfg.showValue) {
                                Text(
                                    text = value,
                                    color = palette.primaryFill,
                                    maxLines = 1,
                                    style = splitCardTextStyle(valueSp, FontWeight.ExtraBold, tabular = true),
                                    modifier = Modifier.testTag("sized_comp_value_$tileId")
                                )
                            }
                        }
                    }
                    if (cfg.showIndicator) {
                        SplitHorizontalProgressBar(
                            tileId = tileId,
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
        }

        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(CompSplitGap)
        ) {
            if (cfg.flipArrangement) {
                infoPane()
                iconPane()
            } else {
                iconPane()
                infoPane()
            }
        }
    }
}

/**
 * 1×2 Split Containers: Top header card + Bottom vertical bar/readout card separated by 4dp gap.
 */
@Composable
internal fun SplitContainers1x2Content(
    tileId: String,
    icon: ImageVector,
    title: String,
    value: String,
    progress: Float,
    cornerDp: Float,
    palette: ComplicationWidgetPalette,
    cfg: ResolvedComplicationElementsConfig
) {
    val outer = cornerDp.coerceIn(10f, 32f).dp
    val topShape = RoundedCornerShape(
        topStart = outer,
        topEnd = outer,
        bottomStart = CompSplitInnerCorner,
        bottomEnd = CompSplitInnerCorner
    )
    val bottomShape = RoundedCornerShape(
        topStart = CompSplitInnerCorner,
        topEnd = CompSplitInnerCorner,
        bottomStart = outer,
        bottomEnd = outer
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val scale = cfg.innerScale
        val iconSize = (maxWidth * 0.34f * scale).coerceIn(16.dp, 28.dp)
        val valueSp = (maxWidth.value * 0.22f * scale).coerceIn(11f, 18f)
        val barW = (10.dp * cfg.indicatorThickness.strokeMultiplier).coerceIn(6.dp, 18.dp)
        val showTitle = cfg.showTitle && maxHeight >= 104.dp

        val headerCard: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit = {
            SplitContainerSubCard(
                palette = palette,
                shape = if (cfg.flipArrangement) bottomShape else topShape,
                useAccentBg = cfg.usesVividAccentCard(),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.85f)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
                    modifier = Modifier.padding(6.dp)
                ) {
                    if (cfg.showIcon) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (cfg.usesVividAccentCard()) palette.onFillColor else palette.primaryFill,
                            modifier = Modifier
                                .size(iconSize)
                                .testTag("sized_comp_icon_$tileId")
                        )
                    }
                    if (showTitle) {
                        Text(
                            text = title,
                            color = if (cfg.usesVividAccentCard()) palette.onFillColor else palette.subtitleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = splitCardTextStyle((9.5f * scale).coerceIn(8.5f, 12.5f), FontWeight.SemiBold),
                            modifier = Modifier.testTag("sized_comp_title_$tileId")
                        )
                    }
                }
            }
        }
        val metricCard: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit = {
            SplitContainerSubCard(
                palette = palette,
                shape = if (cfg.flipArrangement) topShape else bottomShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1.25f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically)
                ) {
                    if (cfg.showIndicator) {
                        SplitVerticalProgressBar(
                            tileId = tileId,
                            progress = progress,
                            fillColor = palette.primaryFill,
                            trackColor = palette.trackFill,
                            modifier = Modifier
                                .width(barW)
                                .weight(1f)
                        )
                    }
                    if (cfg.showValue) {
                        Text(
                            text = value,
                            color = palette.titleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = splitCardTextStyle(valueSp, FontWeight.ExtraBold, tabular = true),
                            modifier = Modifier.testTag("sized_comp_value_$tileId")
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(CompSplitGap)
        ) {
            if (cfg.flipArrangement) {
                metricCard()
                headerCard()
            } else {
                headerCard()
                metricCard()
            }
        }
    }
}

/**
 * 2×2 Split Containers: Bento grid of separated cards (Top-left icon, Top-right label/meta, Bottom hero value/bar).
 */
@Composable
internal fun SplitContainers2x2Content(
    tileId: String,
    icon: ImageVector,
    title: String,
    value: String,
    progress: Float,
    cornerDp: Float,
    palette: ComplicationWidgetPalette,
    cfg: ResolvedComplicationElementsConfig
) {
    val outer = cornerDp.coerceIn(10f, 32f).dp
    val topLeftShape = RoundedCornerShape(
        topStart = outer,
        topEnd = CompSplitInnerCorner,
        bottomStart = CompSplitInnerCorner,
        bottomEnd = CompSplitInnerCorner
    )
    val topRightShape = RoundedCornerShape(
        topStart = CompSplitInnerCorner,
        topEnd = outer,
        bottomStart = CompSplitInnerCorner,
        bottomEnd = CompSplitInnerCorner
    )
    val bottomShape = RoundedCornerShape(
        topStart = CompSplitInnerCorner,
        topEnd = CompSplitInnerCorner,
        bottomStart = outer,
        bottomEnd = outer
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val minDim = minOf(maxWidth, maxHeight)
        val scale = cfg.innerScale
        val iconSize = (minDim * 0.20f * scale).coerceIn(16.dp, 28.dp)
        val valueSp = (minDim.value * 0.21f * scale).coerceIn(16f, 28f)
        val barH = (6.dp * cfg.indicatorThickness.strokeMultiplier).coerceIn(4.dp, 10.dp)

        val topRow: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.95f),
                horizontalArrangement = Arrangement.spacedBy(CompSplitGap)
            ) {
                SplitContainerSubCard(
                    palette = palette,
                    shape = topLeftShape,
                    useAccentBg = cfg.usesVividAccentCard(),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    if (cfg.showIcon) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (cfg.usesVividAccentCard()) palette.onFillColor else palette.primaryFill,
                            modifier = Modifier
                                .size(iconSize)
                                .testTag("sized_comp_icon_$tileId")
                        )
                    }
                }
                SplitContainerSubCard(
                    palette = palette,
                    shape = topRightShape,
                    modifier = Modifier
                        .weight(1.35f)
                        .fillMaxHeight()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.Center
                    ) {
                        if (cfg.showTitle) {
                            Text(
                                text = title,
                                color = palette.titleColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = splitCardTextStyle((11.5f * scale).coerceIn(9.5f, 15f), FontWeight.Bold),
                                modifier = Modifier.testTag("sized_comp_title_$tileId")
                            )
                        }
                        if (cfg.showSecondaryMeta) {
                            Text(
                                text = "${(progress * 100f).roundToInt()}%",
                                color = palette.primaryFill,
                                maxLines = 1,
                                style = splitCardTextStyle((10.5f * scale).coerceIn(9f, 14f), FontWeight.SemiBold, tabular = true)
                            )
                        }
                    }
                }
            }
        }
        val bottomRow: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit = {
            SplitContainerSubCard(
                palette = palette,
                shape = bottomShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1.2f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    if (cfg.showValue) {
                        Text(
                            text = value,
                            color = palette.titleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = splitCardTextStyle(valueSp, FontWeight.ExtraBold, tabular = true),
                            modifier = Modifier.testTag("sized_comp_value_$tileId")
                        )
                    }
                    if (cfg.showIndicator) {
                        SplitHorizontalProgressBar(
                            tileId = tileId,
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
        }

        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(CompSplitGap)
        ) {
            if (cfg.flipArrangement) {
                bottomRow()
                topRow()
            } else {
                topRow()
                bottomRow()
            }
        }
    }
}

/**
 * Wide (3×1 / 4×1) Split Containers: 3 separated cards (Icon card | Label & Progress Bar card | Readout card).
 */
@Composable
internal fun SplitContainersWideContent(
    tileId: String,
    icon: ImageVector,
    title: String,
    value: String,
    progress: Float,
    cornerDp: Float,
    palette: ComplicationWidgetPalette,
    cfg: ResolvedComplicationElementsConfig
) {
    val outer = cornerDp.coerceIn(10f, 32f).dp
    val leftShape = RoundedCornerShape(
        topStart = outer,
        bottomStart = outer,
        topEnd = CompSplitInnerCorner,
        bottomEnd = CompSplitInnerCorner
    )
    val midShape = RoundedCornerShape(CompSplitInnerCorner)
    val rightShape = RoundedCornerShape(
        topStart = CompSplitInnerCorner,
        bottomStart = CompSplitInnerCorner,
        topEnd = outer,
        bottomEnd = outer
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val compact = maxHeight < 54.dp
        val scale = cfg.innerScale
        val endPaneW = (maxHeight * 0.94f).coerceIn(44.dp, 72.dp)
        val iconSize = ((if (compact) 18f else 23f) * scale).coerceIn(14f, 28f).dp
        val barH = ((if (compact) 5f else 7f) * cfg.indicatorThickness.strokeMultiplier).coerceIn(3.5f, 10f).dp
        val valueSp = ((if (compact) 12.5f else 15f) * scale).coerceIn(10.5f, 20f)

        val iconPane: @Composable (Shape) -> Unit = { shape ->
            SplitContainerSubCard(
                palette = palette,
                shape = shape,
                modifier = Modifier
                    .width(endPaneW)
                    .fillMaxHeight()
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
            }
        }
        val centerPane: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {
            SplitContainerSubCard(
                palette = palette,
                shape = midShape,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalArrangement = if (cfg.showTitle && cfg.showIndicator) {
                        Arrangement.SpaceBetween
                    } else {
                        Arrangement.Center
                    }
                ) {
                    if (cfg.showTitle) {
                        Text(
                            text = title,
                            color = palette.titleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = splitCardTextStyle(((if (compact) 11f else 12.5f) * scale).coerceIn(9.5f, 16f), FontWeight.Bold),
                            modifier = Modifier.testTag("sized_comp_title_$tileId")
                        )
                    }
                    if (cfg.showIndicator) {
                        SplitHorizontalProgressBar(
                            tileId = tileId,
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
        }
        val valuePane: @Composable (Shape) -> Unit = { shape ->
            SplitContainerSubCard(
                palette = palette,
                shape = shape,
                useAccentBg = cfg.usesVividAccentCard(),
                modifier = Modifier
                    .widthIn(min = 66.dp, max = 98.dp)
                    .fillMaxHeight()
            ) {
                if (cfg.showValue) {
                    Text(
                        text = value,
                        color = if (cfg.usesVividAccentCard()) palette.onFillColor else palette.primaryFill,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = splitCardTextStyle(valueSp, FontWeight.ExtraBold, tabular = true),
                        modifier = Modifier
                            .padding(horizontal = 10.dp)
                            .testTag("sized_comp_value_$tileId")
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(CompSplitGap)
        ) {
            if (cfg.flipArrangement) {
                valuePane(leftShape)
                centerPane()
                iconPane(rightShape)
            } else {
                iconPane(leftShape)
                centerPane()
                valuePane(rightShape)
            }
        }
    }
}

/**
 * Large Custom (3×2, 4×2, etc.) Split Containers: Top gauge & hero stat split cards + Bottom full progress footer card.
 */
@Composable
internal fun SplitContainersLargeContent(
    tileId: String,
    icon: ImageVector,
    title: String,
    value: String,
    progress: Float,
    cornerDp: Float,
    palette: ComplicationWidgetPalette,
    cfg: ResolvedComplicationElementsConfig
) {
    val outer = cornerDp.coerceIn(10f, 34f).dp
    val topLeftShape = RoundedCornerShape(
        topStart = outer,
        topEnd = CompSplitInnerCorner,
        bottomStart = CompSplitInnerCorner,
        bottomEnd = CompSplitInnerCorner
    )
    val topRightShape = RoundedCornerShape(
        topStart = CompSplitInnerCorner,
        topEnd = outer,
        bottomStart = CompSplitInnerCorner,
        bottomEnd = CompSplitInnerCorner
    )
    val bottomShape = RoundedCornerShape(
        topStart = CompSplitInnerCorner,
        topEnd = CompSplitInnerCorner,
        bottomStart = outer,
        bottomEnd = outer
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val minDim = minOf(maxWidth, maxHeight)
        val scale = cfg.innerScale
        val ringSide = (minDim * 0.44f * scale).coerceIn(38.dp, 72.dp)
        val stroke = (5.dp * cfg.indicatorThickness.strokeMultiplier).coerceIn(3.dp, 9.dp)
        val valueSp = (minDim.value * 0.22f * scale).coerceIn(18f, 34f)
        val barH = (7.dp * cfg.indicatorThickness.strokeMultiplier).coerceIn(4.dp, 12.dp)

        val topRow: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1.35f),
                horizontalArrangement = Arrangement.spacedBy(CompSplitGap)
            ) {
                SplitContainerSubCard(
                    palette = palette,
                    shape = topLeftShape,
                    modifier = Modifier
                        .weight(0.95f)
                        .fillMaxHeight()
                ) {
                    Box(modifier = Modifier.size(ringSide), contentAlignment = Alignment.Center) {
                        if (cfg.showIndicator) {
                            Canvas(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("sized_comp_indicator_$tileId")
                            ) {
                                val sw = stroke.toPx()
                                val arcSz = Size(size.width - sw, size.height - sw)
                                val topLeft = Offset(sw * 0.5f, sw * 0.5f)
                                drawArc(
                                    color = palette.trackFill,
                                    startAngle = 135f,
                                    sweepAngle = 270f,
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSz,
                                    style = Stroke(sw, cap = StrokeCap.Round)
                                )
                                drawArc(
                                    color = palette.primaryFill,
                                    startAngle = 135f,
                                    sweepAngle = 270f * progress.coerceIn(0f, 1f),
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSz,
                                    style = Stroke(sw, cap = StrokeCap.Round)
                                )
                            }
                        }
                        if (cfg.showIcon) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = palette.primaryFill,
                                modifier = Modifier
                                    .size((ringSide * 0.44f).coerceIn(16.dp, 30.dp))
                                    .testTag("sized_comp_icon_$tileId")
                            )
                        }
                    }
                }

                SplitContainerSubCard(
                    palette = palette,
                    shape = topRightShape,
                    useAccentBg = cfg.usesVividAccentCard(),
                    modifier = Modifier
                        .weight(1.35f)
                        .fillMaxHeight()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 13.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        if (cfg.showTitle) {
                            Text(
                                text = title,
                                color = if (cfg.usesVividAccentCard()) palette.onFillColor else palette.subtitleColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = splitCardTextStyle((12.5f * scale).coerceIn(10f, 16f), FontWeight.SemiBold),
                                modifier = Modifier.testTag("sized_comp_title_$tileId")
                            )
                        }
                        if (cfg.showValue) {
                            Text(
                                text = value,
                                color = if (cfg.usesVividAccentCard()) palette.onFillColor else palette.titleColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = splitCardTextStyle(valueSp, FontWeight.ExtraBold, tabular = true),
                                modifier = Modifier.testTag("sized_comp_value_$tileId")
                            )
                        }
                    }
                }
            }
        }

        val footerCard: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit = {
            SplitContainerSubCard(
                palette = palette,
                shape = bottomShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.65f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 13.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (cfg.showIndicator) {
                        SplitHorizontalProgressBar(
                            tileId = tileId,
                            progress = progress,
                            fillColor = palette.primaryFill,
                            trackColor = palette.trackFill,
                            modifier = Modifier
                                .weight(1f)
                                .height(barH)
                        )
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                    if (cfg.showSecondaryMeta) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(percent = 50))
                                .background(palette.iconContainerBg)
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = "${(progress * 100f).roundToInt()}%",
                                color = palette.primaryFill,
                                maxLines = 1,
                                style = splitCardTextStyle((10.5f * scale).coerceIn(9f, 13.5f), FontWeight.Bold, tabular = true)
                            )
                        }
                    }
                }
            }
        }

        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(CompSplitGap)
        ) {
            if (cfg.flipArrangement) {
                footerCard()
                topRow()
            } else {
                topRow()
                footerCard()
            }
        }
    }
}
