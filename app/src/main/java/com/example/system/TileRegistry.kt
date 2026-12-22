package com.example.system

import android.content.Context
import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import com.example.model.LongPressActionType
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.BatterySaver
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BrightnessHigh
import androidx.compose.material.icons.filled.BrightnessLow
import androidx.compose.material.icons.filled.BrightnessMedium
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.CellTower
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DoNotDisturb
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.FlashlightOff
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Nfc
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Photo
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material.icons.filled.AvTimer
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.SignalCellularAlt
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.ui.graphics.Color
import com.example.data.local.TileEntity
import com.example.data.repository.TileRepository
import com.example.data.ComplicationCommandRepository
import com.example.data.PanelPreferences
import com.example.data.TileCommandRepository
import android.media.AudioManager
import android.util.Log
import android.view.KeyEvent
import com.example.model.CommandExecutionMode
import com.example.model.ComplicationAction
import com.example.model.ComplicationLayoutMode
import com.example.model.ComplicationSublinePlacement
import com.example.model.ComplicationTileModel
import com.example.model.ComplicationTriggerBehavior
import com.example.model.MediaState
import com.example.model.TileActionOverrideType
import com.example.model.TileCommandConfig
import com.example.model.QsTileModel
import com.example.model.TileCategory
import com.example.model.TileState
import com.example.model.complicationBaseId
import com.example.model.complicationInstanceNumber
import com.example.model.isComplicationInstanceId
import com.example.model.nextComplicationInstanceId
import com.example.service.MediaSessionManagerHelper
import com.example.service.QuickPanelAccessibilityService
import com.example.service.QuickSettingsOverlayService
import com.example.ui.tile.ComplicationTileController
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class TileRegistry(
    private val context: Context,
    private val repository: TileRepository,
    val nativeTileManager: NativeTileManager,
    val externalTileScanner: ExternalTileScanner,
    private val scope: CoroutineScope
) {
    val forcedStates = MutableStateFlow<Map<String, Boolean>>(emptyMap())
    val customTileActiveStates = MutableStateFlow<Map<String, Boolean>>(emptyMap())

    companion object {
        // Base system tile definition templates including Standard + Custom ROM Tiles
        val defaultSystemTiles = listOf(
            // Standard Android Core Tiles
            TileEntity("wifi", "Internet", "Wi-Fi", TileCategory.CONNECTIVITY.name, 0, isVisible = true, isQqsFavorite = true, settingsAction = Settings.Panel.ACTION_INTERNET_CONNECTIVITY),
            TileEntity("bluetooth", "Bluetooth", "Devices", TileCategory.CONNECTIVITY.name, 1, isVisible = true, isQqsFavorite = true, settingsAction = Settings.ACTION_BLUETOOTH_SETTINGS),
            TileEntity("torch", "Flashlight", "Torch", TileCategory.HARDWARE.name, 2, isVisible = true, isQqsFavorite = true),
            TileEntity("autorotate", "Auto-rotate", "Orientation", TileCategory.SYSTEM.name, 3, isVisible = true, isQqsFavorite = true, settingsAction = Settings.ACTION_DISPLAY_SETTINGS),
            TileEntity("dnd", "Do Not Disturb", "Sound Mode", TileCategory.SYSTEM.name, 4, isVisible = true, isQqsFavorite = true, settingsAction = Settings.ACTION_ZEN_MODE_PRIORITY_SETTINGS),
            TileEntity("airplane", "Airplane mode", "Offline", TileCategory.CONNECTIVITY.name, 5, isVisible = true, isQqsFavorite = true, settingsAction = Settings.ACTION_AIRPLANE_MODE_SETTINGS),
            TileEntity("location", "Location", "GPS", TileCategory.SYSTEM.name, 6, isVisible = true, isQqsFavorite = false, settingsAction = Settings.ACTION_LOCATION_SOURCE_SETTINGS),
            TileEntity("cellular", "Mobile Data", "Carrier", TileCategory.CONNECTIVITY.name, 7, isVisible = true, isQqsFavorite = false, settingsAction = Settings.ACTION_DATA_ROAMING_SETTINGS),
            TileEntity("hotspot", "Hotspot", "Tethering", TileCategory.CONNECTIVITY.name, 8, isVisible = true, isQqsFavorite = false, settingsAction = Settings.ACTION_WIRELESS_SETTINGS),
            TileEntity("dark_mode", "Dark theme", "Display", TileCategory.AUDIO_DISPLAY.name, 9, isVisible = true, isQqsFavorite = false, settingsAction = Settings.ACTION_DISPLAY_SETTINGS),
            TileEntity("battery_saver", "Battery Saver", "Power Mode", TileCategory.SYSTEM.name, 10, isVisible = true, isQqsFavorite = false, settingsAction = Settings.ACTION_BATTERY_SAVER_SETTINGS),
            TileEntity("nfc", "NFC", "Contactless", TileCategory.CONNECTIVITY.name, 11, isVisible = false, isQqsFavorite = false, settingsAction = Settings.ACTION_NFC_SETTINGS),

            // Custom ROM & System-Specific Tiles (crDroid, LineageOS, PixelExperience, etc.)
            TileEntity("caffeine", "Caffeine", "Keep Awake", TileCategory.SYSTEM.name, 12, isVisible = true, isQqsFavorite = false, settingsAction = Settings.ACTION_DISPLAY_SETTINGS),
            TileEntity("heads_up", "Heads Up", "Pop-up alerts", TileCategory.SYSTEM.name, 13, isVisible = true, isQqsFavorite = false),
            TileEntity("aod", "Always-On Display", "Ambient Display", TileCategory.AUDIO_DISPLAY.name, 14, isVisible = true, isQqsFavorite = false, settingsAction = "android.settings.LOCK_SCREEN_SETTINGS"),
            TileEntity("ambient_display", "Ambient Display", "Wake Screen", TileCategory.AUDIO_DISPLAY.name, 22, isVisible = true, isQqsFavorite = false, settingsAction = Settings.ACTION_DISPLAY_SETTINGS),
            TileEntity("sound_search", "Sound Search", "Music Identify", TileCategory.EXTERNAL.name, 15, isVisible = false, isQqsFavorite = false),
            TileEntity("cpu_info", "CPU Info", "Performance", TileCategory.HARDWARE.name, 16, isVisible = false, isQqsFavorite = false),
            TileEntity("fps_info", "FPS Info", "Overlay", TileCategory.HARDWARE.name, 17, isVisible = false, isQqsFavorite = false),
            TileEntity("reading_mode", "Reading Mode", "Eye Comfort", TileCategory.AUDIO_DISPLAY.name, 18, isVisible = false, isQqsFavorite = false),
            TileEntity("sound_profile", "Sound Profile", "Ringer Mode", TileCategory.SYSTEM.name, 19, isVisible = false, isQqsFavorite = false),
            TileEntity("screenshot", "Screenshot", "Capture", TileCategory.HARDWARE.name, 20, isVisible = false, isQqsFavorite = false),
            TileEntity("screenrecord", "Screen Record", "Recorder", TileCategory.HARDWARE.name, 21, isVisible = true, isQqsFavorite = false),
            TileEntity("settings", "Settings", "System", TileCategory.SYSTEM.name, 23, isVisible = true, isQqsFavorite = false, settingsAction = Settings.ACTION_SETTINGS),
            TileEntity("customize", "Customize", "Quick Panel", TileCategory.SYSTEM.name, 24, isVisible = true, isQqsFavorite = false),

            // Live Complication QS Tiles (Wear OS Ring + QS Hybrid, movable in QS Editor)
            TileEntity("comp_battery", "Battery", "Level", TileCategory.COMPLICATION.name, 25, isVisible = true, isQqsFavorite = false, settingsAction = Settings.ACTION_BATTERY_SAVER_SETTINGS),
            TileEntity("comp_storage", "Storage", "Internal", TileCategory.COMPLICATION.name, 26, isVisible = true, isQqsFavorite = false, settingsAction = Settings.ACTION_INTERNAL_STORAGE_SETTINGS),
            TileEntity("comp_brightness", "Brightness", "Display", TileCategory.COMPLICATION.name, 27, isVisible = true, isQqsFavorite = false, settingsAction = Settings.ACTION_DISPLAY_SETTINGS),
            TileEntity("comp_volume", "Volume", "Media", TileCategory.COMPLICATION.name, 28, isVisible = false, isQqsFavorite = false, settingsAction = Settings.ACTION_SOUND_SETTINGS),
            TileEntity("comp_bt_battery", "BT Battery", "Connected Device", TileCategory.COMPLICATION.name, 29, isVisible = false, isQqsFavorite = false, settingsAction = Settings.ACTION_BLUETOOTH_SETTINGS),
            TileEntity("comp_cpu", "CPU", "32%", TileCategory.COMPLICATION.name, 30, isVisible = false, isQqsFavorite = false, settingsAction = Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS),
            TileEntity("comp_ram", "RAM", "68%", TileCategory.COMPLICATION.name, 31, isVisible = false, isQqsFavorite = false, settingsAction = Settings.ACTION_DEVICE_INFO_SETTINGS),
            TileEntity("comp_net_speed", "Net Speed", "4.2 MB/s", TileCategory.COMPLICATION.name, 32, isVisible = false, isQqsFavorite = false, settingsAction = Settings.ACTION_WIRELESS_SETTINGS),
            TileEntity("comp_timer", "Timer", "04:30", TileCategory.COMPLICATION.name, 33, isVisible = false, isQqsFavorite = false, settingsAction = Settings.ACTION_DATE_SETTINGS),
            TileEntity("comp_media_progress", "Media", "Playing", TileCategory.COMPLICATION.name, 34, isVisible = false, isQqsFavorite = false, settingsAction = Settings.ACTION_SOUND_SETTINGS),
            TileEntity("comp_countdown", "Countdown", "14d", TileCategory.COMPLICATION.name, 35, isVisible = false, isQqsFavorite = false, settingsAction = Settings.ACTION_DATE_SETTINGS),
            TileEntity("comp_signal", "Signal", "85%", TileCategory.COMPLICATION.name, 36, isVisible = false, isQqsFavorite = false, settingsAction = Settings.ACTION_WIFI_SETTINGS),
            TileEntity("comp_download", "Download", "12 MB/s", TileCategory.COMPLICATION.name, 37, isVisible = false, isQqsFavorite = false, settingsAction = Settings.ACTION_SETTINGS),
            TileEntity("comp_lux", "Lux Meter", "350 lx", TileCategory.COMPLICATION.name, 38, isVisible = false, isQqsFavorite = false, settingsAction = Settings.ACTION_DISPLAY_SETTINGS),
            TileEntity("comp_stopwatch", "Stopwatch", "00:00", TileCategory.COMPLICATION.name, 39, isVisible = false, isQqsFavorite = false, settingsAction = Settings.ACTION_DATE_SETTINGS),
            TileEntity("comp_visualizer", "Visualizer", "Idle", TileCategory.COMPLICATION.name, 40, isVisible = false, isQqsFavorite = false, settingsAction = Settings.ACTION_SOUND_SETTINGS),
            TileEntity("comp_tile_grid", "4-Slot Grid", "0/4 slots", TileCategory.COMPLICATION.name, 41, isVisible = false, isQqsFavorite = false, settingsAction = Settings.ACTION_SETTINGS),
            TileEntity("comp_comp_grid", "Complication Grid", "0/4 active", TileCategory.COMPLICATION.name, 47, isVisible = false, isQqsFavorite = false, settingsAction = Settings.ACTION_SETTINGS),
            TileEntity("comp_notes", "Notes", "Empty note", TileCategory.COMPLICATION.name, 42, isVisible = false, isQqsFavorite = false, settingsAction = Settings.ACTION_SETTINGS),
            TileEntity("comp_checklist", "Checklist", "0/0 done", TileCategory.COMPLICATION.name, 43, isVisible = false, isQqsFavorite = false, settingsAction = Settings.ACTION_SETTINGS),
            TileEntity("comp_app_launcher", "App Launcher", "0 apps", TileCategory.COMPLICATION.name, 44, isVisible = false, isQqsFavorite = false, settingsAction = Settings.ACTION_SETTINGS),
            TileEntity("comp_habit_counter", "Habit Counter", "0", TileCategory.COMPLICATION.name, 45, isVisible = false, isQqsFavorite = false, settingsAction = Settings.ACTION_SETTINGS),
            TileEntity("comp_goal_progress", "Goal Progress", "0/10", TileCategory.COMPLICATION.name, 46, isVisible = false, isQqsFavorite = false, settingsAction = Settings.ACTION_SETTINGS),
            TileEntity("comp_photo", "Photo", "Tap to pick", TileCategory.COMPLICATION.name, 48, isVisible = false, isQqsFavorite = false, settingsAction = Settings.ACTION_SETTINGS),
            TileEntity("comp_text_name", "Text / Name", "Your Name", TileCategory.COMPLICATION.name, 49, isVisible = false, isQqsFavorite = false, settingsAction = Settings.ACTION_SETTINGS),
            TileEntity("comp_clipboard_snippet", "Clipboard", "Empty", TileCategory.COMPLICATION.name, 50, isVisible = false, isQqsFavorite = false, settingsAction = Settings.ACTION_SETTINGS),
            TileEntity("comp_expandable_row", "Expandable Row", "More", TileCategory.COMPLICATION.name, 51, isVisible = false, isQqsFavorite = false, settingsAction = Settings.ACTION_SETTINGS),
            TileEntity("comp_randomizer", "Randomizer", "Tap to roll", TileCategory.COMPLICATION.name, 52, isVisible = false, isQqsFavorite = false, settingsAction = Settings.ACTION_SETTINGS),
            TileEntity("comp_notification_radar", "Notification Radar", "0 unread", TileCategory.COMPLICATION.name, 53, isVisible = false, isQqsFavorite = false, settingsAction = Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS),
            TileEntity("comp_tilt_fluid", "Tilt Fluid Pill", "Battery fluid", TileCategory.COMPLICATION.name, 54, isVisible = false, isQqsFavorite = false, settingsAction = Settings.ACTION_SETTINGS)
        )

        internal fun resolveWifiSubtitle(
            wifiOn: Boolean,
            wifiConnected: Boolean,
            wifiSsidName: String?,
            panelStyle: com.example.data.QsPanelStyle = com.example.data.QsPanelStyle.DEFAULT
        ): String {
            if (!wifiOn) return "Off"
            if (!wifiConnected) return "On"
            val cleaned = NativeTileManager.cleanSsid(wifiSsidName)
            return if (!cleaned.isNullOrBlank()) cleaned else "Wi-Fi"
        }

        internal fun resolveBluetoothSubtitle(
            btOn: Boolean,
            btDeviceName: String?,
            panelStyle: com.example.data.QsPanelStyle = com.example.data.QsPanelStyle.DEFAULT
        ): String {
            if (!btOn) return "Off"
            val cleaned = btDeviceName?.trim()
            return if (!cleaned.isNullOrBlank()) cleaned else "On"
        }

        internal fun resolveDarkModeTileState(
            darkThemeOn: Boolean,
            batterySaverOn: Boolean
        ): Triple<TileState, androidx.compose.ui.graphics.vector.ImageVector, String> {
            return if (batterySaverOn) {
                Triple(TileState.UNAVAILABLE, Icons.Default.DarkMode, "Battery Saver")
            } else {
                Triple(
                    if (darkThemeOn) TileState.ACTIVE else TileState.INACTIVE,
                    Icons.Default.DarkMode,
                    if (darkThemeOn) "On" else "Off"
                )
            }
        }

        internal fun resolveMarshmallowTileLabel(
            tile: QsTileModel,
            wifiSsidName: String? = null,
            btDeviceName: String? = null
        ): String {
            if (tile.state != TileState.ACTIVE) {
                return tile.label
            }
            return when (tile.id) {
                "wifi" -> {
                    if (tile.subtitle == "On") {
                        "Wi-Fi"
                    } else {
                        val directSsid = NativeTileManager.cleanSsid(wifiSsidName)
                        val subtitleSsid = tile.subtitle.takeIf {
                            it.isNotBlank() && it !in setOf(
                                "On", "Off", "Connected", "Wi-Fi",
                                "Active", "Always Active", "Forced On", "Forced Off", "Toggle"
                            )
                        }
                        directSsid ?: subtitleSsid ?: "Wi-Fi"
                    }
                }
                "bluetooth" -> {
                    val directBt = btDeviceName?.trim()?.takeIf { it.isNotBlank() }
                    val subtitleBt = tile.subtitle.takeIf {
                        it.isNotBlank() && it !in setOf(
                            "On", "Off", "Devices",
                            "Active", "Always Active", "Forced On", "Forced Off", "Toggle"
                        )
                    }
                    directBt ?: subtitleBt ?: tile.label
                }
                else -> tile.label
            }
        }
    }

    val showScreenRecordSheet = MutableStateFlow(false)

    init {
        ComplicationDataHub.init(context)
        ComplicationCommandRepository.init(context)
        scope.launch {
            // Seed default tiles if database is empty
            repository.allTiles.collect { currentList ->
                if (currentList.isEmpty()) {
                    repository.insertAll(defaultSystemTiles)
                } else {
                    val hasAmbient = currentList.any { it.tileId == "ambient_display" }
                    if (!hasAmbient) {
                        repository.insert(TileEntity("ambient_display", "Ambient Display", "Wake Screen", TileCategory.AUDIO_DISPLAY.name, 22, isVisible = true, isQqsFavorite = false, settingsAction = Settings.ACTION_DISPLAY_SETTINGS))
                    }
                    val aodTile = currentList.find { it.tileId == "aod" }
                    if (aodTile != null && aodTile.label != "Always-On Display") {
                        repository.insert(aodTile.copy(label = "Always-On Display", subtitle = "Ambient Display", isVisible = true, settingsAction = "android.settings.LOCK_SCREEN_SETTINGS"))
                    }
                    val screenRecordTile = currentList.find { it.tileId == "screenrecord" }
                    if (screenRecordTile == null) {
                        repository.insert(TileEntity("screenrecord", "Screen Record", "Recorder", TileCategory.HARDWARE.name, 21, isVisible = true, isQqsFavorite = false))
                    }
                    val settingsTile = currentList.find { it.tileId == "settings" }
                    if (settingsTile == null) {
                        repository.insert(TileEntity("settings", "Settings", "System", TileCategory.SYSTEM.name, 23, isVisible = true, isQqsFavorite = false, settingsAction = Settings.ACTION_SETTINGS))
                    }
                    val customizeTile = currentList.find { it.tileId == "customize" }
                    if (customizeTile == null) {
                        repository.insert(TileEntity("customize", "Customize", "Quick Panel", TileCategory.SYSTEM.name, 24, isVisible = true, isQqsFavorite = false))
                    }
                    if (currentList.none { it.tileId == "comp_battery" }) {
                        repository.insert(TileEntity("comp_battery", "Battery", "Level", TileCategory.COMPLICATION.name, 25, isVisible = true, isQqsFavorite = false, settingsAction = Settings.ACTION_BATTERY_SAVER_SETTINGS))
                    }
                    if (currentList.none { it.tileId == "comp_storage" }) {
                        repository.insert(TileEntity("comp_storage", "Storage", "Internal", TileCategory.COMPLICATION.name, 26, isVisible = true, isQqsFavorite = false, settingsAction = Settings.ACTION_INTERNAL_STORAGE_SETTINGS))
                    }
                    if (currentList.none { it.tileId == "comp_brightness" }) {
                        repository.insert(TileEntity("comp_brightness", "Brightness", "Display", TileCategory.COMPLICATION.name, 27, isVisible = true, isQqsFavorite = false, settingsAction = Settings.ACTION_DISPLAY_SETTINGS))
                    }
                    if (currentList.none { it.tileId == "comp_volume" }) {
                        repository.insert(TileEntity("comp_volume", "Volume", "Media", TileCategory.COMPLICATION.name, 28, isVisible = false, isQqsFavorite = false, settingsAction = Settings.ACTION_SOUND_SETTINGS))
                    }
                    if (currentList.none { it.tileId == "comp_bt_battery" }) {
                        repository.insert(TileEntity("comp_bt_battery", "BT Battery", "Connected Device", TileCategory.COMPLICATION.name, 29, isVisible = false, isQqsFavorite = false, settingsAction = Settings.ACTION_BLUETOOTH_SETTINGS))
                    }
                    if (currentList.none { it.tileId == "comp_cpu" }) {
                        repository.insert(TileEntity("comp_cpu", "CPU", "32%", TileCategory.COMPLICATION.name, 30, isVisible = false, isQqsFavorite = false, settingsAction = Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS))
                    }
                    if (currentList.none { it.tileId == "comp_ram" }) {
                        repository.insert(TileEntity("comp_ram", "RAM", "68%", TileCategory.COMPLICATION.name, 31, isVisible = false, isQqsFavorite = false, settingsAction = Settings.ACTION_DEVICE_INFO_SETTINGS))
                    }
                    if (currentList.none { it.tileId == "comp_net_speed" }) {
                        repository.insert(TileEntity("comp_net_speed", "Net Speed", "4.2 MB/s", TileCategory.COMPLICATION.name, 32, isVisible = false, isQqsFavorite = false, settingsAction = Settings.ACTION_WIRELESS_SETTINGS))
                    }
                    if (currentList.none { it.tileId == "comp_timer" }) {
                        repository.insert(TileEntity("comp_timer", "Timer", "04:30", TileCategory.COMPLICATION.name, 33, isVisible = false, isQqsFavorite = false, settingsAction = Settings.ACTION_DATE_SETTINGS))
                    }
                    if (currentList.none { it.tileId == "comp_media_progress" }) {
                        repository.insert(TileEntity("comp_media_progress", "Media", "Playing", TileCategory.COMPLICATION.name, 34, isVisible = false, isQqsFavorite = false, settingsAction = Settings.ACTION_SOUND_SETTINGS))
                    }
                    if (currentList.none { it.tileId == "comp_countdown" }) {
                        repository.insert(TileEntity("comp_countdown", "Countdown", "14d", TileCategory.COMPLICATION.name, 35, isVisible = false, isQqsFavorite = false, settingsAction = Settings.ACTION_DATE_SETTINGS))
                    }
                    if (currentList.none { it.tileId == "comp_signal" }) {
                        repository.insert(TileEntity("comp_signal", "Signal", "85%", TileCategory.COMPLICATION.name, 36, isVisible = false, isQqsFavorite = false, settingsAction = Settings.ACTION_WIFI_SETTINGS))
                    }
                    if (currentList.none { it.tileId == "comp_download" }) {
                        repository.insert(TileEntity("comp_download", "Download", "12 MB/s", TileCategory.COMPLICATION.name, 37, isVisible = false, isQqsFavorite = false, settingsAction = Settings.ACTION_SETTINGS))
                    }
                    if (currentList.none { it.tileId == "comp_lux" }) {
                        repository.insert(TileEntity("comp_lux", "Lux Meter", "350 lx", TileCategory.COMPLICATION.name, 38, isVisible = false, isQqsFavorite = false, settingsAction = Settings.ACTION_DISPLAY_SETTINGS))
                    }
                    if (currentList.none { it.tileId == "comp_stopwatch" }) {
                        repository.insert(TileEntity("comp_stopwatch", "Stopwatch", "00:00", TileCategory.COMPLICATION.name, 39, isVisible = false, isQqsFavorite = false, settingsAction = Settings.ACTION_DATE_SETTINGS))
                    }
                    if (currentList.none { it.tileId == "comp_visualizer" }) {
                        repository.insert(TileEntity("comp_visualizer", "Visualizer", "Idle", TileCategory.COMPLICATION.name, 40, isVisible = false, isQqsFavorite = false, settingsAction = Settings.ACTION_SOUND_SETTINGS))
                    }
                    if (currentList.none { it.tileId == "comp_tile_grid" }) {
                        repository.insert(TileEntity("comp_tile_grid", "4-Slot Grid", "0/4 slots", TileCategory.COMPLICATION.name, 41, isVisible = false, isQqsFavorite = false, settingsAction = Settings.ACTION_SETTINGS))
                    }
                    if (currentList.none { it.tileId == "comp_notes" }) {
                        repository.insert(TileEntity("comp_notes", "Notes", "Empty note", TileCategory.COMPLICATION.name, 42, isVisible = false, isQqsFavorite = false, settingsAction = Settings.ACTION_SETTINGS))
                    }
                    if (currentList.none { it.tileId == "comp_checklist" }) {
                        repository.insert(TileEntity("comp_checklist", "Checklist", "0/0 done", TileCategory.COMPLICATION.name, 43, isVisible = false, isQqsFavorite = false, settingsAction = Settings.ACTION_SETTINGS))
                    }
                    if (currentList.none { it.tileId == "comp_app_launcher" }) {
                        repository.insert(TileEntity("comp_app_launcher", "App Launcher", "0 apps", TileCategory.COMPLICATION.name, 44, isVisible = false, isQqsFavorite = false, settingsAction = Settings.ACTION_SETTINGS))
                    }
                    if (currentList.none { it.tileId == "comp_habit_counter" }) {
                        repository.insert(TileEntity("comp_habit_counter", "Habit Counter", "0", TileCategory.COMPLICATION.name, 45, isVisible = false, isQqsFavorite = false, settingsAction = Settings.ACTION_SETTINGS))
                    }
                    if (currentList.none { it.tileId == "comp_goal_progress" }) {
                        repository.insert(TileEntity("comp_goal_progress", "Goal Progress", "0/10", TileCategory.COMPLICATION.name, 46, isVisible = false, isQqsFavorite = false, settingsAction = Settings.ACTION_SETTINGS))
                    }
                    if (currentList.none { it.tileId == "comp_comp_grid" }) {
                        repository.insert(TileEntity("comp_comp_grid", "Complication Grid", "0/4 active", TileCategory.COMPLICATION.name, 47, isVisible = false, isQqsFavorite = false, settingsAction = Settings.ACTION_SETTINGS))
                    }
                    if (currentList.none { it.tileId == "comp_photo" }) {
                        repository.insert(TileEntity("comp_photo", "Photo", "Tap to pick", TileCategory.COMPLICATION.name, 48, isVisible = false, isQqsFavorite = false, settingsAction = Settings.ACTION_SETTINGS))
                    }
                    if (currentList.none { it.tileId == "comp_text_name" }) {
                        repository.insert(TileEntity("comp_text_name", "Text / Name", "Your Name", TileCategory.COMPLICATION.name, 49, isVisible = false, isQqsFavorite = false, settingsAction = Settings.ACTION_SETTINGS))
                    }
                    if (currentList.none { it.tileId == "comp_clipboard_snippet" }) {
                        repository.insert(TileEntity("comp_clipboard_snippet", "Clipboard", "Empty", TileCategory.COMPLICATION.name, 50, isVisible = false, isQqsFavorite = false, settingsAction = Settings.ACTION_SETTINGS))
                    }
                    if (currentList.none { it.tileId == "comp_expandable_row" }) {
                        repository.insert(TileEntity("comp_expandable_row", "Expandable Row", "More", TileCategory.COMPLICATION.name, 51, isVisible = false, isQqsFavorite = false, settingsAction = Settings.ACTION_SETTINGS))
                    }
                    if (currentList.none { it.tileId == "comp_randomizer" }) {
                        repository.insert(TileEntity("comp_randomizer", "Randomizer", "Tap to roll", TileCategory.COMPLICATION.name, 52, isVisible = false, isQqsFavorite = false, settingsAction = Settings.ACTION_SETTINGS))
                    }
                    if (currentList.none { it.tileId == "comp_notification_radar" }) {
                        repository.insert(TileEntity("comp_notification_radar", "Notification Radar", "0 unread", TileCategory.COMPLICATION.name, 53, isVisible = false, isQqsFavorite = false, settingsAction = Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                    }
                    if (currentList.none { it.tileId == "comp_tilt_fluid" }) {
                        repository.insert(TileEntity("comp_tilt_fluid", "Tilt Fluid Pill", "Battery fluid", TileCategory.COMPLICATION.name, 54, isVisible = false, isQqsFavorite = false, settingsAction = Settings.ACTION_SETTINGS))
                    }
                    // Ensure any QQS-only or Landscape-only spawned multi-instance complications
                    // exist in Room so they survive restarts and resolve cleanly in QQS/Landscape grids.
                    val existingTileIds = currentList.mapTo(mutableSetOf()) { it.tileId }
                    var nextOrderIndex = (currentList.maxOfOrNull { it.orderIndex } ?: 54) + 1
                    val crossModeInstanceIds = buildSet {
                        PanelPreferences.qqsCustomTileIds.value.forEach { if (isComplicationInstanceId(it)) add(it) }
                        PanelPreferences.qqs2x1ComplicationIds.value.forEach { if (isComplicationInstanceId(it)) add(it) }
                        PanelPreferences.qsLandscapeLayout.value.activeTileIds.forEach { if (isComplicationInstanceId(it)) add(it) }
                    }
                    for (instId in crossModeInstanceIds) {
                        if (existingTileIds.add(instId)) {
                            val baseId = complicationBaseId(instId)
                            val baseDef = defaultSystemTiles.firstOrNull { it.tileId == baseId }
                            val instNum = complicationInstanceNumber(instId)
                            val baseLabel = baseDef?.label ?: "Complication"
                            val label = if (instNum != null) "$baseLabel $instNum" else baseLabel
                            ComplicationDataHub.ensureMultiInstanceInitialized(instId)
                            repository.insert(
                                TileEntity(
                                    tileId = instId,
                                    label = label,
                                    subtitle = baseDef?.subtitle ?: "",
                                    categoryName = TileCategory.COMPLICATION.name,
                                    orderIndex = nextOrderIndex++,
                                    isVisible = false,
                                    isQqsFavorite = false,
                                    settingsAction = baseDef?.settingsAction ?: Settings.ACTION_SETTINGS
                                )
                            )
                        }
                    }
                }
            }
        }
    }

    // Combined flow producing list of all QsTileModels with live states
    val allTiles: StateFlow<List<QsTileModel>> = combine(
        repository.allTiles,
        nativeTileManager.isWifiEnabled,
        nativeTileManager.isBluetoothEnabled,
        nativeTileManager.wifiSsid,
        nativeTileManager.bluetoothDeviceName,
        nativeTileManager.isTorchEnabled,
        nativeTileManager.isAutoRotateEnabled,
        nativeTileManager.isDndEnabled,
        nativeTileManager.isAirplaneModeEnabled,
        nativeTileManager.isLocationEnabled,
        nativeTileManager.isCellularEnabled,
        nativeTileManager.isHotspotEnabled,
        nativeTileManager.isBatterySaverEnabled,
        nativeTileManager.isNfcEnabled,
        nativeTileManager.isDarkThemeEnabled,
        nativeTileManager.isAodEnabled,
        nativeTileManager.isAmbientDisplayEnabled,
        nativeTileManager.isCaffeineEnabled,
        nativeTileManager.isHeadsUpEnabled,
        nativeTileManager.isScreenRecording,
        nativeTileManager.customRomTileStates,
        externalTileScanner.scannedTiles,
        TileCommandRepository.tileConfigs,
        forcedStates,
        customTileActiveStates,
        nativeTileManager.isWifiConnected,
        PanelPreferences.panelStyle,
        nativeTileManager.batteryPercentage,
        nativeTileManager.isBatteryCharging,
        nativeTileManager.brightness,
        nativeTileManager.mediaVolume,
        PanelPreferences.complicationSublinePlacement,
        ComplicationDataHub.snapshot,
        MediaSessionManagerHelper.mediaState,
        nativeTileManager.bluetoothBatteryLevel,
        PanelPreferences.minBrightness,
        PanelPreferences.maxBrightness,
        QsAppWidgetHostManager.boundWidgets
    ) { args ->
        @Suppress("UNCHECKED_CAST")
        val entities = args[0] as List<TileEntity>
        val wifiOn = args[1] as Boolean
        val btOn = args[2] as Boolean
        val wifiSsidName = args[3] as? String
        val btDeviceName = args[4] as? String
        val torchOn = args[5] as Boolean
        val rotateOn = args[6] as Boolean
        val dndOn = args[7] as Boolean
        val airplaneOn = args[8] as Boolean
        val locationOn = args[9] as Boolean
        val cellularOn = args[10] as Boolean
        val hotspotOn = args[11] as Boolean
        val batterySaverOn = args[12] as Boolean
        val nfcOn = args[13] as Boolean
        val darkThemeOn = args[14] as Boolean
        val aodOn = args[15] as Boolean
        val ambientDisplayOn = args[16] as Boolean
        val caffeineOn = args[17] as Boolean
        val headsUpOn = args[18] as Boolean
        val screenRecordOn = args[19] as Boolean
        @Suppress("UNCHECKED_CAST")
        val customStates = args[20] as Map<String, Boolean>
        @Suppress("UNCHECKED_CAST")
        val externalTiles = args[21] as List<QsTileModel>
        @Suppress("UNCHECKED_CAST")
        val configsMap = args[22] as Map<String, com.example.model.TileCommandConfig>
        @Suppress("UNCHECKED_CAST")
        val forced = args[23] as Map<String, Boolean>
        @Suppress("UNCHECKED_CAST")
        val customTileStates = args[24] as Map<String, Boolean>
        val wifiConnected = args[25] as Boolean
        val panelStyle = args[26] as com.example.data.QsPanelStyle
        val batteryPct = args[27] as Int
        val batteryCharging = args[28] as Boolean
        val brightnessVal = args[29] as Int
        val mediaVol = args[30] as Float
        val sublinePlacement = args[31] as ComplicationSublinePlacement
        val compSnap = args[32] as ComplicationSnapshot
        val activeMedia = args[33] as? MediaState
        val btBatteryLevel = args[34] as? Int
        val minB = args[35] as Int
        val maxB = args[36] as Int
        @Suppress("UNCHECKED_CAST")
        val boundWidgetMap = args[37] as Map<Int, BoundAppWidgetMeta>
        val storageStats = ComplicationTileController.readInternalStorageFraction()

        val externalMap = externalTiles.associateBy { it.id }

        val dbTiles = entities.sortedBy { it.orderIndex }.map { entity ->
            val appWidgetId = com.example.ui.overlay.extractAppWidgetId(entity.tileId)
            val isAppWidget = appWidgetId != null || entity.categoryName.equals(TileCategory.WIDGET.name, ignoreCase = true)
            val isThirdParty = !isAppWidget && (
                entity.isExternal ||
                    entity.categoryName.equals("THIRD_PARTY", ignoreCase = true) ||
                    entity.categoryName.equals("EXTERNAL", ignoreCase = true) ||
                    entity.tileId.contains("/") ||
                    entity.packageName != null
                )

            if (isAppWidget) {
                val meta = appWidgetId?.let { boundWidgetMap[it] }
                QsTileModel(
                    id = entity.tileId,
                    label = meta?.label ?: entity.label.ifBlank { "App Widget" },
                    subtitle = meta?.appName ?: entity.subtitle.ifBlank { "Widget" },
                    state = TileState.INACTIVE,
                    iconVector = Icons.Default.Widgets,
                    category = TileCategory.WIDGET,
                    isExternal = false,
                    packageName = null,
                    serviceClassName = null,
                    settingsAction = null,
                    orderIndex = entity.orderIndex,
                    isVisible = entity.isVisible,
                    isQqsFavorite = entity.isQqsFavorite
                )
            } else if (isThirdParty) {
                val ext = externalMap[entity.tileId] ?: externalMap.values.firstOrNull {
                    (entity.packageName != null && it.packageName == entity.packageName && it.serviceClassName == entity.serviceClassName) ||
                    (entity.tileId.contains("/") && it.packageName == entity.tileId.substringBefore('/') && it.serviceClassName == entity.tileId.substringAfter('/')) ||
                    (it.id == entity.tileId)
                }
                val pkg = entity.packageName ?: if (entity.tileId.contains("/")) entity.tileId.substringBefore('/') else ext?.packageName
                val cls = entity.serviceClassName ?: if (entity.tileId.contains("/")) entity.tileId.substringAfter('/') else ext?.serviceClassName
                val compId = if (pkg != null && cls != null) "$pkg/$cls" else entity.tileId

                val state = if (!entity.isVisible) {
                    TileState.UNAVAILABLE
                } else {
                    TileState.INACTIVE
                }
                val sub = ext?.subtitle ?: entity.subtitle.ifBlank { "" }

                QsTileModel(
                    id = compId,
                    label = ext?.label ?: entity.label,
                    subtitle = sub,
                    state = state,
                    category = TileCategory.THIRD_PARTY,
                    externalDrawable = ext?.externalDrawable,
                    isExternal = true,
                    packageName = pkg,
                    serviceClassName = cls,
                    settingsAction = entity.settingsAction,
                    orderIndex = entity.orderIndex,
                    isVisible = entity.isVisible,
                    isQqsFavorite = entity.isQqsFavorite
                )
            } else {
                val baseTileId = complicationBaseId(entity.tileId)
                val config = configsMap[entity.tileId] ?: com.example.model.TileCommandConfig(entity.tileId)
                val customOn = customStates[entity.tileId] == true
                var (state, vector, sub) = when (baseTileId) {
                    "wifi" -> {
                        val wifiSubtitle = resolveWifiSubtitle(
                            wifiOn = wifiOn,
                            wifiConnected = wifiConnected,
                            wifiSsidName = wifiSsidName,
                            panelStyle = panelStyle
                        )
                        Triple(if (wifiOn) TileState.ACTIVE else TileState.INACTIVE, Icons.Default.Wifi, wifiSubtitle)
                    }
                    "bluetooth" -> {
                        val btSubtitle = resolveBluetoothSubtitle(
                            btOn = btOn,
                            btDeviceName = btDeviceName,
                            panelStyle = panelStyle
                        )
                        Triple(if (btOn) TileState.ACTIVE else TileState.INACTIVE, Icons.Default.Bluetooth, btSubtitle)
                    }
                    "torch" -> Triple(if (torchOn) TileState.ACTIVE else TileState.INACTIVE, if (torchOn) Icons.Default.FlashlightOn else Icons.Default.FlashlightOff, if (torchOn) "On" else "Off")
                    "autorotate" -> Triple(if (rotateOn) TileState.ACTIVE else TileState.INACTIVE, Icons.Default.ScreenRotation, if (rotateOn) "Auto" else "Locked")
                    "dnd" -> Triple(if (dndOn) TileState.ACTIVE else TileState.INACTIVE, Icons.Default.DoNotDisturb, if (dndOn) "Priority" else "Off")
                    "airplane" -> Triple(if (airplaneOn) TileState.ACTIVE else TileState.INACTIVE, Icons.Default.Flight, if (airplaneOn) "On" else "Off")
                    "location" -> Triple(if (locationOn) TileState.ACTIVE else TileState.INACTIVE, Icons.Default.LocationOn, if (locationOn) "High accuracy" else "Off")
                    "cellular" -> Triple(if (cellularOn) TileState.ACTIVE else TileState.INACTIVE, Icons.Default.CellTower, if (cellularOn) "LTE / 5G" else "Off")
                    "hotspot" -> Triple(if (hotspotOn) TileState.ACTIVE else TileState.INACTIVE, Icons.Default.WifiTethering, if (hotspotOn) "Active" else "Off")
                    "battery_saver" -> Triple(if (batterySaverOn) TileState.ACTIVE else TileState.INACTIVE, Icons.Default.BatterySaver, if (batterySaverOn) "On" else "Off")
                    "nfc" -> Triple(if (nfcOn) TileState.ACTIVE else TileState.INACTIVE, Icons.Default.Nfc, if (nfcOn) "On" else "Off")
                    "dark_mode" -> resolveDarkModeTileState(darkThemeOn = darkThemeOn, batterySaverOn = batterySaverOn)

                    // Custom ROM / System Tiles
                    "caffeine" -> Triple(if (caffeineOn) TileState.ACTIVE else TileState.INACTIVE, Icons.Default.LocalCafe, if (caffeineOn) "Active" else "Off")
                    "heads_up" -> Triple(if (headsUpOn) TileState.ACTIVE else TileState.INACTIVE, Icons.Default.NotificationsActive, if (headsUpOn) "Enabled" else "Disabled")
                    "aod" -> Triple(if (aodOn) TileState.ACTIVE else TileState.INACTIVE, Icons.Default.Wallpaper, if (aodOn) "On" else "Off")
                    "ambient_display" -> Triple(if (ambientDisplayOn) TileState.ACTIVE else TileState.INACTIVE, Icons.Default.Visibility, if (ambientDisplayOn) "On" else "Off")
                    "sound_search" -> Triple(TileState.INACTIVE, Icons.Default.Headphones, "Identify")
                    "cpu_info" -> Triple(if (customOn) TileState.ACTIVE else TileState.INACTIVE, Icons.Default.Memory, if (customOn) "Overlay On" else "Off")
                    "fps_info" -> Triple(if (customOn) TileState.ACTIVE else TileState.INACTIVE, Icons.Default.Speed, if (customOn) "Overlay On" else "Off")
                    "reading_mode" -> Triple(if (customOn) TileState.ACTIVE else TileState.INACTIVE, Icons.Default.Visibility, if (customOn) "Warm" else "Off")
                    "sound_profile" -> Triple(if (customOn) TileState.ACTIVE else TileState.INACTIVE, Icons.Default.VolumeUp, if (customOn) "Ring" else "Vibrate")
                    "screenshot" -> Triple(TileState.INACTIVE, Icons.Default.CameraAlt, "Capture")
                    "screenrecord" -> Triple(if (screenRecordOn) TileState.ACTIVE else TileState.INACTIVE, Icons.Default.Videocam, if (screenRecordOn) "Recording..." else "Record")
                    "settings" -> Triple(TileState.INACTIVE, Icons.Default.Settings, "System")
                    "customize" -> Triple(TileState.INACTIVE, Icons.Default.Layers, "Quick Panel")
                    "comp_battery" -> {
                        val icon = when {
                            batteryCharging -> Icons.Default.BatteryChargingFull
                            batterySaverOn -> Icons.Default.BatterySaver
                            else -> Icons.Default.BatteryFull
                        }
                        val subText = when {
                            batteryCharging -> "Charging"
                            batterySaverOn -> "Saver On"
                            else -> "$batteryPct%"
                        }
                        Triple(if (batteryCharging || batterySaverOn) TileState.ACTIVE else TileState.INACTIVE, icon, subText)
                    }
                    "comp_storage" -> Triple(TileState.INACTIVE, Icons.Default.Storage, "${storageStats.second} used")
                    "comp_brightness" -> {
                        val clampedB = brightnessVal.toFloat().coerceIn(minB.toFloat(), maxB.toFloat())
                        val range = (maxB - minB).coerceAtLeast(1)
                        val pct = (((clampedB - minB) / range) * 100).toInt().coerceIn(0, 100)
                        val icon = when {
                            pct >= 70 -> Icons.Default.BrightnessHigh
                            pct >= 35 -> Icons.Default.BrightnessMedium
                            else -> Icons.Default.BrightnessLow
                        }
                        Triple(if (pct >= 50) TileState.ACTIVE else TileState.INACTIVE, icon, "$pct%")
                    }
                    "comp_volume" -> {
                        val pct = (mediaVol.coerceIn(0f, 1f) * 100f).toInt()
                        val icon = if (dndOn || pct == 0) Icons.Default.VolumeOff else Icons.Default.VolumeUp
                        val subText = if (dndOn) "DND" else "$pct%"
                        Triple(if (!dndOn && pct > 0) TileState.ACTIVE else TileState.INACTIVE, icon, subText)
                    }
                    "comp_bt_battery" -> {
                        val hasDevice = !btDeviceName.isNullOrBlank()
                        val subText = when {
                            hasDevice && btBatteryLevel != null -> "$btDeviceName ($btBatteryLevel%)"
                            hasDevice -> btDeviceName!!
                            btOn -> "No Device"
                            else -> "Off"
                        }
                        Triple(if (btOn) TileState.ACTIVE else TileState.INACTIVE, Icons.Default.Bluetooth, subText)
                    }
                    "comp_cpu" -> {
                        val cpu = compSnap.cpu
                        Triple(TileState.INACTIVE, Icons.Default.Memory, "${cpu.loadPct}%")
                    }
                    "comp_ram" -> {
                        val ram = compSnap.ram
                        val ramSub = if (ram.totalGb > 0f) {
                            String.format(Locale.US, "%.1f/%.1fG", ram.usedGb, ram.totalGb)
                        } else "${ram.usagePct}%"
                        Triple(TileState.INACTIVE, Icons.Default.Storage, ramSub)
                    }
                    "comp_net_speed" -> {
                        val net = compSnap.netSpeed
                        Triple(if (net.totalBytesPerSec > 2048L) TileState.ACTIVE else TileState.INACTIVE, Icons.Default.Speed, net.detailedSubtitle)
                    }
                    "comp_timer" -> {
                        val t = compSnap.timerFor(entity.tileId)
                        Triple(if (t.isRunning || t.isFinished) TileState.ACTIVE else TileState.INACTIVE, Icons.Default.Timer, t.detailedSubtitle)
                    }
                    "comp_stopwatch" -> {
                        val sw = compSnap.stopwatchFor(entity.tileId)
                        Triple(if (sw.isRunning) TileState.ACTIVE else TileState.INACTIVE, Icons.Default.AvTimer, sw.detailedSubtitle)
                    }
                    "comp_media_progress" -> {
                        val subText = activeMedia?.title?.takeIf { it.isNotBlank() }
                            ?: if (activeMedia?.isPlaying == true) "Playing" else "No Media"
                        Triple(if (activeMedia?.isPlaying == true) TileState.ACTIVE else TileState.INACTIVE, Icons.Default.MusicNote, subText)
                    }
                    "comp_countdown" -> {
                        val cd = compSnap.countdownFor(entity.tileId)
                        Triple(if (cd.isPast) TileState.ACTIVE else TileState.INACTIVE, Icons.Default.Event, cd.detailedSubtitle)
                    }
                    "comp_signal" -> {
                        val sig = compSnap.signal
                        Triple(if (sig.isConnected) TileState.ACTIVE else TileState.INACTIVE, Icons.Default.SignalCellularAlt, sig.detailedSubtitle)
                    }
                    "comp_download" -> {
                        val dl = compSnap.downloads
                        Triple(if (dl.isDownloading) TileState.ACTIVE else TileState.INACTIVE, Icons.Default.Download, dl.detailedSubtitle)
                    }
                    "comp_lux" -> {
                        val lux = compSnap.lux
                        Triple(if (lux.hasSensor && lux.lux >= 100f) TileState.ACTIVE else TileState.INACTIVE, Icons.Default.WbSunny, lux.detailedSubtitle)
                    }
                    "comp_visualizer" -> {
                        val isPlaying = com.example.service.AudioVisualizerCaptureEngine.isPlaybackActiveNow(context)
                        val realTitle = MediaSessionManagerHelper.realMediaTrackTitle()
                        val visSub = when {
                            isPlaying -> realTitle ?: "Playing"
                            else -> "Idle"
                        }
                        Triple(if (isPlaying) TileState.ACTIVE else TileState.INACTIVE, Icons.Default.GraphicEq, visSub)
                    }
                    "comp_tile_grid" -> {
                        val cfg = compSnap.tileGridConfigFor(entity.tileId)
                        val assigned = cfg.assignedActiveCount
                        val activeSlots = cfg.normalizedSlotCount
                        Triple(
                            if (assigned > 0) TileState.ACTIVE else TileState.INACTIVE,
                            Icons.Default.GridView,
                            "$assigned/$activeSlots slots"
                        )
                    }
                    "comp_comp_grid" -> {
                        val cfg = compSnap.complicationGridConfigFor(entity.tileId)
                        val activeCount = cfg.assignedActiveCount
                        Triple(
                            if (activeCount > 0) TileState.ACTIVE else TileState.INACTIVE,
                            Icons.Default.Widgets,
                            "$activeCount/${com.example.model.ComplicationGridConfig.MAX_SLOTS} • ${cfg.layoutMode.label}"
                        )
                    }
                    "comp_notes" -> {
                        val cfg = compSnap.notesFor(entity.tileId)
                        Triple(
                            if (cfg.hasContent) TileState.ACTIVE else TileState.INACTIVE,
                            Icons.Default.Description,
                            cfg.previewLine
                        )
                    }
                    "comp_checklist" -> {
                        val cfg = compSnap.checklistFor(entity.tileId)
                        Triple(
                            if (cfg.isAllDone || cfg.completedCount > 0) TileState.ACTIVE else TileState.INACTIVE,
                            Icons.Default.Checklist,
                            if (cfg.totalCount == 0) "No tasks" else "${cfg.completedCount}/${cfg.totalCount} done"
                        )
                    }
                    "comp_app_launcher" -> {
                        val cfg = compSnap.appLauncherFor(entity.tileId)
                        Triple(
                            if (cfg.normalizedApps.isNotEmpty()) TileState.ACTIVE else TileState.INACTIVE,
                            Icons.Default.Apps,
                            cfg.compactSubline
                        )
                    }
                    "comp_habit_counter" -> {
                        val cfg = compSnap.habitCounterFor(entity.tileId)
                        Triple(
                            if (cfg.safeCount > 0) TileState.ACTIVE else TileState.INACTIVE,
                            Icons.Default.Repeat,
                            cfg.formattedValue
                        )
                    }
                    "comp_goal_progress" -> {
                        val cfg = compSnap.goalProgressFor(entity.tileId)
                        Triple(
                            if (cfg.isCompleted || cfg.safeCurrent > 0) TileState.ACTIVE else TileState.INACTIVE,
                            Icons.Default.Flag,
                            cfg.formattedRatio
                        )
                    }
                    "comp_photo" -> {
                        val cfg = compSnap.photoFor(entity.tileId)
                        Triple(
                            if (cfg.hasImage) TileState.ACTIVE else TileState.INACTIVE,
                            Icons.Default.Photo,
                            cfg.compactSubline
                        )
                    }
                    "comp_text_name" -> {
                        val cfg = compSnap.textNameFor(entity.tileId)
                        Triple(
                            if (cfg.text.isNotBlank()) TileState.ACTIVE else TileState.INACTIVE,
                            Icons.Default.TextFields,
                            cfg.compactSubline
                        )
                    }
                    "comp_clipboard_snippet" -> {
                        val cfg = compSnap.clipboardSnippetFor(entity.tileId)
                        val history = compSnap.clipboardHistory
                        val latest = history.firstOrNull()?.previewLine
                        val hasAny = history.isNotEmpty() || cfg.hasSnippet
                        val subText = when {
                            !hasAny -> "Empty"
                            cfg.maskPreview -> "••••••••"
                            !latest.isNullOrBlank() -> latest
                            else -> cfg.previewLine
                        }
                        Triple(
                            if (hasAny) TileState.ACTIVE else TileState.INACTIVE,
                            com.example.ui.tile.QsTileIconHelper.clipboardSnippetIconVector(cfg.resolvedIcon),
                            subText
                        )
                    }
                    "comp_expandable_row" -> {
                        val cfg = compSnap.expandableRowFor(entity.tileId)
                        Triple(
                            if (cfg.itemCount > 0) TileState.ACTIVE else TileState.INACTIVE,
                            com.example.ui.tile.QsTileIconHelper.expandableRowIconVector(cfg.resolvedHeaderIcon),
                            cfg.compactSubline
                        )
                    }
                    "comp_randomizer" -> {
                        val cfg = compSnap.randomizerFor(entity.tileId)
                        Triple(
                            if (cfg.lastResult.isNotBlank()) TileState.ACTIVE else TileState.INACTIVE,
                            Icons.Default.Casino,
                            cfg.displayResult
                        )
                    }
                    "comp_notification_radar" -> {
                        val cfg = compSnap.notificationRadarFor(entity.tileId)
                        val today = ComplicationDataHub.dailyNotificationCount.value
                        Triple(
                            if (today > 0) TileState.ACTIVE else TileState.INACTIVE,
                            Icons.Default.NotificationsActive,
                            "${cfg.mode.label} • $today today"
                        )
                    }
                    "comp_tilt_fluid" -> {
                        val cfg = compSnap.tiltFluidFor(entity.tileId)
                        Triple(
                            TileState.ACTIVE,
                            Icons.Default.WaterDrop,
                            cfg.fillMode.label
                        )
                    }

                    else -> Triple(if (customOn) TileState.ACTIVE else TileState.INACTIVE, Icons.Default.Wifi, "Toggle")
                }

                val complicationSpec: ComplicationTileModel? = when (baseTileId) {
                    "comp_battery" -> {
                        ComplicationTileModel(
                            id = entity.tileId,
                            title = entity.label,
                            subline = "$batteryPct%",
                            progress = (batteryPct / 100f).coerceIn(0f, 1f),
                            icon = vector,
                            accentColor = null,
                            isActive = batteryCharging || batterySaverOn,
                            sublinePlacement = sublinePlacement,
                            layoutMode = ComplicationLayoutMode.ADAPTIVE,
                            tapAction = ComplicationAction.Toggle(
                                tileId = "battery_saver",
                                isActive = batterySaverOn
                            ),
                            settingsAction = entity.settingsAction ?: Settings.ACTION_BATTERY_SAVER_SETTINGS
                        )
                    }
                    "comp_storage" -> {
                        ComplicationTileModel(
                            id = entity.tileId,
                            title = entity.label,
                            subline = storageStats.second,
                            progress = storageStats.first,
                            icon = Icons.Default.Storage,
                            accentColor = null,
                            isActive = false,
                            sublinePlacement = sublinePlacement,
                            layoutMode = ComplicationLayoutMode.ADAPTIVE,
                            tapAction = ComplicationAction.Shortcut(
                                shortcutId = "open_storage",
                                intentAction = Settings.ACTION_INTERNAL_STORAGE_SETTINGS
                            ),
                            settingsAction = entity.settingsAction ?: Settings.ACTION_INTERNAL_STORAGE_SETTINGS
                        )
                    }
                    "comp_brightness" -> {
                        val clampedB = brightnessVal.toFloat().coerceIn(minB.toFloat(), maxB.toFloat())
                        val range = (maxB - minB).coerceAtLeast(1)
                        val brightPct = (((clampedB - minB) / range) * 100).toInt().coerceIn(0, 100)
                        val brightFrac = (clampedB - minB) / range
                        val isAutoBright = compSnap.lux.isAutoBrightnessEnabled
                        ComplicationTileModel(
                            id = entity.tileId,
                            title = entity.label,
                            subline = "$brightPct%",
                            progress = brightFrac,
                            icon = vector,
                            accentColor = null,
                            isActive = brightPct >= 50,
                            sublinePlacement = sublinePlacement,
                            layoutMode = ComplicationLayoutMode.ADAPTIVE,
                            tapAction = ComplicationAction.Toggle(
                                tileId = "auto_brightness_toggle",
                                isActive = isAutoBright
                            ),
                            settingsAction = entity.settingsAction ?: Settings.ACTION_DISPLAY_SETTINGS
                        )
                    }
                    "comp_volume" -> {
                        val volFrac = mediaVol.coerceIn(0f, 1f)
                        val volPct = (volFrac * 100f).toInt()
                        ComplicationTileModel(
                            id = entity.tileId,
                            title = entity.label,
                            subline = if (dndOn) "DND" else "$volPct%",
                            progress = volFrac,
                            icon = vector,
                            accentColor = null,
                            isActive = !dndOn && volPct > 0,
                            sublinePlacement = sublinePlacement,
                            layoutMode = ComplicationLayoutMode.ADAPTIVE,
                            tapAction = ComplicationAction.Toggle(
                                tileId = "volume_mute",
                                isActive = !dndOn && volPct > 0
                            ),
                            settingsAction = entity.settingsAction ?: Settings.ACTION_SOUND_SETTINGS
                        )
                    }
                    "comp_bt_battery" -> {
                        val hasDevice = !btDeviceName.isNullOrBlank()
                        val effectivePct = btBatteryLevel ?: if (hasDevice) 100 else 0
                        ComplicationTileModel(
                            id = entity.tileId,
                            title = entity.label,
                            subline = if (hasDevice) "${effectivePct}%" else if (btOn) "On" else "Off",
                            progress = if (hasDevice) (effectivePct / 100f).coerceIn(0f, 1f) else 0f,
                            icon = vector,
                            accentColor = null,
                            isActive = btOn,
                            sublinePlacement = sublinePlacement,
                            layoutMode = ComplicationLayoutMode.ADAPTIVE,
                            tapAction = ComplicationAction.Toggle(
                                tileId = "bluetooth",
                                isActive = btOn
                            ),
                            settingsAction = entity.settingsAction ?: Settings.ACTION_BLUETOOTH_SETTINGS
                        )
                    }
                    "comp_cpu" -> {
                        val cpu = compSnap.cpu
                        ComplicationTileModel(
                            id = entity.tileId,
                            title = entity.label,
                            subline = "${cpu.loadPct}%",
                            progress = cpu.progress,
                            icon = Icons.Default.Memory,
                            accentColor = ComplicationDataHub.loadGradientColor(cpu.progress),
                            isActive = false,
                            sublinePlacement = sublinePlacement,
                            layoutMode = ComplicationLayoutMode.ADAPTIVE,
                            tapAction = ComplicationAction.Shortcut(shortcutId = "micro:CPU_MONITOR"),
                            settingsAction = entity.settingsAction ?: Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS
                        )
                    }
                    "comp_ram" -> {
                        val ram = compSnap.ram
                        ComplicationTileModel(
                            id = entity.tileId,
                            title = entity.label,
                            subline = "${ram.usagePct}%",
                            progress = ram.progress,
                            icon = Icons.Default.Storage,
                            accentColor = ComplicationDataHub.loadGradientColor(ram.progress),
                            isActive = false,
                            sublinePlacement = sublinePlacement,
                            layoutMode = ComplicationLayoutMode.ADAPTIVE,
                            tapAction = ComplicationAction.Shortcut(shortcutId = "micro:RAM_MONITOR"),
                            settingsAction = entity.settingsAction ?: Settings.ACTION_DEVICE_INFO_SETTINGS
                        )
                    }
                    "comp_net_speed" -> {
                        val net = compSnap.netSpeed
                        ComplicationTileModel(
                            id = entity.tileId,
                            title = entity.label,
                            subline = net.compactSubline,
                            progress = net.progress,
                            icon = Icons.Default.Speed,
                            accentColor = null,
                            isActive = net.totalBytesPerSec > 2048L,
                            sublinePlacement = sublinePlacement,
                            layoutMode = ComplicationLayoutMode.ADAPTIVE,
                            tapAction = ComplicationAction.Toggle(
                                tileId = "wifi_or_cellular",
                                isActive = wifiOn || cellularOn
                            ),
                            settingsAction = entity.settingsAction ?: Settings.ACTION_WIRELESS_SETTINGS
                        )
                    }
                    "comp_timer" -> {
                        val t = compSnap.timerFor(entity.tileId)
                        ComplicationTileModel(
                            id = entity.tileId,
                            title = if (t.isSyncedExternal) (t.externalTitle?.take(14) ?: entity.label) else entity.label,
                            subline = t.compactSubline,
                            progress = t.progress,
                            icon = Icons.Default.Timer,
                            accentColor = null,
                            isActive = t.isRunning || t.isFinished,
                            sublinePlacement = sublinePlacement,
                            layoutMode = ComplicationLayoutMode.ADAPTIVE,
                            tapAction = ComplicationAction.Toggle(tileId = "timer_toggle:${entity.tileId}", isActive = t.isRunning || t.isFinished),
                            settingsAction = entity.settingsAction ?: Settings.ACTION_DATE_SETTINGS
                        )
                    }
                    "comp_stopwatch" -> {
                        val sw = compSnap.stopwatchFor(entity.tileId)
                        ComplicationTileModel(
                            id = entity.tileId,
                            title = entity.label,
                            subline = sw.compactSubline,
                            progress = sw.progress,
                            icon = Icons.Default.AvTimer,
                            accentColor = null,
                            isActive = sw.isRunning,
                            sublinePlacement = sublinePlacement,
                            layoutMode = ComplicationLayoutMode.ADAPTIVE,
                            tapAction = ComplicationAction.Toggle(tileId = "stopwatch_toggle:${entity.tileId}", isActive = sw.isRunning),
                            settingsAction = entity.settingsAction ?: Settings.ACTION_DATE_SETTINGS
                        )
                    }
                    "comp_media_progress" -> {
                        val isPlaying = activeMedia?.isPlaying == true
                        val mediaSubline = when {
                            activeMedia == null -> "Idle"
                            activeMedia.totalDurationMs > 0L -> ComplicationDataHub.formatDurationCompact(activeMedia.currentPositionMs)
                            isPlaying -> "Playing"
                            else -> "Paused"
                        }
                        ComplicationTileModel(
                            id = entity.tileId,
                            title = activeMedia?.title?.takeIf { it.isNotBlank() } ?: entity.label,
                            subline = mediaSubline,
                            progress = activeMedia?.progress?.coerceIn(0f, 1f) ?: 0f,
                            icon = Icons.Default.MusicNote,
                            accentColor = null,
                            isActive = isPlaying,
                            sublinePlacement = sublinePlacement,
                            layoutMode = ComplicationLayoutMode.ADAPTIVE,
                            tapAction = ComplicationAction.Shortcut(shortcutId = "open_media_session"),
                            settingsAction = entity.settingsAction ?: Settings.ACTION_SOUND_SETTINGS
                        )
                    }
                    "comp_countdown" -> {
                        val cd = compSnap.countdownFor(entity.tileId)
                        ComplicationTileModel(
                            id = entity.tileId,
                            title = cd.eventName,
                            subline = cd.compactSubline,
                            progress = cd.progress,
                            icon = Icons.Default.Event,
                            accentColor = null,
                            isActive = cd.isPast,
                            sublinePlacement = sublinePlacement,
                            layoutMode = ComplicationLayoutMode.ADAPTIVE,
                            tapAction = ComplicationAction.Shortcut(shortcutId = "micro:EVENT_COUNTDOWN:${entity.tileId}"),
                            settingsAction = entity.settingsAction ?: Settings.ACTION_DATE_SETTINGS
                        )
                    }
                    "comp_signal" -> {
                        val sig = compSnap.signal
                        ComplicationTileModel(
                            id = entity.tileId,
                            title = entity.label,
                            subline = sig.networkTypeShort,
                            progress = sig.progress,
                            icon = Icons.Default.SignalCellularAlt,
                            accentColor = null,
                            isActive = sig.isConnected,
                            sublinePlacement = sublinePlacement,
                            layoutMode = ComplicationLayoutMode.ADAPTIVE,
                            tapAction = ComplicationAction.Toggle(
                                tileId = "wifi_or_cellular",
                                isActive = sig.isConnected || wifiOn || cellularOn
                            ),
                            settingsAction = entity.settingsAction ?: Settings.ACTION_WIFI_SETTINGS
                        )
                    }
                    "comp_download" -> {
                        val dl = compSnap.downloads
                        ComplicationTileModel(
                            id = entity.tileId,
                            title = entity.label,
                            subline = dl.compactSubline,
                            progress = dl.overallProgress,
                            icon = Icons.Default.Download,
                            accentColor = null,
                            isActive = dl.isDownloading,
                            sublinePlacement = sublinePlacement,
                            layoutMode = ComplicationLayoutMode.ADAPTIVE,
                            tapAction = ComplicationAction.Shortcut(shortcutId = "open_download_app"),
                            settingsAction = entity.settingsAction ?: Settings.ACTION_SETTINGS
                        )
                    }
                    "comp_lux" -> {
                        val lux = compSnap.lux
                        ComplicationTileModel(
                            id = entity.tileId,
                            title = entity.label,
                            subline = lux.compactSubline,
                            progress = lux.progress,
                            icon = Icons.Default.WbSunny,
                            accentColor = null,
                            isActive = lux.hasSensor && lux.lux >= 100f,
                            sublinePlacement = sublinePlacement,
                            layoutMode = ComplicationLayoutMode.ADAPTIVE,
                            tapAction = ComplicationAction.Shortcut(shortcutId = "micro:LUX_METER"),
                            settingsAction = entity.settingsAction ?: Settings.ACTION_DISPLAY_SETTINGS
                        )
                    }
                    "comp_visualizer" -> {
                        val isPlaying = com.example.service.AudioVisualizerCaptureEngine.isPlaybackActiveNow(context)
                        val realTitle = MediaSessionManagerHelper.realMediaTrackTitle()
                        ComplicationTileModel(
                            id = entity.tileId,
                            title = entity.label,
                            subline = if (isPlaying) (realTitle ?: "Playing") else "Idle",
                            progress = if (isPlaying) 0.5f else 0f,
                            icon = Icons.Default.GraphicEq,
                            accentColor = null,
                            isActive = isPlaying,
                            sublinePlacement = sublinePlacement,
                            layoutMode = ComplicationLayoutMode.ADAPTIVE,
                            tapAction = ComplicationAction.Shortcut(shortcutId = "open_media_session"),
                            settingsAction = entity.settingsAction ?: Settings.ACTION_SOUND_SETTINGS
                        )
                    }
                    "comp_tile_grid" -> {
                        val cfg = compSnap.tileGridConfigFor(entity.tileId)
                        val assigned = cfg.assignedActiveCount
                        val activeSlots = cfg.normalizedSlotCount
                        ComplicationTileModel(
                            id = entity.tileId,
                            title = entity.label,
                            subline = "$assigned/$activeSlots",
                            progress = (assigned.toFloat() / activeSlots.toFloat()).coerceIn(0f, 1f),
                            icon = Icons.Default.GridView,
                            accentColor = null,
                            isActive = assigned > 0,
                            sublinePlacement = sublinePlacement,
                            layoutMode = ComplicationLayoutMode.ADAPTIVE,
                            tapAction = ComplicationAction.Shortcut(shortcutId = "tile_grid_no_tap"),
                            settingsAction = entity.settingsAction ?: Settings.ACTION_SETTINGS
                        )
                    }
                    "comp_comp_grid" -> {
                        val cfg = compSnap.complicationGridConfigFor(entity.tileId)
                        val activeCount = cfg.assignedActiveCount
                        ComplicationTileModel(
                            id = entity.tileId,
                            title = entity.label,
                            subline = "$activeCount/${com.example.model.ComplicationGridConfig.MAX_SLOTS}",
                            progress = (activeCount.toFloat() / com.example.model.ComplicationGridConfig.MAX_SLOTS.toFloat()).coerceIn(0f, 1f),
                            icon = Icons.Default.Widgets,
                            accentColor = null,
                            isActive = activeCount > 0,
                            sublinePlacement = sublinePlacement,
                            layoutMode = ComplicationLayoutMode.ADAPTIVE,
                            tapAction = ComplicationAction.Shortcut(shortcutId = "comp_grid_no_tap"),
                            settingsAction = entity.settingsAction ?: Settings.ACTION_SETTINGS
                        )
                    }
                    "comp_notes" -> {
                        val cfg = compSnap.notesFor(entity.tileId)
                        ComplicationTileModel(
                            id = entity.tileId,
                            title = cfg.resolvedTitle,
                            subline = cfg.compactSubline,
                            progress = if (cfg.hasContent) 1f else 0f,
                            icon = Icons.Default.Description,
                            accentColor = null,
                            isActive = cfg.hasContent,
                            sublinePlacement = sublinePlacement,
                            layoutMode = ComplicationLayoutMode.ADAPTIVE,
                            tapAction = ComplicationAction.Shortcut(shortcutId = "micro:NOTES:${entity.tileId}"),
                            settingsAction = entity.settingsAction ?: Settings.ACTION_SETTINGS
                        )
                    }
                    "comp_checklist" -> {
                        val cfg = compSnap.checklistFor(entity.tileId)
                        ComplicationTileModel(
                            id = entity.tileId,
                            title = cfg.resolvedTitle,
                            subline = cfg.compactSubline,
                            progress = cfg.progress,
                            icon = Icons.Default.Checklist,
                            accentColor = null,
                            isActive = cfg.isAllDone || cfg.completedCount > 0,
                            sublinePlacement = sublinePlacement,
                            layoutMode = ComplicationLayoutMode.ADAPTIVE,
                            tapAction = ComplicationAction.Shortcut(shortcutId = "micro:CHECKLIST:${entity.tileId}"),
                            settingsAction = entity.settingsAction ?: Settings.ACTION_SETTINGS
                        )
                    }
                    "comp_app_launcher" -> {
                        val cfg = compSnap.appLauncherFor(entity.tileId)
                        ComplicationTileModel(
                            id = entity.tileId,
                            title = cfg.resolvedTitle,
                            subline = cfg.compactSubline,
                            progress = (cfg.normalizedApps.size.toFloat() / com.example.model.AppLauncherComplicationConfig.MAX_APPS.toFloat()).coerceIn(0f, 1f),
                            icon = Icons.Default.Apps,
                            accentColor = null,
                            isActive = cfg.normalizedApps.isNotEmpty(),
                            sublinePlacement = sublinePlacement,
                            layoutMode = ComplicationLayoutMode.ADAPTIVE,
                            tapAction = ComplicationAction.Shortcut(shortcutId = "micro:APP_LAUNCHER:${entity.tileId}"),
                            settingsAction = entity.settingsAction ?: Settings.ACTION_SETTINGS
                        )
                    }
                    "comp_habit_counter" -> {
                        val cfg = compSnap.habitCounterFor(entity.tileId)
                        ComplicationTileModel(
                            id = entity.tileId,
                            title = cfg.resolvedTitle,
                            subline = cfg.compactSubline,
                            progress = if (cfg.safeCount > 0) 1f else 0f,
                            icon = Icons.Default.Repeat,
                            accentColor = null,
                            isActive = cfg.safeCount > 0,
                            sublinePlacement = sublinePlacement,
                            layoutMode = ComplicationLayoutMode.ADAPTIVE,
                            tapAction = ComplicationAction.Toggle(tileId = "habit_increment:${entity.tileId}", isActive = cfg.safeCount > 0),
                            settingsAction = entity.settingsAction ?: Settings.ACTION_SETTINGS
                        )
                    }
                    "comp_goal_progress" -> {
                        val cfg = compSnap.goalProgressFor(entity.tileId)
                        ComplicationTileModel(
                            id = entity.tileId,
                            title = cfg.resolvedTitle,
                            subline = cfg.compactSubline,
                            progress = cfg.progress,
                            icon = Icons.Default.Flag,
                            accentColor = null,
                            isActive = cfg.isCompleted || cfg.safeCurrent > 0,
                            sublinePlacement = sublinePlacement,
                            layoutMode = ComplicationLayoutMode.ADAPTIVE,
                            tapAction = ComplicationAction.Toggle(tileId = "goal_increment:${entity.tileId}", isActive = cfg.isCompleted),
                            settingsAction = entity.settingsAction ?: Settings.ACTION_SETTINGS
                        )
                    }
                    "comp_photo" -> {
                        val cfg = compSnap.photoFor(entity.tileId)
                        ComplicationTileModel(
                            id = entity.tileId,
                            title = entity.label,
                            subline = cfg.compactSubline,
                            progress = if (cfg.hasImage) 1f else 0f,
                            icon = Icons.Default.Photo,
                            accentColor = null,
                            isActive = cfg.hasImage,
                            sublinePlacement = sublinePlacement,
                            layoutMode = ComplicationLayoutMode.ADAPTIVE,
                            tapAction = ComplicationAction.Shortcut(shortcutId = "micro:PHOTO:${entity.tileId}"),
                            settingsAction = entity.settingsAction ?: Settings.ACTION_SETTINGS
                        )
                    }
                    "comp_text_name" -> {
                        val cfg = compSnap.textNameFor(entity.tileId)
                        ComplicationTileModel(
                            id = entity.tileId,
                            title = cfg.resolvedText,
                            subline = cfg.compactSubline,
                            progress = 1f,
                            icon = Icons.Default.TextFields,
                            accentColor = null,
                            isActive = true,
                            sublinePlacement = sublinePlacement,
                            layoutMode = ComplicationLayoutMode.ADAPTIVE,
                            tapAction = ComplicationAction.Shortcut(shortcutId = "micro:TEXT_NAME:${entity.tileId}"),
                            settingsAction = entity.settingsAction ?: Settings.ACTION_SETTINGS
                        )
                    }
                    "comp_clipboard_snippet" -> {
                        val cfg = compSnap.clipboardSnippetFor(entity.tileId)
                        val history = compSnap.clipboardHistory
                        val latest = history.firstOrNull()?.previewLine
                        val hasAny = history.isNotEmpty() || cfg.hasSnippet
                        val subText = when {
                            !hasAny -> "Empty"
                            cfg.maskPreview -> "Hidden"
                            !latest.isNullOrBlank() -> latest.take(18)
                            else -> cfg.compactSubline
                        }
                        ComplicationTileModel(
                            id = entity.tileId,
                            title = cfg.resolvedTitle,
                            subline = subText,
                            progress = if (hasAny) 1f else 0f,
                            icon = com.example.ui.tile.QsTileIconHelper.clipboardSnippetIconVector(cfg.resolvedIcon),
                            accentColor = cfg.customAccentColorArgb?.let { Color(it) },
                            isActive = hasAny,
                            sublinePlacement = sublinePlacement,
                            layoutMode = ComplicationLayoutMode.ADAPTIVE,
                            tapAction = ComplicationAction.Shortcut(shortcutId = "micro:CLIPBOARD_SNIPPET:${entity.tileId}"),
                            settingsAction = entity.settingsAction ?: Settings.ACTION_SETTINGS
                        )
                    }
                    "comp_expandable_row" -> {
                        val cfg = compSnap.expandableRowFor(entity.tileId)
                        ComplicationTileModel(
                            id = entity.tileId,
                            title = cfg.resolvedLabel,
                            subline = cfg.compactSubline,
                            progress = if (cfg.itemCount > 0) 1f else 0f,
                            icon = com.example.ui.tile.QsTileIconHelper.expandableRowIconVector(cfg.resolvedHeaderIcon),
                            accentColor = null,
                            isActive = cfg.itemCount > 0,
                            sublinePlacement = sublinePlacement,
                            layoutMode = ComplicationLayoutMode.ADAPTIVE,
                            tapAction = ComplicationAction.Shortcut(shortcutId = "expandable_row_toggle:${entity.tileId}"),
                            settingsAction = entity.settingsAction ?: Settings.ACTION_SETTINGS
                        )
                    }
                    "comp_randomizer" -> {
                        val cfg = compSnap.randomizerFor(entity.tileId)
                        ComplicationTileModel(
                            id = entity.tileId,
                            title = cfg.resolvedTitle,
                            subline = cfg.displayResult,
                            progress = if (cfg.lastResult.isNotBlank()) 1f else 0f,
                            icon = Icons.Default.Casino,
                            accentColor = null,
                            isActive = cfg.lastResult.isNotBlank(),
                            sublinePlacement = sublinePlacement,
                            layoutMode = ComplicationLayoutMode.ADAPTIVE,
                            tapAction = ComplicationAction.Shortcut(shortcutId = "randomizer_roll:${entity.tileId}"),
                            settingsAction = entity.settingsAction ?: Settings.ACTION_SETTINGS
                        )
                    }
                    "comp_notification_radar" -> {
                        val cfg = compSnap.notificationRadarFor(entity.tileId)
                        val today = ComplicationDataHub.dailyNotificationCount.value
                        ComplicationTileModel(
                            id = entity.tileId,
                            title = cfg.resolvedTitle,
                            subline = "$today today",
                            progress = (today / 50f).coerceIn(0f, 1f),
                            icon = Icons.Default.NotificationsActive,
                            accentColor = null,
                            isActive = today > 0,
                            sublinePlacement = sublinePlacement,
                            layoutMode = ComplicationLayoutMode.ADAPTIVE,
                            tapAction = ComplicationAction.Shortcut(shortcutId = "notification_radar_tap:${entity.tileId}"),
                            settingsAction = entity.settingsAction ?: Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS
                        )
                    }
                    "comp_tilt_fluid" -> {
                        val cfg = compSnap.tiltFluidFor(entity.tileId)
                        val pct = if (cfg.fillMode == com.example.model.TiltFluidFillMode.BATTERY) batteryPct else cfg.safeCustomFillPercent
                        ComplicationTileModel(
                            id = entity.tileId,
                            title = cfg.customLabel.ifBlank { "Tilt Fluid Pill" },
                            subline = "$pct%",
                            progress = (pct / 100f).coerceIn(0f, 1f),
                            icon = Icons.Default.WaterDrop,
                            accentColor = null,
                            isActive = true,
                            sublinePlacement = sublinePlacement,
                            layoutMode = ComplicationLayoutMode.ADAPTIVE,
                            tapAction = ComplicationAction.Shortcut(shortcutId = "tilt_fluid_tap:${entity.tileId}"),
                            settingsAction = entity.settingsAction ?: Settings.ACTION_SETTINGS
                        )
                    }
                    else -> null
                }

                val isCustomActive = customTileStates[entity.tileId] ?: forced[entity.tileId]
                val isPureCustomTile = entity.tileId in listOf("sound_search", "cpu_info", "fps_info", "reading_mode", "sound_profile", "screenshot", "settings", "customize")
                if (isCustomActive != null && (isPureCustomTile || config.isOverrideEnabled || config.forceStateChangeAnyway)) {
                    state = if (isCustomActive) TileState.ACTIVE else TileState.INACTIVE
                    sub = if (isCustomActive) "Active" else "Off"
                }

                if (config.alwaysActive) {
                    state = TileState.ACTIVE
                    sub = "Always Active"
                } else if (config.forceStateChangeAnyway) {
                    val isForcedActive = forced[entity.tileId] ?: (state == TileState.ACTIVE)
                    state = if (isForcedActive) TileState.ACTIVE else TileState.INACTIVE
                    sub = if (isForcedActive) "Forced On" else "Forced Off"
                }

                if (entity.tileId == "dark_mode" && batterySaverOn) {
                    state = TileState.UNAVAILABLE
                    sub = "Battery Saver"
                }

                val resolvedLabel = when (baseTileId) {
                    "comp_countdown" -> compSnap.countdownFor(entity.tileId).eventName
                    "comp_media_progress" -> activeMedia?.title?.takeIf { it.isNotBlank() } ?: entity.label
                    "comp_notes" -> compSnap.notesFor(entity.tileId).resolvedTitle
                    "comp_checklist" -> compSnap.checklistFor(entity.tileId).resolvedTitle
                    "comp_app_launcher" -> compSnap.appLauncherFor(entity.tileId).resolvedTitle
                    "comp_habit_counter" -> compSnap.habitCounterFor(entity.tileId).resolvedTitle
                    "comp_goal_progress" -> compSnap.goalProgressFor(entity.tileId).resolvedTitle
                    "comp_text_name" -> compSnap.textNameFor(entity.tileId).resolvedText
                    "comp_clipboard_snippet" -> compSnap.clipboardSnippetFor(entity.tileId).resolvedTitle
                    "comp_expandable_row" -> compSnap.expandableRowFor(entity.tileId).resolvedLabel
                    "comp_randomizer" -> compSnap.randomizerFor(entity.tileId).resolvedTitle
                    "comp_notification_radar" -> compSnap.notificationRadarFor(entity.tileId).resolvedTitle
                    "comp_tilt_fluid" -> compSnap.tiltFluidFor(entity.tileId).customLabel.ifBlank { entity.label }
                    else -> entity.label
                }

                QsTileModel(
                    id = entity.tileId,
                    label = resolvedLabel,
                    subtitle = sub,
                    state = state,
                    category = TileCategory.fromString(entity.categoryName),
                    iconVector = vector,
                    orderIndex = entity.orderIndex,
                    isVisible = entity.isVisible,
                    isQqsFavorite = entity.isQqsFavorite,
                    settingsAction = entity.settingsAction,
                    complicationSpec = complicationSpec
                )
            }
        }

        val dbTileIds = entities.map { it.tileId }.toSet()
        val dbComponentSet = entities.mapNotNull { 
            if (it.packageName != null && it.serviceClassName != null) "${it.packageName}/${it.serviceClassName}" else null 
        }.toSet()

        val unusedExternalTiles = externalTiles.filter { ext ->
            ext.id !in dbTileIds && 
            (ext.packageName == null || "${ext.packageName}/${ext.serviceClassName}" !in dbComponentSet)
        }.map { ext ->
            ext.copy(isVisible = false, state = TileState.INACTIVE)
        }

        dbTiles + unusedExternalTiles
    }.stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

    /**
     * Checks if a tile is an action/shortcut only tile (does not toggle on/off state)
     */
    fun isActionOnlyTile(tileId: String, config: TileCommandConfig): Boolean {
        if (config.forceStateChangeAnyway) return false
        if (config.isOverrideEnabled) {
            return when (config.overrideType) {
                TileActionOverrideType.MEDIA_PLAY_PAUSE,
                TileActionOverrideType.MEDIA_PAUSE,
                TileActionOverrideType.MEDIA_PLAY,
                TileActionOverrideType.MEDIA_NEXT,
                TileActionOverrideType.MEDIA_PREV,
                TileActionOverrideType.SCREENSHOT,
                TileActionOverrideType.MUTE_AUDIO,
                TileActionOverrideType.APP_LAUNCH,
                TileActionOverrideType.URL_DEEP_LINK,
                TileActionOverrideType.ACTION_CHAIN,
                TileActionOverrideType.DIRECT_INTENT -> !config.isStateToggle
                TileActionOverrideType.SYSTEM_COMMAND -> if (config.isStateToggle) false else config.commandOff.isBlank()
                TileActionOverrideType.DEFAULT -> false
            }
        }
        return tileId in listOf("screenshot", "sound_search", "settings", "customize")
    }

    /**
     * Handles click via Universal System Tile Interoperability Protocol & Action Override Engine
     */
    fun handleTileClick(tile: QsTileModel) {
        if (tile.state == TileState.UNAVAILABLE) {
            return
        }
        if (tile.category == TileCategory.WIDGET || com.example.ui.overlay.isAppWidgetTileId(tile.id)) {
            return
        }
        if (tile.id == "dark_mode" && nativeTileManager.isBatterySaverEnabled.value) {
            return
        }
        val config = TileCommandRepository.getConfig(tile.id)
        if (config.blockStateChanging) {
            return
        }

        val compConfig = if (tile.id.startsWith("comp_")) {
            ComplicationCommandRepository.getConfig(tile.id, context)
        } else null

        val isThirdParty = tile.isExternal || tile.category == TileCategory.THIRD_PARTY || tile.id.contains("/")

        val isNativeSystemTile = tile.id in listOf(
            "wifi", "bluetooth", "torch", "autorotate", "dnd", "airplane", "location",
            "cellular", "hotspot", "battery_saver", "nfc", "dark_mode", "aod",
            "ambient_display", "caffeine", "heads_up", "screenrecord", "settings", "customize"
        )

        // 1. Only toggle local custom state for pure custom action overrides or non-system custom tiles
        if (!isNativeSystemTile && !isThirdParty && (config.forceStateChangeAnyway || tile.id in listOf("cpu_info", "fps_info", "reading_mode", "sound_profile"))) {
            val isCurrentlyActive = tile.state == TileState.ACTIVE
            val newActive = !isCurrentlyActive
            val currentCustom = customTileActiveStates.value.toMutableMap()
            currentCustom[tile.id] = newActive
            customTileActiveStates.value = currentCustom

            val currentForced = forcedStates.value.toMutableMap()
            currentForced[tile.id] = newActive
            forcedStates.value = currentForced
        }

        // 2. Route action execution through non-blocking Coroutines (Dispatchers.IO)
        scope.launch(Dispatchers.IO) {
            try {
                val spec = tile.complicationSpec
                if (compConfig != null && compConfig.tapBehavior != ComplicationTriggerBehavior.DEFAULT) {
                    executeComplicationCustomBehavior(
                        tile = tile,
                        behavior = compConfig.tapBehavior,
                        shellCmd = compConfig.tapShellCommand,
                        shellCmdOff = compConfig.tapShellCommandOff,
                        intentAction = compConfig.tapIntentAction,
                        intentPackage = compConfig.tapIntentPackage,
                        intentComponent = compConfig.tapIntentComponent
                    )
                } else if (complicationBaseId(tile.id) == "comp_timer" && ComplicationDataHub.isTimerFinished(tile.id)) {
                    withContext(Dispatchers.Main) {
                        ComplicationDataHub.dismissFinishedTimer(context, tile.id)
                    }
                } else if (config.isOverrideEnabled) {
                    executeOverriddenTileAction(tile, config)
                } else if (spec != null) {
                    withContext(Dispatchers.Main) {
                        ComplicationTileController.executeAction(context, spec.tapAction)
                    }
                } else if (tile.id == "sound_profile" || tile.id == "sound_mode" || tile.id == "volume") {
                    withContext(Dispatchers.Main) {
                        com.example.service.VolumePanelOverlay.show(context)
                    }
                } else if (isThirdParty) {
                    externalTileScanner.dispatchTileClick(tile, config, nativeTileManager.privilegeEngine)
                } else {
                    nativeTileManager.handleUniversalTileClick(tile)
                }
            } catch (e: Exception) {
                Log.w("TileRegistry", "Error executing tile click for ${tile.id}: ${e.message}")
            }

            // Query actual underlying system status to stay synchronized (non-blocking)
            queryUnderlyingSystemStatus(tile)
        }
    }

    suspend fun queryUnderlyingSystemStatus(tile: QsTileModel) {
        try {
            if (!tile.isExternal && tile.packageName == null && !tile.id.contains("/")) {
                kotlinx.coroutines.delay(300)
                nativeTileManager.refreshAllStates()
            }
        } catch (e: Exception) {
            Log.w("TileRegistry", "Error syncing system status for ${tile.id}: ${e.message}")
        }
    }

    suspend fun executeOverriddenTileAction(tile: QsTileModel, config: TileCommandConfig) {
        val isCurrentlyActive = tile.state == TileState.ACTIVE

        // Handle URL / Deep Link
        if (config.overrideType == TileActionOverrideType.URL_DEEP_LINK || config.urlOrDeepLink.isNotBlank()) {
            val url = config.urlOrDeepLink
            if (url.isNotBlank()) {
                withContext(Dispatchers.Main) {
                    try {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        context.startActivity(intent)
                    } catch (e: Exception) {
                        Log.w("TileRegistry", "Failed to launch URL/DeepLink: ${e.message}")
                    }
                }
            }
        }

        // Handle App Launching
        if (config.overrideType == TileActionOverrideType.APP_LAUNCH || config.targetAppPackage.isNotBlank()) {
            val pkg = config.targetAppPackage
            if (pkg.isNotBlank()) {
                withContext(Dispatchers.Main) {
                    try {
                        val launchIntent = context.packageManager.getLaunchIntentForPackage(pkg)
                        if (launchIntent != null) {
                            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            context.startActivity(launchIntent)
                        } else {
                            val intent = Intent(Intent.ACTION_MAIN).apply {
                                setPackage(pkg)
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            context.startActivity(intent)
                        }
                    } catch (e: Exception) {
                        Log.w("TileRegistry", "Failed to launch app: ${e.message}")
                    }
                }
            }
        }

        // Handle Action Chaining
        if (config.overrideType == TileActionOverrideType.ACTION_CHAIN || config.actionChainSteps.isNotEmpty()) {
            for (step in config.actionChainSteps) {
                if (step.delayMs > 0) {
                    kotlinx.coroutines.delay(step.delayMs)
                }
                when (step.type.uppercase()) {
                    "SHELL" -> {
                        if (step.target.isNotBlank()) {
                            nativeTileManager.privilegeEngine.executeCommandWithMode(step.target, config.executionMode, null)
                        }
                    }
                    "URL" -> {
                        if (step.target.isNotBlank()) {
                            withContext(Dispatchers.Main) {
                                try {
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(step.target)).apply {
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                    context.startActivity(intent)
                                } catch (_: Exception) {}
                            }
                        }
                    }
                    "APP" -> {
                        if (step.target.isNotBlank()) {
                            withContext(Dispatchers.Main) {
                                try {
                                    val launchIntent = context.packageManager.getLaunchIntentForPackage(step.target)
                                    launchIntent?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    if (launchIntent != null) context.startActivity(launchIntent)
                                } catch (_: Exception) {}
                            }
                        }
                    }
                    "INTENT" -> {
                        if (step.target.isNotBlank()) {
                            dispatchDirectIntent(step.target, "", "", config.executionMode)
                        }
                    }
                }
            }
        }

        when (config.overrideType) {
            TileActionOverrideType.MEDIA_PLAY_PAUSE -> {
                dispatchMediaKeyEvent(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, "input keyevent 85", config.executionMode)
            }
            TileActionOverrideType.MEDIA_PAUSE -> {
                dispatchMediaKeyEvent(KeyEvent.KEYCODE_MEDIA_PAUSE, "input keyevent 127", config.executionMode)
            }
            TileActionOverrideType.MEDIA_PLAY -> {
                dispatchMediaKeyEvent(KeyEvent.KEYCODE_MEDIA_PLAY, "input keyevent 126", config.executionMode)
            }
            TileActionOverrideType.MEDIA_NEXT -> {
                dispatchMediaKeyEvent(KeyEvent.KEYCODE_MEDIA_NEXT, "input keyevent 87", config.executionMode)
            }
            TileActionOverrideType.MEDIA_PREV -> {
                dispatchMediaKeyEvent(KeyEvent.KEYCODE_MEDIA_PREVIOUS, "input keyevent 88", config.executionMode)
            }
            TileActionOverrideType.SCREENSHOT -> {
                nativeTileManager.privilegeEngine.executeCommandWithMode("input keyevent 120", config.executionMode, null)
            }
            TileActionOverrideType.MUTE_AUDIO -> {
                dispatchMediaKeyEvent(KeyEvent.KEYCODE_VOLUME_MUTE, "input keyevent 164", config.executionMode)
            }
            TileActionOverrideType.DIRECT_INTENT -> {
                if (config.customIntentAction.isNotBlank() || config.customIntentPackage.isNotBlank() || config.customIntentComponent.isNotBlank()) {
                    dispatchDirectIntent(config.customIntentAction, config.customIntentPackage, config.customIntentComponent, config.executionMode)
                }
            }
            TileActionOverrideType.SYSTEM_COMMAND, TileActionOverrideType.DEFAULT, TileActionOverrideType.APP_LAUNCH, TileActionOverrideType.URL_DEEP_LINK, TileActionOverrideType.ACTION_CHAIN -> {
                val cmd = if (isCurrentlyActive && config.commandOff.isNotBlank()) config.commandOff else config.commandOn
                var ranCmd = false
                if (cmd.isNotBlank()) {
                    ranCmd = nativeTileManager.privilegeEngine.executeCommandWithMode(cmd, config.executionMode, null)
                }

                if (config.customIntentAction.isNotBlank() || config.customIntentPackage.isNotBlank() || config.customIntentComponent.isNotBlank()) {
                    dispatchDirectIntent(config.customIntentAction, config.customIntentPackage, config.customIntentComponent, config.executionMode)
                } else if (!ranCmd && tile.isExternal) {
                    externalTileScanner.dispatchTileClick(tile, config, nativeTileManager.privilegeEngine)
                }
            }
        }
    }

    private suspend fun dispatchMediaKeyEvent(keyCode: Int, shellCmd: String, mode: CommandExecutionMode) {
        if (mode == CommandExecutionMode.ROOT || mode == CommandExecutionMode.SHIZUKU) {
            // Broadcast the media/system intent directly at system level to bypass activity redirection
            nativeTileManager.privilegeEngine.executeCommandWithMode(shellCmd, mode, null)
        } else {
            // Standard mode: execute via AudioManager API
            try {
                val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                val eventDown = KeyEvent(KeyEvent.ACTION_DOWN, keyCode)
                val eventUp = KeyEvent(KeyEvent.ACTION_UP, keyCode)
                audioManager?.dispatchMediaKeyEvent(eventDown)
                audioManager?.dispatchMediaKeyEvent(eventUp)
            } catch (e: Exception) {
                Log.w("TileRegistry", "Media key event dispatch failed: ${e.message}")
            }
        }
    }

    private suspend fun dispatchDirectIntent(
        action: String,
        targetPackage: String,
        targetComponent: String = "",
        mode: CommandExecutionMode
    ) {
        withContext(Dispatchers.IO) {
            val compStr = if (targetComponent.isNotBlank()) targetComponent else if (action.contains("/")) action else ""

            if (mode == CommandExecutionMode.ROOT || mode == CommandExecutionMode.SHIZUKU) {
                val cmd = if (compStr.contains("/")) {
                    "am start -n $compStr"
                } else {
                    val pkgArg = if (targetPackage.isNotBlank()) "-p $targetPackage" else ""
                    val act = if (action.isNotBlank()) action else "android.intent.action.MAIN"
                    "am broadcast -a $act $pkgArg"
                }
                nativeTileManager.privilegeEngine.executeCommandWithMode(cmd, mode, null)
            } else {
                // Standard mode: dispatch via standard Context API
                try {
                    val intent = createExplicitOrActionIntent(action, targetPackage, targetComponent)
                    try {
                        context.sendBroadcast(intent)
                    } catch (e1: Exception) {
                        try {
                            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            context.startActivity(intent)
                        } catch (e2: Exception) {
                            try {
                                context.startService(intent)
                            } catch (e3: Exception) {
                                Log.w("TileRegistry", "Failed direct intent triggers: ${e3.message}")
                            }
                        }
                    }
                } catch (e: Exception) {
                    Log.w("TileRegistry", "Standard intent dispatch failed: ${e.message}")
                }
            }
        }
    }

    private fun createExplicitOrActionIntent(action: String, pkg: String, comp: String): Intent {
        val fullCompStr = if (comp.isNotBlank()) comp else if (action.contains("/")) action else ""
        return if (fullCompStr.contains("/")) {
            val parts = fullCompStr.split("/", limit = 2)
            val p = parts[0].trim()
            val cRaw = parts[1].trim()
            val c = if (cRaw.startsWith(".")) "$p$cRaw" else cRaw
            val act = if (action.isNotBlank() && !action.contains("/")) action else Intent.ACTION_MAIN
            Intent(act).apply {
                component = ComponentName(p, c)
                if (p.isNotBlank()) setPackage(p)
            }
        } else if (pkg.isNotBlank() && comp.isNotBlank()) {
            val c = if (comp.startsWith(".")) "$pkg$comp" else comp
            val act = if (action.isNotBlank()) action else Intent.ACTION_MAIN
            Intent(act).apply {
                component = ComponentName(pkg, c)
                setPackage(pkg)
            }
        } else {
            val act = if (action.isNotBlank()) action else Intent.ACTION_MAIN
            Intent(act).apply {
                if (pkg.isNotBlank()) setPackage(pkg)
            }
        }
    }

    private suspend fun executeComplicationCustomBehavior(
        tile: QsTileModel,
        behavior: ComplicationTriggerBehavior,
        shellCmd: String,
        shellCmdOff: String,
        intentAction: String,
        intentPackage: String,
        intentComponent: String
    ) {
        when (behavior) {
            ComplicationTriggerBehavior.DEFAULT -> Unit
            ComplicationTriggerBehavior.COMPLICATION_MENU -> {
                withContext(Dispatchers.Main) {
                    ComplicationDataHub.openMicroWindowForTile(tile.id)
                }
            }
            ComplicationTriggerBehavior.STANDARD_COMMAND -> {
                withContext(Dispatchers.Main) {
                    val fullComp = if (intentComponent.isNotBlank()) {
                        intentComponent
                    } else if (intentAction.contains("/")) {
                        intentAction
                    } else {
                        ""
                    }
                    val intent = if (fullComp.contains("/")) {
                        val p = fullComp.substringBefore('/').trim()
                        val cRaw = fullComp.substringAfter('/').trim()
                        val c = if (cRaw.startsWith(".")) "$p$cRaw" else cRaw
                        val act = if (intentAction.isNotBlank() && !intentAction.contains("/")) intentAction else Intent.ACTION_MAIN
                        Intent(act).apply {
                            component = ComponentName(p, c)
                            if (p.isNotBlank()) setPackage(p)
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                    } else if (intentPackage.isNotBlank() && intentComponent.isNotBlank()) {
                        val c = if (intentComponent.startsWith(".")) "$intentPackage$intentComponent" else intentComponent
                        Intent(intentAction.ifBlank { Intent.ACTION_MAIN }).apply {
                            component = ComponentName(intentPackage, c)
                            setPackage(intentPackage)
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                    } else if (intentAction.isBlank() && intentPackage.isNotBlank()) {
                        context.packageManager.getLaunchIntentForPackage(intentPackage)?.apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        } ?: Intent(Intent.ACTION_MAIN).apply {
                            setPackage(intentPackage)
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                    } else {
                        Intent(intentAction.ifBlank { Intent.ACTION_MAIN }).apply {
                            if (intentPackage.isNotBlank()) setPackage(intentPackage)
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                    }

                    try {
                        context.startActivity(intent)
                        QuickPanelAccessibilityService.hideCustomPanel()
                        QuickSettingsOverlayService.instance?.hideOverlayPanelSmoothly()
                    } catch (_: Exception) {
                        try {
                            context.sendBroadcast(intent)
                        } catch (e2: Exception) {
                            Log.w("TileRegistry", "Standard complication intent failed for ${tile.id}: ${e2.message}")
                        }
                    }
                }
            }
            ComplicationTriggerBehavior.SHIZUKU_COMMAND -> {
                val cmd = if (tile.state == TileState.ACTIVE && shellCmdOff.isNotBlank()) shellCmdOff else shellCmd
                if (cmd.isNotBlank()) {
                    nativeTileManager.privilegeEngine.executeCommandWithMode(cmd, CommandExecutionMode.SHIZUKU, null)
                }
            }
            ComplicationTriggerBehavior.ROOT_COMMAND -> {
                val cmd = if (tile.state == TileState.ACTIVE && shellCmdOff.isNotBlank()) shellCmdOff else shellCmd
                if (cmd.isNotBlank()) {
                    nativeTileManager.privilegeEngine.executeCommandWithMode(cmd, CommandExecutionMode.ROOT, null)
                }
            }
        }
    }

    fun handleTileLongClick(tile: QsTileModel) {
        val compConfig = if (tile.id.startsWith("comp_")) {
            ComplicationCommandRepository.getConfig(tile.id, context)
        } else null
        if (compConfig != null && compConfig.longPressBehavior != ComplicationTriggerBehavior.DEFAULT) {
            scope.launch(Dispatchers.IO) {
                executeComplicationCustomBehavior(
                    tile = tile,
                    behavior = compConfig.longPressBehavior,
                    shellCmd = compConfig.longPressShellCommand,
                    shellCmdOff = "",
                    intentAction = compConfig.longPressIntentAction,
                    intentPackage = compConfig.longPressIntentPackage,
                    intentComponent = compConfig.longPressIntentComponent
                )
                queryUnderlyingSystemStatus(tile)
            }
            return
        }

        val config = TileCommandRepository.getConfig(tile.id)
        if (config.longPressActionType != LongPressActionType.DEFAULT) {
            when (config.longPressActionType) {
                LongPressActionType.URL_DEEP_LINK -> {
                    if (config.longPressCommand.isNotBlank()) {
                        try {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(config.longPressCommand)).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            context.startActivity(intent)
                            return
                        } catch (e: Exception) {
                            Log.w("TileRegistry", "Long click URL error: ${e.message}")
                        }
                    }
                }
                LongPressActionType.APP_LAUNCH -> {
                    if (config.longPressCommand.isNotBlank()) {
                        try {
                            val launchIntent = context.packageManager.getLaunchIntentForPackage(config.longPressCommand)
                            launchIntent?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            if (launchIntent != null) {
                                context.startActivity(launchIntent)
                                return
                            }
                        } catch (e: Exception) {
                            Log.w("TileRegistry", "Long click app launch error: ${e.message}")
                        }
                    }
                }
                LongPressActionType.SYSTEM_COMMAND -> {
                    if (config.longPressCommand.isNotBlank()) {
                        scope.launch(Dispatchers.IO) {
                            nativeTileManager.privilegeEngine.executeCommandWithMode(config.longPressCommand, config.executionMode)
                        }
                        return
                    }
                }
                LongPressActionType.DIRECT_INTENT -> {
                    if (config.longPressCommand.isNotBlank()) {
                        scope.launch(Dispatchers.IO) {
                            dispatchDirectIntent(config.longPressCommand, "", "", config.executionMode)
                        }
                        return
                    }
                }
                else -> {}
            }
        }

        if (tile.id == "screenrecord") {
            showScreenRecordSheet.value = true
            return
        }

        if (complicationBaseId(tile.id) == "comp_timer" && ComplicationDataHub.isTimerFinished(tile.id)) {
            ComplicationDataHub.addOneMinuteToTimer(context, tile.id)
            return
        }

        if (ComplicationDataHub.openMicroWindowForTile(tile.id)) {
            return
        }

        if (tile.category == TileCategory.WIDGET || com.example.ui.overlay.isAppWidgetTileId(tile.id)) {
            val appWidgetId = com.example.ui.overlay.extractAppWidgetId(tile.id)
            if (appWidgetId != null) {
                val info = QsAppWidgetHostManager.getProviderInfo(context, appWidgetId)
                if (info != null && QsAppWidgetHostManager.supportsReconfiguration(info)) {
                    com.example.ui.overlay.AppWidgetPickerActivity.start(
                        context = context,
                        reconfigureWidgetId = appWidgetId
                    )
                    return
                }
                val pkg = QsAppWidgetHostManager.boundWidgets.value[appWidgetId]?.providerPackage
                    ?: info?.provider?.packageName
                if (!pkg.isNullOrBlank()) {
                    val launchIntent = runCatching { context.packageManager.getLaunchIntentForPackage(pkg) }.getOrNull()
                    if (launchIntent != null) {
                        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        runCatching { context.startActivity(launchIntent) }
                        return
                    }
                }
            }
            return
        }

        if (tile.isExternal) {
            externalTileScanner.dispatchTileLongClick(tile)
            return
        }

        tile.settingsAction?.let { action ->
            try {
                val intent = Intent(action).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            } catch (e: Exception) {
                // Fallback to main settings
                val fallback = Intent(Settings.ACTION_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(fallback)
            }
        } ?: run {
            // Default to main system settings
            try {
                val fallback = Intent(Settings.ACTION_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(fallback)
            } catch (e: Exception) {
                // Ignore
            }
        }
    }

    fun toggleTileVisibility(tileId: String, currentVisible: Boolean) {
        scope.launch(Dispatchers.IO) {
            val currentTile = allTiles.value.find { it.id == tileId }
            val isThirdParty = currentTile?.isExternal == true || currentTile?.category == TileCategory.THIRD_PARTY || tileId.contains("/")
            if (currentTile != null && isThirdParty) {
                val pkg = currentTile.packageName ?: if (tileId.contains("/")) tileId.substringBefore('/') else null
                val cls = currentTile.serviceClassName ?: if (tileId.contains("/")) tileId.substringAfter('/') else null
                val compId = if (pkg != null && cls != null) "$pkg/$cls" else tileId
                val entity = TileEntity(
                    tileId = compId,
                    label = currentTile.label,
                    subtitle = currentTile.subtitle,
                    categoryName = TileCategory.THIRD_PARTY.name,
                    orderIndex = currentTile.orderIndex,
                    isVisible = !currentVisible,
                    isQqsFavorite = currentTile.isQqsFavorite,
                    isExternal = true,
                    packageName = pkg,
                    serviceClassName = cls,
                    settingsAction = null
                )
                repository.insert(entity)
            } else {
                repository.setVisibility(tileId, !currentVisible)
            }
        }
    }

    fun setTileVisibility(tileId: String, isVisible: Boolean) {
        if (!isVisible) {
            PanelPreferences.resetTileStylingOptions(context, tileId)
        }
        scope.launch(Dispatchers.IO) {
            val currentTile = allTiles.value.find { it.id == tileId }
            val isExt = currentTile?.isExternal == true || currentTile?.category == TileCategory.THIRD_PARTY || tileId.contains("/")
            if (isExt && currentTile != null) {
                val pkg = currentTile.packageName ?: if (tileId.contains("/")) tileId.substringBefore('/') else null
                val cls = currentTile.serviceClassName ?: if (tileId.contains("/")) tileId.substringAfter('/') else null
                val entity = TileEntity(
                    tileId = tileId,
                    label = currentTile.label,
                    subtitle = currentTile.subtitle,
                    categoryName = TileCategory.THIRD_PARTY.name,
                    orderIndex = currentTile.orderIndex,
                    isVisible = isVisible,
                    isQqsFavorite = currentTile.isQqsFavorite,
                    isExternal = true,
                    packageName = pkg,
                    serviceClassName = cls,
                    settingsAction = null
                )
                repository.insert(entity)
            } else {
                repository.setVisibility(tileId, isVisible)
            }
        }
    }

    fun toggleQqsFavorite(tileId: String, currentFavorite: Boolean) {
        scope.launch(Dispatchers.IO) {
            repository.setQqsFavorite(tileId, !currentFavorite)
        }
    }

    fun moveTile(fromIndex: Int, toIndex: Int, currentList: List<QsTileModel>) {
        if (fromIndex == toIndex || fromIndex !in currentList.indices || toIndex !in currentList.indices) return
        scope.launch(Dispatchers.IO) {
            val mutable = currentList.toMutableList()
            val item = mutable.removeAt(fromIndex)
            mutable.add(toIndex, item)
            mutable.forEachIndexed { index, model ->
                val isExt = model.isExternal || model.category == TileCategory.THIRD_PARTY || model.id.contains("/")
                if (isExt) {
                    val pkg = model.packageName ?: if (model.id.contains("/")) model.id.substringBefore('/') else null
                    val cls = model.serviceClassName ?: if (model.id.contains("/")) model.id.substringAfter('/') else null
                    val compId = if (pkg != null && cls != null) "$pkg/$cls" else model.id
                    val entity = TileEntity(
                        tileId = compId,
                        label = model.label,
                        subtitle = model.subtitle,
                        categoryName = TileCategory.THIRD_PARTY.name,
                        orderIndex = index,
                        isVisible = model.isVisible,
                        isQqsFavorite = model.isQqsFavorite,
                        isExternal = true,
                        packageName = pkg,
                        serviceClassName = cls,
                        settingsAction = model.settingsAction
                    )
                    repository.insert(entity)
                } else {
                    repository.updateOrder(model.id, index)
                }
            }
            PanelPreferences.saveActiveTileIds(context, mutable.filter { it.isVisible }.map { it.id })
        }
    }

    fun addExternalTile(tile: QsTileModel) {
        scope.launch(Dispatchers.IO) {
            val pkg = tile.packageName ?: if (tile.id.contains("/")) tile.id.substringBefore('/') else null
            val cls = tile.serviceClassName ?: if (tile.id.contains("/")) tile.id.substringAfter('/') else null
            val componentName = if (pkg != null && cls != null) "$pkg/$cls" else tile.id

            val entity = TileEntity(
                tileId = componentName,
                label = tile.label,
                subtitle = tile.subtitle,
                categoryName = TileCategory.THIRD_PARTY.name,
                orderIndex = 99,
                isVisible = true,
                isQqsFavorite = false,
                isExternal = true,
                packageName = pkg,
                serviceClassName = cls,
                settingsAction = null
            )
            repository.insert(entity)
            val currentSaved = PanelPreferences.getSavedActiveTileIds(context) ?: emptyList()
            if (componentName !in currentSaved) {
                PanelPreferences.saveActiveTileIds(context, currentSaved + componentName)
            }
        }
    }

    fun updateTilesOrderAndVisibility(activeTiles: List<QsTileModel>, inactiveTiles: List<QsTileModel>) {
        scope.launch(Dispatchers.IO) {
            var order = 0
            for (tile in activeTiles) {
                val isExt = tile.isExternal || tile.category == TileCategory.THIRD_PARTY || tile.category == TileCategory.EXTERNAL || tile.id.contains("/")
                val pkg = tile.packageName ?: if (tile.id.contains("/")) tile.id.substringBefore('/') else null
                val cls = tile.serviceClassName ?: if (tile.id.contains("/")) tile.id.substringAfter('/') else null
                val compId = if (isExt && pkg != null && cls != null) "$pkg/$cls" else tile.id

                val entity = TileEntity(
                    tileId = if (isExt) compId else tile.id,
                    label = tile.label,
                    subtitle = tile.subtitle,
                    categoryName = if (isExt) TileCategory.THIRD_PARTY.name else tile.category.name,
                    orderIndex = order,
                    isVisible = true,
                    isQqsFavorite = tile.isQqsFavorite,
                    isExternal = isExt,
                    packageName = pkg,
                    serviceClassName = cls,
                    settingsAction = tile.settingsAction
                )
                repository.insert(entity)
                order++
            }
            for (tile in inactiveTiles) {
                val isExt = tile.isExternal || tile.category == TileCategory.THIRD_PARTY || tile.category == TileCategory.EXTERNAL || tile.id.contains("/")
                val pkg = tile.packageName ?: if (tile.id.contains("/")) tile.id.substringBefore('/') else null
                val cls = tile.serviceClassName ?: if (tile.id.contains("/")) tile.id.substringAfter('/') else null
                val compId = if (isExt && pkg != null && cls != null) "$pkg/$cls" else tile.id

                val entity = TileEntity(
                    tileId = if (isExt) compId else tile.id,
                    label = tile.label,
                    subtitle = tile.subtitle,
                    categoryName = if (isExt) TileCategory.THIRD_PARTY.name else tile.category.name,
                    orderIndex = order,
                    isVisible = false,
                    isQqsFavorite = tile.isQqsFavorite,
                    isExternal = isExt,
                    packageName = pkg,
                    serviceClassName = cls,
                    settingsAction = tile.settingsAction
                )
                repository.insert(entity)
                order++
            }
            PanelPreferences.saveActiveTileIds(context, activeTiles.map { it.id })

            val keptIds = buildSet {
                activeTiles.forEach { add(it.id) }
                inactiveTiles.forEach { add(it.id) }
                PanelPreferences.qqsCustomTileIds.value.forEach { add(it) }
                PanelPreferences.qqs2x1ComplicationIds.value.forEach { add(it) }
                PanelPreferences.qsLandscapeLayout.value.activeTileIds.forEach { add(it) }
            }
            allTiles.value
                .filter { isComplicationInstanceId(it.id) && it.id !in keptIds }
                .forEach { orphan ->
                    ComplicationDataHub.deleteComplicationInstanceData(orphan.id)
                    PanelPreferences.resetTileStylingOptions(context, orphan.id)
                    PanelPreferences.resetQqsTileStylingOptions(context, orphan.id)
                    PanelPreferences.resetQsLandscapeTileStylingOptions(context, orphan.id)
                    repository.deleteById(orphan.id)
                }
        }
    }

    /**
     * Spawns a brand-new independent complication instance (e.g. `comp_countdown__inst_1`,
     * `comp_tile_grid__inst_1`, etc.), initializes its persisted instance state in
     * [ComplicationDataHub], inserts its [TileEntity] into Room, and returns the immediate
     * [QsTileModel] so UI editors can place it without waiting for an async reload.
     */
    fun createComplicationInstance(
        baseTileId: String,
        isVisible: Boolean = true,
        existingIds: Collection<String> = emptyList()
    ): QsTileModel {
        val canonicalBase = complicationBaseId(baseTileId)
        val combinedIds = buildSet {
            addAll(allTiles.value.map { it.id })
            addAll(existingIds)
            addAll(PanelPreferences.qqsCustomTileIds.value)
            addAll(PanelPreferences.qqs2x1ComplicationIds.value)
            addAll(PanelPreferences.qsLandscapeLayout.value.activeTileIds)
        }
        val newId = nextComplicationInstanceId(canonicalBase, combinedIds)
        val instanceNum = complicationInstanceNumber(newId)
        val baseDef = defaultSystemTiles.firstOrNull { it.tileId == canonicalBase }
        val baseLabel = baseDef?.label ?: when (canonicalBase) {
            "comp_countdown" -> "Countdown"
            "comp_tile_grid" -> "4-Slot Grid"
            "comp_comp_grid" -> "Complication Grid"
            "comp_timer" -> "Timer"
            "comp_stopwatch" -> "Stopwatch"
            "comp_notes" -> "Notes"
            "comp_checklist" -> "Checklist"
            "comp_app_launcher" -> "App Launcher"
            "comp_habit_counter" -> "Habit Counter"
            "comp_goal_progress" -> "Goal Progress"
            "comp_photo" -> "Photo"
            "comp_text_name" -> "Text / Name"
            "comp_clipboard_snippet" -> "Clipboard"
            "comp_expandable_row" -> "Expandable Row"
            "comp_randomizer" -> "Randomizer"
            "comp_notification_radar" -> "Notification Radar"
            "comp_tilt_fluid" -> "Tilt Fluid Pill"
            else -> "Complication"
        }
        val label = if (instanceNum != null) "$baseLabel $instanceNum" else baseLabel
        val settingsAction = baseDef?.settingsAction ?: Settings.ACTION_SETTINGS
        val orderIndex = (allTiles.value.maxOfOrNull { it.orderIndex } ?: 50) + 1

        ComplicationDataHub.resetMultiInstanceToFreshEmpty(newId)

        val entity = TileEntity(
            tileId = newId,
            label = label,
            subtitle = baseDef?.subtitle ?: "",
            categoryName = TileCategory.COMPLICATION.name,
            orderIndex = orderIndex,
            isVisible = isVisible,
            isQqsFavorite = false,
            settingsAction = settingsAction
        )
        scope.launch(Dispatchers.IO) {
            repository.insert(entity)
        }

        val compSnap = ComplicationDataHub.snapshot.value
        val iconVec = when (canonicalBase) {
            "comp_countdown" -> Icons.Default.Event
            "comp_tile_grid" -> Icons.Default.GridView
            "comp_comp_grid" -> Icons.Default.Widgets
            "comp_timer" -> Icons.Default.Timer
            "comp_stopwatch" -> Icons.Default.AvTimer
            "comp_notes" -> Icons.Default.Description
            "comp_checklist" -> Icons.Default.Checklist
            "comp_app_launcher" -> Icons.Default.Apps
            "comp_habit_counter" -> Icons.Default.Repeat
            "comp_goal_progress" -> Icons.Default.Flag
            "comp_photo" -> Icons.Default.Photo
            "comp_text_name" -> Icons.Default.TextFields
            "comp_clipboard_snippet" -> Icons.Default.ContentCopy
            "comp_expandable_row" -> Icons.Default.MoreHoriz
            "comp_randomizer" -> Icons.Default.Casino
            "comp_notification_radar" -> Icons.Default.NotificationsActive
            "comp_tilt_fluid" -> Icons.Default.WaterDrop
            else -> Icons.Default.Widgets
        }
        val (resolvedLabel, sub, compSpec) = when (canonicalBase) {
            "comp_countdown" -> {
                val cd = compSnap.countdownFor(newId)
                Triple(
                    cd.eventName,
                    cd.detailedSubtitle,
                    ComplicationTileModel(
                        id = newId,
                        title = cd.eventName,
                        subline = cd.compactSubline,
                        progress = cd.progress,
                        icon = Icons.Default.Event,
                        accentColor = null,
                        isActive = cd.isPast,
                        sublinePlacement = PanelPreferences.complicationSublinePlacement.value,
                        layoutMode = ComplicationLayoutMode.ADAPTIVE,
                        tapAction = ComplicationAction.Shortcut(shortcutId = "micro:EVENT_COUNTDOWN:$newId"),
                        settingsAction = settingsAction
                    )
                )
            }
            "comp_tile_grid" -> {
                val cfg = compSnap.tileGridConfigFor(newId)
                Triple(
                    label,
                    "${cfg.assignedActiveCount}/${cfg.normalizedSlotCount} slots",
                    ComplicationTileModel(
                        id = newId,
                        title = label,
                        subline = "${cfg.assignedActiveCount}/${cfg.normalizedSlotCount}",
                        progress = 0f,
                        icon = Icons.Default.GridView,
                        accentColor = null,
                        isActive = false,
                        sublinePlacement = PanelPreferences.complicationSublinePlacement.value,
                        layoutMode = ComplicationLayoutMode.ADAPTIVE,
                        tapAction = ComplicationAction.Shortcut(shortcutId = "tile_grid_no_tap"),
                        settingsAction = settingsAction
                    )
                )
            }
            "comp_comp_grid" -> {
                val cfg = compSnap.complicationGridConfigFor(newId)
                Triple(
                    label,
                    "${cfg.assignedActiveCount}/${com.example.model.ComplicationGridConfig.MAX_SLOTS} • ${cfg.layoutMode.label}",
                    ComplicationTileModel(
                        id = newId,
                        title = label,
                        subline = "${cfg.assignedActiveCount}/${com.example.model.ComplicationGridConfig.MAX_SLOTS}",
                        progress = 0f,
                        icon = Icons.Default.Widgets,
                        accentColor = null,
                        isActive = false,
                        sublinePlacement = PanelPreferences.complicationSublinePlacement.value,
                        layoutMode = ComplicationLayoutMode.ADAPTIVE,
                        tapAction = ComplicationAction.Shortcut(shortcutId = "comp_grid_no_tap"),
                        settingsAction = settingsAction
                    )
                )
            }
            "comp_timer" -> {
                val t = compSnap.timerFor(newId)
                Triple(
                    label,
                    t.detailedSubtitle,
                    ComplicationTileModel(
                        id = newId,
                        title = label,
                        subline = t.compactSubline,
                        progress = t.progress,
                        icon = Icons.Default.Timer,
                        accentColor = null,
                        isActive = t.isRunning || t.isFinished,
                        sublinePlacement = PanelPreferences.complicationSublinePlacement.value,
                        layoutMode = ComplicationLayoutMode.ADAPTIVE,
                        tapAction = ComplicationAction.Toggle(tileId = "timer_toggle:$newId", isActive = false),
                        settingsAction = settingsAction
                    )
                )
            }
            "comp_stopwatch" -> {
                val sw = compSnap.stopwatchFor(newId)
                Triple(
                    label,
                    sw.detailedSubtitle,
                    ComplicationTileModel(
                        id = newId,
                        title = label,
                        subline = sw.compactSubline,
                        progress = sw.progress,
                        icon = Icons.Default.AvTimer,
                        accentColor = null,
                        isActive = sw.isRunning,
                        sublinePlacement = PanelPreferences.complicationSublinePlacement.value,
                        layoutMode = ComplicationLayoutMode.ADAPTIVE,
                        tapAction = ComplicationAction.Toggle(tileId = "stopwatch_toggle:$newId", isActive = false),
                        settingsAction = settingsAction
                    )
                )
            }
            "comp_notes" -> {
                val cfg = compSnap.notesFor(newId)
                Triple(
                    cfg.resolvedTitle,
                    cfg.previewLine,
                    ComplicationTileModel(
                        id = newId,
                        title = cfg.resolvedTitle,
                        subline = cfg.compactSubline,
                        progress = if (cfg.hasContent) 1f else 0f,
                        icon = Icons.Default.Description,
                        accentColor = null,
                        isActive = cfg.hasContent,
                        sublinePlacement = PanelPreferences.complicationSublinePlacement.value,
                        layoutMode = ComplicationLayoutMode.ADAPTIVE,
                        tapAction = ComplicationAction.Shortcut(shortcutId = "micro:NOTES:$newId"),
                        settingsAction = settingsAction
                    )
                )
            }
            "comp_checklist" -> {
                val cfg = compSnap.checklistFor(newId)
                Triple(
                    cfg.resolvedTitle,
                    if (cfg.totalCount == 0) "No tasks" else "${cfg.completedCount}/${cfg.totalCount} done",
                    ComplicationTileModel(
                        id = newId,
                        title = cfg.resolvedTitle,
                        subline = cfg.compactSubline,
                        progress = cfg.progress,
                        icon = Icons.Default.Checklist,
                        accentColor = null,
                        isActive = cfg.isAllDone || cfg.completedCount > 0,
                        sublinePlacement = PanelPreferences.complicationSublinePlacement.value,
                        layoutMode = ComplicationLayoutMode.ADAPTIVE,
                        tapAction = ComplicationAction.Shortcut(shortcutId = "micro:CHECKLIST:$newId"),
                        settingsAction = settingsAction
                    )
                )
            }
            "comp_app_launcher" -> {
                val cfg = compSnap.appLauncherFor(newId)
                Triple(
                    cfg.resolvedTitle,
                    cfg.compactSubline,
                    ComplicationTileModel(
                        id = newId,
                        title = cfg.resolvedTitle,
                        subline = cfg.compactSubline,
                        progress = 0f,
                        icon = Icons.Default.Apps,
                        accentColor = null,
                        isActive = cfg.normalizedApps.isNotEmpty(),
                        sublinePlacement = PanelPreferences.complicationSublinePlacement.value,
                        layoutMode = ComplicationLayoutMode.ADAPTIVE,
                        tapAction = ComplicationAction.Shortcut(shortcutId = "micro:APP_LAUNCHER:$newId"),
                        settingsAction = settingsAction
                    )
                )
            }
            "comp_habit_counter" -> {
                val cfg = compSnap.habitCounterFor(newId)
                Triple(
                    cfg.resolvedTitle,
                    cfg.formattedValue,
                    ComplicationTileModel(
                        id = newId,
                        title = cfg.resolvedTitle,
                        subline = cfg.compactSubline,
                        progress = 0f,
                        icon = Icons.Default.Repeat,
                        accentColor = null,
                        isActive = cfg.safeCount > 0,
                        sublinePlacement = PanelPreferences.complicationSublinePlacement.value,
                        layoutMode = ComplicationLayoutMode.ADAPTIVE,
                        tapAction = ComplicationAction.Toggle(tileId = "habit_increment:$newId", isActive = false),
                        settingsAction = settingsAction
                    )
                )
            }
            "comp_goal_progress" -> {
                val cfg = compSnap.goalProgressFor(newId)
                Triple(
                    cfg.resolvedTitle,
                    cfg.formattedRatio,
                    ComplicationTileModel(
                        id = newId,
                        title = cfg.resolvedTitle,
                        subline = cfg.compactSubline,
                        progress = cfg.progress,
                        icon = Icons.Default.Flag,
                        accentColor = null,
                        isActive = cfg.isCompleted || cfg.safeCurrent > 0,
                        sublinePlacement = PanelPreferences.complicationSublinePlacement.value,
                        layoutMode = ComplicationLayoutMode.ADAPTIVE,
                        tapAction = ComplicationAction.Toggle(tileId = "goal_increment:$newId", isActive = false),
                        settingsAction = settingsAction
                    )
                )
            }
            "comp_photo" -> {
                val cfg = compSnap.photoFor(newId)
                Triple(
                    label,
                    cfg.compactSubline,
                    ComplicationTileModel(
                        id = newId,
                        title = label,
                        subline = cfg.compactSubline,
                        progress = if (cfg.hasImage) 1f else 0f,
                        icon = Icons.Default.Photo,
                        accentColor = null,
                        isActive = cfg.hasImage,
                        sublinePlacement = PanelPreferences.complicationSublinePlacement.value,
                        layoutMode = ComplicationLayoutMode.ADAPTIVE,
                        tapAction = ComplicationAction.Shortcut(shortcutId = "micro:PHOTO:$newId"),
                        settingsAction = settingsAction
                    )
                )
            }
            "comp_text_name" -> {
                val cfg = compSnap.textNameFor(newId)
                Triple(
                    cfg.resolvedText,
                    cfg.compactSubline,
                    ComplicationTileModel(
                        id = newId,
                        title = cfg.resolvedText,
                        subline = cfg.compactSubline,
                        progress = 1f,
                        icon = Icons.Default.TextFields,
                        accentColor = null,
                        isActive = true,
                        sublinePlacement = PanelPreferences.complicationSublinePlacement.value,
                        layoutMode = ComplicationLayoutMode.ADAPTIVE,
                        tapAction = ComplicationAction.Shortcut(shortcutId = "micro:TEXT_NAME:$newId"),
                        settingsAction = settingsAction
                    )
                )
            }
            "comp_clipboard_snippet" -> {
                val cfg = compSnap.clipboardSnippetFor(newId)
                val history = compSnap.clipboardHistory
                val latest = history.firstOrNull()?.previewLine
                val hasAny = history.isNotEmpty() || cfg.hasSnippet
                val preview = when {
                    !hasAny -> "Empty"
                    cfg.maskPreview -> "••••••••"
                    !latest.isNullOrBlank() -> latest
                    else -> cfg.previewLine
                }
                Triple(
                    cfg.resolvedTitle,
                    preview,
                    ComplicationTileModel(
                        id = newId,
                        title = cfg.resolvedTitle,
                        subline = if (cfg.maskPreview && hasAny) "Hidden" else preview.take(18),
                        progress = if (hasAny) 1f else 0f,
                        icon = com.example.ui.tile.QsTileIconHelper.clipboardSnippetIconVector(cfg.resolvedIcon),
                        accentColor = cfg.customAccentColorArgb?.let { Color(it) },
                        isActive = hasAny,
                        sublinePlacement = PanelPreferences.complicationSublinePlacement.value,
                        layoutMode = ComplicationLayoutMode.ADAPTIVE,
                        tapAction = ComplicationAction.Shortcut(shortcutId = "micro:CLIPBOARD_SNIPPET:$newId"),
                        settingsAction = settingsAction
                    )
                )
            }
            "comp_expandable_row" -> {
                val cfg = compSnap.expandableRowFor(newId)
                Triple(
                    cfg.resolvedLabel,
                    cfg.compactSubline,
                    ComplicationTileModel(
                        id = newId,
                        title = cfg.resolvedLabel,
                        subline = cfg.compactSubline,
                        progress = if (cfg.itemCount > 0) 1f else 0f,
                        icon = com.example.ui.tile.QsTileIconHelper.expandableRowIconVector(cfg.resolvedHeaderIcon),
                        accentColor = null,
                        isActive = cfg.itemCount > 0,
                        sublinePlacement = PanelPreferences.complicationSublinePlacement.value,
                        layoutMode = ComplicationLayoutMode.ADAPTIVE,
                        tapAction = ComplicationAction.Shortcut(shortcutId = "expandable_row_toggle:$newId"),
                        settingsAction = settingsAction
                    )
                )
            }
            "comp_randomizer" -> {
                val cfg = compSnap.randomizerFor(newId)
                Triple(
                    cfg.resolvedTitle,
                    cfg.displayResult,
                    ComplicationTileModel(
                        id = newId,
                        title = cfg.resolvedTitle,
                        subline = cfg.displayResult,
                        progress = if (cfg.lastResult.isNotBlank()) 1f else 0f,
                        icon = Icons.Default.Casino,
                        accentColor = null,
                        isActive = cfg.lastResult.isNotBlank(),
                        sublinePlacement = PanelPreferences.complicationSublinePlacement.value,
                        layoutMode = ComplicationLayoutMode.ADAPTIVE,
                        tapAction = ComplicationAction.Shortcut(shortcutId = "randomizer_roll:$newId"),
                        settingsAction = settingsAction
                    )
                )
            }
            "comp_notification_radar" -> {
                val cfg = compSnap.notificationRadarFor(newId)
                val today = ComplicationDataHub.dailyNotificationCount.value
                Triple(
                    cfg.resolvedTitle,
                    "$today today",
                    ComplicationTileModel(
                        id = newId,
                        title = cfg.resolvedTitle,
                        subline = "$today today",
                        progress = (today / 50f).coerceIn(0f, 1f),
                        icon = Icons.Default.NotificationsActive,
                        accentColor = null,
                        isActive = today > 0,
                        sublinePlacement = PanelPreferences.complicationSublinePlacement.value,
                        layoutMode = ComplicationLayoutMode.ADAPTIVE,
                        tapAction = ComplicationAction.Shortcut(shortcutId = "notification_radar_tap:$newId"),
                        settingsAction = settingsAction
                    )
                )
            }
            "comp_tilt_fluid" -> {
                val cfg = compSnap.tiltFluidFor(newId)
                Triple(
                    cfg.customLabel.ifBlank { label },
                    cfg.fillMode.label,
                    ComplicationTileModel(
                        id = newId,
                        title = cfg.customLabel.ifBlank { label },
                        subline = "${cfg.safeCustomFillPercent}%",
                        progress = cfg.safeCustomFillPercent / 100f,
                        icon = Icons.Default.WaterDrop,
                        accentColor = null,
                        isActive = true,
                        sublinePlacement = PanelPreferences.complicationSublinePlacement.value,
                        layoutMode = ComplicationLayoutMode.ADAPTIVE,
                        tapAction = ComplicationAction.Shortcut(shortcutId = "tilt_fluid_tap:$newId"),
                        settingsAction = settingsAction
                    )
                )
            }
            else -> Triple(label, "", null)
        }

        return QsTileModel(
            id = newId,
            label = resolvedLabel,
            subtitle = sub,
            state = TileState.INACTIVE,
            category = TileCategory.COMPLICATION,
            iconVector = iconVec,
            orderIndex = orderIndex,
            isVisible = isVisible,
            isQqsFavorite = false,
            settingsAction = settingsAction,
            complicationSpec = compSpec
        )
    }

    /**
     * Permanently deletes a spawned multi-instance complication (e.g. `comp_countdown__inst_1`),
     * clearing its Room record, per-instance complication state, and per-tile styling overrides.
     */
    fun deleteComplicationInstance(tileId: String) {
        if (!isComplicationInstanceId(tileId)) return
        ComplicationDataHub.deleteComplicationInstanceData(tileId)
        PanelPreferences.resetTileStylingOptions(context, tileId)
        PanelPreferences.resetQqsTileStylingOptions(context, tileId)
        PanelPreferences.resetQsLandscapeTileStylingOptions(context, tileId)
        scope.launch(Dispatchers.IO) {
            repository.deleteById(tileId)
        }
    }
}
