package com.example.ui.overlay

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ComplicationCommandRepository
import com.example.model.ComplicationGridActiveSlot
import com.example.model.ComplicationGridConfig
import com.example.model.ComplicationGridLayoutMode
import com.example.model.LargeTileCustomStyle
import com.example.model.QsTileModel
import com.example.model.TileCategory
import com.example.model.TileState
import com.example.model.complicationBaseId
import com.example.system.ComplicationDataHub
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.tile.QsTileIconHelper
import com.example.ui.tile.qsTilePressAnimation
import com.example.ui.tile.qsTileRippleEffect

/**
 * Multi-instance **Complication Grid** container cell holding up to 4 nested complications.
 *
 * - Dynamically reflows active (enabled + assigned) complications so disabled or removed slots
 *   never leave empty dead gaps.
 * - Supports per-instance **Grid** (`2×2` / `2+1` / `2×1` / `1×2` / `3-across`) and **List**
 *   (vertical stack, or horizontal row on wide-and-short tiles) layout modes.
 * - Supports per-instance spacing/gap, background container card, and list divider controls.
 * - Disables one-tap action on the container itself so taps route cleanly to nested complications;
 *   settings open exclusively from Edit Mode.
 */
@Composable
fun ComplicationGridContainerCell(
    tile: QsTileModel,
    allTiles: List<QsTileModel>,
    cornerDp: Float,
    accentColor: Color,
    inactiveTrackColor: Color,
    isInteractive: Boolean,
    largeTileStyle: LargeTileCustomStyle? = null,
    tileWidth: Dp,
    tileHeight: Dp,
    shapeWidth: Dp,
    shapeHeight: Dp,
    colSpan: Int = 2,
    rowSpan: Int = 2,
    onSlotComplicationClick: (QsTileModel) -> Unit = {},
    onSlotComplicationLongClick: (QsTileModel) -> Unit = {},
    dragHoldProgress: Float = 0f,
    dragHoldTileLabel: String? = null,
    configOverride: ComplicationGridConfig? = null,
    modifier: Modifier = Modifier
) {
    val snapshot by ComplicationDataHub.snapshot.collectAsState()
    val config = configOverride ?: snapshot.complicationGridConfigFor(tile.id)
    val tilesById = remember(allTiles) { allTiles.associateBy { it.id } }

    ComplicationWidgetGridCellWrapper(
        tile = tile,
        fallbackLabel = tile.label.ifBlank { "Complication Grid" },
        subtitleOverride = "${config.assignedActiveCount}/${ComplicationGridConfig.MAX_SLOTS} • ${config.layoutMode.label}",
        accentColor = accentColor,
        tileWidth = tileWidth,
        tileHeight = tileHeight,
        shapeWidth = shapeWidth,
        shapeHeight = shapeHeight,
        modifier = modifier
    ) { cardW, cardH, _ ->
        ComplicationGridCard(
            tileId = tile.id,
            config = config,
            tilesById = tilesById,
            cornerDp = cornerDp,
            accentColor = accentColor,
            inactiveTrackColor = inactiveTrackColor,
            isInteractive = isInteractive,
            largeTileStyle = largeTileStyle,
            onSlotComplicationClick = onSlotComplicationClick,
            onSlotComplicationLongClick = onSlotComplicationLongClick,
            dragHoldProgress = dragHoldProgress,
            dragHoldTileLabel = dragHoldTileLabel,
            modifier = Modifier.size(width = cardW, height = cardH)
        )
    }
}

@Composable
fun ComplicationGridCard(
    tileId: String,
    config: ComplicationGridConfig,
    tilesById: Map<String, QsTileModel>,
    cornerDp: Float,
    accentColor: Color,
    inactiveTrackColor: Color,
    isInteractive: Boolean,
    largeTileStyle: LargeTileCustomStyle? = null,
    onSlotComplicationClick: (QsTileModel) -> Unit = {},
    onSlotComplicationLongClick: (QsTileModel) -> Unit = {},
    dragHoldProgress: Float = 0f,
    dragHoldTileLabel: String? = null,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val scheme = MaterialTheme.colorScheme
    val compElements = remember(largeTileStyle) {
        resolveComplicationElementsConfig(largeTileStyle, null)
    }
    val innerScale = compElements.innerScale
    val palette = rememberComplicationWidgetPalette(
        accentColor = accentColor,
        inactiveTrackColor = inactiveTrackColor,
        largeTileStyle = largeTileStyle,
        isDark = isDark,
        isActive = false
    )

    val reflowedSlots = config.reflowedActiveSlots
    val isSplitQuadrants = config.layoutMode == ComplicationGridLayoutMode.SPLIT_QUADRANTS
    val showOuterCard = (config.showBackgroundCard && !isSplitQuadrants) || reflowedSlots.isEmpty()
    val outerCorner = if (isSplitQuadrants) {
        rememberSplitQuadrantOuterCornerDp(
            tileId = tileId,
            isActive = false,
            fallbackCornerDp = cornerDp
        )
    } else {
        cornerDp.coerceIn(0f, com.example.data.PanelPreferences.MAX_TILE_CORNER_DP).dp
    }
    val innerCorner = minOf(4.dp, outerCorner)
    val slotGap = config.normalizedSpacingDp.dp
    val outerShape = RoundedCornerShape(outerCorner)

    val containerStyle = rememberSplitQuadrantSlotStyle(
        state = TileState.INACTIVE,
        accentColor = accentColor,
        inactiveTrackColor = inactiveTrackColor,
        largeTileStyle = largeTileStyle,
        isDark = isDark,
        isEmptySlot = reflowedSlots.isEmpty()
    )

    BoxWithConstraints(
        modifier = modifier
            .then(
                if (showOuterCard) {
                    Modifier.splitQuadrantTileSurface(style = containerStyle, shape = outerShape)
                } else {
                    Modifier
                }
            )
            .testTag("comp_grid_cell_$tileId")
            .semantics {
                contentDescription =
                    "Complication Grid, ${reflowedSlots.size} active complications, ${config.layoutMode.label} layout"
            }
    ) {
        val isWide = maxWidth >= maxHeight * 1.45f
        val isTall = maxHeight >= maxWidth * 1.45f
        val containerPad = if (config.showBackgroundCard && !isSplitQuadrants) {
            when {
                minOf(maxWidth, maxHeight) < 72.dp -> 4.dp
                minOf(maxWidth, maxHeight) < 110.dp -> 6.dp
                else -> 8.dp
            }
        } else {
            0.dp
        }
        val nestedOuterCorner = if (config.showBackgroundCard && !isSplitQuadrants) {
            (outerCorner - containerPad).coerceIn(6.dp, outerCorner)
        } else {
            outerCorner
        }

        if (reflowedSlots.isEmpty()) {
            ComplicationGridEmptyState(
                tileId = tileId,
                compact = minOf(maxWidth, maxHeight) < 100.dp,
                showHint = compElements.showSecondaryMeta,
                contentColor = containerStyle.contentColor,
                accentColor = palette.primaryFill,
                innerScale = innerScale
            )
        } else if (config.layoutMode == ComplicationGridLayoutMode.LIST) {
            ComplicationGridListLayout(
                tileId = tileId,
                reflowedSlots = reflowedSlots,
                tilesById = tilesById,
                isHorizontal = isWide,
                spacing = slotGap,
                containerPad = containerPad,
                showBackgroundCard = config.showBackgroundCard,
                showListDividers = config.showListDividers,
                outerCorner = nestedOuterCorner,
                innerCorner = innerCorner,
                accentColor = accentColor,
                inactiveTrackColor = inactiveTrackColor,
                largeTileStyle = largeTileStyle,
                palette = palette,
                isDark = isDark,
                compElements = compElements,
                isInteractive = isInteractive,
                maxWidth = maxWidth,
                maxHeight = maxHeight,
                onSlotComplicationClick = onSlotComplicationClick,
                onSlotComplicationLongClick = onSlotComplicationLongClick
            )
        } else {
            val layoutRows = remember(reflowedSlots.size, maxWidth, maxHeight, compElements.flipArrangement) {
                computeComplicationGridRows(
                    count = reflowedSlots.size,
                    widthDp = maxWidth.value,
                    heightDp = maxHeight.value,
                    flip = compElements.flipArrangement
                )
            }
            val maxCols = layoutRows.maxOfOrNull { it.size } ?: 1
            val rowCount = layoutRows.size.coerceAtLeast(1)
            val usableW = (maxWidth - containerPad * 2 - slotGap * (maxCols - 1).coerceAtLeast(0)).coerceAtLeast(24.dp)
            val usableH = (maxHeight - containerPad * 2 - slotGap * (rowCount - 1).coerceAtLeast(0)).coerceAtLeast(24.dp)
            val estSlotW = usableW / maxCols
            val estSlotH = usableH / rowCount

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(containerPad)
                    .testTag("comp_grid_active_count_${tileId}_${reflowedSlots.size}")
                    .semantics {
                        contentDescription = "${config.layoutMode.label} mode ${reflowedSlots.size} complications"
                    },
                verticalArrangement = Arrangement.spacedBy(slotGap)
            ) {
                layoutRows.forEachIndexed { visualRow, rowIndices ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .then(
                                if (visualRow == 0) {
                                    Modifier.testTag("comp_grid_mode_${tileId}_${config.layoutMode.id}")
                                } else {
                                    Modifier
                                }
                            ),
                        horizontalArrangement = Arrangement.spacedBy(slotGap)
                    ) {
                        rowIndices.forEachIndexed { visualCol, listIdx ->
                            val activeSlot = reflowedSlots[listIdx]
                            val resolvedTile = rememberResolvedNestedComplication(
                                complicationId = activeSlot.complicationId,
                                tilesById = tilesById
                            )
                            val slotIsActive = resolvedTile.complicationSpec?.isActive
                                ?: (resolvedTile.state == TileState.ACTIVE)
                            val slotOuter = if (isSplitQuadrants) {
                                rememberSplitQuadrantOuterCornerDp(
                                    tileId = tileId,
                                    isActive = slotIsActive,
                                    fallbackCornerDp = cornerDp
                                )
                            } else {
                                nestedOuterCorner
                            }
                            val slotInner = if (isSplitQuadrants) {
                                minOf(4.dp, slotOuter)
                            } else {
                                innerCorner
                            }
                            val itemShape = expressiveGridItemShape(
                                rowIndex = visualRow,
                                rowCount = layoutRows.size,
                                colIndex = visualCol,
                                colCount = rowIndices.size,
                                outer = slotOuter,
                                inner = slotInner
                            )
                            NestedComplicationGridItem(
                                containerTileId = tileId,
                                activeSlot = activeSlot,
                                nestedTile = resolvedTile,
                                shape = itemShape,
                                insideBackgroundCard = config.showBackgroundCard && !isSplitQuadrants,
                                useExactTileTheming = isSplitQuadrants,
                                estSlotW = estSlotW,
                                estSlotH = estSlotH,
                                accentColor = accentColor,
                                inactiveTrackColor = inactiveTrackColor,
                                largeTileStyle = largeTileStyle,
                                palette = palette,
                                isDark = isDark,
                                compElements = compElements,
                                isInteractive = isInteractive,
                                onClick = { onSlotComplicationClick(resolvedTile) },
                                onLongClick = { onSlotComplicationLongClick(resolvedTile) },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )
                        }
                    }
                }
            }
        }

        // 2-second drag-and-hold adding ring overlay (Edit Mode only)
        if (dragHoldProgress > 0.01f) {
            val clampedProgress = dragHoldProgress.coerceIn(0f, 1f)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(outerShape)
                    .background(Color.Black.copy(alpha = 0.56f))
                    .border(
                        width = 2.dp,
                        color = palette.primaryFill.copy(alpha = 0.85f),
                        shape = outerShape
                    )
                    .testTag("comp_grid_drag_hold_ring_$tileId"),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(6.dp)
                ) {
                    val ringDim = (minOf(this@BoxWithConstraints.maxWidth, this@BoxWithConstraints.maxHeight) * 0.42f).coerceIn(30.dp, 54.dp)
                    Box(
                        modifier = Modifier.size(ringDim),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val strokeW = 4.dp.toPx()
                            val inset = strokeW / 2f
                            val arcSize = Size(size.width - strokeW, size.height - strokeW)
                            drawArc(
                                color = Color.White.copy(alpha = 0.24f),
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = arcSize,
                                style = Stroke(width = strokeW, cap = StrokeCap.Round)
                            )
                            drawArc(
                                color = palette.primaryFill,
                                startAngle = -90f,
                                sweepAngle = 360f * clampedProgress,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = arcSize,
                                style = Stroke(width = strokeW, cap = StrokeCap.Round)
                            )
                        }
                        Text(
                            text = "${(clampedProgress * 100f).toInt()}%",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1
                        )
                    }
                    if (!dragHoldTileLabel.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(percent = 50),
                            color = scheme.surfaceContainerHighest.copy(alpha = 0.92f)
                        ) {
                            Text(
                                text = "Add $dragHoldTileLabel",
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = scheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Computes balanced grid row indices for `1..4` reflowed complications based on container aspect ratio.
 */
internal fun computeComplicationGridRows(
    count: Int,
    widthDp: Float,
    heightDp: Float,
    flip: Boolean = false
): List<List<Int>> {
    val safeH = heightDp.coerceAtLeast(1f)
    val safeW = widthDp.coerceAtLeast(1f)
    val ratio = safeW / safeH
    val base = when (count.coerceIn(1, 4)) {
        1 -> listOf(listOf(0))
        2 -> if (ratio < 0.85f) listOf(listOf(0), listOf(1)) else listOf(listOf(0, 1))
        3 -> when {
            ratio >= 1.45f -> listOf(listOf(0, 1, 2))
            ratio <= 0.69f -> listOf(listOf(0), listOf(1), listOf(2))
            else -> listOf(listOf(0, 1), listOf(2))
        }
        else -> when {
            ratio >= 2.2f -> listOf(listOf(0, 1, 2, 3))
            ratio <= 0.45f -> listOf(listOf(0), listOf(1), listOf(2), listOf(3))
            else -> listOf(listOf(0, 1), listOf(2, 3))
        }
    }
    return if (flip && base.size > 1) base.reversed() else base
}

private fun expressiveGridItemShape(
    rowIndex: Int,
    rowCount: Int,
    colIndex: Int,
    colCount: Int,
    outer: Dp,
    inner: Dp
): RoundedCornerShape {
    val isTop = rowIndex == 0
    val isBottom = rowIndex == rowCount - 1
    val isStart = colIndex == 0
    val isEnd = colIndex == colCount - 1
    return RoundedCornerShape(
        topStart = if (isTop && isStart) outer else inner,
        topEnd = if (isTop && isEnd) outer else inner,
        bottomStart = if (isBottom && isStart) outer else inner,
        bottomEnd = if (isBottom && isEnd) outer else inner
    )
}

@Composable
private fun ComplicationGridEmptyState(
    tileId: String,
    compact: Boolean,
    showHint: Boolean,
    contentColor: Color,
    accentColor: Color,
    innerScale: Float
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(if (compact) 6.dp else 10.dp)
            .testTag("comp_grid_empty_state_$tileId"),
        contentAlignment = Alignment.Center
    ) {
        if (showHint) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(((if (compact) 28f else 36f) * innerScale).coerceIn(24f, 44f).dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Widgets,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(((if (compact) 15f else 20f) * innerScale).coerceIn(14f, 24f).dp)
                    )
                }
                if (!compact) {
                    Text(
                        text = "Complication Grid",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = (11f * innerScale).coerceIn(9f, 13f).sp,
                            fontWeight = FontWeight.Bold,
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        ),
                        color = contentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Edit Mode to add",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = (9.5f * innerScale).coerceIn(8f, 11.5f).sp,
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        ),
                        color = contentColor.copy(alpha = 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun ComplicationGridListLayout(
    tileId: String,
    reflowedSlots: List<ComplicationGridActiveSlot>,
    tilesById: Map<String, QsTileModel>,
    isHorizontal: Boolean,
    spacing: Dp,
    containerPad: Dp,
    showBackgroundCard: Boolean,
    showListDividers: Boolean,
    outerCorner: Dp,
    innerCorner: Dp,
    accentColor: Color,
    inactiveTrackColor: Color,
    largeTileStyle: LargeTileCustomStyle?,
    palette: ComplicationWidgetPalette,
    isDark: Boolean,
    compElements: com.example.model.ResolvedComplicationElementsConfig,
    isInteractive: Boolean,
    maxWidth: Dp,
    maxHeight: Dp,
    onSlotComplicationClick: (QsTileModel) -> Unit,
    onSlotComplicationLongClick: (QsTileModel) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val useDividers = showBackgroundCard && showListDividers && reflowedSlots.size > 1
    val itemGap = if (useDividers) 0.dp else spacing
    val axisTag = if (isHorizontal) "horizontal" else "vertical"

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("comp_grid_active_count_${tileId}_${reflowedSlots.size}")
    ) {
        if (isHorizontal) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(containerPad)
                    .testTag("comp_grid_mode_${tileId}_list")
                    .semantics {
                        contentDescription = "List $axisTag ${reflowedSlots.size} complications"
                    },
                horizontalArrangement = Arrangement.spacedBy(itemGap),
                verticalAlignment = Alignment.CenterVertically
            ) {
                reflowedSlots.forEachIndexed { idx, activeSlot ->
                    val resolvedTile = rememberResolvedNestedComplication(
                        complicationId = activeSlot.complicationId,
                        tilesById = tilesById
                    )
                    val shape = expressiveGridItemShape(
                        rowIndex = 0,
                        rowCount = 1,
                        colIndex = idx,
                        colCount = reflowedSlots.size,
                        outer = outerCorner,
                        inner = innerCorner
                    )
                    val estW = ((maxWidth - containerPad * 2) / reflowedSlots.size).coerceAtLeast(36.dp)
                    val estH = (maxHeight - containerPad * 2).coerceAtLeast(36.dp)
                    NestedComplicationListItem(
                        containerTileId = tileId,
                        activeSlot = activeSlot,
                        nestedTile = resolvedTile,
                        isHorizontal = true,
                        shape = shape,
                        insideBackgroundCard = showBackgroundCard,
                        seamlessRow = useDividers,
                        estW = estW,
                        estH = estH,
                        accentColor = accentColor,
                        inactiveTrackColor = inactiveTrackColor,
                        largeTileStyle = largeTileStyle,
                        palette = palette,
                        isDark = isDark,
                        compElements = compElements,
                        isInteractive = isInteractive,
                        onClick = { onSlotComplicationClick(resolvedTile) },
                        onLongClick = { onSlotComplicationLongClick(resolvedTile) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                    if (useDividers && idx < reflowedSlots.lastIndex) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight(0.68f)
                                .width(1.dp)
                                .background(scheme.outlineVariant.copy(alpha = 0.42f))
                        )
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(containerPad)
                    .testTag("comp_grid_mode_${tileId}_list")
                    .semantics {
                        contentDescription = "List $axisTag ${reflowedSlots.size} complications"
                    },
                verticalArrangement = Arrangement.spacedBy(itemGap)
            ) {
                reflowedSlots.forEachIndexed { idx, activeSlot ->
                    val resolvedTile = rememberResolvedNestedComplication(
                        complicationId = activeSlot.complicationId,
                        tilesById = tilesById
                    )
                    val shape = expressiveGridItemShape(
                        rowIndex = idx,
                        rowCount = reflowedSlots.size,
                        colIndex = 0,
                        colCount = 1,
                        outer = outerCorner,
                        inner = innerCorner
                    )
                    val estW = (maxWidth - containerPad * 2).coerceAtLeast(48.dp)
                    val estH = ((maxHeight - containerPad * 2) / reflowedSlots.size).coerceAtLeast(24.dp)
                    NestedComplicationListItem(
                        containerTileId = tileId,
                        activeSlot = activeSlot,
                        nestedTile = resolvedTile,
                        isHorizontal = false,
                        shape = shape,
                        insideBackgroundCard = showBackgroundCard,
                        seamlessRow = useDividers,
                        estW = estW,
                        estH = estH,
                        accentColor = accentColor,
                        inactiveTrackColor = inactiveTrackColor,
                        largeTileStyle = largeTileStyle,
                        palette = palette,
                        isDark = isDark,
                        compElements = compElements,
                        isInteractive = isInteractive,
                        onClick = { onSlotComplicationClick(resolvedTile) },
                        onLongClick = { onSlotComplicationLongClick(resolvedTile) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )
                    if (useDividers && idx < reflowedSlots.lastIndex) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp)
                                .height(1.dp)
                                .background(scheme.outlineVariant.copy(alpha = 0.42f))
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun NestedComplicationGridItem(
    containerTileId: String,
    activeSlot: ComplicationGridActiveSlot,
    nestedTile: QsTileModel,
    shape: RoundedCornerShape,
    insideBackgroundCard: Boolean,
    useExactTileTheming: Boolean = false,
    estSlotW: Dp,
    estSlotH: Dp,
    accentColor: Color,
    inactiveTrackColor: Color,
    largeTileStyle: LargeTileCustomStyle?,
    palette: ComplicationWidgetPalette,
    isDark: Boolean,
    compElements: com.example.model.ResolvedComplicationElementsConfig,
    isInteractive: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val spec = nestedTile.complicationSpec
    val isActive = spec?.isActive ?: (nestedTile.state == TileState.ACTIVE)
    val progress = spec?.progress?.coerceIn(0f, 1f) ?: if (isActive) 1f else 0f
    val itemAccent = if (useExactTileTheming) accentColor else (spec?.accentColor ?: palette.primaryFill)
    val titleText = spec?.title?.takeIf { it.isNotBlank() } ?: nestedTile.label
    val valueText = spec?.subline?.takeIf { it.isNotBlank() } ?: nestedTile.subtitle
    val iconVector = spec?.icon ?: QsTileIconHelper.getTileImageVector(nestedTile)
    val innerScale = compElements.innerScale

    val interactionSource = remember { MutableInteractionSource() }
    val splitStyle = rememberSplitQuadrantSlotStyle(
        state = if (isActive) TileState.ACTIVE else TileState.INACTIVE,
        accentColor = if (useExactTileTheming) accentColor else (spec?.accentColor ?: accentColor),
        inactiveTrackColor = inactiveTrackColor,
        largeTileStyle = largeTileStyle,
        isDark = isDark
    )
    val iconBackdrop = rememberSplitQuadrantIconBackdropConfig(containerTileId)

    val nestedCardBg by animateColorAsState(
        targetValue = if (isActive) {
            lerp(scheme.surfaceContainerHigh, itemAccent, if (isDark) 0.24f else 0.16f)
        } else {
            scheme.surfaceContainerHigh
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "compGridNestedBg_${activeSlot.slotIndex}"
    )

    val primaryTextColor = if (insideBackgroundCard) {
        scheme.onSurface
    } else {
        splitStyle.contentColor
    }
    val secondaryTextColor = primaryTextColor.copy(alpha = 0.76f)
    val iconTint = if (insideBackgroundCard) {
        if (isActive) itemAccent else scheme.onSurface
    } else {
        splitStyle.contentColor
    }
    val trackColor = if (insideBackgroundCard) {
        scheme.onSurface.copy(alpha = 0.12f)
    } else {
        splitStyle.contentColor.copy(alpha = 0.20f)
    }
    val fillBarColor = when {
        insideBackgroundCard -> itemAccent
        isActive -> splitStyle.contentColor
        useExactTileTheming -> splitStyle.primaryAccent
        else -> itemAccent
    }

    val compact = minOf(estSlotW, estSlotH) < 64.dp
    val showTitleHere = compElements.showTitle && estSlotH >= 52.dp && estSlotW >= 48.dp
    val showBarHere = compElements.showIndicator && estSlotH >= 44.dp && spec != null

    val surfaceMod = if (insideBackgroundCard) {
        Modifier
            .clip(shape)
            .background(nestedCardBg, shape)
    } else {
        Modifier.splitQuadrantTileSurface(style = splitStyle, shape = shape)
    }

    Box(
        modifier = modifier
            .qsTilePressAnimation(interactionSource = interactionSource, enabled = isInteractive)
            .then(surfaceMod)
            .qsTileRippleEffect(
                interactionSource = interactionSource,
                enabled = isInteractive,
                rippleShape = if (insideBackgroundCard || splitStyle.renderShapeBg) shape else null,
                rippleColor = primaryTextColor
            )
            .then(
                if (isInteractive) {
                    Modifier.combinedClickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = onClick,
                        onLongClick = onLongClick
                    )
                } else {
                    Modifier
                }
            )
            .padding(horizontal = if (compact) 6.dp else 9.dp, vertical = if (compact) 5.dp else 8.dp)
            .testTag("comp_grid_slot_${containerTileId}_${activeSlot.slotIndex}")
            .semantics {
                contentDescription = "$titleText $valueText".trim()
            },
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = if (estSlotW >= 96.dp) Alignment.Start else Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = if (estSlotW >= 96.dp) Arrangement.SpaceBetween else Arrangement.Center
            ) {
                if (compElements.showIcon) {
                    val badgeSize = ((if (compact) 22f else 26f) * innerScale).coerceIn(18f, 32f).dp
                    if (useExactTileTheming) {
                        val iconSizeDp = ((if (compact) 15f else 19f) * innerScale).coerceIn(12f, 26f).dp
                        val resolvedIconTint = if (iconBackdrop.enabled) {
                            resolveTileIconBgForegroundTint(
                                iconBgEnabled = true,
                                iconBgStyle = iconBackdrop.style,
                                baseFgColor = splitStyle.contentColor,
                                gradientStart = splitStyle.primaryThemeColor,
                                gradientEnd = splitStyle.tertiaryThemeColor,
                                isDark = isDark,
                                isActive = isActive
                            )
                        } else {
                            splitStyle.contentColor
                        }
                        if (iconBackdrop.enabled) {
                            val backdropSize = (iconSizeDp * 1.44f).coerceIn(20.dp, 36.dp)
                            Box(
                                modifier = Modifier.tileIconBackdropModifier(
                                    enabled = true,
                                    size = backdropSize,
                                    shape = iconBackdrop.shape,
                                    style = iconBackdrop.style,
                                    fgColor = splitStyle.contentColor,
                                    gradientStart = splitStyle.primaryThemeColor,
                                    gradientEnd = splitStyle.tertiaryThemeColor,
                                    isDark = isDark,
                                    isActive = isActive
                                ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = iconVector,
                                    contentDescription = null,
                                    tint = resolvedIconTint,
                                    modifier = Modifier.size(iconSizeDp)
                                )
                            }
                        } else {
                            Icon(
                                imageVector = iconVector,
                                contentDescription = null,
                                tint = resolvedIconTint,
                                modifier = Modifier.size(iconSizeDp)
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .size(badgeSize)
                                .clip(CircleShape)
                                .background(
                                    if (insideBackgroundCard) {
                                        itemAccent.copy(alpha = if (isActive) 0.22f else 0.12f)
                                    } else {
                                        primaryTextColor.copy(alpha = 0.14f)
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = iconVector,
                                contentDescription = null,
                                tint = iconTint,
                                modifier = Modifier.size((badgeSize.value * 0.58f).dp)
                            )
                        }
                    }
                }
                if (compElements.showValue && valueText.isNotBlank() && estSlotW >= 96.dp) {
                    Text(
                        text = valueText,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = ((if (compact) 11f else 13f) * innerScale).coerceIn(9.5f, 16f).sp,
                            fontWeight = FontWeight.Bold,
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        ),
                        color = primaryTextColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("comp_grid_slot_value_${containerTileId}_${activeSlot.slotIndex}")
                    )
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(2.dp),
                horizontalAlignment = if (estSlotW >= 96.dp) Alignment.Start else Alignment.CenterHorizontally
            ) {
                if (compElements.showValue && valueText.isNotBlank() && estSlotW < 96.dp) {
                    Text(
                        text = valueText,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = ((if (compact) 10.5f else 12.5f) * innerScale).coerceIn(9f, 15f).sp,
                            fontWeight = FontWeight.Bold,
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        ),
                        color = primaryTextColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.testTag("comp_grid_slot_value_${containerTileId}_${activeSlot.slotIndex}")
                    )
                }
                if (showTitleHere) {
                    Text(
                        text = titleText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = ((if (compact) 8.5f else 10f) * innerScale).coerceIn(8f, 12.5f).sp,
                            fontWeight = FontWeight.Medium,
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        ),
                        color = secondaryTextColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = if (estSlotW >= 96.dp) TextAlign.Start else TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("comp_grid_slot_label_${containerTileId}_${activeSlot.slotIndex}")
                    )
                }
                if (showBarHere) {
                    NestedProgressBar(
                        progress = progress,
                        fillColor = fillBarColor,
                        trackColor = trackColor,
                        height = if (compact) 3.dp else 4.dp
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun NestedComplicationListItem(
    containerTileId: String,
    activeSlot: ComplicationGridActiveSlot,
    nestedTile: QsTileModel,
    isHorizontal: Boolean,
    shape: RoundedCornerShape,
    insideBackgroundCard: Boolean,
    seamlessRow: Boolean,
    estW: Dp,
    estH: Dp,
    accentColor: Color,
    inactiveTrackColor: Color,
    largeTileStyle: LargeTileCustomStyle?,
    palette: ComplicationWidgetPalette,
    isDark: Boolean,
    compElements: com.example.model.ResolvedComplicationElementsConfig,
    isInteractive: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val spec = nestedTile.complicationSpec
    val isActive = spec?.isActive ?: (nestedTile.state == TileState.ACTIVE)
    val progress = spec?.progress?.coerceIn(0f, 1f) ?: if (isActive) 1f else 0f
    val itemAccent = spec?.accentColor ?: palette.primaryFill
    val titleText = spec?.title?.takeIf { it.isNotBlank() } ?: nestedTile.label
    val valueText = spec?.subline?.takeIf { it.isNotBlank() } ?: nestedTile.subtitle
    val iconVector = spec?.icon ?: QsTileIconHelper.getTileImageVector(nestedTile)
    val innerScale = compElements.innerScale

    val interactionSource = remember { MutableInteractionSource() }
    val splitStyle = rememberSplitQuadrantSlotStyle(
        state = if (isActive) TileState.ACTIVE else TileState.INACTIVE,
        accentColor = spec?.accentColor ?: accentColor,
        inactiveTrackColor = inactiveTrackColor,
        largeTileStyle = largeTileStyle,
        isDark = isDark
    )

    val cardBg by animateColorAsState(
        targetValue = if (isActive) {
            lerp(scheme.surfaceContainerHigh, itemAccent, if (isDark) 0.22f else 0.14f)
        } else {
            scheme.surfaceContainerHigh
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "compGridListBg_${activeSlot.slotIndex}"
    )

    val primaryTextColor = if (insideBackgroundCard) scheme.onSurface else splitStyle.contentColor
    val secondaryTextColor = primaryTextColor.copy(alpha = 0.74f)
    val iconTint = if (insideBackgroundCard) {
        if (isActive) itemAccent else scheme.onSurface
    } else {
        splitStyle.contentColor
    }
    val trackColor = primaryTextColor.copy(alpha = 0.14f)
    val fillBarColor = if (insideBackgroundCard) itemAccent else if (isActive) splitStyle.contentColor else itemAccent

    val bgModifier = when {
        seamlessRow -> Modifier.clip(shape)
        insideBackgroundCard -> Modifier.clip(shape).background(cardBg, shape)
        else -> Modifier.splitQuadrantTileSurface(style = splitStyle, shape = shape)
    }

    val compact = minOf(estW, estH) < 38.dp

    Box(
        modifier = modifier
            .qsTilePressAnimation(interactionSource = interactionSource, enabled = isInteractive)
            .then(bgModifier)
            .qsTileRippleEffect(
                interactionSource = interactionSource,
                enabled = isInteractive,
                rippleShape = shape,
                rippleColor = primaryTextColor
            )
            .then(
                if (isInteractive) {
                    Modifier.combinedClickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = onClick,
                        onLongClick = onLongClick
                    )
                } else {
                    Modifier
                }
            )
            .padding(horizontal = if (compact) 6.dp else 9.dp, vertical = if (compact) 3.dp else 5.dp)
            .testTag("comp_grid_slot_${containerTileId}_${activeSlot.slotIndex}")
            .semantics {
                contentDescription = "$titleText $valueText".trim()
            },
        contentAlignment = Alignment.Center
    ) {
        if (isHorizontal) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (compElements.showIcon) {
                        Icon(
                            imageVector = iconVector,
                            contentDescription = null,
                            tint = iconTint,
                            modifier = Modifier.size(((if (compact) 13f else 16f) * innerScale).coerceIn(11f, 20f).dp)
                        )
                    }
                    if (compElements.showValue && valueText.isNotBlank()) {
                        Text(
                            text = valueText,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = ((if (compact) 10.5f else 12f) * innerScale).coerceIn(9f, 15f).sp,
                                fontWeight = FontWeight.Bold,
                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                            ),
                            color = primaryTextColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("comp_grid_slot_value_${containerTileId}_${activeSlot.slotIndex}")
                        )
                    }
                }
                if (compElements.showTitle && estH >= 42.dp) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = titleText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = ((if (compact) 8.5f else 9.5f) * innerScale).coerceIn(7.5f, 12f).sp,
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        ),
                        color = secondaryTextColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("comp_grid_slot_label_${containerTileId}_${activeSlot.slotIndex}")
                    )
                }
                if (compElements.showIndicator && estH >= 34.dp && spec != null) {
                    Spacer(modifier = Modifier.height(3.dp))
                    NestedProgressBar(
                        progress = progress,
                        fillColor = fillBarColor,
                        trackColor = trackColor,
                        height = 3.dp
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp)
            ) {
                if (compElements.showIcon) {
                    val iconBoxSize = ((if (compact) 20f else 24f) * innerScale).coerceIn(16f, 28f).dp
                    Box(
                        modifier = Modifier
                            .size(iconBoxSize)
                            .clip(CircleShape)
                            .background(
                                if (insideBackgroundCard) {
                                    itemAccent.copy(alpha = if (isActive) 0.22f else 0.12f)
                                } else {
                                    primaryTextColor.copy(alpha = 0.14f)
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = iconVector,
                            contentDescription = null,
                            tint = iconTint,
                            modifier = Modifier.size((iconBoxSize.value * 0.58f).dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    if (compElements.showTitle) {
                        Text(
                            text = titleText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = ((if (compact) 9.5f else 11f) * innerScale).coerceIn(8.5f, 13.5f).sp,
                                fontWeight = FontWeight.SemiBold,
                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                            ),
                            color = primaryTextColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("comp_grid_slot_label_${containerTileId}_${activeSlot.slotIndex}")
                        )
                    }
                    if (compElements.showIndicator && estH >= 28.dp && spec != null) {
                        NestedProgressBar(
                            progress = progress,
                            fillColor = fillBarColor,
                            trackColor = trackColor,
                            height = if (compact) 2.5.dp else 3.5.dp
                        )
                    }
                }

                if (compElements.showValue && valueText.isNotBlank()) {
                    Text(
                        text = valueText,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = ((if (compact) 10f else 11.5f) * innerScale).coerceIn(9f, 14f).sp,
                            fontWeight = FontWeight.Bold,
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        ),
                        color = primaryTextColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("comp_grid_slot_value_${containerTileId}_${activeSlot.slotIndex}")
                    )
                }
            }
        }
    }
}

@Composable
private fun NestedProgressBar(
    progress: Float,
    fillColor: Color,
    trackColor: Color,
    height: Dp
) {
    val clamped = progress.coerceIn(0f, 1f)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(percent = 50))
            .background(trackColor)
    ) {
        if (clamped > 0.005f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(clamped)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(percent = 50))
                    .background(fillColor)
            )
        }
    }
}

@Composable
private fun rememberResolvedNestedComplication(
    complicationId: String,
    tilesById: Map<String, QsTileModel>
): QsTileModel {
    return remember(complicationId, tilesById) {
        tilesById[complicationId]
            ?: tilesById[complicationBaseId(complicationId)]
            ?: run {
                val base = complicationBaseId(complicationId)
                val known = ComplicationCommandRepository.knownComplications.firstOrNull { it.id == base }
                QsTileModel(
                    id = complicationId,
                    label = known?.title ?: complicationId,
                    subtitle = "",
                    iconVector = known?.icon ?: Icons.Default.Widgets,
                    state = TileState.INACTIVE,
                    isVisible = false,
                    category = TileCategory.COMPLICATION
                )
            }
    }
}
