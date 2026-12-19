package com.example.ui.tile

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AvTimer
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BrightnessHigh
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Photo
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.SignalCellularAlt
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ComplicationCommandRepository
import com.example.model.COMP_APP_LAUNCHER_BASE_ID
import com.example.model.COMP_CHECKLIST_BASE_ID
import com.example.model.COMP_COUNTDOWN_BASE_ID
import com.example.model.COMP_GOAL_PROGRESS_BASE_ID
import com.example.model.COMP_GRID_BASE_ID
import com.example.model.COMP_HABIT_COUNTER_BASE_ID
import com.example.model.COMP_NOTES_BASE_ID
import com.example.model.COMP_PHOTO_BASE_ID
import com.example.model.COMP_STOPWATCH_BASE_ID
import com.example.model.COMP_TEXT_NAME_BASE_ID
import com.example.model.COMP_TILE_GRID_BASE_ID
import com.example.model.COMP_TIMER_BASE_ID
import com.example.model.ComplicationCommandConfig
import com.example.model.ComplicationTriggerBehavior
import com.example.model.complicationBaseId
import com.example.system.ComplicationMicroWindowType
import com.example.system.ComplicationSnapshot
import com.example.ui.theme.ExpressiveTheme

/**
 * Resolves the [ComplicationMicroWindowType] for ANY complication tile ID (1×1 or resized)
 * so every complication's full options & controls can be embedded directly inside the
 * Tile Customizer screen.
 */
fun resolveComplicationMicroWindowTypeForCustomizer(tileId: String?): ComplicationMicroWindowType? {
    if (tileId.isNullOrBlank()) return null
    val baseId = complicationBaseId(tileId)
    return when (baseId) {
        COMP_PHOTO_BASE_ID -> ComplicationMicroWindowType.PHOTO
        COMP_TEXT_NAME_BASE_ID -> ComplicationMicroWindowType.TEXT_NAME
        COMP_TILE_GRID_BASE_ID -> ComplicationMicroWindowType.TILE_GRID_4_SLOT
        COMP_GRID_BASE_ID -> ComplicationMicroWindowType.COMPLICATION_GRID
        COMP_NOTES_BASE_ID -> ComplicationMicroWindowType.NOTES
        COMP_CHECKLIST_BASE_ID -> ComplicationMicroWindowType.CHECKLIST
        COMP_APP_LAUNCHER_BASE_ID -> ComplicationMicroWindowType.APP_LAUNCHER
        COMP_HABIT_COUNTER_BASE_ID -> ComplicationMicroWindowType.HABIT_COUNTER
        COMP_GOAL_PROGRESS_BASE_ID -> ComplicationMicroWindowType.GOAL_PROGRESS
        COMP_COUNTDOWN_BASE_ID -> ComplicationMicroWindowType.EVENT_COUNTDOWN
        COMP_TIMER_BASE_ID -> ComplicationMicroWindowType.TIMER
        COMP_STOPWATCH_BASE_ID -> ComplicationMicroWindowType.STOPWATCH
        "comp_cpu" -> ComplicationMicroWindowType.CPU_MONITOR
        "comp_ram" -> ComplicationMicroWindowType.RAM_MONITOR
        "comp_net_speed" -> ComplicationMicroWindowType.NETWORK_SPEED
        "comp_signal" -> ComplicationMicroWindowType.SIGNAL_QUALITY
        "comp_download" -> ComplicationMicroWindowType.DOWNLOAD_PROGRESS
        "comp_lux" -> ComplicationMicroWindowType.LUX_METER
        "comp_brightness", "complication_brightness" -> ComplicationMicroWindowType.BRIGHTNESS_SLIDER
        "comp_volume", "complication_volume" -> ComplicationMicroWindowType.VOLUME_SLIDER
        "comp_battery", "battery" -> ComplicationMicroWindowType.BATTERY_INFO
        "comp_storage" -> ComplicationMicroWindowType.STORAGE_INFO
        "comp_bt_battery" -> ComplicationMicroWindowType.BLUETOOTH_DEVICE
        "comp_media_progress", "complication_media", "comp_visualizer", "complication_visualizer" ->
            ComplicationMicroWindowType.MEDIA_PROGRESS
        else -> null
    }
}

data class ComplicationOptionCategoryMeta(
    val label: String,
    val icon: ImageVector,
    val summary: String
)

fun resolveComplicationOptionCategoryMeta(
    type: ComplicationMicroWindowType,
    tileId: String,
    snapshot: ComplicationSnapshot
): ComplicationOptionCategoryMeta = when (type) {
    ComplicationMicroWindowType.PHOTO -> {
        val cfg = snapshot.photoFor(tileId)
        ComplicationOptionCategoryMeta("Photo", Icons.Default.Photo, cfg.compactSubline)
    }
    ComplicationMicroWindowType.TEXT_NAME -> {
        val cfg = snapshot.textNameFor(tileId)
        ComplicationOptionCategoryMeta("Text & Font", Icons.Default.TextFields, cfg.compactSubline)
    }
    ComplicationMicroWindowType.TILE_GRID_4_SLOT -> {
        val cfg = snapshot.tileGridConfigFor(tileId)
        ComplicationOptionCategoryMeta("4 Slots", Icons.Default.GridView, "${cfg.assignedActiveCount}/${cfg.normalizedSlotCount}")
    }
    ComplicationMicroWindowType.COMPLICATION_GRID -> {
        val cfg = snapshot.complicationGridConfigFor(tileId)
        ComplicationOptionCategoryMeta("Slots", Icons.Default.Widgets, "${cfg.assignedActiveCount}/4")
    }
    ComplicationMicroWindowType.NOTES -> {
        val cfg = snapshot.notesFor(tileId)
        ComplicationOptionCategoryMeta("Note", Icons.Default.Description, cfg.resolvedTitle)
    }
    ComplicationMicroWindowType.CHECKLIST -> {
        val cfg = snapshot.checklistFor(tileId)
        ComplicationOptionCategoryMeta("Tasks", Icons.Default.Checklist, cfg.compactSubline)
    }
    ComplicationMicroWindowType.APP_LAUNCHER -> {
        val cfg = snapshot.appLauncherFor(tileId)
        ComplicationOptionCategoryMeta("Apps", Icons.Default.Apps, cfg.compactSubline)
    }
    ComplicationMicroWindowType.HABIT_COUNTER -> {
        val cfg = snapshot.habitCounterFor(tileId)
        ComplicationOptionCategoryMeta("Habit", Icons.Default.Repeat, cfg.formattedValue)
    }
    ComplicationMicroWindowType.GOAL_PROGRESS -> {
        val cfg = snapshot.goalProgressFor(tileId)
        ComplicationOptionCategoryMeta("Goal", Icons.Default.Flag, cfg.formattedRatio)
    }
    ComplicationMicroWindowType.EVENT_COUNTDOWN -> {
        val cfg = snapshot.countdownFor(tileId)
        ComplicationOptionCategoryMeta("Event", Icons.Default.Event, cfg.eventName.ifBlank { "Target" })
    }
    ComplicationMicroWindowType.TIMER -> {
        val cfg = snapshot.timerFor(tileId)
        ComplicationOptionCategoryMeta("Timer", Icons.Default.Timer, cfg.compactSubline)
    }
    ComplicationMicroWindowType.STOPWATCH -> {
        val cfg = snapshot.stopwatchFor(tileId)
        ComplicationOptionCategoryMeta("Stopwatch", Icons.Default.AvTimer, cfg.compactSubline)
    }
    ComplicationMicroWindowType.LUX_METER ->
        ComplicationOptionCategoryMeta("Sensor", Icons.Default.WbSunny, snapshot.lux.compactSubline)
    ComplicationMicroWindowType.CPU_MONITOR ->
        ComplicationOptionCategoryMeta("Monitor", Icons.Default.Memory, "${snapshot.cpu.loadPct}%")
    ComplicationMicroWindowType.RAM_MONITOR ->
        ComplicationOptionCategoryMeta("Monitor", Icons.Default.Storage, "${snapshot.ram.usagePct}%")
    ComplicationMicroWindowType.NETWORK_SPEED ->
        ComplicationOptionCategoryMeta("Network", Icons.Default.Speed, snapshot.netSpeed.compactSubline)
    ComplicationMicroWindowType.SIGNAL_QUALITY ->
        ComplicationOptionCategoryMeta("Signal", Icons.Default.SignalCellularAlt, snapshot.signal.networkTypeShort)
    ComplicationMicroWindowType.DOWNLOAD_PROGRESS ->
        ComplicationOptionCategoryMeta("Downloads", Icons.Default.Download, snapshot.downloads.compactSubline)
    ComplicationMicroWindowType.BRIGHTNESS_SLIDER ->
        ComplicationOptionCategoryMeta("Brightness", Icons.Default.BrightnessHigh, "Level & Auto")
    ComplicationMicroWindowType.VOLUME_SLIDER ->
        ComplicationOptionCategoryMeta("Volume", Icons.Default.VolumeUp, "Streams")
    ComplicationMicroWindowType.BATTERY_INFO ->
        ComplicationOptionCategoryMeta("Battery", Icons.Default.BatteryFull, "Power & Saver")
    ComplicationMicroWindowType.STORAGE_INFO ->
        ComplicationOptionCategoryMeta("Storage", Icons.Default.Storage, "Internal")
    ComplicationMicroWindowType.BLUETOOTH_DEVICE ->
        ComplicationOptionCategoryMeta("Bluetooth", Icons.Default.Bluetooth, "Device Info")
    ComplicationMicroWindowType.MEDIA_PROGRESS ->
        ComplicationOptionCategoryMeta("Media", Icons.Default.MusicNote, "Playback")
}

private fun canonicalComplicationCommandId(tileId: String): String = when (val baseId = complicationBaseId(tileId)) {
    "complication_brightness" -> "comp_brightness"
    "complication_volume" -> "comp_volume"
    "complication_media" -> "comp_media_progress"
    "complication_visualizer" -> "comp_visualizer"
    "battery" -> "comp_battery"
    else -> baseId
}

fun hasCustomComplicationActionConfig(
    tileId: String,
    configs: Map<String, ComplicationCommandConfig>
): Boolean {
    val canonicalId = canonicalComplicationCommandId(tileId)
    val cfg = configs[tileId] ?: configs[canonicalId] ?: return false
    return cfg.tapBehavior != ComplicationTriggerBehavior.DEFAULT ||
        cfg.longPressBehavior != ComplicationTriggerBehavior.DEFAULT
}

fun supportsComplicationActionCustomization(tileId: String): Boolean {
    val canonicalId = canonicalComplicationCommandId(tileId)
    return ComplicationCommandRepository.knownComplications.any { it.id == canonicalId }
}

private val ActionCardTopShape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 4.dp, bottomEnd = 4.dp)
private val ActionCardBottomShape = RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomStart = 16.dp, bottomEnd = 16.dp)
private val ActionPillShape = RoundedCornerShape(percent = 50)

/**
 * Inline Single-Tap and Long-Press action customizer embedded directly inside the Tile Customizer
 * screen's Options tab for every complication.
 */
@Composable
fun ComplicationActionsCustomizerSection(
    tileId: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val baseId = remember(tileId) { canonicalComplicationCommandId(tileId) }
    LaunchedEffect(context) {
        ComplicationCommandRepository.init(context)
    }
    val allConfigs by ComplicationCommandRepository.configs.collectAsState()
    val def = remember(baseId) {
        ComplicationCommandRepository.knownComplications.firstOrNull { it.id == baseId }
    }
    val configKey = def?.id ?: baseId
    val config = allConfigs[configKey] ?: remember(configKey) {
        ComplicationCommandRepository.getConfig(configKey, context)
    }

    val scheme = MaterialTheme.colorScheme
    val accent = ExpressiveTheme.colors.buttonPrimary

    fun persist(next: ComplicationCommandConfig) {
        ComplicationCommandRepository.saveConfig(context, next)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("comp_actions_customizer_section_$baseId"),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // Card 1: Single Tap Action
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = ActionCardTopShape,
            color = ExpressiveTheme.colors.cardSurface
        ) {
            TriggerBehaviorEditorBlock(
                title = "Single Tap Action",
                defaultDescription = def?.defaultTapDescription ?: "Default complication behavior",
                behavior = config.tapBehavior,
                intentAction = config.tapIntentAction,
                intentPackage = config.tapIntentPackage,
                shellCommand = config.tapShellCommand,
                shellCommandOff = config.tapShellCommandOff,
                showShellOffField = true,
                tagPrefix = "comp_action_tap",
                onBehaviorChange = { nextBehavior ->
                    persist(config.copy(tapBehavior = nextBehavior))
                },
                onIntentActionChange = { persist(config.copy(tapIntentAction = it)) },
                onIntentPackageChange = { persist(config.copy(tapIntentPackage = it)) },
                onShellCommandChange = { persist(config.copy(tapShellCommand = it)) },
                onShellCommandOffChange = { persist(config.copy(tapShellCommandOff = it)) }
            )
        }

        // Card 2: Long Press Action
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = ActionCardBottomShape,
            color = ExpressiveTheme.colors.cardSurface
        ) {
            TriggerBehaviorEditorBlock(
                title = "Long Press Action",
                defaultDescription = def?.defaultLongPressDescription ?: "Opens complication menu",
                behavior = config.longPressBehavior,
                intentAction = config.longPressIntentAction,
                intentPackage = config.longPressIntentPackage,
                shellCommand = config.longPressShellCommand,
                shellCommandOff = "",
                showShellOffField = false,
                tagPrefix = "comp_action_lp",
                onBehaviorChange = { nextBehavior ->
                    persist(config.copy(longPressBehavior = nextBehavior))
                },
                onIntentActionChange = { persist(config.copy(longPressIntentAction = it)) },
                onIntentPackageChange = { persist(config.copy(longPressIntentPackage = it)) },
                onShellCommandChange = { persist(config.copy(longPressShellCommand = it)) },
                onShellCommandOffChange = {}
            )
        }

        val isCustomized = config.tapBehavior != ComplicationTriggerBehavior.DEFAULT ||
            config.longPressBehavior != ComplicationTriggerBehavior.DEFAULT
        if (isCustomized) {
            Button(
                onClick = { ComplicationCommandRepository.resetConfig(context, configKey) },
                shape = ActionPillShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = ExpressiveTheme.colors.buttonTertiarySubtle,
                    contentColor = scheme.onTertiaryContainer
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
                    .heightIn(min = 48.dp)
                    .testTag("comp_action_reset_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.RestartAlt,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Reset Actions to Default",
                    fontWeight = FontWeight.SemiBold,
                    color = accent
                )
            }
        }
    }
}

@Composable
private fun TriggerBehaviorEditorBlock(
    title: String,
    defaultDescription: String,
    behavior: ComplicationTriggerBehavior,
    intentAction: String,
    intentPackage: String,
    shellCommand: String,
    shellCommandOff: String,
    showShellOffField: Boolean,
    tagPrefix: String,
    onBehaviorChange: (ComplicationTriggerBehavior) -> Unit,
    onIntentActionChange: (String) -> Unit,
    onIntentPackageChange: (String) -> Unit,
    onShellCommandChange: (String) -> Unit,
    onShellCommandOffChange: (String) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val accent = ExpressiveTheme.colors.buttonPrimary
    val options = ComplicationTriggerBehavior.entries
    var actionDraft by remember(intentAction) { mutableStateOf(intentAction) }
    var pkgDraft by remember(intentPackage) { mutableStateOf(intentPackage) }
    var shellDraft by remember(shellCommand) { mutableStateOf(shellCommand) }
    var shellOffDraft by remember(shellCommandOff) { mutableStateOf(shellCommandOff) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = scheme.onSurface
        )
        Text(
            text = when (behavior) {
                ComplicationTriggerBehavior.DEFAULT -> defaultDescription
                ComplicationTriggerBehavior.COMPLICATION_MENU -> "Opens the complication control sheet"
                ComplicationTriggerBehavior.STANDARD_COMMAND -> "Launches a standard Android Intent or app"
                ComplicationTriggerBehavior.SHIZUKU_COMMAND -> "Executes shell command via Shizuku"
                ComplicationTriggerBehavior.ROOT_COMMAND -> "Executes shell command via Root"
            },
            style = MaterialTheme.typography.bodySmall,
            color = scheme.onSurfaceVariant
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            options.forEachIndexed { idx, item ->
                val selected = item == behavior
                val segShape = if (selected) {
                    ActionPillShape
                } else {
                    RoundedCornerShape(
                        topStart = if (idx == 0) 24.dp else 4.dp,
                        bottomStart = if (idx == 0) 24.dp else 4.dp,
                        topEnd = if (idx == options.lastIndex) 24.dp else 4.dp,
                        bottomEnd = if (idx == options.lastIndex) 24.dp else 4.dp
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(segShape)
                        .background(
                            if (selected) ExpressiveTheme.colors.selectorSelected
                            else ExpressiveTheme.colors.nestedElementSurface,
                            segShape
                        )
                        .clickable { onBehaviorChange(item) }
                        .padding(horizontal = 4.dp, vertical = 8.dp)
                        .testTag("${tagPrefix}_${item.id.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = item.label,
                        fontSize = 10.5.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) scheme.onPrimary else scheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        val fieldColors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = scheme.onSurface,
            unfocusedTextColor = scheme.onSurface,
            cursorColor = accent,
            focusedBorderColor = accent,
            unfocusedBorderColor = scheme.outlineVariant,
            focusedLabelColor = accent,
            unfocusedLabelColor = scheme.onSurfaceVariant
        )

        when (behavior) {
            ComplicationTriggerBehavior.STANDARD_COMMAND -> {
                OutlinedTextField(
                    value = actionDraft,
                    onValueChange = {
                        actionDraft = it
                        onIntentActionChange(it)
                    },
                    label = { Text("Intent Action") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("${tagPrefix}_intent_action")
                )
                OutlinedTextField(
                    value = pkgDraft,
                    onValueChange = {
                        pkgDraft = it
                        onIntentPackageChange(it)
                    },
                    label = { Text("Target Package (optional)") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("${tagPrefix}_intent_pkg")
                )
            }
            ComplicationTriggerBehavior.SHIZUKU_COMMAND,
            ComplicationTriggerBehavior.ROOT_COMMAND -> {
                OutlinedTextField(
                    value = shellDraft,
                    onValueChange = {
                        shellDraft = it
                        onShellCommandChange(it)
                    },
                    label = { Text(if (showShellOffField) "Shell Command (Primary / On)" else "Shell Command") },
                    singleLine = false,
                    maxLines = 2,
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("${tagPrefix}_shell_cmd")
                )
                if (showShellOffField) {
                    OutlinedTextField(
                        value = shellOffDraft,
                        onValueChange = {
                            shellOffDraft = it
                            onShellCommandOffChange(it)
                        },
                        label = { Text("Shell Command (Off / Toggle, optional)") },
                        singleLine = false,
                        maxLines = 2,
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("${tagPrefix}_shell_cmd_off")
                    )
                }
            }
            else -> Unit
        }
    }
}
