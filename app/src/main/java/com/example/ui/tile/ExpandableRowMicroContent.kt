package com.example.ui.tile

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.example.model.ExpandableRowComplicationConfig
import com.example.model.ExpandableRowHeaderIcon
import com.example.model.ExpandableRowLayoutMode
import com.example.model.QsTileModel
import com.example.model.TileCategory
import com.example.model.isExpandableRowComplicationId
import com.example.system.ComplicationDataHub
import com.example.system.ComplicationSnapshot
import com.example.ui.overlay.isComplicationAnyTile
import com.example.ui.theme.ExpressiveMotion
import com.example.ui.theme.ExpressiveTheme
import com.example.ui.theme.SegmentedButtonShapes
import com.example.ui.theme.rememberExpressivePressProgress

private val ExpCardTopShape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 4.dp, bottomEnd = 4.dp)
private val ExpCardMidShape = RoundedCornerShape(4.dp)
private val ExpCardBottomShape = RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomStart = 16.dp, bottomEnd = 16.dp)
private val ExpPillShape = RoundedCornerShape(percent = 50)

private enum class ExpandableRowPickerFilter(val id: String, val label: String) {
    ALL("all", "All"),
    TILES("tiles", "Tiles"),
    COMPLICATIONS("complications", "Complications")
}

/**
 * Edit-Mode settings sheet for an **Expandable Row / Hidden Folder** multi-complication instance.
 *
 * Allows configuring:
 * - Custom header label and toggle icon
 * - Expanded drawer layout (**Row** vs **Grid** with 2–4 columns)
 * - Auto-collapse when the Quick Settings shade closes
 * - Reordering, adding, and removing nested QS tiles & complications (strictly excluding
 *   [isExpandableRowComplicationId] to prevent infinite nesting)
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExpandableRowMicroContent(
    instanceId: String,
    snapshot: ComplicationSnapshot,
    allTiles: List<QsTileModel>,
    onDismiss: () -> Unit,
    embeddedInCustomizer: Boolean = false
) {
    val config = snapshot.expandableRowFor(instanceId)
    val assignedIds = config.sanitizedItemIds
    val assignedSet = remember(assignedIds) { assignedIds.toSet() }
    val tilesById = remember(allTiles) { allTiles.associateBy { it.id } }

    var labelText by remember(instanceId) { mutableStateOf(config.label) }
    var searchQuery by remember(instanceId) { mutableStateOf("") }
    var activeFilter by remember(instanceId) { mutableStateOf(ExpandableRowPickerFilter.ALL) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = ExpressiveTheme.colors.nestedElementSurface,
        unfocusedContainerColor = ExpressiveTheme.colors.nestedElementSurface,
        focusedBorderColor = ExpressiveTheme.colors.buttonPrimary,
        unfocusedBorderColor = Color.Transparent
    )

    // Strictly exclude any Expandable Row (base or instance) to prevent infinite nesting,
    // and exclude heavyweight App Widgets that don't fit inside a compact collapsible drawer.
    val candidateTiles = remember(allTiles, searchQuery, activeFilter) {
        val q = searchQuery.trim().lowercase()
        allTiles.asSequence()
            .filter { candidate ->
                candidate.category != TileCategory.WIDGET &&
                    !isExpandableRowComplicationId(candidate.id) &&
                    when (activeFilter) {
                        ExpandableRowPickerFilter.ALL -> true
                        ExpandableRowPickerFilter.TILES -> !isComplicationAnyTile(candidate)
                        ExpandableRowPickerFilter.COMPLICATIONS -> isComplicationAnyTile(candidate)
                    } &&
                    (q.isEmpty() ||
                        candidate.label.lowercase().contains(q) ||
                        candidate.subtitle.lowercase().contains(q) ||
                        candidate.id.lowercase().contains(q))
            }
            .distinctBy { it.id }
            .toList()
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("expandable_row_micro_content_$instanceId"),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // Card 1: Header Label & Toggle Icon
        Surface(
            shape = ExpCardTopShape,
            color = ExpressiveTheme.colors.cardSurface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Toggle Button",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                OutlinedTextField(
                    value = labelText,
                    onValueChange = { next ->
                        val capped = next.take(ExpandableRowComplicationConfig.MAX_LABEL_LENGTH)
                        labelText = capped
                        ComplicationDataHub.setExpandableRowLabel(instanceId, capped)
                    },
                    label = { Text("Button Label") },
                    placeholder = { Text("More, Tools, Smart Home...") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("expandable_row_label_input")
                )

                Text(
                    text = "Header Icon",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ExpandableRowHeaderIcon.entries.forEach { iconOption ->
                        val selected = config.resolvedHeaderIcon == iconOption
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(
                                    if (selected) ExpressiveTheme.colors.buttonPrimary
                                    else ExpressiveTheme.colors.nestedElementSurface
                                )
                                .clickable {
                                    ComplicationDataHub.setExpandableRowHeaderIcon(instanceId, iconOption.id)
                                }
                                .semantics { contentDescription = "Header icon ${iconOption.label}" }
                                .testTag("expandable_row_icon_${iconOption.id}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = QsTileIconHelper.expandableRowIconVector(iconOption),
                                contentDescription = iconOption.label,
                                tint = if (selected) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                }
            }
        }

        // Card 2: Expanded Layout (Row vs Grid), Grid Columns & Auto-Collapse
        Surface(
            shape = ExpCardMidShape,
            color = ExpressiveTheme.colors.cardSurface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Expanded Layout",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = config.layoutMode.description,
                        fontSize = 11.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Segmented selector: Row vs Grid
                val modes = ExpandableRowLayoutMode.entries
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    modes.forEachIndexed { idx, mode ->
                        val isSelected = config.layoutMode == mode
                        ExpressiveSegmentChip(
                            label = mode.label,
                            index = idx,
                            count = modes.size,
                            selected = isSelected,
                            onClick = { ComplicationDataHub.setExpandableRowLayoutMode(instanceId, mode) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("expandable_row_layout_${mode.id}")
                        )
                    }
                }

                if (config.layoutMode == ExpandableRowLayoutMode.GRID) {
                    val colOptions = listOf(2, 3, 4)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Grid Columns",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            colOptions.forEachIndexed { idx, cols ->
                                val isSelected = config.safeGridColumns == cols
                                ExpressiveSegmentChip(
                                    label = "$cols Columns",
                                    index = idx,
                                    count = colOptions.size,
                                    selected = isSelected,
                                    onClick = { ComplicationDataHub.setExpandableRowGridColumns(instanceId, cols) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("expandable_row_cols_$cols")
                                )
                            }
                        }
                    }
                }

                // Auto-collapse on QS shade close toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(ExpressiveTheme.colors.nestedElementSurface)
                        .clickable {
                            ComplicationDataHub.setExpandableRowAutoCollapseOnClose(
                                instanceId,
                                !config.autoCollapseOnClose
                            )
                        }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Auto-collapse when shade closes",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Keep the panel tidy the next time you pull down Quick Settings",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = config.autoCollapseOnClose,
                        onCheckedChange = { enabled ->
                            ComplicationDataHub.setExpandableRowAutoCollapseOnClose(instanceId, enabled)
                        },
                        modifier = Modifier.testTag("expandable_row_autocollapse_toggle")
                    )
                }
            }
        }

        // Card 3: Assigned Nested Items (Order & Remove)
        Surface(
            shape = ExpCardMidShape,
            color = ExpressiveTheme.colors.cardSurface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Nested Items (${assignedIds.size}/${ExpandableRowComplicationConfig.MAX_ITEMS})",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Opens in a floating launcher-style folder when tapped",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (assignedIds.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(ExpPillShape)
                                .background(ExpressiveTheme.colors.buttonTertiarySubtle)
                                .clickable { ComplicationDataHub.clearExpandableRowItems(instanceId) }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                .testTag("expandable_row_clear_items_btn"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DeleteSweep,
                                    contentDescription = "Clear all nested items",
                                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Clear",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                        }
                    }
                }

                if (assignedIds.isEmpty()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = ExpressiveTheme.colors.nestedElementSurface
                    ) {
                        Text(
                            text = "No items added yet. Pick tiles or complications below.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        assignedIds.forEachIndexed { idx, itemId ->
                            val itemTile = tilesById[itemId]
                            val rowShape = groupedRowShape(idx, assignedIds.size)
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("expandable_row_assigned_$itemId"),
                                shape = rowShape,
                                color = ExpressiveTheme.colors.nestedElementSurface
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 10.dp, end = 2.dp, top = 2.dp, bottom = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .background(ExpressiveTheme.colors.buttonPrimary.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (itemTile != null) {
                                                itemTile.complicationSpec?.icon
                                                    ?: QsTileIconHelper.getTileImageVector(itemTile)
                                            } else {
                                                Icons.Default.Add
                                            },
                                            contentDescription = null,
                                            tint = ExpressiveTheme.colors.buttonPrimary,
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }

                                    Text(
                                        text = itemTile?.label ?: itemId,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )

                                    IconButton(
                                        onClick = {
                                            ComplicationDataHub.moveExpandableRowItem(instanceId, idx, idx - 1)
                                        },
                                        enabled = idx > 0,
                                        modifier = Modifier.testTag("expandable_row_move_up_$itemId")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ArrowUpward,
                                            contentDescription = "Move ${itemTile?.label ?: itemId} up",
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }

                                    IconButton(
                                        onClick = {
                                            ComplicationDataHub.moveExpandableRowItem(instanceId, idx, idx + 1)
                                        },
                                        enabled = idx < assignedIds.lastIndex,
                                        modifier = Modifier.testTag("expandable_row_move_down_$itemId")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ArrowDownward,
                                            contentDescription = "Move ${itemTile?.label ?: itemId} down",
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }

                                    IconButton(
                                        onClick = {
                                            ComplicationDataHub.removeExpandableRowItem(instanceId, itemId)
                                        },
                                        modifier = Modifier.testTag("expandable_row_remove_$itemId")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Remove ${itemTile?.label ?: itemId}",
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
        }

        // Card 4: Add Tiles & Complications Picker (Expandable Rows excluded)
        Surface(
            shape = ExpCardBottomShape,
            color = ExpressiveTheme.colors.cardSurface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Add Tiles & Complications",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { if (it.length <= 32) searchQuery = it },
                    placeholder = { Text("Search tiles & complications...", fontSize = 13.sp) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("expandable_row_search_input")
                )

                // Filter segmented selector: All / Tiles / Complications
                val filters = ExpandableRowPickerFilter.entries
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    filters.forEachIndexed { idx, filter ->
                        ExpressiveSegmentChip(
                            label = filter.label,
                            index = idx,
                            count = filters.size,
                            selected = activeFilter == filter,
                            onClick = { activeFilter = filter },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("expandable_row_filter_${filter.id}")
                        )
                    }
                }

                val displayedCandidates = candidateTiles.take(40)
                val isFull = assignedIds.size >= ExpandableRowComplicationConfig.MAX_ITEMS
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    displayedCandidates.forEachIndexed { idx, candidate ->
                        val isAssigned = candidate.id in assignedSet
                        val rowShape = groupedRowShape(idx, displayedCandidates.size)
                        val enabled = isAssigned || !isFull
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(rowShape)
                                .clickable(enabled = enabled) {
                                    if (isAssigned) {
                                        ComplicationDataHub.removeExpandableRowItem(instanceId, candidate.id)
                                    } else {
                                        ComplicationDataHub.addExpandableRowItem(instanceId, candidate.id)
                                    }
                                }
                                .testTag("expandable_row_pick_${candidate.id}"),
                            shape = rowShape,
                            color = if (isAssigned) {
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
                                    imageVector = candidate.complicationSpec?.icon
                                        ?: QsTileIconHelper.getTileImageVector(candidate),
                                    contentDescription = null,
                                    tint = if (isAssigned) {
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
                                        fontWeight = if (isAssigned) FontWeight.Bold else FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val sub = candidate.complicationSpec?.subline?.takeIf { it.isNotBlank() }
                                        ?: candidate.subtitle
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
                                Icon(
                                    imageVector = if (isAssigned) Icons.Default.Check else Icons.Default.Add,
                                    contentDescription = if (isAssigned) "Added" else "Add ${candidate.label}",
                                    tint = if (isAssigned) {
                                        ExpressiveTheme.colors.buttonPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        if (!embeddedInCustomizer) {
            Spacer(modifier = Modifier.height(6.dp))
            Button(
                onClick = onDismiss,
                shape = ExpPillShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = ExpressiveTheme.colors.buttonPrimary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("expandable_row_done_btn")
            ) {
                Text(
                    text = "Done",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun ExpressiveSegmentChip(
    label: String,
    index: Int,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressProgress = rememberExpressivePressProgress(interactionSource)
    val segScale = lerp(1f, 0.93f, pressProgress).coerceIn(0.84f, 1.07f)
    val shape = SegmentedButtonShapes.animateShape(
        index = index,
        count = count,
        isSelected = selected,
        pressProgress = pressProgress,
        pressedCorner = 10.dp
    )
    val bgColor by animateColorAsState(
        targetValue = if (selected) {
            ExpressiveTheme.colors.selectorSelected
        } else {
            ExpressiveTheme.colors.nestedElementSurface
        },
        animationSpec = ExpressiveMotion.effectsFast(),
        label = "expSegBg_$label"
    )
    Surface(
        modifier = modifier
            .heightIn(min = 48.dp)
            .graphicsLayer {
                scaleX = segScale
                scaleY = segScale
            }
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        shape = shape,
        color = bgColor
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun groupedRowShape(index: Int, size: Int): RoundedCornerShape = when {
    size <= 1 -> RoundedCornerShape(14.dp)
    index == 0 -> RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp, bottomStart = 4.dp, bottomEnd = 4.dp)
    index == size - 1 -> RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomStart = 14.dp, bottomEnd = 14.dp)
    else -> RoundedCornerShape(4.dp)
}
