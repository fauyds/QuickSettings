package com.example.ui.tile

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
import androidx.compose.material.icons.filled.SignalCellularAlt
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.example.model.complicationBaseId
import com.example.system.ComplicationMicroWindowType
import com.example.system.ComplicationSnapshot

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
