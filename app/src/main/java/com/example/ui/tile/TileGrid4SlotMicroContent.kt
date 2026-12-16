package com.example.ui.tile

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.example.model.QsTileModel
import com.example.model.TileCategory
import com.example.model.TileGridComplicationStyle
import com.example.model.isTileGrid4SlotComplicationId
import com.example.system.ComplicationDataHub
import com.example.system.ComplicationSnapshot
import com.example.ui.theme.ExpressiveMotion
import com.example.ui.theme.ExpressiveTheme
import com.example.ui.theme.SegmentedButtonShapes
import com.example.ui.theme.rememberExpressivePressProgress

@Composable
internal fun TileGrid4SlotMicroContent(
    instanceId: String,
    snapshot: ComplicationSnapshot,
    allTiles: List<QsTileModel>,
    onDismiss: () -> Unit
) {
    val config = snapshot.tileGridConfigFor(instanceId)
    val activeSlotCount = config.normalizedSlotCount
    val slots = config.normalizedSlots
    var selectedSlot by remember(instanceId) { mutableIntStateOf(0) }
    var searchQuery by remember(instanceId) { mutableStateOf("") }

    LaunchedEffect(activeSlotCount) {
        if (selectedSlot >= activeSlotCount) {
            selectedSlot = (activeSlotCount - 1).coerceAtLeast(0)
        }
    }

    val tilesById = remember(allTiles) { allTiles.associateBy { it.id } }
    val assignableTiles = remember(allTiles, searchQuery) {
        val q = searchQuery.trim().lowercase()
        allTiles.filter { candidate ->
            !isTileGrid4SlotComplicationId(candidate.id) &&
                candidate.category != TileCategory.WIDGET &&
                (q.isEmpty() ||
                    candidate.label.lowercase().contains(q) ||
                    candidate.subtitle.lowercase().contains(q) ||
                    candidate.id.lowercase().contains(q))
        }
    }

    // Card 1: Active Slot Count Selector (1..4)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 4.dp, bottomEnd = 4.dp),
        color = ExpressiveTheme.colors.cardSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Active Slots",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${config.assignedActiveCount} of $activeSlotCount slots assigned",
                        fontSize = 11.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                for (count in 1..4) {
                    val isSelected = activeSlotCount == count
                    val interactionSource = remember { MutableInteractionSource() }
                    val pressProgress = rememberExpressivePressProgress(interactionSource)
                    val segScale = lerp(1f, 0.93f, pressProgress).coerceIn(0.84f, 1.07f)
                    val shape = SegmentedButtonShapes.animateShape(
                        index = count - 1,
                        count = 4,
                        isSelected = isSelected,
                        pressProgress = pressProgress,
                        pressedCorner = 10.dp
                    )
                    val bgColor by animateColorAsState(
                        targetValue = if (isSelected) {
                            ExpressiveTheme.colors.selectorSelected
                        } else {
                            ExpressiveTheme.colors.nestedElementSurface
                        },
                        animationSpec = ExpressiveMotion.effectsFast(),
                        label = "slotCountBg_$count"
                    )
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .graphicsLayer {
                                scaleX = segScale
                                scaleY = segScale
                            }
                            .clip(shape)
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null
                            ) {
                                ComplicationDataHub.setTileGridSlotCount(instanceId, count)
                            }
                            .testTag("tile_grid_slot_count_$count"),
                        shape = shape,
                        color = bgColor
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "$count ${if (count == 1) "Slot" else "Slots"}",
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Grid Style",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                val styles = TileGridComplicationStyle.entries
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    styles.forEachIndexed { idx, styleOption ->
                        val isSelected = config.style == styleOption
                        val interactionSource = remember { MutableInteractionSource() }
                        val pressProgress = rememberExpressivePressProgress(interactionSource)
                        val segScale = lerp(1f, 0.93f, pressProgress).coerceIn(0.84f, 1.07f)
                        val shape = SegmentedButtonShapes.animateShape(
                            index = idx,
                            count = styles.size,
                            isSelected = isSelected,
                            pressProgress = pressProgress,
                            pressedCorner = 10.dp
                        )
                        val bgColor by animateColorAsState(
                            targetValue = if (isSelected) {
                                ExpressiveTheme.colors.selectorSelected
                            } else {
                                ExpressiveTheme.colors.nestedElementSurface
                            },
                            animationSpec = ExpressiveMotion.effectsFast(),
                            label = "gridStyleBg_${styleOption.id}"
                        )
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .graphicsLayer {
                                    scaleX = segScale
                                    scaleY = segScale
                                }
                                .clip(shape)
                                .clickable(
                                    interactionSource = interactionSource,
                                    indication = null
                                ) {
                                    ComplicationDataHub.setTileGridStyle(instanceId, styleOption)
                                }
                                .testTag("tile_grid_style_${styleOption.id}"),
                            shape = shape,
                            color = bgColor
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 8.dp)
                            ) {
                                Text(
                                    text = styleOption.label,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
                Text(
                    text = config.style.description,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    // Card 2: Interactive 2x2 Quadrant Selector
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(4.dp),
        color = ExpressiveTheme.colors.cardSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Tap a Slot to Configure",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                for (rowIdx in 0..1) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        for (colIdx in 0..1) {
                            val slotIndex = rowIdx * 2 + colIdx
                            val isActive = slotIndex < activeSlotCount
                            val isSelected = isActive && selectedSlot == slotIndex
                            val assignedTile = if (isActive) slots.getOrNull(slotIndex)?.let { tilesById[it] } else null
                            val shape = RoundedCornerShape(
                                topStart = if (rowIdx == 0 && colIdx == 0) 16.dp else 4.dp,
                                topEnd = if (rowIdx == 0 && colIdx == 1) 16.dp else 4.dp,
                                bottomStart = if (rowIdx == 1 && colIdx == 0) 16.dp else 4.dp,
                                bottomEnd = if (rowIdx == 1 && colIdx == 1) 16.dp else 4.dp
                            )
                            val slotBg by animateColorAsState(
                                targetValue = when {
                                    !isActive -> ExpressiveTheme.colors.nestedElementSurface.copy(alpha = 0.42f)
                                    isSelected -> ExpressiveTheme.colors.buttonPrimary.copy(alpha = 0.16f)
                                    else -> ExpressiveTheme.colors.nestedElementSurface
                                },
                                animationSpec = ExpressiveMotion.effectsFast(),
                                label = "editorSlotBg_$slotIndex"
                            )

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 66.dp)
                                    .clip(shape)
                                    .background(slotBg)
                                    .then(
                                        if (isSelected) {
                                            Modifier.border(
                                                width = 2.dp,
                                                color = ExpressiveTheme.colors.buttonPrimary,
                                                shape = shape
                                            )
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .clickable(enabled = isActive) {
                                        selectedSlot = slotIndex
                                    }
                                    .padding(horizontal = 10.dp, vertical = 8.dp)
                                    .testTag("tile_grid_editor_slot_$slotIndex")
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (assignedTile != null) {
                                                    ExpressiveTheme.colors.buttonPrimary.copy(alpha = 0.16f)
                                                } else {
                                                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                                                }
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (assignedTile != null) {
                                                QsTileIconHelper.getTileImageVector(assignedTile)
                                            } else {
                                                Icons.Default.Add
                                            },
                                            contentDescription = null,
                                            tint = if (!isActive) {
                                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                                            } else if (assignedTile != null) {
                                                ExpressiveTheme.colors.buttonPrimary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Slot ${slotIndex + 1}",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (isSelected) {
                                                ExpressiveTheme.colors.buttonPrimary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            maxLines = 1
                                        )
                                        Text(
                                            text = when {
                                                !isActive -> "Inactive"
                                                assignedTile != null -> assignedTile.label
                                                else -> "Empty"
                                            },
                                            fontSize = 12.sp,
                                            fontWeight = if (assignedTile != null) FontWeight.Bold else FontWeight.Medium,
                                            color = if (!isActive) {
                                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            },
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    if (isActive && assignedTile != null) {
                                        IconButton(
                                            onClick = {
                                                ComplicationDataHub.setTileGridSlotTile(instanceId, slotIndex, null)
                                            },
                                            modifier = Modifier.testTag("tile_grid_clear_slot_$slotIndex")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = "Clear slot ${slotIndex + 1}",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Card 3: Assign QS Tile Picker
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomStart = 16.dp, bottomEnd = 16.dp),
        color = ExpressiveTheme.colors.cardSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Assign Tile to Slot ${selectedSlot + 1}",
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { if (it.length <= 32) searchQuery = it },
                placeholder = { Text("Search QS tiles...", fontSize = 13.sp) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = ExpressiveTheme.colors.nestedElementSurface,
                    unfocusedContainerColor = ExpressiveTheme.colors.nestedElementSurface,
                    focusedBorderColor = ExpressiveTheme.colors.buttonPrimary,
                    unfocusedBorderColor = Color.Transparent
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tile_grid_search_input")
            )

            val currentSlotTileId = slots.getOrNull(selectedSlot)
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                assignableTiles.take(24).forEachIndexed { idx, candidate ->
                    val isAssignedHere = currentSlotTileId == candidate.id
                    val itemShape = when {
                        assignableTiles.size == 1 -> RoundedCornerShape(14.dp)
                        idx == 0 -> RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp, bottomStart = 4.dp, bottomEnd = 4.dp)
                        idx == assignableTiles.take(24).lastIndex -> RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomStart = 14.dp, bottomEnd = 14.dp)
                        else -> RoundedCornerShape(4.dp)
                    }
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(itemShape)
                            .clickable {
                                ComplicationDataHub.setTileGridSlotTile(instanceId, selectedSlot, candidate.id)
                                // Auto-advance to next empty active slot for smooth multi-slot setup
                                val nextEmpty = (0 until activeSlotCount).firstOrNull { idxSlot ->
                                    idxSlot != selectedSlot && slots.getOrNull(idxSlot).isNullOrBlank()
                                }
                                if (nextEmpty != null) {
                                    selectedSlot = nextEmpty
                                }
                            }
                            .testTag("tile_grid_assign_option_${candidate.id}"),
                        shape = itemShape,
                        color = if (isAssignedHere) {
                            ExpressiveTheme.colors.buttonPrimary.copy(alpha = 0.16f)
                        } else {
                            ExpressiveTheme.colors.nestedElementSurface
                        }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = QsTileIconHelper.getTileImageVector(candidate),
                                contentDescription = null,
                                tint = if (isAssignedHere) {
                                    ExpressiveTheme.colors.buttonPrimary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                modifier = Modifier.size(18.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = candidate.label,
                                    fontSize = 13.sp,
                                    fontWeight = if (isAssignedHere) FontWeight.Bold else FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (candidate.subtitle.isNotBlank()) {
                                    Text(
                                        text = candidate.subtitle,
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            if (isAssignedHere) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Assigned",
                                    tint = ExpressiveTheme.colors.buttonPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(percent = 50))
                    .clickable(onClick = onDismiss)
                    .testTag("tile_grid_done_button"),
                shape = RoundedCornerShape(percent = 50),
                color = ExpressiveTheme.colors.buttonPrimary
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "Done",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
        }
    }
}
