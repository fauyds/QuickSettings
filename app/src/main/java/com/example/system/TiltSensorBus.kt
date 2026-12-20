package com.example.system

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.view.Surface
import android.view.WindowManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.sqrt

/**
 * Ref-counted singleton 2D gravity + linear-acceleration bus for [TiltFluidComplicationCard].
 *
 * Exposes the true 360° screen-space 2D gravity unit vector ([gravityX], [gravityY], where
 * `+X` = screen right and `+Y` = screen down) plus high-pass inertial shake acceleration
 * ([joltX], [joltY]), automatically remapped for the device's current display rotation.
 *
 * Registers hardware listeners (`TYPE_GRAVITY` + `TYPE_LINEAR_ACCELERATION`, or `TYPE_ACCELEROMETER`
 * fallback with complementary low-pass/high-pass separation) only while at least one visible
 * Tilt Fluid tile holds a lease via [acquire], and unregisters immediately when the last tile
 * leaves composition via [release] — guaranteeing zero background battery drain while closed.
 */
object TiltSensorBus {
    private val lock = Any()
    private var refCount = 0
    private var appContext: Context? = null
    private var sensorManager: SensorManager? = null
    private var isRegistered = false
    private var hasDedicatedLinearAccel = false

    // True 2D screen-space gravity vector (+X = right, +Y = down). Upright portrait = (0f, +1f).
    private val _gravityX = MutableStateFlow(0f)
    val gravityX: StateFlow<Float> = _gravityX.asStateFlow()

    private val _gravityY = MutableStateFlow(1f)
    val gravityY: StateFlow<Float> = _gravityY.asStateFlow()

    // Legacy normalized tilt flows kept in sync for compatibility
    private val _tiltX = MutableStateFlow(0f)
    val tiltX: StateFlow<Float> = _tiltX.asStateFlow()

    private val _tiltY = MutableStateFlow(0f)
    val tiltY: StateFlow<Float> = _tiltY.asStateFlow()

    // Screen-space linear acceleration impulses (in g's, ~-3f..3f) so shakes & bumps fling liquid
    private val _joltX = MutableStateFlow(0f)
    val joltX: StateFlow<Float> = _joltX.asStateFlow()

    private val _joltY = MutableStateFlow(0f)
    val joltY: StateFlow<Float> = _joltY.asStateFlow()

    // Smoothed raw sensor gravity (in sensor frame, m/s^2) for accelerometer low-pass/high-pass split
    private var filteredSensorGx = 0f
    private var filteredSensorGy = 9.81f
    private var lastEventNanos = 0L

    private fun currentDisplayRotation(): Int {
        val ctx = appContext ?: return Surface.ROTATION_0
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                ctx.display?.rotation
            } else {
                @Suppress("DEPRECATION")
                (ctx.getSystemService(Context.WINDOW_SERVICE) as? WindowManager)?.defaultDisplay?.rotation
            }
        }.getOrNull() ?: Surface.ROTATION_0
    }

    /**
     * Converts Android sensor-frame `(sx, sy)` (in m/s², where upright portrait gravity reaction is
     * `(0, +9.81)`) into true screen-space 2D force vector `(+X = right, +Y = down)` in units of g.
     */
    private fun sensorToScreenForce(sx: Float, sy: Float): Pair<Float, Float> {
        val rot = currentDisplayRotation()
        // Remap sensor X/Y into current display orientation
        val (rx, ry) = when (rot) {
            Surface.ROTATION_90 -> (-sy) to sx
            Surface.ROTATION_180 -> (-sx) to (-sy)
            Surface.ROTATION_270 -> sy to (-sx)
            else -> sx to sy
        }
        // In display coords, upright reaction is (0, +9.81) while screen +Y points DOWN:
        // tilting right gives rx < 0 -> screenGravityX = -rx / 9.81 > 0 (pulls liquid RIGHT)
        // upright gives ry = +9.81 -> screenGravityY = +ry / 9.81 > 0 (pulls liquid DOWN)
        // upside-down gives ry = -9.81 -> screenGravityY = -1 (pulls liquid to TOP ceiling)
        return (-rx / 9.81f) to (ry / 9.81f)
    }

    private val listener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent?) {
            val values = event?.values ?: return
            if (values.size < 2) return
            val sensorType = event.sensor?.type ?: return

            when (sensorType) {
                Sensor.TYPE_LINEAR_ACCELERATION -> {
                    // Dedicated hardware linear acceleration (gravity already removed).
                    // By Newton's 1st law, accelerating the device to +X flings fluid toward -X.
                    val (fx, fy) = sensorToScreenForce(values[0], values[1])
                    val jx = fx.coerceIn(-3.0f, 3.0f)
                    val jy = fy.coerceIn(-3.0f, 3.0f)
                    _joltX.value = _joltX.value * 0.35f + jx * 0.65f
                    _joltY.value = _joltY.value * 0.35f + jy * 0.65f
                }

                Sensor.TYPE_GRAVITY -> {
                    val alpha = 0.65f
                    val prevGx = filteredSensorGx
                    val prevGy = filteredSensorGy
                    filteredSensorGx += alpha * (values[0] - filteredSensorGx)
                    filteredSensorGy += alpha * (values[1] - filteredSensorGy)

                    if (!hasDedicatedLinearAccel && lastEventNanos > 0L) {
                        val dt = ((event.timestamp - lastEventNanos) / 1_000_000_000f).coerceIn(0.005f, 0.08f)
                        val (dfx, dfy) = sensorToScreenForce(
                            (filteredSensorGx - prevGx) / dt * 0.06f,
                            (filteredSensorGy - prevGy) / dt * 0.06f
                        )
                        _joltX.value = _joltX.value * 0.45f + dfx.coerceIn(-2.5f, 2.5f) * 0.55f
                        _joltY.value = _joltY.value * 0.45f + dfy.coerceIn(-2.5f, 2.5f) * 0.55f
                    }
                    lastEventNanos = event.timestamp
                    publishGravity(filteredSensorGx, filteredSensorGy)
                }

                else -> {
                    // TYPE_ACCELEROMETER fallback: complementary low-pass (gravity) + high-pass (shake jolt)
                    val lpAlpha = 0.18f
                    filteredSensorGx += lpAlpha * (values[0] - filteredSensorGx)
                    filteredSensorGy += lpAlpha * (values[1] - filteredSensorGy)

                    val (jxRaw, jyRaw) = sensorToScreenForce(
                        values[0] - filteredSensorGx,
                        values[1] - filteredSensorGy
                    )
                    _joltX.value = _joltX.value * 0.38f + jxRaw.coerceIn(-3.0f, 3.0f) * 0.62f
                    _joltY.value = _joltY.value * 0.38f + jyRaw.coerceIn(-3.0f, 3.0f) * 0.62f

                    publishGravity(filteredSensorGx, filteredSensorGy)
                }
            }
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    }

    private fun publishGravity(sensorGx: Float, sensorGy: Float) {
        val (sx, sy) = sensorToScreenForce(sensorGx, sensorGy)
        val mag = hypot(sx.toDouble(), sy.toDouble()).toFloat()

        if (mag < 0.08f) {
            // Phone is lying nearly completely flat on a table: keep a gentle downward pull
            // so the water rests cleanly at the bottom instead of entering zero-G drift.
            _gravityX.value = _gravityX.value * 0.85f
            _gravityY.value = _gravityY.value * 0.85f + 0.35f * 0.15f
            _tiltX.value *= 0.85f
            _tiltY.value *= 0.85f
            return
        }

        // Preserve real magnitude (so shallow table tilt = gentler flow, vertical hold = full 1g)
        val clampedMag = mag.coerceIn(0.18f, 1.15f)
        val scale = clampedMag / mag
        val gx = (sx * scale).coerceIn(-1.15f, 1.15f)
        val gy = (sy * scale).coerceIn(-1.15f, 1.15f)
        _gravityX.value = gx
        _gravityY.value = gy

        val angleRad = atan2(gx.toDouble(), kotlin.math.abs(gy.toDouble()).coerceAtLeast(0.12))
        _tiltX.value = (angleRad / (PI * 0.42)).toFloat().coerceIn(-1f, 1f)
        _tiltY.value = (gy - 1f).coerceIn(-1f, 1f)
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
                appContext = context.applicationContext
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
                appContext = null
                lastEventNanos = 0L
                _gravityX.value = 0f
                _gravityY.value = 1f
                _tiltX.value = 0f
                _tiltY.value = 0f
                _joltX.value = 0f
                _joltY.value = 0f
            }
        }
    }

    /** Injects a synthetic tilt and optional jolt impulse for tests or previews. */
    fun setSyntheticTiltForTest(x: Float, y: Float = 0f, joltX: Float = 0f) {
        val clampedX = x.coerceIn(-1f, 1f)
        _tiltX.value = clampedX
        _tiltY.value = y.coerceIn(-1f, 1f)
        _gravityX.value = clampedX
        _gravityY.value = sqrt((1f - clampedX * clampedX).coerceAtLeast(0.04f))
        _joltX.value = joltX.coerceIn(-3f, 3f)
    }

    /** Injects a full 360° 2D screen-space gravity + shake vector for tests. */
    fun setSyntheticGravityForTest(
        gx: Float,
        gy: Float,
        joltX: Float = 0f,
        joltY: Float = 0f
    ) {
        _gravityX.value = gx.coerceIn(-1.5f, 1.5f)
        _gravityY.value = gy.coerceIn(-1.5f, 1.5f)
        _joltX.value = joltX.coerceIn(-3f, 3f)
        _joltY.value = joltY.coerceIn(-3f, 3f)
        _tiltX.value = gx.coerceIn(-1f, 1f)
        _tiltY.value = (gy - 1f).coerceIn(-1f, 1f)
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
            appContext = null
            filteredSensorGx = 0f
            filteredSensorGy = 9.81f
            lastEventNanos = 0L
            _gravityX.value = 0f
            _gravityY.value = 1f
            _tiltX.value = 0f
            _tiltY.value = 0f
            _joltX.value = 0f
            _joltY.value = 0f
        }
    }
}
