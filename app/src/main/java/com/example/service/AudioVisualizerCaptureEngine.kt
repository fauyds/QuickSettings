package com.example.service

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioManager
import android.media.AudioPlaybackConfiguration
import android.media.audiofx.Visualizer
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.system.NativeTileManager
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
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sqrt

const val VISUALIZER_BAND_COUNT = 32
const val VISUALIZER_WAVEFORM_SAMPLE_COUNT = 38

/**
 * Snapshot of live device output-mix audio spectrum and waveform data captured from
 * [android.media.audiofx.Visualizer].
 */
data class AudioVisualizerFrame(
    val hasPermission: Boolean = false,
    val isPlaybackActive: Boolean = false,
    val isCapturing: Boolean = false,
    val captureError: Boolean = false,
    val bands: List<Float> = emptyList(),
    val waveform: List<Float> = emptyList(),
    val peakEnergy: Float = 0f,
    val timestampMs: Long = 0L
)

/**
 * Converts raw FFT byte output from [Visualizer.OnDataCaptureListener.onFftDataCapture] into
 * [bandCount] logarithmically spaced normalized spectrum bands in `[0f, 1f]`.
 *
 * Returns all zeros when the FFT buffer represents silence.
 */
fun computeSpectrumBandsFromFft(
    fft: ByteArray,
    bandCount: Int = VISUALIZER_BAND_COUNT
): List<Float> {
    if (bandCount <= 0) return emptyList()
    if (fft.size < 4) return List(bandCount) { 0f }

    val numBins = fft.size / 2
    if (numBins <= 1) return List(bandCount) { 0f }

    val magnitudes = FloatArray(numBins)
    magnitudes[0] = abs(fft[0].toInt()).toFloat()
    var maxMag = 0f
    for (k in 1 until numBins) {
        val re = fft[2 * k].toFloat()
        val im = fft[2 * k + 1].toFloat()
        val mag = hypot(re, im)
        magnitudes[k] = mag
        if (mag > maxMag) maxMag = mag
    }

    if (maxMag < 0.75f && magnitudes[0] < 1.5f) {
        return List(bandCount) { 0f }
    }

    val minBin = 1.0
    val maxBin = (numBins - 1).coerceAtLeast(2).toDouble()
    val logRatio = maxBin / minBin
    val denom = ln(1.0 + 181.0 * 0.28)

    return List(bandCount) { bandIdx ->
        val startPos = minBin * logRatio.pow(bandIdx.toDouble() / bandCount.toDouble())
        val endPos = minBin * logRatio.pow((bandIdx + 1).toDouble() / bandCount.toDouble())
        val startIdx = floor(startPos).toInt().coerceIn(1, numBins - 1)
        val endIdx = floor(endPos).toInt().coerceIn(startIdx, numBins - 1)

        val rawMag = if (startIdx == endIdx) {
            val frac = (startPos - startIdx).toFloat().coerceIn(0f, 1f)
            val nextIdx = (startIdx + 1).coerceAtMost(numBins - 1)
            magnitudes[startIdx] * (1f - frac) + magnitudes[nextIdx] * frac
        } else {
            var sum = 0f
            var peak = 0f
            var count = 0
            for (k in startIdx..endIdx) {
                val m = magnitudes[k]
                sum += m
                if (m > peak) peak = m
                count++
            }
            val avg = if (count > 0) sum / count else 0f
            peak * 0.62f + avg * 0.38f
        }

        // Gentle high-frequency tilt compensation so mid/treble audio detail stays crisp alongside bass
        val tilt = 0.88f + 0.52f * (bandIdx.toFloat() / bandCount.coerceAtLeast(1).toFloat())
        val compressed = ln(1.0 + (rawMag * tilt).toDouble() * 0.28) / denom
        compressed.toFloat().coerceIn(0f, 1f)
    }
}

/**
 * Converts unsigned 8-bit PCM bytes from [Visualizer.OnDataCaptureListener.onWaveFormDataCapture]
 * into [sampleCount] signed peak-preserving waveform amplitudes in `[-1f, 1f]`.
 *
 * Returns all zeros when the buffer represents silence (`128` +/- 1 LSB).
 */
fun computeWaveformSamples(
    waveformBytes: ByteArray,
    sampleCount: Int = VISUALIZER_WAVEFORM_SAMPLE_COUNT
): List<Float> {
    if (sampleCount <= 0) return emptyList()
    if (waveformBytes.isEmpty()) return List(sampleCount) { 0f }

    val signed = FloatArray(waveformBytes.size)
    var maxAbs = 0f
    for (i in waveformBytes.indices) {
        val sample = ((waveformBytes[i].toInt() and 0xFF) - 128) / 128f
        signed[i] = sample
        val absS = abs(sample)
        if (absS > maxAbs) maxAbs = absS
    }

    if (maxAbs <= 0.0085f) {
        return List(sampleCount) { 0f }
    }

    val n = signed.size
    return List(sampleCount) { idx ->
        val start = ((idx.toLong() * n) / sampleCount).toInt().coerceIn(0, n - 1)
        val end = (((idx + 1).toLong() * n) / sampleCount).toInt().coerceIn(start + 1, n)
        var strongest = 0f
        for (j in start until end) {
            if (abs(signed[j]) > abs(strongest)) {
                strongest = signed[j]
            }
        }
        strongest.coerceIn(-1f, 1f)
    }
}

/**
 * Asymmetric temporal smoothing for spectrum bands (fast transient rise, smooth decay to zero).
 */
fun smoothSpectrumBands(
    previous: List<Float>,
    target: List<Float>,
    attackAlpha: Float = 0.72f,
    decayAlpha: Float = 0.28f
): List<Float> {
    if (target.isEmpty()) return emptyList()
    return List(target.size) { idx ->
        val prev = previous.getOrElse(idx) { 0f }
        val tgt = target[idx].coerceIn(0f, 1f)
        val alpha = if (tgt >= prev) attackAlpha else decayAlpha
        val blended = prev + (tgt - prev) * alpha
        if (blended < 0.004f && tgt <= 0.004f) 0f else blended.coerceIn(0f, 1f)
    }
}

/**
 * Smooth temporal blending for signed waveform points.
 */
fun smoothWaveformSamples(
    previous: List<Float>,
    target: List<Float>,
    blendAlpha: Float = 0.62f
): List<Float> {
    if (target.isEmpty()) return emptyList()
    return List(target.size) { idx ->
        val prev = previous.getOrElse(idx) { 0f }
        val tgt = target[idx].coerceIn(-1f, 1f)
        val blended = prev + (tgt - prev) * blendAlpha
        if (abs(blended) < 0.004f && abs(tgt) <= 0.004f) 0f else blended.coerceIn(-1f, 1f)
    }
}

/**
 * Linearly samples real captured spectrum [bands] at bar index [index] out of [count] bars
 * scaled by [amplitudeBoost]. Never generates placeholder values when silent/empty.
 */
fun sampleSpectrumBand(
    bands: List<Float>,
    index: Int,
    count: Int,
    amplitudeBoost: Float = 1.0f
): Float {
    if (bands.isEmpty() || count <= 0) return 0f
    if (bands.size == 1) return (bands[0] * amplitudeBoost).coerceIn(0f, 1f)
    val t = if (count <= 1) 0f else (index.toFloat() / (count - 1).toFloat()).coerceIn(0f, 1f)
    val scaled = t * (bands.size - 1)
    val low = scaled.toInt().coerceIn(0, bands.size - 1)
    val high = (low + 1).coerceAtMost(bands.size - 1)
    val frac = scaled - low
    val interpolated = bands[low] * (1f - frac) + bands[high] * frac
    return (interpolated * amplitudeBoost).coerceIn(0f, 1f)
}

/**
 * Linearly interpolates real captured [waveform] samples at normalized [fraction] in `[0f, 1f]`.
 */
fun sampleWaveformAmplitude(
    waveform: List<Float>,
    fraction: Float,
    amplitudeBoost: Float = 1.0f
): Float {
    if (waveform.isEmpty()) return 0f
    if (waveform.size == 1) return (waveform[0] * amplitudeBoost).coerceIn(-1f, 1f)
    val clamped = fraction.coerceIn(0f, 1f)
    val scaled = clamped * (waveform.size - 1)
    val low = scaled.toInt().coerceIn(0, waveform.size - 1)
    val high = (low + 1).coerceAtMost(waveform.size - 1)
    val frac = scaled - low
    val interpolated = waveform[low] * (1f - frac) + waveform[high] * frac
    return (interpolated * amplitudeBoost).coerceIn(-1f, 1f)
}

/**
 * Singleton engine driving real-time audio spectrum & waveform capture via Android's
 * [Visualizer] API on output mix session `0`.
 *
 * Strictly event- and reference-count driven:
 * - Only allocates [Visualizer] while one or more UI consumers are visible AND audio playback
 *   is active AND `RECORD_AUDIO` permission is granted.
 * - Releases the audio effect immediately once paused or when all consumers detach.
 * - Never fabricates fake/placeholder waveform or harmonic animations.
 */
object AudioVisualizerCaptureEngine {

    private const val TAG = "AudioVisualizerEngine"

    private val engineScope = CoroutineScope(Dispatchers.Main.immediate + SupervisorJob())
    private val mainHandler = Handler(Looper.getMainLooper())
    private val lock = Any()
    private val captureDataLock = Any()

    private val consumers = ConcurrentHashMap.newKeySet<String>()

    private val _frame = MutableStateFlow(AudioVisualizerFrame())
    val frame: StateFlow<AudioVisualizerFrame> = _frame.asStateFlow()

    @Volatile
    private var appContext: Context? = null
    @Volatile
    private var visualizer: Visualizer? = null
    @Volatile
    private var playbackCallback: AudioManager.AudioPlaybackCallback? = null
    @Volatile
    private var hasActivePlaybackConfigs = false
    private var monitorJob: Job? = null

    @Volatile
    private var latestBands: List<Float> = emptyList()
    @Volatile
    private var latestWaveform: List<Float> = emptyList()
    @Volatile
    private var lastCaptureTimestampMs: Long = 0L

    fun hasAudioPermission(context: Context): Boolean {
        return runCatching {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
        }.getOrDefault(false)
    }

    fun isPlaybackActiveNow(context: Context): Boolean {
        val audioManagerPlaying = runCatching {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            am?.isMusicActive == true
        }.getOrDefault(false)
        val realMediaSessionPlaying = MediaSessionManagerHelper.hasRealPlayingMedia()
        return audioManagerPlaying || realMediaSessionPlaying || hasActivePlaybackConfigs
    }

    fun requestAudioPermission(context: Context, collapsePanelIfOverlay: Boolean = true) {
        if (collapsePanelIfOverlay) {
            runCatching { QuickPanelAccessibilityService.hideCustomPanel() }
            runCatching { QuickSettingsOverlayService.instance?.hideOverlayPanelSmoothly() }
        }
        VisualizerPermissionPromptActivity.start(context)
    }

    fun acquireConsumer(context: Context, consumerKey: String) {
        val appCtx = context.applicationContext ?: context
        appContext = appCtx
        consumers.add(consumerKey)
        registerPlaybackCallbackIfNeeded(appCtx)
        startMonitorLoopIfNeeded()
        evaluateCaptureState(appCtx)
    }

    fun releaseConsumer(consumerKey: String) {
        consumers.remove(consumerKey)
        if (consumers.isEmpty()) {
            stopAndReleaseEverything()
        }
    }

    fun refreshPermissionAndPlayback(context: Context) {
        val appCtx = context.applicationContext ?: context
        appContext = appCtx
        evaluateCaptureState(appCtx)
    }

    private fun registerPlaybackCallbackIfNeeded(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        synchronized(lock) {
            if (playbackCallback != null) return
            val am = runCatching {
                context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            }.getOrNull() ?: return
            val cb = object : AudioManager.AudioPlaybackCallback() {
                override fun onPlaybackConfigChanged(configs: MutableList<AudioPlaybackConfiguration>?) {
                    hasActivePlaybackConfigs = !configs.isNullOrEmpty()
                    appContext?.let { evaluateCaptureState(it) }
                }
            }
            runCatching {
                hasActivePlaybackConfigs = am.activePlaybackConfigurations.isNotEmpty()
                am.registerAudioPlaybackCallback(cb, mainHandler)
                playbackCallback = cb
            }.onFailure { err ->
                Log.w(TAG, "Unable to register AudioPlaybackCallback: ${err.message}")
            }
        }
    }

    private fun startMonitorLoopIfNeeded() {
        if (monitorJob?.isActive == true) return
        monitorJob = engineScope.launch {
            while (isActive && consumers.isNotEmpty()) {
                val ctx = appContext
                if (ctx != null) {
                    evaluateCaptureState(ctx)
                }
                delay(if (_frame.value.isPlaybackActive) 350L else 850L)
            }
            monitorJob = null
        }
    }

    private fun evaluateCaptureState(context: Context) {
        val permitted = hasAudioPermission(context)
        val playing = isPlaybackActiveNow(context)

        if (!permitted || consumers.isEmpty()) {
            releaseVisualizerOnly()
            latestBands = emptyList()
            latestWaveform = emptyList()
            _frame.value = AudioVisualizerFrame(
                hasPermission = permitted,
                isPlaybackActive = playing,
                isCapturing = false,
                captureError = false,
                bands = emptyList(),
                waveform = emptyList(),
                peakEnergy = 0f,
                timestampMs = System.currentTimeMillis()
            )
            return
        }

        if (!playing) {
            releaseVisualizerOnly()
            latestBands = emptyList()
            latestWaveform = emptyList()
            _frame.value = AudioVisualizerFrame(
                hasPermission = true,
                isPlaybackActive = false,
                isCapturing = false,
                captureError = false,
                bands = emptyList(),
                waveform = emptyList(),
                peakEnergy = 0f,
                timestampMs = System.currentTimeMillis()
            )
            return
        }

        ensureVisualizerAttached(context)
    }

    private fun ensureVisualizerAttached(context: Context) {
        synchronized(lock) {
            if (visualizer != null) {
                val cur = _frame.value
                if (!cur.hasPermission || !cur.isPlaybackActive) {
                    _frame.value = cur.copy(
                        hasPermission = true,
                        isPlaybackActive = true
                    )
                }
                return
            }

            try {
                val vis = Visualizer(0)
                val sizeRange = Visualizer.getCaptureSizeRange()
                val minSize = sizeRange.getOrNull(0) ?: 128
                val maxSize = sizeRange.getOrNull(1) ?: 1024
                val targetSize = 1024.coerceIn(minSize, maxSize)
                vis.enabled = false
                vis.captureSize = targetSize
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN) {
                    runCatching {
                        vis.scalingMode = Visualizer.SCALING_MODE_NORMALIZED
                    }
                }
                val captureRate = Visualizer.getMaxCaptureRate().coerceIn(10_000, 30_000)
                vis.setDataCaptureListener(
                    object : Visualizer.OnDataCaptureListener {
                        override fun onWaveFormDataCapture(
                            visualizer: Visualizer?,
                            waveform: ByteArray?,
                            samplingRate: Int
                        ) {
                            if (waveform == null || waveform.isEmpty()) return
                            val rawWave = computeWaveformSamples(waveform, VISUALIZER_WAVEFORM_SAMPLE_COUNT)
                            val now = System.currentTimeMillis()
                            synchronized(captureDataLock) {
                                val smoothedWave = smoothWaveformSamples(latestWaveform, rawWave)
                                latestWaveform = smoothedWave
                                lastCaptureTimestampMs = now
                                val currentBands = latestBands
                                val bandPeak = currentBands.maxOrNull() ?: 0f
                                val wavePeak = smoothedWave.maxOfOrNull { abs(it) } ?: 0f
                                _frame.value = AudioVisualizerFrame(
                                    hasPermission = true,
                                    isPlaybackActive = true,
                                    isCapturing = true,
                                    captureError = false,
                                    bands = currentBands,
                                    waveform = smoothedWave,
                                    peakEnergy = max(bandPeak, wavePeak * 0.85f).coerceIn(0f, 1f),
                                    timestampMs = now
                                )
                            }
                        }

                        override fun onFftDataCapture(
                            visualizer: Visualizer?,
                            fft: ByteArray?,
                            samplingRate: Int
                        ) {
                            if (fft == null || fft.isEmpty()) return
                            val rawBands = computeSpectrumBandsFromFft(fft, VISUALIZER_BAND_COUNT)
                            val now = System.currentTimeMillis()
                            synchronized(captureDataLock) {
                                val smoothedBands = smoothSpectrumBands(latestBands, rawBands)
                                latestBands = smoothedBands
                                lastCaptureTimestampMs = now
                                val currentWave = latestWaveform
                                val bandPeak = smoothedBands.maxOrNull() ?: 0f
                                val wavePeak = currentWave.maxOfOrNull { abs(it) } ?: 0f
                                _frame.value = AudioVisualizerFrame(
                                    hasPermission = true,
                                    isPlaybackActive = true,
                                    isCapturing = true,
                                    captureError = false,
                                    bands = smoothedBands,
                                    waveform = currentWave,
                                    peakEnergy = max(bandPeak, wavePeak * 0.85f).coerceIn(0f, 1f),
                                    timestampMs = now
                                )
                            }
                        }
                    },
                    captureRate,
                    true,
                    true
                )
                vis.enabled = true
                visualizer = vis
                lastCaptureTimestampMs = System.currentTimeMillis()
                _frame.value = AudioVisualizerFrame(
                    hasPermission = true,
                    isPlaybackActive = true,
                    isCapturing = true,
                    captureError = false,
                    bands = latestBands,
                    waveform = latestWaveform,
                    peakEnergy = _frame.value.peakEnergy,
                    timestampMs = lastCaptureTimestampMs
                )
            } catch (t: Throwable) {
                Log.w(TAG, "Failed to initialize Android Visualizer on session 0: ${t.message}")
                releaseVisualizerOnly()
                _frame.value = AudioVisualizerFrame(
                    hasPermission = hasAudioPermission(context),
                    isPlaybackActive = true,
                    isCapturing = false,
                    captureError = true,
                    bands = emptyList(),
                    waveform = emptyList(),
                    peakEnergy = 0f,
                    timestampMs = System.currentTimeMillis()
                )
            }
        }
    }

    private fun releaseVisualizerOnly() {
        synchronized(lock) {
            visualizer?.let { vis ->
                runCatching { vis.enabled = false }
                runCatching { vis.setDataCaptureListener(null, 0, false, false) }
                runCatching { vis.release() }
            }
            visualizer = null
        }
    }

    fun stopAndReleaseEverything() {
        monitorJob?.cancel()
        monitorJob = null
        releaseVisualizerOnly()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            synchronized(lock) {
                playbackCallback?.let { cb ->
                    val am = runCatching {
                        appContext?.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                    }.getOrNull()
                    runCatching { am?.unregisterAudioPlaybackCallback(cb) }
                }
                playbackCallback = null
                hasActivePlaybackConfigs = false
            }
        }
        latestBands = emptyList()
        latestWaveform = emptyList()
        _frame.value = _frame.value.copy(
            isCapturing = false,
            bands = emptyList(),
            waveform = emptyList(),
            peakEnergy = 0f
        )
    }

    internal fun onSystemPermissionResult(context: Context) {
        refreshPermissionAndPlayback(context)
        NativeTileManager.notifyAllInstancesPrivilegeOrPermissionsUpdated()
    }
}
