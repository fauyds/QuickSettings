package com.example.system

import android.app.ActivityManager
import android.app.DownloadManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.TrafficStats
import android.net.wifi.ScanResult
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Process
import android.os.SystemClock
import android.provider.Settings
import android.telephony.TelephonyManager
import android.widget.Toast
import androidx.compose.ui.graphics.Color
import com.example.model.AppLauncherComplicationConfig
import com.example.model.AppLauncherShortcut
import com.example.model.BundledComplicationFont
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
import com.example.model.ChecklistComplicationConfig
import com.example.model.ChecklistItem
import com.example.model.ComplicationGridConfig
import com.example.model.ComplicationGridLayoutMode
import com.example.model.GoalProgressComplicationConfig
import com.example.model.HabitCounterComplicationConfig
import com.example.model.MediaState
import com.example.model.NotesComplicationConfig
import com.example.model.PhotoComplicationConfig
import com.example.model.PhotoComplicationScaleType
import com.example.model.PhotoComplicationShape
import com.example.model.TextComplicationAlignment
import com.example.model.TextComplicationBackgroundMode
import com.example.model.TextComplicationColorMode
import com.example.model.TextComplicationWeight
import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.os.PersistableBundle
import com.example.model.COMP_CLIPBOARD_SNIPPET_BASE_ID
import com.example.model.COMP_EXPANDABLE_ROW_BASE_ID
import com.example.model.COMP_NOTIFICATION_RADAR_BASE_ID
import com.example.model.COMP_RANDOMIZER_BASE_ID
import com.example.model.COMP_TILT_FLUID_BASE_ID
import com.example.model.ClipboardHistoryEntry
import com.example.model.ClipboardSnippetComplicationConfig
import com.example.model.ClipboardSnippetIcon
import com.example.model.ExpandableRowComplicationConfig
import com.example.model.ExpandableRowHeaderIcon
import com.example.model.ExpandableRowLayoutMode
import com.example.model.FolderCollapsedStyle
import com.example.model.FolderSpanCategory
import com.example.model.NotificationRadarComplicationConfig
import com.example.model.NotificationRadarFilterMode
import com.example.model.NotificationRadarMode
import com.example.model.NotificationRadarTapAction
import com.example.model.RandomizerComplicationConfig
import com.example.model.RandomizerMode
import com.example.model.TextNameComplicationConfig
import com.example.model.TileGridComplicationConfig
import com.example.model.TileGridComplicationStyle
import com.example.model.TiltFluidColorMode
import com.example.model.TiltFluidComplicationConfig
import com.example.model.TiltFluidFillMode
import com.example.model.complicationBaseId
import com.example.model.complicationInstanceNumber
import com.example.model.isComplicationGridComplicationId
import com.example.model.isExpandableRowComplicationId
import com.example.model.isTileGrid4SlotComplicationId
import com.example.service.MediaSessionManagerHelper
import com.example.service.QuickPanelAccessibilityService
import com.example.service.QuickSettingsOverlayService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.roundToInt

enum class ComplicationMicroWindowType {
    CPU_MONITOR,
    RAM_MONITOR,
    NETWORK_SPEED,
    TIMER,
    STOPWATCH,
    MEDIA_PROGRESS,
    EVENT_COUNTDOWN,
    SIGNAL_QUALITY,
    DOWNLOAD_PROGRESS,
    LUX_METER,
    BRIGHTNESS_SLIDER,
    VOLUME_SLIDER,
    BATTERY_INFO,
    STORAGE_INFO,
    BLUETOOTH_DEVICE,
    TILE_GRID_4_SLOT,
    COMPLICATION_GRID,
    NOTES,
    CHECKLIST,
    APP_LAUNCHER,
    HABIT_COUNTER,
    GOAL_PROGRESS,
    PHOTO,
    TEXT_NAME,
    CLIPBOARD_SNIPPET,
    EXPANDABLE_ROW,
    RANDOMIZER,
    NOTIFICATION_RADAR,
    TILT_FLUID
}

data class ExternalClockTicker(
    val key: String,
    val packageName: String,
    val appName: String,
    val title: String,
    val text: String,
    val isTimer: Boolean,
    val isRunning: Boolean,
    val isCountDown: Boolean,
    val baseWhenEpochMs: Long,
    val parsedDisplayMs: Long?,
    val toggleAction: PendingIntent?,
    val resetAction: PendingIntent?,
    val lapAction: PendingIntent?,
    val plusOneMinAction: PendingIntent?,
    val dismissAction: PendingIntent? = null,
    val contentIntent: PendingIntent?,
    val isFinished: Boolean = false,
    val lastUpdatedAtMs: Long = System.currentTimeMillis()
)

data class ActiveDownloadEntry(
    val id: String,
    val title: String,
    val subtitle: String,
    val progressFraction: Float,
    val isIndeterminate: Boolean,
    val speedBytesPerSec: Long,
    val speedText: String,
    val contentIntent: PendingIntent? = null,
    val packageName: String? = null,
    val isFromDownloadManager: Boolean = false
)

data class CpuMonitorState(
    val loadPct: Int = 0,
    val progress: Float = 0f,
    val coreCount: Int = Runtime.getRuntime().availableProcessors().coerceAtLeast(1),
    val avgFreqMhz: Int = 0,
    val maxFreqMhz: Int = 0,
    val sourceLabel: String = "System CPU"
)

data class RamMonitorState(
    val usagePct: Int = 0,
    val progress: Float = 0f,
    val usedGb: Float = 0f,
    val totalGb: Float = 0f,
    val availableGb: Float = 0f,
    val lowMemory: Boolean = false
)

data class NetworkSpeedState(
    val rxBytesPerSec: Long = 0L,
    val txBytesPerSec: Long = 0L,
    val totalBytesPerSec: Long = 0L,
    val peakBytesPerSec: Long = 1_000_000L,
    val configuredScaleMbps: Int = 0, // 0 = Auto
    val compactSubline: String = "0 B/s",
    val detailedSubtitle: String = "↓0 B/s ↑0 B/s",
    val progress: Float = 0f
)

data class TimerComplicationState(
    val totalDurationMs: Long = 300_000L,
    val remainingMs: Long = 300_000L,
    val isRunning: Boolean = false,
    val isFinished: Boolean = false,
    val isSyncedExternal: Boolean = false,
    val externalAppName: String? = null,
    val externalTitle: String? = null,
    val progress: Float = 1f,
    val compactSubline: String = "05:00",
    val detailedSubtitle: String = "Ready"
)

data class StopwatchComplicationState(
    val elapsedMs: Long = 0L,
    val isRunning: Boolean = false,
    val isSyncedExternal: Boolean = false,
    val externalAppName: String? = null,
    val laps: List<Long> = emptyList(),
    val progress: Float = 0f,
    val compactSubline: String = "00:00",
    val detailedSubtitle: String = "Paused"
)

data class EventCountdownState(
    val eventName: String = "Target Event",
    val targetEpochMs: Long = 0L,
    val startEpochMs: Long = 0L,
    val daysLeft: Long = 14L,
    val hoursLeft: Long = 0L,
    val minutesLeft: Long = 0L,
    val isPast: Boolean = false,
    val progress: Float = 0.5f,
    val compactSubline: String = "14d",
    val detailedSubtitle: String = "Target Event • 14d"
)

data class SignalQualityState(
    val isConnected: Boolean = false,
    val transportLabel: String = "Offline",
    val networkTypeShort: String = "Offline",
    val strengthPct: Int = 0,
    val progress: Float = 0f,
    val rssiDbm: Int? = null,
    val linkSpeedMbps: Int? = null,
    val frequencyMhz: Int? = null,
    val qualityLabel: String = "No Signal",
    val detailedSubtitle: String = "Disconnected"
)

data class DownloadProgressState(
    val entries: List<ActiveDownloadEntry> = emptyList(),
    val isDownloading: Boolean = false,
    val overallProgress: Float = 0f,
    val totalSpeedBytesPerSec: Long = 0L,
    val compactSubline: String = "Idle",
    val detailedSubtitle: String = "No downloads"
)

data class LuxMeterState(
    val lux: Float = 0f,
    val hasSensor: Boolean = true,
    val sensorName: String = "Ambient Light Sensor",
    val maxRange: Float = 10_000f,
    val maxScaleLux: Float = 10_000f,
    val brightnessPct: Int = 0,
    val progress: Float = 0f,
    val conditionLabel: String = "Waiting...",
    val compactSubline: String = "0 lx",
    val detailedSubtitle: String = "0 lx • Indoor",
    val isAutoBrightnessEnabled: Boolean = false
)

data class ComplicationSnapshot(
    val cpu: CpuMonitorState = CpuMonitorState(),
    val ram: RamMonitorState = RamMonitorState(),
    val netSpeed: NetworkSpeedState = NetworkSpeedState(),
    val timer: TimerComplicationState = TimerComplicationState(),
    val stopwatch: StopwatchComplicationState = StopwatchComplicationState(),
    val countdown: EventCountdownState = EventCountdownState(),
    val signal: SignalQualityState = SignalQualityState(),
    val downloads: DownloadProgressState = DownloadProgressState(),
    val lux: LuxMeterState = LuxMeterState(),
    val countdownInstances: Map<String, EventCountdownState> = emptyMap(),
    val timerInstances: Map<String, TimerComplicationState> = emptyMap(),
    val stopwatchInstances: Map<String, StopwatchComplicationState> = emptyMap(),
    val tileGridConfigs: Map<String, TileGridComplicationConfig> = emptyMap(),
    val complicationGridConfigs: Map<String, ComplicationGridConfig> = emptyMap(),
    val notesConfigs: Map<String, NotesComplicationConfig> = emptyMap(),
    val checklistConfigs: Map<String, ChecklistComplicationConfig> = emptyMap(),
    val appLauncherConfigs: Map<String, AppLauncherComplicationConfig> = emptyMap(),
    val habitCounterConfigs: Map<String, HabitCounterComplicationConfig> = emptyMap(),
    val goalProgressConfigs: Map<String, GoalProgressComplicationConfig> = emptyMap(),
    val photoConfigs: Map<String, PhotoComplicationConfig> = emptyMap(),
    val textNameConfigs: Map<String, TextNameComplicationConfig> = emptyMap(),
    val clipboardSnippetConfigs: Map<String, ClipboardSnippetComplicationConfig> = emptyMap(),
    val clipboardHistory: List<ClipboardHistoryEntry> = emptyList(),
    val expandableRowConfigs: Map<String, ExpandableRowComplicationConfig> = emptyMap(),
    val randomizerConfigs: Map<String, RandomizerComplicationConfig> = emptyMap(),
    val notificationRadarConfigs: Map<String, NotificationRadarComplicationConfig> = emptyMap(),
    val tiltFluidConfigs: Map<String, TiltFluidComplicationConfig> = emptyMap(),
    val tickCount: Long = 0L
) {
    fun countdownFor(tileId: String?): EventCountdownState {
        val key = tileId?.takeIf { it.isNotBlank() } ?: COMP_COUNTDOWN_BASE_ID
        return countdownInstances[key] ?: if (key == COMP_COUNTDOWN_BASE_ID) countdown else EventCountdownState()
    }

    fun timerFor(tileId: String?): TimerComplicationState {
        val key = tileId?.takeIf { it.isNotBlank() } ?: COMP_TIMER_BASE_ID
        return timerInstances[key] ?: if (key == COMP_TIMER_BASE_ID) timer else TimerComplicationState()
    }

    fun stopwatchFor(tileId: String?): StopwatchComplicationState {
        val key = tileId?.takeIf { it.isNotBlank() } ?: COMP_STOPWATCH_BASE_ID
        return stopwatchInstances[key] ?: if (key == COMP_STOPWATCH_BASE_ID) stopwatch else StopwatchComplicationState()
    }

    fun tileGridConfigFor(tileId: String?): TileGridComplicationConfig {
        val key = tileId?.takeIf { it.isNotBlank() } ?: COMP_TILE_GRID_BASE_ID
        return tileGridConfigs[key] ?: TileGridComplicationConfig()
    }

    fun complicationGridConfigFor(tileId: String?): ComplicationGridConfig {
        val key = tileId?.takeIf { it.isNotBlank() } ?: COMP_GRID_BASE_ID
        return complicationGridConfigs[key] ?: ComplicationGridConfig()
    }

    fun notesFor(tileId: String?): NotesComplicationConfig {
        val key = tileId?.takeIf { it.isNotBlank() } ?: COMP_NOTES_BASE_ID
        return notesConfigs[key] ?: NotesComplicationConfig()
    }

    fun checklistFor(tileId: String?): ChecklistComplicationConfig {
        val key = tileId?.takeIf { it.isNotBlank() } ?: COMP_CHECKLIST_BASE_ID
        return checklistConfigs[key] ?: ChecklistComplicationConfig()
    }

    fun appLauncherFor(tileId: String?): AppLauncherComplicationConfig {
        val key = tileId?.takeIf { it.isNotBlank() } ?: COMP_APP_LAUNCHER_BASE_ID
        return appLauncherConfigs[key] ?: AppLauncherComplicationConfig()
    }

    fun habitCounterFor(tileId: String?): HabitCounterComplicationConfig {
        val key = tileId?.takeIf { it.isNotBlank() } ?: COMP_HABIT_COUNTER_BASE_ID
        return habitCounterConfigs[key] ?: HabitCounterComplicationConfig()
    }

    fun goalProgressFor(tileId: String?): GoalProgressComplicationConfig {
        val key = tileId?.takeIf { it.isNotBlank() } ?: COMP_GOAL_PROGRESS_BASE_ID
        return goalProgressConfigs[key] ?: GoalProgressComplicationConfig()
    }

    fun photoFor(tileId: String?): PhotoComplicationConfig {
        val key = tileId?.takeIf { it.isNotBlank() } ?: COMP_PHOTO_BASE_ID
        return photoConfigs[key] ?: PhotoComplicationConfig()
    }

    fun textNameFor(tileId: String?): TextNameComplicationConfig {
        val key = tileId?.takeIf { it.isNotBlank() } ?: COMP_TEXT_NAME_BASE_ID
        return textNameConfigs[key] ?: TextNameComplicationConfig()
    }

    fun clipboardSnippetFor(tileId: String?): ClipboardSnippetComplicationConfig {
        val key = tileId?.takeIf { it.isNotBlank() } ?: COMP_CLIPBOARD_SNIPPET_BASE_ID
        return clipboardSnippetConfigs[key] ?: ClipboardSnippetComplicationConfig()
    }

    fun expandableRowFor(tileId: String?): ExpandableRowComplicationConfig {
        val key = tileId?.takeIf { it.isNotBlank() } ?: COMP_EXPANDABLE_ROW_BASE_ID
        return expandableRowConfigs[key] ?: ExpandableRowComplicationConfig()
    }

    fun randomizerFor(tileId: String?): RandomizerComplicationConfig {
        val key = tileId?.takeIf { it.isNotBlank() } ?: COMP_RANDOMIZER_BASE_ID
        return randomizerConfigs[key] ?: RandomizerComplicationConfig()
    }

    fun notificationRadarFor(tileId: String?): NotificationRadarComplicationConfig {
        val key = tileId?.takeIf { it.isNotBlank() } ?: COMP_NOTIFICATION_RADAR_BASE_ID
        return notificationRadarConfigs[key] ?: NotificationRadarComplicationConfig()
    }

    fun tiltFluidFor(tileId: String?): TiltFluidComplicationConfig {
        val key = tileId?.takeIf { it.isNotBlank() } ?: COMP_TILT_FLUID_BASE_ID
        return tiltFluidConfigs[key] ?: TiltFluidComplicationConfig()
    }
}

object ComplicationDataHub {

    private const val PREFS_NAME = "quickpanel_complications_prefs"
    private const val KEY_EVENT_NAME = "event_countdown_name"
    private const val KEY_EVENT_TARGET_MS = "event_countdown_target_ms"
    private const val KEY_EVENT_START_MS = "event_countdown_start_ms"
    private const val KEY_EVENT_INSTANCES_JSON = "event_countdown_instances_json"
    private const val KEY_TIMER_DURATION_MS = "local_timer_duration_ms"
    private const val KEY_TIMER_BASE_STATE_JSON = "local_timer_base_state_json"
    private const val KEY_TIMER_INSTANCES_JSON = "local_timer_instances_json"
    private const val KEY_STOPWATCH_STATE_JSON = "local_stopwatch_state_json"
    private const val KEY_TILE_GRID_INSTANCES_JSON = "tile_grid_instances_json"
    private const val KEY_COMP_GRID_INSTANCES_JSON = "comp_grid_instances_json"
    private const val KEY_NOTES_INSTANCES_JSON = "notes_instances_json"
    private const val KEY_CHECKLIST_INSTANCES_JSON = "checklist_instances_json"
    private const val KEY_APP_LAUNCHER_INSTANCES_JSON = "app_launcher_instances_json"
    private const val KEY_HABIT_COUNTER_INSTANCES_JSON = "habit_counter_instances_json"
    private const val KEY_GOAL_PROGRESS_INSTANCES_JSON = "goal_progress_instances_json"
    private const val KEY_PHOTO_INSTANCES_JSON = "photo_instances_json"
    private const val KEY_TEXT_NAME_INSTANCES_JSON = "text_name_instances_json"
    private const val KEY_CLIPBOARD_SNIPPET_INSTANCES_JSON = "clipboard_snippet_instances_json"
    private const val KEY_CLIPBOARD_HISTORY_JSON = "clipboard_history_json"
    private const val KEY_EXPANDABLE_ROW_INSTANCES_JSON = "expandable_row_instances_json"
    private const val KEY_RANDOMIZER_INSTANCES_JSON = "randomizer_instances_json"
    private const val KEY_NOTIFICATION_RADAR_INSTANCES_JSON = "notification_radar_instances_json"
    private const val KEY_TILT_FLUID_INSTANCES_JSON = "tilt_fluid_instances_json"
    private const val KEY_DAILY_NOTIF_DATE = "daily_notif_date_key"
    private const val KEY_DAILY_NOTIF_COUNT = "daily_notif_count"
    private const val KEY_NET_SCALE_MBPS = "net_speed_scale_mbps"
    private const val KEY_LUX_MAX_SCALE = "lux_max_scale"

    private data class CountdownRecord(
        val eventName: String,
        val targetEpochMs: Long,
        val startEpochMs: Long
    )

    private data class LocalTimerRecord(
        var configuredDurationMs: Long = 300_000L,
        var totalMs: Long = 300_000L,
        var remainingMs: Long = 300_000L,
        var endElapsedMs: Long = 0L,
        var isRunning: Boolean = false,
        var finishedAlerted: Boolean = false
    )

    private data class LocalStopwatchRecord(
        var accumulatedMs: Long = 0L,
        var startElapsedMs: Long = 0L,
        var isRunning: Boolean = false,
        var laps: List<Long> = emptyList()
    )

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var appContext: Context? = null
    @Volatile
    private var initialized = false
    private var pollingJob: Job? = null

    private val _snapshot = MutableStateFlow(ComplicationSnapshot())
    val snapshot: StateFlow<ComplicationSnapshot> = _snapshot.asStateFlow()

    private val _activeMicroWindow = MutableStateFlow<ComplicationMicroWindowType?>(null)
    val activeMicroWindow: StateFlow<ComplicationMicroWindowType?> = _activeMicroWindow.asStateFlow()

    private val _activeMicroWindowTileId = MutableStateFlow<String?>(null)
    val activeMicroWindowTileId: StateFlow<String?> = _activeMicroWindowTileId.asStateFlow()

    // Multi-instance state maps (keyed by full tileId, e.g. "comp_countdown", "comp_countdown__inst_1")
    private val countdownRecords = ConcurrentHashMap<String, CountdownRecord>()
    private val extraTimerRecords = ConcurrentHashMap<String, LocalTimerRecord>()
    private val extraStopwatchRecords = ConcurrentHashMap<String, LocalStopwatchRecord>()
    private val tileGridRecords = ConcurrentHashMap<String, TileGridComplicationConfig>()
    private val compGridRecords = ConcurrentHashMap<String, ComplicationGridConfig>()
    private val notesRecords = ConcurrentHashMap<String, NotesComplicationConfig>()
    private val checklistRecords = ConcurrentHashMap<String, ChecklistComplicationConfig>()
    private val appLauncherRecords = ConcurrentHashMap<String, AppLauncherComplicationConfig>()
    private val habitCounterRecords = ConcurrentHashMap<String, HabitCounterComplicationConfig>()
    private val goalProgressRecords = ConcurrentHashMap<String, GoalProgressComplicationConfig>()
    private val photoRecords = ConcurrentHashMap<String, PhotoComplicationConfig>()
    private val textNameRecords = ConcurrentHashMap<String, TextNameComplicationConfig>()
    private val clipboardSnippetRecords = ConcurrentHashMap<String, ClipboardSnippetComplicationConfig>()
    private val expandableRowRecords = ConcurrentHashMap<String, ExpandableRowComplicationConfig>()
    private val randomizerRecords = ConcurrentHashMap<String, RandomizerComplicationConfig>()
    private val notificationRadarRecords = ConcurrentHashMap<String, NotificationRadarComplicationConfig>()
    private val tiltFluidRecords = ConcurrentHashMap<String, TiltFluidComplicationConfig>()

    private val _dailyNotificationCount = MutableStateFlow(0)
    val dailyNotificationCount: StateFlow<Int> = _dailyNotificationCount.asStateFlow()
    @Volatile
    private var dailyNotificationDateKey: String = ""
    private val recentNotificationPostTimes = ConcurrentHashMap<String, Long>()
    private val dailyNotifLock = Any()

    private val _clipboardCopiedIds = MutableStateFlow<Set<String>>(emptySet())
    val clipboardCopiedIds: StateFlow<Set<String>> = _clipboardCopiedIds.asStateFlow()
    private val clipboardCopiedJobs = ConcurrentHashMap<String, Job>()
    private val clipboardHistoryRecords = mutableListOf<ClipboardHistoryEntry>()
    private val clipboardHistoryLock = Any()
    @Volatile
    private var clipboardListenerRegistered = false
    private var primaryClipChangedListener: ClipboardManager.OnPrimaryClipChangedListener? = null

    private val _expandedRowIds = MutableStateFlow<Set<String>>(emptySet())
    val expandedRowIds: StateFlow<Set<String>> = _expandedRowIds.asStateFlow()

    private val _activeExpandedFolderId = MutableStateFlow<String?>(null)
    val activeExpandedFolderId: StateFlow<String?> = _activeExpandedFolderId.asStateFlow()

    private val _customFontImportError = MutableStateFlow<Pair<String, String>?>(null)
    val customFontImportError: StateFlow<Pair<String, String>?> = _customFontImportError.asStateFlow()

    // CPU sampling state
    private var prevProcTotal: Long = -1L
    private var prevProcIdle: Long = -1L
    private var prevAppCpuMs: Long = -1L
    private var prevAppWallMs: Long = -1L
    @Volatile
    private var procStatUnavailable: Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
    @Volatile
    private var loadAvgUnavailable: Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
    @Volatile
    private var cpuFreqUnavailable: Boolean = false

    // Network sampling state
    private var prevRxBytes: Long = -1L
    private var prevTxBytes: Long = -1L
    private var prevTrafficTimeMs: Long = -1L
    private var observedPeakBps: Long = 1_000_000L
    private var configuredScaleMbps: Int = 0

    // DownloadManager sampling state
    private var prevDmDownloadedBytes: Long = -1L
    private var prevDmSampleTimeMs: Long = -1L

    // Notification-sourced tickers & downloads
    @Volatile
    private var externalTimerTicker: ExternalClockTicker? = null
    @Volatile
    private var externalTimerMaxDurationMs: Long = 0L
    @Volatile
    private var externalTimerKey: String? = null
    @Volatile
    private var externalStopwatchTicker: ExternalClockTicker? = null
    @Volatile
    private var notificationDownloads: List<ActiveDownloadEntry> = emptyList()
    @Volatile
    private var lastDownloadPackageName: String? = null
    @Volatile
    private var lastDownloadContentIntent: PendingIntent? = null

    // Local Timer state
    @Volatile
    private var configuredTimerDurationMs: Long = 300_000L
    @Volatile
    private var localTimerTotalMs: Long = 300_000L
    @Volatile
    private var localTimerRemainingMs: Long = 300_000L
    @Volatile
    private var localTimerEndElapsedMs: Long = 0L
    @Volatile
    private var localTimerRunning: Boolean = false
    @Volatile
    private var localTimerFinishedAlerted: Boolean = false
    @Volatile
    private var activeTimerRingtone: android.media.Ringtone? = null

    // Local Stopwatch state
    private var localSwAccumulatedMs: Long = 0L
    private var localSwStartElapsedMs: Long = 0L
    private var localSwRunning: Boolean = false
    private var localSwLaps: List<Long> = emptyList()

    // Event Countdown persisted state
    private var eventName: String = "Target Event"
    private var eventTargetMs: Long = 0L
    private var eventStartMs: Long = 0L

    // Lux sensor state
    @Volatile
    private var currentLux: Float = 0f
    @Volatile
    private var hasLuxReading: Boolean = false
    @Volatile
    private var luxSensorAvailable: Boolean = false
    @Volatile
    private var luxSensorName: String = "Ambient Light Sensor"
    @Volatile
    private var luxSensorMaxRange: Float = 10_000f
    private var luxMaxScale: Float = 10_000f
    private var sensorManager: SensorManager? = null
    private var lightSensor: Sensor? = null
    private var lightSensorListener: SensorEventListener? = null
    @Volatile
    private var isLightSensorRegistered: Boolean = false
    @Volatile
    private var isOverlayActive: Boolean = false
    @Volatile
    private var isAppForegroundActive: Boolean = false

    fun init(context: Context) {
        val ctx = context.applicationContext
        appContext = ctx
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            initialized = true
            loadPreferences(ctx)
            initLuxSensor(ctx)
            syncLuxSensorRegistration()
            registerClipboardListener(ctx)
            captureSystemClipboard(ctx)
            startPolling()
        }
    }

    fun setOverlayActive(active: Boolean) {
        val changed = isOverlayActive != active
        isOverlayActive = active
        if (!initialized) return
        syncLuxSensorRegistration()
        if (active && changed) {
            appContext?.let { captureSystemClipboard(it) }
            scope.launch { refreshTelemetryNow() }
        }
    }

    fun setAppForegroundActive(active: Boolean) {
        val changed = isAppForegroundActive != active
        isAppForegroundActive = active
        if (!initialized) return
        syncLuxSensorRegistration()
        if (active && changed) {
            appContext?.let { captureSystemClipboard(it) }
            scope.launch { refreshTelemetryNow() }
        }
    }

    fun isIdlePollingPaused(): Boolean {
        val hasActiveUi = isOverlayActive ||
            isAppForegroundActive ||
            _activeMicroWindow.value != null ||
            QuickPanelAccessibilityService.instance?.isPanelShowing == true ||
            QuickSettingsOverlayService.instance?.isPanelShowing == true
        if (hasActiveUi) return false
        return !localTimerRunning &&
            !localSwRunning &&
            externalTimerTicker?.isRunning != true &&
            externalStopwatchTicker?.isRunning != true
    }

    private fun isDeviceInteractive(): Boolean {
        val ctx = appContext ?: return true
        return try {
            val pm = ctx.getSystemService(Context.POWER_SERVICE) as? android.os.PowerManager
            pm?.isInteractive != false
        } catch (_: Throwable) {
            true
        }
    }

    private fun shouldSampleFullTelemetry(): Boolean {
        val hasActiveUi = isOverlayActive ||
            isAppForegroundActive ||
            _activeMicroWindow.value != null ||
            QuickPanelAccessibilityService.instance?.isPanelShowing == true ||
            QuickSettingsOverlayService.instance?.isPanelShowing == true
        return hasActiveUi && isDeviceInteractive()
    }

    private fun loadPreferences(ctx: Context) {
        val prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        eventName = prefs.getString(KEY_EVENT_NAME, "Target Event")?.takeIf { it.isNotBlank() } ?: "Target Event"
        val now = System.currentTimeMillis()
        val savedTarget = prefs.getLong(KEY_EVENT_TARGET_MS, 0L)
        val savedStart = prefs.getLong(KEY_EVENT_START_MS, 0L)
        if (savedTarget <= 0L) {
            val cal = Calendar.getInstance().apply {
                timeInMillis = now
                add(Calendar.DAY_OF_YEAR, 14)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            eventTargetMs = cal.timeInMillis
            eventStartMs = now
            prefs.edit()
                .putString(KEY_EVENT_NAME, eventName)
                .putLong(KEY_EVENT_TARGET_MS, eventTargetMs)
                .putLong(KEY_EVENT_START_MS, eventStartMs)
                .apply()
        } else {
            eventTargetMs = savedTarget
            eventStartMs = if (savedStart > 0L) savedStart else (savedTarget - 14L * 86_400_000L)
        }
        configuredTimerDurationMs = prefs.getLong(KEY_TIMER_DURATION_MS, 300_000L).coerceIn(10_000L, 36_000_000L)
        localTimerRunning = false
        localTimerFinishedAlerted = false
        localTimerTotalMs = configuredTimerDurationMs
        localTimerRemainingMs = localTimerTotalMs
        val rawBaseTimerJson = prefs.getString(KEY_TIMER_BASE_STATE_JSON, null)
        if (!rawBaseTimerJson.isNullOrBlank()) {
            try {
                val baseTimerObj = org.json.JSONObject(rawBaseTimerJson)
                val savedTotal = baseTimerObj.optLong("totalMs", configuredTimerDurationMs)
                    .coerceIn(10_000L, 36_000_000L)
                val savedRem = baseTimerObj.optLong("remainingMs", savedTotal)
                    .coerceIn(0L, savedTotal)
                localTimerTotalMs = savedTotal
                localTimerRemainingMs = savedRem
            } catch (_: Throwable) {}
        }
        configuredScaleMbps = prefs.getInt(KEY_NET_SCALE_MBPS, 0)
        luxMaxScale = prefs.getFloat(KEY_LUX_MAX_SCALE, 10_000f).coerceIn(500f, 100_000f)

        // Load multi-instance countdown records (base + spawned instances)
        countdownRecords.clear()
        countdownRecords[COMP_COUNTDOWN_BASE_ID] = CountdownRecord(
            eventName = eventName,
            targetEpochMs = eventTargetMs,
            startEpochMs = eventStartMs
        )
        val rawCountdownJson = prefs.getString(KEY_EVENT_INSTANCES_JSON, null)
        if (!rawCountdownJson.isNullOrBlank()) {
            try {
                val root = org.json.JSONObject(rawCountdownJson)
                val keys = root.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val obj = root.optJSONObject(key) ?: continue
                    val recName = obj.optString("name", "Target Event").trim().ifBlank { "Target Event" }
                    val recTarget = obj.optLong("targetMs", 0L)
                    val recStart = obj.optLong("startMs", 0L)
                    if (recTarget > 0L) {
                        countdownRecords[key] = CountdownRecord(
                            eventName = recName,
                            targetEpochMs = recTarget,
                            startEpochMs = if (recStart > 0L) recStart else (recTarget - 14L * 86_400_000L)
                        )
                    }
                }
            } catch (_: Throwable) {}
        }

        // Load multi-instance timer durations & saved remaining/total state (backward compatible with legacy bare Long)
        extraTimerRecords.clear()
        val rawTimerJson = prefs.getString(KEY_TIMER_INSTANCES_JSON, null)
        if (!rawTimerJson.isNullOrBlank()) {
            try {
                val root = org.json.JSONObject(rawTimerJson)
                val keys = root.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    if (key == COMP_TIMER_BASE_ID) continue
                    val itemObj = root.optJSONObject(key)
                    if (itemObj != null) {
                        val dur = itemObj.optLong("configuredDurationMs", 300_000L).coerceIn(10_000L, 36_000_000L)
                        val total = itemObj.optLong("totalMs", dur).coerceIn(10_000L, 36_000_000L)
                        val rem = itemObj.optLong("remainingMs", total).coerceIn(0L, total)
                        extraTimerRecords[key] = LocalTimerRecord(
                            configuredDurationMs = dur,
                            totalMs = total,
                            remainingMs = rem
                        )
                    } else {
                        val dur = root.optLong(key, 300_000L).coerceIn(10_000L, 36_000_000L)
                        extraTimerRecords[key] = LocalTimerRecord(
                            configuredDurationMs = dur,
                            totalMs = dur,
                            remainingMs = dur
                        )
                    }
                }
            } catch (_: Throwable) {}
        }

        // Load persisted stopwatch state (base + extra instances & laps)
        localSwRunning = false
        localSwAccumulatedMs = 0L
        localSwLaps = emptyList()
        extraStopwatchRecords.clear()
        val rawStopwatchJson = prefs.getString(KEY_STOPWATCH_STATE_JSON, null)
        if (!rawStopwatchJson.isNullOrBlank()) {
            try {
                val root = org.json.JSONObject(rawStopwatchJson)
                fun parseLaps(arr: org.json.JSONArray?): List<Long> = buildList {
                    if (arr != null) {
                        for (i in 0 until arr.length()) {
                            val v = arr.optLong(i, -1L)
                            if (v > 0L) add(v)
                        }
                    }
                }.take(20)

                val baseObj = root.optJSONObject(COMP_STOPWATCH_BASE_ID) ?: root.optJSONObject("base")
                if (baseObj != null) {
                    localSwAccumulatedMs = baseObj.optLong("accumulatedMs", 0L).coerceAtLeast(0L)
                    localSwLaps = parseLaps(baseObj.optJSONArray("laps"))
                }
                val instancesObj = root.optJSONObject("instances")
                if (instancesObj != null) {
                    val keys = instancesObj.keys()
                    while (keys.hasNext()) {
                        val key = keys.next()
                        if (key.isBlank() || key == COMP_STOPWATCH_BASE_ID) continue
                        val obj = instancesObj.optJSONObject(key) ?: continue
                        extraStopwatchRecords[key] = LocalStopwatchRecord(
                            accumulatedMs = obj.optLong("accumulatedMs", 0L).coerceAtLeast(0L),
                            isRunning = false,
                            laps = parseLaps(obj.optJSONArray("laps"))
                        )
                    }
                }
            } catch (_: Throwable) {}
        }

        // Load multi-instance 4-Slot Tile Grid configs
        tileGridRecords.clear()
        val rawGridJson = prefs.getString(KEY_TILE_GRID_INSTANCES_JSON, null)
        if (!rawGridJson.isNullOrBlank()) {
            try {
                val root = org.json.JSONObject(rawGridJson)
                val keys = root.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val obj = root.optJSONObject(key) ?: continue
                    val activeCount = obj.optInt("activeSlotCount", TileGridComplicationConfig.MAX_SLOTS)
                        .coerceIn(TileGridComplicationConfig.MIN_SLOTS, TileGridComplicationConfig.MAX_SLOTS)
                    val arr = obj.optJSONArray("slots")
                    val slots = List(TileGridComplicationConfig.MAX_SLOTS) { i ->
                        if (arr != null && i < arr.length() && !arr.isNull(i)) {
                            arr.optString(i, "").takeIf { it.isNotBlank() }
                        } else null
                    }
                    val style = TileGridComplicationStyle.fromId(obj.optString("style", ""))
                    tileGridRecords[key] = TileGridComplicationConfig(
                        activeSlotCount = activeCount,
                        slotTileIds = slots,
                        style = style
                    )
                }
            } catch (_: Throwable) {}
        }
        if (!tileGridRecords.containsKey(COMP_TILE_GRID_BASE_ID)) {
            tileGridRecords[COMP_TILE_GRID_BASE_ID] = TileGridComplicationConfig()
        }

        // Load multi-instance Complication Grid configs
        compGridRecords.clear()
        val rawCompGridJson = prefs.getString(KEY_COMP_GRID_INSTANCES_JSON, null)
        if (!rawCompGridJson.isNullOrBlank()) {
            try {
                val root = org.json.JSONObject(rawCompGridJson)
                val keys = root.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val obj = root.optJSONObject(key) ?: continue
                    val arr = obj.optJSONArray("slots")
                    val slots = List(ComplicationGridConfig.MAX_SLOTS) { i ->
                        if (arr != null && i < arr.length() && !arr.isNull(i)) {
                            arr.optString(i, "")
                                .takeIf { it.isNotBlank() && !isComplicationGridComplicationId(it) }
                        } else null
                    }
                    val enabledArr = obj.optJSONArray("slotEnabled")
                    val enabled = List(ComplicationGridConfig.MAX_SLOTS) { i ->
                        if (enabledArr != null && i < enabledArr.length() && !enabledArr.isNull(i)) {
                            enabledArr.optBoolean(i, true)
                        } else true
                    }
                    val mode = ComplicationGridLayoutMode.fromId(obj.optString("layoutMode", ""))
                    val spacing = obj.optInt("spacingDp", ComplicationGridConfig.DEFAULT_SPACING_DP)
                        .coerceIn(ComplicationGridConfig.MIN_SPACING_DP, ComplicationGridConfig.MAX_SPACING_DP)
                    val showBg = obj.optBoolean("showBackgroundCard", true)
                    val showDividers = obj.optBoolean("showListDividers", true)
                    compGridRecords[key] = ComplicationGridConfig(
                        slotComplicationIds = slots,
                        slotEnabled = enabled,
                        layoutMode = mode,
                        spacingDp = spacing,
                        showBackgroundCard = showBg,
                        showListDividers = showDividers
                    )
                }
            } catch (_: Throwable) {}
        }
        if (!compGridRecords.containsKey(COMP_GRID_BASE_ID)) {
            compGridRecords[COMP_GRID_BASE_ID] = ComplicationGridConfig()
        }

        // Load multi-instance Notes configs
        notesRecords.clear()
        val rawNotesJson = prefs.getString(KEY_NOTES_INSTANCES_JSON, null)
        if (!rawNotesJson.isNullOrBlank()) {
            try {
                val root = org.json.JSONObject(rawNotesJson)
                val keys = root.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val obj = root.optJSONObject(key) ?: continue
                    notesRecords[key] = NotesComplicationConfig(
                        title = obj.optString("title", "Quick Note"),
                        body = obj.optString("body", ""),
                        updatedAtMs = obj.optLong("updatedAtMs", 0L)
                    )
                }
            } catch (_: Throwable) {}
        }
        if (!notesRecords.containsKey(COMP_NOTES_BASE_ID)) {
            notesRecords[COMP_NOTES_BASE_ID] = NotesComplicationConfig()
        }

        // Load multi-instance Checklist configs
        checklistRecords.clear()
        val rawChecklistJson = prefs.getString(KEY_CHECKLIST_INSTANCES_JSON, null)
        if (!rawChecklistJson.isNullOrBlank()) {
            try {
                val root = org.json.JSONObject(rawChecklistJson)
                val keys = root.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val obj = root.optJSONObject(key) ?: continue
                    val title = obj.optString("title", "Daily Tasks")
                    val arr = obj.optJSONArray("items")
                    val items = buildList {
                        if (arr != null) {
                            for (i in 0 until arr.length()) {
                                val itemObj = arr.optJSONObject(i) ?: continue
                                val id = itemObj.optString("id", "").ifBlank { "task_${i + 1}" }
                                val text = itemObj.optString("text", "").trim()
                                if (text.isNotEmpty()) {
                                    add(
                                        ChecklistItem(
                                            id = id,
                                            text = text,
                                            isChecked = itemObj.optBoolean("isChecked", false)
                                        )
                                    )
                                }
                            }
                        }
                    }
                    checklistRecords[key] = ChecklistComplicationConfig(title = title, items = items)
                }
            } catch (_: Throwable) {}
        }
        if (!checklistRecords.containsKey(COMP_CHECKLIST_BASE_ID)) {
            checklistRecords[COMP_CHECKLIST_BASE_ID] = ChecklistComplicationConfig()
        }

        // Load multi-instance App Launcher configs
        appLauncherRecords.clear()
        val rawLauncherJson = prefs.getString(KEY_APP_LAUNCHER_INSTANCES_JSON, null)
        if (!rawLauncherJson.isNullOrBlank()) {
            try {
                val root = org.json.JSONObject(rawLauncherJson)
                val keys = root.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val obj = root.optJSONObject(key) ?: continue
                    val title = obj.optString("title", "App Launcher")
                    val arr = obj.optJSONArray("apps")
                    val apps = buildList {
                        if (arr != null) {
                            for (i in 0 until arr.length()) {
                                val appObj = arr.optJSONObject(i) ?: continue
                                val pkg = appObj.optString("packageName", "").trim()
                                if (pkg.isNotEmpty()) {
                                    add(
                                        AppLauncherShortcut(
                                            packageName = pkg,
                                            label = appObj.optString("label", pkg).ifBlank { pkg },
                                            activityClassName = appObj.optString("activityClassName", "")
                                                .takeIf { it.isNotBlank() }
                                        )
                                    )
                                }
                            }
                        }
                    }.take(AppLauncherComplicationConfig.MAX_APPS)
                    val style = TileGridComplicationStyle.fromId(obj.optString("style", ""))
                    appLauncherRecords[key] = AppLauncherComplicationConfig(
                        title = title,
                        apps = apps,
                        style = style
                    )
                }
            } catch (_: Throwable) {}
        }
        if (!appLauncherRecords.containsKey(COMP_APP_LAUNCHER_BASE_ID)) {
            appLauncherRecords[COMP_APP_LAUNCHER_BASE_ID] = AppLauncherComplicationConfig()
        }

        // Load multi-instance Habit Counter configs
        habitCounterRecords.clear()
        val rawHabitJson = prefs.getString(KEY_HABIT_COUNTER_INSTANCES_JSON, null)
        if (!rawHabitJson.isNullOrBlank()) {
            try {
                val root = org.json.JSONObject(rawHabitJson)
                val keys = root.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val obj = root.optJSONObject(key) ?: continue
                    habitCounterRecords[key] = HabitCounterComplicationConfig(
                        title = obj.optString("title", "Habit Counter"),
                        count = obj.optInt("count", 0).coerceAtLeast(0),
                        step = obj.optInt("step", 1).coerceIn(1, 1000),
                        unit = obj.optString("unit", "")
                    )
                }
            } catch (_: Throwable) {}
        }
        if (!habitCounterRecords.containsKey(COMP_HABIT_COUNTER_BASE_ID)) {
            habitCounterRecords[COMP_HABIT_COUNTER_BASE_ID] = HabitCounterComplicationConfig()
        }

        // Load multi-instance Goal Progress configs
        goalProgressRecords.clear()
        val rawGoalJson = prefs.getString(KEY_GOAL_PROGRESS_INSTANCES_JSON, null)
        if (!rawGoalJson.isNullOrBlank()) {
            try {
                val root = org.json.JSONObject(rawGoalJson)
                val keys = root.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val obj = root.optJSONObject(key) ?: continue
                    goalProgressRecords[key] = GoalProgressComplicationConfig(
                        title = obj.optString("title", "Daily Goal"),
                        current = obj.optInt("current", 0).coerceAtLeast(0),
                        target = obj.optInt("target", 10).coerceAtLeast(1),
                        step = obj.optInt("step", 1).coerceIn(1, 10000),
                        unit = obj.optString("unit", "")
                    )
                }
            } catch (_: Throwable) {}
        }
        if (!goalProgressRecords.containsKey(COMP_GOAL_PROGRESS_BASE_ID)) {
            goalProgressRecords[COMP_GOAL_PROGRESS_BASE_ID] = GoalProgressComplicationConfig()
        }

        // Load multi-instance Photo configs
        photoRecords.clear()
        val rawPhotoJson = prefs.getString(KEY_PHOTO_INSTANCES_JSON, null)
        if (!rawPhotoJson.isNullOrBlank()) {
            try {
                val root = org.json.JSONObject(rawPhotoJson)
                val keys = root.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val obj = root.optJSONObject(key) ?: continue
                    val rawPath = obj.optString("imagePath", "").takeIf { it.isNotBlank() }
                    photoRecords[key] = PhotoComplicationConfig(
                        imagePath = rawPath,
                        scaleType = PhotoComplicationScaleType.fromId(obj.optString("scaleType", "")),
                        shape = PhotoComplicationShape.fromId(obj.optString("shape", "")),
                        tintOverlayAlpha = obj.optDouble("tintOverlayAlpha", 0.0).toFloat()
                            .coerceIn(0f, PhotoComplicationConfig.MAX_TINT_ALPHA),
                        showBorderOverlay = obj.optBoolean("showBorderOverlay", false),
                        imageVersion = obj.optLong("imageVersion", 0L)
                    )
                }
            } catch (_: Throwable) {}
        }
        if (!photoRecords.containsKey(COMP_PHOTO_BASE_ID)) {
            photoRecords[COMP_PHOTO_BASE_ID] = PhotoComplicationConfig()
        }

        // Load multi-instance Text / Name (+ Combined Badge) configs
        textNameRecords.clear()
        val rawTextNameJson = prefs.getString(KEY_TEXT_NAME_INSTANCES_JSON, null)
        if (!rawTextNameJson.isNullOrBlank()) {
            try {
                val root = org.json.JSONObject(rawTextNameJson)
                val keys = root.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val obj = root.optJSONObject(key) ?: continue
                    val customPath = obj.optString("customFontPath", "").takeIf { it.isNotBlank() }
                    val customName = obj.optString("customFontName", "").takeIf { it.isNotBlank() }
                    val badgePath = obj.optString("badgeImagePath", "").takeIf { it.isNotBlank() }
                    textNameRecords[key] = TextNameComplicationConfig(
                        text = obj.optString("text", TextNameComplicationConfig.DEFAULT_TEXT),
                        fontId = obj.optString("fontId", BundledComplicationFont.DEFAULT.id)
                            .ifBlank { BundledComplicationFont.DEFAULT.id },
                        customFontPath = customPath,
                        customFontName = customName,
                        fontWeight = TextComplicationWeight.fromId(obj.optString("fontWeight", "")),
                        fontSizeSp = obj.optInt("fontSizeSp", TextNameComplicationConfig.DEFAULT_FONT_SIZE_SP)
                            .coerceIn(TextNameComplicationConfig.MIN_FONT_SIZE_SP, TextNameComplicationConfig.MAX_FONT_SIZE_SP),
                        alignment = TextComplicationAlignment.fromId(obj.optString("alignment", "")),
                        colorMode = TextComplicationColorMode.fromId(obj.optString("colorMode", "")),
                        customColorArgb = obj.optInt("customColorArgb", TextNameComplicationConfig.DEFAULT_CUSTOM_COLOR_ARGB),
                        backgroundMode = TextComplicationBackgroundMode.fromId(obj.optString("backgroundMode", "")),
                        badgeModeEnabled = obj.optBoolean("badgeModeEnabled", false),
                        badgeImagePath = badgePath,
                        badgeImageVersion = obj.optLong("badgeImageVersion", 0L)
                    )
                }
            } catch (_: Throwable) {}
        }
        if (!textNameRecords.containsKey(COMP_TEXT_NAME_BASE_ID)) {
            textNameRecords[COMP_TEXT_NAME_BASE_ID] = TextNameComplicationConfig()
        }

        // Load Clipboard configs & migrate legacy unedited Quick Copy title to Clipboard
        clipboardSnippetRecords.clear()
        val rawClipboardJson = prefs.getString(KEY_CLIPBOARD_SNIPPET_INSTANCES_JSON, null)
        if (!rawClipboardJson.isNullOrBlank()) {
            try {
                val root = org.json.JSONObject(rawClipboardJson)
                val keys = root.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val obj = root.optJSONObject(key) ?: continue
                    val hasCustomAccent = obj.has("customAccentColorArgb") && !obj.isNull("customAccentColorArgb")
                    val rawTitle = obj.optString("title", ClipboardSnippetComplicationConfig.DEFAULT_TITLE)
                        .take(ClipboardSnippetComplicationConfig.MAX_TITLE_LENGTH)
                    val rawSnippet = obj.optString("snippetText", "")
                        .take(ClipboardSnippetComplicationConfig.MAX_SNIPPET_LENGTH)
                    val migratedTitle = if (
                        rawSnippet.isBlank() &&
                        (rawTitle == "Quick Copy" || rawTitle.startsWith("Quick Copy ") || rawTitle == "Clipboard Snippet")
                    ) {
                        ClipboardSnippetComplicationConfig.DEFAULT_TITLE
                    } else {
                        rawTitle
                    }
                    clipboardSnippetRecords[key] = ClipboardSnippetComplicationConfig(
                        title = migratedTitle,
                        snippetText = rawSnippet,
                        maskPreview = obj.optBoolean("maskPreview", false),
                        iconId = ClipboardSnippetIcon.fromId(obj.optString("iconId", "")).id,
                        customAccentColorArgb = if (hasCustomAccent) obj.optInt("customAccentColorArgb") else null,
                        showToastOnCopy = obj.optBoolean("showToastOnCopy", true)
                    )
                }
            } catch (_: Throwable) {}
        }
        if (!clipboardSnippetRecords.containsKey(COMP_CLIPBOARD_SNIPPET_BASE_ID)) {
            clipboardSnippetRecords[COMP_CLIPBOARD_SNIPPET_BASE_ID] = ClipboardSnippetComplicationConfig()
        }

        // Load saved Clipboard history entries
        synchronized(clipboardHistoryLock) {
            clipboardHistoryRecords.clear()
            val rawHistoryJson = prefs.getString(KEY_CLIPBOARD_HISTORY_JSON, null)
            if (!rawHistoryJson.isNullOrBlank()) {
                try {
                    val arr = org.json.JSONArray(rawHistoryJson)
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val text = obj.optString("text", "")
                            .take(ClipboardHistoryEntry.MAX_ENTRY_LENGTH)
                        if (text.isBlank()) continue
                        val entryId = obj.optString("id", "").ifBlank { "clip_${obj.optLong("copiedAtMs", i.toLong())}_$i" }
                        clipboardHistoryRecords.add(
                            ClipboardHistoryEntry(
                                id = entryId,
                                text = text,
                                copiedAtMs = obj.optLong("copiedAtMs", System.currentTimeMillis()),
                                isPinned = obj.optBoolean("isPinned", false),
                                isSensitive = obj.optBoolean("isSensitive", false)
                            )
                        )
                    }
                } catch (_: Throwable) {}
            } else {
                // Seed initial entry if user previously saved a Quick Copy snippet
                val legacyText = clipboardSnippetRecords[COMP_CLIPBOARD_SNIPPET_BASE_ID]?.snippetText.orEmpty()
                if (legacyText.isNotBlank()) {
                    clipboardHistoryRecords.add(
                        ClipboardHistoryEntry(
                            id = "clip_legacy_seed",
                            text = legacyText.take(ClipboardHistoryEntry.MAX_ENTRY_LENGTH),
                            copiedAtMs = System.currentTimeMillis(),
                            isPinned = true,
                            isSensitive = clipboardSnippetRecords[COMP_CLIPBOARD_SNIPPET_BASE_ID]?.maskPreview == true
                        )
                    )
                }
            }
        }

        // Load multi-instance Expandable Row / Hidden Folder configs
        expandableRowRecords.clear()
        val rawExpandableJson = prefs.getString(KEY_EXPANDABLE_ROW_INSTANCES_JSON, null)
        if (!rawExpandableJson.isNullOrBlank()) {
            try {
                val root = org.json.JSONObject(rawExpandableJson)
                val keys = root.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val obj = root.optJSONObject(key) ?: continue
                    val itemsArr = obj.optJSONArray("itemTileIds")
                    val items = mutableListOf<String>()
                    if (itemsArr != null) {
                        for (i in 0 until itemsArr.length()) {
                            val id = itemsArr.optString(i, "").trim()
                            if (id.isNotEmpty() && !isExpandableRowComplicationId(id) && id !in items) {
                                items.add(id)
                            }
                        }
                    }
                    val stylesMap = mutableMapOf<FolderSpanCategory, String>()
                    obj.optJSONObject("stylesBySpan")?.let { stylesObj ->
                        val sKeys = stylesObj.keys()
                        while (sKeys.hasNext()) {
                            val spanKey = sKeys.next()
                            val spanCat = FolderSpanCategory.fromId(spanKey) ?: continue
                            val styleVal = FolderCollapsedStyle.fromIdForSpan(stylesObj.optString(spanKey, ""), spanCat)
                            stylesMap[spanCat] = styleVal.id
                        }
                    }
                    expandableRowRecords[key] = ExpandableRowComplicationConfig(
                        label = obj.optString("label", ExpandableRowComplicationConfig.DEFAULT_LABEL)
                            .take(ExpandableRowComplicationConfig.MAX_LABEL_LENGTH),
                        itemTileIds = items.take(ExpandableRowComplicationConfig.MAX_ITEMS),
                        layoutMode = ExpandableRowLayoutMode.fromId(obj.optString("layoutMode", "")),
                        gridColumns = obj.optInt("gridColumns", ExpandableRowComplicationConfig.DEFAULT_GRID_COLUMNS)
                            .coerceIn(
                                ExpandableRowComplicationConfig.MIN_GRID_COLUMNS,
                                ExpandableRowComplicationConfig.MAX_GRID_COLUMNS
                            ),
                        autoCollapseOnClose = obj.optBoolean("autoCollapseOnClose", true),
                        headerIconId = ExpandableRowHeaderIcon.fromId(obj.optString("headerIconId", "")).id,
                        stylesBySpan = stylesMap,
                        showExpandChevron = obj.optBoolean("showExpandChevron", true),
                        showItemCountSubtitle = obj.optBoolean("showItemCountSubtitle", true)
                    )
                }
            } catch (_: Throwable) {}
        }
        if (!expandableRowRecords.containsKey(COMP_EXPANDABLE_ROW_BASE_ID)) {
            expandableRowRecords[COMP_EXPANDABLE_ROW_BASE_ID] = ExpandableRowComplicationConfig()
        }

        // Load multi-instance Randomizer / RNG configs
        randomizerRecords.clear()
        val rawRandomizerJson = prefs.getString(KEY_RANDOMIZER_INSTANCES_JSON, null)
        if (!rawRandomizerJson.isNullOrBlank()) {
            try {
                val root = org.json.JSONObject(rawRandomizerJson)
                val keys = root.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val obj = root.optJSONObject(key) ?: continue
                    randomizerRecords[key] = RandomizerComplicationConfig(
                        title = obj.optString("title", RandomizerComplicationConfig.DEFAULT_TITLE)
                            .take(RandomizerComplicationConfig.MAX_TITLE_LENGTH),
                        mode = RandomizerMode.fromId(obj.optString("mode", "")),
                        minValue = obj.optInt("minValue", RandomizerComplicationConfig.DEFAULT_MIN),
                        maxValue = obj.optInt("maxValue", RandomizerComplicationConfig.DEFAULT_MAX),
                        customItemsRaw = obj.optString("customItemsRaw", RandomizerComplicationConfig.DEFAULT_CUSTOM_ITEMS)
                            .take(RandomizerComplicationConfig.MAX_CUSTOM_RAW_LENGTH),
                        lastResult = obj.optString("lastResult", ""),
                        hapticsEnabled = obj.optBoolean("hapticFeedback", obj.optBoolean("hapticsEnabled", true)),
                        showTitle = obj.optBoolean("showTitle", true)
                    )
                }
            } catch (_: Throwable) {}
        }
        if (!randomizerRecords.containsKey(COMP_RANDOMIZER_BASE_ID)) {
            randomizerRecords[COMP_RANDOMIZER_BASE_ID] = RandomizerComplicationConfig()
        }

        // Load multi-instance Notification Radar configs
        notificationRadarRecords.clear()
        val rawRadarJson = prefs.getString(KEY_NOTIFICATION_RADAR_INSTANCES_JSON, null)
        if (!rawRadarJson.isNullOrBlank()) {
            try {
                val root = org.json.JSONObject(rawRadarJson)
                val keys = root.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val obj = root.optJSONObject(key) ?: continue
                    val pkgs = LinkedHashSet<String>()
                    obj.optJSONArray("filteredPackages")?.let { arr ->
                        for (i in 0 until arr.length()) {
                            val p = arr.optString(i, "").trim()
                            if (p.isNotEmpty()) pkgs.add(p)
                        }
                    }
                    notificationRadarRecords[key] = NotificationRadarComplicationConfig(
                        title = obj.optString("title", NotificationRadarComplicationConfig.DEFAULT_TITLE)
                            .take(NotificationRadarComplicationConfig.MAX_TITLE_LENGTH),
                        mode = NotificationRadarMode.fromId(obj.optString("mode", "")),
                        ignoreOngoingAndSilent = obj.optBoolean("ignoreOngoingAndSilent", true),
                        filterMode = NotificationRadarFilterMode.fromId(obj.optString("filterMode", "")),
                        filterPackages = pkgs.toList(),
                        tapAction = NotificationRadarTapAction.fromId(obj.optString("tapAction", ""))
                    )
                }
            } catch (_: Throwable) {}
        }
        if (!notificationRadarRecords.containsKey(COMP_NOTIFICATION_RADAR_BASE_ID)) {
            notificationRadarRecords[COMP_NOTIFICATION_RADAR_BASE_ID] = NotificationRadarComplicationConfig()
        }

        // Load persisted Daily Notification Counter with automatic midnight rollover
        synchronized(dailyNotifLock) {
            val today = currentLocalDateKey()
            val storedDate = prefs.getString(KEY_DAILY_NOTIF_DATE, "") ?: ""
            if (storedDate == today) {
                dailyNotificationDateKey = storedDate
                _dailyNotificationCount.value = prefs.getInt(KEY_DAILY_NOTIF_COUNT, 0).coerceAtLeast(0)
            } else {
                dailyNotificationDateKey = today
                _dailyNotificationCount.value = 0
                prefs.edit()
                    .putString(KEY_DAILY_NOTIF_DATE, today)
                    .putInt(KEY_DAILY_NOTIF_COUNT, 0)
                    .apply()
            }
        }

        // Load multi-instance Tilt Fluid Pill configs
        tiltFluidRecords.clear()
        val rawTiltJson = prefs.getString(KEY_TILT_FLUID_INSTANCES_JSON, null)
        if (!rawTiltJson.isNullOrBlank()) {
            try {
                val root = org.json.JSONObject(rawTiltJson)
                val keys = root.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val obj = root.optJSONObject(key) ?: continue
                    tiltFluidRecords[key] = TiltFluidComplicationConfig(
                        fillMode = TiltFluidFillMode.fromId(obj.optString("fillMode", "")),
                        customFillPercent = obj.optInt("customLevelPercent", TiltFluidComplicationConfig.DEFAULT_CUSTOM_FILL_PERCENT)
                            .coerceIn(TiltFluidComplicationConfig.MIN_CUSTOM_FILL_PERCENT, TiltFluidComplicationConfig.MAX_CUSTOM_FILL_PERCENT),
                        colorMode = TiltFluidColorMode.fromId(obj.optString("colorMode", "")),
                        solidColorArgb = obj.optInt("customColorArgb", TiltFluidComplicationConfig.DEFAULT_SOLID_COLOR_ARGB),
                        gradientTopArgb = obj.optInt("gradientTopArgb", TiltFluidComplicationConfig.DEFAULT_GRADIENT_TOP_ARGB),
                        gradientBottomArgb = obj.optInt("gradientBottomArgb", TiltFluidComplicationConfig.DEFAULT_GRADIENT_BOTTOM_ARGB),
                        sloshiness = obj.optDouble("sloshiness", TiltFluidComplicationConfig.DEFAULT_SLOSHINESS.toDouble())
                            .toFloat().coerceIn(0f, 1f),
                        particleSize = obj.optDouble("particleSize", TiltFluidComplicationConfig.DEFAULT_PARTICLE_SIZE.toDouble())
                            .toFloat().coerceIn(0f, 1f),
                        showLabel = obj.optBoolean("showOverlayLabel", true),
                        customLabel = obj.optString("customLabel", "").take(TiltFluidComplicationConfig.MAX_LABEL_LENGTH)
                    )
                }
            } catch (_: Throwable) {}
        }
        if (!tiltFluidRecords.containsKey(COMP_TILT_FLUID_BASE_ID)) {
            tiltFluidRecords[COMP_TILT_FLUID_BASE_ID] = TiltFluidComplicationConfig()
        }
    }

    private fun initLuxSensor(ctx: Context) {
        try {
            val sm = ctx.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
            sensorManager = sm
            val sensor = sm?.getDefaultSensor(Sensor.TYPE_LIGHT)
            lightSensor = sensor
            if (sensor != null) {
                luxSensorAvailable = true
                luxSensorName = sensor.name ?: "Ambient Light Sensor"
                luxSensorMaxRange = sensor.maximumRange.coerceAtLeast(100f)
                lightSensorListener = object : SensorEventListener {
                    override fun onSensorChanged(event: SensorEvent?) {
                        if (!shouldSampleFullTelemetry()) return
                        val value = event?.values?.firstOrNull() ?: return
                        if (!value.isNaN() && value >= 0f) {
                            currentLux = value
                            hasLuxReading = true
                            val currentSnap = _snapshot.value
                            _snapshot.value = currentSnap.copy(lux = buildLuxState(ctx))
                        }
                    }

                    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
                }
            } else {
                luxSensorAvailable = false
            }
        } catch (_: Throwable) {
            luxSensorAvailable = false
        }
    }

    private fun syncLuxSensorRegistration() {
        val sm = sensorManager ?: return
        val sensor = lightSensor ?: return
        val listener = lightSensorListener ?: return
        val wantsSensor = shouldSampleFullTelemetry()
        try {
            if (wantsSensor && !isLightSensorRegistered) {
                sm.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
                isLightSensorRegistered = true
            } else if (!wantsSensor && isLightSensorRegistered) {
                sm.unregisterListener(listener)
                isLightSensorRegistered = false
            }
        } catch (_: Throwable) {}
    }

    private fun startPolling() {
        if (pollingJob?.isActive == true) return
        pollingJob = scope.launch {
            while (isActive) {
                syncLuxSensorRegistration()
                if (shouldSampleFullTelemetry()) {
                    refreshTelemetryNow()
                    val intervalMs = when {
                        _activeMicroWindow.value != null -> 500L
                        localTimerRunning || localSwRunning ||
                            externalTimerTicker?.isRunning == true ||
                            externalStopwatchTicker?.isRunning == true -> 500L
                        else -> 1200L
                    }
                    delay(intervalMs)
                } else if (localTimerRunning) {
                    // Lightweight timer-only check so finished timer alerts still fire on time without sampling /proc or DownloadManager
                    val timer = buildTimerState()
                    val cur = _snapshot.value
                    if (cur.timer != timer) {
                        _snapshot.value = cur.copy(timer = timer)
                    }
                    delay(500L)
                } else {
                    // QS & App UI are idle/closed: avoid polling /proc/stat, DownloadManager, TrafficStats, or WifiManager
                    appContext?.let { MemoryTrimCoordinator.checkSoftThresholdThrottled(it, "ComplicationDataHub_idle") }
                    delay(3000L)
                }
            }
        }
    }

    fun refreshTelemetryNow() {
        val ctx = appContext ?: return
        try {
            val cpu = sampleCpuState()
            val ram = sampleRamState(ctx)
            val net = sampleNetworkSpeed()
            val timer = buildTimerState()
            val stopwatch = buildStopwatchState()
            val countdown = buildEventCountdownState()
            val countdownMap = buildAllCountdownStates(countdown)
            val timerMap = buildAllTimerStates(timer)
            val stopwatchMap = buildAllStopwatchStates(stopwatch)
            val tileGridMap = tileGridRecords.toMap()
            val compGridMap = compGridRecords.toMap()
            val notesMap = notesRecords.toMap()
            val checklistMap = checklistRecords.toMap()
            val appLauncherMap = appLauncherRecords.toMap()
            val habitCounterMap = habitCounterRecords.toMap()
            val goalProgressMap = goalProgressRecords.toMap()
            val photoMap = photoRecords.toMap()
            val textNameMap = textNameRecords.toMap()
            val clipboardSnippetMap = clipboardSnippetRecords.toMap()
            val clipboardHistorySnapshot = synchronized(clipboardHistoryLock) { clipboardHistoryRecords.toList() }
            val expandableRowMap = expandableRowRecords.toMap()
            val randomizerMap = randomizerRecords.toMap()
            val notificationRadarMap = notificationRadarRecords.toMap()
            val tiltFluidMap = tiltFluidRecords.toMap()
            ensureDailyNotificationDateCurrent(ctx)
            val signal = sampleSignalQuality(ctx)
            val downloads = sampleDownloadProgress(ctx, net.rxBytesPerSec)
            val lux = buildLuxState(ctx)

            _snapshot.value = ComplicationSnapshot(
                cpu = cpu,
                ram = ram,
                netSpeed = net,
                timer = timer,
                stopwatch = stopwatch,
                countdown = countdown,
                signal = signal,
                downloads = downloads,
                lux = lux,
                countdownInstances = countdownMap,
                timerInstances = timerMap,
                stopwatchInstances = stopwatchMap,
                tileGridConfigs = tileGridMap,
                complicationGridConfigs = compGridMap,
                notesConfigs = notesMap,
                checklistConfigs = checklistMap,
                appLauncherConfigs = appLauncherMap,
                habitCounterConfigs = habitCounterMap,
                goalProgressConfigs = goalProgressMap,
                photoConfigs = photoMap,
                textNameConfigs = textNameMap,
                clipboardSnippetConfigs = clipboardSnippetMap,
                clipboardHistory = clipboardHistorySnapshot,
                expandableRowConfigs = expandableRowMap,
                randomizerConfigs = randomizerMap,
                notificationRadarConfigs = notificationRadarMap,
                tiltFluidConfigs = tiltFluidMap,
                tickCount = _snapshot.value.tickCount + 1L
            )
        } catch (_: Throwable) {
        }
    }

    // =========================================================================
    // 1. Hardware Monitors (CPU & RAM) + Color-Coded Load Gradient
    // =========================================================================

    fun loadGradientColor(fraction: Float): Color {
        val f = fraction.coerceIn(0f, 1f)
        val green = Color(0xFF4CAF50)
        val amber = Color(0xFFFF9800)
        val red = Color(0xFFF44336)
        return if (f <= 0.5f) {
            val t = f / 0.5f
            androidx.compose.ui.graphics.lerp(green, amber, t)
        } else {
            val t = (f - 0.5f) / 0.5f
            androidx.compose.ui.graphics.lerp(amber, red, t)
        }
    }

    private fun sampleCpuState(): CpuMonitorState {
        val cores = Runtime.getRuntime().availableProcessors().coerceAtLeast(1)

        // Source A: /proc/stat delta (pre-Oreo or permissive kernels only)
        val procStatPct = if (!procStatUnavailable) readProcStatCpuPct() else null

        // Source B: cpufreq scaling_cur_freq / cpuinfo_max_freq across online cores (works on unrooted modern Android)
        val freqStats = if (!cpuFreqUnavailable) readCpuFreqUtilization(cores) else Triple(null, 0, 0)

        // Source C: /proc/loadavg (fallback only if both /proc/stat & cpufreq failed, and not blocked by SELinux)
        val loadAvgPct = if (!loadAvgUnavailable && procStatPct == null && freqStats.first == null) {
            readLoadAvgPct(cores)
        } else {
            null
        }

        // Source D: Process elapsed CPU time delta (always safe fallback)
        val processPct = if (procStatPct == null && freqStats.first == null && loadAvgPct == null) {
            readProcessCpuFallbackPct(cores)
        } else {
            0
        }

        val resolvedPct = when {
            procStatPct != null -> procStatPct
            freqStats.first != null -> freqStats.first!!
            loadAvgPct != null -> loadAvgPct
            else -> processPct
        }.coerceIn(0, 100)

        val sourceLabel = when {
            procStatPct != null -> "/proc/stat"
            freqStats.first != null -> "CPU Freq Scaling"
            loadAvgPct != null -> "Kernel LoadAvg"
            else -> "Process CPU"
        }

        return CpuMonitorState(
            loadPct = resolvedPct,
            progress = (resolvedPct / 100f).coerceIn(0f, 1f),
            coreCount = cores,
            avgFreqMhz = freqStats.second,
            maxFreqMhz = freqStats.third,
            sourceLabel = sourceLabel
        )
    }

    private fun readProcStatCpuPct(): Int? {
        if (procStatUnavailable) return null
        return runCatching {
            val file = File("/proc/stat")
            if (!file.canRead()) {
                procStatUnavailable = true
                return null
            }
            val line = file.bufferedReader().use { it.readLine() } ?: return null
            if (!line.startsWith("cpu ")) return null
            val parts = line.trim().split(Regex("\\s+")).drop(1).mapNotNull { it.toLongOrNull() }
            if (parts.size < 4) return null
            val idle = parts[3] + (parts.getOrNull(4) ?: 0L)
            val total = parts.sum()
            val prevT = prevProcTotal
            val prevI = prevProcIdle
            prevProcTotal = total
            prevProcIdle = idle
            if (prevT <= 0L) return null
            val totalDelta = (total - prevT).coerceAtLeast(1L)
            val idleDelta = (idle - prevI).coerceIn(0L, totalDelta)
            (((totalDelta - idleDelta).toDouble() / totalDelta.toDouble()) * 100.0).roundToInt().coerceIn(0, 100)
        }.getOrElse {
            procStatUnavailable = true
            null
        }
    }

    private fun readCpuFreqUtilization(cores: Int): Triple<Int?, Int, Int> {
        if (cpuFreqUnavailable) return Triple(null, 0, 0)
        return runCatching {
            var sumRatio = 0.0
            var sumCurKhz = 0L
            var sumMaxKhz = 0L
            var measuredCores = 0
            for (i in 0 until cores) {
                val baseDir = "/sys/devices/system/cpu/cpu$i/cpufreq"
                val curFile = File("$baseDir/scaling_cur_freq")
                val maxFile = File("$baseDir/cpuinfo_max_freq").takeIf { it.canRead() }
                    ?: File("$baseDir/scaling_max_freq")
                if (!curFile.canRead() || !maxFile.canRead()) continue
                val curKhz = curFile.readText().trim().toLongOrNull() ?: continue
                val maxKhz = maxFile.readText().trim().toLongOrNull() ?: continue
                if (maxKhz <= 0L) continue
                val ratio = (curKhz.toDouble() / maxKhz.toDouble()).coerceIn(0.0, 1.0)
                sumRatio += ratio
                sumCurKhz += curKhz
                sumMaxKhz += maxKhz
                measuredCores++
            }
            if (measuredCores > 0) {
                val avgPct = ((sumRatio / measuredCores) * 100.0).roundToInt().coerceIn(1, 100)
                val avgCurMhz = ((sumCurKhz / measuredCores) / 1000L).toInt()
                val avgMaxMhz = ((sumMaxKhz / measuredCores) / 1000L).toInt()
                Triple(avgPct, avgCurMhz, avgMaxMhz)
            } else {
                cpuFreqUnavailable = true
                Triple(null, 0, 0)
            }
        }.getOrElse {
            cpuFreqUnavailable = true
            Triple(null, 0, 0)
        }
    }

    private fun readLoadAvgPct(cores: Int): Int? {
        if (loadAvgUnavailable) return null
        return runCatching {
            val file = File("/proc/loadavg")
            if (!file.canRead()) {
                loadAvgUnavailable = true
                return null
            }
            val line = file.readText().trim()
            val oneMin = line.split(Regex("\\s+")).firstOrNull()?.toDoubleOrNull() ?: return null
            ((oneMin / cores.toDouble()) * 100.0).roundToInt().coerceIn(1, 100)
        }.getOrElse {
            loadAvgUnavailable = true
            null
        }
    }

    private fun readProcessCpuFallbackPct(cores: Int): Int {
        val nowWall = SystemClock.elapsedRealtime()
        val nowCpu = Process.getElapsedCpuTime()
        val prevWall = prevAppWallMs
        val prevCpu = prevAppCpuMs
        prevAppWallMs = nowWall
        prevAppCpuMs = nowCpu
        if (prevWall <= 0L || nowWall <= prevWall) return 12
        val wallDelta = (nowWall - prevWall).coerceAtLeast(1L)
        val cpuDelta = (nowCpu - prevCpu).coerceAtLeast(0L)
        return ((cpuDelta.toDouble() / (wallDelta.toDouble() * cores)) * 100.0).roundToInt().coerceIn(2, 100)
    }

    private fun sampleRamState(ctx: Context): RamMonitorState {
        return try {
            val am = ctx.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager ?: return RamMonitorState()
            val info = ActivityManager.MemoryInfo()
            am.getMemoryInfo(info)
            val total = info.totalMem.coerceAtLeast(1L)
            val avail = info.availMem.coerceIn(0L, total)
            val used = (total - avail).coerceAtLeast(0L)
            val fraction = (used.toDouble() / total.toDouble()).toFloat().coerceIn(0f, 1f)
            val pct = (fraction * 100f).roundToInt().coerceIn(0, 100)
            val bytesPerGb = 1024.0 * 1024.0 * 1024.0
            RamMonitorState(
                usagePct = pct,
                progress = fraction,
                usedGb = (used / bytesPerGb).toFloat(),
                totalGb = (total / bytesPerGb).toFloat(),
                availableGb = (avail / bytesPerGb).toFloat(),
                lowMemory = info.lowMemory
            )
        } catch (_: Throwable) {
            RamMonitorState()
        }
    }

    // =========================================================================
    // 2. Real Network Speed (TrafficStats)
    // =========================================================================

    private fun sampleNetworkSpeed(): NetworkSpeedState {
        val nowMs = SystemClock.elapsedRealtime()
        val rx = TrafficStats.getTotalRxBytes()
        val tx = TrafficStats.getTotalTxBytes()
        if (rx == TrafficStats.UNSUPPORTED.toLong() || tx == TrafficStats.UNSUPPORTED.toLong()) {
            return NetworkSpeedState(compactSubline = "N/A", detailedSubtitle = "Unsupported")
        }

        val prevTime = prevTrafficTimeMs
        val prevRx = prevRxBytes
        val prevTx = prevTxBytes
        prevTrafficTimeMs = nowMs
        prevRxBytes = rx
        prevTxBytes = tx

        if (prevTime <= 0L || nowMs <= prevTime || prevRx < 0L || prevTx < 0L) {
            return _snapshot.value.netSpeed
        }

        val dtMs = (nowMs - prevTime).coerceAtLeast(100L)
        val rxBps = (((rx - prevRx).coerceAtLeast(0L) * 1000.0) / dtMs).toLong()
        val txBps = (((tx - prevTx).coerceAtLeast(0L) * 1000.0) / dtMs).toLong()
        val totalBps = rxBps + txBps

        if (totalBps > observedPeakBps) {
            observedPeakBps = totalBps
        } else {
            observedPeakBps = maxOf(1_000_000L, (observedPeakBps * 0.985).toLong())
        }

        val peakRefBps = if (configuredScaleMbps > 0) {
            (configuredScaleMbps * 125_000L).coerceAtLeast(125_000L)
        } else {
            observedPeakBps.coerceAtLeast(1_000_000L)
        }

        val progress = if (totalBps <= 0L) {
            0f
        } else if (configuredScaleMbps > 0) {
            (totalBps.toFloat() / peakRefBps.toFloat()).coerceIn(0.03f, 1f)
        } else {
            val logVal = log10((totalBps / 1024.0) + 1.0)
            val logPeak = log10((peakRefBps / 1024.0) + 1.0).coerceAtLeast(1.0)
            (logVal / logPeak).toFloat().coerceIn(0.03f, 1f)
        }

        return NetworkSpeedState(
            rxBytesPerSec = rxBps,
            txBytesPerSec = txBps,
            totalBytesPerSec = totalBps,
            peakBytesPerSec = peakRefBps,
            configuredScaleMbps = configuredScaleMbps,
            compactSubline = formatCompactSpeed(totalBps),
            detailedSubtitle = "↓${formatCompactSpeed(rxBps)} ↑${formatCompactSpeed(txBps)}",
            progress = progress
        )
    }

    fun setNetworkScaleMbps(mbps: Int) {
        configuredScaleMbps = mbps.coerceAtLeast(0)
        appContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)?.edit()
            ?.putInt(KEY_NET_SCALE_MBPS, configuredScaleMbps)
            ?.apply()
        refreshTelemetryNow()
    }

    fun resetNetworkPeak() {
        observedPeakBps = 1_000_000L
        refreshTelemetryNow()
    }

    fun formatCompactSpeed(bytesPerSec: Long): String {
        val bps = bytesPerSec.coerceAtLeast(0L)
        return when {
            bps < 1024L -> "${bps}B/s"
            bps < 1024L * 1024L -> "${bps / 1024L}K/s"
            else -> String.format(Locale.US, "%.1fM/s", bps / (1024.0 * 1024.0))
        }
    }

    // =========================================================================
    // 3 & 4. Timer & Stopwatch + External Clock App Notification Catching
    // =========================================================================

    fun updateExternalClockTickers(
        timerTicker: ExternalClockTicker?,
        stopwatchTicker: ExternalClockTicker?
    ) {
        if (externalTimerTicker == timerTicker && externalStopwatchTicker == stopwatchTicker) return
        if (timerTicker != null) {
            val liveRemaining = resolveTickerMillis(timerTicker)
            if (externalTimerKey != timerTicker.key || liveRemaining > externalTimerMaxDurationMs) {
                externalTimerKey = timerTicker.key
                externalTimerMaxDurationMs = liveRemaining.coerceAtLeast(1_000L)
            }
        } else {
            externalTimerKey = null
            externalTimerMaxDurationMs = 0L
        }
        externalTimerTicker = timerTicker
        externalStopwatchTicker = stopwatchTicker
        if (shouldSampleFullTelemetry()) {
            refreshTelemetryNow()
        } else {
            val cur = _snapshot.value
            _snapshot.value = cur.copy(timer = buildTimerState(), stopwatch = buildStopwatchState())
        }
    }

    private fun resolveTickerMillis(ticker: ExternalClockTicker): Long {
        if (ticker.isRunning && ticker.baseWhenEpochMs > 0L) {
            val now = System.currentTimeMillis()
            return if (ticker.isCountDown) {
                (ticker.baseWhenEpochMs - now).coerceAtLeast(0L)
            } else {
                (now - ticker.baseWhenEpochMs).coerceAtLeast(0L)
            }
        }
        return (ticker.parsedDisplayMs ?: 0L).coerceAtLeast(0L)
    }

    private fun stopTimerAlert(context: Context? = appContext) {
        try {
            activeTimerRingtone?.stop()
        } catch (_: Throwable) {
        } finally {
            activeTimerRingtone = null
        }
        try {
            val vibrator = context?.getSystemService(Context.VIBRATOR_SERVICE) as? android.os.Vibrator
            vibrator?.cancel()
        } catch (_: Throwable) {
        }
    }

    private fun triggerTimerFinishedAlert() {
        try {
            val ctx = appContext ?: return
            stopTimerAlert(ctx)
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val ringtone = RingtoneManager.getRingtone(ctx, uri)
            activeTimerRingtone = ringtone
            ringtone?.play()
            val vibrator = ctx.getSystemService(Context.VIBRATOR_SERVICE) as? android.os.Vibrator
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(android.os.VibrationEffect.createWaveform(longArrayOf(0, 400, 200, 400), -1))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(longArrayOf(0, 400, 200, 400), -1)
            }
        } catch (_: Throwable) {
        }
    }

    private fun buildTimerState(): TimerComplicationState {
        val ext = externalTimerTicker
        if (ext != null) {
            val rawRem = if (ext.isFinished) 0L else resolveTickerMillis(ext)
            val extFinished = ext.isFinished || (ext.isCountDown && rawRem == 0L && (ext.isRunning || ext.dismissAction != null || ext.resetAction != null))
            val rem = if (extFinished) 0L else rawRem
            val maxDur = maxOf(externalTimerMaxDurationMs, rem, 1_000L)
            val progress = if (extFinished) 0f else (rem.toFloat() / maxDur.toFloat()).coerceIn(0f, 1f)
            val formatted = formatDurationCompact(rem)
            return TimerComplicationState(
                totalDurationMs = maxDur,
                remainingMs = rem,
                isRunning = ext.isRunning && !extFinished,
                isFinished = extFinished,
                isSyncedExternal = true,
                externalAppName = ext.appName,
                externalTitle = ext.title,
                progress = progress,
                compactSubline = formatted,
                detailedSubtitle = when {
                    extFinished -> "Finished"
                    ext.isRunning -> "${ext.appName} • $formatted"
                    else -> "Paused • $formatted"
                }
            )
        }

        val nowElapsed = SystemClock.elapsedRealtime()
        val rem = if (localTimerRunning) {
            val left = (localTimerEndElapsedMs - nowElapsed).coerceAtLeast(0L)
            if (left == 0L) {
                if (localTimerRunning && !localTimerFinishedAlerted) {
                    localTimerFinishedAlerted = true
                    triggerTimerFinishedAlert()
                }
                localTimerRunning = false
                localTimerRemainingMs = 0L
            }
            left
        } else {
            localTimerRemainingMs
        }
        val total = localTimerTotalMs.coerceAtLeast(1_000L)
        val isFinished = !localTimerRunning && rem == 0L
        val progress = (rem.toFloat() / total.toFloat()).coerceIn(0f, 1f)
        val formatted = formatDurationCompact(rem)
        return TimerComplicationState(
            totalDurationMs = total,
            remainingMs = rem,
            isRunning = localTimerRunning,
            isFinished = isFinished,
            isSyncedExternal = false,
            externalAppName = null,
            externalTitle = null,
            progress = progress,
            compactSubline = formatted,
            detailedSubtitle = when {
                localTimerRunning -> "Running • $formatted"
                isFinished -> "Finished"
                rem < total -> "Paused • $formatted"
                else -> "Ready • $formatted"
            }
        )
    }

    private fun buildStopwatchState(): StopwatchComplicationState {
        val ext = externalStopwatchTicker
        if (ext != null) {
            val elapsed = resolveTickerMillis(ext)
            val progress = ((elapsed % 60_000L).toFloat() / 60_000f).coerceIn(0f, 1f)
            val formatted = formatDurationCompact(elapsed)
            return StopwatchComplicationState(
                elapsedMs = elapsed,
                isRunning = ext.isRunning,
                isSyncedExternal = true,
                externalAppName = ext.appName,
                laps = localSwLaps,
                progress = progress,
                compactSubline = formatted,
                detailedSubtitle = if (ext.isRunning) "${ext.appName} • $formatted" else "Paused • $formatted"
            )
        }

        val elapsed = if (localSwRunning) {
            localSwAccumulatedMs + (SystemClock.elapsedRealtime() - localSwStartElapsedMs).coerceAtLeast(0L)
        } else {
            localSwAccumulatedMs
        }
        val progress = if (elapsed == 0L) 0f else ((elapsed % 60_000L).toFloat() / 60_000f).coerceIn(0.01f, 1f)
        val formatted = formatDurationCompact(elapsed)
        return StopwatchComplicationState(
            elapsedMs = elapsed,
            isRunning = localSwRunning,
            isSyncedExternal = false,
            externalAppName = null,
            laps = localSwLaps,
            progress = progress,
            compactSubline = formatted,
            detailedSubtitle = if (localSwRunning) "Running • $formatted" else if (elapsed > 0L) "Paused • $formatted" else "Ready"
        )
    }

    private fun buildLocalTimerRecordState(rec: LocalTimerRecord): TimerComplicationState {
        val rem = if (rec.isRunning) {
            val left = (rec.endElapsedMs - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
            if (left == 0L) {
                rec.isRunning = false
                rec.remainingMs = 0L
                if (!rec.finishedAlerted) {
                    rec.finishedAlerted = true
                    triggerTimerFinishedAlert()
                }
            }
            left
        } else {
            rec.remainingMs.coerceAtLeast(0L)
        }
        val finished = !rec.isRunning && rem == 0L
        val total = rec.totalMs.coerceAtLeast(1_000L)
        val frac = (rem.toFloat() / total.toFloat()).coerceIn(0f, 1f)
        val formatted = if (finished) "00:00" else formatDurationCompact(rem)
        val detail = when {
            finished -> "Time's up!"
            rec.isRunning -> "Running • $formatted"
            rem < total -> "Paused • $formatted"
            else -> "Ready • $formatted"
        }
        return TimerComplicationState(
            totalDurationMs = total,
            remainingMs = rem,
            isRunning = rec.isRunning,
            isFinished = finished,
            isSyncedExternal = false,
            externalAppName = null,
            externalTitle = null,
            progress = if (finished) 0f else frac,
            compactSubline = if (finished) "Done" else formatted,
            detailedSubtitle = detail
        )
    }

    private fun buildAllTimerStates(baseTimer: TimerComplicationState): Map<String, TimerComplicationState> {
        val out = LinkedHashMap<String, TimerComplicationState>(extraTimerRecords.size + 1)
        out[COMP_TIMER_BASE_ID] = baseTimer
        for ((id, rec) in extraTimerRecords) {
            out[id] = buildLocalTimerRecordState(rec)
        }
        return out
    }

    private fun buildLocalStopwatchRecordState(rec: LocalStopwatchRecord): StopwatchComplicationState {
        val elapsed = if (rec.isRunning) {
            rec.accumulatedMs + (SystemClock.elapsedRealtime() - rec.startElapsedMs).coerceAtLeast(0L)
        } else {
            rec.accumulatedMs
        }
        val progress = ((elapsed % 60_000L).toFloat() / 60_000f).coerceIn(0f, 1f)
        val formatted = formatDurationCompact(elapsed)
        return StopwatchComplicationState(
            elapsedMs = elapsed,
            isRunning = rec.isRunning,
            isSyncedExternal = false,
            externalAppName = null,
            laps = rec.laps,
            progress = progress,
            compactSubline = formatted,
            detailedSubtitle = if (rec.isRunning) "Running • $formatted" else if (elapsed > 0L) "Paused • $formatted" else "Ready"
        )
    }

    private fun buildAllStopwatchStates(baseSw: StopwatchComplicationState): Map<String, StopwatchComplicationState> {
        val out = LinkedHashMap<String, StopwatchComplicationState>(extraStopwatchRecords.size + 1)
        out[COMP_STOPWATCH_BASE_ID] = baseSw
        for ((id, rec) in extraStopwatchRecords) {
            out[id] = buildLocalStopwatchRecordState(rec)
        }
        return out
    }

    private fun persistBaseTimerState() {
        val prefs = appContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) ?: return
        val currentRemaining = if (localTimerRunning) {
            (localTimerEndElapsedMs - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
        } else {
            localTimerRemainingMs.coerceAtLeast(0L)
        }
        val stateObj = org.json.JSONObject().apply {
            put("totalMs", localTimerTotalMs.coerceIn(10_000L, 36_000_000L))
            put("remainingMs", currentRemaining.coerceIn(0L, localTimerTotalMs.coerceIn(10_000L, 36_000_000L)))
        }
        prefs.edit()
            .putLong(KEY_TIMER_DURATION_MS, configuredTimerDurationMs.coerceIn(10_000L, 36_000_000L))
            .putString(KEY_TIMER_BASE_STATE_JSON, stateObj.toString())
            .apply()
    }

    private fun persistExtraTimerRecords() {
        val prefs = appContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) ?: return
        val json = org.json.JSONObject()
        for ((id, rec) in extraTimerRecords) {
            val currentRemaining = if (rec.isRunning) {
                (rec.endElapsedMs - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
            } else {
                rec.remainingMs.coerceAtLeast(0L)
            }
            val safeTotal = rec.totalMs.coerceIn(10_000L, 36_000_000L)
            json.put(
                id,
                org.json.JSONObject().apply {
                    put("configuredDurationMs", rec.configuredDurationMs.coerceIn(10_000L, 36_000_000L))
                    put("totalMs", safeTotal)
                    put("remainingMs", currentRemaining.coerceIn(0L, safeTotal))
                }
            )
        }
        prefs.edit().putString(KEY_TIMER_INSTANCES_JSON, json.toString()).apply()
    }

    private fun serializeStopwatchStateJson(): org.json.JSONObject {
        val baseElapsed = if (localSwRunning) {
            localSwAccumulatedMs + (SystemClock.elapsedRealtime() - localSwStartElapsedMs).coerceAtLeast(0L)
        } else {
            localSwAccumulatedMs
        }.coerceAtLeast(0L)
        val baseLapsArr = org.json.JSONArray()
        localSwLaps.take(20).forEach { if (it > 0L) baseLapsArr.put(it) }
        val instancesObj = org.json.JSONObject()
        for ((id, rec) in extraStopwatchRecords) {
            val recElapsed = if (rec.isRunning) {
                rec.accumulatedMs + (SystemClock.elapsedRealtime() - rec.startElapsedMs).coerceAtLeast(0L)
            } else {
                rec.accumulatedMs
            }.coerceAtLeast(0L)
            val recLapsArr = org.json.JSONArray()
            rec.laps.take(20).forEach { if (it > 0L) recLapsArr.put(it) }
            instancesObj.put(
                id,
                org.json.JSONObject().apply {
                    put("accumulatedMs", recElapsed)
                    put("laps", recLapsArr)
                }
            )
        }
        return org.json.JSONObject().apply {
            put(
                "base",
                org.json.JSONObject().apply {
                    put("accumulatedMs", baseElapsed)
                    put("laps", baseLapsArr)
                }
            )
            put("instances", instancesObj)
        }
    }

    private fun persistStopwatchRecords() {
        val prefs = appContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) ?: return
        prefs.edit().putString(KEY_STOPWATCH_STATE_JSON, serializeStopwatchStateJson().toString()).apply()
    }

    fun isTimerFinished(instanceId: String = COMP_TIMER_BASE_ID): Boolean {
        if (instanceId != COMP_TIMER_BASE_ID) {
            val rec = extraTimerRecords[instanceId] ?: return false
            return !rec.isRunning && rec.remainingMs <= 0L
        }
        val ext = externalTimerTicker
        if (ext != null) {
            val rawRem = if (ext.isFinished) 0L else resolveTickerMillis(ext)
            return ext.isFinished || (ext.isCountDown && rawRem == 0L && (ext.isRunning || ext.dismissAction != null || ext.resetAction != null))
        }
        return _snapshot.value.timer.isFinished || (!localTimerRunning && localTimerRemainingMs <= 0L)
    }

    fun dismissFinishedTimer(context: Context, instanceId: String = COMP_TIMER_BASE_ID) {
        stopTimerAlert(context)
        if (instanceId != COMP_TIMER_BASE_ID) {
            val rec = extraTimerRecords.getOrPut(instanceId) { LocalTimerRecord() }
            rec.isRunning = false
            rec.finishedAlerted = false
            rec.totalMs = rec.configuredDurationMs
            rec.remainingMs = rec.configuredDurationMs
            persistExtraTimerRecords()
            refreshTelemetryNow()
            return
        }
        val ext = externalTimerTicker
        if (ext != null) {
            val action = ext.dismissAction ?: ext.resetAction ?: ext.toggleAction
            if (action != null) {
                try {
                    action.send()
                } catch (_: Throwable) {}
            }
            externalTimerTicker = null
            externalTimerKey = null
            externalTimerMaxDurationMs = 0L
        }
        localTimerRunning = false
        localTimerFinishedAlerted = false
        localTimerTotalMs = configuredTimerDurationMs
        localTimerRemainingMs = configuredTimerDurationMs
        persistBaseTimerState()
        refreshTelemetryNow()
    }

    fun addOneMinuteToTimer(context: Context, instanceId: String = COMP_TIMER_BASE_ID) {
        stopTimerAlert(context)
        if (instanceId != COMP_TIMER_BASE_ID) {
            val rec = extraTimerRecords.getOrPut(instanceId) { LocalTimerRecord() }
            rec.finishedAlerted = false
            if (rec.isRunning) {
                rec.endElapsedMs = maxOf(SystemClock.elapsedRealtime() + 1_000L, rec.endElapsedMs + 60_000L)
                rec.totalMs = maxOf(rec.totalMs, rec.endElapsedMs - SystemClock.elapsedRealtime())
            } else {
                val baseRem = if (rec.remainingMs <= 0L) 60_000L else rec.remainingMs + 60_000L
                rec.remainingMs = baseRem.coerceIn(10_000L, 36_000_000L)
                rec.totalMs = if (baseRem == 60_000L) 60_000L else maxOf(rec.totalMs, rec.remainingMs)
                rec.endElapsedMs = SystemClock.elapsedRealtime() + rec.remainingMs
                rec.isRunning = true
            }
            refreshTelemetryNow()
            return
        }
        val ext = externalTimerTicker
        if (ext != null) {
            if (ext.plusOneMinAction != null) {
                try {
                    ext.plusOneMinAction.send()
                    externalTimerMaxDurationMs = maxOf(externalTimerMaxDurationMs, 60_000L)
                    externalTimerTicker = ext.copy(
                        isFinished = false,
                        isRunning = true,
                        isCountDown = true,
                        baseWhenEpochMs = System.currentTimeMillis() + 60_000L
                    )
                    refreshTelemetryNow()
                    return
                } catch (_: Throwable) {}
            }
            val dismissPending = ext.dismissAction ?: ext.resetAction
            if (dismissPending != null) {
                try {
                    dismissPending.send()
                } catch (_: Throwable) {}
            }
            externalTimerTicker = null
            externalTimerKey = null
            externalTimerMaxDurationMs = 0L
        }

        localTimerFinishedAlerted = false
        if (localTimerRunning) {
            localTimerEndElapsedMs = maxOf(SystemClock.elapsedRealtime() + 1_000L, localTimerEndElapsedMs + 60_000L)
            localTimerTotalMs = maxOf(localTimerTotalMs, localTimerEndElapsedMs - SystemClock.elapsedRealtime())
        } else {
            val baseRem = if (localTimerRemainingMs <= 0L) 60_000L else localTimerRemainingMs + 60_000L
            localTimerRemainingMs = baseRem.coerceIn(10_000L, 36_000_000L)
            localTimerTotalMs = if (baseRem == 60_000L) 60_000L else maxOf(localTimerTotalMs, localTimerRemainingMs)
            localTimerEndElapsedMs = SystemClock.elapsedRealtime() + localTimerRemainingMs
            localTimerRunning = true
        }
        refreshTelemetryNow()
    }

    fun toggleTimer(context: Context, instanceId: String = COMP_TIMER_BASE_ID) {
        if (isTimerFinished(instanceId)) {
            dismissFinishedTimer(context, instanceId)
            return
        }
        if (instanceId != COMP_TIMER_BASE_ID) {
            val rec = extraTimerRecords.getOrPut(instanceId) { LocalTimerRecord() }
            if (rec.isRunning) {
                rec.remainingMs = (rec.endElapsedMs - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
                rec.isRunning = false
            } else {
                if (rec.remainingMs <= 0L) {
                    rec.remainingMs = rec.totalMs
                }
                rec.finishedAlerted = false
                rec.endElapsedMs = SystemClock.elapsedRealtime() + rec.remainingMs
                rec.isRunning = true
            }
            persistExtraTimerRecords()
            refreshTelemetryNow()
            return
        }
        val ext = externalTimerTicker
        if (ext != null) {
            if (ext.toggleAction != null) {
                try {
                    ext.toggleAction.send()
                    return
                } catch (_: Throwable) {}
            }
            if (ext.contentIntent != null) {
                try {
                    ext.contentIntent.send()
                    closeMicroWindow()
                    QuickPanelAccessibilityService.hideCustomPanel()
                    QuickSettingsOverlayService.instance?.hideOverlayPanelSmoothly()
                    return
                } catch (_: Throwable) {}
            }
        }
        if (localTimerRunning) {
            localTimerRemainingMs = (localTimerEndElapsedMs - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
            localTimerRunning = false
        } else {
            if (localTimerRemainingMs <= 0L) {
                localTimerRemainingMs = localTimerTotalMs
            }
            localTimerFinishedAlerted = false
            localTimerEndElapsedMs = SystemClock.elapsedRealtime() + localTimerRemainingMs
            localTimerRunning = true
        }
        persistBaseTimerState()
        refreshTelemetryNow()
    }

    fun resetTimer(instanceId: String = COMP_TIMER_BASE_ID) {
        stopTimerAlert()
        if (instanceId != COMP_TIMER_BASE_ID) {
            val rec = extraTimerRecords.getOrPut(instanceId) { LocalTimerRecord() }
            rec.isRunning = false
            rec.finishedAlerted = false
            rec.totalMs = rec.configuredDurationMs
            rec.remainingMs = rec.configuredDurationMs
            persistExtraTimerRecords()
            refreshTelemetryNow()
            return
        }
        val ext = externalTimerTicker
        if (ext?.resetAction != null) {
            try {
                ext.resetAction.send()
                return
            } catch (_: Throwable) {}
        }
        localTimerRunning = false
        localTimerFinishedAlerted = false
        localTimerTotalMs = configuredTimerDurationMs
        localTimerRemainingMs = configuredTimerDurationMs
        persistBaseTimerState()
        refreshTelemetryNow()
    }

    fun setTimerDuration(durationMs: Long, instanceId: String = COMP_TIMER_BASE_ID) {
        stopTimerAlert()
        val clamped = durationMs.coerceIn(10_000L, 36_000_000L)
        if (instanceId != COMP_TIMER_BASE_ID) {
            val rec = extraTimerRecords.getOrPut(instanceId) { LocalTimerRecord() }
            rec.configuredDurationMs = clamped
            rec.totalMs = clamped
            rec.remainingMs = clamped
            rec.isRunning = false
            rec.finishedAlerted = false
            persistExtraTimerRecords()
            refreshTelemetryNow()
            return
        }
        configuredTimerDurationMs = clamped
        localTimerTotalMs = clamped
        localTimerRemainingMs = clamped
        localTimerRunning = false
        localTimerFinishedAlerted = false
        persistBaseTimerState()
        refreshTelemetryNow()
    }

    fun adjustTimerSeconds(deltaSeconds: Int, instanceId: String = COMP_TIMER_BASE_ID) {
        if (instanceId != COMP_TIMER_BASE_ID) {
            val rec = extraTimerRecords.getOrPut(instanceId) { LocalTimerRecord() }
            val deltaMs = deltaSeconds * 1000L
            if (rec.isRunning) {
                rec.endElapsedMs = maxOf(SystemClock.elapsedRealtime() + 1000L, rec.endElapsedMs + deltaMs)
                rec.totalMs = maxOf(rec.totalMs, rec.endElapsedMs - SystemClock.elapsedRealtime())
            } else {
                rec.remainingMs = (rec.remainingMs + deltaMs).coerceIn(10_000L, 36_000_000L)
                rec.totalMs = maxOf(rec.totalMs, rec.remainingMs)
                if (deltaSeconds < 0 && rec.remainingMs < rec.totalMs) {
                    rec.totalMs = rec.remainingMs
                }
            }
            persistExtraTimerRecords()
            refreshTelemetryNow()
            return
        }
        val ext = externalTimerTicker
        if (ext != null && deltaSeconds == 60 && ext.plusOneMinAction != null) {
            try {
                ext.plusOneMinAction.send()
                return
            } catch (_: Throwable) {}
        }
        val deltaMs = deltaSeconds * 1000L
        if (localTimerRunning) {
            localTimerEndElapsedMs = maxOf(SystemClock.elapsedRealtime() + 1000L, localTimerEndElapsedMs + deltaMs)
            localTimerTotalMs = maxOf(localTimerTotalMs, localTimerEndElapsedMs - SystemClock.elapsedRealtime())
        } else {
            localTimerRemainingMs = (localTimerRemainingMs + deltaMs).coerceIn(10_000L, 36_000_000L)
            localTimerTotalMs = maxOf(localTimerTotalMs, localTimerRemainingMs)
            if (deltaSeconds < 0 && localTimerRemainingMs < localTimerTotalMs) {
                localTimerTotalMs = localTimerRemainingMs
            }
        }
        persistBaseTimerState()
        refreshTelemetryNow()
    }

    fun toggleStopwatch(instanceId: String = COMP_STOPWATCH_BASE_ID) {
        if (instanceId != COMP_STOPWATCH_BASE_ID) {
            val rec = extraStopwatchRecords.getOrPut(instanceId) { LocalStopwatchRecord() }
            if (rec.isRunning) {
                rec.accumulatedMs += (SystemClock.elapsedRealtime() - rec.startElapsedMs).coerceAtLeast(0L)
                rec.isRunning = false
            } else {
                rec.startElapsedMs = SystemClock.elapsedRealtime()
                rec.isRunning = true
            }
            persistStopwatchRecords()
            refreshTelemetryNow()
            return
        }
        val ext = externalStopwatchTicker
        if (ext != null) {
            if (ext.toggleAction != null) {
                try {
                    ext.toggleAction.send()
                    return
                } catch (_: Throwable) {}
            }
            if (ext.contentIntent != null) {
                try {
                    ext.contentIntent.send()
                    closeMicroWindow()
                    QuickPanelAccessibilityService.hideCustomPanel()
                    QuickSettingsOverlayService.instance?.hideOverlayPanelSmoothly()
                    return
                } catch (_: Throwable) {}
            }
        }
        if (localSwRunning) {
            localSwAccumulatedMs += (SystemClock.elapsedRealtime() - localSwStartElapsedMs).coerceAtLeast(0L)
            localSwRunning = false
        } else {
            localSwStartElapsedMs = SystemClock.elapsedRealtime()
            localSwRunning = true
        }
        persistStopwatchRecords()
        refreshTelemetryNow()
    }

    fun lapStopwatch(instanceId: String = COMP_STOPWATCH_BASE_ID) {
        if (instanceId != COMP_STOPWATCH_BASE_ID) {
            val rec = extraStopwatchRecords.getOrPut(instanceId) { LocalStopwatchRecord() }
            val current = if (rec.isRunning) {
                rec.accumulatedMs + (SystemClock.elapsedRealtime() - rec.startElapsedMs).coerceAtLeast(0L)
            } else {
                rec.accumulatedMs
            }
            if (current > 0L) {
                rec.laps = (listOf(current) + rec.laps).take(20)
                persistStopwatchRecords()
                refreshTelemetryNow()
            }
            return
        }
        val ext = externalStopwatchTicker
        if (ext?.lapAction != null) {
            try {
                ext.lapAction.send()
                return
            } catch (_: Throwable) {}
        }
        val current = if (localSwRunning) {
            localSwAccumulatedMs + (SystemClock.elapsedRealtime() - localSwStartElapsedMs).coerceAtLeast(0L)
        } else {
            localSwAccumulatedMs
        }
        if (current > 0L) {
            localSwLaps = (listOf(current) + localSwLaps).take(20)
            persistStopwatchRecords()
            refreshTelemetryNow()
        }
    }

    fun resetStopwatch(instanceId: String = COMP_STOPWATCH_BASE_ID) {
        if (instanceId != COMP_STOPWATCH_BASE_ID) {
            val rec = extraStopwatchRecords.getOrPut(instanceId) { LocalStopwatchRecord() }
            rec.isRunning = false
            rec.accumulatedMs = 0L
            rec.laps = emptyList()
            persistStopwatchRecords()
            refreshTelemetryNow()
            return
        }
        val ext = externalStopwatchTicker
        if (ext?.resetAction != null) {
            try {
                ext.resetAction.send()
                return
            } catch (_: Throwable) {}
        }
        localSwRunning = false
        localSwAccumulatedMs = 0L
        localSwLaps = emptyList()
        persistStopwatchRecords()
        refreshTelemetryNow()
    }

    fun openExternalClockApp(context: Context, isTimer: Boolean) {
        val ticker = if (isTimer) externalTimerTicker else externalStopwatchTicker
        if (ticker?.contentIntent != null) {
            try {
                ticker.contentIntent.send()
                closeMicroWindow()
                QuickPanelAccessibilityService.hideCustomPanel()
                QuickSettingsOverlayService.instance?.hideOverlayPanelSmoothly()
                return
            } catch (_: Throwable) {}
        }
        val intent = Intent(
            if (isTimer) "android.intent.action.SET_TIMER" else "android.intent.action.SHOW_ALARMS"
        ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
        try {
            context.startActivity(intent)
            closeMicroWindow()
            QuickPanelAccessibilityService.hideCustomPanel()
            QuickSettingsOverlayService.instance?.hideOverlayPanelSmoothly()
        } catch (_: Throwable) {
            val clockPkgs = listOf(
                "com.google.android.deskclock",
                "com.android.deskclock",
                "com.sec.android.app.clockpackage"
            )
            for (pkg in clockPkgs) {
                val launch = context.packageManager.getLaunchIntentForPackage(pkg)
                if (launch != null) {
                    launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(launch)
                    closeMicroWindow()
                    QuickPanelAccessibilityService.hideCustomPanel()
                    QuickSettingsOverlayService.instance?.hideOverlayPanelSmoothly()
                    return
                }
            }
        }
    }

    fun formatDurationCompact(ms: Long): String {
        val totalSec = (ms.coerceAtLeast(0L) / 1000L)
        val hours = totalSec / 3600L
        val mins = (totalSec % 3600L) / 60L
        val secs = totalSec % 60L
        return if (hours > 0L) {
            String.format(Locale.US, "%d:%02d", hours, mins)
        } else {
            String.format(Locale.US, "%02d:%02d", mins, secs)
        }
    }

    fun formatDurationPrecise(ms: Long, showTenths: Boolean = false): String {
        val clamped = ms.coerceAtLeast(0L)
        val totalSec = clamped / 1000L
        val hours = totalSec / 3600L
        val mins = (totalSec % 3600L) / 60L
        val secs = totalSec % 60L
        val tenths = (clamped % 1000L) / 100L
        return when {
            hours > 0L -> String.format(Locale.US, "%02d:%02d:%02d", hours, mins, secs)
            showTenths -> String.format(Locale.US, "%02d:%02d.%d", mins, secs, tenths)
            else -> String.format(Locale.US, "%02d:%02d", mins, secs)
        }
    }

    // =========================================================================
    // 5. Event Countdown
    // =========================================================================

    private fun buildCountdownStateFromRecord(record: CountdownRecord): EventCountdownState {
        if (record.targetEpochMs <= 0L) {
            return EventCountdownState(
                eventName = record.eventName.ifBlank { "Countdown" },
                targetEpochMs = 0L,
                startEpochMs = 0L,
                daysLeft = 0L,
                hoursLeft = 0L,
                minutesLeft = 0L,
                isPast = false,
                progress = 0f,
                compactSubline = "Tap to set",
                detailedSubtitle = "Tap to set date"
            )
        }
        val now = System.currentTimeMillis()
        val diff = record.targetEpochMs - now
        val isPast = diff <= 0L
        val absDiff = abs(diff)
        val days = diff.coerceAtLeast(0L) / 86_400_000L
        val hours = (diff.coerceAtLeast(0L) % 86_400_000L) / 3_600_000L
        val mins = (diff.coerceAtLeast(0L) % 3_600_000L) / 60_000L

        val totalSpan = (record.targetEpochMs - record.startEpochMs).coerceAtLeast(86_400_000L)
        val progress = if (isPast) {
            1f
        } else {
            (diff.toDouble() / totalSpan.toDouble()).toFloat().coerceIn(0.02f, 1f)
        }

        val compact = when {
            isPast && absDiff < 86_400_000L -> "Today"
            isPast -> "Done"
            days >= 1L -> "${days}d"
            hours >= 1L -> "${hours}h"
            else -> "${mins}m"
        }

        return EventCountdownState(
            eventName = record.eventName,
            targetEpochMs = record.targetEpochMs,
            startEpochMs = record.startEpochMs,
            daysLeft = days,
            hoursLeft = hours,
            minutesLeft = mins,
            isPast = isPast,
            progress = progress,
            compactSubline = compact,
            detailedSubtitle = "${record.eventName} • $compact"
        )
    }

    private fun buildEventCountdownState(): EventCountdownState {
        val baseRecord = countdownRecords[COMP_COUNTDOWN_BASE_ID] ?: CountdownRecord(
            eventName = eventName,
            targetEpochMs = eventTargetMs,
            startEpochMs = eventStartMs
        )
        return buildCountdownStateFromRecord(baseRecord)
    }

    private fun buildAllCountdownStates(baseState: EventCountdownState): Map<String, EventCountdownState> {
        val out = LinkedHashMap<String, EventCountdownState>(countdownRecords.size + 1)
        out[COMP_COUNTDOWN_BASE_ID] = baseState
        for ((id, rec) in countdownRecords) {
            if (id != COMP_COUNTDOWN_BASE_ID) {
                out[id] = buildCountdownStateFromRecord(rec)
            }
        }
        return out
    }

    private fun persistCountdownRecords() {
        val prefs = appContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) ?: return
        val json = org.json.JSONObject()
        for ((id, rec) in countdownRecords) {
            val obj = org.json.JSONObject()
            obj.put("name", rec.eventName)
            obj.put("targetMs", rec.targetEpochMs)
            obj.put("startMs", rec.startEpochMs)
            json.put(id, obj)
        }
        val editor = prefs.edit().putString(KEY_EVENT_INSTANCES_JSON, json.toString())
        countdownRecords[COMP_COUNTDOWN_BASE_ID]?.let { base ->
            editor.putString(KEY_EVENT_NAME, base.eventName)
            editor.putLong(KEY_EVENT_TARGET_MS, base.targetEpochMs)
            editor.putLong(KEY_EVENT_START_MS, base.startEpochMs)
        }
        editor.apply()
    }

    fun ensureCountdownInstanceInitialized(instanceId: String) {
        val key = instanceId.takeIf { it.isNotBlank() } ?: COMP_COUNTDOWN_BASE_ID
        if (countdownRecords.containsKey(key)) return
        val now = System.currentTimeMillis()
        val cal = Calendar.getInstance().apply {
            timeInMillis = now
            add(Calendar.DAY_OF_YEAR, 14)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val num = complicationInstanceNumber(key)
        val defaultName = if (num != null) "Day Counter ${num + 1}" else "Target Event"
        countdownRecords[key] = CountdownRecord(
            eventName = defaultName,
            targetEpochMs = cal.timeInMillis,
            startEpochMs = now
        )
        persistCountdownRecords()
        refreshTelemetryNow()
    }

    fun updateEventCountdown(
        name: String,
        targetEpochMs: Long,
        instanceId: String = COMP_COUNTDOWN_BASE_ID
    ) {
        val key = instanceId.takeIf { it.isNotBlank() } ?: COMP_COUNTDOWN_BASE_ID
        val num = complicationInstanceNumber(key)
        val fallbackName = if (num != null) "Day Counter ${num + 1}" else "Target Event"
        val cleanedName = name.trim().ifBlank { fallbackName }
        val now = System.currentTimeMillis()
        countdownRecords[key] = CountdownRecord(
            eventName = cleanedName,
            targetEpochMs = targetEpochMs,
            startEpochMs = now
        )
        if (key == COMP_COUNTDOWN_BASE_ID) {
            eventName = cleanedName
            eventTargetMs = targetEpochMs
            eventStartMs = now
        }
        persistCountdownRecords()
        refreshTelemetryNow()
    }

    fun adjustEventCountdownDays(instanceId: String = COMP_COUNTDOWN_BASE_ID, deltaDays: Int) {
        val key = instanceId.takeIf { it.isNotBlank() } ?: COMP_COUNTDOWN_BASE_ID
        val existing = countdownRecords[key] ?: CountdownRecord(
            eventName = eventName,
            targetEpochMs = eventTargetMs,
            startEpochMs = eventStartMs
        )
        val nextTarget = existing.targetEpochMs + deltaDays.toLong() * 86_400_000L
        countdownRecords[key] = existing.copy(targetEpochMs = nextTarget)
        if (key == COMP_COUNTDOWN_BASE_ID) {
            eventTargetMs = nextTarget
        }
        persistCountdownRecords()
        refreshTelemetryNow()
    }

    // =========================================================================
    // 5b. 4-Slot Tile Grid Complication (Multi-Instance)
    // =========================================================================

    private fun persistTileGridRecords() {
        val prefs = appContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) ?: return
        val json = org.json.JSONObject()
        for ((id, cfg) in tileGridRecords) {
            val obj = org.json.JSONObject()
            obj.put("activeSlotCount", cfg.normalizedSlotCount)
            val arr = org.json.JSONArray()
            cfg.normalizedSlots.forEach { slotId ->
                if (slotId != null) arr.put(slotId) else arr.put(org.json.JSONObject.NULL)
            }
            obj.put("slots", arr)
            obj.put("style", cfg.style.id)
            json.put(id, obj)
        }
        prefs.edit().putString(KEY_TILE_GRID_INSTANCES_JSON, json.toString()).apply()
    }

    fun getTileGridConfig(instanceId: String = COMP_TILE_GRID_BASE_ID): TileGridComplicationConfig {
        val key = instanceId.takeIf { it.isNotBlank() } ?: COMP_TILE_GRID_BASE_ID
        return tileGridRecords[key] ?: TileGridComplicationConfig()
    }

    fun ensureTileGridInstanceInitialized(instanceId: String) {
        val key = instanceId.takeIf { it.isNotBlank() } ?: COMP_TILE_GRID_BASE_ID
        if (tileGridRecords.containsKey(key)) return
        tileGridRecords[key] = TileGridComplicationConfig()
        persistTileGridRecords()
        refreshTelemetryNow()
    }

    fun setTileGridSlotCount(instanceId: String, count: Int) {
        val key = instanceId.takeIf { it.isNotBlank() } ?: COMP_TILE_GRID_BASE_ID
        val current = tileGridRecords[key] ?: TileGridComplicationConfig()
        tileGridRecords[key] = current.withSlotCount(count)
        persistTileGridRecords()
        refreshTelemetryNow()
    }

    fun setTileGridSlotTile(instanceId: String, slotIndex: Int, assignedTileId: String?) {
        val key = instanceId.takeIf { it.isNotBlank() } ?: COMP_TILE_GRID_BASE_ID
        val current = tileGridRecords[key] ?: TileGridComplicationConfig()
        tileGridRecords[key] = current.withSlotTile(slotIndex, assignedTileId)
        persistTileGridRecords()
        refreshTelemetryNow()
    }

    /**
     * Adds [assignedTileId] to the 4-slot grid complication identified by [instanceId]
     * (used by the edit-mode drag-and-hold 2s adding engine).
     *
     * - Returns `-1` if [assignedTileId] is blank or is itself a 4-slot grid complication.
     * - If [assignedTileId] is already assigned to an active slot, returns that existing index.
     * - Otherwise places it in the first empty active slot.
     * - If all active slots are full and `activeSlotCount < 4`, expands `activeSlotCount` by 1
     *   and assigns it to the new slot.
     * - If all 4 slots are already full, replaces the last slot (index 3).
     */
    fun addTileToTileGrid4Slot(instanceId: String, assignedTileId: String): Int {
        if (assignedTileId.isBlank() ||
            isTileGrid4SlotComplicationId(assignedTileId) ||
            isComplicationGridComplicationId(assignedTileId)
        ) return -1
        val key = instanceId.takeIf { it.isNotBlank() } ?: COMP_TILE_GRID_BASE_ID
        val current = tileGridRecords[key] ?: TileGridComplicationConfig()
        val activeCount = current.normalizedSlotCount
        val slots = current.normalizedSlots

        val existingIdx = (0 until activeCount).firstOrNull { slots[it] == assignedTileId }
        if (existingIdx != null) {
            return existingIdx
        }

        val firstEmptyActive = (0 until activeCount).firstOrNull { slots[it].isNullOrBlank() }
        val updatedConfig: TileGridComplicationConfig
        val targetSlot: Int
        if (firstEmptyActive != null) {
            targetSlot = firstEmptyActive
            updatedConfig = current.withSlotTile(targetSlot, assignedTileId)
        } else if (activeCount < TileGridComplicationConfig.MAX_SLOTS) {
            targetSlot = activeCount
            updatedConfig = current
                .withSlotCount(activeCount + 1)
                .withSlotTile(targetSlot, assignedTileId)
        } else {
            targetSlot = TileGridComplicationConfig.MAX_SLOTS - 1
            updatedConfig = current.withSlotTile(targetSlot, assignedTileId)
        }

        tileGridRecords[key] = updatedConfig
        persistTileGridRecords()
        refreshTelemetryNow()
        return targetSlot
    }

    fun setTileGridStyle(instanceId: String, style: TileGridComplicationStyle) {
        val key = instanceId.takeIf { it.isNotBlank() } ?: COMP_TILE_GRID_BASE_ID
        val current = tileGridRecords[key] ?: TileGridComplicationConfig()
        tileGridRecords[key] = current.withStyle(style)
        persistTileGridRecords()
        refreshTelemetryNow()
    }

    // =========================================================================
    // 5b-2. Complication Grid Container (Multi-Instance Nested Complications)
    // =========================================================================

    private fun persistComplicationGridRecords() {
        val prefs = appContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) ?: return
        val json = org.json.JSONObject()
        for ((id, cfg) in compGridRecords) {
            val obj = org.json.JSONObject()
            val slotsArr = org.json.JSONArray()
            cfg.normalizedSlots.forEach { slotId ->
                if (slotId != null) slotsArr.put(slotId) else slotsArr.put(org.json.JSONObject.NULL)
            }
            obj.put("slots", slotsArr)
            val enabledArr = org.json.JSONArray()
            cfg.normalizedSlotEnabled.forEach { isOn ->
                enabledArr.put(isOn)
            }
            obj.put("slotEnabled", enabledArr)
            obj.put("layoutMode", cfg.layoutMode.id)
            obj.put("spacingDp", cfg.normalizedSpacingDp)
            obj.put("showBackgroundCard", cfg.showBackgroundCard)
            obj.put("showListDividers", cfg.showListDividers)
            json.put(id, obj)
        }
        prefs.edit().putString(KEY_COMP_GRID_INSTANCES_JSON, json.toString()).apply()
    }

    fun getComplicationGridConfig(instanceId: String = COMP_GRID_BASE_ID): ComplicationGridConfig {
        val key = instanceId.takeIf { it.isNotBlank() } ?: COMP_GRID_BASE_ID
        return compGridRecords[key] ?: ComplicationGridConfig()
    }

    fun ensureComplicationGridInstanceInitialized(instanceId: String) {
        val key = instanceId.takeIf { it.isNotBlank() } ?: COMP_GRID_BASE_ID
        if (compGridRecords.containsKey(key)) return
        compGridRecords[key] = ComplicationGridConfig()
        persistComplicationGridRecords()
        refreshTelemetryNow()
    }

    fun setComplicationGridSlotComplication(
        instanceId: String,
        slotIndex: Int,
        complicationId: String?
    ): Boolean {
        if (complicationId != null && isComplicationGridComplicationId(complicationId)) {
            return false
        }
        val key = instanceId.takeIf { it.isNotBlank() } ?: COMP_GRID_BASE_ID
        val current = compGridRecords[key] ?: ComplicationGridConfig()
        val updated = current.withSlotComplication(slotIndex, complicationId)
        compGridRecords[key] = updated
        persistComplicationGridRecords()
        refreshTelemetryNow()
        return true
    }

    fun setComplicationGridSlotEnabled(
        instanceId: String,
        slotIndex: Int,
        enabled: Boolean
    ) {
        val key = instanceId.takeIf { it.isNotBlank() } ?: COMP_GRID_BASE_ID
        val current = compGridRecords[key] ?: ComplicationGridConfig()
        compGridRecords[key] = current.withSlotEnabled(slotIndex, enabled)
        persistComplicationGridRecords()
        refreshTelemetryNow()
    }

    /**
     * Adds a complication [complicationId] into the Complication Grid container [instanceId]
     * (used by the edit-mode 2-second drag-and-hold adding engine).
     *
     * - Strictly rejects blank IDs and any Complication Grid instance (prevents infinite nesting).
     * - If already assigned to a slot, ensures that slot is enabled and returns its index.
     * - Otherwise places it in the first empty enabled slot, then first empty slot (re-enabling it),
     *   or replaces the last slot if all 4 slots are full.
     */
    fun addComplicationToComplicationGrid(instanceId: String, complicationId: String): Int {
        val cleanId = complicationId.trim()
        if (cleanId.isBlank() || isComplicationGridComplicationId(cleanId)) return -1
        val key = instanceId.takeIf { it.isNotBlank() } ?: COMP_GRID_BASE_ID
        val current = compGridRecords[key] ?: ComplicationGridConfig()
        val slots = current.normalizedSlots
        val enabled = current.normalizedSlotEnabled

        val existingIdx = slots.indexOfFirst { it == cleanId }
        if (existingIdx >= 0) {
            if (!enabled[existingIdx]) {
                compGridRecords[key] = current.withSlotEnabled(existingIdx, true)
                persistComplicationGridRecords()
                refreshTelemetryNow()
            }
            return existingIdx
        }

        val firstEmptyEnabled = (0 until ComplicationGridConfig.MAX_SLOTS)
            .firstOrNull { enabled[it] && slots[it].isNullOrBlank() }
        val firstEmptyAny = (0 until ComplicationGridConfig.MAX_SLOTS)
            .firstOrNull { slots[it].isNullOrBlank() }
        val firstDisabled = (0 until ComplicationGridConfig.MAX_SLOTS)
            .firstOrNull { !enabled[it] }
        val targetSlot = firstEmptyEnabled
            ?: firstEmptyAny
            ?: firstDisabled
            ?: (ComplicationGridConfig.MAX_SLOTS - 1)

        compGridRecords[key] = current.withSlotComplication(targetSlot, cleanId)
        persistComplicationGridRecords()
        refreshTelemetryNow()
        return targetSlot
    }

    fun setComplicationGridLayoutMode(instanceId: String, mode: ComplicationGridLayoutMode) {
        val key = instanceId.takeIf { it.isNotBlank() } ?: COMP_GRID_BASE_ID
        val current = compGridRecords[key] ?: ComplicationGridConfig()
        compGridRecords[key] = current.withLayoutMode(mode)
        persistComplicationGridRecords()
        refreshTelemetryNow()
    }

    fun setComplicationGridSpacingDp(instanceId: String, spacingDp: Int) {
        val key = instanceId.takeIf { it.isNotBlank() } ?: COMP_GRID_BASE_ID
        val current = compGridRecords[key] ?: ComplicationGridConfig()
        compGridRecords[key] = current.withSpacingDp(spacingDp)
        persistComplicationGridRecords()
        refreshTelemetryNow()
    }

    fun setComplicationGridShowBackgroundCard(instanceId: String, showBackgroundCard: Boolean) {
        val key = instanceId.takeIf { it.isNotBlank() } ?: COMP_GRID_BASE_ID
        val current = compGridRecords[key] ?: ComplicationGridConfig()
        compGridRecords[key] = current.withShowBackgroundCard(showBackgroundCard)
        persistComplicationGridRecords()
        refreshTelemetryNow()
    }

    fun setComplicationGridShowListDividers(instanceId: String, showListDividers: Boolean) {
        val key = instanceId.takeIf { it.isNotBlank() } ?: COMP_GRID_BASE_ID
        val current = compGridRecords[key] ?: ComplicationGridConfig()
        compGridRecords[key] = current.withShowListDividers(showListDividers)
        persistComplicationGridRecords()
        refreshTelemetryNow()
    }

    // =========================================================================
    // 5c. Notes Complication (Multi-Instance)
    // =========================================================================

    private fun persistNotesRecords() {
        val prefs = appContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) ?: return
        val json = org.json.JSONObject()
        for ((id, cfg) in notesRecords) {
            val obj = org.json.JSONObject()
            obj.put("title", cfg.title)
            obj.put("body", cfg.body)
            obj.put("updatedAtMs", cfg.updatedAtMs)
            json.put(id, obj)
        }
        prefs.edit().putString(KEY_NOTES_INSTANCES_JSON, json.toString()).apply()
    }

    fun getNotesConfig(instanceId: String = COMP_NOTES_BASE_ID): NotesComplicationConfig {
        val key = instanceId.takeIf { it.isNotBlank() } ?: COMP_NOTES_BASE_ID
        return notesRecords[key] ?: NotesComplicationConfig()
    }

    fun ensureNotesInstanceInitialized(instanceId: String) {
        val key = instanceId.takeIf { it.isNotBlank() } ?: COMP_NOTES_BASE_ID
        if (notesRecords.containsKey(key)) return
        val instNum = complicationInstanceNumber(key)
        val defaultTitle = if (instNum != null) "Note #$instNum" else "Quick Note"
        notesRecords[key] = NotesComplicationConfig(title = defaultTitle)
        persistNotesRecords()
        refreshTelemetryNow()
    }

    fun updateNote(instanceId: String, title: String, body: String) {
        val key = instanceId.takeIf { it.isNotBlank() } ?: COMP_NOTES_BASE_ID
        val instNum = complicationInstanceNumber(key)
        val fallbackTitle = if (instNum != null) "Note #$instNum" else "Quick Note"
        notesRecords[key] = NotesComplicationConfig(
            title = title.trim().ifBlank { fallbackTitle },
            body = body,
            updatedAtMs = System.currentTimeMillis()
        )
        persistNotesRecords()
        refreshTelemetryNow()
    }

    fun clearNoteBody(instanceId: String) {
        val key = instanceId.takeIf { it.isNotBlank() } ?: COMP_NOTES_BASE_ID
        val current = notesRecords[key] ?: return
        notesRecords[key] = current.copy(body = "", updatedAtMs = System.currentTimeMillis())
        persistNotesRecords()
        refreshTelemetryNow()
    }

    // =========================================================================
    // 5d. Checklist / Daily Tasks Complication (Multi-Instance)
    // =========================================================================

    private fun persistChecklistRecords() {
        val prefs = appContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) ?: return
        val json = org.json.JSONObject()
        for ((id, cfg) in checklistRecords) {
            val obj = org.json.JSONObject()
            obj.put("title", cfg.title)
            val arr = org.json.JSONArray()
            cfg.items.forEach { item ->
                val itemObj = org.json.JSONObject()
                itemObj.put("id", item.id)
                itemObj.put("text", item.text)
                itemObj.put("isChecked", item.isChecked)
                arr.put(itemObj)
            }
            obj.put("items", arr)
            json.put(id, obj)
        }
        prefs.edit().putString(KEY_CHECKLIST_INSTANCES_JSON, json.toString()).apply()
    }

    fun getChecklistConfig(instanceId: String = COMP_CHECKLIST_BASE_ID): ChecklistComplicationConfig {
        val key = instanceId.takeIf { it.isNotBlank() } ?: COMP_CHECKLIST_BASE_ID
        return checklistRecords[key] ?: ChecklistComplicationConfig()
    }

    fun ensureChecklistInstanceInitialized(instanceId: String) {
        val key = instanceId.takeIf { it.isNotBlank() } ?: COMP_CHECKLIST_BASE_ID
        if (checklistRecords.containsKey(key)) return
        val instNum = complicationInstanceNumber(key)
        val defaultTitle = if (instNum != null) "Tasks #$instNum" else "Daily Tasks"
        checklistRecords[key] = ChecklistComplicationConfig(title = defaultTitle)
        persistChecklistRecords()
        refreshTelemetryNow()
    }

    fun updateChecklistTitle(instanceId: String, title: String) {
        val key = instanceId.takeIf { it.isNotBlank() } ?: COMP_CHECKLIST_BASE_ID
        val current = checklistRecords[key] ?: ChecklistComplicationConfig()
        val instNum = complicationInstanceNumber(key)
        val fallbackTitle = if (instNum != null) "Tasks #$instNum" else "Daily Tasks"
        checklistRecords[key] = current.copy(title = title.trim().ifBlank { fallbackTitle })
        persistChecklistRecords()
        refreshTelemetryNow()
    }

    fun addChecklistItem(instanceId: String, text: String) {
        val cleaned = text.trim()
        if (cleaned.isEmpty()) return
        val key = instanceId.takeIf { it.isNotBlank() } ?: COMP_CHECKLIST_BASE_ID
        val current = checklistRecords[key] ?: ChecklistComplicationConfig()
        val newItem = ChecklistItem(
            id = "task_${System.currentTimeMillis()}_${current.items.size}",
            text = cleaned,
            isChecked = false
        )
        checklistRecords[key] = current.copy(items = current.items + newItem)
        persistChecklistRecords()
        refreshTelemetryNow()
    }

    fun toggleChecklistItem(instanceId: String, itemId: String) {
        val key = instanceId.takeIf { it.isNotBlank() } ?: COMP_CHECKLIST_BASE_ID
        val current = checklistRecords[key] ?: return
        val updated = current.items.map { item ->
            if (item.id == itemId) item.copy(isChecked = !item.isChecked) else item
        }
        checklistRecords[key] = current.copy(items = updated)
        persistChecklistRecords()
        refreshTelemetryNow()
    }

    fun removeChecklistItem(instanceId: String, itemId: String) {
        val key = instanceId.takeIf { it.isNotBlank() } ?: COMP_CHECKLIST_BASE_ID
        val current = checklistRecords[key] ?: return
        checklistRecords[key] = current.copy(items = current.items.filterNot { it.id == itemId })
        persistChecklistRecords()
        refreshTelemetryNow()
    }

    fun clearCompletedChecklistItems(instanceId: String) {
        val key = instanceId.takeIf { it.isNotBlank() } ?: COMP_CHECKLIST_BASE_ID
        val current = checklistRecords[key] ?: return
        checklistRecords[key] = current.copy(items = current.items.filterNot { it.isChecked })
        persistChecklistRecords()
        refreshTelemetryNow()
    }

    fun uncheckAllChecklistItems(instanceId: String) {
        val key = instanceId.takeIf { it.isNotBlank() } ?: COMP_CHECKLIST_BASE_ID
        val current = checklistRecords[key] ?: return
        checklistRecords[key] = current.copy(items = current.items.map { it.copy(isChecked = false) })
        persistChecklistRecords()
        refreshTelemetryNow()
    }

    // =========================================================================
    // 5e. App Launcher Complication (Multi-Instance)
    // =========================================================================

    private fun persistAppLauncherRecords() {
        val prefs = appContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) ?: return
        val json = org.json.JSONObject()
        for ((id, cfg) in appLauncherRecords) {
            val obj = org.json.JSONObject()
            obj.put("title", cfg.title)
            val arr = org.json.JSONArray()
            cfg.normalizedApps.forEach { app ->
                val appObj = org.json.JSONObject()
                appObj.put("packageName", app.packageName)
                appObj.put("label", app.label)
                if (!app.activityClassName.isNullOrBlank()) {
                    appObj.put("activityClassName", app.activityClassName)
                }
                arr.put(appObj)
            }
            obj.put("apps", arr)
            obj.put("style", cfg.style.id)
            json.put(id, obj)
        }
        prefs.edit().putString(KEY_APP_LAUNCHER_INSTANCES_JSON, json.toString()).apply()
    }

    fun getAppLauncherConfig(instanceId: String = COMP_APP_LAUNCHER_BASE_ID): AppLauncherComplicationConfig {
        val key = instanceId.takeIf { it.isNotBlank() } ?: COMP_APP_LAUNCHER_BASE_ID
        return appLauncherRecords[key] ?: AppLauncherComplicationConfig()
    }

    fun ensureAppLauncherInstanceInitialized(instanceId: String) {
        val key = instanceId.takeIf { it.isNotBlank() } ?: COMP_APP_LAUNCHER_BASE_ID
        if (appLauncherRecords.containsKey(key)) return
        val instNum = complicationInstanceNumber(key)
        val defaultTitle = if (instNum != null) "Apps #$instNum" else "App Launcher"
        appLauncherRecords[key] = AppLauncherComplicationConfig(title = defaultTitle)
        persistAppLauncherRecords()
        refreshTelemetryNow()
    }

    fun updateAppLauncherTitle(instanceId: String, title: String) {
        val key = instanceId.takeIf { it.isNotBlank() } ?: COMP_APP_LAUNCHER_BASE_ID
        val current = appLauncherRecords[key] ?: AppLauncherComplicationConfig()
        val instNum = complicationInstanceNumber(key)
        val fallbackTitle = if (instNum != null) "Apps #$instNum" else "App Launcher"
        appLauncherRecords[key] = current.copy(title = title.trim().ifBlank { fallbackTitle })
        persistAppLauncherRecords()
        refreshTelemetryNow()
    }

    fun setAppLauncherApps(instanceId: String, apps: List<AppLauncherShortcut>) {
        val key = instanceId.takeIf { it.isNotBlank() } ?: COMP_APP_LAUNCHER_BASE_ID
        val current = appLauncherRecords[key] ?: AppLauncherComplicationConfig()
        val cleaned = apps.distinctBy { it.packageName }.take(AppLauncherComplicationConfig.MAX_APPS)
        appLauncherRecords[key] = current.copy(apps = cleaned)
        persistAppLauncherRecords()
        refreshTelemetryNow()
    }

    fun addAppLauncherShortcut(instanceId: String, shortcut: AppLauncherShortcut) {
        val key = instanceId.takeIf { it.isNotBlank() } ?: COMP_APP_LAUNCHER_BASE_ID
        val current = appLauncherRecords[key] ?: AppLauncherComplicationConfig()
        if (current.apps.any { it.packageName == shortcut.packageName }) return
        if (current.apps.size >= AppLauncherComplicationConfig.MAX_APPS) return
        appLauncherRecords[key] = current.copy(apps = current.apps + shortcut)
        persistAppLauncherRecords()
        refreshTelemetryNow()
    }

    fun removeAppLauncherShortcut(instanceId: String, packageName: String) {
        val key = instanceId.takeIf { it.isNotBlank() } ?: COMP_APP_LAUNCHER_BASE_ID
        val current = appLauncherRecords[key] ?: return
        appLauncherRecords[key] = current.copy(apps = current.apps.filterNot { it.packageName == packageName })
        persistAppLauncherRecords()
        refreshTelemetryNow()
    }

    fun setAppLauncherStyle(instanceId: String, style: TileGridComplicationStyle) {
        val key = instanceId.takeIf { it.isNotBlank() } ?: COMP_APP_LAUNCHER_BASE_ID
        val current = appLauncherRecords[key] ?: AppLauncherComplicationConfig()
        appLauncherRecords[key] = current.withStyle(style)
        persistAppLauncherRecords()
        refreshTelemetryNow()
    }

    fun launchAppShortcut(context: Context, shortcut: AppLauncherShortcut, collapsePanel: Boolean = true): Boolean {
        return try {
            val pm = context.packageManager
            val intent = if (!shortcut.activityClassName.isNullOrBlank()) {
                Intent(Intent.ACTION_MAIN).apply {
                    addCategory(Intent.CATEGORY_LAUNCHER)
                    setClassName(shortcut.packageName, shortcut.activityClassName)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
                }
            } else {
                pm.getLaunchIntentForPackage(shortcut.packageName)?.apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
                }
            }
            if (intent != null) {
                context.startActivity(intent)
                if (collapsePanel) {
                    QuickPanelAccessibilityService.hideCustomPanel()
                    QuickSettingsOverlayService.instance?.hideOverlayPanelSmoothly()
                }
                true
            } else {
                false
            }
        } catch (_: Throwable) {
            false
        }
    }

    // =========================================================================
    // 5f. Repetition Counter / Habit Tracker Complication (Multi-Instance)
    // =========================================================================

    private fun persistHabitCounterRecords() {
        val prefs = appContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) ?: return
        val json = org.json.JSONObject()
        for ((id, cfg) in habitCounterRecords) {
            val obj = org.json.JSONObject()
            obj.put("title", cfg.title)
            obj.put("count", cfg.safeCount)
            obj.put("step", cfg.safeStep)
            obj.put("unit", cfg.unit)
            json.put(id, obj)
        }
        prefs.edit().putString(KEY_HABIT_COUNTER_INSTANCES_JSON, json.toString()).apply()
    }

    fun getHabitCounterConfig(instanceId: String = COMP_HABIT_COUNTER_BASE_ID): HabitCounterComplicationConfig {
        val key = instanceId.takeIf { it.isNotBlank() } ?: COMP_HABIT_COUNTER_BASE_ID
        return habitCounterRecords[key] ?: HabitCounterComplicationConfig()
    }

    fun ensureHabitCounterInstanceInitialized(instanceId: String) {
        val key = instanceId.takeIf { it.isNotBlank() } ?: COMP_HABIT_COUNTER_BASE_ID
        if (habitCounterRecords.containsKey(key)) return
        val instNum = complicationInstanceNumber(key)
        val defaultTitle = if (instNum != null) "Habit #$instNum" else "Habit Counter"
        habitCounterRecords[key] = HabitCounterComplicationConfig(title = defaultTitle)
        persistHabitCounterRecords()
        refreshTelemetryNow()
    }

    fun updateHabitCounterConfig(instanceId: String, title: String, step: Int, unit: String) {
        val key = instanceId.takeIf { it.isNotBlank() } ?: COMP_HABIT_COUNTER_BASE_ID
        val current = habitCounterRecords[key] ?: HabitCounterComplicationConfig()
        val instNum = complicationInstanceNumber(key)
        val fallbackTitle = if (instNum != null) "Habit #$instNum" else "Habit Counter"
        habitCounterRecords[key] = current.copy(
            title = title.trim().ifBlank { fallbackTitle },
            step = step.coerceIn(1, 1000),
            unit = unit.trim()
        )
        persistHabitCounterRecords()
        refreshTelemetryNow()
    }

    fun incrementHabitCounter(instanceId: String, delta: Int? = null) {
        val key = instanceId.takeIf { it.isNotBlank() } ?: COMP_HABIT_COUNTER_BASE_ID
        val current = habitCounterRecords[key] ?: HabitCounterComplicationConfig()
        val amount = delta ?: current.safeStep
        habitCounterRecords[key] = current.copy(count = (current.safeCount + amount).coerceAtLeast(0))
        persistHabitCounterRecords()
        refreshTelemetryNow()
    }

    fun decrementHabitCounter(instanceId: String) {
        val key = instanceId.takeIf { it.isNotBlank() } ?: COMP_HABIT_COUNTER_BASE_ID
        val current = habitCounterRecords[key] ?: HabitCounterComplicationConfig()
        habitCounterRecords[key] = current.copy(count = (current.safeCount - current.safeStep).coerceAtLeast(0))
        persistHabitCounterRecords()
        refreshTelemetryNow()
    }

    fun resetHabitCounter(instanceId: String) {
        val key = instanceId.takeIf { it.isNotBlank() } ?: COMP_HABIT_COUNTER_BASE_ID
        val current = habitCounterRecords[key] ?: HabitCounterComplicationConfig()
        habitCounterRecords[key] = current.copy(count = 0)
        persistHabitCounterRecords()
        refreshTelemetryNow()
    }

    // =========================================================================
    // 5g. Progress Bar / Goal Complication (Multi-Instance)
    // =========================================================================

    private fun persistGoalProgressRecords() {
        val prefs = appContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) ?: return
        val json = org.json.JSONObject()
        for ((id, cfg) in goalProgressRecords) {
            val obj = org.json.JSONObject()
            obj.put("title", cfg.title)
            obj.put("current", cfg.safeCurrent)
            obj.put("target", cfg.safeTarget)
            obj.put("step", cfg.safeStep)
            obj.put("unit", cfg.unit)
            json.put(id, obj)
        }
        prefs.edit().putString(KEY_GOAL_PROGRESS_INSTANCES_JSON, json.toString()).apply()
    }

    fun getGoalProgressConfig(instanceId: String = COMP_GOAL_PROGRESS_BASE_ID): GoalProgressComplicationConfig {
        val key = instanceId.takeIf { it.isNotBlank() } ?: COMP_GOAL_PROGRESS_BASE_ID
        return goalProgressRecords[key] ?: GoalProgressComplicationConfig()
    }

    fun ensureGoalProgressInstanceInitialized(instanceId: String) {
        val key = instanceId.takeIf { it.isNotBlank() } ?: COMP_GOAL_PROGRESS_BASE_ID
        if (goalProgressRecords.containsKey(key)) return
        val instNum = complicationInstanceNumber(key)
        val defaultTitle = if (instNum != null) "Goal #$instNum" else "Daily Goal"
        goalProgressRecords[key] = GoalProgressComplicationConfig(title = defaultTitle)
        persistGoalProgressRecords()
        refreshTelemetryNow()
    }

    fun updateGoalProgressConfig(
        instanceId: String,
        title: String,
        target: Int,
        step: Int,
        unit: String,
        currentOverride: Int? = null
    ) {
        val key = instanceId.takeIf { it.isNotBlank() } ?: COMP_GOAL_PROGRESS_BASE_ID
        val current = goalProgressRecords[key] ?: GoalProgressComplicationConfig()
        val instNum = complicationInstanceNumber(key)
        val fallbackTitle = if (instNum != null) "Goal #$instNum" else "Daily Goal"
        val safeTarget = target.coerceAtLeast(1)
        val nextCurrent = (currentOverride ?: current.safeCurrent).coerceAtLeast(0)
        goalProgressRecords[key] = current.copy(
            title = title.trim().ifBlank { fallbackTitle },
            current = nextCurrent,
            target = safeTarget,
            step = step.coerceIn(1, 10000),
            unit = unit.trim()
        )
        persistGoalProgressRecords()
        refreshTelemetryNow()
    }

    fun adjustGoalProgress(instanceId: String, delta: Int) {
        val key = instanceId.takeIf { it.isNotBlank() } ?: COMP_GOAL_PROGRESS_BASE_ID
        val current = goalProgressRecords[key] ?: GoalProgressComplicationConfig()
        goalProgressRecords[key] = current.copy(current = (current.safeCurrent + delta).coerceAtLeast(0))
        persistGoalProgressRecords()
        refreshTelemetryNow()
    }

    fun incrementGoalProgress(instanceId: String) {
        val key = instanceId.takeIf { it.isNotBlank() } ?: COMP_GOAL_PROGRESS_BASE_ID
        val current = goalProgressRecords[key] ?: GoalProgressComplicationConfig()
        adjustGoalProgress(key, current.safeStep)
    }

    fun decrementGoalProgress(instanceId: String) {
        val key = instanceId.takeIf { it.isNotBlank() } ?: COMP_GOAL_PROGRESS_BASE_ID
        val current = goalProgressRecords[key] ?: GoalProgressComplicationConfig()
        adjustGoalProgress(key, -current.safeStep)
    }

    fun resetGoalProgress(instanceId: String) {
        val key = instanceId.takeIf { it.isNotBlank() } ?: COMP_GOAL_PROGRESS_BASE_ID
        val current = goalProgressRecords[key] ?: GoalProgressComplicationConfig()
        goalProgressRecords[key] = current.copy(current = 0)
        persistGoalProgressRecords()
        refreshTelemetryNow()
    }

    // -------------------------------------------------------------------------
    // Image / Photo Multi-Complication (per-instance internal storage)
    // -------------------------------------------------------------------------

    private fun persistPhotoRecords() {
        val ctx = appContext ?: return
        val prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val json = org.json.JSONObject()
        for ((id, cfg) in photoRecords) {
            val obj = org.json.JSONObject()
            if (!cfg.imagePath.isNullOrBlank()) obj.put("imagePath", cfg.imagePath)
            obj.put("scaleType", cfg.scaleType.id)
            obj.put("shape", cfg.shape.id)
            obj.put("tintOverlayAlpha", cfg.safeTintAlpha.toDouble())
            obj.put("showBorderOverlay", cfg.showBorderOverlay)
            obj.put("imageVersion", cfg.imageVersion)
            json.put(id, obj)
        }
        prefs.edit().putString(KEY_PHOTO_INSTANCES_JSON, json.toString()).apply()
    }

    fun getPhotoConfig(instanceId: String = COMP_PHOTO_BASE_ID): PhotoComplicationConfig {
        val key = instanceId.takeIf { it.isNotBlank() } ?: COMP_PHOTO_BASE_ID
        return photoRecords[key] ?: PhotoComplicationConfig()
    }

    fun ensurePhotoInstanceInitialized(instanceId: String) {
        val key = instanceId.takeIf { it.isNotBlank() } ?: return
        if (photoRecords.containsKey(key)) return
        photoRecords[key] = PhotoComplicationConfig()
        persistPhotoRecords()
        refreshTelemetryNow()
    }

    fun setPhotoComplicationImage(instanceId: String, localFilePath: String?) {
        val key = instanceId.takeIf { it.isNotBlank() } ?: COMP_PHOTO_BASE_ID
        val current = photoRecords[key] ?: PhotoComplicationConfig()
        val oldPath = current.imagePath
        val cleanPath = localFilePath?.takeIf { it.isNotBlank() }
        if (!oldPath.isNullOrBlank() && oldPath != cleanPath && !isManagedPhotoPathReferencedElsewhere(oldPath, key)) {
            DecorativeComplicationStorage.deleteInternalFileIfManaged(appContext, oldPath)
        }
        photoRecords[key] = current.copy(
            imagePath = cleanPath,
            imageVersion = System.currentTimeMillis()
        )
        persistPhotoRecords()
        refreshTelemetryNow()
    }

    fun clearPhotoComplicationImage(instanceId: String) {
        setPhotoComplicationImage(instanceId, null)
    }

    fun setPhotoComplicationScaleType(instanceId: String, scaleType: PhotoComplicationScaleType) {
        val key = instanceId.takeIf { it.isNotBlank() } ?: COMP_PHOTO_BASE_ID
        val current = photoRecords[key] ?: PhotoComplicationConfig()
        photoRecords[key] = current.copy(scaleType = scaleType)
        persistPhotoRecords()
        refreshTelemetryNow()
    }

    fun setPhotoComplicationShape(instanceId: String, shape: PhotoComplicationShape) {
        val key = instanceId.takeIf { it.isNotBlank() } ?: COMP_PHOTO_BASE_ID
        val current = photoRecords[key] ?: PhotoComplicationConfig()
        photoRecords[key] = current.copy(shape = shape)
        persistPhotoRecords()
        refreshTelemetryNow()
    }

    fun setPhotoComplicationTintAlpha(instanceId: String, alpha: Float) {
        val key = instanceId.takeIf { it.isNotBlank() } ?: COMP_PHOTO_BASE_ID
        val current = photoRecords[key] ?: PhotoComplicationConfig()
        photoRecords[key] = current.copy(
            tintOverlayAlpha = alpha.coerceIn(0f, PhotoComplicationConfig.MAX_TINT_ALPHA)
        )
        persistPhotoRecords()
        refreshTelemetryNow()
    }

    fun setPhotoComplicationBorderOverlay(instanceId: String, showBorder: Boolean) {
        val key = instanceId.takeIf { it.isNotBlank() } ?: COMP_PHOTO_BASE_ID
        val current = photoRecords[key] ?: PhotoComplicationConfig()
        photoRecords[key] = current.copy(showBorderOverlay = showBorder)
        persistPhotoRecords()
        refreshTelemetryNow()
    }

    // -------------------------------------------------------------------------
    // Text / Name (+ Combined Badge) Multi-Complication
    // -------------------------------------------------------------------------

    private fun persistTextNameRecords() {
        val ctx = appContext ?: return
        val prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val json = org.json.JSONObject()
        for ((id, cfg) in textNameRecords) {
            val obj = org.json.JSONObject()
            obj.put("text", cfg.text)
            obj.put("fontId", cfg.fontId)
            if (!cfg.customFontPath.isNullOrBlank()) obj.put("customFontPath", cfg.customFontPath)
            if (!cfg.customFontName.isNullOrBlank()) obj.put("customFontName", cfg.customFontName)
            obj.put("fontWeight", cfg.fontWeight.id)
            obj.put("fontSizeSp", cfg.safeFontSizeSp)
            obj.put("alignment", cfg.alignment.id)
            obj.put("colorMode", cfg.colorMode.id)
            obj.put("customColorArgb", cfg.customColorArgb)
            obj.put("backgroundMode", cfg.backgroundMode.id)
            obj.put("badgeModeEnabled", cfg.badgeModeEnabled)
            if (!cfg.badgeImagePath.isNullOrBlank()) obj.put("badgeImagePath", cfg.badgeImagePath)
            obj.put("badgeImageVersion", cfg.badgeImageVersion)
            json.put(id, obj)
        }
        prefs.edit().putString(KEY_TEXT_NAME_INSTANCES_JSON, json.toString()).apply()
    }

    private fun activeCustomFontPaths(): Set<String> =
        textNameRecords.values.mapNotNull { it.customFontPath?.takeIf { p -> p.isNotBlank() } }.toSet()

    fun getTextNameConfig(instanceId: String = COMP_TEXT_NAME_BASE_ID): TextNameComplicationConfig {
        val key = instanceId.takeIf { it.isNotBlank() } ?: COMP_TEXT_NAME_BASE_ID
        return textNameRecords[key] ?: TextNameComplicationConfig()
    }

    fun ensureTextNameInstanceInitialized(instanceId: String) {
        val key = instanceId.takeIf { it.isNotBlank() } ?: return
        if (textNameRecords.containsKey(key)) return
        val num = complicationInstanceNumber(key)
        val defaultText = if (num != null) "Label $num" else TextNameComplicationConfig.DEFAULT_TEXT
        textNameRecords[key] = TextNameComplicationConfig(text = defaultText)
        persistTextNameRecords()
        refreshTelemetryNow()
    }

    fun setTextNameText(instanceId: String, text: String) {
        val key = instanceId.takeIf { it.isNotBlank() } ?: COMP_TEXT_NAME_BASE_ID
        val current = textNameRecords[key] ?: TextNameComplicationConfig()
        textNameRecords[key] = current.copy(text = text.take(80))
        persistTextNameRecords()
        refreshTelemetryNow()
    }

    fun setTextNameBundledFont(instanceId: String, font: BundledComplicationFont) {
        val key = instanceId.takeIf { it.isNotBlank() } ?: COMP_TEXT_NAME_BASE_ID
        val current = textNameRecords[key] ?: TextNameComplicationConfig()
        textNameRecords[key] = current.copy(fontId = font.id)
        clearCustomFontImportError(key)
        persistTextNameRecords()
        refreshTelemetryNow()
    }

    fun setTextNameCustomFont(instanceId: String, fontPath: String, fontName: String) {
        val key = instanceId.takeIf { it.isNotBlank() } ?: COMP_TEXT_NAME_BASE_ID
        val current = textNameRecords[key] ?: TextNameComplicationConfig()
        val oldPath = current.customFontPath
        textNameRecords[key] = current.copy(
            fontId = BundledComplicationFont.CUSTOM_FONT_ID,
            customFontPath = fontPath,
            customFontName = fontName.take(64)
        )
        if (!oldPath.isNullOrBlank() && oldPath != fontPath) {
            DecorativeComplicationStorage.deleteCustomFontIfUnused(appContext, oldPath, activeCustomFontPaths())
        }
        clearCustomFontImportError(key)
        persistTextNameRecords()
        refreshTelemetryNow()
    }

    fun clearTextNameCustomFont(instanceId: String) {
        val key = instanceId.takeIf { it.isNotBlank() } ?: COMP_TEXT_NAME_BASE_ID
        val current = textNameRecords[key] ?: TextNameComplicationConfig()
        val oldPath = current.customFontPath
        val nextFontId = if (current.fontId == BundledComplicationFont.CUSTOM_FONT_ID) {
            BundledComplicationFont.DEFAULT.id
        } else {
            current.fontId
        }
        textNameRecords[key] = current.copy(
            fontId = nextFontId,
            customFontPath = null,
            customFontName = null
        )
        if (!oldPath.isNullOrBlank()) {
            DecorativeComplicationStorage.deleteCustomFontIfUnused(appContext, oldPath, activeCustomFontPaths())
        }
        clearCustomFontImportError(key)
        persistTextNameRecords()
        refreshTelemetryNow()
    }

    fun reportCustomFontImportError(instanceId: String, message: String) {
        val key = instanceId.takeIf { it.isNotBlank() } ?: COMP_TEXT_NAME_BASE_ID
        _customFontImportError.value = key to message
    }

    fun clearCustomFontImportError(instanceId: String? = null) {
        val current = _customFontImportError.value ?: return
        if (instanceId == null || current.first == instanceId) {
            _customFontImportError.value = null
        }
    }

    fun setTextNameFontWeight(instanceId: String, weight: TextComplicationWeight) {
        val key = instanceId.takeIf { it.isNotBlank() } ?: COMP_TEXT_NAME_BASE_ID
        val current = textNameRecords[key] ?: TextNameComplicationConfig()
        textNameRecords[key] = current.copy(fontWeight = weight)
        persistTextNameRecords()
        refreshTelemetryNow()
    }

    fun setTextNameFontSizeSp(instanceId: String, sizeSp: Int) {
        val key = instanceId.takeIf { it.isNotBlank() } ?: COMP_TEXT_NAME_BASE_ID
        val current = textNameRecords[key] ?: TextNameComplicationConfig()
        textNameRecords[key] = current.copy(
            fontSizeSp = sizeSp.coerceIn(
                TextNameComplicationConfig.MIN_FONT_SIZE_SP,
                TextNameComplicationConfig.MAX_FONT_SIZE_SP
            )
        )
        persistTextNameRecords()
        refreshTelemetryNow()
    }

    fun setTextNameAlignment(instanceId: String, alignment: TextComplicationAlignment) {
        val key = instanceId.takeIf { it.isNotBlank() } ?: COMP_TEXT_NAME_BASE_ID
        val current = textNameRecords[key] ?: TextNameComplicationConfig()
        textNameRecords[key] = current.copy(alignment = alignment)
        persistTextNameRecords()
        refreshTelemetryNow()
    }

    fun setTextNameColorMode(instanceId: String, colorMode: TextComplicationColorMode) {
        val key = instanceId.takeIf { it.isNotBlank() } ?: COMP_TEXT_NAME_BASE_ID
        val current = textNameRecords[key] ?: TextNameComplicationConfig()
        textNameRecords[key] = current.copy(colorMode = colorMode)
        persistTextNameRecords()
        refreshTelemetryNow()
    }

    fun setTextNameCustomColor(instanceId: String, argb: Int) {
        val key = instanceId.takeIf { it.isNotBlank() } ?: COMP_TEXT_NAME_BASE_ID
        val current = textNameRecords[key] ?: TextNameComplicationConfig()
        textNameRecords[key] = current.copy(
            colorMode = TextComplicationColorMode.CUSTOM,
            customColorArgb = argb
        )
        persistTextNameRecords()
        refreshTelemetryNow()
    }

    fun setTextNameBackgroundMode(instanceId: String, mode: TextComplicationBackgroundMode) {
        val key = instanceId.takeIf { it.isNotBlank() } ?: COMP_TEXT_NAME_BASE_ID
        val current = textNameRecords[key] ?: TextNameComplicationConfig()
        textNameRecords[key] = current.copy(backgroundMode = mode)
        persistTextNameRecords()
        refreshTelemetryNow()
    }

    fun setTextNameBadgeModeEnabled(instanceId: String, enabled: Boolean) {
        val key = instanceId.takeIf { it.isNotBlank() } ?: COMP_TEXT_NAME_BASE_ID
        val current = textNameRecords[key] ?: TextNameComplicationConfig()
        textNameRecords[key] = current.copy(badgeModeEnabled = enabled)
        persistTextNameRecords()
        refreshTelemetryNow()
    }

    fun setTextNameBadgeImage(instanceId: String, localFilePath: String?) {
        val key = instanceId.takeIf { it.isNotBlank() } ?: COMP_TEXT_NAME_BASE_ID
        val current = textNameRecords[key] ?: TextNameComplicationConfig()
        val oldPath = current.badgeImagePath
        val cleanPath = localFilePath?.takeIf { it.isNotBlank() }
        if (!oldPath.isNullOrBlank() && oldPath != cleanPath && !isManagedBadgePathReferencedElsewhere(oldPath, key)) {
            DecorativeComplicationStorage.deleteInternalFileIfManaged(appContext, oldPath)
        }
        textNameRecords[key] = current.copy(
            badgeImagePath = cleanPath,
            badgeImageVersion = System.currentTimeMillis()
        )
        persistTextNameRecords()
        refreshTelemetryNow()
    }

    fun clearTextNameBadgeImage(instanceId: String) {
        setTextNameBadgeImage(instanceId, null)
    }

    // -------------------------------------------------------------------------
    // Clipboard Snippet / Quick Copy Multi-Complication (Per-Instance)
    // -------------------------------------------------------------------------

    private fun persistClipboardSnippetRecords() {
        val ctx = appContext ?: return
        val prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val root = org.json.JSONObject()
        clipboardSnippetRecords.forEach { (key, cfg) ->
            root.put(key, org.json.JSONObject().apply {
                put("title", cfg.title)
                put("snippetText", cfg.snippetText)
                put("maskPreview", cfg.maskPreview)
                put("iconId", cfg.iconId)
                if (cfg.customAccentColorArgb != null) {
                    put("customAccentColorArgb", cfg.customAccentColorArgb)
                }
                put("showToastOnCopy", cfg.showToastOnCopy)
            })
        }
        prefs.edit().putString(KEY_CLIPBOARD_SNIPPET_INSTANCES_JSON, root.toString()).apply()
    }

    fun getClipboardSnippetConfig(
        instanceId: String = COMP_CLIPBOARD_SNIPPET_BASE_ID
    ): ClipboardSnippetComplicationConfig {
        val key = instanceId.takeIf { it.isNotBlank() } ?: COMP_CLIPBOARD_SNIPPET_BASE_ID
        return clipboardSnippetRecords[key] ?: ClipboardSnippetComplicationConfig()
    }

    fun ensureClipboardSnippetInstanceInitialized(instanceId: String) {
        val key = instanceId.takeIf { it.isNotBlank() } ?: COMP_CLIPBOARD_SNIPPET_BASE_ID
        if (!clipboardSnippetRecords.containsKey(key)) {
            clipboardSnippetRecords[key] = ClipboardSnippetComplicationConfig(
                title = ClipboardSnippetComplicationConfig.DEFAULT_TITLE
            )
            persistClipboardSnippetRecords()
            refreshTelemetryNow()
        }
    }

    fun updateClipboardSnippetConfig(
        instanceId: String,
        transform: (ClipboardSnippetComplicationConfig) -> ClipboardSnippetComplicationConfig
    ) {
        val key = instanceId.takeIf { it.isNotBlank() } ?: COMP_CLIPBOARD_SNIPPET_BASE_ID
        val current = clipboardSnippetRecords[key] ?: ClipboardSnippetComplicationConfig()
        val updated = transform(current).let { cfg ->
            cfg.copy(
                title = cfg.title.take(ClipboardSnippetComplicationConfig.MAX_TITLE_LENGTH),
                snippetText = cfg.snippetText.take(ClipboardSnippetComplicationConfig.MAX_SNIPPET_LENGTH),
                iconId = ClipboardSnippetIcon.fromId(cfg.iconId).id
            )
        }
        clipboardSnippetRecords[key] = updated
        persistClipboardSnippetRecords()
        refreshTelemetryNow()
    }

    fun setClipboardSnippetTitle(instanceId: String, title: String) {
        updateClipboardSnippetConfig(instanceId) { it.copy(title = title) }
    }

    fun setClipboardSnippetText(instanceId: String, snippetText: String) {
        updateClipboardSnippetConfig(instanceId) { it.copy(snippetText = snippetText) }
    }

    fun setClipboardSnippetMaskPreview(instanceId: String, maskPreview: Boolean) {
        updateClipboardSnippetConfig(instanceId) { it.copy(maskPreview = maskPreview) }
    }

    fun setClipboardSnippetIcon(instanceId: String, iconId: String) {
        updateClipboardSnippetConfig(instanceId) { it.copy(iconId = iconId) }
    }

    fun setClipboardSnippetAccentColor(instanceId: String, accentColorArgb: Int?) {
        updateClipboardSnippetConfig(instanceId) { it.copy(customAccentColorArgb = accentColorArgb) }
    }

    fun setClipboardSnippetShowToast(instanceId: String, showToast: Boolean) {
        updateClipboardSnippetConfig(instanceId) { it.copy(showToastOnCopy = showToast) }
    }

    private fun registerClipboardListener(context: Context) {
        if (clipboardListenerRegistered) return
        clipboardListenerRegistered = true
        val appCtx = context.applicationContext
        val registerAction = Runnable {
            runCatching {
                val cm = appCtx.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return@runCatching
                val listener = ClipboardManager.OnPrimaryClipChangedListener {
                    captureSystemClipboard(appCtx)
                }
                primaryClipChangedListener = listener
                cm.addPrimaryClipChangedListener(listener)
            }
        }
        if (android.os.Looper.myLooper() == android.os.Looper.getMainLooper()) {
            registerAction.run()
        } else {
            android.os.Handler(android.os.Looper.getMainLooper()).post(registerAction)
        }
    }

    private fun persistClipboardHistoryRecords() {
        val ctx = appContext ?: return
        val prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val arr = org.json.JSONArray()
        synchronized(clipboardHistoryLock) {
            clipboardHistoryRecords.forEach { entry ->
                arr.put(org.json.JSONObject().apply {
                    put("id", entry.id)
                    put("text", entry.text)
                    put("copiedAtMs", entry.copiedAtMs)
                    put("isPinned", entry.isPinned)
                    put("isSensitive", entry.isSensitive)
                })
            }
        }
        prefs.edit().putString(KEY_CLIPBOARD_HISTORY_JSON, arr.toString()).apply()
    }

    /**
     * Reads the current system primary clip if Android permits access (e.g. while our panel or app
     * holds focus) and saves any new non-blank text into persistent clipboard history.
     */
    fun captureSystemClipboard(context: Context): Boolean {
        val appCtx = context.applicationContext
        init(appCtx)
        val clipboard = runCatching {
            appCtx.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        }.getOrNull() ?: return false
        val clip = runCatching { clipboard.primaryClip }.getOrNull() ?: return false
        if (clip.itemCount <= 0) return false
        val rawText = runCatching {
            clip.getItemAt(0)?.coerceToText(appCtx)?.toString()
        }.getOrNull() ?: return false
        if (rawText.isBlank()) return false
        val isSensitive = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            clip.description?.extras?.getBoolean(ClipDescription.EXTRA_IS_SENSITIVE, false) == true
        } else {
            false
        }
        return recordClipboardText(text = rawText, isSensitive = isSensitive)
    }

    /**
     * Saves [text] into the persistent clipboard history list (deduplicating exact matches and
     * promoting the latest copy to the top while keeping pinned entries safe).
     */
    fun recordClipboardText(
        text: String,
        isSensitive: Boolean = false,
        copiedAtMs: Long = System.currentTimeMillis(),
        pinned: Boolean = false
    ): Boolean {
        val capped = text.take(ClipboardHistoryEntry.MAX_ENTRY_LENGTH)
        if (capped.isBlank()) return false
        var changed = false
        synchronized(clipboardHistoryLock) {
            val existingIdx = clipboardHistoryRecords.indexOfFirst { it.text == capped }
            if (existingIdx == 0 && clipboardHistoryRecords.firstOrNull()?.isSensitive == isSensitive &&
                (!pinned || clipboardHistoryRecords[0].isPinned)
            ) {
                return false
            }
            val existingPinned = if (existingIdx >= 0) clipboardHistoryRecords[existingIdx].isPinned else false
            val existingId = if (existingIdx >= 0) clipboardHistoryRecords[existingIdx].id else null
            if (existingIdx >= 0) {
                clipboardHistoryRecords.removeAt(existingIdx)
            }
            val entry = ClipboardHistoryEntry(
                id = existingId ?: "clip_${copiedAtMs}_${java.util.UUID.randomUUID().toString().take(8)}",
                text = capped,
                copiedAtMs = copiedAtMs,
                isPinned = pinned || existingPinned,
                isSensitive = isSensitive
            )
            clipboardHistoryRecords.add(0, entry)
            // Enforce max unpinned history cap while keeping pinned items safe
            var unpinnedCount = clipboardHistoryRecords.count { !it.isPinned }
            if (unpinnedCount > ClipboardHistoryEntry.MAX_HISTORY_ITEMS) {
                val iter = clipboardHistoryRecords.listIterator(clipboardHistoryRecords.size)
                while (iter.hasPrevious() && unpinnedCount > ClipboardHistoryEntry.MAX_HISTORY_ITEMS) {
                    val prev = iter.previous()
                    if (!prev.isPinned) {
                        iter.remove()
                        unpinnedCount--
                    }
                }
            }
            changed = true
        }
        if (changed) {
            val currentCfg = getClipboardSnippetConfig(COMP_CLIPBOARD_SNIPPET_BASE_ID)
            if (currentCfg.snippetText != capped) {
                clipboardSnippetRecords[COMP_CLIPBOARD_SNIPPET_BASE_ID] = currentCfg.copy(
                    snippetText = capped.take(ClipboardSnippetComplicationConfig.MAX_SNIPPET_LENGTH)
                )
                persistClipboardSnippetRecords()
            }
            persistClipboardHistoryRecords()
            _snapshot.value = _snapshot.value.copy(
                clipboardSnippetConfigs = clipboardSnippetRecords.toMap(),
                clipboardHistory = synchronized(clipboardHistoryLock) { clipboardHistoryRecords.toList() }
            )
            scope.launch { refreshTelemetryNow() }
        }
        return changed
    }

    fun toggleClipboardHistoryPin(entryId: String) {
        var changed = false
        synchronized(clipboardHistoryLock) {
            val idx = clipboardHistoryRecords.indexOfFirst { it.id == entryId }
            if (idx >= 0) {
                val item = clipboardHistoryRecords[idx]
                clipboardHistoryRecords[idx] = item.copy(isPinned = !item.isPinned)
                changed = true
            }
        }
        if (changed) {
            persistClipboardHistoryRecords()
            _snapshot.value = _snapshot.value.copy(
                clipboardHistory = synchronized(clipboardHistoryLock) { clipboardHistoryRecords.toList() }
            )
        }
    }

    fun deleteClipboardHistoryEntry(entryId: String) {
        var changed = false
        synchronized(clipboardHistoryLock) {
            changed = clipboardHistoryRecords.removeAll { it.id == entryId }
        }
        if (changed) {
            val latest = synchronized(clipboardHistoryLock) { clipboardHistoryRecords.firstOrNull()?.text.orEmpty() }
            val currentCfg = getClipboardSnippetConfig(COMP_CLIPBOARD_SNIPPET_BASE_ID)
            clipboardSnippetRecords[COMP_CLIPBOARD_SNIPPET_BASE_ID] = currentCfg.copy(
                snippetText = latest.take(ClipboardSnippetComplicationConfig.MAX_SNIPPET_LENGTH)
            )
            persistClipboardSnippetRecords()
            persistClipboardHistoryRecords()
            _snapshot.value = _snapshot.value.copy(
                clipboardSnippetConfigs = clipboardSnippetRecords.toMap(),
                clipboardHistory = synchronized(clipboardHistoryLock) { clipboardHistoryRecords.toList() }
            )
            scope.launch { refreshTelemetryNow() }
        }
    }

    fun clearClipboardHistory(keepPinned: Boolean = true) {
        synchronized(clipboardHistoryLock) {
            if (keepPinned) {
                clipboardHistoryRecords.removeAll { !it.isPinned }
            } else {
                clipboardHistoryRecords.clear()
            }
        }
        val latest = synchronized(clipboardHistoryLock) { clipboardHistoryRecords.firstOrNull()?.text.orEmpty() }
        val currentCfg = getClipboardSnippetConfig(COMP_CLIPBOARD_SNIPPET_BASE_ID)
        clipboardSnippetRecords[COMP_CLIPBOARD_SNIPPET_BASE_ID] = currentCfg.copy(
            snippetText = latest.take(ClipboardSnippetComplicationConfig.MAX_SNIPPET_LENGTH)
        )
        if (!keepPinned) {
            _clipboardCopiedIds.value = emptySet()
        }
        persistClipboardSnippetRecords()
        persistClipboardHistoryRecords()
        _snapshot.value = _snapshot.value.copy(
            clipboardSnippetConfigs = clipboardSnippetRecords.toMap(),
            clipboardHistory = synchronized(clipboardHistoryLock) { clipboardHistoryRecords.toList() }
        )
        scope.launch { refreshTelemetryNow() }
    }

    /**
     * Copies [text] onto Android's system clipboard, updates/records it at the top of
     * saved clipboard history, and triggers brief copied feedback on the tile.
     */
    fun copyClipboardHistoryText(
        context: Context,
        text: String,
        instanceId: String = COMP_CLIPBOARD_SNIPPET_BASE_ID,
        isSensitive: Boolean = false
    ): Boolean {
        val appCtx = context.applicationContext
        init(appCtx)
        val key = instanceId.takeIf { it.isNotBlank() } ?: COMP_CLIPBOARD_SNIPPET_BASE_ID
        val cfg = getClipboardSnippetConfig(key)
        val capped = text.take(ClipboardHistoryEntry.MAX_ENTRY_LENGTH)
        if (capped.isBlank()) return false

        val clipboard = appCtx.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            ?: return false
        val maskSensitive = isSensitive || cfg.maskPreview
        val clip = ClipData.newPlainText(cfg.resolvedTitle, capped).apply {
            if (maskSensitive && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                description.extras = PersistableBundle().apply {
                    putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
                }
            }
        }
        clipboard.setPrimaryClip(clip)
        recordClipboardText(text = capped, isSensitive = maskSensitive)

        _clipboardCopiedIds.value = _clipboardCopiedIds.value + key
        clipboardCopiedJobs.remove(key)?.cancel()
        clipboardCopiedJobs[key] = scope.launch {
            delay(1500L)
            _clipboardCopiedIds.value = _clipboardCopiedIds.value - key
            clipboardCopiedJobs.remove(key)
        }

        if (cfg.showToastOnCopy) {
            android.os.Handler(android.os.Looper.getMainLooper()).post {
                Toast.makeText(
                    appCtx,
                    "Copied to clipboard",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
        return true
    }

    /**
     * Copies the latest saved clipboard text (or configured snippet) to Android's system clipboard
     * and triggers a ~1.5-second copied confirmation state on the tile.
     */
    fun copyClipboardSnippet(context: Context, instanceId: String = COMP_CLIPBOARD_SNIPPET_BASE_ID): Boolean {
        val appCtx = context.applicationContext
        init(appCtx)
        val key = instanceId.takeIf { it.isNotBlank() } ?: COMP_CLIPBOARD_SNIPPET_BASE_ID
        val cfg = getClipboardSnippetConfig(key)
        val latestHistory = synchronized(clipboardHistoryLock) { clipboardHistoryRecords.firstOrNull() }
        val textToCopy = cfg.snippetText.takeIf { it.isNotBlank() } ?: latestHistory?.text.orEmpty()
        if (textToCopy.isBlank()) {
            openMicroWindow(ComplicationMicroWindowType.CLIPBOARD_SNIPPET, key)
            return false
        }
        return copyClipboardHistoryText(
            context = appCtx,
            text = textToCopy,
            instanceId = key,
            isSensitive = latestHistory?.isSensitive == true
        )
    }

    // =========================================================================
    // 5n. Expandable Row / Hidden Folder Multi-Complication (Per-Instance)
    // =========================================================================

    private fun persistExpandableRowRecords() {
        val ctx = appContext ?: return
        val prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val root = org.json.JSONObject()
        expandableRowRecords.forEach { (key, cfg) ->
            val itemsArr = org.json.JSONArray()
            cfg.sanitizedItemIds.forEach { itemsArr.put(it) }
            val stylesObj = org.json.JSONObject()
            cfg.stylesBySpan.forEach { (spanCat, styleId) ->
                stylesObj.put(spanCat.id, FolderCollapsedStyle.fromIdForSpan(styleId, spanCat).id)
            }
            val obj = org.json.JSONObject().apply {
                put("label", cfg.label.take(ExpandableRowComplicationConfig.MAX_LABEL_LENGTH))
                put("itemTileIds", itemsArr)
                put("layoutMode", cfg.layoutMode.id)
                put("gridColumns", cfg.safeGridColumns)
                put("autoCollapseOnClose", cfg.autoCollapseOnClose)
                put("headerIconId", cfg.resolvedHeaderIcon.id)
                put("stylesBySpan", stylesObj)
                put("showExpandChevron", cfg.showExpandChevron)
                put("showItemCountSubtitle", cfg.showItemCountSubtitle)
            }
            root.put(key, obj)
        }
        prefs.edit().putString(KEY_EXPANDABLE_ROW_INSTANCES_JSON, root.toString()).apply()
    }

    fun getExpandableRowConfig(
        instanceId: String = COMP_EXPANDABLE_ROW_BASE_ID
    ): ExpandableRowComplicationConfig {
        val key = instanceId.takeIf { it.isNotBlank() } ?: COMP_EXPANDABLE_ROW_BASE_ID
        return expandableRowRecords[key] ?: ExpandableRowComplicationConfig()
    }

    fun ensureExpandableRowInstanceInitialized(instanceId: String) {
        val key = instanceId.takeIf { it.isNotBlank() } ?: COMP_EXPANDABLE_ROW_BASE_ID
        if (!expandableRowRecords.containsKey(key)) {
            val num = complicationInstanceNumber(key)
            val defaultLabel = if (num != null) "More $num" else ExpandableRowComplicationConfig.DEFAULT_LABEL
            expandableRowRecords[key] = ExpandableRowComplicationConfig(label = defaultLabel)
            persistExpandableRowRecords()
            refreshTelemetryNow()
        }
    }

    fun updateExpandableRowConfig(
        instanceId: String,
        transform: (ExpandableRowComplicationConfig) -> ExpandableRowComplicationConfig
    ) {
        val key = instanceId.takeIf { it.isNotBlank() } ?: COMP_EXPANDABLE_ROW_BASE_ID
        val current = expandableRowRecords[key] ?: ExpandableRowComplicationConfig()
        val rawNext = transform(current)
        val sanitized = rawNext.copy(
            label = rawNext.label.take(ExpandableRowComplicationConfig.MAX_LABEL_LENGTH),
            itemTileIds = rawNext.sanitizedItemIds,
            gridColumns = rawNext.safeGridColumns,
            headerIconId = rawNext.resolvedHeaderIcon.id
        )
        expandableRowRecords[key] = sanitized
        persistExpandableRowRecords()
        _snapshot.value = _snapshot.value.copy(expandableRowConfigs = expandableRowRecords.toMap())
    }

    fun setExpandableRowLabel(instanceId: String, label: String) {
        updateExpandableRowConfig(instanceId) { it.copy(label = label) }
    }

    fun setExpandableRowLayoutMode(instanceId: String, mode: ExpandableRowLayoutMode) {
        updateExpandableRowConfig(instanceId) { it.copy(layoutMode = mode) }
    }

    fun setExpandableRowGridColumns(instanceId: String, columns: Int) {
        updateExpandableRowConfig(instanceId) { it.copy(gridColumns = columns) }
    }

    fun setExpandableRowAutoCollapseOnClose(instanceId: String, enabled: Boolean) {
        updateExpandableRowConfig(instanceId) { it.copy(autoCollapseOnClose = enabled) }
    }

    fun setExpandableRowHeaderIcon(instanceId: String, iconId: String) {
        updateExpandableRowConfig(instanceId) {
            it.copy(headerIconId = ExpandableRowHeaderIcon.fromId(iconId).id)
        }
    }

    fun setExpandableRowStyleForSpan(
        instanceId: String,
        span: FolderSpanCategory,
        style: FolderCollapsedStyle
    ) {
        updateExpandableRowConfig(instanceId) { it.withStyleForSpan(span, style) }
    }

    fun setExpandableRowShowChevron(instanceId: String, show: Boolean) {
        updateExpandableRowConfig(instanceId) { it.copy(showExpandChevron = show) }
    }

    fun setExpandableRowShowItemCount(instanceId: String, show: Boolean) {
        updateExpandableRowConfig(instanceId) { it.copy(showItemCountSubtitle = show) }
    }

    fun addExpandableRowItem(instanceId: String, tileId: String): Boolean {
        val cleanId = tileId.trim()
        if (cleanId.isEmpty() || isExpandableRowComplicationId(cleanId)) return false
        val current = getExpandableRowConfig(instanceId).sanitizedItemIds
        if (cleanId in current || current.size >= ExpandableRowComplicationConfig.MAX_ITEMS) return false
        updateExpandableRowConfig(instanceId) { cfg ->
            cfg.copy(itemTileIds = cfg.sanitizedItemIds + cleanId)
        }
        return true
    }

    fun removeExpandableRowItem(instanceId: String, tileId: String) {
        updateExpandableRowConfig(instanceId) { cfg ->
            cfg.copy(itemTileIds = cfg.sanitizedItemIds.filterNot { it == tileId })
        }
    }

    fun moveExpandableRowItem(instanceId: String, fromIndex: Int, toIndex: Int) {
        updateExpandableRowConfig(instanceId) { cfg ->
            val list = cfg.sanitizedItemIds.toMutableList()
            if (fromIndex !in list.indices || toIndex !in list.indices || fromIndex == toIndex) {
                cfg
            } else {
                val moved = list.removeAt(fromIndex)
                list.add(toIndex, moved)
                cfg.copy(itemTileIds = list)
            }
        }
    }

    fun clearExpandableRowItems(instanceId: String) {
        updateExpandableRowConfig(instanceId) { it.copy(itemTileIds = emptyList()) }
    }

    fun toggleExpandableRow(instanceId: String): Boolean {
        val key = instanceId.takeIf { it.isNotBlank() } ?: COMP_EXPANDABLE_ROW_BASE_ID
        val cur = _expandedRowIds.value
        val nextExpanded = key !in cur
        if (nextExpanded) {
            _expandedRowIds.value = setOf(key)
            _activeExpandedFolderId.value = key
        } else {
            val next = cur - key
            _expandedRowIds.value = next
            _activeExpandedFolderId.value = next.lastOrNull()
        }
        return nextExpanded
    }

    fun setExpandableRowExpanded(instanceId: String, expanded: Boolean) {
        val key = instanceId.takeIf { it.isNotBlank() } ?: COMP_EXPANDABLE_ROW_BASE_ID
        val cur = _expandedRowIds.value
        val next = if (expanded) cur + key else cur - key
        if (next != cur) {
            _expandedRowIds.value = next
        }
        _activeExpandedFolderId.value = when {
            expanded -> key
            _activeExpandedFolderId.value == key -> next.lastOrNull()
            else -> _activeExpandedFolderId.value
        }
    }

    /**
     * Immediately closes any open floating folder overlay (e.g. outside scrim tap, Back key,
     * entering Edit Mode, or dismissing the Quick Settings panel).
     */
    fun closeAllExpandedFolders() {
        if (_expandedRowIds.value.isNotEmpty() || _activeExpandedFolderId.value != null) {
            _expandedRowIds.value = emptySet()
            _activeExpandedFolderId.value = null
        }
    }

    /**
     * Collapses all Expandable Row instances that have `autoCollapseOnClose = true`.
     */
    fun collapseAllAutoCollapseRows() {
        val cur = _expandedRowIds.value
        if (cur.isEmpty()) return
        val remaining = cur.filterTo(LinkedHashSet()) { id ->
            !getExpandableRowConfig(id).autoCollapseOnClose
        }
        if (remaining.size != cur.size) {
            _expandedRowIds.value = remaining
            if (_activeExpandedFolderId.value !in remaining) {
                _activeExpandedFolderId.value = remaining.lastOrNull()
            }
        }
    }

    // =========================================================================
    // 5o. Randomizer / RNG Multi-Complication (Per-Instance)
    // =========================================================================

    private fun persistRandomizerRecords(ctx: Context? = appContext) {
        val targetCtx = ctx?.applicationContext ?: return
        val prefs = targetCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val root = org.json.JSONObject()
        randomizerRecords.forEach { (key, cfg) ->
            root.put(key, org.json.JSONObject().apply {
                put("title", cfg.title.take(RandomizerComplicationConfig.MAX_TITLE_LENGTH))
                put("mode", cfg.mode.id)
                put("minValue", cfg.safeMin)
                put("maxValue", cfg.safeMax)
                put("customItemsRaw", cfg.customItemsRaw.take(RandomizerComplicationConfig.MAX_CUSTOM_RAW_LENGTH))
                put("lastResult", cfg.lastResult)
                put("showTitle", cfg.showTitle)
                put("hapticFeedback", cfg.hapticsEnabled)
            })
        }
        prefs.edit().putString(KEY_RANDOMIZER_INSTANCES_JSON, root.toString()).apply()
    }

    fun getRandomizerConfig(instanceId: String = COMP_RANDOMIZER_BASE_ID): RandomizerComplicationConfig {
        val key = instanceId.takeIf { it.isNotBlank() } ?: COMP_RANDOMIZER_BASE_ID
        return randomizerRecords[key] ?: RandomizerComplicationConfig()
    }

    fun ensureRandomizerInstanceInitialized(instanceId: String) {
        val key = instanceId.takeIf { it.isNotBlank() } ?: COMP_RANDOMIZER_BASE_ID
        if (!randomizerRecords.containsKey(key)) {
            val num = complicationInstanceNumber(key)
            val defaultTitle = if (num != null) "Randomizer $num" else RandomizerComplicationConfig.DEFAULT_TITLE
            randomizerRecords[key] = RandomizerComplicationConfig(title = defaultTitle)
            persistRandomizerRecords()
            refreshTelemetryNow()
        }
    }

    private fun updateRandomizerConfig(
        context: Context?,
        instanceId: String,
        transform: (RandomizerComplicationConfig) -> RandomizerComplicationConfig
    ): RandomizerComplicationConfig {
        context?.applicationContext?.let { appContext = it }
        val key = instanceId.takeIf { it.isNotBlank() } ?: COMP_RANDOMIZER_BASE_ID
        val current = randomizerRecords[key] ?: RandomizerComplicationConfig()
        val raw = transform(current)
        val sanitized = raw.copy(
            title = raw.title.take(RandomizerComplicationConfig.MAX_TITLE_LENGTH),
            minValue = raw.safeMin,
            maxValue = raw.safeMax,
            customItemsRaw = raw.customItemsRaw.take(RandomizerComplicationConfig.MAX_CUSTOM_RAW_LENGTH)
        )
        randomizerRecords[key] = sanitized
        persistRandomizerRecords(context ?: appContext)
        _snapshot.value = _snapshot.value.copy(randomizerConfigs = randomizerRecords.toMap())
        return sanitized
    }

    fun setRandomizerMode(context: Context?, instanceId: String, mode: RandomizerMode) {
        updateRandomizerConfig(context, instanceId) { it.copy(mode = mode, lastResult = "") }
    }

    fun setRandomizerBounds(context: Context?, instanceId: String, minValue: Int, maxValue: Int) {
        val lo = minValue.coerceIn(-999_999, 999_999)
        val hi = maxValue.coerceIn(-999_999, 999_999)
        updateRandomizerConfig(context, instanceId) {
            it.copy(minValue = minOf(lo, hi), maxValue = maxOf(lo, hi))
        }
    }

    fun setRandomizerCustomItems(context: Context?, instanceId: String, rawItems: String) {
        updateRandomizerConfig(context, instanceId) { it.copy(customItemsRaw = rawItems) }
    }

    fun setRandomizerTitle(context: Context?, instanceId: String, title: String) {
        updateRandomizerConfig(context, instanceId) { it.copy(title = title) }
    }

    fun setRandomizerShowTitle(context: Context?, instanceId: String, showTitle: Boolean) {
        updateRandomizerConfig(context, instanceId) { it.copy(showTitle = showTitle) }
    }

    fun setRandomizerHaptic(context: Context?, instanceId: String, enabled: Boolean) {
        updateRandomizerConfig(context, instanceId) { it.copy(hapticsEnabled = enabled) }
    }

    fun rollRandomizer(
        context: Context?,
        instanceId: String,
        random: kotlin.random.Random = kotlin.random.Random.Default
    ): String {
        val key = instanceId.takeIf { it.isNotBlank() } ?: COMP_RANDOMIZER_BASE_ID
        val cfg = randomizerRecords[key] ?: RandomizerComplicationConfig()
        val rolled = when (cfg.mode) {
            RandomizerMode.COIN_FLIP -> if (random.nextBoolean()) "Heads" else "Tails"
            RandomizerMode.RANDOM_NUMBER -> {
                val lo = cfg.safeMin
                val hi = cfg.safeMax
                if (lo == hi) lo.toString() else random.nextInt(lo, hi + 1).toString()
            }
            RandomizerMode.CUSTOM_LIST -> {
                val items = cfg.parsedCustomItems
                if (items.isEmpty()) "No items" else items[random.nextInt(items.size)]
            }
        }
        updateRandomizerConfig(context, key) { it.copy(lastResult = rolled) }
        return rolled
    }

    // =========================================================================
    // 5p. Notification Radar / Counter Multi-Complication & Daily Tracker
    // =========================================================================

    fun currentLocalDateKey(nowMs: Long = System.currentTimeMillis()): String {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMs }
        return String.format(
            Locale.US,
            "%04d-%02d-%02d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    private fun ensureDailyNotificationDateCurrent(context: Context?, nowMs: Long = System.currentTimeMillis()) {
        val today = currentLocalDateKey(nowMs)
        synchronized(dailyNotifLock) {
            if (dailyNotificationDateKey != today) {
                dailyNotificationDateKey = today
                _dailyNotificationCount.value = 0
                recentNotificationPostTimes.clear()
                (context?.applicationContext ?: appContext)
                    ?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    ?.edit()
                    ?.putString(KEY_DAILY_NOTIF_DATE, today)
                    ?.putInt(KEY_DAILY_NOTIF_COUNT, 0)
                    ?.apply()
            }
        }
    }

    fun recordNotificationPosted(
        context: Context,
        notificationKey: String,
        packageName: String,
        postTimeMs: Long = System.currentTimeMillis(),
        isOngoing: Boolean = false,
        isGroupSummary: Boolean = false,
        nowMs: Long = System.currentTimeMillis()
    ): Boolean {
        if (isGroupSummary || isOngoing) return false
        if (packageName.isBlank()) return false
        val appCtx = context.applicationContext
        appContext = appCtx
        val today = currentLocalDateKey(nowMs)

        synchronized(dailyNotifLock) {
            val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val storedDate = dailyNotificationDateKey.ifEmpty {
                prefs.getString(KEY_DAILY_NOTIF_DATE, "") ?: ""
            }
            if (storedDate != today) {
                dailyNotificationDateKey = today
                _dailyNotificationCount.value = 0
                recentNotificationPostTimes.clear()
            } else if (dailyNotificationDateKey.isEmpty()) {
                dailyNotificationDateKey = storedDate
                _dailyNotificationCount.value = prefs.getInt(KEY_DAILY_NOTIF_COUNT, 0).coerceAtLeast(0)
            }

            // Deduplicate identical postTime/key callbacks (e.g. dual onNotificationPosted overloads)
            val prevPost = recentNotificationPostTimes[notificationKey]
            if (prevPost != null && prevPost == postTimeMs) {
                return false
            }
            recentNotificationPostTimes[notificationKey] = postTimeMs
            if (recentNotificationPostTimes.size > 256) {
                recentNotificationPostTimes.clear()
                recentNotificationPostTimes[notificationKey] = postTimeMs
            }

            val nextCount = _dailyNotificationCount.value + 1
            _dailyNotificationCount.value = nextCount
            prefs.edit()
                .putString(KEY_DAILY_NOTIF_DATE, today)
                .putInt(KEY_DAILY_NOTIF_COUNT, nextCount)
                .apply()
            return true
        }
    }

    fun resetDailyNotificationCount(context: Context?, nowMs: Long = System.currentTimeMillis()) {
        val today = currentLocalDateKey(nowMs)
        synchronized(dailyNotifLock) {
            dailyNotificationDateKey = today
            _dailyNotificationCount.value = 0
            recentNotificationPostTimes.clear()
            (context?.applicationContext ?: appContext)
                ?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                ?.edit()
                ?.putString(KEY_DAILY_NOTIF_DATE, today)
                ?.putInt(KEY_DAILY_NOTIF_COUNT, 0)
                ?.apply()
        }
    }

    private fun persistNotificationRadarRecords(ctx: Context? = appContext) {
        val targetCtx = ctx?.applicationContext ?: return
        val prefs = targetCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val root = org.json.JSONObject()
        notificationRadarRecords.forEach { (key, cfg) ->
            val pkgArr = org.json.JSONArray()
            cfg.normalizedFilterPackages.forEach { if (it.isNotBlank()) pkgArr.put(it) }
            root.put(key, org.json.JSONObject().apply {
                put("title", cfg.title.take(NotificationRadarComplicationConfig.MAX_TITLE_LENGTH))
                put("mode", cfg.mode.id)
                put("ignoreOngoingAndSilent", cfg.ignoreOngoingAndSilent)
                put("filterMode", cfg.filterMode.id)
                put("filteredPackages", pkgArr)
                put("tapAction", cfg.tapAction.id)
            })
        }
        prefs.edit().putString(KEY_NOTIFICATION_RADAR_INSTANCES_JSON, root.toString()).apply()
    }

    fun getNotificationRadarConfig(
        instanceId: String = COMP_NOTIFICATION_RADAR_BASE_ID
    ): NotificationRadarComplicationConfig {
        val key = instanceId.takeIf { it.isNotBlank() } ?: COMP_NOTIFICATION_RADAR_BASE_ID
        return notificationRadarRecords[key] ?: NotificationRadarComplicationConfig()
    }

    fun ensureNotificationRadarInstanceInitialized(instanceId: String) {
        val key = instanceId.takeIf { it.isNotBlank() } ?: COMP_NOTIFICATION_RADAR_BASE_ID
        if (!notificationRadarRecords.containsKey(key)) {
            val num = complicationInstanceNumber(key)
            val defaultTitle = if (num != null) "Notif Radar $num" else NotificationRadarComplicationConfig.DEFAULT_TITLE
            notificationRadarRecords[key] = NotificationRadarComplicationConfig(title = defaultTitle)
            persistNotificationRadarRecords()
            refreshTelemetryNow()
        }
    }

    private fun updateNotificationRadarConfig(
        context: Context?,
        instanceId: String,
        transform: (NotificationRadarComplicationConfig) -> NotificationRadarComplicationConfig
    ) {
        context?.applicationContext?.let { appContext = it }
        val key = instanceId.takeIf { it.isNotBlank() } ?: COMP_NOTIFICATION_RADAR_BASE_ID
        val current = notificationRadarRecords[key] ?: NotificationRadarComplicationConfig()
        val raw = transform(current)
        val sanitized = raw.copy(
            title = raw.title.take(NotificationRadarComplicationConfig.MAX_TITLE_LENGTH),
            filterPackages = raw.filterPackages.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        )
        notificationRadarRecords[key] = sanitized
        persistNotificationRadarRecords(context ?: appContext)
        _snapshot.value = _snapshot.value.copy(notificationRadarConfigs = notificationRadarRecords.toMap())
    }

    fun setNotificationRadarTitle(context: Context?, instanceId: String, title: String) {
        updateNotificationRadarConfig(context, instanceId) { it.copy(title = title) }
    }

    fun setNotificationRadarMode(context: Context?, instanceId: String, mode: NotificationRadarMode) {
        updateNotificationRadarConfig(context, instanceId) { it.copy(mode = mode) }
    }

    fun setNotificationRadarIgnoreOngoing(context: Context?, instanceId: String, ignore: Boolean) {
        updateNotificationRadarConfig(context, instanceId) { it.copy(ignoreOngoingAndSilent = ignore) }
    }

    fun setNotificationRadarFilterMode(context: Context?, instanceId: String, mode: NotificationRadarFilterMode) {
        updateNotificationRadarConfig(context, instanceId) { it.copy(filterMode = mode) }
    }

    fun setNotificationRadarFilteredPackages(context: Context?, instanceId: String, packages: Collection<String>) {
        updateNotificationRadarConfig(context, instanceId) { it.copy(filterPackages = packages.toList()) }
    }

    fun setNotificationRadarTapAction(context: Context?, instanceId: String, action: NotificationRadarTapAction) {
        updateNotificationRadarConfig(context, instanceId) { it.copy(tapAction = action) }
    }

    // =========================================================================
    // 5q. Tilt Fluid Pill Multi-Complication (Per-Instance)
    // =========================================================================

    private fun persistTiltFluidRecords(ctx: Context? = appContext) {
        val targetCtx = ctx?.applicationContext ?: return
        val prefs = targetCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val root = org.json.JSONObject()
        tiltFluidRecords.forEach { (key, cfg) ->
            root.put(key, org.json.JSONObject().apply {
                put("fillMode", cfg.fillMode.id)
                put("customLevelPercent", cfg.safeCustomFillPercent)
                put("colorMode", cfg.colorMode.id)
                put("customColorArgb", cfg.solidColorArgb)
                put("gradientTopArgb", cfg.gradientTopArgb)
                put("gradientBottomArgb", cfg.gradientBottomArgb)
                put("sloshiness", cfg.safeSloshiness.toDouble())
                put("particleSize", cfg.safeParticleSize.toDouble())
                put("showOverlayLabel", cfg.showLabel)
                put("customLabel", cfg.customLabel.take(TiltFluidComplicationConfig.MAX_LABEL_LENGTH))
            })
        }
        prefs.edit().putString(KEY_TILT_FLUID_INSTANCES_JSON, root.toString()).apply()
    }

    fun getTiltFluidConfig(instanceId: String = COMP_TILT_FLUID_BASE_ID): TiltFluidComplicationConfig {
        val key = instanceId.takeIf { it.isNotBlank() } ?: COMP_TILT_FLUID_BASE_ID
        return tiltFluidRecords[key] ?: TiltFluidComplicationConfig()
    }

    fun ensureTiltFluidInstanceInitialized(instanceId: String) {
        val key = instanceId.takeIf { it.isNotBlank() } ?: COMP_TILT_FLUID_BASE_ID
        if (!tiltFluidRecords.containsKey(key)) {
            tiltFluidRecords[key] = TiltFluidComplicationConfig()
            persistTiltFluidRecords()
            refreshTelemetryNow()
        }
    }

    private fun updateTiltFluidConfig(
        context: Context?,
        instanceId: String,
        transform: (TiltFluidComplicationConfig) -> TiltFluidComplicationConfig
    ) {
        context?.applicationContext?.let { appContext = it }
        val key = instanceId.takeIf { it.isNotBlank() } ?: COMP_TILT_FLUID_BASE_ID
        val current = tiltFluidRecords[key] ?: TiltFluidComplicationConfig()
        val raw = transform(current)
        val sanitized = raw.copy(
            customFillPercent = raw.safeCustomFillPercent,
            sloshiness = raw.safeSloshiness,
            particleSize = raw.safeParticleSize,
            customLabel = raw.customLabel.take(TiltFluidComplicationConfig.MAX_LABEL_LENGTH)
        )
        tiltFluidRecords[key] = sanitized
        persistTiltFluidRecords(context ?: appContext)
        _snapshot.value = _snapshot.value.copy(tiltFluidConfigs = tiltFluidRecords.toMap())
    }

    fun setTiltFluidFillMode(context: Context?, instanceId: String, mode: TiltFluidFillMode) {
        updateTiltFluidConfig(context, instanceId) { it.copy(fillMode = mode) }
    }

    fun setTiltFluidCustomPercent(context: Context?, instanceId: String, percent: Int) {
        updateTiltFluidConfig(context, instanceId) { it.copy(customFillPercent = percent) }
    }

    fun setTiltFluidColorMode(context: Context?, instanceId: String, mode: TiltFluidColorMode) {
        updateTiltFluidConfig(context, instanceId) { it.copy(colorMode = mode) }
    }

    fun setTiltFluidCustomColor(context: Context?, instanceId: String, argb: Int) {
        updateTiltFluidConfig(context, instanceId) { it.copy(solidColorArgb = argb) }
    }

    fun setTiltFluidGradientColors(context: Context?, instanceId: String, topArgb: Int, bottomArgb: Int) {
        updateTiltFluidConfig(context, instanceId) {
            it.copy(gradientTopArgb = topArgb, gradientBottomArgb = bottomArgb)
        }
    }

    fun setTiltFluidSloshiness(context: Context?, instanceId: String, sloshiness: Float) {
        updateTiltFluidConfig(context, instanceId) { it.copy(sloshiness = sloshiness) }
    }

    fun setTiltFluidParticleSize(context: Context?, instanceId: String, particleSize: Float) {
        updateTiltFluidConfig(context, instanceId) { it.copy(particleSize = particleSize) }
    }

    fun setTiltFluidShowOverlayLabel(context: Context?, instanceId: String, show: Boolean) {
        updateTiltFluidConfig(context, instanceId) { it.copy(showLabel = show) }
    }

    fun setTiltFluidCustomLabel(context: Context?, instanceId: String, label: String) {
        updateTiltFluidConfig(context, instanceId) { it.copy(customLabel = label) }
    }

    fun ensureMultiInstanceInitialized(instanceId: String) {
        when (complicationBaseId(instanceId)) {
            COMP_COUNTDOWN_BASE_ID -> ensureCountdownInstanceInitialized(instanceId)
            COMP_TILE_GRID_BASE_ID -> ensureTileGridInstanceInitialized(instanceId)
            COMP_GRID_BASE_ID -> ensureComplicationGridInstanceInitialized(instanceId)
            COMP_NOTES_BASE_ID -> ensureNotesInstanceInitialized(instanceId)
            COMP_CHECKLIST_BASE_ID -> ensureChecklistInstanceInitialized(instanceId)
            COMP_APP_LAUNCHER_BASE_ID -> ensureAppLauncherInstanceInitialized(instanceId)
            COMP_HABIT_COUNTER_BASE_ID -> ensureHabitCounterInstanceInitialized(instanceId)
            COMP_GOAL_PROGRESS_BASE_ID -> ensureGoalProgressInstanceInitialized(instanceId)
            COMP_PHOTO_BASE_ID -> ensurePhotoInstanceInitialized(instanceId)
            COMP_TEXT_NAME_BASE_ID -> ensureTextNameInstanceInitialized(instanceId)
            COMP_CLIPBOARD_SNIPPET_BASE_ID -> ensureClipboardSnippetInstanceInitialized(instanceId)
            COMP_EXPANDABLE_ROW_BASE_ID -> ensureExpandableRowInstanceInitialized(instanceId)
            COMP_RANDOMIZER_BASE_ID -> ensureRandomizerInstanceInitialized(instanceId)
            COMP_NOTIFICATION_RADAR_BASE_ID -> ensureNotificationRadarInstanceInitialized(instanceId)
            COMP_TILT_FLUID_BASE_ID -> ensureTiltFluidInstanceInitialized(instanceId)
            COMP_TIMER_BASE_ID -> {
                if (instanceId != COMP_TIMER_BASE_ID && !extraTimerRecords.containsKey(instanceId)) {
                    extraTimerRecords[instanceId] = LocalTimerRecord()
                    persistExtraTimerRecords()
                    refreshTelemetryNow()
                }
            }
            COMP_STOPWATCH_BASE_ID -> {
                if (instanceId != COMP_STOPWATCH_BASE_ID && !extraStopwatchRecords.containsKey(instanceId)) {
                    extraStopwatchRecords[instanceId] = LocalStopwatchRecord()
                    persistStopwatchRecords()
                    refreshTelemetryNow()
                }
            }
        }
    }

    private fun isManagedPhotoPathReferencedElsewhere(path: String?, excludedInstanceId: String): Boolean {
        if (path.isNullOrBlank()) return false
        return photoRecords.any { (id, cfg) -> id != excludedInstanceId && cfg.imagePath == path }
    }

    private fun isManagedBadgePathReferencedElsewhere(path: String?, excludedInstanceId: String): Boolean {
        if (path.isNullOrBlank()) return false
        return textNameRecords.any { (id, cfg) -> id != excludedInstanceId && cfg.badgeImagePath == path }
    }

    /**
     * Resets [instanceId] to a brand-new, empty (unconfigured) default state for its complication
     * type, overwriting any stale previously stored data for that ID.
     */
    fun resetMultiInstanceToFreshEmpty(instanceId: String) {
        val key = instanceId.trim()
        if (key.isEmpty()) return
        when (complicationBaseId(key)) {
            COMP_COUNTDOWN_BASE_ID -> {
                val emptyRec = CountdownRecord(
                    eventName = "Countdown",
                    targetEpochMs = 0L,
                    startEpochMs = 0L
                )
                countdownRecords[key] = emptyRec
                if (key == COMP_COUNTDOWN_BASE_ID) {
                    eventName = emptyRec.eventName
                    eventTargetMs = 0L
                    eventStartMs = 0L
                }
                persistCountdownRecords()
            }
            COMP_TILE_GRID_BASE_ID -> {
                tileGridRecords[key] = TileGridComplicationConfig()
                persistTileGridRecords()
            }
            COMP_GRID_BASE_ID -> {
                compGridRecords[key] = ComplicationGridConfig()
                persistComplicationGridRecords()
            }
            COMP_NOTES_BASE_ID -> {
                notesRecords[key] = NotesComplicationConfig()
                persistNotesRecords()
            }
            COMP_CHECKLIST_BASE_ID -> {
                checklistRecords[key] = ChecklistComplicationConfig()
                persistChecklistRecords()
            }
            COMP_APP_LAUNCHER_BASE_ID -> {
                appLauncherRecords[key] = AppLauncherComplicationConfig()
                persistAppLauncherRecords()
            }
            COMP_HABIT_COUNTER_BASE_ID -> {
                habitCounterRecords[key] = HabitCounterComplicationConfig()
                persistHabitCounterRecords()
            }
            COMP_GOAL_PROGRESS_BASE_ID -> {
                goalProgressRecords[key] = GoalProgressComplicationConfig()
                persistGoalProgressRecords()
            }
            COMP_PHOTO_BASE_ID -> {
                val oldPath = photoRecords[key]?.imagePath
                photoRecords[key] = PhotoComplicationConfig()
                if (!oldPath.isNullOrBlank() && !isManagedPhotoPathReferencedElsewhere(oldPath, key)) {
                    DecorativeComplicationStorage.deleteInternalFileIfManaged(appContext, oldPath)
                }
                persistPhotoRecords()
            }
            COMP_TEXT_NAME_BASE_ID -> {
                val prev = textNameRecords[key]
                textNameRecords[key] = TextNameComplicationConfig()
                if (prev != null) {
                    if (!prev.badgeImagePath.isNullOrBlank() && !isManagedBadgePathReferencedElsewhere(prev.badgeImagePath, key)) {
                        DecorativeComplicationStorage.deleteInternalFileIfManaged(appContext, prev.badgeImagePath)
                    }
                    DecorativeComplicationStorage.deleteCustomFontIfUnused(
                        context = appContext,
                        path = prev.customFontPath,
                        activeReferencedPaths = activeCustomFontPaths()
                    )
                }
                persistTextNameRecords()
            }
            COMP_CLIPBOARD_SNIPPET_BASE_ID -> {
                clipboardCopiedJobs.remove(key)?.cancel()
                _clipboardCopiedIds.value = _clipboardCopiedIds.value - key
                clipboardSnippetRecords[key] = ClipboardSnippetComplicationConfig()
                persistClipboardSnippetRecords()
            }
            COMP_EXPANDABLE_ROW_BASE_ID -> {
                _expandedRowIds.value = _expandedRowIds.value - key
                if (_activeExpandedFolderId.value == key) {
                    _activeExpandedFolderId.value = _expandedRowIds.value.lastOrNull()
                }
                expandableRowRecords[key] = ExpandableRowComplicationConfig()
                persistExpandableRowRecords()
            }
            COMP_RANDOMIZER_BASE_ID -> {
                randomizerRecords[key] = RandomizerComplicationConfig()
                persistRandomizerRecords()
            }
            COMP_NOTIFICATION_RADAR_BASE_ID -> {
                notificationRadarRecords[key] = NotificationRadarComplicationConfig()
                persistNotificationRadarRecords()
            }
            COMP_TILT_FLUID_BASE_ID -> {
                tiltFluidRecords[key] = TiltFluidComplicationConfig()
                persistTiltFluidRecords()
            }
            COMP_TIMER_BASE_ID -> {
                if (key == COMP_TIMER_BASE_ID) {
                    configuredTimerDurationMs = 300_000L
                    localTimerTotalMs = 300_000L
                    localTimerRemainingMs = 300_000L
                    localTimerEndElapsedMs = 0L
                    localTimerRunning = false
                    localTimerFinishedAlerted = false
                    persistBaseTimerState()
                } else {
                    extraTimerRecords[key] = LocalTimerRecord()
                    persistExtraTimerRecords()
                }
            }
            COMP_STOPWATCH_BASE_ID -> {
                if (key == COMP_STOPWATCH_BASE_ID) {
                    localSwAccumulatedMs = 0L
                    localSwStartElapsedMs = 0L
                    localSwRunning = false
                    localSwLaps = emptyList()
                } else {
                    extraStopwatchRecords[key] = LocalStopwatchRecord()
                }
                persistStopwatchRecords()
            }
            else -> return
        }
        refreshTelemetryNow()
    }

    /**
     * Deep-copies the current complication configuration from [sourceId] into [targetId] so
     * previously shared QS/QQS/Landscape multi-instance complications can be cleanly detached
     * without losing existing user configuration.
     */
    fun cloneMultiInstanceData(sourceId: String, targetId: String) {
        val src = sourceId.trim()
        val dst = targetId.trim()
        if (src.isEmpty() || dst.isEmpty() || src == dst) return
        val baseId = complicationBaseId(dst)
        if (complicationBaseId(src) != baseId) return
        when (baseId) {
            COMP_COUNTDOWN_BASE_ID -> {
                val srcRec = countdownRecords[src] ?: if (src == COMP_COUNTDOWN_BASE_ID) {
                    CountdownRecord(eventName = eventName, targetEpochMs = eventTargetMs, startEpochMs = eventStartMs)
                } else {
                    CountdownRecord(eventName = "Countdown", targetEpochMs = 0L, startEpochMs = 0L)
                }
                countdownRecords[dst] = srcRec.copy()
                if (dst == COMP_COUNTDOWN_BASE_ID) {
                    eventName = srcRec.eventName
                    eventTargetMs = srcRec.targetEpochMs
                    eventStartMs = srcRec.startEpochMs
                }
                persistCountdownRecords()
            }
            COMP_TILE_GRID_BASE_ID -> {
                val srcCfg = tileGridRecords[src] ?: TileGridComplicationConfig()
                tileGridRecords[dst] = srcCfg.copy(slotTileIds = srcCfg.slotTileIds.toList())
                persistTileGridRecords()
            }
            COMP_GRID_BASE_ID -> {
                val srcCfg = compGridRecords[src] ?: ComplicationGridConfig()
                compGridRecords[dst] = srcCfg.copy(
                    slotComplicationIds = srcCfg.slotComplicationIds.toList(),
                    slotEnabled = srcCfg.slotEnabled.toList()
                )
                persistComplicationGridRecords()
            }
            COMP_NOTES_BASE_ID -> {
                val srcCfg = notesRecords[src] ?: NotesComplicationConfig()
                notesRecords[dst] = srcCfg.copy()
                persistNotesRecords()
            }
            COMP_CHECKLIST_BASE_ID -> {
                val srcCfg = checklistRecords[src] ?: ChecklistComplicationConfig()
                checklistRecords[dst] = srcCfg.copy(items = srcCfg.items.map { it.copy() })
                persistChecklistRecords()
            }
            COMP_APP_LAUNCHER_BASE_ID -> {
                val srcCfg = appLauncherRecords[src] ?: AppLauncherComplicationConfig()
                appLauncherRecords[dst] = srcCfg.copy(apps = srcCfg.apps.map { it.copy() })
                persistAppLauncherRecords()
            }
            COMP_HABIT_COUNTER_BASE_ID -> {
                val srcCfg = habitCounterRecords[src] ?: HabitCounterComplicationConfig()
                habitCounterRecords[dst] = srcCfg.copy()
                persistHabitCounterRecords()
            }
            COMP_GOAL_PROGRESS_BASE_ID -> {
                val srcCfg = goalProgressRecords[src] ?: GoalProgressComplicationConfig()
                goalProgressRecords[dst] = srcCfg.copy()
                persistGoalProgressRecords()
            }
            COMP_PHOTO_BASE_ID -> {
                val srcCfg = photoRecords[src] ?: PhotoComplicationConfig()
                photoRecords[dst] = srcCfg.copy()
                persistPhotoRecords()
            }
            COMP_TEXT_NAME_BASE_ID -> {
                val srcCfg = textNameRecords[src] ?: TextNameComplicationConfig()
                textNameRecords[dst] = srcCfg.copy()
                persistTextNameRecords()
            }
            COMP_CLIPBOARD_SNIPPET_BASE_ID -> {
                val srcCfg = clipboardSnippetRecords[src] ?: ClipboardSnippetComplicationConfig()
                clipboardSnippetRecords[dst] = srcCfg.copy()
                persistClipboardSnippetRecords()
            }
            COMP_EXPANDABLE_ROW_BASE_ID -> {
                val srcCfg = expandableRowRecords[src] ?: ExpandableRowComplicationConfig()
                expandableRowRecords[dst] = srcCfg.copy(
                    itemTileIds = srcCfg.itemTileIds.toList(),
                    stylesBySpan = srcCfg.stylesBySpan.toMap()
                )
                persistExpandableRowRecords()
            }
            COMP_RANDOMIZER_BASE_ID -> {
                val srcCfg = randomizerRecords[src] ?: RandomizerComplicationConfig()
                randomizerRecords[dst] = srcCfg.copy()
                persistRandomizerRecords()
            }
            COMP_NOTIFICATION_RADAR_BASE_ID -> {
                val srcCfg = notificationRadarRecords[src] ?: NotificationRadarComplicationConfig()
                notificationRadarRecords[dst] = srcCfg.copy(filterPackages = srcCfg.filterPackages.toList())
                persistNotificationRadarRecords()
            }
            COMP_TILT_FLUID_BASE_ID -> {
                val srcCfg = tiltFluidRecords[src] ?: TiltFluidComplicationConfig()
                tiltFluidRecords[dst] = srcCfg.copy()
                persistTiltFluidRecords()
            }
            COMP_TIMER_BASE_ID -> {
                val cloned = if (src == COMP_TIMER_BASE_ID) {
                    val rem = if (localTimerRunning) {
                        (localTimerEndElapsedMs - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
                    } else {
                        localTimerRemainingMs.coerceAtLeast(0L)
                    }
                    LocalTimerRecord(
                        configuredDurationMs = configuredTimerDurationMs,
                        totalMs = localTimerTotalMs,
                        remainingMs = rem,
                        endElapsedMs = 0L,
                        isRunning = false,
                        finishedAlerted = false
                    )
                } else {
                    val rec = extraTimerRecords[src] ?: LocalTimerRecord()
                    val rem = if (rec.isRunning) {
                        (rec.endElapsedMs - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
                    } else {
                        rec.remainingMs.coerceAtLeast(0L)
                    }
                    LocalTimerRecord(
                        configuredDurationMs = rec.configuredDurationMs,
                        totalMs = rec.totalMs,
                        remainingMs = rem,
                        endElapsedMs = 0L,
                        isRunning = false,
                        finishedAlerted = false
                    )
                }
                if (dst == COMP_TIMER_BASE_ID) {
                    configuredTimerDurationMs = cloned.configuredDurationMs
                    localTimerTotalMs = cloned.totalMs
                    localTimerRemainingMs = cloned.remainingMs
                    localTimerEndElapsedMs = 0L
                    localTimerRunning = false
                    localTimerFinishedAlerted = false
                    persistBaseTimerState()
                } else {
                    extraTimerRecords[dst] = cloned
                    persistExtraTimerRecords()
                }
            }
            COMP_STOPWATCH_BASE_ID -> {
                val cloned = if (src == COMP_STOPWATCH_BASE_ID) {
                    val elapsed = if (localSwRunning) {
                        localSwAccumulatedMs + (SystemClock.elapsedRealtime() - localSwStartElapsedMs).coerceAtLeast(0L)
                    } else {
                        localSwAccumulatedMs
                    }.coerceAtLeast(0L)
                    LocalStopwatchRecord(
                        accumulatedMs = elapsed,
                        startElapsedMs = 0L,
                        isRunning = false,
                        laps = localSwLaps.toList()
                    )
                } else {
                    val rec = extraStopwatchRecords[src] ?: LocalStopwatchRecord()
                    val elapsed = if (rec.isRunning) {
                        rec.accumulatedMs + (SystemClock.elapsedRealtime() - rec.startElapsedMs).coerceAtLeast(0L)
                    } else {
                        rec.accumulatedMs
                    }.coerceAtLeast(0L)
                    LocalStopwatchRecord(
                        accumulatedMs = elapsed,
                        startElapsedMs = 0L,
                        isRunning = false,
                        laps = rec.laps.toList()
                    )
                }
                if (dst == COMP_STOPWATCH_BASE_ID) {
                    localSwAccumulatedMs = cloned.accumulatedMs
                    localSwStartElapsedMs = 0L
                    localSwRunning = false
                    localSwLaps = cloned.laps
                } else {
                    extraStopwatchRecords[dst] = cloned
                }
                persistStopwatchRecords()
            }
            else -> return
        }
        refreshTelemetryNow()
    }

    fun deleteComplicationInstanceData(instanceId: String) {
        if (instanceId.isBlank()) return
        var changed = false
        if (instanceId != COMP_COUNTDOWN_BASE_ID && countdownRecords.remove(instanceId) != null) {
            persistCountdownRecords()
            changed = true
        }
        if (instanceId != COMP_TILE_GRID_BASE_ID && tileGridRecords.remove(instanceId) != null) {
            persistTileGridRecords()
            changed = true
        }
        if (instanceId != COMP_GRID_BASE_ID && compGridRecords.remove(instanceId) != null) {
            persistComplicationGridRecords()
            changed = true
        }
        if (instanceId != COMP_NOTES_BASE_ID && notesRecords.remove(instanceId) != null) {
            persistNotesRecords()
            changed = true
        }
        if (instanceId != COMP_CHECKLIST_BASE_ID && checklistRecords.remove(instanceId) != null) {
            persistChecklistRecords()
            changed = true
        }
        if (instanceId != COMP_APP_LAUNCHER_BASE_ID && appLauncherRecords.remove(instanceId) != null) {
            persistAppLauncherRecords()
            changed = true
        }
        if (instanceId != COMP_HABIT_COUNTER_BASE_ID && habitCounterRecords.remove(instanceId) != null) {
            persistHabitCounterRecords()
            changed = true
        }
        if (instanceId != COMP_GOAL_PROGRESS_BASE_ID && goalProgressRecords.remove(instanceId) != null) {
            persistGoalProgressRecords()
            changed = true
        }
        if (instanceId != COMP_PHOTO_BASE_ID) {
            val removedPhoto = photoRecords.remove(instanceId)
            if (removedPhoto != null) {
                if (!isManagedPhotoPathReferencedElsewhere(removedPhoto.imagePath, instanceId)) {
                    DecorativeComplicationStorage.deleteInternalFileIfManaged(appContext, removedPhoto.imagePath)
                }
                persistPhotoRecords()
                changed = true
            }
        }
        if (instanceId != COMP_TEXT_NAME_BASE_ID) {
            val removedText = textNameRecords.remove(instanceId)
            if (removedText != null) {
                if (!isManagedBadgePathReferencedElsewhere(removedText.badgeImagePath, instanceId)) {
                    DecorativeComplicationStorage.deleteInternalFileIfManaged(appContext, removedText.badgeImagePath)
                }
                DecorativeComplicationStorage.deleteCustomFontIfUnused(
                    context = appContext,
                    path = removedText.customFontPath,
                    activeReferencedPaths = activeCustomFontPaths()
                )
                persistTextNameRecords()
                changed = true
            }
        }
        if (instanceId != COMP_CLIPBOARD_SNIPPET_BASE_ID && clipboardSnippetRecords.remove(instanceId) != null) {
            clipboardCopiedJobs.remove(instanceId)?.cancel()
            _clipboardCopiedIds.value = _clipboardCopiedIds.value - instanceId
            persistClipboardSnippetRecords()
            changed = true
        }
        if (instanceId != COMP_EXPANDABLE_ROW_BASE_ID && expandableRowRecords.remove(instanceId) != null) {
            _expandedRowIds.value = _expandedRowIds.value - instanceId
            if (_activeExpandedFolderId.value == instanceId) {
                _activeExpandedFolderId.value = _expandedRowIds.value.lastOrNull()
            }
            persistExpandableRowRecords()
            changed = true
        }
        if (instanceId != COMP_RANDOMIZER_BASE_ID && randomizerRecords.remove(instanceId) != null) {
            persistRandomizerRecords()
            changed = true
        }
        if (instanceId != COMP_NOTIFICATION_RADAR_BASE_ID && notificationRadarRecords.remove(instanceId) != null) {
            persistNotificationRadarRecords()
            changed = true
        }
        if (instanceId != COMP_TILT_FLUID_BASE_ID && tiltFluidRecords.remove(instanceId) != null) {
            persistTiltFluidRecords()
            changed = true
        }
        if (instanceId != COMP_TIMER_BASE_ID && extraTimerRecords.remove(instanceId) != null) {
            persistExtraTimerRecords()
            changed = true
        }
        if (instanceId != COMP_STOPWATCH_BASE_ID && extraStopwatchRecords.remove(instanceId) != null) {
            persistStopwatchRecords()
            changed = true
        }
        if (changed) {
            refreshTelemetryNow()
        }
    }

    // =========================================================================
    // 6. Signal Quality Index (Wi-Fi / Cellular)
    // =========================================================================

    @Suppress("DEPRECATION")
    private fun sampleSignalQuality(ctx: Context): SignalQualityState {
        return try {
            val cm = ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            val network = cm?.activeNetwork
            val caps = if (network != null) cm.getNetworkCapabilities(network) else null

            if (caps == null) {
                return SignalQualityState(
                    isConnected = false,
                    transportLabel = "Offline",
                    networkTypeShort = "Offline",
                    strengthPct = 0,
                    progress = 0f,
                    qualityLabel = "Disconnected",
                    detailedSubtitle = "No Network"
                )
            }

            if (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
                val wm = ctx.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
                val wifiInfo: WifiInfo? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    (caps.transportInfo as? WifiInfo) ?: wm?.connectionInfo
                } else {
                    wm?.connectionInfo
                }
                val rssi = wifiInfo?.rssi?.takeIf { it > -127 && it < 0 } ?: -62
                val pct = ((rssi - (-100)).toFloat() / ((-45) - (-100)).toFloat() * 100f)
                    .roundToInt()
                    .coerceIn(0, 100)
                val standard = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    when (wifiInfo?.wifiStandard) {
                        ScanResult.WIFI_STANDARD_11BE -> "Wi-Fi 7"
                        ScanResult.WIFI_STANDARD_11AX -> "Wi-Fi 6"
                        ScanResult.WIFI_STANDARD_11AC -> "Wi-Fi 5"
                        ScanResult.WIFI_STANDARD_11N -> "Wi-Fi 4"
                        else -> "Wi-Fi"
                    }
                } else {
                    "Wi-Fi"
                }
                val linkMbps = wifiInfo?.linkSpeed?.takeIf { it > 0 }
                val freqMhz = wifiInfo?.frequency?.takeIf { it > 0 }
                val quality = when {
                    pct >= 80 -> "Excellent"
                    pct >= 60 -> "Good"
                    pct >= 35 -> "Fair"
                    else -> "Weak"
                }
                return SignalQualityState(
                    isConnected = true,
                    transportLabel = standard,
                    networkTypeShort = standard,
                    strengthPct = pct,
                    progress = pct / 100f,
                    rssiDbm = rssi,
                    linkSpeedMbps = linkMbps,
                    frequencyMhz = freqMhz,
                    qualityLabel = quality,
                    detailedSubtitle = "$standard • $pct%"
                )
            }

            if (caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)) {
                val tm = ctx.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
                var pct = 75
                var dbm: Int? = null
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    try {
                        val sig = tm?.signalStrength
                        if (sig != null) {
                            val cellStrength = sig.cellSignalStrengths.firstOrNull()
                            val rawDbm = cellStrength?.dbm
                            if (rawDbm != null && rawDbm in -140..-35) {
                                dbm = rawDbm
                                pct = ((rawDbm - (-125)).toFloat() / ((-65) - (-125)).toFloat() * 100f)
                                    .roundToInt()
                                    .coerceIn(5, 100)
                            } else {
                                pct = ((sig.level.coerceIn(0, 4) / 4f) * 100f).roundToInt()
                            }
                        }
                    } catch (_: Throwable) {}
                }
                val genLabel = try {
                    when (tm?.dataNetworkType) {
                        TelephonyManager.NETWORK_TYPE_NR -> "5G"
                        TelephonyManager.NETWORK_TYPE_LTE -> "4G LTE"
                        TelephonyManager.NETWORK_TYPE_HSPAP,
                        TelephonyManager.NETWORK_TYPE_HSPA,
                        TelephonyManager.NETWORK_TYPE_UMTS -> "3G"
                        TelephonyManager.NETWORK_TYPE_EDGE,
                        TelephonyManager.NETWORK_TYPE_GPRS -> "2G"
                        else -> "Cellular"
                    }
                } catch (_: SecurityException) {
                    if (caps.linkDownstreamBandwidthKbps >= 50_000) "5G" else "4G"
                } catch (_: Throwable) {
                    "Cellular"
                }
                val shortType = if (genLabel == "4G LTE") "LTE" else genLabel
                val downMbps = (caps.linkDownstreamBandwidthKbps / 1000).takeIf { it > 0 }
                val quality = when {
                    pct >= 80 -> "Excellent"
                    pct >= 60 -> "Good"
                    pct >= 35 -> "Fair"
                    else -> "Weak"
                }
                return SignalQualityState(
                    isConnected = true,
                    transportLabel = genLabel,
                    networkTypeShort = shortType,
                    strengthPct = pct,
                    progress = pct / 100f,
                    rssiDbm = dbm,
                    linkSpeedMbps = downMbps,
                    frequencyMhz = null,
                    qualityLabel = quality,
                    detailedSubtitle = "$shortType • $pct%"
                )
            }

            // Ethernet / VPN / Other
            val downMbps = (caps.linkDownstreamBandwidthKbps / 1000).takeIf { it > 0 }
            SignalQualityState(
                isConnected = true,
                transportLabel = "Connected",
                networkTypeShort = "Online",
                strengthPct = 100,
                progress = 1f,
                linkSpeedMbps = downMbps,
                qualityLabel = "Connected",
                detailedSubtitle = "Online • 100%"
            )
        } catch (_: Throwable) {
            SignalQualityState()
        }
    }

    // =========================================================================
    // 7. Active Download Progress (DownloadManager + NotificationListener)
    // =========================================================================

    fun updateNotificationDownloads(entries: List<ActiveDownloadEntry>) {
        if (notificationDownloads == entries) return
        notificationDownloads = entries
        entries.firstOrNull { it.contentIntent != null }?.let {
            lastDownloadContentIntent = it.contentIntent
        }
        entries.firstOrNull { !it.packageName.isNullOrBlank() }?.let {
            lastDownloadPackageName = it.packageName
        }
        if (shouldSampleFullTelemetry()) {
            refreshTelemetryNow()
        } else {
            val ctx = appContext
            if (ctx != null) {
                val cur = _snapshot.value
                val downloadsState = sampleDownloadProgress(ctx, 0L)
                _snapshot.value = cur.copy(downloads = downloadsState)
            }
        }
    }

    /**
     * Opens the app currently performing a download (via notification contentIntent or package launcher),
     * falling back to the last seen downloader package/intent, then DownloadManager's Downloads view,
     * and finally the Download micro window if nothing else is available.
     */
    fun openActiveDownloadApp(context: Context): Boolean {
        val activeEntries = _snapshot.value.downloads.entries + notificationDownloads
        val activeIntent = activeEntries.firstOrNull { it.contentIntent != null }?.contentIntent
            ?: lastDownloadContentIntent
        if (activeIntent != null) {
            try {
                activeIntent.send()
                QuickPanelAccessibilityService.hideCustomPanel()
                QuickSettingsOverlayService.instance?.hideOverlayPanelSmoothly()
                return true
            } catch (_: Throwable) {
            }
        }

        val activePkg = activeEntries.firstOrNull { !it.packageName.isNullOrBlank() }?.packageName
            ?: lastDownloadPackageName
        if (!activePkg.isNullOrBlank()) {
            try {
                val launchIntent = context.packageManager.getLaunchIntentForPackage(activePkg)
                if (launchIntent != null) {
                    launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(launchIntent)
                    QuickPanelAccessibilityService.hideCustomPanel()
                    QuickSettingsOverlayService.instance?.hideOverlayPanelSmoothly()
                    return true
                }
            } catch (_: Throwable) {
            }
        }

        try {
            val dmIntent = Intent(DownloadManager.ACTION_VIEW_DOWNLOADS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(dmIntent)
            QuickPanelAccessibilityService.hideCustomPanel()
            QuickSettingsOverlayService.instance?.hideOverlayPanelSmoothly()
            return true
        } catch (_: Throwable) {
        }

        openMicroWindow(ComplicationMicroWindowType.DOWNLOAD_PROGRESS)
        return false
    }

    private fun sampleDownloadProgress(ctx: Context, currentRxBps: Long): DownloadProgressState {
        val dmEntries = queryDownloadManagerEntries(ctx)
        val notifEntries = notificationDownloads
        val combined = (dmEntries + notifEntries).distinctBy { it.title to it.isFromDownloadManager }

        if (combined.isEmpty()) {
            prevDmDownloadedBytes = -1L
            prevDmSampleTimeMs = -1L
            return DownloadProgressState(
                entries = emptyList(),
                isDownloading = false,
                overallProgress = 0f,
                totalSpeedBytesPerSec = 0L,
                compactSubline = "Idle",
                detailedSubtitle = "No downloads"
            )
        }

        val determinate = combined.filter { !it.isIndeterminate && it.progressFraction >= 0f }
        val overallProgress = if (determinate.isNotEmpty()) {
            determinate.map { it.progressFraction }.average().toFloat().coerceIn(0f, 1f)
        } else {
            0.35f
        }

        val explicitSpeed = combined.maxOfOrNull { it.speedBytesPerSec } ?: 0L
        val effectiveSpeed = if (explicitSpeed > 0L) explicitSpeed else currentRxBps
        val pct = (overallProgress * 100f).roundToInt().coerceIn(0, 100)

        val compactSubline = when {
            effectiveSpeed >= 1024L -> formatCompactSpeed(effectiveSpeed)
            determinate.isNotEmpty() -> "$pct%"
            else -> "Active"
        }
        val firstTitle = combined.firstOrNull()?.title?.take(14) ?: "Downloading"
        val detailedSubtitle = if (effectiveSpeed >= 1024L) {
            "$pct% • ${formatCompactSpeed(effectiveSpeed)}"
        } else {
            "$firstTitle ($pct%)"
        }

        return DownloadProgressState(
            entries = combined,
            isDownloading = true,
            overallProgress = overallProgress,
            totalSpeedBytesPerSec = effectiveSpeed,
            compactSubline = compactSubline,
            detailedSubtitle = detailedSubtitle
        )
    }

    private fun queryDownloadManagerEntries(ctx: Context): List<ActiveDownloadEntry> {
        return try {
            val dm = ctx.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager ?: return emptyList()
            val query = DownloadManager.Query().setFilterByStatus(
                DownloadManager.STATUS_RUNNING or DownloadManager.STATUS_PENDING or DownloadManager.STATUS_PAUSED
            )
            val entries = mutableListOf<ActiveDownloadEntry>()
            var totalDownloadedSum = 0L
            dm.query(query)?.use { cursor ->
                val idxId = cursor.getColumnIndex(DownloadManager.COLUMN_ID)
                val idxTitle = cursor.getColumnIndex(DownloadManager.COLUMN_TITLE)
                val idxBytes = cursor.getColumnIndex(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR)
                val idxTotal = cursor.getColumnIndex(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)
                val idxStatus = cursor.getColumnIndex(DownloadManager.COLUMN_STATUS)
                while (cursor.moveToNext()) {
                    val id = if (idxId >= 0) cursor.getLong(idxId) else 0L
                    val title = (if (idxTitle >= 0) cursor.getString(idxTitle) else null)?.ifBlank { "System Download" }
                        ?: "System Download"
                    val downloaded = if (idxBytes >= 0) cursor.getLong(idxBytes).coerceAtLeast(0L) else 0L
                    val total = if (idxTotal >= 0) cursor.getLong(idxTotal) else -1L
                    val status = if (idxStatus >= 0) cursor.getInt(idxStatus) else DownloadManager.STATUS_RUNNING
                    totalDownloadedSum += downloaded
                    val isIndet = total <= 0L
                    val frac = if (!isIndet) (downloaded.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0.5f
                    val statusText = when (status) {
                        DownloadManager.STATUS_PAUSED -> "Paused"
                        DownloadManager.STATUS_PENDING -> "Queued"
                        else -> if (!isIndet) "${(frac * 100).roundToInt()}%" else "Downloading"
                    }
                    entries.add(
                        ActiveDownloadEntry(
                            id = "dm_$id",
                            title = title,
                            subtitle = statusText,
                            progressFraction = frac,
                            isIndeterminate = isIndet,
                            speedBytesPerSec = 0L,
                            speedText = "",
                            isFromDownloadManager = true
                        )
                    )
                }
            }
            val now = SystemClock.elapsedRealtime()
            if (entries.isNotEmpty() && prevDmSampleTimeMs > 0L && now > prevDmSampleTimeMs && prevDmDownloadedBytes >= 0L) {
                val dt = (now - prevDmSampleTimeMs).coerceAtLeast(100L)
                val deltaBytes = (totalDownloadedSum - prevDmDownloadedBytes).coerceAtLeast(0L)
                val bps = ((deltaBytes * 1000.0) / dt).toLong()
                if (bps > 0L) {
                    val spdText = formatCompactSpeed(bps)
                    val first = entries[0]
                    entries[0] = first.copy(speedBytesPerSec = bps, speedText = spdText)
                }
            }
            prevDmDownloadedBytes = totalDownloadedSum
            prevDmSampleTimeMs = now
            entries
        } catch (_: Throwable) {
            emptyList()
        }
    }

    // =========================================================================
    // 8. Ambient Light (Lux Meter)
    // =========================================================================

    private fun buildLuxState(ctx: Context): LuxMeterState {
        val isAutoBright = try {
            Settings.System.getInt(
                ctx.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS_MODE,
                Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
            ) == Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC
        } catch (_: Throwable) {
            false
        }

        if (!luxSensorAvailable) {
            return LuxMeterState(
                lux = 0f,
                hasSensor = false,
                sensorName = "No Light Sensor",
                maxRange = 0f,
                maxScaleLux = luxMaxScale,
                brightnessPct = 0,
                progress = 0f,
                conditionLabel = "Unavailable",
                compactSubline = "N/A",
                detailedSubtitle = "No Light Sensor",
                isAutoBrightnessEnabled = isAutoBright
            )
        }

        val lux = if (hasLuxReading) currentLux.coerceAtLeast(0f) else 0f
        val maxLog = log10(luxMaxScale.toDouble() + 1.0).coerceAtLeast(1.0)
        val frac = if (lux <= 0f) 0f else (log10(lux.toDouble() + 1.0) / maxLog).toFloat().coerceIn(0f, 1f)
        val pct = (frac * 100f).roundToInt().coerceIn(0, 100)

        val condition = when {
            lux < 10f -> "Dark"
            lux < 80f -> "Dim"
            lux < 400f -> "Indoor"
            lux < 2_000f -> "Bright"
            lux < 10_000f -> "Daylight"
            else -> "Sunlight"
        }

        val compact = when {
            lux < 1000f -> "${lux.roundToInt()} lx"
            else -> String.format(Locale.US, "%.1fk", lux / 1000f)
        }

        return LuxMeterState(
            lux = lux,
            hasSensor = true,
            sensorName = luxSensorName,
            maxRange = luxSensorMaxRange,
            maxScaleLux = luxMaxScale,
            brightnessPct = pct,
            progress = frac,
            conditionLabel = condition,
            compactSubline = compact,
            detailedSubtitle = "$compact • $condition",
            isAutoBrightnessEnabled = isAutoBright
        )
    }

    fun setLuxMaxScale(maxLux: Float) {
        luxMaxScale = maxLux.coerceIn(500f, 100_000f)
        appContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)?.edit()
            ?.putFloat(KEY_LUX_MAX_SCALE, luxMaxScale)
            ?.apply()
        refreshTelemetryNow()
    }

    // =========================================================================
    // Micro Window Control
    // =========================================================================

    fun opensMicroWindowOnLongClick(tileId: String): Boolean {
        return complicationBaseId(tileId) in setOf(
            "comp_cpu",
            "comp_ram",
            "comp_net_speed",
            "comp_timer",
            "comp_stopwatch",
            "comp_media_progress",
            "comp_countdown",
            "comp_signal",
            "comp_download",
            "comp_lux",
            "comp_brightness",
            "comp_volume",
            "comp_battery",
            "comp_storage",
            "comp_bt_battery",
            "comp_visualizer",
            COMP_NOTES_BASE_ID,
            COMP_CHECKLIST_BASE_ID,
            COMP_APP_LAUNCHER_BASE_ID,
            COMP_HABIT_COUNTER_BASE_ID,
            COMP_GOAL_PROGRESS_BASE_ID,
            COMP_PHOTO_BASE_ID,
            COMP_TEXT_NAME_BASE_ID,
            COMP_CLIPBOARD_SNIPPET_BASE_ID,
            COMP_EXPANDABLE_ROW_BASE_ID,
            COMP_RANDOMIZER_BASE_ID,
            COMP_NOTIFICATION_RADAR_BASE_ID,
            COMP_TILT_FLUID_BASE_ID
        )
    }

    fun openMicroWindowForTile(tileId: String): Boolean {
        val baseId = complicationBaseId(tileId)
        val type = when (baseId) {
            "comp_cpu" -> ComplicationMicroWindowType.CPU_MONITOR
            "comp_ram" -> ComplicationMicroWindowType.RAM_MONITOR
            "comp_net_speed" -> ComplicationMicroWindowType.NETWORK_SPEED
            "comp_timer" -> ComplicationMicroWindowType.TIMER
            "comp_stopwatch" -> ComplicationMicroWindowType.STOPWATCH
            "comp_media_progress" -> ComplicationMicroWindowType.MEDIA_PROGRESS
            "comp_countdown" -> ComplicationMicroWindowType.EVENT_COUNTDOWN
            "comp_signal" -> ComplicationMicroWindowType.SIGNAL_QUALITY
            "comp_download" -> ComplicationMicroWindowType.DOWNLOAD_PROGRESS
            "comp_lux" -> ComplicationMicroWindowType.LUX_METER
            "comp_brightness" -> ComplicationMicroWindowType.BRIGHTNESS_SLIDER
            "comp_volume" -> ComplicationMicroWindowType.VOLUME_SLIDER
            "comp_battery" -> ComplicationMicroWindowType.BATTERY_INFO
            "comp_storage" -> ComplicationMicroWindowType.STORAGE_INFO
            "comp_bt_battery" -> ComplicationMicroWindowType.BLUETOOTH_DEVICE
            "comp_visualizer" -> ComplicationMicroWindowType.MEDIA_PROGRESS
            COMP_NOTES_BASE_ID -> ComplicationMicroWindowType.NOTES
            COMP_CHECKLIST_BASE_ID -> ComplicationMicroWindowType.CHECKLIST
            COMP_APP_LAUNCHER_BASE_ID -> ComplicationMicroWindowType.APP_LAUNCHER
            COMP_HABIT_COUNTER_BASE_ID -> ComplicationMicroWindowType.HABIT_COUNTER
            COMP_GOAL_PROGRESS_BASE_ID -> ComplicationMicroWindowType.GOAL_PROGRESS
            COMP_PHOTO_BASE_ID -> ComplicationMicroWindowType.PHOTO
            COMP_TEXT_NAME_BASE_ID -> ComplicationMicroWindowType.TEXT_NAME
            COMP_CLIPBOARD_SNIPPET_BASE_ID -> ComplicationMicroWindowType.CLIPBOARD_SNIPPET
            COMP_EXPANDABLE_ROW_BASE_ID -> ComplicationMicroWindowType.EXPANDABLE_ROW
            COMP_RANDOMIZER_BASE_ID -> ComplicationMicroWindowType.RANDOMIZER
            COMP_NOTIFICATION_RADAR_BASE_ID -> ComplicationMicroWindowType.NOTIFICATION_RADAR
            COMP_TILT_FLUID_BASE_ID -> ComplicationMicroWindowType.TILT_FLUID
            else -> null
        } ?: return false
        _activeMicroWindowTileId.value = tileId
        _activeMicroWindow.value = type
        if (type == ComplicationMicroWindowType.CLIPBOARD_SNIPPET) {
            appContext?.let { captureSystemClipboard(it) }
        }
        refreshTelemetryNow()
        return true
    }

    fun openMicroWindow(type: ComplicationMicroWindowType, tileId: String? = null) {
        _activeMicroWindowTileId.value = tileId
        _activeMicroWindow.value = type
        if (type == ComplicationMicroWindowType.CLIPBOARD_SNIPPET) {
            appContext?.let { captureSystemClipboard(it) }
        }
        refreshTelemetryNow()
    }

    fun closeMicroWindow() {
        _activeMicroWindow.value = null
        _activeMicroWindowTileId.value = null
    }

    fun getActiveMediaState(): MediaState? = MediaSessionManagerHelper.mediaState.value

    fun exportBackupJson(context: Context): org.json.JSONObject {
        val appCtx = context.applicationContext
        init(appCtx)
        val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val json = org.json.JSONObject()
        json.put(KEY_EVENT_NAME, prefs.getString(KEY_EVENT_NAME, eventName) ?: eventName)
        json.put(KEY_EVENT_TARGET_MS, prefs.getLong(KEY_EVENT_TARGET_MS, eventTargetMs))
        json.put(KEY_EVENT_START_MS, prefs.getLong(KEY_EVENT_START_MS, eventStartMs))
        prefs.getString(KEY_EVENT_INSTANCES_JSON, null)?.let { json.put(KEY_EVENT_INSTANCES_JSON, it) }
        json.put(KEY_TIMER_DURATION_MS, prefs.getLong(KEY_TIMER_DURATION_MS, configuredTimerDurationMs))
        prefs.getString(KEY_TIMER_BASE_STATE_JSON, null)?.let { json.put(KEY_TIMER_BASE_STATE_JSON, it) }
        prefs.getString(KEY_TIMER_INSTANCES_JSON, null)?.let { json.put(KEY_TIMER_INSTANCES_JSON, it) }
        json.put(KEY_STOPWATCH_STATE_JSON, serializeStopwatchStateJson().toString())
        prefs.getString(KEY_TILE_GRID_INSTANCES_JSON, null)?.let { json.put(KEY_TILE_GRID_INSTANCES_JSON, it) }
        prefs.getString(KEY_COMP_GRID_INSTANCES_JSON, null)?.let { json.put(KEY_COMP_GRID_INSTANCES_JSON, it) }
        prefs.getString(KEY_NOTES_INSTANCES_JSON, null)?.let { json.put(KEY_NOTES_INSTANCES_JSON, it) }
        prefs.getString(KEY_CHECKLIST_INSTANCES_JSON, null)?.let { json.put(KEY_CHECKLIST_INSTANCES_JSON, it) }
        prefs.getString(KEY_APP_LAUNCHER_INSTANCES_JSON, null)?.let { json.put(KEY_APP_LAUNCHER_INSTANCES_JSON, it) }
        prefs.getString(KEY_HABIT_COUNTER_INSTANCES_JSON, null)?.let { json.put(KEY_HABIT_COUNTER_INSTANCES_JSON, it) }
        prefs.getString(KEY_GOAL_PROGRESS_INSTANCES_JSON, null)?.let { json.put(KEY_GOAL_PROGRESS_INSTANCES_JSON, it) }
        prefs.getString(KEY_PHOTO_INSTANCES_JSON, null)?.let { json.put(KEY_PHOTO_INSTANCES_JSON, it) }
        prefs.getString(KEY_TEXT_NAME_INSTANCES_JSON, null)?.let { json.put(KEY_TEXT_NAME_INSTANCES_JSON, it) }
        prefs.getString(KEY_CLIPBOARD_SNIPPET_INSTANCES_JSON, null)?.let { json.put(KEY_CLIPBOARD_SNIPPET_INSTANCES_JSON, it) }
        prefs.getString(KEY_CLIPBOARD_HISTORY_JSON, null)?.let { json.put(KEY_CLIPBOARD_HISTORY_JSON, it) }
        prefs.getString(KEY_EXPANDABLE_ROW_INSTANCES_JSON, null)?.let { json.put(KEY_EXPANDABLE_ROW_INSTANCES_JSON, it) }
        prefs.getString(KEY_RANDOMIZER_INSTANCES_JSON, null)?.let { json.put(KEY_RANDOMIZER_INSTANCES_JSON, it) }
        prefs.getString(KEY_NOTIFICATION_RADAR_INSTANCES_JSON, null)?.let { json.put(KEY_NOTIFICATION_RADAR_INSTANCES_JSON, it) }
        prefs.getString(KEY_TILT_FLUID_INSTANCES_JSON, null)?.let { json.put(KEY_TILT_FLUID_INSTANCES_JSON, it) }
        json.put(KEY_NET_SCALE_MBPS, prefs.getInt(KEY_NET_SCALE_MBPS, configuredScaleMbps))
        json.put(KEY_LUX_MAX_SCALE, prefs.getFloat(KEY_LUX_MAX_SCALE, luxMaxScale).toDouble())
        prefs.getString(KEY_DAILY_NOTIF_DATE, null)?.takeIf { it.isNotBlank() }?.let {
            json.put(KEY_DAILY_NOTIF_DATE, it)
        }
        if (prefs.contains(KEY_DAILY_NOTIF_COUNT)) {
            json.put(KEY_DAILY_NOTIF_COUNT, prefs.getInt(KEY_DAILY_NOTIF_COUNT, 0).coerceAtLeast(0))
        }
        return json
    }

    fun importBackupJson(context: Context, json: org.json.JSONObject) {
        val appCtx = context.applicationContext
        appContext = appCtx
        val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val prevDailyNotifDate = prefs.getString(KEY_DAILY_NOTIF_DATE, null)
        val prevDailyNotifCount = if (prefs.contains(KEY_DAILY_NOTIF_COUNT)) {
            prefs.getInt(KEY_DAILY_NOTIF_COUNT, 0).coerceAtLeast(0)
        } else {
            null
        }
        val editor = prefs.edit().clear()

        val name = json.optString(KEY_EVENT_NAME, "").trim().ifBlank { "Target Event" }
        editor.putString(KEY_EVENT_NAME, name)
        if (json.has(KEY_EVENT_TARGET_MS) && !json.isNull(KEY_EVENT_TARGET_MS)) {
            editor.putLong(KEY_EVENT_TARGET_MS, json.optLong(KEY_EVENT_TARGET_MS, 0L))
        }
        if (json.has(KEY_EVENT_START_MS) && !json.isNull(KEY_EVENT_START_MS)) {
            editor.putLong(KEY_EVENT_START_MS, json.optLong(KEY_EVENT_START_MS, 0L))
        }
        if (json.has(KEY_EVENT_INSTANCES_JSON) && !json.isNull(KEY_EVENT_INSTANCES_JSON)) {
            editor.putString(KEY_EVENT_INSTANCES_JSON, json.optString(KEY_EVENT_INSTANCES_JSON, ""))
        }
        if (json.has(KEY_TIMER_DURATION_MS) && !json.isNull(KEY_TIMER_DURATION_MS)) {
            editor.putLong(
                KEY_TIMER_DURATION_MS,
                json.optLong(KEY_TIMER_DURATION_MS, 300_000L).coerceIn(10_000L, 36_000_000L)
            )
        }
        if (json.has(KEY_TIMER_BASE_STATE_JSON) && !json.isNull(KEY_TIMER_BASE_STATE_JSON)) {
            editor.putString(KEY_TIMER_BASE_STATE_JSON, json.optString(KEY_TIMER_BASE_STATE_JSON, ""))
        }
        if (json.has(KEY_TIMER_INSTANCES_JSON) && !json.isNull(KEY_TIMER_INSTANCES_JSON)) {
            editor.putString(KEY_TIMER_INSTANCES_JSON, json.optString(KEY_TIMER_INSTANCES_JSON, ""))
        }
        if (json.has(KEY_STOPWATCH_STATE_JSON) && !json.isNull(KEY_STOPWATCH_STATE_JSON)) {
            editor.putString(KEY_STOPWATCH_STATE_JSON, json.optString(KEY_STOPWATCH_STATE_JSON, ""))
        }
        if (json.has(KEY_TILE_GRID_INSTANCES_JSON) && !json.isNull(KEY_TILE_GRID_INSTANCES_JSON)) {
            editor.putString(KEY_TILE_GRID_INSTANCES_JSON, json.optString(KEY_TILE_GRID_INSTANCES_JSON, ""))
        }
        if (json.has(KEY_COMP_GRID_INSTANCES_JSON) && !json.isNull(KEY_COMP_GRID_INSTANCES_JSON)) {
            editor.putString(KEY_COMP_GRID_INSTANCES_JSON, json.optString(KEY_COMP_GRID_INSTANCES_JSON, ""))
        }
        if (json.has(KEY_NOTES_INSTANCES_JSON) && !json.isNull(KEY_NOTES_INSTANCES_JSON)) {
            editor.putString(KEY_NOTES_INSTANCES_JSON, json.optString(KEY_NOTES_INSTANCES_JSON, ""))
        }
        if (json.has(KEY_CHECKLIST_INSTANCES_JSON) && !json.isNull(KEY_CHECKLIST_INSTANCES_JSON)) {
            editor.putString(KEY_CHECKLIST_INSTANCES_JSON, json.optString(KEY_CHECKLIST_INSTANCES_JSON, ""))
        }
        if (json.has(KEY_APP_LAUNCHER_INSTANCES_JSON) && !json.isNull(KEY_APP_LAUNCHER_INSTANCES_JSON)) {
            editor.putString(KEY_APP_LAUNCHER_INSTANCES_JSON, json.optString(KEY_APP_LAUNCHER_INSTANCES_JSON, ""))
        }
        if (json.has(KEY_HABIT_COUNTER_INSTANCES_JSON) && !json.isNull(KEY_HABIT_COUNTER_INSTANCES_JSON)) {
            editor.putString(KEY_HABIT_COUNTER_INSTANCES_JSON, json.optString(KEY_HABIT_COUNTER_INSTANCES_JSON, ""))
        }
        if (json.has(KEY_GOAL_PROGRESS_INSTANCES_JSON) && !json.isNull(KEY_GOAL_PROGRESS_INSTANCES_JSON)) {
            editor.putString(KEY_GOAL_PROGRESS_INSTANCES_JSON, json.optString(KEY_GOAL_PROGRESS_INSTANCES_JSON, ""))
        }
        if (json.has(KEY_PHOTO_INSTANCES_JSON) && !json.isNull(KEY_PHOTO_INSTANCES_JSON)) {
            editor.putString(KEY_PHOTO_INSTANCES_JSON, json.optString(KEY_PHOTO_INSTANCES_JSON, ""))
        }
        if (json.has(KEY_TEXT_NAME_INSTANCES_JSON) && !json.isNull(KEY_TEXT_NAME_INSTANCES_JSON)) {
            editor.putString(KEY_TEXT_NAME_INSTANCES_JSON, json.optString(KEY_TEXT_NAME_INSTANCES_JSON, ""))
        }
        if (json.has(KEY_CLIPBOARD_SNIPPET_INSTANCES_JSON) && !json.isNull(KEY_CLIPBOARD_SNIPPET_INSTANCES_JSON)) {
            editor.putString(KEY_CLIPBOARD_SNIPPET_INSTANCES_JSON, json.optString(KEY_CLIPBOARD_SNIPPET_INSTANCES_JSON, ""))
        }
        if (json.has(KEY_CLIPBOARD_HISTORY_JSON) && !json.isNull(KEY_CLIPBOARD_HISTORY_JSON)) {
            editor.putString(KEY_CLIPBOARD_HISTORY_JSON, json.optString(KEY_CLIPBOARD_HISTORY_JSON, ""))
        }
        if (json.has(KEY_EXPANDABLE_ROW_INSTANCES_JSON) && !json.isNull(KEY_EXPANDABLE_ROW_INSTANCES_JSON)) {
            editor.putString(KEY_EXPANDABLE_ROW_INSTANCES_JSON, json.optString(KEY_EXPANDABLE_ROW_INSTANCES_JSON, ""))
        }
        if (json.has(KEY_RANDOMIZER_INSTANCES_JSON) && !json.isNull(KEY_RANDOMIZER_INSTANCES_JSON)) {
            editor.putString(KEY_RANDOMIZER_INSTANCES_JSON, json.optString(KEY_RANDOMIZER_INSTANCES_JSON, ""))
        }
        if (json.has(KEY_NOTIFICATION_RADAR_INSTANCES_JSON) && !json.isNull(KEY_NOTIFICATION_RADAR_INSTANCES_JSON)) {
            editor.putString(KEY_NOTIFICATION_RADAR_INSTANCES_JSON, json.optString(KEY_NOTIFICATION_RADAR_INSTANCES_JSON, ""))
        }
        if (json.has(KEY_TILT_FLUID_INSTANCES_JSON) && !json.isNull(KEY_TILT_FLUID_INSTANCES_JSON)) {
            editor.putString(KEY_TILT_FLUID_INSTANCES_JSON, json.optString(KEY_TILT_FLUID_INSTANCES_JSON, ""))
        }
        if (json.has(KEY_NET_SCALE_MBPS) && !json.isNull(KEY_NET_SCALE_MBPS)) {
            editor.putInt(KEY_NET_SCALE_MBPS, json.optInt(KEY_NET_SCALE_MBPS, 0).coerceAtLeast(0))
        }
        if (json.has(KEY_LUX_MAX_SCALE) && !json.isNull(KEY_LUX_MAX_SCALE)) {
            editor.putFloat(
                KEY_LUX_MAX_SCALE,
                json.optDouble(KEY_LUX_MAX_SCALE, 10_000.0).toFloat().coerceIn(500f, 100_000f)
            )
        }
        if (json.has(KEY_DAILY_NOTIF_DATE) && !json.isNull(KEY_DAILY_NOTIF_DATE)) {
            json.optString(KEY_DAILY_NOTIF_DATE, "").takeIf { it.isNotBlank() }?.let {
                editor.putString(KEY_DAILY_NOTIF_DATE, it)
            }
        } else if (!prevDailyNotifDate.isNullOrBlank()) {
            editor.putString(KEY_DAILY_NOTIF_DATE, prevDailyNotifDate)
        }
        if (json.has(KEY_DAILY_NOTIF_COUNT) && !json.isNull(KEY_DAILY_NOTIF_COUNT)) {
            editor.putInt(KEY_DAILY_NOTIF_COUNT, json.optInt(KEY_DAILY_NOTIF_COUNT, 0).coerceAtLeast(0))
        } else if (prevDailyNotifCount != null) {
            editor.putInt(KEY_DAILY_NOTIF_COUNT, prevDailyNotifCount)
        }
        editor.commit()
        loadPreferences(appCtx)
        refreshTelemetryNow()
    }

    /**
     * Exports all multi-complication configurations as clean, nested, human-readable JSON objects
     * (never embedding binary image or font data). Used by the JSON Layout Export feature.
     */
    fun exportPortableLayoutJson(context: Context): org.json.JSONObject {
        val appCtx = context.applicationContext
        init(appCtx)
        val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        fun parseStoredObj(key: String): org.json.JSONObject {
            val raw = prefs.getString(key, null)
            return if (!raw.isNullOrBlank()) {
                runCatching { org.json.JSONObject(raw) }.getOrElse { org.json.JSONObject() }
            } else {
                org.json.JSONObject()
            }
        }

        val photosObj = parseStoredObj(KEY_PHOTO_INSTANCES_JSON).let { rawPhotos ->
            // Strip transient cache-busting versions; keep metadata/path reference only (no binary data)
            val clean = org.json.JSONObject()
            val keys = rawPhotos.keys()
            while (keys.hasNext()) {
                val id = keys.next()
                val item = rawPhotos.optJSONObject(id) ?: continue
                clean.put(id, org.json.JSONObject().apply {
                    item.optString("imagePath", "").takeIf { it.isNotBlank() }?.let { put("imagePath", it) }
                    put("scaleType", item.optString("scaleType", PhotoComplicationScaleType.CROP.id))
                    put("shape", item.optString("shape", PhotoComplicationShape.GRID.id))
                    put("tintOverlayAlpha", item.optDouble("tintOverlayAlpha", 0.0))
                    put("showBorderOverlay", item.optBoolean("showBorderOverlay", false))
                })
            }
            clean
        }

        val textNamesObj = parseStoredObj(KEY_TEXT_NAME_INSTANCES_JSON).let { rawText ->
            val clean = org.json.JSONObject()
            val keys = rawText.keys()
            while (keys.hasNext()) {
                val id = keys.next()
                val item = rawText.optJSONObject(id) ?: continue
                val fontId = item.optString("fontId", BundledComplicationFont.DEFAULT.id)
                    .ifBlank { BundledComplicationFont.DEFAULT.id }
                val customFontName = item.optString("customFontName", "").takeIf { it.isNotBlank() }
                val fontDisplayName = customFontName ?: BundledComplicationFont.fromId(fontId).label
                clean.put(id, org.json.JSONObject().apply {
                    put("text", item.optString("text", TextNameComplicationConfig.DEFAULT_TEXT))
                    put("fontId", fontId)
                    put("fontDisplayName", fontDisplayName)
                    item.optString("customFontPath", "").takeIf { it.isNotBlank() }?.let { put("customFontPath", it) }
                    customFontName?.let { put("customFontName", it) }
                    put("fontWeight", item.optString("fontWeight", TextComplicationWeight.BOLD.id))
                    put("fontSizeSp", item.optInt("fontSizeSp", TextNameComplicationConfig.DEFAULT_FONT_SIZE_SP))
                    put("alignment", item.optString("alignment", TextComplicationAlignment.CENTER.id))
                    put("colorMode", item.optString("colorMode", TextComplicationColorMode.DEFAULT_TEXT.id))
                    put("customColorArgb", item.optInt("customColorArgb", TextNameComplicationConfig.DEFAULT_CUSTOM_COLOR_ARGB))
                    put("backgroundMode", item.optString("backgroundMode", TextComplicationBackgroundMode.SOLID.id))
                    put("badgeModeEnabled", item.optBoolean("badgeModeEnabled", false))
                    item.optString("badgeImagePath", "").takeIf { it.isNotBlank() }?.let { put("badgeImagePath", it) }
                })
            }
            clean
        }

        return org.json.JSONObject().apply {
            put("eventCountdown", org.json.JSONObject().apply {
                put("defaultName", prefs.getString(KEY_EVENT_NAME, eventName) ?: eventName)
                put("defaultTargetMs", prefs.getLong(KEY_EVENT_TARGET_MS, eventTargetMs))
                put("defaultStartMs", prefs.getLong(KEY_EVENT_START_MS, eventStartMs))
                put("instances", parseStoredObj(KEY_EVENT_INSTANCES_JSON))
            })
            put("timers", org.json.JSONObject().apply {
                put("defaultDurationMs", prefs.getLong(KEY_TIMER_DURATION_MS, configuredTimerDurationMs))
                val baseState = parseStoredObj(KEY_TIMER_BASE_STATE_JSON)
                if (baseState.length() > 0) {
                    put("baseState", baseState)
                }
                put("instances", parseStoredObj(KEY_TIMER_INSTANCES_JSON))
            })
            put("stopwatches", serializeStopwatchStateJson())
            put("tileGrids", parseStoredObj(KEY_TILE_GRID_INSTANCES_JSON))
            put("complicationGrids", parseStoredObj(KEY_COMP_GRID_INSTANCES_JSON))
            put("notes", parseStoredObj(KEY_NOTES_INSTANCES_JSON))
            put("checklists", parseStoredObj(KEY_CHECKLIST_INSTANCES_JSON))
            put("appLaunchers", parseStoredObj(KEY_APP_LAUNCHER_INSTANCES_JSON))
            put("habitCounters", parseStoredObj(KEY_HABIT_COUNTER_INSTANCES_JSON))
            put("goalProgress", parseStoredObj(KEY_GOAL_PROGRESS_INSTANCES_JSON))
            put("photos", photosObj)
            put("textNames", textNamesObj)
            put("clipboardSnippets", parseStoredObj(KEY_CLIPBOARD_SNIPPET_INSTANCES_JSON))
            put("clipboardHistory", run {
                val raw = prefs.getString(KEY_CLIPBOARD_HISTORY_JSON, null)
                if (!raw.isNullOrBlank()) {
                    runCatching { org.json.JSONArray(raw) }.getOrElse { org.json.JSONArray() }
                } else {
                    org.json.JSONArray()
                }
            })
            put("expandableRows", parseStoredObj(KEY_EXPANDABLE_ROW_INSTANCES_JSON))
            put("randomizers", parseStoredObj(KEY_RANDOMIZER_INSTANCES_JSON))
            put("notificationRadars", parseStoredObj(KEY_NOTIFICATION_RADAR_INSTANCES_JSON))
            put("tiltFluids", parseStoredObj(KEY_TILT_FLUID_INSTANCES_JSON))
            put("telemetryScales", org.json.JSONObject().apply {
                put("netScaleMbps", prefs.getInt(KEY_NET_SCALE_MBPS, configuredScaleMbps))
                put("luxMaxScale", prefs.getFloat(KEY_LUX_MAX_SCALE, luxMaxScale).toDouble())
            })
            val dailyDate = prefs.getString(KEY_DAILY_NOTIF_DATE, null)?.takeIf { it.isNotBlank() }
            if (dailyDate != null || prefs.contains(KEY_DAILY_NOTIF_COUNT)) {
                put("dailyNotificationCounter", org.json.JSONObject().apply {
                    if (dailyDate != null) put("dateKey", dailyDate)
                    put("count", prefs.getInt(KEY_DAILY_NOTIF_COUNT, 0).coerceAtLeast(0))
                })
            }
        }
    }

    private fun isExistingLocalFile(path: String?): Boolean {
        if (path.isNullOrBlank()) return false
        return runCatching {
            val file = java.io.File(path)
            file.exists() && file.isFile && file.length() > 0L
        }.getOrDefault(false)
    }

    private fun isLoadableLocalFontFile(path: String?): Boolean {
        if (!isExistingLocalFile(path)) return false
        return runCatching {
            val tf = android.graphics.Typeface.createFromFile(java.io.File(path!!))
            tf != null
        }.getOrDefault(false)
    }

    /**
     * Counts how many local media references (photo images, badge avatars, imported font files)
     * in a portable `multiComplications` JSON block do not exist on this device and will
     * gracefully fall back to defaults upon import.
     */
    fun countMissingLocalMediaInPortableJson(json: org.json.JSONObject?): Int {
        if (json == null) return 0
        var missing = 0
        json.optJSONObject("photos")?.let { photos ->
            val keys = photos.keys()
            while (keys.hasNext()) {
                val item = photos.optJSONObject(keys.next()) ?: continue
                val imgPath = item.optString("imagePath", "").takeIf { it.isNotBlank() }
                if (imgPath != null && !isExistingLocalFile(imgPath)) {
                    missing++
                }
            }
        }
        json.optJSONObject("textNames")?.let { textNames ->
            val keys = textNames.keys()
            while (keys.hasNext()) {
                val item = textNames.optJSONObject(keys.next()) ?: continue
                val fontPath = item.optString("customFontPath", "").takeIf { it.isNotBlank() }
                if (fontPath != null && !isLoadableLocalFontFile(fontPath)) {
                    missing++
                }
                val badgePath = item.optString("badgeImagePath", "").takeIf { it.isNotBlank() }
                if (badgePath != null && !isExistingLocalFile(badgePath)) {
                    missing++
                }
            }
        }
        return missing
    }

    /**
     * Imports portable `multiComplications` JSON safely. Missing sections use defaults,
     * unknown keys are ignored, and any missing local photo/avatar/custom font file paths
     * gracefully fall back to placeholders / bundled or system fonts.
     *
     * @return Number of local media/font paths that were absent on this device and fell back.
     */
    fun importPortableLayoutJson(context: Context, json: org.json.JSONObject): Int {
        val appCtx = context.applicationContext
        appContext = appCtx
        val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val prevDailyNotifDate = prefs.getString(KEY_DAILY_NOTIF_DATE, null)
        val prevDailyNotifCount = if (prefs.contains(KEY_DAILY_NOTIF_COUNT)) {
            prefs.getInt(KEY_DAILY_NOTIF_COUNT, 0).coerceAtLeast(0)
        } else {
            null
        }
        val editor = prefs.edit().clear()
        var missingMediaCount = 0

        json.optJSONObject("eventCountdown")?.let { ev ->
            val defaultName = ev.optString("defaultName", "").trim().ifBlank { "Target Event" }
            editor.putString(KEY_EVENT_NAME, defaultName)
            if (ev.has("defaultTargetMs") && !ev.isNull("defaultTargetMs")) {
                editor.putLong(KEY_EVENT_TARGET_MS, ev.optLong("defaultTargetMs", 0L))
            }
            if (ev.has("defaultStartMs") && !ev.isNull("defaultStartMs")) {
                editor.putLong(KEY_EVENT_START_MS, ev.optLong("defaultStartMs", 0L))
            }
            ev.optJSONObject("instances")?.let {
                editor.putString(KEY_EVENT_INSTANCES_JSON, it.toString())
            }
        }

        json.optJSONObject("timers")?.let { tm ->
            if (tm.has("defaultDurationMs") && !tm.isNull("defaultDurationMs")) {
                editor.putLong(
                    KEY_TIMER_DURATION_MS,
                    tm.optLong("defaultDurationMs", 300_000L).coerceIn(10_000L, 36_000_000L)
                )
            }
            tm.optJSONObject("baseState")?.let {
                editor.putString(KEY_TIMER_BASE_STATE_JSON, it.toString())
            }
            tm.optJSONObject("instances")?.let {
                editor.putString(KEY_TIMER_INSTANCES_JSON, it.toString())
            }
        }
        json.optJSONObject("stopwatches")?.let { sw ->
            editor.putString(KEY_STOPWATCH_STATE_JSON, sw.toString())
        }

        json.optJSONObject("tileGrids")?.let {
            editor.putString(KEY_TILE_GRID_INSTANCES_JSON, it.toString())
        }
        json.optJSONObject("complicationGrids")?.let {
            editor.putString(KEY_COMP_GRID_INSTANCES_JSON, it.toString())
        }
        json.optJSONObject("notes")?.let {
            editor.putString(KEY_NOTES_INSTANCES_JSON, it.toString())
        }
        json.optJSONObject("checklists")?.let {
            editor.putString(KEY_CHECKLIST_INSTANCES_JSON, it.toString())
        }
        json.optJSONObject("appLaunchers")?.let {
            editor.putString(KEY_APP_LAUNCHER_INSTANCES_JSON, it.toString())
        }
        json.optJSONObject("habitCounters")?.let {
            editor.putString(KEY_HABIT_COUNTER_INSTANCES_JSON, it.toString())
        }
        json.optJSONObject("goalProgress")?.let {
            editor.putString(KEY_GOAL_PROGRESS_INSTANCES_JSON, it.toString())
        }

        json.optJSONObject("photos")?.let { rawPhotos ->
            val sanitized = org.json.JSONObject()
            val keys = rawPhotos.keys()
            while (keys.hasNext()) {
                val id = keys.next()
                val item = rawPhotos.optJSONObject(id) ?: continue
                val imgPath = item.optString("imagePath", "").takeIf { it.isNotBlank() }
                val resolvedImgPath = if (imgPath != null && isExistingLocalFile(imgPath)) {
                    imgPath
                } else {
                    if (imgPath != null) missingMediaCount++
                    null
                }
                sanitized.put(id, org.json.JSONObject().apply {
                    if (resolvedImgPath != null) put("imagePath", resolvedImgPath)
                    put("scaleType", PhotoComplicationScaleType.fromId(item.optString("scaleType", "")).id)
                    put("shape", PhotoComplicationShape.fromId(item.optString("shape", "")).id)
                    put(
                        "tintOverlayAlpha",
                        item.optDouble("tintOverlayAlpha", 0.0)
                            .toFloat()
                            .coerceIn(0f, PhotoComplicationConfig.MAX_TINT_ALPHA)
                            .toDouble()
                    )
                    put("showBorderOverlay", item.optBoolean("showBorderOverlay", false))
                    put("imageVersion", System.currentTimeMillis())
                })
            }
            editor.putString(KEY_PHOTO_INSTANCES_JSON, sanitized.toString())
        }

        json.optJSONObject("textNames")?.let { rawText ->
            val sanitized = org.json.JSONObject()
            val keys = rawText.keys()
            while (keys.hasNext()) {
                val id = keys.next()
                val item = rawText.optJSONObject(id) ?: continue
                val rawFontId = item.optString("fontId", BundledComplicationFont.DEFAULT.id)
                val safeFontId = BundledComplicationFont.fromId(rawFontId).id
                val rawCustomFontPath = item.optString("customFontPath", "").takeIf { it.isNotBlank() }
                val rawCustomFontName = item.optString("customFontName", "").takeIf { it.isNotBlank() }
                val hasValidCustomFont = rawCustomFontPath != null && isLoadableLocalFontFile(rawCustomFontPath)
                if (rawCustomFontPath != null && !hasValidCustomFont) {
                    missingMediaCount++
                }
                val rawBadgePath = item.optString("badgeImagePath", "").takeIf { it.isNotBlank() }
                val resolvedBadgePath = if (rawBadgePath != null && isExistingLocalFile(rawBadgePath)) {
                    rawBadgePath
                } else {
                    if (rawBadgePath != null) missingMediaCount++
                    null
                }
                sanitized.put(id, org.json.JSONObject().apply {
                    put("text", item.optString("text", TextNameComplicationConfig.DEFAULT_TEXT).take(80))
                    put("fontId", safeFontId)
                    if (hasValidCustomFont && rawCustomFontPath != null) {
                        put("customFontPath", rawCustomFontPath)
                        if (rawCustomFontName != null) put("customFontName", rawCustomFontName)
                    }
                    put("fontWeight", TextComplicationWeight.fromId(item.optString("fontWeight", "")).id)
                    put(
                        "fontSizeSp",
                        item.optInt("fontSizeSp", TextNameComplicationConfig.DEFAULT_FONT_SIZE_SP)
                            .coerceIn(TextNameComplicationConfig.MIN_FONT_SIZE_SP, TextNameComplicationConfig.MAX_FONT_SIZE_SP)
                    )
                    put("alignment", TextComplicationAlignment.fromId(item.optString("alignment", "")).id)
                    put("colorMode", TextComplicationColorMode.fromId(item.optString("colorMode", "")).id)
                    put("customColorArgb", item.optInt("customColorArgb", TextNameComplicationConfig.DEFAULT_CUSTOM_COLOR_ARGB))
                    put("backgroundMode", TextComplicationBackgroundMode.fromId(item.optString("backgroundMode", "")).id)
                    put("badgeModeEnabled", item.optBoolean("badgeModeEnabled", false))
                    if (resolvedBadgePath != null) put("badgeImagePath", resolvedBadgePath)
                    put("badgeImageVersion", System.currentTimeMillis())
                })
            }
            editor.putString(KEY_TEXT_NAME_INSTANCES_JSON, sanitized.toString())
        }
        json.optJSONObject("clipboardSnippets")?.let { rawClips ->
            val sanitized = org.json.JSONObject()
            val keys = rawClips.keys()
            while (keys.hasNext()) {
                val id = keys.next()
                val item = rawClips.optJSONObject(id) ?: continue
                val rawTitle = item.optString("title", ClipboardSnippetComplicationConfig.DEFAULT_TITLE)
                    .take(ClipboardSnippetComplicationConfig.MAX_TITLE_LENGTH)
                val rawSnippet = item.optString("snippetText", "")
                    .take(ClipboardSnippetComplicationConfig.MAX_SNIPPET_LENGTH)
                val migratedTitle = if (
                    rawSnippet.isBlank() &&
                    (rawTitle == "Quick Copy" || rawTitle.startsWith("Quick Copy ") || rawTitle == "Clipboard Snippet")
                ) {
                    ClipboardSnippetComplicationConfig.DEFAULT_TITLE
                } else {
                    rawTitle
                }
                sanitized.put(id, org.json.JSONObject().apply {
                    put("title", migratedTitle)
                    put("snippetText", rawSnippet)
                    put("maskPreview", item.optBoolean("maskPreview", false))
                    put("iconId", ClipboardSnippetIcon.fromId(item.optString("iconId", "")).id)
                    if (item.has("customAccentColorArgb") && !item.isNull("customAccentColorArgb")) {
                        put("customAccentColorArgb", item.optInt("customAccentColorArgb"))
                    }
                    put("showToastOnCopy", item.optBoolean("showToastOnCopy", true))
                })
            }
            editor.putString(KEY_CLIPBOARD_SNIPPET_INSTANCES_JSON, sanitized.toString())
        }
        json.optJSONArray("clipboardHistory")?.let { rawHist ->
            val sanitizedArr = org.json.JSONArray()
            val seenTexts = HashSet<String>()
            for (i in 0 until rawHist.length()) {
                val item = rawHist.optJSONObject(i) ?: continue
                val text = item.optString("text", "")
                    .take(ClipboardHistoryEntry.MAX_ENTRY_LENGTH)
                if (text.isBlank() || !seenTexts.add(text)) continue
                sanitizedArr.put(org.json.JSONObject().apply {
                    put("id", item.optString("id", "").ifBlank { "clip_$i" })
                    put("text", text)
                    put("copiedAtMs", item.optLong("copiedAtMs", System.currentTimeMillis()))
                    put("isPinned", item.optBoolean("isPinned", false))
                    put("isSensitive", item.optBoolean("isSensitive", false))
                })
            }
            editor.putString(KEY_CLIPBOARD_HISTORY_JSON, sanitizedArr.toString())
        }
        json.optJSONObject("expandableRows")?.let { rawRows ->
            val sanitized = org.json.JSONObject()
            val keys = rawRows.keys()
            while (keys.hasNext()) {
                val id = keys.next()
                val item = rawRows.optJSONObject(id) ?: continue
                val itemsArr = org.json.JSONArray()
                val seen = LinkedHashSet<String>()
                item.optJSONArray("itemTileIds")?.let { rawArr ->
                    for (i in 0 until rawArr.length()) {
                        val candidate = rawArr.optString(i, "").trim()
                        if (candidate.isNotEmpty() && !isExpandableRowComplicationId(candidate) && seen.add(candidate)) {
                            if (itemsArr.length() < ExpandableRowComplicationConfig.MAX_ITEMS) {
                                itemsArr.put(candidate)
                            }
                        }
                    }
                }
                sanitized.put(id, org.json.JSONObject().apply {
                    put(
                        "label",
                        item.optString("label", ExpandableRowComplicationConfig.DEFAULT_LABEL)
                            .take(ExpandableRowComplicationConfig.MAX_LABEL_LENGTH)
                    )
                    put("itemTileIds", itemsArr)
                    put("layoutMode", ExpandableRowLayoutMode.fromId(item.optString("layoutMode", "")).id)
                    put(
                        "gridColumns",
                        item.optInt("gridColumns", ExpandableRowComplicationConfig.DEFAULT_GRID_COLUMNS)
                            .coerceIn(
                                ExpandableRowComplicationConfig.MIN_GRID_COLUMNS,
                                ExpandableRowComplicationConfig.MAX_GRID_COLUMNS
                            )
                    )
                    val stylesOut = org.json.JSONObject()
                    item.optJSONObject("stylesBySpan")?.let { rawStyles ->
                        val sKeys = rawStyles.keys()
                        while (sKeys.hasNext()) {
                            val sk = sKeys.next()
                            val spanCat = FolderSpanCategory.fromId(sk) ?: continue
                            stylesOut.put(spanCat.id, FolderCollapsedStyle.fromIdForSpan(rawStyles.optString(sk, ""), spanCat).id)
                        }
                    }
                    put("autoCollapseOnClose", item.optBoolean("autoCollapseOnClose", true))
                    put("headerIconId", ExpandableRowHeaderIcon.fromId(item.optString("headerIconId", "")).id)
                    put("stylesBySpan", stylesOut)
                    put("showExpandChevron", item.optBoolean("showExpandChevron", true))
                    put("showItemCountSubtitle", item.optBoolean("showItemCountSubtitle", true))
                })
            }
            editor.putString(KEY_EXPANDABLE_ROW_INSTANCES_JSON, sanitized.toString())
        }
        json.optJSONObject("randomizers")?.let { rawRng ->
            val sanitized = org.json.JSONObject()
            val keys = rawRng.keys()
            while (keys.hasNext()) {
                val id = keys.next()
                val item = rawRng.optJSONObject(id) ?: continue
                val minV = item.optInt("minValue", RandomizerComplicationConfig.DEFAULT_MIN)
                val maxV = item.optInt("maxValue", RandomizerComplicationConfig.DEFAULT_MAX)
                sanitized.put(id, org.json.JSONObject().apply {
                    put("title", item.optString("title", RandomizerComplicationConfig.DEFAULT_TITLE).take(RandomizerComplicationConfig.MAX_TITLE_LENGTH))
                    put("mode", RandomizerMode.fromId(item.optString("mode", "")).id)
                    put("minValue", minOf(minV, maxV))
                    put("maxValue", maxOf(minV, maxV))
                    put("customItemsRaw", item.optString("customItemsRaw", RandomizerComplicationConfig.DEFAULT_CUSTOM_ITEMS).take(RandomizerComplicationConfig.MAX_CUSTOM_RAW_LENGTH))
                    put("lastResult", item.optString("lastResult", ""))
                    put("showTitle", item.optBoolean("showTitle", true))
                    put("hapticFeedback", item.optBoolean("hapticFeedback", item.optBoolean("hapticsEnabled", true)))
                })
            }
            editor.putString(KEY_RANDOMIZER_INSTANCES_JSON, sanitized.toString())
        }
        json.optJSONObject("notificationRadars")?.let { rawRadar ->
            val sanitized = org.json.JSONObject()
            val keys = rawRadar.keys()
            while (keys.hasNext()) {
                val id = keys.next()
                val item = rawRadar.optJSONObject(id) ?: continue
                val pkgsArr = org.json.JSONArray()
                val seen = LinkedHashSet<String>()
                (item.optJSONArray("filteredPackages") ?: item.optJSONArray("filterPackages"))?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val pkg = arr.optString(i, "").trim()
                        if (pkg.isNotEmpty() && seen.add(pkg)) pkgsArr.put(pkg)
                    }
                }
                sanitized.put(id, org.json.JSONObject().apply {
                    put("title", item.optString("title", NotificationRadarComplicationConfig.DEFAULT_TITLE).take(NotificationRadarComplicationConfig.MAX_TITLE_LENGTH))
                    put("mode", NotificationRadarMode.fromId(item.optString("mode", "")).id)
                    put("ignoreOngoingAndSilent", item.optBoolean("ignoreOngoingAndSilent", true))
                    put("filterMode", NotificationRadarFilterMode.fromId(item.optString("filterMode", "")).id)
                    put("filteredPackages", pkgsArr)
                    put("tapAction", NotificationRadarTapAction.fromId(item.optString("tapAction", "")).id)
                })
            }
            editor.putString(KEY_NOTIFICATION_RADAR_INSTANCES_JSON, sanitized.toString())
        }
        json.optJSONObject("tiltFluids")?.let { rawFluid ->
            val sanitized = org.json.JSONObject()
            val keys = rawFluid.keys()
            while (keys.hasNext()) {
                val id = keys.next()
                val item = rawFluid.optJSONObject(id) ?: continue
                val rawLevel = if (item.has("customLevelPercent") && !item.isNull("customLevelPercent")) {
                    item.optInt("customLevelPercent", TiltFluidComplicationConfig.DEFAULT_CUSTOM_FILL_PERCENT)
                } else {
                    item.optInt("customFillPercent", TiltFluidComplicationConfig.DEFAULT_CUSTOM_FILL_PERCENT)
                }
                val rawSolid = if (item.has("customColorArgb") && !item.isNull("customColorArgb")) {
                    item.optInt("customColorArgb", TiltFluidComplicationConfig.DEFAULT_SOLID_COLOR_ARGB)
                } else {
                    item.optInt("solidColorArgb", TiltFluidComplicationConfig.DEFAULT_SOLID_COLOR_ARGB)
                }
                val rawShowLabel = if (item.has("showOverlayLabel") && !item.isNull("showOverlayLabel")) {
                    item.optBoolean("showOverlayLabel", true)
                } else {
                    item.optBoolean("showLabel", true)
                }
                sanitized.put(id, org.json.JSONObject().apply {
                    put("fillMode", TiltFluidFillMode.fromId(item.optString("fillMode", "")).id)
                    put(
                        "customLevelPercent",
                        rawLevel.coerceIn(
                            TiltFluidComplicationConfig.MIN_CUSTOM_FILL_PERCENT,
                            TiltFluidComplicationConfig.MAX_CUSTOM_FILL_PERCENT
                        )
                    )
                    put("colorMode", TiltFluidColorMode.fromId(item.optString("colorMode", "")).id)
                    put("customColorArgb", rawSolid)
                    put("gradientTopArgb", item.optInt("gradientTopArgb", TiltFluidComplicationConfig.DEFAULT_GRADIENT_TOP_ARGB))
                    put("gradientBottomArgb", item.optInt("gradientBottomArgb", TiltFluidComplicationConfig.DEFAULT_GRADIENT_BOTTOM_ARGB))
                    put(
                        "sloshiness",
                        item.optDouble("sloshiness", TiltFluidComplicationConfig.DEFAULT_SLOSHINESS.toDouble())
                            .toFloat().coerceIn(0f, 1f).toDouble()
                    )
                    put(
                        "particleSize",
                        item.optDouble("particleSize", TiltFluidComplicationConfig.DEFAULT_PARTICLE_SIZE.toDouble())
                            .toFloat().coerceIn(0f, 1f).toDouble()
                    )
                    put("showOverlayLabel", rawShowLabel)
                    put("customLabel", item.optString("customLabel", "").take(TiltFluidComplicationConfig.MAX_LABEL_LENGTH))
                })
            }
            editor.putString(KEY_TILT_FLUID_INSTANCES_JSON, sanitized.toString())
        }

        json.optJSONObject("telemetryScales")?.let { scales ->
            if (scales.has("netScaleMbps") && !scales.isNull("netScaleMbps")) {
                editor.putInt(KEY_NET_SCALE_MBPS, scales.optInt("netScaleMbps", 0).coerceAtLeast(0))
            }
            if (scales.has("luxMaxScale") && !scales.isNull("luxMaxScale")) {
                editor.putFloat(
                    KEY_LUX_MAX_SCALE,
                    scales.optDouble("luxMaxScale", 10_000.0).toFloat().coerceIn(500f, 100_000f)
                )
            }
        }

        val counterObj = json.optJSONObject("dailyNotificationCounter")
        if (counterObj != null) {
            val dateKey = counterObj.optString("dateKey", "").takeIf { it.isNotBlank() }
            if (dateKey != null) {
                editor.putString(KEY_DAILY_NOTIF_DATE, dateKey)
            } else if (!prevDailyNotifDate.isNullOrBlank()) {
                editor.putString(KEY_DAILY_NOTIF_DATE, prevDailyNotifDate)
            }
            if (counterObj.has("count") && !counterObj.isNull("count")) {
                editor.putInt(KEY_DAILY_NOTIF_COUNT, counterObj.optInt("count", 0).coerceAtLeast(0))
            } else if (prevDailyNotifCount != null) {
                editor.putInt(KEY_DAILY_NOTIF_COUNT, prevDailyNotifCount)
            }
        } else {
            if (!prevDailyNotifDate.isNullOrBlank()) {
                editor.putString(KEY_DAILY_NOTIF_DATE, prevDailyNotifDate)
            }
            if (prevDailyNotifCount != null) {
                editor.putInt(KEY_DAILY_NOTIF_COUNT, prevDailyNotifCount)
            }
        }

        editor.commit()
        loadPreferences(appCtx)
        refreshTelemetryNow()
        return missingMediaCount
    }
}
