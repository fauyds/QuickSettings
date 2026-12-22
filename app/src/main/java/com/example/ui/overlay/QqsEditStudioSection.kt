package com.example.ui.overlay

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.PanelPreferences
import com.example.model.QsTileModel
import com.example.model.TileCategory
import com.example.ui.theme.ExpressiveTheme

/**
 * Resolves the ordered list of 1x1 tiles shown in the classic single-row Quick-Quick Settings (QQS) header.
 * When [customTileIds] is empty and [customLayoutEnabled] is false (Auto mode), mirrors the leading
 * [qqsTileCount] non-widget [activeTiles] (or all non-widget [activeTiles] when [horizontalScroll] is enabled).
 */
internal fun resolveQqsDisplayTiles(
    allKnownTiles: List<QsTileModel>,
    activeTiles: List<QsTileModel>,
    customTileIds: List<String>,
    qqsTileCount: Int,
    horizontalScroll: Boolean,
    customLayoutEnabled: Boolean = false
): List<QsTileModel> {
    val nonWidgetActive = activeTiles.filterNot {
        isAppWidgetTileId(it.id) || it.category == TileCategory.WIDGET
    }
    val count = qqsTileCount.coerceIn(2, 6)
    if (customTileIds.isEmpty()) {
        return when {
            customLayoutEnabled -> emptyList()
            horizontalScroll -> nonWidgetActive
            else -> nonWidgetActive.take(count)
        }
    }
    val byId = (allKnownTiles + activeTiles).associateBy { it.id }
    val mapped = customTileIds.mapNotNull { id ->
        val direct = byId[id]
        val resolved = direct ?: if (com.example.model.isComplicationInstanceId(id)) {
            val baseTemplate = byId[com.example.model.complicationBaseId(id)]
            baseTemplate?.let { synthesizeComplicationInstanceTile(id, it, isVisible = true) }
        } else {
            null
        }
        resolved?.takeUnless { isAppWidgetTileId(it.id) || it.category == TileCategory.WIDGET }
    }
    if (mapped.isEmpty()) {
        return when {
            customLayoutEnabled -> emptyList()
            horizontalScroll -> nonWidgetActive
            else -> nonWidgetActive.take(count)
        }
    }
    return if (horizontalScroll) mapped else mapped.take(count)
}

/**
 * Resolves the full QQS tile list for the 2D QQS grid editor and 2D collapsed QQS shade.
 * Unlike [resolveQqsDisplayTiles], includes App Widgets and Complications once custom QQS layout is active,
 * and preserves all customized tiles without clipping to [qqsTileCount].
 */
internal fun resolveQqsGridTiles(
    allKnownTiles: List<QsTileModel>,
    activeTiles: List<QsTileModel>,
    customTileIds: List<String>,
    customLayoutEnabled: Boolean,
    qqsTileCount: Int,
    horizontalScroll: Boolean
): List<QsTileModel> {
    val nonWidgetActive = activeTiles.filterNot {
        isAppWidgetTileId(it.id) || it.category == TileCategory.WIDGET
    }
    val count = qqsTileCount.coerceIn(2, 6)
    if (!customLayoutEnabled && customTileIds.isEmpty()) {
        val autoTiles = if (horizontalScroll) nonWidgetActive else nonWidgetActive.take(count)
        return autoTiles.map { it.copy(isVisible = true) }
    }
    val byId = (allKnownTiles + activeTiles).associateBy { it.id }
    return customTileIds.mapNotNull { id ->
        val direct = byId[id]
        if (direct != null) {
            direct.copy(isVisible = true)
        } else if (com.example.model.isComplicationInstanceId(id)) {
            val baseTemplate = byId[com.example.model.complicationBaseId(id)]
            baseTemplate?.let { synthesizeComplicationInstanceTile(id, it, isVisible = true) }
        } else {
            null
        }
    }
}

internal fun buildComplicationInstanceTapAction(
    baseId: String,
    instanceId: String,
    fallback: com.example.model.ComplicationAction
): com.example.model.ComplicationAction = when (baseId) {
    com.example.model.COMP_COUNTDOWN_BASE_ID ->
        com.example.model.ComplicationAction.Shortcut("micro:EVENT_COUNTDOWN:$instanceId")
    com.example.model.COMP_TILE_GRID_BASE_ID ->
        com.example.model.ComplicationAction.Shortcut("tile_grid_no_tap")
    com.example.model.COMP_GRID_BASE_ID ->
        com.example.model.ComplicationAction.Shortcut("comp_grid_no_tap")
    com.example.model.COMP_TIMER_BASE_ID ->
        com.example.model.ComplicationAction.Toggle("timer_toggle:$instanceId", false)
    com.example.model.COMP_STOPWATCH_BASE_ID ->
        com.example.model.ComplicationAction.Toggle("stopwatch_toggle:$instanceId", false)
    com.example.model.COMP_NOTES_BASE_ID ->
        com.example.model.ComplicationAction.Shortcut("micro:NOTES:$instanceId")
    com.example.model.COMP_CHECKLIST_BASE_ID ->
        com.example.model.ComplicationAction.Shortcut("micro:CHECKLIST:$instanceId")
    com.example.model.COMP_APP_LAUNCHER_BASE_ID ->
        com.example.model.ComplicationAction.Shortcut("micro:APP_LAUNCHER:$instanceId")
    com.example.model.COMP_HABIT_COUNTER_BASE_ID ->
        com.example.model.ComplicationAction.Toggle("habit_increment:$instanceId", false)
    com.example.model.COMP_GOAL_PROGRESS_BASE_ID ->
        com.example.model.ComplicationAction.Toggle("goal_increment:$instanceId", false)
    com.example.model.COMP_PHOTO_BASE_ID ->
        com.example.model.ComplicationAction.Shortcut("micro:PHOTO:$instanceId")
    com.example.model.COMP_TEXT_NAME_BASE_ID ->
        com.example.model.ComplicationAction.Shortcut("micro:TEXT_NAME:$instanceId")
    com.example.model.COMP_CLIPBOARD_SNIPPET_BASE_ID ->
        com.example.model.ComplicationAction.Shortcut("micro:CLIPBOARD_SNIPPET:$instanceId")
    com.example.model.COMP_EXPANDABLE_ROW_BASE_ID ->
        com.example.model.ComplicationAction.Shortcut("expandable_row_toggle:$instanceId")
    com.example.model.COMP_RANDOMIZER_BASE_ID ->
        com.example.model.ComplicationAction.Shortcut("randomizer_roll:$instanceId")
    com.example.model.COMP_NOTIFICATION_RADAR_BASE_ID ->
        com.example.model.ComplicationAction.Shortcut("notification_radar_tap:$instanceId")
    com.example.model.COMP_TILT_FLUID_BASE_ID ->
        com.example.model.ComplicationAction.Shortcut("tilt_fluid_tap:$instanceId")
    else -> fallback
}

internal fun synthesizeComplicationInstanceTile(
    instanceId: String,
    template: QsTileModel,
    isVisible: Boolean
): QsTileModel {
    val baseId = com.example.model.complicationBaseId(instanceId)
    val snapshot = com.example.system.ComplicationDataHub.snapshot.value
    val initialDisplay = resolveInitialMultiComplicationDisplay(
        baseId = baseId,
        instanceId = instanceId,
        snapshot = snapshot
    )
    val num = com.example.model.complicationInstanceNumber(instanceId)
    val baseLabel = when (baseId) {
        com.example.model.COMP_COUNTDOWN_BASE_ID -> "Countdown"
        com.example.model.COMP_TILE_GRID_BASE_ID -> "4-Slot Grid"
        com.example.model.COMP_GRID_BASE_ID -> "Complication Grid"
        com.example.model.COMP_TIMER_BASE_ID -> "Timer"
        com.example.model.COMP_STOPWATCH_BASE_ID -> "Stopwatch"
        com.example.model.COMP_NOTES_BASE_ID -> "Notes"
        com.example.model.COMP_CHECKLIST_BASE_ID -> "Checklist"
        com.example.model.COMP_APP_LAUNCHER_BASE_ID -> "App Launcher"
        com.example.model.COMP_HABIT_COUNTER_BASE_ID -> "Habit Counter"
        com.example.model.COMP_GOAL_PROGRESS_BASE_ID -> "Goal Progress"
        com.example.model.COMP_PHOTO_BASE_ID -> "Photo"
        com.example.model.COMP_TEXT_NAME_BASE_ID -> "Text / Name"
        com.example.model.COMP_CLIPBOARD_SNIPPET_BASE_ID -> "Clipboard"
        com.example.model.COMP_EXPANDABLE_ROW_BASE_ID -> "Expandable Row"
        com.example.model.COMP_RANDOMIZER_BASE_ID -> "Randomizer"
        com.example.model.COMP_NOTIFICATION_RADAR_BASE_ID -> "Notification Radar"
        com.example.model.COMP_TILT_FLUID_BASE_ID -> "Tilt Fluid Pill"
        else -> template.label.substringBefore(" #").trim()
    }
    val fallbackLabel = if (num != null && num > 0) "$baseLabel $num" else baseLabel
    val resolvedLabel = when (baseId) {
        com.example.model.COMP_COUNTDOWN_BASE_ID -> snapshot.countdownFor(instanceId).eventName
        com.example.model.COMP_NOTES_BASE_ID -> snapshot.notesFor(instanceId).resolvedTitle
        com.example.model.COMP_CHECKLIST_BASE_ID -> snapshot.checklistFor(instanceId).resolvedTitle
        com.example.model.COMP_APP_LAUNCHER_BASE_ID -> snapshot.appLauncherFor(instanceId).resolvedTitle
        com.example.model.COMP_HABIT_COUNTER_BASE_ID -> snapshot.habitCounterFor(instanceId).resolvedTitle
        com.example.model.COMP_GOAL_PROGRESS_BASE_ID -> snapshot.goalProgressFor(instanceId).resolvedTitle
        com.example.model.COMP_TEXT_NAME_BASE_ID -> snapshot.textNameFor(instanceId).resolvedText
        com.example.model.COMP_CLIPBOARD_SNIPPET_BASE_ID -> snapshot.clipboardSnippetFor(instanceId).resolvedTitle
        com.example.model.COMP_EXPANDABLE_ROW_BASE_ID -> snapshot.expandableRowFor(instanceId).resolvedLabel
        com.example.model.COMP_RANDOMIZER_BASE_ID -> snapshot.randomizerFor(instanceId).resolvedTitle
        com.example.model.COMP_NOTIFICATION_RADAR_BASE_ID -> snapshot.notificationRadarFor(instanceId).resolvedTitle
        com.example.model.COMP_TILT_FLUID_BASE_ID -> snapshot.tiltFluidFor(instanceId).customLabel.ifBlank { fallbackLabel }
        else -> fallbackLabel
    }
    val updatedSpec = template.complicationSpec?.let { spec ->
        spec.copy(
            id = instanceId,
            title = resolvedLabel,
            subline = initialDisplay.subline.ifBlank { spec.subline },
            progress = initialDisplay.progress,
            isActive = initialDisplay.isActive,
            tapAction = buildComplicationInstanceTapAction(baseId, instanceId, spec.tapAction)
        )
    }
    return template.copy(
        id = instanceId,
        label = resolvedLabel,
        subtitle = initialDisplay.subtitle.ifBlank { template.subtitle },
        state = if (initialDisplay.isActive) com.example.model.TileState.ACTIVE else com.example.model.TileState.INACTIVE,
        isVisible = isVisible,
        complicationSpec = updatedSpec
    )
}

internal data class DetachedMultiInstanceResult(
    val updatedTargetTiles: List<QsTileModel>,
    val newlySpawnedInactiveTiles: List<QsTileModel>,
    val remappedIds: Map<String, String>
)

/**
 * Separates any multi-instance complication tiles in [targetModeTiles] whose IDs also appear in
 * [otherModeIds] (for example, Portrait QS vs Portrait QQS, or Portrait vs Landscape QQS).
 *
 * Each colliding tile in [targetModeTiles] receives a fresh unique instance ID (`__inst_N`),
 * deep-clones the existing configuration from the colliding ID so existing user setup is preserved,
 * and invokes [onMigrateTileId] to migrate mode-local spans/positions/shapes/styles to the new ID.
 */
internal fun detachSharedMultiInstanceComplicationIds(
    targetModeTiles: List<QsTileModel>,
    otherModeIds: Set<String>,
    allKnownIds: Set<String>,
    onMigrateTileId: (oldId: String, newId: String) -> Unit
): DetachedMultiInstanceResult {
    if (targetModeTiles.isEmpty() || otherModeIds.isEmpty()) {
        return DetachedMultiInstanceResult(targetModeTiles, emptyList(), emptyMap())
    }
    val usedIds = allKnownIds.toMutableSet().apply {
        targetModeTiles.forEach { add(it.id) }
        addAll(otherModeIds)
    }
    val remapped = LinkedHashMap<String, String>()
    val spawnedInactive = mutableListOf<QsTileModel>()
    val updated = targetModeTiles.map { tile ->
        if (com.example.model.isMultiInstanceSupportedComplication(tile.id) && tile.id in otherModeIds) {
            val baseId = com.example.model.complicationBaseId(tile.id)
            val newId = com.example.model.nextComplicationInstanceId(baseId, usedIds)
            usedIds.add(newId)
            com.example.system.ComplicationDataHub.cloneMultiInstanceData(tile.id, newId)
            onMigrateTileId(tile.id, newId)
            remapped[tile.id] = newId
            val clonedTile = synthesizeComplicationInstanceTile(
                instanceId = newId,
                template = tile,
                isVisible = true
            )
            spawnedInactive.add(clonedTile.copy(isVisible = false))
            clonedTile
        } else {
            tile
        }
    }
    return DetachedMultiInstanceResult(
        updatedTargetTiles = updated,
        newlySpawnedInactiveTiles = spawnedInactive,
        remappedIds = remapped
    )
}

/**
 * Packs QQS tiles strictly onto a single page (pageIndex = 0), eliminating all QQS multi-page
 * overflow while preserving all customized tiles and expanding vertical row count as needed.
 */
internal fun computeSinglePageQqsPlacements(
    tiles: List<QsTileModel>,
    spans: Map<String, com.example.model.TileGridSpan>,
    explicitPositions: Map<String, com.example.model.TileGridPosition>,
    allowOverlapMode: Boolean,
    columns: Int,
    minRows: Int
): Pair<List<PlacedQsTile>, Int> {
    val safeCols = columns.coerceIn(2, 6)
    val safeMinRows = minRows.coerceIn(
        PanelPreferences.MIN_QQS_ROW_COUNT,
        PanelPreferences.MAX_QQS_ROW_COUNT
    )
    if (tiles.isEmpty()) return emptyList<PlacedQsTile>() to safeMinRows
    val singlePagePositions = explicitPositions.mapValues { (_, pos) ->
        if (pos.pageIndex == 0) pos else pos.copy(pageIndex = 0)
    }
    val packedPages = computeEffectiveAdvancedTilePlacements(
        tiles = tiles,
        spans = spans,
        explicitPositions = singlePagePositions,
        allowOverlapMode = allowOverlapMode,
        columns = safeCols,
        maxRows = maxOf(safeMinRows, 64)
    )
    val placed = packedPages.firstOrNull().orEmpty().map { item ->
        if (item.pageIndex == 0) item else item.copy(pageIndex = 0)
    }
    val maxUsedRow = placed.maxOfOrNull { it.row + it.rowSpan } ?: 1
    val displayRows = maxOf(safeMinRows, maxUsedRow)
    return placed to displayRows
}

internal fun resolveGroupedListItemShape(index: Int, count: Int): RoundedCornerShape {
    return when {
        count <= 1 -> RoundedCornerShape(16.dp)
        index == 0 -> RoundedCornerShape(
            topStart = 16.dp,
            topEnd = 16.dp,
            bottomStart = 4.dp,
            bottomEnd = 4.dp
        )
        index == count - 1 -> RoundedCornerShape(
            topStart = 4.dp,
            topEnd = 4.dp,
            bottomStart = 16.dp,
            bottomEnd = 16.dp
        )
        else -> RoundedCornerShape(4.dp)
    }
}

internal fun resolveSegmentedItemShape(
    index: Int,
    count: Int,
    selected: Boolean
): RoundedCornerShape {
    if (selected || count <= 1) return RoundedCornerShape(percent = 50)
    return when (index) {
        0 -> RoundedCornerShape(
            topStart = CornerSize(50),
            bottomStart = CornerSize(50),
            topEnd = CornerSize(4.dp),
            bottomEnd = CornerSize(4.dp)
        )
        count - 1 -> RoundedCornerShape(
            topStart = CornerSize(4.dp),
            bottomStart = CornerSize(4.dp),
            topEnd = CornerSize(50),
            bottomEnd = CornerSize(50)
        )
        else -> RoundedCornerShape(4.dp)
    }
}

/**
 * Compact QQS-specific toolbar card combining Rows, Icon Size, and Icons / Row side-by-side
 * above the shared 2D tile grid editor when the `QQS` tab is selected in [EditModeTileStudio].
 */
@Composable
fun QqsGridControlsStrip(
    qqsRowCount: Int,
    onRowsChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    val qqsTileCount by PanelPreferences.qqsTileCount.collectAsState()
    val qqsTileSize by PanelPreferences.qqsTileSize.collectAsState()
    val safeCols = qqsTileCount.coerceIn(2, 6)
    val safeSize = qqsTileSize.coerceIn(36, 64)

    val cardBg = ExpressiveTheme.colors.cardSurface
    val nestedBg = ExpressiveTheme.colors.nestedElementSurface
    val primaryColor = ExpressiveTheme.colors.buttonPrimary
    val dividerColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
    val tightInsetTextStyle = LocalTextStyle.current.copy(
        platformStyle = PlatformTextStyle(includeFontPadding = false),
        lineHeightStyle = LineHeightStyle(
            alignment = LineHeightStyle.Alignment.Center,
            trim = LineHeightStyle.Trim.Both
        )
    )

    CompositionLocalProvider(LocalTextStyle provides tightInsetTextStyle) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(cardBg)
            .padding(horizontal = 4.dp, vertical = 2.dp)
            .testTag("edit_studio_qqs_controls_strip"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        QqsCompactStepperCell(
            label = "Rows",
            value = "$qqsRowCount",
            canDecrease = qqsRowCount > PanelPreferences.MIN_QQS_ROW_COUNT,
            canIncrease = qqsRowCount < PanelPreferences.MAX_QQS_ROW_COUNT,
            decreaseDesc = "Decrease QQS rows",
            increaseDesc = "Increase QQS rows",
            decreaseTag = "qqs_editor_rows_dec",
            valueTag = "qqs_editor_rows_value",
            increaseTag = "qqs_editor_rows_inc",
            buttonBg = nestedBg,
            valueColor = primaryColor,
            onDecrease = {
                val next = (qqsRowCount - 1).coerceIn(
                    PanelPreferences.MIN_QQS_ROW_COUNT,
                    PanelPreferences.MAX_QQS_ROW_COUNT
                )
                if (next != qqsRowCount) {
                    onRowsChange(next)
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
            },
            onIncrease = {
                val next = (qqsRowCount + 1).coerceIn(
                    PanelPreferences.MIN_QQS_ROW_COUNT,
                    PanelPreferences.MAX_QQS_ROW_COUNT
                )
                if (next != qqsRowCount) {
                    onRowsChange(next)
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
            },
            modifier = Modifier.weight(1f)
        )

        Box(
            modifier = Modifier
                .padding(horizontal = 3.dp)
                .size(width = 1.dp, height = 34.dp)
                .background(dividerColor)
        )

        QqsCompactStepperCell(
            label = "Icon Size",
            value = "$safeSize",
            canDecrease = safeSize > 36,
            canIncrease = safeSize < 64,
            decreaseDesc = "Decrease QQS icon size",
            increaseDesc = "Increase QQS icon size",
            decreaseTag = "qqs_editor_size_dec",
            valueTag = "qqs_editor_size_value",
            increaseTag = "qqs_editor_size_inc",
            buttonBg = nestedBg,
            valueColor = primaryColor,
            onDecrease = {
                val next = (safeSize - 2).coerceIn(36, 64)
                if (next != safeSize) {
                    PanelPreferences.setQqsTileSize(context, next)
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
            },
            onIncrease = {
                val next = (safeSize + 2).coerceIn(36, 64)
                if (next != safeSize) {
                    PanelPreferences.setQqsTileSize(context, next)
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
            },
            modifier = Modifier.weight(1f)
        )

        Box(
            modifier = Modifier
                .padding(horizontal = 3.dp)
                .size(width = 1.dp, height = 34.dp)
                .background(dividerColor)
        )

        QqsCompactStepperCell(
            label = "Icons / Row",
            value = "$safeCols",
            canDecrease = safeCols > 2,
            canIncrease = safeCols < 6,
            decreaseDesc = "Decrease QQS icons per row",
            increaseDesc = "Increase QQS icons per row",
            decreaseTag = "qqs_editor_count_dec",
            valueTag = "qqs_editor_count_value",
            increaseTag = "qqs_editor_count_inc",
            buttonBg = nestedBg,
            valueColor = primaryColor,
            onDecrease = {
                val next = (safeCols - 1).coerceIn(2, 6)
                if (next != safeCols) {
                    PanelPreferences.setQqsTileCount(context, next)
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
            },
            onIncrease = {
                val next = (safeCols + 1).coerceIn(2, 6)
                if (next != safeCols) {
                    PanelPreferences.setQqsTileCount(context, next)
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
            },
            modifier = Modifier.weight(1f)
        )
    }
    }
}

@Composable
private fun QqsCompactStepperCell(
    label: String,
    value: String,
    canDecrease: Boolean,
    canIncrease: Boolean,
    decreaseDesc: String,
    increaseDesc: String,
    decreaseTag: String,
    valueTag: String,
    increaseTag: String,
    buttonBg: androidx.compose.ui.graphics.Color,
    valueColor: androidx.compose.ui.graphics.Color,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .heightIn(min = 40.dp)
                    .widthIn(min = 32.dp)
                    .clip(CircleShape)
                    .clickable(enabled = canDecrease, onClick = onDecrease)
                    .testTag(decreaseTag)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(buttonBg)
                ) {
                    Icon(
                        imageVector = Icons.Default.Remove,
                        contentDescription = decreaseDesc,
                        tint = if (canDecrease) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                        },
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .widthIn(min = 24.dp)
                    .padding(horizontal = 1.dp)
                    .testTag(valueTag)
            ) {
                Text(
                    text = value,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = valueColor,
                    maxLines = 1
                )
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .heightIn(min = 40.dp)
                    .widthIn(min = 32.dp)
                    .clip(CircleShape)
                    .clickable(enabled = canIncrease, onClick = onIncrease)
                    .testTag(increaseTag)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(buttonBg)
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = increaseDesc,
                        tint = if (canIncrease) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                        },
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}
