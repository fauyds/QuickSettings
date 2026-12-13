package com.example.system

import android.Manifest
import android.app.NotificationManager
import android.bluetooth.BluetoothA2dp
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothHeadset
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.location.LocationManager
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.wifi.SupplicantState
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.nfc.NfcAdapter
import android.telephony.TelephonyManager
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.data.PanelPreferences
import com.example.model.PrivilegeMode
import com.example.model.QsTileModel
import com.example.model.TileState
import com.example.service.QuickPanelAccessibilityService
import java.lang.ref.WeakReference
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Native Tile Manager with Universal System Tile Interoperability Protocol:
 * 1. Universal Accessibility Click Simulation (Non-Root Engine).
 * 2. Direct Command & Intent Routing (Shizuku & Root Engine).
 * 3. Automatic Real-Time State Mirroring across hardware & system observers.
 * 4. Custom ROM & System-Specific Tiles Support (crDroid, LineageOS, PixelExperience, etc.).
 */
class NativeTileManager(
    context: Context,
    val privilegeEngine: PrivilegeEngine,
    private val scope: CoroutineScope
) {
    private val context: Context = context.applicationContext
    private val handler = Handler(Looper.getMainLooper())
    private val contentResolver = this.context.contentResolver

    // Native State Flows
    private val _isWifiEnabled = MutableStateFlow(false)
    val isWifiEnabled: StateFlow<Boolean> = _isWifiEnabled.asStateFlow()

    private val _isWifiConnected = MutableStateFlow(false)
    val isWifiConnected: StateFlow<Boolean> = _isWifiConnected.asStateFlow()

    private val _wifiSsid = MutableStateFlow<String?>(null)
    val wifiSsid: StateFlow<String?> = _wifiSsid.asStateFlow()

    private val _isBluetoothEnabled = MutableStateFlow(false)
    val isBluetoothEnabled: StateFlow<Boolean> = _isBluetoothEnabled.asStateFlow()

    private val _bluetoothDeviceName = MutableStateFlow<String?>(null)
    val bluetoothDeviceName: StateFlow<String?> = _bluetoothDeviceName.asStateFlow()

    private val _bluetoothBatteryLevel = MutableStateFlow<Int?>(null)
    val bluetoothBatteryLevel: StateFlow<Int?> = _bluetoothBatteryLevel.asStateFlow()

    private val _isCellularEnabled = MutableStateFlow(false)
    val isCellularEnabled: StateFlow<Boolean> = _isCellularEnabled.asStateFlow()

    private val _isTorchEnabled = MutableStateFlow(false)
    val isTorchEnabled: StateFlow<Boolean> = _isTorchEnabled.asStateFlow()

    private val _isAutoRotateEnabled = MutableStateFlow(false)
    val isAutoRotateEnabled: StateFlow<Boolean> = _isAutoRotateEnabled.asStateFlow()

    private val _isDndEnabled = MutableStateFlow(false)
    val isDndEnabled: StateFlow<Boolean> = _isDndEnabled.asStateFlow()

    private val _isAirplaneModeEnabled = MutableStateFlow(false)
    val isAirplaneModeEnabled: StateFlow<Boolean> = _isAirplaneModeEnabled.asStateFlow()

    private val _isLocationEnabled = MutableStateFlow(false)
    val isLocationEnabled: StateFlow<Boolean> = _isLocationEnabled.asStateFlow()

    private val _isHotspotEnabled = MutableStateFlow(false)
    val isHotspotEnabled: StateFlow<Boolean> = _isHotspotEnabled.asStateFlow()

    private val _isBatterySaverEnabled = MutableStateFlow(false)
    val isBatterySaverEnabled: StateFlow<Boolean> = _isBatterySaverEnabled.asStateFlow()

    private val _isNfcEnabled = MutableStateFlow(false)
    val isNfcEnabled: StateFlow<Boolean> = _isNfcEnabled.asStateFlow()

    private val _isDarkThemeEnabled = MutableStateFlow(true)
    val isDarkThemeEnabled: StateFlow<Boolean> = _isDarkThemeEnabled.asStateFlow()

    private val _isAodEnabled = MutableStateFlow(false)
    val isAodEnabled: StateFlow<Boolean> = _isAodEnabled.asStateFlow()

    private val _isAmbientDisplayEnabled = MutableStateFlow(false)
    val isAmbientDisplayEnabled: StateFlow<Boolean> = _isAmbientDisplayEnabled.asStateFlow()

    private val _isCaffeineEnabled = MutableStateFlow(false)
    val isCaffeineEnabled: StateFlow<Boolean> = _isCaffeineEnabled.asStateFlow()

    private val _isHeadsUpEnabled = MutableStateFlow(true)
    val isHeadsUpEnabled: StateFlow<Boolean> = _isHeadsUpEnabled.asStateFlow()

    // Screen Recording State Flow from ScreenRecordService
    val isScreenRecording: StateFlow<Boolean> = com.example.service.ScreenRecordService.isRecording

    private var defaultCaffeineTimeout: Int
        get() = context.getSharedPreferences("quickpanel_prefs", Context.MODE_PRIVATE).getInt("caffeine_default_timeout", 30000)
        set(value) {
            context.getSharedPreferences("quickpanel_prefs", Context.MODE_PRIVATE).edit().putInt("caffeine_default_timeout", value).apply()
        }

    // Dynamic state map for Custom ROM / System-specific tiles
    private val _customRomTileStates = MutableStateFlow<Map<String, Boolean>>(emptyMap())
    val customRomTileStates: StateFlow<Map<String, Boolean>> = _customRomTileStates.asStateFlow()

    private var ignoreDarkModeObserverUntil = 0L

    // Brightness state (0..255)
    private val _brightness = MutableStateFlow(128)
    val brightness: StateFlow<Int> = _brightness.asStateFlow()

    private val _isAutoBrightnessEnabled = MutableStateFlow(false)
    val isAutoBrightnessEnabled: StateFlow<Boolean> = _isAutoBrightnessEnabled.asStateFlow()

    // Volume states
    private val _mediaVolume = MutableStateFlow(0.5f)
    val mediaVolume: StateFlow<Float> = _mediaVolume.asStateFlow()

    private val _ringVolume = MutableStateFlow(0.5f)
    val ringVolume: StateFlow<Float> = _ringVolume.asStateFlow()

    private val _alarmVolume = MutableStateFlow(0.5f)
    val alarmVolume: StateFlow<Float> = _alarmVolume.asStateFlow()

    private val _notificationVolume = MutableStateFlow(0.5f)
    val notificationVolume: StateFlow<Float> = _notificationVolume.asStateFlow()

    private val _ringerMode = MutableStateFlow(AudioManager.RINGER_MODE_NORMAL)
    val ringerMode: StateFlow<Int> = _ringerMode.asStateFlow()

    // Battery state
    private val _batteryPercentage = MutableStateFlow(100)
    val batteryPercentage: StateFlow<Int> = _batteryPercentage.asStateFlow()

    private val _isBatteryCharging = MutableStateFlow(false)
    val isBatteryCharging: StateFlow<Boolean> = _isBatteryCharging.asStateFlow()

    // Services
    private val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
    private val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    private val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
    private val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
    private val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
    private val nfcAdapter = NfcAdapter.getDefaultAdapter(context)

    private var torchCameraId: String? = null
    private val bluetoothProfiles = ConcurrentHashMap<Int, BluetoothProfile>()
    private val requestedBluetoothProfiles = ConcurrentHashMap.newKeySet<Int>()
    private val registeredObservers = mutableListOf<ContentObserver>()
    @Volatile
    private var stateBroadcastReceiver: BroadcastReceiver? = null
    @Volatile
    private var cellNetworkCallback: ConnectivityManager.NetworkCallback? = null
    @Volatile
    private var torchCallback: CameraManager.TorchCallback? = null
    @Volatile
    private var audioDeviceCallback: AudioDeviceCallback? = null
    private var themeCollectorJob: kotlinx.coroutines.Job? = null
    private val isDestroyedFlag = AtomicBoolean(false)
    val isDestroyed: Boolean
        get() = isDestroyedFlag.get()
    private val isStateReceiverRegistered = AtomicBoolean(false)
    @Volatile
    private var cachedCallbackWifiSsid: String? = null
    @Volatile
    private var lastAclConnectedDevice: BluetoothDevice? = null
    @Volatile
    private var wifiNetworkCallback: ConnectivityManager.NetworkCallback? = null
    @Volatile
    private var lastToggledConnectivity: String = "wifi"
    @Volatile
    private var savedMediaVolume: Float = 0.65f
    @Volatile
    private var savedRingVolume: Float = 0.65f
    @Volatile
    private var savedNotifVolume: Float = 0.65f

    init {
        instance = this
        pruneActiveInstances()
        activeInstances.add(WeakReference(this))
        initTorch()
        initBluetoothProfileProxies()
        scope.launch(Dispatchers.IO) {
            ensureConnectivityPermissionsGranted()
        }
        refreshAllStates()
        registerObservers()
    }

    fun destroy() {
        if (!isDestroyedFlag.compareAndSet(false, true)) return
        try {
            handler.removeCallbacksAndMessages(null)
        } catch (_: Throwable) {}
        try {
            themeCollectorJob?.cancel()
        } catch (_: Throwable) {}
        themeCollectorJob = null

        val observersSnapshot = synchronized(registeredObservers) {
            registeredObservers.toList().also { registeredObservers.clear() }
        }
        for (observer in observersSnapshot) {
            try {
                contentResolver.unregisterContentObserver(observer)
            } catch (_: Throwable) {}
        }

        val receiver = stateBroadcastReceiver
        stateBroadcastReceiver = null
        if (receiver != null && isStateReceiverRegistered.compareAndSet(true, false)) {
            try {
                context.unregisterReceiver(receiver)
            } catch (_: Throwable) {}
        }

        connectivityManager?.let { cm ->
            wifiNetworkCallback?.let { cb ->
                try {
                    cm.unregisterNetworkCallback(cb)
                } catch (_: Throwable) {}
                wifiNetworkCallback = null
            }
            cellNetworkCallback?.let { cb ->
                try {
                    cm.unregisterNetworkCallback(cb)
                } catch (_: Throwable) {}
                cellNetworkCallback = null
            }
        }

        torchCallback?.let { cb ->
            try {
                cameraManager?.unregisterTorchCallback(cb)
            } catch (_: Throwable) {}
            torchCallback = null
        }

        audioDeviceCallback?.let { cb ->
            try {
                audioManager?.unregisterAudioDeviceCallback(cb)
            } catch (_: Throwable) {}
            audioDeviceCallback = null
        }

        val profilesSnapshot = bluetoothProfiles.toMap()
        bluetoothProfiles.clear()
        requestedBluetoothProfiles.clear()
        val adapter = try { bluetoothManager?.adapter } catch (_: Throwable) { null }
        if (adapter != null) {
            for ((profileId, proxy) in profilesSnapshot) {
                try {
                    adapter.closeProfileProxy(profileId, proxy)
                } catch (_: Throwable) {}
            }
        }

        pruneActiveInstances(exclude = this)
        if (instance === this) {
            instance = activeInstances.firstOrNull {
                val target = it.get()
                target != null && !target.isDestroyed
            }?.get()
        }
    }

    companion object {
        @Volatile
        var instance: NativeTileManager? = null
            private set

        private val activeInstances = ConcurrentHashMap.newKeySet<WeakReference<NativeTileManager>>()

        private fun pruneActiveInstances(exclude: NativeTileManager? = null) {
            val stale = ArrayList<WeakReference<NativeTileManager>>()
            for (ref in activeInstances) {
                val target = ref.get()
                if (target == null || target === exclude || target.isDestroyed) {
                    stale.add(ref)
                }
            }
            for (ref in stale) {
                activeInstances.remove(ref)
            }
        }

        @Volatile
        private var permissionsAutoGrantAttempted: Boolean = false
        @Volatile
        private var lastShellWifiLookupMs: Long = 0L
        @Volatile
        private var cachedShellWifiSsid: String? = null
        @Volatile
        private var lastShellBtLookupMs: Long = 0L
        @Volatile
        private var cachedShellBtDeviceName: String? = null

        private const val INTERNAL_VOLUME_SUPPRESS_WINDOW_MS = 1200L
        private val internalVolumeInteractionCount = java.util.concurrent.atomic.AtomicInteger(0)
        @Volatile
        private var lastInternalVolumeChangeUptimeMs: Long = 0L

        fun markInternalVolumeAdjustment(nowUptimeMs: Long = android.os.SystemClock.uptimeMillis()) {
            lastInternalVolumeChangeUptimeMs = nowUptimeMs
        }

        fun setInternalVolumeInteractionActive(
            active: Boolean,
            nowUptimeMs: Long = android.os.SystemClock.uptimeMillis()
        ) {
            if (active) {
                internalVolumeInteractionCount.incrementAndGet()
                lastInternalVolumeChangeUptimeMs = nowUptimeMs
            } else {
                lastInternalVolumeChangeUptimeMs = nowUptimeMs
                internalVolumeInteractionCount.updateAndGet { current -> (current - 1).coerceAtLeast(0) }
            }
        }

        fun shouldSuppressExternalVolumeDismiss(
            nowUptimeMs: Long = android.os.SystemClock.uptimeMillis()
        ): Boolean {
            if (internalVolumeInteractionCount.get() > 0) return true
            val lastMs = lastInternalVolumeChangeUptimeMs
            return lastMs > 0L && (nowUptimeMs - lastMs) in 0L..INTERNAL_VOLUME_SUPPRESS_WINDOW_MS
        }

        internal fun resetInternalVolumeSuppressionForTest() {
            internalVolumeInteractionCount.set(0)
            lastInternalVolumeChangeUptimeMs = 0L
        }
        private val shellQueryLock = Any()

        @Volatile
        var isAppForegroundActive: Boolean = false
            private set

        fun setAppForegroundActive(active: Boolean) {
            isAppForegroundActive = active
        }

        internal fun isAnyUiActive(): Boolean {
            return QuickPanelAccessibilityService.instance?.isPanelShowing == true ||
                com.example.service.QuickSettingsOverlayService.instance?.isPanelShowing == true ||
                isAppForegroundActive
        }

        fun notifyAllInstancesPrivilegeOrPermissionsUpdated() {
            permissionsAutoGrantAttempted = false
            lastShellWifiLookupMs = 0L
            lastShellBtLookupMs = 0L
            pruneActiveInstances()
            for (ref in activeInstances) {
                ref.get()?.takeIf { !it.isDestroyed }?.onPrivilegeOrPermissionsUpdatedInternal()
            }
        }

        internal fun cleanSsid(raw: String?): String? {
            if (raw == null) return null
            val trimmed = raw.trim().removeSurrounding("\"")
            if (trimmed.isBlank()) return null
            if (trimmed.equals("<unknown ssid>", ignoreCase = true)) return null
            if (trimmed.equals("0x", ignoreCase = true)) return null
            if (trimmed.equals("null", ignoreCase = true)) return null
            return trimmed
        }

        internal fun parseWifiSsidFromShellOutput(output: String?): String? {
            if (output.isNullOrBlank()) return null
            val cmdWifiRegex = Regex("""Wifi is connected to\s+"([^"]+)"""", RegexOption.IGNORE_CASE)
            cmdWifiRegex.find(output)?.groupValues?.getOrNull(1)?.let { match ->
                cleanSsid(match)?.let { return it }
            }
            val quotedSsidRegex = Regex("""\bSSID:\s*"([^"]+)"""")
            for (m in quotedSsidRegex.findAll(output)) {
                cleanSsid(m.groupValues.getOrNull(1))?.let { return it }
            }
            val unquotedSsidRegex = Regex("""\bSSID:\s*([^,\r\n]+),\s*BSSID:""")
            for (m in unquotedSsidRegex.findAll(output)) {
                cleanSsid(m.groupValues.getOrNull(1))?.let { return it }
            }
            return null
        }

        internal fun parseConnectedBluetoothFromShellOutput(output: String?): String? {
            if (output.isNullOrBlank()) return null
            // 1. Direct line pattern: MAC [type] DeviceName (Connected)
            val directConnectedRegex = Regex(
                """(?:[0-9A-Fa-f]{2}:){5}[0-9A-Fa-f]{2}\s+(?:\[[^\]]+\]\s+)?([^\r\n(]+?)\s*\(Connected\)""",
                RegexOption.IGNORE_CASE
            )
            directConnectedRegex.find(output)?.groupValues?.getOrNull(1)?.trim()?.takeIf { it.isNotBlank() }?.let {
                return it
            }

            // 2. Extract Bonded devices map (MAC -> Name) and cross-reference active/connected MACs
            val bondedMap = LinkedHashMap<String, String>()
            val bondedLineRegex = Regex("""^\s*((?:[0-9A-Fa-f]{2}:){5}[0-9A-Fa-f]{2})\s+(?:\[[^\]]+\]\s+)?(.+?)\s*$""")
            var inBondedSection = false
            for (line in output.lineSequence()) {
                val trimmed = line.trim()
                if (trimmed.startsWith("Bonded devices:", ignoreCase = true)) {
                    inBondedSection = true
                    continue
                }
                if (inBondedSection) {
                    val m = bondedLineRegex.matchEntire(line)
                    if (m != null) {
                        val mac = m.groupValues[1].uppercase()
                        val rawName = m.groupValues[2]
                            .replace(Regex("""\((?:Connected|Disconnected)\)""", RegexOption.IGNORE_CASE), "")
                            .trim()
                        if (rawName.isNotBlank()) {
                            bondedMap[mac] = rawName
                        }
                    } else if (trimmed.isNotEmpty() && !line.startsWith("  ")) {
                        inBondedSection = false
                    }
                }
            }

            if (bondedMap.isNotEmpty()) {
                // Active device reference (e.g. mActiveDevice: AA:BB:CC:DD:EE:FF)
                val activeDeviceRegex = Regex("""mActiveDevice:\s*((?:[0-9A-Fa-f]{2}:){5}[0-9A-Fa-f]{2})""")
                for (m in activeDeviceRegex.findAll(output)) {
                    val mac = m.groupValues[1].uppercase()
                    bondedMap[mac]?.let { return it }
                }
                // StateMachine block in Connected state
                val stateMachineRegex = Regex(
                    """((?:[0-9A-Fa-f]{2}:){5}[0-9A-Fa-f]{2})[^\r\n]*(?:\r?\n\s+[^\r\n]+){0,8}?\b(?:CurState|mCurrentState|state)=Connected\b""",
                    RegexOption.IGNORE_CASE
                )
                for (m in stateMachineRegex.findAll(output)) {
                    val mac = m.groupValues[1].uppercase()
                    bondedMap[mac]?.let { return it }
                }
            }
            return null
        }
    }

    fun onPrivilegeOrPermissionsUpdated() {
        notifyAllInstancesPrivilegeOrPermissionsUpdated()
    }

    private fun onPrivilegeOrPermissionsUpdatedInternal() {
        scope.launch(Dispatchers.IO) {
            ensureConnectivityPermissionsGranted()
            handler.post {
                registerWifiNetworkCallback()
                initBluetoothProfileProxies()
            }
            refreshAllStates()
        }
    }

    private fun hasConnectivityPermissions(): Boolean = runCatching {
        val fineGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val btGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        fineGranted && btGranted
    }.getOrDefault(false)

    private fun ensureConnectivityPermissionsGranted(): Boolean {
        if (hasConnectivityPermissions()) return true
        if (permissionsAutoGrantAttempted) return false
        if (!privilegeEngine.isShizukuGranted() &&
            !(privilegeEngine.isRootGranted() && privilegeEngine.currentMode.value == PrivilegeMode.ROOT)
        ) {
            return false
        }
        synchronized(shellQueryLock) {
            if (permissionsAutoGrantAttempted) return hasConnectivityPermissions()
            permissionsAutoGrantAttempted = true
            val pkg = context.packageName
            val grants = mutableListOf<String>()
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                grants.add("pm grant $pkg android.permission.ACCESS_COARSE_LOCATION")
            }
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                grants.add("pm grant $pkg android.permission.ACCESS_FINE_LOCATION")
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED
            ) {
                grants.add("pm grant $pkg android.permission.BLUETOOTH_CONNECT")
            }
            if (grants.isNotEmpty()) {
                try {
                    privilegeEngine.executeShellWithOutput(grants.joinToString("; "))
                } catch (_: Throwable) {}
            }
        }
        return hasConnectivityPermissions()
    }

    private fun initBluetoothProfileProxies() {
        if (isDestroyed) return
        val adapter = try { bluetoothManager?.adapter } catch (_: Throwable) { null } ?: return
        val profileIds = listOf(
            BluetoothProfile.A2DP,
            BluetoothProfile.HEADSET,
            4,  // BluetoothProfile.HID_HOST
            21, // BluetoothProfile.HEARING_AID
            22  // BluetoothProfile.LE_AUDIO
        )
        for (profileId in profileIds) {
            if (bluetoothProfiles.containsKey(profileId) || !requestedBluetoothProfiles.add(profileId)) continue
            try {
                adapter.getProfileProxy(
                    context.applicationContext,
                    object : BluetoothProfile.ServiceListener {
                        override fun onServiceConnected(profile: Int, proxy: BluetoothProfile) {
                            if (isDestroyed) {
                                runCatching { adapter.closeProfileProxy(profile, proxy) }
                                return
                            }
                            bluetoothProfiles[profile] = proxy
                            scope.launch(Dispatchers.IO) {
                                val btOn = try { bluetoothManager?.adapter?.isEnabled == true } catch (_: Throwable) { false }
                                _isBluetoothEnabled.value = btOn
                                _bluetoothDeviceName.value = if (btOn) resolveConnectedBluetoothDevice() else null
                            }
                        }

                        override fun onServiceDisconnected(profile: Int) {
                            bluetoothProfiles.remove(profile)
                            requestedBluetoothProfiles.remove(profile)
                        }
                    },
                    profileId
                )
            } catch (_: Throwable) {
                requestedBluetoothProfiles.remove(profileId)
            }
        }
    }

    private fun initTorch() {
        cameraManager?.let { cm ->
            try {
                for (id in cm.cameraIdList) {
                    val characteristics = cm.getCameraCharacteristics(id)
                    val hasFlash = characteristics.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                    val facing = characteristics.get(CameraCharacteristics.LENS_FACING)
                    if (hasFlash && facing == CameraCharacteristics.LENS_FACING_BACK) {
                        torchCameraId = id
                        break
                    }
                }
                val cb = object : CameraManager.TorchCallback() {
                    override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
                        if (cameraId == torchCameraId) {
                            _isTorchEnabled.value = enabled
                        }
                    }
                }
                torchCallback = cb
                cm.registerTorchCallback(cb, handler)
            } catch (e: Exception) {
                Log.w("NativeTileManager", "Torch setup failed: ${e.message}")
            }
        }
    }

    fun checkDarkThemeState(): Boolean {
        return try {
            val nightMode = Settings.Secure.getInt(contentResolver, "ui_night_mode", -1)
            when (nightMode) {
                1 -> false // UiModeManager.MODE_NIGHT_NO
                2 -> true  // UiModeManager.MODE_NIGHT_YES
                else -> {
                    val currentUiMode = context.resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK
                    currentUiMode == android.content.res.Configuration.UI_MODE_NIGHT_YES
                }
            }
        } catch (e: Exception) {
            val currentUiMode = context.resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK
            currentUiMode == android.content.res.Configuration.UI_MODE_NIGHT_YES
        }
    }

    fun isMobileDataActive(context: Context): Boolean {
        val telephonyManager = context.getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager
        return try {
            telephonyManager.isDataEnabled
        } catch (e: Exception) {
            Settings.Global.getInt(context.contentResolver, "mobile_data", 0) == 1
        }
    }

    fun isHotspotActive(context: Context): Boolean {
        try {
            val stickyApIntent = context.registerReceiver(null, IntentFilter("android.net.wifi.WIFI_AP_STATE_CHANGED"))
            if (stickyApIntent != null) {
                val apState = stickyApIntent.getIntExtra("wifi_state", 11)
                return apState == 13 || apState == 12
            }
        } catch (_: Throwable) {}
        val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
        return try {
            val method = wifiManager.javaClass.getDeclaredMethod("isWifiApEnabled")
            method.isAccessible = true
            method.invoke(wifiManager) as Boolean
        } catch (e: Exception) {
            false
        }
    }

    fun checkWifiConnected(): Boolean {
        try {
            connectivityManager?.let { cm ->
                for (network in cm.allNetworks) {
                    val caps = cm.getNetworkCapabilities(network) ?: continue
                    if (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
                        return true
                    }
                }
            }
        } catch (_: Throwable) {}
        try {
            val info = wifiManager?.connectionInfo
            if (info != null && info.networkId != -1 && info.supplicantState == SupplicantState.COMPLETED) {
                return true
            }
        } catch (_: Throwable) {}
        return false
    }

    @Suppress("DEPRECATION")
    fun resolveWifiSsid(): String? {
        if (!checkWifiConnected()) {
            return null
        }
        val isOffMainThread = Looper.myLooper() != Looper.getMainLooper()
        if (isOffMainThread && !hasConnectivityPermissions()) {
            ensureConnectivityPermissionsGranted()
        }

        // Tier 1: Cached callback SSID (from NetworkCallback with FLAG_INCLUDE_LOCATION_INFO) & ConnectivityManager transportInfo
        cleanSsid(cachedCallbackWifiSsid)?.let { return it }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                connectivityManager?.let { cm ->
                    for (network in cm.allNetworks) {
                        val caps = cm.getNetworkCapabilities(network) ?: continue
                        if (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
                            val wifiInfo = caps.transportInfo as? WifiInfo
                            cleanSsid(wifiInfo?.ssid)?.let { return it }
                        }
                    }
                }
            }
        } catch (_: Throwable) {}

        // Tier 2: WifiManager connectionInfo + configuredNetworks lookup by networkId + NetworkInfo.extraInfo
        try {
            val connectionInfo = wifiManager?.connectionInfo
            cleanSsid(connectionInfo?.ssid)?.let { return it }
            val netId = connectionInfo?.networkId ?: -1
            if (netId != -1) {
                try {
                    val configured = wifiManager?.configuredNetworks
                    val match = configured?.firstOrNull { it.networkId == netId }
                    cleanSsid(match?.SSID)?.let { return it }
                } catch (_: SecurityException) {
                } catch (_: Throwable) {}
            }
        } catch (_: Throwable) {}

        try {
            val extra = connectivityManager?.getNetworkInfo(ConnectivityManager.TYPE_WIFI)?.extraInfo
            cleanSsid(extra)?.let { return it }
        } catch (_: Throwable) {}

        // Tier 3: Privileged shell fallback (works even when device GPS/Location toggle is OFF), throttled & skipped when UI is closed
        val canUseShellForWifi = privilegeEngine.isShizukuGranted() ||
            (privilegeEngine.isRootGranted() && privilegeEngine.currentMode.value == PrivilegeMode.ROOT)
        if (isOffMainThread && canUseShellForWifi && isAnyUiActive()) {
            val now = System.currentTimeMillis()
            if (now - lastShellWifiLookupMs < 15_000L) {
                return cachedShellWifiSsid
            }
            synchronized(shellQueryLock) {
                val nowLocked = System.currentTimeMillis()
                if (nowLocked - lastShellWifiLookupMs < 15_000L) {
                    return cachedShellWifiSsid
                }
                lastShellWifiLookupMs = nowLocked
                try {
                    val combinedOut = privilegeEngine.executeShellWithOutput(
                        "cmd wifi status 2>/dev/null; dumpsys wifi | grep -m 8 'SSID:'"
                    )
                    val parsed = parseWifiSsidFromShellOutput(combinedOut)
                    cachedShellWifiSsid = parsed
                    if (parsed != null) return parsed
                } catch (_: Throwable) {}
            }
        }

        return null
    }

    private fun getBluetoothDeviceDisplayName(device: BluetoothDevice?): String? {
        if (device == null) return null
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val alias = device.alias
                if (!alias.isNullOrBlank()) return alias.trim()
            }
        } catch (_: SecurityException) {
        } catch (_: Throwable) {}
        return try {
            val name = device.name
            if (!name.isNullOrBlank()) name.trim() else null
        } catch (_: SecurityException) {
            null
        } catch (_: Throwable) {
            null
        }
    }

    private fun readDeviceBatteryLevel(device: BluetoothDevice): Int? {
        return try {
            val method = device.javaClass.getMethod("getBatteryLevel")
            val level = method.invoke(device) as? Int
            level?.takeIf { it in 0..100 }
        } catch (_: Throwable) {
            null
        }
    }

    fun resolveConnectedBluetoothBatteryLevel(): Int? {
        val adapter = try { bluetoothManager?.adapter } catch (_: Throwable) { null } ?: return null
        val enabled = try { adapter.isEnabled } catch (_: Throwable) { false }
        if (!enabled) return null

        for (proxy in bluetoothProfiles.values) {
            try {
                val devices = proxy.connectedDevices
                if (!devices.isNullOrEmpty()) {
                    for (dev in devices) {
                        readDeviceBatteryLevel(dev)?.let { return it }
                    }
                }
            } catch (_: SecurityException) {
            } catch (_: Throwable) {}
        }

        try {
            val bonded = adapter.bondedDevices
            if (!bonded.isNullOrEmpty()) {
                for (device in bonded) {
                    try {
                        val isConnectedMethod = device.javaClass.getMethod("isConnected")
                        if (isConnectedMethod.invoke(device) == true) {
                            readDeviceBatteryLevel(device)?.let { return it }
                        }
                    } catch (_: Throwable) {}
                }
            }
        } catch (_: SecurityException) {
        } catch (_: Throwable) {}

        lastAclConnectedDevice?.let { aclDev ->
            readDeviceBatteryLevel(aclDev)?.let { return it }
        }

        return null
    }

    fun resolveConnectedBluetoothDevice(): String? {
        val isOffMainThread = Looper.myLooper() != Looper.getMainLooper()
        if (isOffMainThread && !hasConnectivityPermissions()) {
            ensureConnectivityPermissionsGranted()
        }

        val adapter = try { bluetoothManager?.adapter } catch (_: Throwable) { null } ?: return null
        val enabled = try { adapter.isEnabled } catch (_: Throwable) { false }
        if (!enabled) return null

        // Ensure profile proxies are initialized if not yet bound
        if (bluetoothProfiles.isEmpty()) {
            handler.post { initBluetoothProfileProxies() }
        }

        // Tier 1: Connected BluetoothProfile proxies & BluetoothManager GATT/GATT_SERVER
        for (proxy in bluetoothProfiles.values) {
            try {
                val devices = proxy.connectedDevices
                if (!devices.isNullOrEmpty()) {
                    for (dev in devices) {
                        getBluetoothDeviceDisplayName(dev)?.let { return it }
                    }
                }
            } catch (_: SecurityException) {
            } catch (_: Throwable) {}
        }
        for (gattProfile in intArrayOf(BluetoothProfile.GATT, BluetoothProfile.GATT_SERVER)) {
            try {
                val gattDevices = bluetoothManager?.getConnectedDevices(gattProfile)
                if (!gattDevices.isNullOrEmpty()) {
                    for (dev in gattDevices) {
                        getBluetoothDeviceDisplayName(dev)?.let { return it }
                    }
                }
            } catch (_: SecurityException) {
            } catch (_: Throwable) {}
        }

        // Tier 2: Zero-permission AudioManager active Bluetooth audio output/input routing
        try {
            audioManager?.let { am ->
                val devices = am.getDevices(AudioManager.GET_DEVICES_OUTPUTS) +
                    am.getDevices(AudioManager.GET_DEVICES_INPUTS)
                for (info in devices) {
                    val isBtAudio = info.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                        info.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
                        info.type == AudioDeviceInfo.TYPE_HEARING_AID ||
                        info.type == 26 || // TYPE_BLE_HEADSET
                        info.type == 27 || // TYPE_BLE_SPEAKER
                        info.type == 30    // TYPE_BLE_BROADCAST
                    if (isBtAudio) {
                        val prodName = info.productName?.toString()?.trim()
                        if (!prodName.isNullOrBlank() && !prodName.equals(Build.MODEL, ignoreCase = true)) {
                            return prodName
                        }
                    }
                }
            }
        } catch (_: Throwable) {}

        // Tier 3: Bonded devices reflection `isConnected` + recent ACL connected device
        try {
            val bonded = adapter.bondedDevices
            if (!bonded.isNullOrEmpty()) {
                for (device in bonded) {
                    try {
                        val isConnectedMethod = device.javaClass.getMethod("isConnected")
                        if (isConnectedMethod.invoke(device) == true) {
                            getBluetoothDeviceDisplayName(device)?.let { return it }
                        }
                    } catch (_: Throwable) {}
                }
            }
        } catch (_: SecurityException) {
        } catch (_: Throwable) {}

        lastAclConnectedDevice?.let { aclDev ->
            try {
                val isConnectedMethod = aclDev.javaClass.getMethod("isConnected")
                if (isConnectedMethod.invoke(aclDev) == true) {
                    getBluetoothDeviceDisplayName(aclDev)?.let { return it }
                }
            } catch (_: Throwable) {
                getBluetoothDeviceDisplayName(aclDev)?.let { return it }
            }
        }

        // Tier 4: Privileged shell fallback (`dumpsys bluetooth_manager`), skipped if bondedDevices is known empty and throttled
        var hasKnownZeroBondedDevices = false
        try {
            val bonded = adapter.bondedDevices
            if (bonded != null && bonded.isEmpty()) {
                hasKnownZeroBondedDevices = true
            }
        } catch (_: SecurityException) {
        } catch (_: Throwable) {}

        val canUseShellForBt = privilegeEngine.isShizukuGranted() ||
            (privilegeEngine.isRootGranted() && privilegeEngine.currentMode.value == PrivilegeMode.ROOT)
        if (!hasKnownZeroBondedDevices && isOffMainThread && canUseShellForBt && isAnyUiActive()) {
            val now = System.currentTimeMillis()
            if (now - lastShellBtLookupMs < 15_000L) {
                return cachedShellBtDeviceName
            }
            synchronized(shellQueryLock) {
                val nowLocked = System.currentTimeMillis()
                if (nowLocked - lastShellBtLookupMs < 15_000L) {
                    return cachedShellBtDeviceName
                }
                lastShellBtLookupMs = nowLocked
                try {
                    val btDump = privilegeEngine.executeShellWithOutput("dumpsys bluetooth_manager")
                    val parsed = parseConnectedBluetoothFromShellOutput(btDump)
                    cachedShellBtDeviceName = parsed
                    if (parsed != null) return parsed
                } catch (_: Throwable) {}
            }
        }

        return null
    }

    @Volatile
    private var pendingRefreshAfterDrag: Boolean = false

    @Volatile
    var isDraggingShade: Boolean = false
        set(value) {
            val wasDragging = field
            field = value
            if (wasDragging && !value && pendingRefreshAfterDrag) {
                pendingRefreshAfterDrag = false
                refreshAllStates()
            }
        }

    private fun refreshVolumeStates() {
        audioManager?.let { am ->
            val maxMedia = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
            _mediaVolume.value = am.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxMedia

            val maxRing = am.getStreamMaxVolume(AudioManager.STREAM_RING).coerceAtLeast(1)
            _ringVolume.value = am.getStreamVolume(AudioManager.STREAM_RING).toFloat() / maxRing

            val maxAlarm = am.getStreamMaxVolume(AudioManager.STREAM_ALARM).coerceAtLeast(1)
            _alarmVolume.value = am.getStreamVolume(AudioManager.STREAM_ALARM).toFloat() / maxAlarm

            val maxNotif = am.getStreamMaxVolume(AudioManager.STREAM_NOTIFICATION).coerceAtLeast(1)
            _notificationVolume.value = am.getStreamMaxVolume(AudioManager.STREAM_NOTIFICATION).let {
                am.getStreamVolume(AudioManager.STREAM_NOTIFICATION).toFloat() / it.coerceAtLeast(1)
            }
            _ringerMode.value = try {
                am.ringerMode
            } catch (_: Throwable) {
                AudioManager.RINGER_MODE_NORMAL
            }
        }
    }

    private fun refreshBatteryState() {
        try {
            val batteryStatus = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            if (batteryStatus != null) {
                val level = batteryStatus.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                val scale = batteryStatus.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
                if (level >= 0 && scale > 0) {
                    _batteryPercentage.value = (level * 100 / scale).coerceIn(0, 100)
                }
                val status = batteryStatus.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
                _isBatteryCharging.value =
                    status == BatteryManager.BATTERY_STATUS_CHARGING ||
                        status == BatteryManager.BATTERY_STATUS_FULL
            } else {
                val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
                val cap = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: -1
                if (cap in 0..100) {
                    _batteryPercentage.value = cap
                }
                _isBatteryCharging.value = bm?.isCharging == true
            }
        } catch (_: Throwable) {}
    }

    /**
     * Automatic Real-Time State Mirroring:
     * Reflects live system states into StateFlows so the UI mirrors stock SystemUI immediately.
     */
    fun refreshAllStates() {
        if (isDraggingShade) {
            pendingRefreshAfterDrag = true
            return
        }
        scope.launch(Dispatchers.IO) {
            val wifi = runCatching { wifiManager?.isWifiEnabled == true }.getOrDefault(false)
            val bt = runCatching { bluetoothManager?.adapter?.isEnabled == true }.getOrDefault(false)
            val mobile = isMobileDataActive(context)
            val hotspot = isHotspotActive(context)
            val autoRotate = Settings.System.getInt(contentResolver, Settings.System.ACCELEROMETER_ROTATION, 0) == 1
            val airplane = Settings.Global.getInt(contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0) == 1
            val dndFilter = notificationManager?.currentInterruptionFilter ?: NotificationManager.INTERRUPTION_FILTER_ALL
            val dnd = dndFilter != NotificationManager.INTERRUPTION_FILTER_ALL
            val loc = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    locationManager?.isLocationEnabled == true
                } else {
                    locationManager?.isProviderEnabled(LocationManager.GPS_PROVIDER) == true ||
                    locationManager?.isProviderEnabled(LocationManager.NETWORK_PROVIDER) == true
                }
            }.getOrDefault(false)
            val powerSave = runCatching {
                powerManager?.isPowerSaveMode == true ||
                    Settings.Global.getInt(contentResolver, "low_power", 0) == 1
            }.getOrDefault(false)
            val nfc = runCatching { nfcAdapter?.isEnabled == true }.getOrDefault(false)
            val currentBrightness = Settings.System.getInt(contentResolver, Settings.System.SCREEN_BRIGHTNESS, 128)
            val autoBrightness = try {
                Settings.System.getInt(
                    contentResolver,
                    Settings.System.SCREEN_BRIGHTNESS_MODE,
                    Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
                ) == Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC
            } catch (_: Exception) {
                false
            }
            val darkTheme = if (System.currentTimeMillis() >= ignoreDarkModeObserverUntil) checkDarkThemeState() else _isDarkThemeEnabled.value
            val aod = Settings.Secure.getInt(contentResolver, "doze_always_on", 0) == 1
            val ambient = Settings.Secure.getInt(contentResolver, "doze_enabled", 0) == 1
            val timeout = Settings.System.getInt(contentResolver, "screen_off_timeout", 30000)
            val caffeine = timeout >= 600000 || timeout == 2147483647
            val headsUp = try {
                Settings.Global.getInt(contentResolver, "heads_up_notifications_enabled", 1) == 1
            } catch (e: Exception) { true }

            var curMedia = 0f
            var curRing = 0f
            var curAlarm = 0f
            var curNotif = 0f
            audioManager?.let { am ->
                val maxMedia = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                curMedia = am.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxMedia

                val maxRing = am.getStreamMaxVolume(AudioManager.STREAM_RING).coerceAtLeast(1)
                curRing = am.getStreamVolume(AudioManager.STREAM_RING).toFloat() / maxRing

                val maxAlarm = am.getStreamMaxVolume(AudioManager.STREAM_ALARM).coerceAtLeast(1)
                curAlarm = am.getStreamVolume(AudioManager.STREAM_ALARM).toFloat() / maxAlarm

                val maxNotif = am.getStreamMaxVolume(AudioManager.STREAM_NOTIFICATION).coerceAtLeast(1)
                curNotif = am.getStreamVolume(AudioManager.STREAM_NOTIFICATION).toFloat() / maxNotif
            }

            val wifiConnected = if (wifi) runCatching { checkWifiConnected() }.getOrDefault(false) else false
            val resolvedWifiSsid = if (wifiConnected) runCatching { resolveWifiSsid() }.getOrNull() else null
            val resolvedBtName = if (bt) runCatching { resolveConnectedBluetoothDevice() }.getOrNull() else null
            val resolvedBtBat = if (bt && !resolvedBtName.isNullOrBlank()) runCatching { resolveConnectedBluetoothBatteryLevel() }.getOrNull() else null

            _isWifiEnabled.value = wifi
            _isWifiConnected.value = wifiConnected
            _wifiSsid.value = resolvedWifiSsid
            _isBluetoothEnabled.value = bt
            _bluetoothDeviceName.value = resolvedBtName
            _bluetoothBatteryLevel.value = resolvedBtBat
            _isCellularEnabled.value = mobile
            _isHotspotEnabled.value = hotspot
            _isAutoRotateEnabled.value = autoRotate
            _isAirplaneModeEnabled.value = airplane
            _isDndEnabled.value = dnd
            _isLocationEnabled.value = loc
            _isBatterySaverEnabled.value = powerSave
            _isNfcEnabled.value = nfc
            _brightness.value = currentBrightness
            _isAutoBrightnessEnabled.value = autoBrightness
            if (System.currentTimeMillis() >= ignoreDarkModeObserverUntil) {
                _isDarkThemeEnabled.value = darkTheme
            }
            _isAodEnabled.value = aod
            _isAmbientDisplayEnabled.value = ambient
            _isCaffeineEnabled.value = caffeine
            _isHeadsUpEnabled.value = headsUp

            audioManager?.let { am ->
                _mediaVolume.value = curMedia
                _ringVolume.value = curRing
                _alarmVolume.value = curAlarm
                _notificationVolume.value = curNotif
                _ringerMode.value = try {
                    am.ringerMode
                } catch (_: Throwable) {
                    AudioManager.RINGER_MODE_NORMAL
                }
            }
            refreshBatteryState()
        }
    }

    private fun registerTrackedObserver(uri: android.net.Uri?, observer: ContentObserver) {
        if (uri == null || isDestroyed) return
        try {
            contentResolver.registerContentObserver(uri, true, observer)
            synchronized(registeredObservers) {
                registeredObservers.add(observer)
            }
        } catch (_: Throwable) {}
    }

    private fun registerObservers() {
        if (isDestroyed) return

        // Observer for Auto-Rotate
        registerTrackedObserver(
            Settings.System.getUriFor(Settings.System.ACCELEROMETER_ROTATION),
            object : ContentObserver(handler) {
                override fun onChange(selfChange: Boolean) {
                    val enabled = Settings.System.getInt(contentResolver, Settings.System.ACCELEROMETER_ROTATION, 0) == 1
                    _isAutoRotateEnabled.value = enabled
                }
            }
        )

        // Observer for Brightness
        registerTrackedObserver(
            Settings.System.getUriFor(Settings.System.SCREEN_BRIGHTNESS),
            object : ContentObserver(handler) {
                override fun onChange(selfChange: Boolean) {
                    val bright = Settings.System.getInt(contentResolver, Settings.System.SCREEN_BRIGHTNESS, 128)
                    _brightness.value = bright
                }
            }
        )

        // Observer for Auto-Brightness Mode
        registerTrackedObserver(
            Settings.System.getUriFor(Settings.System.SCREEN_BRIGHTNESS_MODE),
            object : ContentObserver(handler) {
                override fun onChange(selfChange: Boolean) {
                    val auto = try {
                        Settings.System.getInt(
                            contentResolver,
                            Settings.System.SCREEN_BRIGHTNESS_MODE,
                            Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
                        ) == Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC
                    } catch (_: Exception) {
                        false
                    }
                    _isAutoBrightnessEnabled.value = auto
                }
            }
        )

        // Observer for Airplane Mode
        registerTrackedObserver(
            Settings.Global.getUriFor(Settings.Global.AIRPLANE_MODE_ON),
            object : ContentObserver(handler) {
                override fun onChange(selfChange: Boolean) {
                    val enabled = Settings.Global.getInt(contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0) == 1
                    _isAirplaneModeEnabled.value = enabled
                }
            }
        )

        // Observer for Mobile Data
        try {
            registerTrackedObserver(
                Settings.Global.getUriFor("mobile_data"),
                object : ContentObserver(handler) {
                    override fun onChange(selfChange: Boolean) {
                        _isCellularEnabled.value = isMobileDataActive(context)
                    }
                }
            )
        } catch (e: Exception) {
            Log.w("NativeTileManager", "mobile_data observer error: ${e.message}")
        }

        // Observer for Wi-Fi setting
        try {
            registerTrackedObserver(
                Settings.Global.getUriFor("wifi_on"),
                object : ContentObserver(handler) {
                    override fun onChange(selfChange: Boolean) {
                        val enabled = wifiManager?.isWifiEnabled == true
                        _isWifiEnabled.value = enabled
                        if (!enabled) {
                            _isWifiConnected.value = false
                            _wifiSsid.value = null
                            cachedCallbackWifiSsid = null
                        } else {
                            scope.launch(Dispatchers.IO) {
                                val isConn = checkWifiConnected()
                                val ssid = if (isConn) resolveWifiSsid() else null
                                _isWifiConnected.value = isConn
                                _wifiSsid.value = ssid
                            }
                        }
                    }
                }
            )
        } catch (_: Exception) {}

        // Observer for Location Setting (turning Location ON unlocks SSID reading on Android 10+)
        try {
            registerTrackedObserver(
                Settings.Secure.getUriFor("location_mode"),
                object : ContentObserver(handler) {
                    override fun onChange(selfChange: Boolean) {
                        val locEnabled = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                            locationManager?.isLocationEnabled == true
                        } else {
                            locationManager?.isProviderEnabled(LocationManager.GPS_PROVIDER) == true ||
                            locationManager?.isProviderEnabled(LocationManager.NETWORK_PROVIDER) == true
                        }
                        _isLocationEnabled.value = locEnabled
                        if (locEnabled && _isWifiEnabled.value) {
                            scope.launch(Dispatchers.IO) {
                                val isConn = checkWifiConnected()
                                val ssid = if (isConn) resolveWifiSsid() else null
                                _isWifiConnected.value = isConn
                                _wifiSsid.value = ssid
                            }
                        }
                    }
                }
            )
        } catch (_: Exception) {}

        // Observer for Battery Saver
        try {
            registerTrackedObserver(
                Settings.Global.getUriFor("low_power"),
                object : ContentObserver(handler) {
                    override fun onChange(selfChange: Boolean) {
                        _isBatterySaverEnabled.value = powerManager?.isPowerSaveMode == true ||
                                Settings.Global.getInt(contentResolver, "low_power", 0) == 1
                    }
                }
            )
        } catch (_: Exception) {
            // Ignore if setting is restricted
        }

        // Observer for Dark Theme / Night Mode
        SystemThemeObserver.init(context)
        themeCollectorJob?.cancel()
        themeCollectorJob = scope.launch {
            SystemThemeObserver.isDarkTheme.collect { dark ->
                if (System.currentTimeMillis() >= ignoreDarkModeObserverUntil) {
                    _isDarkThemeEnabled.value = dark
                }
            }
        }
        try {
            registerTrackedObserver(
                Settings.Secure.getUriFor("ui_night_mode"),
                object : ContentObserver(handler) {
                    override fun onChange(selfChange: Boolean) {
                        if (System.currentTimeMillis() < ignoreDarkModeObserverUntil) {
                            return
                        }
                        _isDarkThemeEnabled.value = checkDarkThemeState()
                    }
                }
            )
        } catch (e: Exception) {
            Log.w("NativeTileManager", "ui_night_mode observer error: ${e.message}")
        }

        // Observer for Always-On Display (AOD)
        try {
            registerTrackedObserver(
                Settings.Secure.getUriFor("doze_always_on"),
                object : ContentObserver(handler) {
                    override fun onChange(selfChange: Boolean) {
                        val enabled = Settings.Secure.getInt(contentResolver, "doze_always_on", 0) == 1
                        _isAodEnabled.value = enabled
                    }
                }
            )
        } catch (e: Exception) {
            Log.w("NativeTileManager", "doze_always_on observer error: ${e.message}")
        }

        // Observer for Ambient Display
        try {
            registerTrackedObserver(
                Settings.Secure.getUriFor("doze_enabled"),
                object : ContentObserver(handler) {
                    override fun onChange(selfChange: Boolean) {
                        val enabled = Settings.Secure.getInt(contentResolver, "doze_enabled", 0) == 1
                        _isAmbientDisplayEnabled.value = enabled
                    }
                }
            )
        } catch (e: Exception) {
            Log.w("NativeTileManager", "doze_enabled observer error: ${e.message}")
        }

        // Observer for Caffeine (Keep Screen Awake)
        try {
            registerTrackedObserver(
                Settings.System.getUriFor("screen_off_timeout"),
                object : ContentObserver(handler) {
                    override fun onChange(selfChange: Boolean) {
                        val t = Settings.System.getInt(contentResolver, "screen_off_timeout", 30000)
                        _isCaffeineEnabled.value = t >= 600000 || t == 2147483647
                    }
                }
            )
        } catch (e: Exception) {
            Log.w("NativeTileManager", "screen_off_timeout observer error: ${e.message}")
        }

        // Observer for Heads Up Notifications
        try {
            registerTrackedObserver(
                Settings.Global.getUriFor("heads_up_notifications_enabled"),
                object : ContentObserver(handler) {
                    override fun onChange(selfChange: Boolean) {
                        val enabled = Settings.Global.getInt(contentResolver, "heads_up_notifications_enabled", 1) == 1
                        _isHeadsUpEnabled.value = enabled
                    }
                }
            )
        } catch (_: Exception) {}

        // Network Callbacks (Wi-Fi with location info for SSID + Cellular)
        registerWifiNetworkCallback()
        connectivityManager?.let { cm ->
            try {
                val cellRequest = NetworkRequest.Builder()
                    .addTransportType(NetworkCapabilities.TRANSPORT_CELLULAR)
                    .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                    .build()
                val cellCb = object : ConnectivityManager.NetworkCallback() {
                    override fun onAvailable(network: Network) {
                        _isCellularEnabled.value = true
                    }
                    override fun onLost(network: Network) {
                        _isCellularEnabled.value = isMobileDataActive(context)
                    }
                }
                cellNetworkCallback = cellCb
                cm.registerNetworkCallback(cellRequest, cellCb)
            } catch (_: Throwable) {}
        }

        // Zero-permission AudioDeviceCallback for instant Bluetooth audio device name updates
        try {
            val audioCb = object : AudioDeviceCallback() {
                override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
                    scope.launch(Dispatchers.IO) {
                        val btOn = try { bluetoothManager?.adapter?.isEnabled == true } catch (_: Throwable) { false }
                        _isBluetoothEnabled.value = btOn
                        val name = if (btOn) resolveConnectedBluetoothDevice() else null
                        _bluetoothDeviceName.value = name
                        _bluetoothBatteryLevel.value = if (btOn && !name.isNullOrBlank()) resolveConnectedBluetoothBatteryLevel() else null
                    }
                }

                override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
                    scope.launch(Dispatchers.IO) {
                        val btOn = try { bluetoothManager?.adapter?.isEnabled == true } catch (_: Throwable) { false }
                        _isBluetoothEnabled.value = btOn
                        val name = if (btOn) resolveConnectedBluetoothDevice() else null
                        _bluetoothDeviceName.value = name
                        _bluetoothBatteryLevel.value = if (btOn && !name.isNullOrBlank()) resolveConnectedBluetoothBatteryLevel() else null
                    }
                }
            }
            audioDeviceCallback = audioCb
            audioManager?.registerAudioDeviceCallback(audioCb, handler)
        } catch (_: Throwable) {}

        // Comprehensive BroadcastReceiver for real-time system state synchronization
        val filter = IntentFilter().apply {
            addAction(WifiManager.WIFI_STATE_CHANGED_ACTION)
            addAction(WifiManager.NETWORK_STATE_CHANGED_ACTION)
            addAction(WifiManager.SUPPLICANT_STATE_CHANGED_ACTION)
            addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
            addAction(BluetoothAdapter.ACTION_CONNECTION_STATE_CHANGED)
            addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
            addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
            addAction(BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED)
            addAction(BluetoothHeadset.ACTION_CONNECTION_STATE_CHANGED)
            addAction("android.bluetooth.device.action.BATTERY_LEVEL_CHANGED")
            addAction(NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED)
            addAction(NotificationManager.ACTION_NOTIFICATION_POLICY_CHANGED)
            addAction(LocationManager.PROVIDERS_CHANGED_ACTION)
            addAction("android.location.MODE_CHANGED")
            addAction(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
            addAction(NfcAdapter.ACTION_ADAPTER_STATE_CHANGED)
            addAction(Intent.ACTION_AIRPLANE_MODE_CHANGED)
            addAction(Intent.ACTION_CONFIGURATION_CHANGED)
            addAction("android.media.VOLUME_CHANGED_ACTION")
            addAction("android.media.RINGER_MODE_CHANGED")
            addAction("android.net.wifi.WIFI_AP_STATE_CHANGED")
            addAction("android.net.conn.TETHER_STATE_CHANGED")
            addAction("android.intent.action.ANY_DATA_STATE")
            addAction(Intent.ACTION_BATTERY_CHANGED)
        }
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, intent: Intent?) {
                when (intent?.action) {
                    WifiManager.WIFI_STATE_CHANGED_ACTION -> {
                        val state = intent.getIntExtra(WifiManager.EXTRA_WIFI_STATE, WifiManager.WIFI_STATE_UNKNOWN)
                        if (state == WifiManager.WIFI_STATE_ENABLED) {
                            _isWifiEnabled.value = true
                            scope.launch(Dispatchers.IO) {
                                val isConn = checkWifiConnected()
                                val ssid = if (isConn) resolveWifiSsid() else null
                                _isWifiConnected.value = isConn
                                _wifiSsid.value = ssid
                            }
                        } else if (state == WifiManager.WIFI_STATE_DISABLED) {
                            _isWifiEnabled.value = false
                            _isWifiConnected.value = false
                            _wifiSsid.value = null
                            cachedCallbackWifiSsid = null
                            cachedShellWifiSsid = null
                        } else {
                            val on = wifiManager?.isWifiEnabled == true
                            _isWifiEnabled.value = on
                            if (!on) {
                                _isWifiConnected.value = false
                                _wifiSsid.value = null
                                cachedCallbackWifiSsid = null
                                cachedShellWifiSsid = null
                            } else {
                                scope.launch(Dispatchers.IO) {
                                    val isConn = checkWifiConnected()
                                    val ssid = if (isConn) resolveWifiSsid() else null
                                    _isWifiConnected.value = isConn
                                    _wifiSsid.value = ssid
                                }
                            }
                        }
                    }
                    WifiManager.NETWORK_STATE_CHANGED_ACTION,
                    WifiManager.SUPPLICANT_STATE_CHANGED_ACTION -> {
                        val on = wifiManager?.isWifiEnabled == true
                        _isWifiEnabled.value = on
                        if (!on) {
                            _isWifiConnected.value = false
                            _wifiSsid.value = null
                            cachedCallbackWifiSsid = null
                        } else {
                            val isConn = checkWifiConnected()
                            if (isConn) {
                                @Suppress("DEPRECATION")
                                val wifiInfo = intent.getParcelableExtra<WifiInfo>(WifiManager.EXTRA_WIFI_INFO)
                                cleanSsid(wifiInfo?.ssid)?.let { directSsid ->
                                    cachedCallbackWifiSsid = directSsid
                                    _isWifiConnected.value = true
                                    _wifiSsid.value = directSsid
                                }
                            } else {
                                _isWifiConnected.value = false
                                _wifiSsid.value = null
                                cachedCallbackWifiSsid = null
                            }
                            scope.launch(Dispatchers.IO) {
                                val stillConn = checkWifiConnected()
                                val ssid = if (stillConn) resolveWifiSsid() else null
                                _isWifiConnected.value = stillConn
                                _wifiSsid.value = ssid
                                delay(800)
                                if (_isWifiEnabled.value) {
                                    val finalConn = checkWifiConnected()
                                    val delayedSsid = if (finalConn) resolveWifiSsid() else null
                                    _isWifiConnected.value = finalConn
                                    _wifiSsid.value = delayedSsid
                                }
                            }
                        }
                    }
                    BluetoothAdapter.ACTION_STATE_CHANGED,
                    BluetoothAdapter.ACTION_CONNECTION_STATE_CHANGED,
                    BluetoothDevice.ACTION_ACL_CONNECTED,
                    BluetoothDevice.ACTION_ACL_DISCONNECTED,
                    BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED,
                    BluetoothHeadset.ACTION_CONNECTION_STATE_CHANGED -> {
                        @Suppress("DEPRECATION")
                        val extraDevice = intent.getParcelableExtra<BluetoothDevice>(BluetoothDevice.EXTRA_DEVICE)
                        if (intent.action == BluetoothDevice.ACTION_ACL_CONNECTED && extraDevice != null) {
                            lastAclConnectedDevice = extraDevice
                        } else if (intent.action == BluetoothDevice.ACTION_ACL_DISCONNECTED && extraDevice != null) {
                            if (lastAclConnectedDevice?.address == extraDevice.address) {
                                lastAclConnectedDevice = null
                            }
                            cachedShellBtDeviceName = null
                        }
                        val on = try { bluetoothManager?.adapter?.isEnabled == true } catch (_: Throwable) { false }
                        _isBluetoothEnabled.value = on
                        if (!on) {
                            lastAclConnectedDevice = null
                            cachedShellBtDeviceName = null
                            _bluetoothDeviceName.value = null
                            _bluetoothBatteryLevel.value = null
                        } else {
                            initBluetoothProfileProxies()
                            scope.launch(Dispatchers.IO) {
                                val name = resolveConnectedBluetoothDevice()
                                _bluetoothDeviceName.value = name
                                _bluetoothBatteryLevel.value = if (!name.isNullOrBlank()) resolveConnectedBluetoothBatteryLevel() else null
                                delay(800)
                                if (_isBluetoothEnabled.value) {
                                    val updatedName = resolveConnectedBluetoothDevice()
                                    _bluetoothDeviceName.value = updatedName
                                    _bluetoothBatteryLevel.value = if (!updatedName.isNullOrBlank()) resolveConnectedBluetoothBatteryLevel() else null
                                }
                            }
                        }
                    }
                    "android.bluetooth.device.action.BATTERY_LEVEL_CHANGED" -> {
                        val level = intent.getIntExtra("android.bluetooth.device.extra.BATTERY_LEVEL", -1)
                        if (level in 0..100) {
                            _bluetoothBatteryLevel.value = level
                        } else {
                            scope.launch(Dispatchers.IO) {
                                _bluetoothBatteryLevel.value = resolveConnectedBluetoothBatteryLevel()
                            }
                        }
                    }
                    NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED,
                    NotificationManager.ACTION_NOTIFICATION_POLICY_CHANGED -> {
                        val filterVal = notificationManager?.currentInterruptionFilter ?: NotificationManager.INTERRUPTION_FILTER_ALL
                        _isDndEnabled.value = filterVal != NotificationManager.INTERRUPTION_FILTER_ALL
                    }
                    LocationManager.PROVIDERS_CHANGED_ACTION,
                    "android.location.MODE_CHANGED" -> {
                        val locOn = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                            locationManager?.isLocationEnabled == true
                        } else {
                            locationManager?.isProviderEnabled(LocationManager.GPS_PROVIDER) == true ||
                            locationManager?.isProviderEnabled(LocationManager.NETWORK_PROVIDER) == true
                        }
                        _isLocationEnabled.value = locOn
                        if (locOn && _isWifiEnabled.value) {
                            scope.launch(Dispatchers.IO) {
                                val ssid = resolveWifiSsid()
                                _isWifiConnected.value = checkWifiConnected() || !ssid.isNullOrBlank()
                                _wifiSsid.value = ssid
                            }
                        }
                    }
                    PowerManager.ACTION_POWER_SAVE_MODE_CHANGED -> {
                        _isBatterySaverEnabled.value = powerManager?.isPowerSaveMode == true ||
                                Settings.Global.getInt(contentResolver, "low_power", 0) == 1
                    }
                    NfcAdapter.ACTION_ADAPTER_STATE_CHANGED -> {
                        val state = intent.getIntExtra(NfcAdapter.EXTRA_ADAPTER_STATE, NfcAdapter.STATE_OFF)
                        _isNfcEnabled.value = (state == NfcAdapter.STATE_ON) || nfcAdapter?.isEnabled == true
                    }
                    Intent.ACTION_AIRPLANE_MODE_CHANGED -> {
                        _isAirplaneModeEnabled.value = intent.getBooleanExtra("state", Settings.Global.getInt(contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0) == 1)
                    }
                    Intent.ACTION_CONFIGURATION_CHANGED -> {
                        if (System.currentTimeMillis() >= ignoreDarkModeObserverUntil) {
                            _isDarkThemeEnabled.value = checkDarkThemeState()
                        }
                    }
                    "android.media.VOLUME_CHANGED_ACTION",
                    "android.media.RINGER_MODE_CHANGED" -> {
                        refreshVolumeStates()
                    }
                    "android.net.wifi.WIFI_AP_STATE_CHANGED" -> {
                        val apState = intent.getIntExtra("wifi_state", 11)
                        // 13 = WIFI_AP_STATE_ENABLED, 12 = WIFI_AP_STATE_ENABLING
                        _isHotspotEnabled.value = (apState == 13 || apState == 12)
                    }
                    "android.net.conn.TETHER_STATE_CHANGED" -> {
                        _isHotspotEnabled.value = isHotspotActive(context)
                    }
                    "android.intent.action.ANY_DATA_STATE" -> {
                        _isCellularEnabled.value = isMobileDataActive(context)
                    }
                    Intent.ACTION_BATTERY_CHANGED -> {
                        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
                        if (level >= 0 && scale > 0) {
                            _batteryPercentage.value = (level * 100 / scale).coerceIn(0, 100)
                        }
                        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
                        _isBatteryCharging.value =
                            status == BatteryManager.BATTERY_STATUS_CHARGING ||
                                status == BatteryManager.BATTERY_STATUS_FULL
                    }
                    else -> {
                        refreshAllStates()
                    }
                }
            }
        }
        stateBroadcastReceiver = receiver
        if (!isDestroyed) {
            try {
                ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_EXPORTED)
                isStateReceiverRegistered.set(true)
            } catch (_: Throwable) {
                isStateReceiverRegistered.set(false)
            }
        }
    }

    private fun registerWifiNetworkCallback() {
        val cm = connectivityManager ?: return
        wifiNetworkCallback?.let { prev ->
            try {
                cm.unregisterNetworkCallback(prev)
            } catch (_: Throwable) {}
        }
        val request = NetworkRequest.Builder()
            .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
            .build()

        val callback = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            object : ConnectivityManager.NetworkCallback(FLAG_INCLUDE_LOCATION_INFO) {
                override fun onAvailable(network: Network) {
                    handleWifiNetworkAvailable(cm, network, null)
                }

                override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
                    handleWifiNetworkAvailable(cm, network, networkCapabilities)
                }

                override fun onLost(network: Network) {
                    handleWifiNetworkLost()
                }
            }
        } else {
            object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    handleWifiNetworkAvailable(cm, network, null)
                }

                override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
                    handleWifiNetworkAvailable(cm, network, networkCapabilities)
                }

                override fun onLost(network: Network) {
                    handleWifiNetworkLost()
                }
            }
        }

        try {
            cm.registerNetworkCallback(request, callback)
            wifiNetworkCallback = callback
        } catch (_: Throwable) {
            // Fallback without flags if OEM restricts FLAG_INCLUDE_LOCATION_INFO
            try {
                val fallbackCb = object : ConnectivityManager.NetworkCallback() {
                    override fun onAvailable(network: Network) {
                        handleWifiNetworkAvailable(cm, network, null)
                    }

                    override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
                        handleWifiNetworkAvailable(cm, network, networkCapabilities)
                    }

                    override fun onLost(network: Network) {
                        handleWifiNetworkLost()
                    }
                }
                cm.registerNetworkCallback(request, fallbackCb)
                wifiNetworkCallback = fallbackCb
            } catch (_: Throwable) {}
        }
    }

    private fun handleWifiNetworkAvailable(
        cm: ConnectivityManager,
        network: Network,
        providedCaps: NetworkCapabilities?
    ) {
        _isWifiEnabled.value = true
        _isWifiConnected.value = true
        val caps = providedCaps ?: try { cm.getNetworkCapabilities(network) } catch (_: Throwable) { null }
        val directSsid = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            cleanSsid((caps?.transportInfo as? WifiInfo)?.ssid)
        } else {
            null
        }
        if (directSsid != null) {
            cachedCallbackWifiSsid = directSsid
            _wifiSsid.value = directSsid
        } else {
            scope.launch(Dispatchers.IO) {
                val resolved = resolveWifiSsid()
                if (resolved != null) {
                    cachedCallbackWifiSsid = resolved
                }
                _wifiSsid.value = resolved
            }
        }
    }

    private fun handleWifiNetworkLost() {
        cachedCallbackWifiSsid = null
        cachedShellWifiSsid = null
        val enabled = wifiManager?.isWifiEnabled == true
        _isWifiEnabled.value = enabled
        if (!enabled) {
            _isWifiConnected.value = false
            _wifiSsid.value = null
        } else {
            scope.launch(Dispatchers.IO) {
                val stillConnected = checkWifiConnected()
                val ssid = if (stillConnected) resolveWifiSsid() else null
                _isWifiConnected.value = stillConnected || !ssid.isNullOrBlank()
                _wifiSsid.value = ssid
            }
        }
    }

    fun getTileActiveState(tileId: String): Boolean {
        return when (tileId) {
            "wifi" -> _isWifiEnabled.value
            "bluetooth" -> _isBluetoothEnabled.value
            "torch" -> _isTorchEnabled.value
            "autorotate" -> _isAutoRotateEnabled.value
            "dnd" -> _isDndEnabled.value
            "airplane" -> _isAirplaneModeEnabled.value
            "location" -> _isLocationEnabled.value
            "cellular" -> _isCellularEnabled.value
            "hotspot" -> _isHotspotEnabled.value
            "battery_saver" -> _isBatterySaverEnabled.value
            "nfc" -> _isNfcEnabled.value
            "dark_mode" -> _isDarkThemeEnabled.value
            "aod" -> _isAodEnabled.value
            "ambient_display" -> _isAmbientDisplayEnabled.value
            "caffeine" -> _isCaffeineEnabled.value
            "heads_up" -> _isHeadsUpEnabled.value
            "screenrecord" -> com.example.service.ScreenRecordService.isRecording.value
            else -> _customRomTileStates.value[tileId] ?: false
        }
    }

    /**
     * Universal System Tile Interoperability Execution Protocol:
     * 1. Universal Accessibility Click Simulation on stock SystemUI node.
     * 2. Direct Command & Intent Routing (Shizuku & Root Engine).
     * 3. Native SDK fallback execution.
     * 4. Automatic State Mirroring.
     */
    fun handleUniversalTileClick(tile: QsTileModel) {
        if (tile.state == TileState.UNAVAILABLE) return
        if (tile.id == "dark_mode" && _isBatterySaverEnabled.value) return
        val specifier = getTileSpecifier(tile.id)

        scope.launch {
            // Check for tile custom command overrides
            val customConfig = com.example.data.TileCommandRepository.getConfig(tile.id)
            val fallbackIntent = getTileFallbackIntent(tile.id)

            if (customConfig.isOverrideEnabled) {
                val isCurrentlyActive = getTileActiveState(tile.id)
                val targetCmd = if (isCurrentlyActive) customConfig.commandOff else customConfig.commandOn

                if (customConfig.executionMode == com.example.model.CommandExecutionMode.STANDARD) {
                    if (customConfig.customIntentAction.isNotBlank() || customConfig.customIntentPackage.isNotBlank() || customConfig.customIntentComponent.isNotBlank()) {
                        dispatchDirectStandardIntent(customConfig.customIntentAction, customConfig.customIntentPackage, customConfig.customIntentComponent)
                    } else {
                        executeNativeSdkToggle(tile.id)
                        fallbackIntent?.let {
                            try {
                                it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                context.startActivity(it)
                            } catch (e: Exception) {}
                        }
                    }
                } else {
                    if (targetCmd.isNotBlank()) {
                        privilegeEngine.executeCommandWithMode(
                            shellCommand = targetCmd,
                            mode = customConfig.executionMode,
                            fallbackIntent = fallbackIntent
                        )
                    } else {
                        val shellCmd = getTileShellCommand(tile.id, specifier)
                        if (shellCmd != null) {
                            privilegeEngine.executeCommandWithMode(
                                shellCommand = shellCmd,
                                mode = customConfig.executionMode,
                                fallbackIntent = fallbackIntent
                            )
                        }
                    }
                }
                refreshAllStates()
                return@launch
            }

            // Standard vs Shizuku vs Root SU per-tile execution mode for native tiles:
            if (customConfig.executionMode == com.example.model.CommandExecutionMode.STANDARD) {
                executeNativeSdkToggle(tile.id)
            } else {
                val shellCmd = getTileShellCommand(tile.id, specifier)
                if (shellCmd != null) {
                    privilegeEngine.executeCommandWithMode(
                        shellCommand = shellCmd,
                        mode = customConfig.executionMode,
                        fallbackIntent = fallbackIntent
                    )
                } else {
                    executeNativeSdkToggle(tile.id)
                }
            }

            refreshAllStates()
        }
    }

    private fun dispatchDirectStandardIntent(action: String, targetPackage: String, targetComponent: String) {
        try {
            val intent = Intent().apply {
                if (action.isNotBlank()) this.action = action
                if (targetPackage.isNotBlank()) setPackage(targetPackage)
                if (targetComponent.isNotBlank()) {
                    val pkg = if (targetComponent.contains("/")) targetComponent.substringBefore('/') else targetPackage
                    val cls = if (targetComponent.contains("/")) targetComponent.substringAfter('/') else targetComponent
                    val fullCls = if (cls.startsWith(".")) "$pkg$cls" else cls
                    if (pkg.isNotBlank() && fullCls.isNotBlank()) {
                        setClassName(pkg, fullCls)
                    }
                }
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            try {
                val broadcastIntent = Intent().apply {
                    if (action.isNotBlank()) this.action = action
                    if (targetPackage.isNotBlank()) setPackage(targetPackage)
                }
                context.sendBroadcast(broadcastIntent)
            } catch (ex: Exception) {}
        }
    }

    private fun executeNativeSdkToggle(tileId: String) {
        when (tileId) {
            "wifi" -> toggleWifi()
            "bluetooth" -> toggleBluetooth()
            "torch" -> toggleTorch()
            "autorotate" -> toggleAutoRotate()
            "dnd" -> toggleDnd()
            "airplane" -> toggleAirplaneMode()
            "location" -> toggleLocation()
            "cellular" -> toggleCellular()
            "hotspot" -> toggleHotspot()
            "battery_saver" -> toggleBatterySaver()
            "nfc" -> toggleNfc()
            "dark_mode" -> toggleDarkMode()
            "aod" -> toggleAod()
            "ambient_display" -> toggleAmbientDisplay()
            "caffeine" -> toggleCaffeine()
            "heads_up" -> toggleHeadsUp()
            "screenrecord" -> toggleScreenRecord()
            "settings" -> {
                try {
                    val intent = Intent(Settings.ACTION_SETTINGS).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(intent)
                } catch (e: Exception) {
                    Log.w("NativeTileManager", "Settings intent error: ${e.message}")
                }
            }
            "customize" -> {
                try {
                    val intent = Intent().apply {
                        setClassName(context.packageName, "com.example.MainActivity")
                        putExtra("TARGET_TAB", 5)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                    }
                    context.startActivity(intent)
                } catch (e: Exception) {
                    Log.w("NativeTileManager", "Customize intent error: ${e.message}")
                }
            }
            else -> {
                // Custom ROM / System tile fallback: toggle local state & launch settings intent
                toggleCustomRomState(tileId)
                getTileFallbackIntent(tileId)?.let { intent ->
                    try {
                        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        context.startActivity(intent)
                    } catch (e: Exception) {
                        // Ignore
                    }
                }
            }
        }
    }

    private fun toggleCustomRomState(tileId: String) {
        val current = _customRomTileStates.value.toMutableMap()
        val currentVal = current[tileId] ?: false
        current[tileId] = !currentVal
        _customRomTileStates.value = current
    }

    private fun getTileSearchKeywords(tileId: String): List<String> {
        return when (tileId) {
            "wifi" -> listOf("wifi", "wi-fi", "internet", "wlan", "network")
            "bluetooth" -> listOf("bluetooth", "bt", "devices")
            "torch" -> listOf("flashlight", "torch", "flash")
            "autorotate" -> listOf("auto-rotate", "autorotate", "rotation", "orientation")
            "dnd" -> listOf("do not disturb", "dnd", "zen", "priority")
            "airplane" -> listOf("airplane", "flight", "aeroplane")
            "location" -> listOf("location", "gps")
            "cellular" -> listOf("mobile data", "data", "cellular", "carrier")
            "hotspot" -> listOf("hotspot", "tethering", "portable hotspot")
            "battery_saver" -> listOf("battery saver", "power saving", "low power")
            "nfc" -> listOf("nfc", "contactless")
            "dark_mode" -> listOf("dark theme", "dark mode", "night mode")
            // Custom ROM keywords (crDroid, LineageOS, PixelExperience, etc.)
            "caffeine" -> listOf("caffeine", "stay awake", "screen timeout")
            "heads_up" -> listOf("heads up", "floating notifications", "peeking")
            "aod" -> listOf("always on", "aod", "ambient display")
            "sound_search" -> listOf("sound search", "music recognition", "identify music", "shazam")
            "cpu_info" -> listOf("cpu info", "cpu overlay", "processor info")
            "fps_info" -> listOf("fps info", "framerate", "fps overlay")
            "reading_mode" -> listOf("reading mode", "livedisplay", "night light", "eye comfort")
            "sound_profile" -> listOf("sound profile", "ringer", "vibrate", "silent")
            "screenshot" -> listOf("screenshot", "screen capture", "capture")
            "screenrecord" -> listOf("screen record", "screen recorder", "record screen")
            "settings" -> listOf("settings", "system settings", "configure", "preferences")
            "customize" -> listOf("customize", "customizer", "theme", "qs style", "quick panel")
            else -> listOf(tileId)
        }
    }

    private fun getTileSpecifier(tileId: String): String {
        return when (tileId) {
            "wifi" -> "wifi"
            "bluetooth" -> "bt"
            "torch" -> "flashlight"
            "autorotate" -> "rotation"
            "dnd" -> "dnd"
            "airplane" -> "airplane"
            "location" -> "location"
            "cellular" -> "cell"
            "hotspot" -> "hotspot"
            "battery_saver" -> "battery"
            "nfc" -> "nfc"
            "dark_mode" -> "dark"
            "caffeine" -> "caffeine"
            "heads_up" -> "heads_up"
            "aod" -> "ambient_display"
            "sound_search" -> "sound_search"
            "cpu_info" -> "cpuinfo"
            "fps_info" -> "fpsinfo"
            "reading_mode" -> "livedisplay"
            "sound_profile" -> "volume"
            "screenshot" -> "screenshot"
            "screenrecord" -> "screenrecord"
            "settings" -> "settings"
            "customize" -> "customize"
            else -> tileId
        }
    }

    private fun getTileShellCommand(tileId: String, specifier: String): String? {
        return when (tileId) {
            "wifi" -> if (!_isWifiEnabled.value) "svc wifi enable" else "svc wifi disable"
            "bluetooth" -> if (!_isBluetoothEnabled.value) "cmd bluetooth_manager enable" else "cmd bluetooth_manager disable"
            "cellular" -> if (!_isCellularEnabled.value) "svc data enable" else "svc data disable"
            "airplane" -> if (!_isAirplaneModeEnabled.value) "cmd connectivity airplane-mode enable" else "cmd connectivity airplane-mode disable"
            "battery_saver" -> if (!_isBatterySaverEnabled.value) "cmd power set-mode 1" else "cmd power set-mode 0"
            "nfc" -> if (!_isNfcEnabled.value) "svc nfc enable" else "svc nfc disable"
            "autorotate" -> "settings put system accelerometer_rotation ${if (_isAutoRotateEnabled.value) 0 else 1}"
            "location" -> "settings put secure location_mode ${if (_isLocationEnabled.value) 0 else 3}"
            "hotspot" -> if (!_isHotspotEnabled.value) "cmd connectivity tether startwifi" else "cmd connectivity tether stopwifi"
            "aod" -> if (!_isAodEnabled.value) "settings put secure doze_always_on 1" else "settings put secure doze_always_on 0"
            "ambient_display" -> if (!_isAmbientDisplayEnabled.value) "settings put secure doze_enabled 1" else "settings put secure doze_enabled 0"
            "caffeine" -> if (!_isCaffeineEnabled.value) "settings put system screen_off_timeout 2147483647" else "settings put system screen_off_timeout ${defaultCaffeineTimeout}"
            // Universal custom ROM & statusbar click-tile invocation
            else -> "cmd statusbar click-tile $specifier"
        }
    }

    private fun getTileFallbackIntent(tileId: String): Intent? {
        return when (tileId) {
            "wifi" -> Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY)
            "bluetooth" -> Intent(Settings.ACTION_BLUETOOTH_SETTINGS)
            "cellular" -> Intent(Settings.ACTION_DATA_ROAMING_SETTINGS)
            "airplane" -> Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS)
            "location" -> Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)
            "hotspot" -> Intent("android.settings.TETHER_SETTINGS")
            "autorotate", "dark_mode" -> Intent(Settings.ACTION_DISPLAY_SETTINGS)
            "dnd" -> Intent(Settings.ACTION_ZEN_MODE_PRIORITY_SETTINGS)
            "battery_saver" -> Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS)
            "nfc" -> Intent(Settings.ACTION_NFC_SETTINGS)
            "reading_mode" -> Intent(Settings.ACTION_NIGHT_DISPLAY_SETTINGS)
            "sound_profile" -> Intent(Settings.ACTION_SOUND_SETTINGS)
            "aod" -> Intent("android.settings.LOCK_SCREEN_SETTINGS")
            "ambient_display", "caffeine" -> Intent(Settings.ACTION_DISPLAY_SETTINGS)
            "heads_up" -> Intent("android.settings.NOTIFICATION_SETTINGS")
            "settings" -> Intent(Settings.ACTION_SETTINGS)
            "customize" -> Intent().apply { setClassName(context.packageName, "com.example.MainActivity"); putExtra("TARGET_TAB", 5) }
            else -> Intent(Settings.ACTION_SETTINGS)
        }
    }

    // Direct Toggles
    fun toggleWifi() {
        val target = !_isWifiEnabled.value
        _isWifiEnabled.value = target
        if (!target) {
            _isWifiConnected.value = false
            _wifiSsid.value = null
            cachedCallbackWifiSsid = null
        }
        scope.launch {
            val cmd = if (target) "svc wifi enable" else "svc wifi disable"
            val fallback = Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY)
            privilegeEngine.executeCommand(cmd, fallback)
        }
    }

    @Suppress("DEPRECATION")
    fun toggleBluetooth() {
        val target = !_isBluetoothEnabled.value
        _isBluetoothEnabled.value = target
        if (!target) {
            lastAclConnectedDevice = null
            _bluetoothDeviceName.value = null
            _bluetoothBatteryLevel.value = null
        }
        scope.launch {
            if (privilegeEngine.currentMode.value == PrivilegeMode.STANDARD && Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                val adapter = bluetoothManager?.adapter
                val hasBtPerm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
                } else {
                    ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_ADMIN) == PackageManager.PERMISSION_GRANTED
                }
                if (adapter != null && hasBtPerm) {
                    val toggled = try {
                        if (target) adapter.enable() else adapter.disable()
                    } catch (_: Throwable) {
                        false
                    }
                    if (toggled) return@launch
                }
            }
            val cmd = if (target) "cmd bluetooth_manager enable" else "cmd bluetooth_manager disable"
            val fallback = Intent(Settings.ACTION_BLUETOOTH_SETTINGS)
            privilegeEngine.executeCommand(cmd, fallback)
        }
    }

    fun toggleCellular() {
        val target = !_isCellularEnabled.value
        _isCellularEnabled.value = target
        scope.launch {
            val cmd = if (target) "svc data enable" else "svc data disable"
            val fallback = Intent(Settings.ACTION_DATA_ROAMING_SETTINGS)
            privilegeEngine.executeCommand(cmd, fallback)
        }
    }

    fun toggleWifiOrMobileData() {
        val caps = try {
            val activeNet = connectivityManager?.activeNetwork
            if (activeNet != null) connectivityManager?.getNetworkCapabilities(activeNet) else null
        } catch (_: Throwable) {
            null
        }
        when {
            caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true || (_isWifiEnabled.value && _isWifiConnected.value) -> {
                lastToggledConnectivity = "wifi"
                toggleWifi()
            }
            caps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true || _isCellularEnabled.value -> {
                lastToggledConnectivity = "cellular"
                toggleCellular()
            }
            _isWifiEnabled.value -> {
                lastToggledConnectivity = "wifi"
                toggleWifi()
            }
            else -> {
                if (lastToggledConnectivity == "cellular") {
                    toggleCellular()
                } else {
                    toggleWifi()
                }
            }
        }
    }

    fun toggleSounds() {
        val am = audioManager ?: return
        val isNormalRinger = am.ringerMode == AudioManager.RINGER_MODE_NORMAL
        val hasMediaSound = _mediaVolume.value > 0.02f
        val hasRingSound = _ringVolume.value > 0.02f && isNormalRinger
        val soundCurrentlyOn = hasMediaSound || hasRingSound

        if (soundCurrentlyOn) {
            if (_mediaVolume.value > 0.02f) savedMediaVolume = _mediaVolume.value
            if (_ringVolume.value > 0.02f) savedRingVolume = _ringVolume.value
            if (_notificationVolume.value > 0.02f) savedNotifVolume = _notificationVolume.value

            setStreamVolume(AudioManager.STREAM_MUSIC, 0f)
            try {
                if (privilegeEngine.hasNotificationPolicyPermission() ||
                    am.ringerMode != AudioManager.RINGER_MODE_SILENT
                ) {
                    am.ringerMode = AudioManager.RINGER_MODE_VIBRATE
                }
            } catch (_: SecurityException) {
            } catch (_: Throwable) {
            }
            try { setStreamVolume(AudioManager.STREAM_RING, 0f) } catch (_: Throwable) {}
            try { setStreamVolume(AudioManager.STREAM_NOTIFICATION, 0f) } catch (_: Throwable) {}
        } else {
            try {
                am.ringerMode = AudioManager.RINGER_MODE_NORMAL
            } catch (_: SecurityException) {
            } catch (_: Throwable) {
            }
            setStreamVolume(AudioManager.STREAM_MUSIC, savedMediaVolume.coerceAtLeast(0.5f))
            try { setStreamVolume(AudioManager.STREAM_RING, savedRingVolume.coerceAtLeast(0.5f)) } catch (_: Throwable) {}
            try { setStreamVolume(AudioManager.STREAM_NOTIFICATION, savedNotifVolume.coerceAtLeast(0.5f)) } catch (_: Throwable) {}
        }
        refreshVolumeStates()
    }

    fun setRingerMode(mode: Int) {
        val am = audioManager ?: return
        markInternalVolumeAdjustment()
        val targetMode = when (mode) {
            AudioManager.RINGER_MODE_SILENT -> AudioManager.RINGER_MODE_SILENT
            AudioManager.RINGER_MODE_VIBRATE -> AudioManager.RINGER_MODE_VIBRATE
            else -> AudioManager.RINGER_MODE_NORMAL
        }
        try {
            when (targetMode) {
                AudioManager.RINGER_MODE_NORMAL -> {
                    am.ringerMode = AudioManager.RINGER_MODE_NORMAL
                    if (_ringVolume.value <= 0.02f) {
                        setStreamVolume(AudioManager.STREAM_RING, savedRingVolume.coerceAtLeast(0.5f))
                    }
                    if (_notificationVolume.value <= 0.02f) {
                        setStreamVolume(AudioManager.STREAM_NOTIFICATION, savedNotifVolume.coerceAtLeast(0.5f))
                    }
                }
                AudioManager.RINGER_MODE_VIBRATE -> {
                    if (_ringVolume.value > 0.02f) savedRingVolume = _ringVolume.value
                    if (_notificationVolume.value > 0.02f) savedNotifVolume = _notificationVolume.value
                    am.ringerMode = AudioManager.RINGER_MODE_VIBRATE
                }
                AudioManager.RINGER_MODE_SILENT -> {
                    if (_ringVolume.value > 0.02f) savedRingVolume = _ringVolume.value
                    if (_notificationVolume.value > 0.02f) savedNotifVolume = _notificationVolume.value
                    if (privilegeEngine.hasNotificationPolicyPermission()) {
                        am.ringerMode = AudioManager.RINGER_MODE_SILENT
                    } else {
                        try {
                            am.ringerMode = AudioManager.RINGER_MODE_SILENT
                        } catch (_: SecurityException) {
                            // Fall back to opening DND access settings if silent mode is blocked by policy
                            try {
                                val intent = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                context.startActivity(intent)
                            } catch (_: Throwable) {}
                        }
                    }
                }
            }
            _ringerMode.value = try {
                am.ringerMode
            } catch (_: Throwable) {
                targetMode
            }
        } catch (_: Throwable) {
            _ringerMode.value = targetMode
        }
        refreshVolumeStates()
    }

    fun toggleTorch() {
        val target = !_isTorchEnabled.value
        _isTorchEnabled.value = target
        try {
            torchCameraId?.let { id ->
                cameraManager?.setTorchMode(id, target)
            }
        } catch (e: Exception) {
            Log.w("NativeTileManager", "Torch toggle error: ${e.message}")
        }
    }

    fun toggleAutoRotate() {
        val target = if (_isAutoRotateEnabled.value) 0 else 1
        _isAutoRotateEnabled.value = target == 1
        if (privilegeEngine.hasWriteSettingsPermission()) {
            try {
                Settings.System.putInt(contentResolver, Settings.System.ACCELEROMETER_ROTATION, target)
            } catch (e: Exception) {
                // Ignore
            }
        } else {
            scope.launch {
                val cmd = "settings put system accelerometer_rotation $target"
                val fallback = Intent(Settings.ACTION_DISPLAY_SETTINGS)
                privilegeEngine.executeCommand(cmd, fallback)
            }
        }
    }

    fun toggleDnd() {
        val target = !_isDndEnabled.value
        _isDndEnabled.value = target
        if (privilegeEngine.hasNotificationPolicyPermission()) {
            val filterVal = if (target) {
                NotificationManager.INTERRUPTION_FILTER_PRIORITY
            } else {
                NotificationManager.INTERRUPTION_FILTER_ALL
            }
            try {
                notificationManager?.setInterruptionFilter(filterVal)
            } catch (e: Exception) {
                // Ignore
            }
        } else {
            privilegeEngine.requestNotificationPolicyPermission()
        }
    }

    fun toggleAirplaneMode() {
        val target = if (_isAirplaneModeEnabled.value) 0 else 1
        _isAirplaneModeEnabled.value = target == 1
        scope.launch {
            val cmd = if (target == 1) "cmd connectivity airplane-mode enable" else "cmd connectivity airplane-mode disable"
            val fallback = Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS)
            privilegeEngine.executeCommand(cmd, fallback)
        }
    }

    fun toggleLocation() {
        val target = !_isLocationEnabled.value
        _isLocationEnabled.value = target
        scope.launch {
            val cmd = if (target) "settings put secure location_mode 3" else "settings put secure location_mode 0"
            val fallback = Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)
            privilegeEngine.executeCommand(cmd, fallback)
        }
    }

    fun setHotspotEnabledAndroid16(enable: Boolean) {
        try {
            val tetheringManager = context.getSystemService("tethering")
            if (tetheringManager != null) {
                if (enable) {
                    // Use Reflection to call startTethering on TetheringManager
                    val requestClass = Class.forName("android.net.TetheringManager\$TetheringRequest\$Builder")
                    val builderConstructor = requestClass.getConstructor(Int::class.javaPrimitiveType)
                    val builder = builderConstructor.newInstance(0) // TETHERING_WIFI = 0
                    
                    val setShouldShowUiMethod = requestClass.getDeclaredMethod("setShouldShowUi", Boolean::class.javaPrimitiveType)
                    setShouldShowUiMethod.invoke(builder, false)
                    
                    val buildMethod = requestClass.getDeclaredMethod("build")
                    val request = buildMethod.invoke(builder)

                    val executor = java.util.concurrent.Executors.newSingleThreadExecutor { r ->
                        Thread(r, "HotspotTetheringCallback").apply { isDaemon = true }
                    }
                    val executorShutdown = java.util.concurrent.atomic.AtomicBoolean(false)
                    fun shutdownExecutor() {
                        if (executorShutdown.compareAndSet(false, true)) {
                            try {
                                executor.shutdown()
                            } catch (_: Throwable) {}
                        }
                    }

                    val callbackClass = Class.forName("android.net.TetheringManager\$StartTetheringCallback")
                    val proxyCallback = java.lang.reflect.Proxy.newProxyInstance(
                        callbackClass.classLoader,
                        arrayOf(callbackClass)
                    ) { _, _, _ ->
                        shutdownExecutor()
                        null
                    }

                    val startTetheringMethod = tetheringManager.javaClass.getDeclaredMethod(
                        "startTethering",
                        Class.forName("android.net.TetheringManager\$TetheringRequest"),
                        java.util.concurrent.Executor::class.java,
                        callbackClass
                    )
                    try {
                        startTetheringMethod.invoke(tetheringManager, request, executor, proxyCallback)
                        scope.launch {
                            kotlinx.coroutines.delay(5_000L)
                            shutdownExecutor()
                        }
                    } catch (t: Throwable) {
                        shutdownExecutor()
                        throw t
                    }
                } else {
                    val stopTetheringMethod = tetheringManager.javaClass.getDeclaredMethod("stopTethering", Int::class.javaPrimitiveType)
                    stopTetheringMethod.invoke(tetheringManager, 0) // TETHERING_WIFI = 0
                }
            } else {
                throw Exception("TetheringManager is null")
            }
        } catch (e: Exception) {
            e.printStackTrace()
            // Fallback to Shell command if Reflection fails
            val cmd = if (enable) "cmd tethering startTethering 0 false" else "cmd tethering stopTethering 0"
            scope.launch {
                privilegeEngine.executeCommand(cmd, Intent("android.settings.TETHER_SETTINGS"))
            }
        }
    }

    fun toggleHotspot() {
        val target = !_isHotspotEnabled.value
        _isHotspotEnabled.value = target
        scope.launch {
            val currentMode = privilegeEngine.currentMode.value
            if (currentMode == PrivilegeMode.ROOT || currentMode == PrivilegeMode.SHIZUKU) {
                setHotspotEnabledAndroid16(target)
            } else {
                val intent = Intent("android.settings.TETHER_SETTINGS").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                try {
                    context.startActivity(intent)
                } catch (e: Exception) {
                    val fallbackIntent = Intent(Settings.ACTION_WIRELESS_SETTINGS).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    try { context.startActivity(fallbackIntent) } catch (ex: Exception) {}
                }
            }
        }
    }

    fun toggleBatterySaver() {
        val target = !_isBatterySaverEnabled.value
        _isBatterySaverEnabled.value = target
        scope.launch {
            val cmd = if (target) "cmd power set-mode 1" else "cmd power set-mode 0"
            val fallback = Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS)
            privilegeEngine.executeCommand(cmd, fallback)
        }
    }

    fun toggleNfc() {
        val target = !_isNfcEnabled.value
        _isNfcEnabled.value = target
        scope.launch {
            val cmd = if (target) "svc nfc enable" else "svc nfc disable"
            val fallback = Intent(Settings.ACTION_NFC_SETTINGS)
            privilegeEngine.executeCommand(cmd, fallback)
        }
    }

    fun toggleDarkMode() {
        if (_isBatterySaverEnabled.value) return
        val target = !_isDarkThemeEnabled.value
        _isDarkThemeEnabled.value = target
        ignoreDarkModeObserverUntil = System.currentTimeMillis() + 2500L
        scope.launch {
            val currentMode = privilegeEngine.currentMode.value
            if (currentMode == PrivilegeMode.ROOT || currentMode == PrivilegeMode.SHIZUKU) {
                val cmd = if (target) "cmd uimode night yes" else "cmd uimode night no"
                val fallback = Intent(Settings.ACTION_DISPLAY_SETTINGS)
                privilegeEngine.executeCommand(cmd, fallback)
            } else {
                val uiModeManager = context.getSystemService(Context.UI_MODE_SERVICE) as? android.app.UiModeManager
                if (uiModeManager != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val mode = if (target) android.app.UiModeManager.MODE_NIGHT_YES else android.app.UiModeManager.MODE_NIGHT_NO
                    try {
                        uiModeManager.setApplicationNightMode(mode)
                    } catch (e: Exception) {
                        val fallback = Intent(Settings.ACTION_DISPLAY_SETTINGS).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                        try { context.startActivity(fallback) } catch (ex: Exception) {}
                    }
                } else {
                    val fallback = Intent(Settings.ACTION_DISPLAY_SETTINGS).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                    try { context.startActivity(fallback) } catch (ex: Exception) {}
                }
            }
        }
    }

    fun toggleAod() {
        val target = !_isAodEnabled.value
        _isAodEnabled.value = target
        scope.launch {
            val currentMode = privilegeEngine.currentMode.value
            if (currentMode == PrivilegeMode.ROOT || currentMode == PrivilegeMode.SHIZUKU) {
                val cmd = if (target) "settings put secure doze_always_on 1" else "settings put secure doze_always_on 0"
                val fallback = Intent("android.settings.LOCK_SCREEN_SETTINGS")
                privilegeEngine.executeCommand(cmd, fallback)
            } else {
                val fallback = Intent("android.settings.LOCK_SCREEN_SETTINGS").apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                try { context.startActivity(fallback) } catch (ex: Exception) {
                    val displayFallback = Intent(Settings.ACTION_DISPLAY_SETTINGS).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                    try { context.startActivity(displayFallback) } catch (ex2: Exception) {}
                }
            }
        }
    }

    fun toggleAmbientDisplay() {
        val target = !_isAmbientDisplayEnabled.value
        _isAmbientDisplayEnabled.value = target
        scope.launch {
            val currentMode = privilegeEngine.currentMode.value
            if (currentMode == PrivilegeMode.ROOT || currentMode == PrivilegeMode.SHIZUKU) {
                val cmd = if (target) "settings put secure doze_enabled 1" else "settings put secure doze_enabled 0"
                val fallback = Intent(Settings.ACTION_DISPLAY_SETTINGS)
                privilegeEngine.executeCommand(cmd, fallback)
            } else {
                val fallback = Intent(Settings.ACTION_DISPLAY_SETTINGS).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                try { context.startActivity(fallback) } catch (ex: Exception) {}
            }
        }
    }

    fun toggleCaffeine() {
        val currentTimeout = Settings.System.getInt(contentResolver, "screen_off_timeout", 30000)
        val target = !_isCaffeineEnabled.value
        _isCaffeineEnabled.value = target
        scope.launch {
            if (target) {
                if (currentTimeout != 2147483647) {
                    defaultCaffeineTimeout = currentTimeout
                }
                val currentMode = privilegeEngine.currentMode.value
                if (currentMode == PrivilegeMode.ROOT || currentMode == PrivilegeMode.SHIZUKU) {
                    privilegeEngine.executeCommand("settings put system screen_off_timeout 2147483647")
                } else if (privilegeEngine.hasWriteSettingsPermission()) {
                    try {
                        Settings.System.putInt(contentResolver, Settings.System.SCREEN_OFF_TIMEOUT, 2147483647)
                    } catch (e: Exception) {
                        val fallback = Intent(Settings.ACTION_DISPLAY_SETTINGS).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                        try { context.startActivity(fallback) } catch (ex: Exception) {}
                    }
                } else {
                    val fallback = Intent(Settings.ACTION_DISPLAY_SETTINGS).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                    try { context.startActivity(fallback) } catch (ex: Exception) {}
                }
            } else {
                val restoreVal = defaultCaffeineTimeout
                val currentMode = privilegeEngine.currentMode.value
                if (currentMode == PrivilegeMode.ROOT || currentMode == PrivilegeMode.SHIZUKU) {
                    privilegeEngine.executeCommand("settings put system screen_off_timeout $restoreVal")
                } else if (privilegeEngine.hasWriteSettingsPermission()) {
                    try {
                        Settings.System.putInt(contentResolver, Settings.System.SCREEN_OFF_TIMEOUT, restoreVal)
                    } catch (e: Exception) {
                        val fallback = Intent(Settings.ACTION_DISPLAY_SETTINGS).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                        try { context.startActivity(fallback) } catch (ex: Exception) {}
                    }
                } else {
                    val fallback = Intent(Settings.ACTION_DISPLAY_SETTINGS).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                    try { context.startActivity(fallback) } catch (ex: Exception) {}
                }
            }
        }
    }

    fun toggleHeadsUp() {
        val target = !_isHeadsUpEnabled.value
        setHeadsUpEnabled(target)
    }

    fun setHeadsUpEnabled(enabled: Boolean) {
        _isHeadsUpEnabled.value = enabled
        val valInt = if (enabled) 1 else 0
        try {
            Settings.Global.putInt(contentResolver, "heads_up_notifications_enabled", valInt)
        } catch (_: Exception) {}

        scope.launch {
            if (privilegeEngine.currentMode.value != PrivilegeMode.STANDARD) {
                val cmd = "settings put global heads_up_notifications_enabled $valInt"
                privilegeEngine.executeCommand(cmd)
            }
            kotlinx.coroutines.delay(300)
            refreshAllStates()
        }
    }

    fun setBrightness(value: Int) {
        val minB = PanelPreferences.minBrightness.value
        val maxB = PanelPreferences.maxBrightness.value
        val clamped = value.coerceIn(minB, maxB)
        _brightness.value = clamped
        if (privilegeEngine.hasWriteSettingsPermission()) {
            try {
                Settings.System.putInt(contentResolver, Settings.System.SCREEN_BRIGHTNESS, clamped)
            } catch (e: Exception) {
                Log.w("NativeTileManager", "Set brightness failed: ${e.message}")
            }
        } else {
            scope.launch {
                privilegeEngine.executeCommand("settings put system screen_brightness $clamped")
            }
        }
    }

    fun toggleAutoBrightness(): Boolean {
        val current = try {
            Settings.System.getInt(
                contentResolver,
                Settings.System.SCREEN_BRIGHTNESS_MODE,
                Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
            ) == Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC
        } catch (_: Exception) {
            _isAutoBrightnessEnabled.value
        }
        val nextAuto = !current
        val nextMode = if (nextAuto) {
            Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC
        } else {
            Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
        }
        if (privilegeEngine.hasWriteSettingsPermission()) {
            return try {
                Settings.System.putInt(contentResolver, Settings.System.SCREEN_BRIGHTNESS_MODE, nextMode)
                _isAutoBrightnessEnabled.value = nextAuto
                com.example.system.ComplicationDataHub.refreshTelemetryNow()
                true
            } catch (e: Exception) {
                Log.w("NativeTileManager", "Toggle auto-brightness failed: ${e.message}")
                false
            }
        } else if (privilegeEngine.currentMode.value != PrivilegeMode.STANDARD) {
            _isAutoBrightnessEnabled.value = nextAuto
            scope.launch {
                privilegeEngine.executeCommand("settings put system screen_brightness_mode $nextMode")
                com.example.system.ComplicationDataHub.refreshTelemetryNow()
            }
            return true
        }
        return false
    }

    fun setStreamVolume(streamType: Int, fraction: Float) {
        markInternalVolumeAdjustment()
        audioManager?.let { am ->
            val max = am.getStreamMaxVolume(streamType)
            val index = (fraction * max).toInt().coerceIn(0, max)
            am.setStreamVolume(streamType, index, 0)
            when (streamType) {
                AudioManager.STREAM_MUSIC -> _mediaVolume.value = fraction
                AudioManager.STREAM_RING -> _ringVolume.value = fraction
                AudioManager.STREAM_ALARM -> _alarmVolume.value = fraction
                AudioManager.STREAM_NOTIFICATION -> _notificationVolume.value = fraction
            }
        }
    }

    fun toggleScreenRecord() {
        if (com.example.service.ScreenRecordService.isRecording.value) {
            com.example.service.ScreenRecordService.stopRecording(context)
        } else {
            com.example.service.ScreenRecordPromptActivity.start(context)
        }
    }
}
