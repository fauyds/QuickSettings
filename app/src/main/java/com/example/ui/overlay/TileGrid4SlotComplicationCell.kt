package com.example.ui.overlay

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import com.example.model.TileGridComplicationConfig
import com.example.model.TileGridComplicationStyle
import com.example.model.TileState
import com.example.system.ComplicationDataHub
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.tile.QsTileIconHelper

/**
 * 2x2 split-square "4-Slot Tile Grid" complication cell.
 *
 * Renders up to 4 interactive QS tile quadrants inside a single complication footprint:
 * - Active assigned slots display the bound QS tile's live active/inactive state, icon, and label,
 *   and dispatch real tile taps via [onSlotTileClick].
 * - Active empty slots display a subtle '+' affordance that opens the slot configurator via [onConfigureSlots].
 * - Inactive/disabled slots (when activeSlotCount < 4) render a clean recessed placeholder that
 *   preserves the balanced 2x2 geometry without clutter.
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
    onSlotTileClick: (QsTileModel) -> Unit = {},
    onSlotTileLongClick: (QsTileModel) -> Unit = {},
    onConfigureSlots: () -> Unit = {},
    onClick: () -> Unit = {},
    onLongClick: () -> Unit = {},
    configOverride: TileGridComplicationConfig? = null,
    modifier: Modifier = Modifier
) {
    val snapshot by ComplicationDataHub.snapshot.collectAsState()
    val config = configOverride ?: snapshot.tileGridConfigFor(tile.id)
    val tilesById = remember(allTiles) { allTiles.associateBy { it.id } }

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
            onSlotTileClick = onSlotTileClick,
            onSlotTileLongClick = onSlotTileLongClick,
            onConfigureSlots = onConfigureSlots,
            onNonInteractiveClick = onClick,
            onLongClick = onLongClick,
            modifier = Modifier.size(width = cardW, height = cardH)
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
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
    onSlotTileClick: (QsTileModel) -> Unit = {},
    onSlotTileLongClick: (QsTileModel) -> Unit = {},
    onConfigureSlots: () -> Unit = {},
    onNonInteractiveClick: () -> Unit = {},
    onLongClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val palette = rememberComplicationWidgetPalette(
        accentColor = accentColor,
        inactiveTrackColor = inactiveTrackColor,
        largeTileStyle = largeTileStyle,
        isDark = isDark,
        isActive = false
    )

    val outerCorner = cornerDp.coerceIn(10f, 28f).dp
    val innerCorner = 4.dp
    val slotGap = 4.dp
    val activeSlotCount = config.normalizedSlotCount
    val slots = config.normalizedSlots

    val baseClickModifier = if (!isInteractive) {
        Modifier.combinedClickable(
            onClick = onNonInteractiveClick,
            onLongClick = onLongClick
        )
    } else {
        Modifier
    }

    val isSquaredSlotsStyle = config.style == TileGridComplicationStyle.SQUARED_SLOTS_CIRCLE
    val outerShape = RoundedCornerShape(outerCorner)
    val flatOuterSurface = MaterialTheme.colorScheme.surfaceContainer

    BoxWithConstraints(
        modifier = modifier
            .clip(outerShape)
            .then(
                if (isSquaredSlotsStyle) {
                    Modifier.background(flatOuterSurface, outerShape)
                } else {
                    Modifier
                }
            )
            .then(baseClickModifier)
            .testTag("tile_grid_4_slot_cell_$tileId")
            .semantics {
                contentDescription = "4-Slot Tile Grid, ${config.assignedActiveCount} of $activeSlotCount slots assigned"
            }
    ) {
        val compactCell = minOf(maxWidth, maxHeight) < 116.dp
        val showSlotLabels = maxHeight >= 112.dp && maxWidth >= 112.dp

        if (isSquaredSlotsStyle) {
            val containerPad = if (compactCell) 6.dp else 8.dp
            val innerGap = 4.dp
            val slotCorner = (outerCorner - containerPad).coerceIn(
                if (compactCell) 8.dp else 10.dp,
                if (compactCell) 12.dp else 16.dp
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(containerPad),
                verticalArrangement = Arrangement.spacedBy(innerGap)
            ) {
                for (rowIndex in 0..1) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(innerGap)
                    ) {
                        for (colIndex in 0..1) {
                            val slotIndex = rowIndex * 2 + colIndex
                            val isSlotActive = slotIndex < activeSlotCount
                            val assignedTileId = if (isSlotActive) slots.getOrNull(slotIndex) else null
                            val assignedTile = assignedTileId?.let { tilesById[it] }

                            TileGridSquaredSlotWithCircle(
                                tileId = tileId,
                                slotIndex = slotIndex,
                                isSlotActive = isSlotActive,
                                assignedTile = assignedTile,
                                slotCorner = slotCorner,
                                palette = palette,
                                isDark = isDark,
                                compactCell = compactCell,
                                isInteractive = isInteractive,
                                onSlotTileClick = onSlotTileClick,
                                onSlotTileLongClick = onSlotTileLongClick,
                                onConfigureSlots = onConfigureSlots,
                                onCardLongClick = onLongClick,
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
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(slotGap)
            ) {
                for (rowIndex in 0..1) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(slotGap)
                    ) {
                        for (colIndex in 0..1) {
                            val slotIndex = rowIndex * 2 + colIndex
                            val slotShape = quadrantShape(
                                rowIndex = rowIndex,
                                colIndex = colIndex,
                                outer = outerCorner,
                                inner = innerCorner
                            )
                            val isSlotActive = slotIndex < activeSlotCount
                            val assignedTileId = if (isSlotActive) slots.getOrNull(slotIndex) else null
                            val assignedTile = assignedTileId?.let { tilesById[it] }

                            TileGridQuadrantSlot(
                                tileId = tileId,
                                slotIndex = slotIndex,
                                isSlotActive = isSlotActive,
                                assignedTile = assignedTile,
                                shape = slotShape,
                                palette = palette,
                                compactCell = compactCell,
                                showLabel = showSlotLabels,
                                isInteractive = isInteractive,
                                onSlotTileClick = onSlotTileClick,
                                onSlotTileLongClick = onSlotTileLongClick,
                                onConfigureSlots = onConfigureSlots,
                                onCardLongClick = onLongClick,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun quadrantShape(
    rowIndex: Int,
    colIndex: Int,
    outer: Dp,
    inner: Dp
): RoundedCornerShape = RoundedCornerShape(
    topStart = if (rowIndex == 0 && colIndex == 0) outer else inner,
    topEnd = if (rowIndex == 0 && colIndex == 1) outer else inner,
    bottomStart = if (rowIndex == 1 && colIndex == 0) outer else inner,
    bottomEnd = if (rowIndex == 1 && colIndex == 1) outer else inner
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TileGridQuadrantSlot(
    tileId: String,
    slotIndex: Int,
    isSlotActive: Boolean,
    assignedTile: QsTileModel?,
    shape: RoundedCornerShape,
    palette: ComplicationWidgetPalette,
    compactCell: Boolean,
    showLabel: Boolean,
    isInteractive: Boolean,
    onSlotTileClick: (QsTileModel) -> Unit,
    onSlotTileLongClick: (QsTileModel) -> Unit,
    onConfigureSlots: () -> Unit,
    onCardLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!isSlotActive) {
        // Inactive / removed slot: clean, recessed placeholder maintaining 2x2 balance
        Box(
            modifier = modifier
                .clip(shape)
                .background(palette.containerBg.copy(alpha = 0.28f))
                .border(
                    width = 1.dp,
                    color = palette.subtitleColor.copy(alpha = 0.14f),
                    shape = shape
                )
                .then(
                    if (isInteractive) {
                        Modifier.combinedClickable(
                            onClick = onConfigureSlots,
                            onLongClick = onCardLongClick
                        )
                    } else {
                        Modifier
                    }
                )
                .testTag("tile_grid_inactive_slot_${tileId}_$slotIndex")
                .semantics {
                    contentDescription = "Slot ${slotIndex + 1} inactive"
                }
        )
        return
    }

    if (assignedTile == null) {
        // Active but unassigned slot: tap opens slot configurator
        Box(
            modifier = modifier
                .clip(shape)
                .background(palette.containerBg.copy(alpha = 0.68f))
                .border(
                    width = 1.dp,
                    color = palette.primaryFill.copy(alpha = 0.28f),
                    shape = shape
                )
                .then(
                    if (isInteractive) {
                        Modifier.combinedClickable(
                            onClick = onConfigureSlots,
                            onLongClick = onCardLongClick
                        )
                    } else {
                        Modifier
                    }
                )
                .testTag("tile_grid_empty_slot_${tileId}_$slotIndex")
                .semantics {
                    contentDescription = "Empty slot ${slotIndex + 1}, tap to assign tile"
                },
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null,
                    tint = palette.subtitleColor.copy(alpha = 0.78f),
                    modifier = Modifier.size(if (compactCell) 16.dp else 20.dp)
                )
                if (showLabel) {
                    Text(
                        text = "Slot ${slotIndex + 1}",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Medium,
                        color = palette.subtitleColor.copy(alpha = 0.75f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                    )
                }
            }
        }
        return
    }

    val isTileOn = assignedTile.state == TileState.ACTIVE
    val isUnavailable = assignedTile.state == TileState.UNAVAILABLE

    val bgColor by animateColorAsState(
        targetValue = when {
            isTileOn -> palette.primaryFill
            isUnavailable -> palette.containerBg.copy(alpha = 0.55f)
            else -> palette.containerBg
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "quadrantBg_$slotIndex"
    )
    val contentColor by animateColorAsState(
        targetValue = when {
            isTileOn -> palette.onFillColor
            isUnavailable -> palette.subtitleColor.copy(alpha = 0.5f)
            else -> palette.titleColor
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "quadrantContent_$slotIndex"
    )

    val iconVector = QsTileIconHelper.getTileImageVector(assignedTile)

    Box(
        modifier = modifier
            .clip(shape)
            .background(bgColor)
            .then(
                if (!isTileOn && palette.containerOutlineColor != null) {
                    Modifier.border(
                        width = palette.containerOutlineWidth,
                        color = palette.containerOutlineColor,
                        shape = shape
                    )
                } else {
                    Modifier
                }
            )
            .then(
                if (isInteractive) {
                    Modifier.combinedClickable(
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
            Icon(
                imageVector = iconVector,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(if (compactCell) 16.dp else 20.dp)
            )
            if (showLabel) {
                Text(
                    text = assignedTile.label,
                    fontSize = 9.5.sp,
                    lineHeight = 10.5.sp,
                    fontWeight = if (isTileOn) FontWeight.Bold else FontWeight.SemiBold,
                    color = contentColor,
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
    isSlotActive: Boolean,
    assignedTile: QsTileModel?,
    slotCorner: Dp,
    palette: ComplicationWidgetPalette,
    isDark: Boolean,
    compactCell: Boolean,
    isInteractive: Boolean,
    onSlotTileClick: (QsTileModel) -> Unit,
    onSlotTileLongClick: (QsTileModel) -> Unit,
    onConfigureSlots: () -> Unit,
    onCardLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val slotShape = RoundedCornerShape(slotCorner)
    val slotPadHorizontal = if (compactCell) 3.dp else 5.dp
    val slotPadVertical = if (compactCell) 4.dp else 5.dp

    // Pure flat Material 3 tonal surface tokens (zero borders, zero translucent washes)
    val inactiveSlotBg = scheme.surfaceContainerHigh
    val disabledSlotBg = lerp(scheme.surfaceContainer, scheme.surfaceContainerHigh, 0.35f)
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

    if (!isSlotActive) {
        BoxWithConstraints(
            modifier = modifier
                .clip(slotShape)
                .background(disabledSlotBg)
                .then(
                    if (isInteractive) {
                        Modifier.combinedClickable(
                            onClick = onConfigureSlots,
                            onLongClick = onCardLongClick
                        )
                    } else Modifier
                )
                .padding(horizontal = slotPadHorizontal, vertical = slotPadVertical)
                .testTag("tile_grid_inactive_slot_${tileId}_$slotIndex")
                .semantics {
                    contentDescription = "Slot ${slotIndex + 1} inactive"
                },
            contentAlignment = Alignment.Center
        ) {
            val availableCircleSpace = minOf(maxWidth, (maxHeight - if (compactCell) 12.dp else 14.dp).coerceAtLeast(18.dp))
            val circleSize = (availableCircleSpace * 0.68f).coerceIn(16.dp, 36.dp)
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
                            .background(inactiveSlotBg)
                    )
                }
                Text(
                    text = "Off",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = if (compactCell) 8.sp else 9.5.sp,
                        lineHeight = if (compactCell) 9.sp else 10.5.sp,
                        fontWeight = FontWeight.Medium,
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    ),
                    color = scheme.onSurfaceVariant.copy(alpha = 0.45f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tile_grid_slot_label_${tileId}_$slotIndex")
                )
            }
        }
        return
    }

    if (assignedTile == null) {
        BoxWithConstraints(
            modifier = modifier
                .clip(slotShape)
                .background(inactiveSlotBg)
                .then(
                    if (isInteractive) {
                        Modifier.combinedClickable(
                            onClick = onConfigureSlots,
                            onLongClick = onCardLongClick
                        )
                    } else Modifier
                )
                .padding(horizontal = slotPadHorizontal, vertical = slotPadVertical)
                .testTag("tile_grid_empty_slot_${tileId}_$slotIndex")
                .semantics {
                    contentDescription = "Empty slot ${slotIndex + 1}, tap to assign tile"
                },
            contentAlignment = Alignment.Center
        ) {
            val availableCircleSpace = minOf(maxWidth, (maxHeight - if (compactCell) 12.dp else 14.dp).coerceAtLeast(18.dp))
            val circleSize = (availableCircleSpace * 0.74f).coerceIn(18.dp, 40.dp)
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
                Text(
                    text = "Slot ${slotIndex + 1}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = if (compactCell) 8.sp else 9.5.sp,
                        lineHeight = if (compactCell) 9.sp else 10.5.sp,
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
        val circleSize = (availableCircleSpace * 0.78f).coerceIn(20.dp, 42.dp)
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
            Text(
                text = assignedTile.label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = if (compactCell) 8.5.sp else 10.sp,
                    lineHeight = if (compactCell) 9.5.sp else 11.sp,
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
