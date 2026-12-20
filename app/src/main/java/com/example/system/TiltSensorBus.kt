package com.example.system

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.PI
import kotlin.math.atan2

/**
 * Ref-counted singleton gravity/accelerometer bus for [TiltFluidComplicationCard].
 *
 * Registers a single [SensorEventListener] (`TYPE_GRAVITY` with `TYPE_ACCELEROMETER` fallback)
 * only while at least one visible Tilt Fluid tile holds a lease via [acquire], and unregisters
 * immediately when the last tile leaves composition via [release] — guaranteeing zero background
 * battery drain while the QS shade is closed.
 */
object TiltSensorBus {
    private val lock = Any()
    private var refCount = 0
    private var sensorManager: SensorManager? = null
    private var isRegistered = false

    // Normalized horizontal tilt (-1f = tilted right, +1f = tilted left) and vertical tilt (-1f..1f)
    private val _tiltX = MutableStateFlow(0f)
    val tiltX: StateFlow<Float> = _tiltX.asStateFlow()

    private val _tiltY = MutableStateFlow(0f)
    val tiltY: StateFlow<Float> = _tiltY.asStateFlow()

    // Smoothed gravity vector for accelerometer fallback low-pass filtering
    private var filteredGx = 0f
    private var filteredGy = 9.81f

    private val listener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent?) {
            val values = event?.values ?: return
            if (values.size < 2) return
            val alpha = if (event.sensor?.type == Sensor.TYPE_GRAVITY) 0.45f else 0.18f
            filteredGx += alpha * (values[0] - filteredGx)
            filteredGy += alpha * (values[1] - filteredGy)

            // Compute horizontal roll angle in radians clamped to ±60° and map to -1f..1f
            val angleRad = atan2(filteredGx.toDouble(), filteredGy.toDouble().coerceAtLeast(1.5))
            val normalizedX = (angleRad / (PI / 3.0)).toFloat().coerceIn(-1f, 1f)
            val normalizedY = ((filteredGy / 9.81f) - 1f).coerceIn(-1f, 1f)

            _tiltX.value = normalizedX
            _tiltY.value = normalizedY
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    }

    /** Active subscriber count (exposed for testing and diagnostics). */
    val activeLeaseCount: Int
        get() = synchronized(lock) { refCount }

    /**
     * Acquires a sensor lease. Registers the hardware sensor listener on the 0 -> 1 transition.
     */
    fun acquire(context: Context) {
        synchronized(lock) {
            refCount += 1
            if (refCount == 1) {
                val mgr = runCatching {
                    context.applicationContext.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
                }.getOrNull()
                sensorManager = mgr
                if (mgr != null) {
                    val sensor = mgr.getDefaultSensor(Sensor.TYPE_GRAVITY)
                        ?: mgr.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
                    if (sensor != null) {
                        isRegistered = runCatching {
                            mgr.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME)
                        }.getOrDefault(false)
                    }
                }
            }
        }
    }

    /**
     * Releases a sensor lease. Immediately unregisters the hardware listener on the 1 -> 0 transition.
     */
    fun release() {
        synchronized(lock) {
            if (refCount <= 0) return
            refCount -= 1
            if (refCount == 0) {
                if (isRegistered) {
                    runCatching { sensorManager?.unregisterListener(listener) }
                }
                isRegistered = false
                sensorManager = null
                _tiltX.value = 0f
                _tiltY.value = 0f
            }
        }
    }

    /** Injects a synthetic tilt reading for tests or non-interactive previews. */
    fun setSyntheticTiltForTest(x: Float, y: Float = 0f) {
        _tiltX.value = x.coerceIn(-1f, 1f)
        _tiltY.value = y.coerceIn(-1f, 1f)
    }

    /** Force-resets state for unit tests. */
    fun resetForTest() {
        synchronized(lock) {
            if (isRegistered) {
                runCatching { sensorManager?.unregisterListener(listener) }
            }
            refCount = 0
            isRegistered = false
            sensorManager = null
            filteredGx = 0f
            filteredGy = 9.81f
            _tiltX.value = 0f
            _tiltY.value = 0f
        }
    }
}
