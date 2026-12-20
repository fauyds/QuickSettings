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
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.example.model.ComplicationGridConfig
import com.example.model.ComplicationGridLayoutMode
import com.example.model.QsTileModel
import com.example.model.TileCategory
import com.example.model.isComplicationGridComplicationId
import com.example.model.isExpandableRowComplicationId
import com.example.system.ComplicationDataHub
import com.example.system.ComplicationSnapshot
import com.example.ui.overlay.isComplicationAnyTile
import com.example.ui.theme.ExpressiveMotion
import com.example.ui.theme.ExpressiveTheme
import com.example.ui.theme.SegmentedButtonShapes
import com.example.ui.theme.rememberExpressivePressProgress
import kotlin.math.roundToInt

/**
 * Edit-Mode settings sheet for a **Complication Grid** container instance.
 *
 * Lets the user configure:
 * - Layout mode (**Grid** vs **List**)
 * - Spacing/gap (`0..12 dp`), Background card toggle, and List dividers toggle
 * - Up to 4 nested complication slots with per-slot Enable/Disable toggles (triggering instant
 *   dynamic reflow), slot clear/remove button, and a searchable Complication Picker that strictly
 *   excludes [isComplicationGridComplicationId] to prevent infinite nesting.
 */
@Composable
internal fun ComplicationGridMicroContent(
    instanceId: String,
    snapshot: ComplicationSnapshot,
    allTiles: List<QsTileModel>,
    onDismiss: () -> Unit,
    showDoneFooter: Boolean = true
) {
    val config = snapshot.complicationGridConfigFor(instanceId)
    val slots = config.normalizedSlots
    val enabledFlags = config.normalizedSlotEnabled
    var selectedSlot by remember(instanceId) { mutableIntStateOf(0) }
    var searchQuery by remember(instanceId) { mutableStateOf("") }

    val tilesById = remember(allTiles) { allTiles.associateBy { it.id } }

    // Filter to complications ONLY, and strictly exclude any Complication Grid (no infinite nesting)
    val assignableComplications = remember(allTiles, searchQuery) {
        val q = searchQuery.trim().lowercase()
        allTiles.filter { candidate ->
            isComplicationAnyTile(candidate) &&
                candidate.category != TileCategory.WIDGET &&
                !isComplicationGridComplicationId(candidate.id) &&
                !isExpandableRowComplicationId(candidate.id) &&
                (q.isEmpty() ||
                    candidate.label.lowercase().contains(q) ||
                    candidate.subtitle.lowercase().contains(q) ||
                    candidate.id.lowercase().contains(q))
        }.distinctBy { it.id }
    }

    // Card 1: Layout Mode (Grid vs List) & Cohesion Controls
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
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Layout Mode",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${config.assignedActiveCount} active of ${ComplicationGridConfig.MAX_SLOTS} slots • ${config.layoutMode.description}",
                    fontSize = 11.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Segmented Selector: Grid vs List
            val modes = ComplicationGridLayoutMode.entries
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                modes.forEachIndexed { idx, mode ->
                    val isSelected = config.layoutMode == mode
                    val interactionSource = remember { MutableInteractionSource() }
                    val pressProgress = rememberExpressivePressProgress(interactionSource)
                    val segScale = lerp(1f, 0.93f, pressProgress).coerceIn(0.84f, 1.07f)
                    val shape = SegmentedButtonShapes.animateShape(
                        index = idx,
                        count = modes.size,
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
                        label = "compGridModeBg_${mode.id}"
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
                                ComplicationDataHub.setComplicationGridLayoutMode(instanceId, mode)
                            }
                            .testTag("comp_grid_layout_mode_${mode.id}"),
                        shape = shape,
                        color = bgColor
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = mode.label,
                                fontSize = 11.5.sp,
                                lineHeight = 13.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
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

            // Spacing / Gap Slider (0..12 dp)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = ExpressiveTheme.colors.nestedElementSurface
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Item Spacing",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${config.normalizedSpacingDp} dp",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = ExpressiveTheme.colors.buttonPrimary
                        )
                    }
                    Slider(
                        value = config.normalizedSpacingDp.toFloat(),
                        onValueChange = { v ->
                            ComplicationDataHub.setComplicationGridSpacingDp(instanceId, v.roundToInt())
                        },
                        valueRange = ComplicationGridConfig.MIN_SPACING_DP.toFloat()..ComplicationGridConfig.MAX_SPACING_DP.toFloat(),
                        steps = (ComplicationGridConfig.MAX_SPACING_DP - ComplicationGridConfig.MIN_SPACING_DP - 1).coerceAtLeast(0),
                        colors = SliderDefaults.colors(
                            thumbColor = ExpressiveTheme.colors.buttonPrimary,
                            activeTrackColor = ExpressiveTheme.colors.buttonPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("comp_grid_spacing_slider")
                    )
                }
            }

            // Background Card Toggle (Grid & List modes only; Split Quadrants uses joined tiles edge-to-edge)
            if (config.layoutMode != ComplicationGridLayoutMode.SPLIT_QUADRANTS) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = ExpressiveTheme.colors.nestedElementSurface
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Container Background Card",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Group nested complications inside a cohesive M3 card",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = config.showBackgroundCard,
                            onCheckedChange = { checked ->
                                ComplicationDataHub.setComplicationGridShowBackgroundCard(instanceId, checked)
                            },
                            modifier = Modifier.testTag("comp_grid_bg_card_switch")
                        )
                    }
                }
            }

            // Subtle Dividers Toggle (List Mode + Background Card)
            if (config.layoutMode == ComplicationGridLayoutMode.LIST && config.showBackgroundCard) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = ExpressiveTheme.colors.nestedElementSurface
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "List Dividers",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Use crisp hairline dividers instead of nested sub-cards",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = config.showListDividers,
                            onCheckedChange = { checked ->
                                ComplicationDataHub.setComplicationGridShowListDividers(instanceId, checked)
                            },
                            modifier = Modifier.testTag("comp_grid_list_dividers_switch")
                        )
                    }
                }
            }
        }
    }

    // Card 2: 4 Configurable Slots with Dynamic Reflow Enable/Disable & Clear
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
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Nested Complication Slots (Up to 4)",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Disabled or cleared slots automatically reflow so remaining items fill the container. You can also drag any complication over this grid in Edit Mode and hold 2 seconds.",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.88f)
                )
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                for (slotIndex in 0 until ComplicationGridConfig.MAX_SLOTS) {
                    val isSelected = selectedSlot == slotIndex
                    val isEnabled = enabledFlags[slotIndex]
                    val assignedId = slots[slotIndex]
                    val assignedTile = assignedId?.let { tilesById[it] }
                    val itemShape = when (slotIndex) {
                        0 -> RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp, bottomStart = 4.dp, bottomEnd = 4.dp)
                        ComplicationGridConfig.MAX_SLOTS - 1 -> RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomStart = 14.dp, bottomEnd = 14.dp)
                        else -> RoundedCornerShape(4.dp)
                    }
                    val slotBg by animateColorAsState(
                        targetValue = if (isSelected) {
                            ExpressiveTheme.colors.buttonPrimary.copy(alpha = 0.16f)
                        } else {
                            ExpressiveTheme.colors.nestedElementSurface
                        },
                        animationSpec = ExpressiveMotion.effectsFast(),
                        label = "compGridEditorSlotBg_$slotIndex"
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 54.dp)
                            .clip(itemShape)
                            .background(slotBg)
                            .then(
                                if (isSelected) {
                                    Modifier.border(
                                        width = 2.dp,
                                        color = ExpressiveTheme.colors.buttonPrimary,
                                        shape = itemShape
                                    )
                                } else {
                                    Modifier
                                }
                            )
                            .clickable { selectedSlot = slotIndex }
                            .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)
                            .testTag("comp_grid_editor_slot_$slotIndex"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(
                                    if (assignedTile != null && isEnabled) {
                                        ExpressiveTheme.colors.buttonPrimary.copy(alpha = 0.16f)
                                    } else {
                                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (assignedTile != null) {
                                    assignedTile.complicationSpec?.icon ?: QsTileIconHelper.getTileImageVector(assignedTile)
                                } else {
                                    Icons.Default.Add
                                },
                                contentDescription = null,
                                tint = if (assignedTile != null && isEnabled) {
                                    ExpressiveTheme.colors.buttonPrimary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(17.dp)
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Slot ${slotIndex + 1}" + if (!isEnabled) " • Disabled" else "",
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
                                text = assignedTile?.label ?: assignedId ?: "Empty (Reflows)",
                                fontSize = 12.5.sp,
                                fontWeight = if (assignedTile != null) FontWeight.Bold else FontWeight.Medium,
                                color = if (isEnabled) {
                                    MaterialTheme.colorScheme.onSurface
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (assignedId != null) {
                            IconButton(
                                onClick = {
                                    ComplicationDataHub.setComplicationGridSlotEnabled(instanceId, slotIndex, !isEnabled)
                                },
                                modifier = Modifier.testTag("comp_grid_toggle_slot_$slotIndex")
                            ) {
                                Icon(
                                    imageVector = if (isEnabled) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                    contentDescription = if (isEnabled) "Disable slot ${slotIndex + 1}" else "Enable slot ${slotIndex + 1}",
                                    tint = if (isEnabled) ExpressiveTheme.colors.buttonPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = {
                                    ComplicationDataHub.setComplicationGridSlotComplication(instanceId, slotIndex, null)
                                },
                                modifier = Modifier.testTag("comp_grid_clear_slot_$slotIndex")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Remove slot ${slotIndex + 1}",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Card 3: Assign Complication Picker (Complication Grid excluded to prevent infinite nesting)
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
                text = "Assign Complication to Slot ${selectedSlot + 1}",
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { if (it.length <= 32) searchQuery = it },
                placeholder = { Text("Search complications...", fontSize = 13.sp) },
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
                    .testTag("comp_grid_search_input")
            )

            val currentSlotCompId = slots.getOrNull(selectedSlot)
            val displayedCandidates = assignableComplications.take(30)
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                displayedCandidates.forEachIndexed { idx, candidate ->
                    val isAssignedHere = currentSlotCompId == candidate.id
                    val itemShape = when {
                        displayedCandidates.size == 1 -> RoundedCornerShape(14.dp)
                        idx == 0 -> RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp, bottomStart = 4.dp, bottomEnd = 4.dp)
                        idx == displayedCandidates.lastIndex -> RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomStart = 14.dp, bottomEnd = 14.dp)
                        else -> RoundedCornerShape(4.dp)
                    }
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(itemShape)
                            .clickable {
                                val applied = ComplicationDataHub.setComplicationGridSlotComplication(
                                    instanceId = instanceId,
                                    slotIndex = selectedSlot,
                                    complicationId = candidate.id
                                )
                                if (applied) {
                                    val nextEmpty = (0 until ComplicationGridConfig.MAX_SLOTS).firstOrNull { idxSlot ->
                                        idxSlot != selectedSlot && slots.getOrNull(idxSlot).isNullOrBlank()
                                    }
                                    if (nextEmpty != null) {
                                        selectedSlot = nextEmpty
                                    }
                                }
                            }
                            .testTag("comp_grid_assign_option_${candidate.id}"),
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
                                imageVector = candidate.complicationSpec?.icon ?: QsTileIconHelper.getTileImageVector(candidate),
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
                                val sub = candidate.complicationSpec?.subline?.takeIf { it.isNotBlank() } ?: candidate.subtitle
                                if (sub.isNotBlank()) {
                                    Text(
                                        text = sub,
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

            if (showDoneFooter) {
                Spacer(modifier = Modifier.height(4.dp))

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(percent = 50))
                        .clickable(onClick = onDismiss)
                        .testTag("comp_grid_done_button"),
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
}
