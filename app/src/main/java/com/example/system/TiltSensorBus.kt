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
import kotlin.math.hypot

/**
 * Ref-counted singleton gravity/accelerometer bus for [TiltFluidComplicationCard].
 *
 * Registers hardware listeners (`TYPE_GRAVITY` + `TYPE_LINEAR_ACCELERATION`, or `TYPE_ACCELEROMETER`
 * fallback with complementary low-pass/high-pass separation) only while at least one visible
 * Tilt Fluid tile holds a lease via [acquire], and unregisters immediately when the last tile
 * leaves composition via [release] — guaranteeing zero background battery drain while closed.
 */
object TiltSensorBus {
    private val lock = Any()
    private var refCount = 0
    private var sensorManager: SensorManager? = null
    private var isRegistered = false
    private var hasDedicatedLinearAccel = false

    // Normalized horizontal roll tilt (-1f..1f) and vertical gravity factor (-1f..1f)
    private val _tiltX = MutableStateFlow(0f)
    val tiltX: StateFlow<Float> = _tiltX.asStateFlow()

    private val _tiltY = MutableStateFlow(0f)
    val tiltY: StateFlow<Float> = _tiltY.asStateFlow()

    // High-pass lateral & vertical inertial jolt impulses (m/s^2 normalized to ~-2f..2f)
    // so rapid tilts, bumps, and gentle shakes physically slosh the fluid surface.
    private val _joltX = MutableStateFlow(0f)
    val joltX: StateFlow<Float> = _joltX.asStateFlow()

    private val _joltY = MutableStateFlow(0f)
    val joltY: StateFlow<Float> = _joltY.asStateFlow()

    // Smoothed gravity vector for accelerometer fallback low-pass/high-pass filtering
    private var filteredGx = 0f
    private var filteredGy = 9.81f
    private var lastGravityX = 0f
    private var lastEventNanos = 0L

    private val listener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent?) {
            val values = event?.values ?: return
            if (values.size < 2) return
            val sensorType = event.sensor?.type ?: return

            when (sensorType) {
                Sensor.TYPE_LINEAR_ACCELERATION -> {
                    // Dedicated hardware linear acceleration (gravity already removed)
                    val jx = (values[0] / 9.81f).coerceIn(-2.5f, 2.5f)
                    val jy = (values[1] / 9.81f).coerceIn(-2.5f, 2.5f)
                    _joltX.value = _joltX.value * 0.45f + jx * 0.55f
                    _joltY.value = _joltY.value * 0.45f + jy * 0.55f
                }

                Sensor.TYPE_GRAVITY -> {
                    val alpha = 0.52f
                    val prevGx = filteredGx
                    filteredGx += alpha * (values[0] - filteredGx)
                    filteredGy += alpha * (values[1] - filteredGy)

                    // Derive angular roll impulse if no dedicated linear acceleration sensor exists
                    if (!hasDedicatedLinearAccel && lastEventNanos > 0L) {
                        val dt = ((event.timestamp - lastEventNanos) / 1_000_000_000f).coerceIn(0.005f, 0.08f)
                        val dGx = ((filteredGx - prevGx) / dt / 18f).coerceIn(-2.2f, 2.2f)
                        _joltX.value = _joltX.value * 0.55f + dGx * 0.45f
                    }
                    lastEventNanos = event.timestamp
                    lastGravityX = filteredGx
                    publishTiltFromGravity(filteredGx, filteredGy)
                }

                else -> {
                    // TYPE_ACCELEROMETER fallback: separate gravity (low-pass) and linear jolt (high-pass)
                    val lpAlpha = 0.16f
                    filteredGx += lpAlpha * (values[0] - filteredGx)
                    filteredGy += lpAlpha * (values[1] - filteredGy)

                    val linearX = ((values[0] - filteredGx) / 9.81f).coerceIn(-2.5f, 2.5f)
                    val linearY = ((values[1] - filteredGy) / 9.81f).coerceIn(-2.5f, 2.5f)
                    _joltX.value = _joltX.value * 0.48f + linearX * 0.52f
                    _joltY.value = _joltY.value * 0.48f + linearY * 0.52f

                    publishTiltFromGravity(filteredGx, filteredGy)
                }
            }
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    }

    private fun publishTiltFromGravity(gx: Float, gy: Float) {
        val mag = hypot(gx.toDouble(), gy.toDouble())
        if (mag < 0.8) {
            // Device lying nearly flat on a table — gently settle toward level
            _tiltX.value *= 0.88f
            _tiltY.value *= 0.88f
            return
        }
        // Full ±75° roll sensitivity for natural sloshing even at steep tilts
        val safeGy = if (gy >= 0f) gy.coerceAtLeast(1.1f) else gy.coerceAtMost(-1.1f)
        val angleRad = atan2(gx.toDouble(), kotlin.math.abs(safeGy.toDouble()))
        val normalizedX = (angleRad / (PI * 0.42)).toFloat().coerceIn(-1f, 1f)
        val normalizedY = ((gy / 9.81f) - 1f).coerceIn(-1f, 1f)

        _tiltX.value = normalizedX
        _tiltY.value = normalizedY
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
                    val gravitySensor = mgr.getDefaultSensor(Sensor.TYPE_GRAVITY)
                    val linearSensor = mgr.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION)
                    val accelSensor = mgr.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

                    var registeredAny = false
                    hasDedicatedLinearAccel = false
                    if (gravitySensor != null) {
                        registeredAny = runCatching {
                            mgr.registerListener(listener, gravitySensor, SensorManager.SENSOR_DELAY_GAME)
                        }.getOrDefault(false)
                        if (linearSensor != null) {
                            hasDedicatedLinearAccel = runCatching {
                                mgr.registerListener(listener, linearSensor, SensorManager.SENSOR_DELAY_GAME)
                            }.getOrDefault(false)
                        }
                    } else if (accelSensor != null) {
                        registeredAny = runCatching {
                            mgr.registerListener(listener, accelSensor, SensorManager.SENSOR_DELAY_GAME)
                        }.getOrDefault(false)
                    }
                    isRegistered = registeredAny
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
                hasDedicatedLinearAccel = false
                sensorManager = null
                lastEventNanos = 0L
                _tiltX.value = 0f
                _tiltY.value = 0f
                _joltX.value = 0f
                _joltY.value = 0f
            }
        }
    }

    /** Injects a synthetic tilt and optional jolt impulse for tests or previews. */
    fun setSyntheticTiltForTest(x: Float, y: Float = 0f, joltX: Float = 0f) {
        _tiltX.value = x.coerceIn(-1f, 1f)
        _tiltY.value = y.coerceIn(-1f, 1f)
        _joltX.value = joltX.coerceIn(-2.5f, 2.5f)
    }

    /** Force-resets state for unit tests. */
    fun resetForTest() {
        synchronized(lock) {
            if (isRegistered) {
                runCatching { sensorManager?.unregisterListener(listener) }
            }
            refCount = 0
            isRegistered = false
            hasDedicatedLinearAccel = false
            sensorManager = null
            filteredGx = 0f
            filteredGy = 9.81f
            lastGravityX = 0f
            lastEventNanos = 0L
            _tiltX.value = 0f
            _tiltY.value = 0f
            _joltX.value = 0f
            _joltY.value = 0f
        }
    }
}
