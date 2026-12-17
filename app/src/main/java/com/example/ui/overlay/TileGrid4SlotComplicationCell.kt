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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.LargeTileCustomStyle
import com.example.model.QsTileModel
import com.example.model.TileCategory
import com.example.model.TileGridComplicationConfig
import com.example.model.TileGridComplicationStyle
import com.example.model.TileState
import com.example.system.ComplicationDataHub
import com.example.system.ExternalTileIcon
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.tile.QsTileIconHelper
import com.example.ui.tile.qsTilePressAnimation
import com.example.ui.tile.qsTileRippleEffect

/**
 * Dynamic "4-Slot Tile Grid" complication cell.
 *
 * Dynamically adapts its layout to the number of enabled slots (`activeSlotCount` = 1..4)
 * rather than rendering disabled placeholder slots:
 * - 1 slot: Single full-card slot.
 * - 2 slots: Two equal side-by-side slots.
 * - 3 slots: Expressive Bento layout (2 slots on one row + 1 full-width slot on the other).
 * - 4 slots: Classic 2×2 four-quadrant grid.
 *
 * Outside edit mode (`isInteractive == true`), tapping assigned slots triggers the bound tile's
 * action while empty slots and card background have NO one-tap settings action (settings open
 * exclusively from edit mode). Inside edit mode (`isInteractive == false`), child clickables are
 * omitted so drag-to-reorder and tap-to-customize gestures pass cleanly to the editor container.
 */
@Composable
fun TileGrid4SlotComplicationCell(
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
    layoutMode: ComplicationWidgetLayoutMode? = null,
    onSlotTileClick: (QsTileModel) -> Unit = {},
    onSlotTileLongClick: (QsTileModel) -> Unit = {},
    onConfigureSlots: () -> Unit = {},
    onClick: () -> Unit = {},
    onLongClick: () -> Unit = {},
    allowConfigureOnEmptyTap: Boolean = false,
    dragHoldProgress: Float = 0f,
    dragHoldTileLabel: String? = null,
    configOverride: TileGridComplicationConfig? = null,
    modifier: Modifier = Modifier
) {
    val snapshot by ComplicationDataHub.snapshot.collectAsState()
    val config = configOverride ?: snapshot.tileGridConfigFor(tile.id)
    val tilesById = remember(allTiles) { allTiles.associateBy { it.id } }
    val resolvedLayoutMode = layoutMode ?: if (colSpan != 2 || rowSpan != 2) {
        resolveComplicationWidgetLayoutMode(colSpan, rowSpan)
    } else {
        null
    }

    ComplicationWidgetGridCellWrapper(
        tile = tile,
        fallbackLabel = tile.label.ifBlank { "4-Slot Grid" },
        subtitleOverride = "${config.assignedActiveCount}/${config.normalizedSlotCount} slots",
        accentColor = accentColor,
        tileWidth = tileWidth,
        tileHeight = tileHeight,
        shapeWidth = shapeWidth,
        shapeHeight = shapeHeight,
        modifier = modifier
    ) { cardW, cardH, _ ->
        TileGrid4SlotCard(
            tileId = tile.id,
            config = config,
            tilesById = tilesById,
            cornerDp = cornerDp,
            accentColor = accentColor,
            inactiveTrackColor = inactiveTrackColor,
            isInteractive = isInteractive,
            largeTileStyle = largeTileStyle,
            layoutMode = resolvedLayoutMode,
            onSlotTileClick = onSlotTileClick,
            onSlotTileLongClick = onSlotTileLongClick,
            onConfigureSlots = onConfigureSlots,
            allowConfigureOnEmptyTap = allowConfigureOnEmptyTap,
            dragHoldProgress = dragHoldProgress,
            dragHoldTileLabel = dragHoldTileLabel,
            modifier = Modifier.size(width = cardW, height = cardH)
        )
    }
}

@Composable
fun TileGrid4SlotCard(
    tileId: String,
    config: TileGridComplicationConfig,
    tilesById: Map<String, QsTileModel>,
    cornerDp: Float,
    accentColor: Color,
    inactiveTrackColor: Color,
    isInteractive: Boolean,
    largeTileStyle: LargeTileCustomStyle? = null,
    layoutMode: ComplicationWidgetLayoutMode? = null,
    onSlotTileClick: (QsTileModel) -> Unit = {},
    onSlotTileLongClick: (QsTileModel) -> Unit = {},
    onConfigureSlots: () -> Unit = {},
    onNonInteractiveClick: () -> Unit = {},
    onLongClick: () -> Unit = {},
    allowConfigureOnEmptyTap: Boolean = false,
    dragHoldProgress: Float = 0f,
    dragHoldTileLabel: String? = null,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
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

    val outerCorner = cornerDp.coerceIn(0f, com.example.data.PanelPreferences.MAX_TILE_CORNER_DP).dp
    val innerCorner = minOf(4.dp, outerCorner)
    val slotGap = 4.dp
    val activeSlotCount = config.normalizedSlotCount
    val slots = config.normalizedSlots

    val isSquaredSlotsStyle = config.style == TileGridComplicationStyle.SQUARED_SLOTS_CIRCLE
    val outerShape = RoundedCornerShape(outerCorner)
    val flatOuterSurface = MaterialTheme.colorScheme.surfaceContainer

    BoxWithConstraints(
        modifier = modifier
            .then(
                if (isSquaredSlotsStyle) {
                    Modifier
                        .clip(outerShape)
                        .background(flatOuterSurface, outerShape)
                } else {
                    Modifier
                }
            )
            .testTag("tile_grid_4_slot_cell_$tileId")
            .semantics {
                contentDescription = "4-Slot Tile Grid, ${config.assignedActiveCount} of $activeSlotCount slots assigned"
            }
    ) {
        val effectiveLayoutMode = layoutMode ?: when {
            maxWidth >= maxHeight * 1.45f -> ComplicationWidgetLayoutMode.HORIZONTAL
            maxHeight >= maxWidth * 1.45f -> ComplicationWidgetLayoutMode.VERTICAL
            else -> ComplicationWidgetLayoutMode.EXPANDED
        }

        // Dynamic layout rows based on effectiveLayoutMode + activeSlotCount (1..4):
        // HORIZONTAL (2x1/3x1/4x1): single Row of activeSlotCount slots -> [[0, 1, ...]]
        // VERTICAL   (1x2/1x3/1x4): single Column of activeSlotCount slots -> [[0], [1], ...]
        // EXPANDED   (2x2+):        Bento layout -> 1:[[0]], 2:[[0,1]], 3:[[0,1],[2]], 4:[[0,1],[2,3]]
        val layoutRows: List<List<Int>> = remember(activeSlotCount, effectiveLayoutMode, compElements.flipArrangement) {
            when (effectiveLayoutMode) {
                ComplicationWidgetLayoutMode.HORIZONTAL -> {
                    val order = (0 until activeSlotCount).toList()
                    listOf(if (compElements.flipArrangement) order.reversed() else order)
                }
                ComplicationWidgetLayoutMode.VERTICAL -> {
                    val order = (0 until activeSlotCount).toList()
                    (if (compElements.flipArrangement) order.reversed() else order).map { listOf(it) }
                }
                ComplicationWidgetLayoutMode.EXPANDED -> {
                    val base = when (activeSlotCount) {
                        1 -> listOf(listOf(0))
                        2 -> listOf(listOf(0, 1))
                        3 -> listOf(listOf(0, 1), listOf(2))
                        else -> listOf(listOf(0, 1), listOf(2, 3))
                    }
                    if (compElements.flipArrangement && base.size > 1) base.reversed() else base
                }
            }
        }

        val maxColsInGrid = layoutRows.maxOfOrNull { it.size } ?: 1
        val rowCountInGrid = layoutRows.size.coerceAtLeast(1)
        val estSlotWidth = (maxWidth - slotGap * (maxColsInGrid - 1).coerceAtLeast(0)) / maxColsInGrid
        val estSlotHeight = (maxHeight - slotGap * (rowCountInGrid - 1).coerceAtLeast(0)) / rowCountInGrid
        val compactCell = minOf(maxWidth, maxHeight) < 116.dp || minOf(estSlotWidth, estSlotHeight) < 56.dp
        val showSlotLabels = compElements.showTitle && when (effectiveLayoutMode) {
            ComplicationWidgetLayoutMode.HORIZONTAL ->
                isSquaredSlotsStyle || (estSlotWidth >= 48.dp && maxHeight >= 52.dp)
            ComplicationWidgetLayoutMode.VERTICAL ->
                isSquaredSlotsStyle || (maxWidth >= 52.dp && estSlotHeight >= 46.dp)
            ComplicationWidgetLayoutMode.EXPANDED ->
                isSquaredSlotsStyle || activeSlotCount <= 2 || (maxHeight >= 112.dp && maxWidth >= 112.dp)
        }

        if (isSquaredSlotsStyle) {
            val containerPad = if (minOf(maxWidth, maxHeight) < 88.dp) 4.dp else if (compactCell) 6.dp else 8.dp
            val innerGap = 4.dp
            val slotCorner = (outerCorner - containerPad).coerceIn(
                if (compactCell) 6.dp else 10.dp,
                if (compactCell) 12.dp else 16.dp
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(containerPad)
                    .testTag("tile_grid_layout_${tileId}_count_$activeSlotCount")
                    .semantics {
                        contentDescription = "Layout ${effectiveLayoutMode.name.lowercase()} $activeSlotCount slots"
                    },
                verticalArrangement = Arrangement.spacedBy(innerGap)
            ) {
                layoutRows.forEachIndexed { visualRow, rowSlots ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .then(
                                if (visualRow == 0) {
                                    Modifier.testTag("tile_grid_mode_${tileId}_${effectiveLayoutMode.name.lowercase()}")
                                } else {
                                    Modifier
                                }
                            ),
                        horizontalArrangement = Arrangement.spacedBy(innerGap)
                    ) {
                        rowSlots.forEachIndexed { visualCol, slotIndex ->
                            val assignedTileId = slots.getOrNull(slotIndex)
                            val assignedTile = assignedTileId?.let { tilesById[it] }
                            val shape = dynamicSquaredSlotShape(
                                rowIndex = visualRow,
                                rowCount = layoutRows.size,
                                colIndex = visualCol,
                                colCount = rowSlots.size,
                                outer = slotCorner,
                                inner = innerCorner
                            )
                            TileGridSquaredSlotWithCircle(
                                tileId = tileId,
                                slotIndex = slotIndex,
                                assignedTile = assignedTile,
                                slotShape = shape,
                                palette = palette,
                                isDark = isDark,
                                compactCell = compactCell && (rowSlots.size > 1 || layoutRows.size > 1),
                                showIcon = compElements.showIcon,
                                showLabel = showSlotLabels,
                                showEmptyHint = compElements.showSecondaryMeta,
                                innerScale = innerScale,
                                isInteractive = isInteractive,
                                allowConfigureOnEmptyTap = allowConfigureOnEmptyTap,
                                onSlotTileClick = onSlotTileClick,
                                onSlotTileLongClick = onSlotTileLongClick,
                                onConfigureSlots = onConfigureSlots,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )
                        }
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("tile_grid_layout_${tileId}_count_$activeSlotCount")
                    .semantics {
                        contentDescription = "Layout ${effectiveLayoutMode.name.lowercase()} $activeSlotCount slots"
                    },
                verticalArrangement = Arrangement.spacedBy(slotGap)
            ) {
                layoutRows.forEachIndexed { visualRow, rowSlots ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .then(
                                if (visualRow == 0) {
                                    Modifier.testTag("tile_grid_mode_${tileId}_${effectiveLayoutMode.name.lowercase()}")
                                } else {
                                    Modifier
                                }
                            ),
                        horizontalArrangement = Arrangement.spacedBy(slotGap)
                    ) {
                        rowSlots.forEachIndexed { visualCol, slotIndex ->
                            val assignedTileId = slots.getOrNull(slotIndex)
                            val assignedTile = assignedTileId?.let { tilesById[it] }
                            val slotOuterCorner = rememberSplitQuadrantOuterCornerDp(
                                tileId = tileId,
                                isActive = assignedTile?.state == TileState.ACTIVE,
                                fallbackCornerDp = cornerDp
                            )
                            val slotInnerCorner = minOf(4.dp, slotOuterCorner)
                            val slotShape = dynamicSlotShape(
                                rowIndex = visualRow,
                                rowCount = layoutRows.size,
                                colIndex = visualCol,
                                colCount = rowSlots.size,
                                outer = slotOuterCorner,
                                inner = slotInnerCorner
                            )

                            TileGridQuadrantSlot(
                                tileId = tileId,
                                slotIndex = slotIndex,
                                assignedTile = assignedTile,
                                shape = slotShape,
                                accentColor = accentColor,
                                inactiveTrackColor = inactiveTrackColor,
                                largeTileStyle = largeTileStyle,
                                isDark = isDark,
                                compactCell = compactCell && (rowSlots.size > 1 || layoutRows.size > 1),
                                showIcon = compElements.showIcon,
                                showLabel = showSlotLabels,
                                showEmptyHint = compElements.showSecondaryMeta,
                                innerScale = innerScale,
                                isInteractive = isInteractive,
                                allowConfigureOnEmptyTap = allowConfigureOnEmptyTap,
                                onSlotTileClick = onSlotTileClick,
                                onSlotTileLongClick = onSlotTileLongClick,
                                onConfigureSlots = onConfigureSlots,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )
                        }
                    }
                }
            }
        }

        // Visual feedback overlay for edit-mode 2-second drag-and-hold adding engine
        val clampedHold = dragHoldProgress.coerceIn(0f, 1f)
        if (clampedHold > 0.001f) {
            val scheme = MaterialTheme.colorScheme
            val ringColor = palette.primaryFill
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(outerShape)
                    .background(scheme.surface.copy(alpha = 0.72f))
                    .border(
                        width = 2.5.dp,
                        color = ringColor,
                        shape = outerShape
                    )
                    .testTag("tile_grid_drag_hold_overlay_$tileId"),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(6.dp)
                ) {
                    Box(
                        modifier = Modifier.size(if (compactCell) 34.dp else 44.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val strokeW = (if (compactCell) 3.dp else 4.dp).toPx()
                            val inset = strokeW / 2f
                            val arcSize = Size(size.width - strokeW, size.height - strokeW)
                            drawArc(
                                color = ringColor.copy(alpha = 0.22f),
                                startAngle = -90f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = arcSize,
                                style = Stroke(width = strokeW, cap = StrokeCap.Round)
                            )
                            drawArc(
                                color = ringColor,
                                startAngle = -90f,
                                sweepAngle = 360f * clampedHold,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = arcSize,
                                style = Stroke(width = strokeW, cap = StrokeCap.Round)
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Hold to add tile",
                            tint = ringColor,
                            modifier = Modifier.size(if (compactCell) 16.dp else 20.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(percent = 50),
                        color = ringColor
                    ) {
                        Text(
                            text = dragHoldTileLabel?.takeIf { it.isNotBlank() }?.let { "Hold • $it" } ?: "Hold to add",
                            fontSize = if (compactCell) 8.5.sp else 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.onFillColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false)),
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun dynamicSlotShape(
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

private fun dynamicSquaredSlotShape(
    rowIndex: Int,
    rowCount: Int,
    colIndex: Int,
    colCount: Int,
    outer: Dp,
    inner: Dp
): RoundedCornerShape {
    // Keep concentric outer corners with crisp inner corners when multiple slots meet
    val isTop = rowIndex == 0
    val isBottom = rowIndex == rowCount - 1
    val isStart = colIndex == 0
    val isEnd = colIndex == colCount - 1
    val innerVal = if (rowCount == 1 && colCount == 1) outer else maxOf(inner, outer * 0.55f)
    return RoundedCornerShape(
        topStart = if (isTop && isStart) outer else innerVal,
        topEnd = if (isTop && isEnd) outer else innerVal,
        bottomStart = if (isBottom && isStart) outer else innerVal,
        bottomEnd = if (isBottom && isEnd) outer else innerVal
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TileGridQuadrantSlot(
    tileId: String,
    slotIndex: Int,
    assignedTile: QsTileModel?,
    shape: RoundedCornerShape,
    accentColor: Color,
    inactiveTrackColor: Color,
    largeTileStyle: LargeTileCustomStyle?,
    isDark: Boolean,
    compactCell: Boolean,
    showIcon: Boolean,
    showLabel: Boolean,
    showEmptyHint: Boolean,
    innerScale: Float,
    isInteractive: Boolean,
    allowConfigureOnEmptyTap: Boolean,
    onSlotTileClick: (QsTileModel) -> Unit,
    onSlotTileLongClick: (QsTileModel) -> Unit,
    onConfigureSlots: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (assignedTile == null) {
        val emptyStyle = rememberSplitQuadrantSlotStyle(
            state = TileState.INACTIVE,
            accentColor = accentColor,
            inactiveTrackColor = inactiveTrackColor,
            largeTileStyle = largeTileStyle,
            isDark = isDark,
            isEmptySlot = true
        )
        val emptyInteractionSource = remember { MutableInteractionSource() }
        val emptyClickable = isInteractive && allowConfigureOnEmptyTap
        // Active but unassigned slot: no one-tap settings action outside edit mode
        Box(
            modifier = modifier
                .qsTilePressAnimation(
                    interactionSource = emptyInteractionSource,
                    enabled = emptyClickable
                )
                .splitQuadrantTileSurface(style = emptyStyle, shape = shape)
                .qsTileRippleEffect(
                    interactionSource = emptyInteractionSource,
                    enabled = emptyClickable,
                    rippleShape = if (emptyStyle.renderShapeBg) shape else null,
                    rippleColor = emptyStyle.contentColor
                )
                .then(
                    if (emptyClickable) {
                        Modifier.combinedClickable(
                            interactionSource = emptyInteractionSource,
                            indication = null,
                            onClick = onConfigureSlots,
                            onLongClick = {}
                        )
                    } else {
                        Modifier
                    }
                )
                .testTag("tile_grid_empty_slot_${tileId}_$slotIndex")
                .semantics {
                    contentDescription = "Empty slot ${slotIndex + 1}"
                },
            contentAlignment = Alignment.Center
        ) {
            if (showEmptyHint) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        tint = emptyStyle.contentColor,
                        modifier = Modifier.size(((if (compactCell) 16f else 20f) * innerScale).coerceIn(13f, 26f).dp)
                    )
                    if (showLabel) {
                        Text(
                            text = "Slot ${slotIndex + 1}",
                            fontSize = (9f * innerScale).coerceIn(8f, 12f).sp,
                            fontWeight = FontWeight.Medium,
                            color = emptyStyle.contentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                        )
                    }
                }
            }
        }
        return
    }

    val isTileOn = assignedTile.state == TileState.ACTIVE
    val isUnavailable = assignedTile.state == TileState.UNAVAILABLE
    val slotStyle = rememberSplitQuadrantSlotStyle(
        state = assignedTile.state,
        accentColor = accentColor,
        inactiveTrackColor = inactiveTrackColor,
        largeTileStyle = largeTileStyle,
        isDark = isDark,
        isEmptySlot = false
    )
    val iconBackdrop = rememberSplitQuadrantIconBackdropConfig(tileId)
    val slotInteractionSource = remember { MutableInteractionSource() }
    val slotInteractive = isInteractive && !isUnavailable

    val isThirdParty = assignedTile.isExternal ||
        assignedTile.category == TileCategory.THIRD_PARTY ||
        assignedTile.category == TileCategory.EXTERNAL ||
        assignedTile.id.contains("/")
    val iconVector = QsTileIconHelper.getTileImageVector(assignedTile)

    Box(
        modifier = modifier
            .qsTilePressAnimation(
                interactionSource = slotInteractionSource,
                enabled = slotInteractive
            )
            .splitQuadrantTileSurface(style = slotStyle, shape = shape)
            .qsTileRippleEffect(
                interactionSource = slotInteractionSource,
                enabled = slotInteractive,
                rippleShape = if (slotStyle.renderShapeBg) shape else null,
                rippleColor = slotStyle.contentColor
            )
            .then(
                if (isInteractive) {
                    Modifier.combinedClickable(
                        interactionSource = slotInteractionSource,
                        indication = null,
                        enabled = !isUnavailable,
                        onClick = { onSlotTileClick(assignedTile) },
                        onLongClick = { onSlotTileLongClick(assignedTile) }
                    )
                } else {
                    Modifier
                }
            )
            .padding(horizontal = if (compactCell) 4.dp else 6.dp, vertical = if (compactCell) 4.dp else 6.dp)
            .testTag("tile_grid_slot_${tileId}_$slotIndex")
            .semantics {
                contentDescription = "${assignedTile.label}, ${if (isTileOn) "On" else "Off"}"
            },
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (compactCell) 2.dp else 3.dp, Alignment.CenterVertically)
        ) {
            if (showIcon) {
                val iconSizeDp = ((if (compactCell) 16f else 20f) * innerScale).coerceIn(13f, 28f).dp
                val resolvedIconTint = if (iconBackdrop.enabled) {
                    resolveTileIconBgForegroundTint(
                        iconBgEnabled = true,
                        iconBgStyle = iconBackdrop.style,
                        baseFgColor = slotStyle.contentColor,
                        gradientStart = slotStyle.primaryThemeColor,
                        gradientEnd = slotStyle.tertiaryThemeColor,
                        isDark = isDark,
                        isActive = isTileOn
                    )
                } else {
                    slotStyle.contentColor
                }
                val renderIcon: @Composable (Color) -> Unit = { tint ->
                    if (isThirdParty) {
                        val pkg = assignedTile.packageName ?: if (assignedTile.id.contains("/")) assignedTile.id.substringBefore('/') else null
                        val cls = assignedTile.serviceClassName ?: if (assignedTile.id.contains("/")) assignedTile.id.substringAfter('/') else null
                        ExternalTileIcon(
                            packageName = pkg,
                            serviceClassName = cls,
                            tintColor = tint,
                            contentDescription = assignedTile.label,
                            fallbackDrawable = assignedTile.externalDrawable,
                            modifier = Modifier.size(iconSizeDp)
                        )
                    } else {
                        Icon(
                            imageVector = iconVector,
                            contentDescription = null,
                            tint = tint,
                            modifier = Modifier.size(iconSizeDp)
                        )
                    }
                }
                if (iconBackdrop.enabled) {
                    val backdropSize = (iconSizeDp * 1.44f).coerceIn(22.dp, 40.dp)
                    Box(
                        modifier = Modifier.tileIconBackdropModifier(
                            enabled = true,
                            size = backdropSize,
                            shape = iconBackdrop.shape,
                            style = iconBackdrop.style,
                            fgColor = slotStyle.contentColor,
                            gradientStart = slotStyle.primaryThemeColor,
                            gradientEnd = slotStyle.tertiaryThemeColor,
                            isDark = isDark,
                            isActive = isTileOn
                        ),
                        contentAlignment = Alignment.Center
                    ) {
                        renderIcon(resolvedIconTint)
                    }
                } else {
                    renderIcon(resolvedIconTint)
                }
            }
            if (showLabel) {
                Text(
                    text = assignedTile.label,
                    fontSize = (9.5f * innerScale).coerceIn(8f, 13f).sp,
                    lineHeight = (10.5f * innerScale).sp,
                    fontWeight = if (isTileOn) FontWeight.Bold else FontWeight.SemiBold,
                    color = slotStyle.contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TileGridSquaredSlotWithCircle(
    tileId: String,
    slotIndex: Int,
    assignedTile: QsTileModel?,
    slotShape: RoundedCornerShape,
    palette: ComplicationWidgetPalette,
    isDark: Boolean,
    compactCell: Boolean,
    showIcon: Boolean,
    showLabel: Boolean,
    showEmptyHint: Boolean,
    innerScale: Float,
    isInteractive: Boolean,
    allowConfigureOnEmptyTap: Boolean,
    onSlotTileClick: (QsTileModel) -> Unit,
    onSlotTileLongClick: (QsTileModel) -> Unit,
    onConfigureSlots: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val slotPadHorizontal = if (compactCell) 3.dp else 5.dp
    val slotPadVertical = if (compactCell) 4.dp else 5.dp

    // Pure flat Material 3 tonal surface tokens (zero borders, zero translucent washes)
    val inactiveSlotBg = scheme.surfaceContainerHigh
    val inactiveCircleBg = if (isDark) {
        lerp(scheme.surfaceContainerHigh, scheme.onSurface, 0.11f)
    } else {
        scheme.surfaceContainerLowest
    }
    val unavailableCircleBg = if (isDark) {
        lerp(scheme.surfaceContainerHigh, scheme.onSurface, 0.05f)
    } else {
        scheme.surfaceContainer
    }
    val activeSlotTargetBg = if (palette.primaryFill == scheme.primary) {
        scheme.primaryContainer
    } else {
        lerp(scheme.surfaceContainerHigh, palette.primaryFill, if (isDark) 0.24f else 0.18f)
    }
    val activeLabelColor = if (palette.primaryFill == scheme.primary) {
        scheme.onPrimaryContainer
    } else {
        scheme.onSurface
    }

    if (assignedTile == null) {
        BoxWithConstraints(
            modifier = modifier
                .clip(slotShape)
                .background(inactiveSlotBg)
                .then(
                    if (isInteractive && allowConfigureOnEmptyTap) {
                        Modifier.combinedClickable(
                            onClick = onConfigureSlots,
                            onLongClick = {}
                        )
                    } else Modifier
                )
                .padding(horizontal = slotPadHorizontal, vertical = slotPadVertical)
                .testTag("tile_grid_empty_slot_${tileId}_$slotIndex")
                .semantics {
                    contentDescription = "Empty slot ${slotIndex + 1}"
                },
            contentAlignment = Alignment.Center
        ) {
            val availableCircleSpace = minOf(maxWidth, (maxHeight - if (compactCell) 12.dp else 14.dp).coerceAtLeast(18.dp))
            val circleSize = ((availableCircleSpace * 0.74f).value * innerScale).coerceIn(18f, 44f).dp
            if (showEmptyHint) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(circleSize)
                                .aspectRatio(1f)
                                .clip(CircleShape)
                                .background(inactiveCircleBg)
                                .testTag("tile_grid_circle_tile_${tileId}_$slotIndex"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                tint = scheme.onSurfaceVariant,
                                modifier = Modifier.size((circleSize.value * 0.5f).dp)
                            )
                        }
                    }
                    if (showLabel) {
                        Text(
                            text = "Slot ${slotIndex + 1}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = ((if (compactCell) 8f else 9.5f) * innerScale).coerceIn(7.5f, 12.5f).sp,
                                lineHeight = ((if (compactCell) 9f else 10.5f) * innerScale).sp,
                                fontWeight = FontWeight.Medium,
                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                            ),
                            color = scheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("tile_grid_slot_label_${tileId}_$slotIndex")
                        )
                    }
                }
            }
        }
        return
    }

    val isTileOn = assignedTile.state == TileState.ACTIVE
    val isUnavailable = assignedTile.state == TileState.UNAVAILABLE

    val circleBg by animateColorAsState(
        targetValue = when {
            isTileOn -> palette.primaryFill
            isUnavailable -> unavailableCircleBg
            else -> inactiveCircleBg
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "squaredCircleBg_$slotIndex"
    )
    val circleIconTint by animateColorAsState(
        targetValue = when {
            isTileOn -> palette.onFillColor
            isUnavailable -> scheme.onSurfaceVariant.copy(alpha = 0.45f)
            else -> scheme.onSurface
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "squaredCircleIcon_$slotIndex"
    )
    val slotBg by animateColorAsState(
        targetValue = if (isTileOn) activeSlotTargetBg else inactiveSlotBg,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "squaredSlotBg_$slotIndex"
    )
    val labelColor by animateColorAsState(
        targetValue = when {
            isTileOn -> activeLabelColor
            isUnavailable -> scheme.onSurfaceVariant.copy(alpha = 0.5f)
            else -> scheme.onSurfaceVariant
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "squaredLabelColor_$slotIndex"
    )

    val iconVector = QsTileIconHelper.getTileImageVector(assignedTile)

    BoxWithConstraints(
        modifier = modifier
            .clip(slotShape)
            .background(slotBg)
            .then(
                if (isInteractive) {
                    Modifier.combinedClickable(
                        onClick = { onSlotTileClick(assignedTile) },
                        onLongClick = { onSlotTileLongClick(assignedTile) }
                    )
                } else Modifier
            )
            .padding(horizontal = slotPadHorizontal, vertical = slotPadVertical)
            .testTag("tile_grid_slot_${tileId}_$slotIndex")
            .semantics {
                contentDescription = "${assignedTile.label}, ${if (isTileOn) "On" else "Off"}"
            },
        contentAlignment = Alignment.Center
    ) {
        val availableCircleSpace = minOf(maxWidth, (maxHeight - if (compactCell) 12.dp else 14.dp).coerceAtLeast(18.dp))
        val circleSize = ((availableCircleSpace * 0.78f).value * innerScale).coerceIn(20f, 46f).dp
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            if (showIcon) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(circleSize)
                            .aspectRatio(1f)
                            .clip(CircleShape)
                            .background(circleBg)
                            .testTag("tile_grid_circle_tile_${tileId}_$slotIndex"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = iconVector,
                            contentDescription = null,
                            tint = circleIconTint,
                            modifier = Modifier.size((circleSize.value * 0.52f).dp)
                        )
                    }
                }
            }
            if (showLabel) {
                Text(
                    text = assignedTile.label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = ((if (compactCell) 8.5f else 10f) * innerScale).coerceIn(8f, 13f).sp,
                        lineHeight = ((if (compactCell) 9.5f else 11f) * innerScale).sp,
                        fontWeight = if (isTileOn) FontWeight.SemiBold else FontWeight.Medium,
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    ),
                    color = labelColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tile_grid_slot_label_${tileId}_$slotIndex")
                )
            }
        }
    }
}
