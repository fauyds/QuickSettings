package com.example.ui.overlay

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.view.HapticFeedbackConstants
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.PanelPreferences
import com.example.model.LargeTileCustomStyle
import com.example.model.QsTileModel
import com.example.model.TiltFluidColorMode
import com.example.model.TiltFluidComplicationConfig
import com.example.model.TiltFluidFillMode
import com.example.system.ComplicationDataHub
import com.example.system.TiltSensorBus
import com.example.ui.shape.insideShapeBorder
import com.example.ui.shape.panelTopRim
import com.example.ui.shape.panelTopRimBackground
import com.example.ui.theme.LocalIsDarkTheme
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.math.tan

/**
 * Pure helper computing the target liquid fill fraction (0.08f..0.94f) and overlay text
 * for a [TiltFluidComplicationConfig].
 */
fun resolveTiltFluidFillState(
    config: TiltFluidComplicationConfig,
    batteryPercent: Int,
    isCharging: Boolean
): Pair<Float, String> {
    val pct = when (config.fillMode) {
        TiltFluidFillMode.BATTERY -> batteryPercent.coerceIn(0, 100)
        TiltFluidFillMode.CUSTOM -> config.safeCustomFillPercent
    }
    val fillFraction = (pct / 100f).coerceIn(0.08f, 0.94f)
    val defaultLabel = if (config.fillMode == TiltFluidFillMode.BATTERY && isCharging) {
        "$pct% ⚡"
    } else {
        "$pct%"
    }
    val label = config.customLabel.trim().ifEmpty { defaultLabel }
    return fillFraction to label
}

private fun readBatteryPercentAndCharging(context: Context): Pair<Int, Boolean> {
    return runCatching {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val pct = if (level >= 0 && scale > 0) ((level * 100f) / scale).toInt().coerceIn(0, 100) else 75
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        pct to charging
    }.getOrDefault(75 to false)
}

/**
 * Accelerometer/gravity-driven sloshing liquid pill complication rendered in Jetpack Compose [Canvas].
 *
 * Uses lightweight spring/damping physics (tilt angle + angular velocity + cubic Bézier wave crest)
 * with zero swipe gesture interception, optional tap ripple impulse, charging bubbles in Battery
 * mode, and ref-counted [TiltSensorBus] registration only while visible.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TiltFluidComplicationCard(
    tile: QsTileModel,
    configOverride: TiltFluidComplicationConfig? = null,
    batteryPercentOverride: Int? = null,
    isChargingOverride: Boolean? = null,
    colSpan: Int,
    rowSpan: Int,
    cornerDp: Float,
    accentColor: Color,
    inactiveTrackColor: Color,
    isInteractive: Boolean,
    largeTileStyle: LargeTileCustomStyle? = null,
    tileWidth: Dp,
    tileHeight: Dp,
    shapeWidth: Dp,
    shapeHeight: Dp,
    onLongClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current
    val isDark = LocalIsDarkTheme.current
    val snapshot by ComplicationDataHub.snapshot.collectAsState()
    val config = configOverride ?: snapshot.tiltFluidFor(tile.id)

    // Bind TiltSensorBus ONLY while this tile is actively displayed
    DisposableEffect(isInteractive) {
        if (isInteractive) {
            TiltSensorBus.acquire(context)
        }
        onDispose {
            if (isInteractive) {
                TiltSensorBus.release()
            }
        }
    }

    val liveTiltX by TiltSensorBus.tiltX.collectAsState()
    val (liveBatteryPct, liveIsCharging) = remember(context, snapshot.tickCount) {
        readBatteryPercentAndCharging(context)
    }
    val batteryPct = batteryPercentOverride ?: liveBatteryPct
    val isCharging = isChargingOverride ?: liveIsCharging
    val (fillFraction, overlayLabel) = remember(config, batteryPct, isCharging) {
        resolveTiltFluidFillState(config, batteryPct, isCharging)
    }

    // Lightweight spring-damped liquid physics state
    var physicsAngle by remember(tile.id) { mutableFloatStateOf(0f) }
    var wavePhase by remember(tile.id) { mutableFloatStateOf(0f) }
    var rippleEnergy by remember(tile.id) { mutableFloatStateOf(0f) }
    var tapPulseNonce by remember(tile.id) { mutableIntStateOf(0) }

    val slosh = config.safeSloshiness

    LaunchedEffect(tapPulseNonce) {
        if (tapPulseNonce > 0) {
            rippleEnergy = (rippleEnergy + 0.85f).coerceAtMost(1.35f)
        }
    }

    LaunchedEffect(tile.id, isInteractive, slosh) {
        var angularVelocity = 0f
        var lastNanos = 0L
        // Spring stiffness and damping derived from user's Calm <-> Bouncy sloshiness setting
        val stiffness = 14f + slosh * 22f
        val damping = 6.2f - slosh * 3.8f

        while (true) {
            withFrameNanos { frameNanos ->
                val dt = if (lastNanos == 0L) {
                    0.016f
                } else {
                    ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0.004f, 0.045f)
                }
                lastNanos = frameNanos

                val targetTilt = if (isInteractive) {
                    (liveTiltX * 0.62f).coerceIn(-0.62f, 0.62f)
                } else {
                    // Subtle idle sway inside preview sheets so the fluid feels alive
                    (sin(wavePhase * 0.45f) * 0.16f)
                }

                val accel = (targetTilt - physicsAngle) * stiffness - angularVelocity * damping
                angularVelocity += accel * dt
                physicsAngle = (physicsAngle + angularVelocity * dt).coerceIn(-0.78f, 0.78f)

                val velocityBoost = (abs(angularVelocity) * 1.4f).coerceAtMost(2.5f)
                wavePhase = (wavePhase + dt * (2.6f + slosh * 2.8f + velocityBoost)) % (2f * PI.toFloat())
                rippleEnergy = (rippleEnergy - dt * (1.35f - slosh * 0.55f)).coerceAtLeast(0f)
            }
        }
    }

    val palette = rememberComplicationWidgetPalette(
        accentColor = accentColor,
        inactiveTrackColor = inactiveTrackColor,
        largeTileStyle = largeTileStyle,
        isDark = isDark,
        isActive = false
    )
    val outerCornerDp = cornerDp.coerceIn(12f, PanelPreferences.MAX_TILE_CORNER_DP).dp
    val cardShape = RoundedCornerShape(outerCornerDp)

    val (fluidTopColor, fluidBottomColor) = remember(
        config.colorMode,
        config.solidColorArgb,
        config.gradientTopArgb,
        config.gradientBottomArgb,
        accentColor,
        isCharging,
        config.fillMode
    ) {
        val baseTop: Color
        val baseBottom: Color
        when (config.colorMode) {
            TiltFluidColorMode.MONET -> {
                baseTop = lerp(accentColor, Color.White, 0.16f)
                baseBottom = lerp(accentColor, Color.Black, 0.18f)
            }
            TiltFluidColorMode.SOLID -> {
                val c = Color(config.solidColorArgb)
                baseTop = lerp(c, Color.White, 0.12f)
                baseBottom = c
            }
            TiltFluidColorMode.GRADIENT -> {
                baseTop = Color(config.gradientTopArgb)
                baseBottom = Color(config.gradientBottomArgb)
            }
        }
        if (config.fillMode == TiltFluidFillMode.BATTERY && isCharging) {
            // Subtle warm/luminous emerald-cyan shift while charging
            lerp(baseTop, Color(0xFF4ADE80), 0.22f) to lerp(baseBottom, Color(0xFF10B981), 0.16f)
        } else {
            baseTop to baseBottom
        }
    }

    val overlayTextColor = remember(fluidBottomColor, palette.titleColor, fillFraction) {
        if (fillFraction >= 0.48f) {
            if (fluidBottomColor.luminance() > 0.52f) Color(0xFF111318) else Color.White
        } else {
            palette.titleColor
        }
    }

    ComplicationWidgetGridCellWrapper(
        tile = tile,
        fallbackLabel = config.customLabel.ifBlank { "Tilt Fluid" },
        subtitleOverride = overlayLabel,
        accentColor = accentColor,
        tileWidth = tileWidth,
        tileHeight = tileHeight,
        shapeWidth = shapeWidth,
        shapeHeight = shapeHeight,
        forceHideOutsideLabel = colSpan >= 2 && config.showLabel,
        modifier = modifier
    ) { cardW, cardH, _ ->
        val interactionSource = remember { MutableInteractionSource() }
        // Use combinedClickable so swipe/scroll gestures on the QS shade are NEVER intercepted
        val clickMod = if (isInteractive) {
            Modifier.combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    runCatching { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
                    tapPulseNonce += 1
                },
                onLongClick = {
                    runCatching { view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS) }
                    onLongClick?.invoke()
                }
            )
        } else Modifier

        BoxWithConstraints(
            modifier = Modifier
                .size(width = cardW, height = cardH)
                .semantics { contentDescription = "Tilt Fluid Pill, $overlayLabel" }
                .panelTopRim(enabled = palette.topRimEnabled, shape = cardShape, baseColor = palette.rimBaseColor)
                .let { m ->
                    when {
                        palette.containerOutlineBrush != null ->
                            m.insideShapeBorder(palette.containerOutlineWidth, palette.containerOutlineBrush, cardShape)
                        palette.containerOutlineColor != null ->
                            m.insideShapeBorder(palette.containerOutlineWidth, palette.containerOutlineColor, cardShape)
                        else -> m
                    }
                }
                .clip(cardShape)
                .let { m ->
                    if (palette.containerBrush != null) m.background(palette.containerBrush)
                    else m.background(palette.containerBg)
                }
                .panelTopRimBackground(enabled = palette.topRimEnabled, baseColor = palette.rimBaseColor)
                .then(clickMod)
                .testTag("tilt_fluid_card_${tile.id}"),
            contentAlignment = Alignment.Center
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("tilt_fluid_canvas_${tile.id}")
            ) {
                val w = size.width
                val h = size.height
                if (w <= 0f || h <= 0f) return@Canvas

                val baseSurfaceY = h * (1f - fillFraction)
                val slope = tan(physicsAngle.toDouble()).toFloat().coerceIn(-1.15f, 1.15f)
                val maxTiltShift = h * 0.42f
                val leftShift = (-slope * (w * 0.5f)).coerceIn(-maxTiltShift, maxTiltShift)
                val rightShift = (slope * (w * 0.5f)).coerceIn(-maxTiltShift, maxTiltShift)

                val waveAmp = (h * (0.032f + slosh * 0.045f + rippleEnergy * 0.065f)).coerceIn(2f, h * 0.16f)
                val backWaveAmp = waveAmp * 0.65f

                // Secondary subtle translucent back-crest for depth
                val backPath = Path().apply {
                    val y0 = (baseSurfaceY + leftShift * 0.82f + sin(wavePhase + 1.3f) * backWaveAmp)
                        .coerceIn(-h * 0.15f, h * 1.15f)
                    val y3 = (baseSurfaceY + rightShift * 0.82f + sin(wavePhase + 2.8f) * backWaveAmp)
                        .coerceIn(-h * 0.15f, h * 1.15f)
                    val c1y = (baseSurfaceY + leftShift * 0.3f - sin(wavePhase + 0.7f) * backWaveAmp * 1.3f)
                    val c2y = (baseSurfaceY + rightShift * 0.3f + sin(wavePhase + 2.1f) * backWaveAmp * 1.3f)
                    moveTo(0f, y0)
                    cubicTo(w * 0.33f, c1y, w * 0.66f, c2y, w, y3)
                    lineTo(w, h + 4f)
                    lineTo(0f, h + 4f)
                    close()
                }
                drawPath(
                    path = backPath,
                    color = fluidTopColor.copy(alpha = 0.38f)
                )

                // Primary sloshing liquid body with vertical gradient
                val frontPath = Path().apply {
                    val y0 = (baseSurfaceY + leftShift + sin(wavePhase) * waveAmp)
                        .coerceIn(-h * 0.15f, h * 1.15f)
                    val y3 = (baseSurfaceY + rightShift + sin(wavePhase + PI.toFloat()) * waveAmp)
                        .coerceIn(-h * 0.15f, h * 1.15f)
                    val c1y = baseSurfaceY + leftShift * 0.33f + sin(wavePhase + 1.1f) * waveAmp * 1.35f
                    val c2y = baseSurfaceY + rightShift * 0.33f - sin(wavePhase + 0.4f) * waveAmp * 1.35f
                    moveTo(0f, y0)
                    cubicTo(w * 0.33f, c1y, w * 0.66f, c2y, w, y3)
                    lineTo(w, h + 4f)
                    lineTo(0f, h + 4f)
                    close()
                }
                drawPath(
                    path = frontPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(fluidTopColor, fluidBottomColor),
                        startY = (baseSurfaceY - h * 0.2f).coerceAtLeast(0f),
                        endY = h
                    )
                )

                // Subtle rising bubbles when Battery mode is charging
                if (config.fillMode == TiltFluidFillMode.BATTERY && isCharging) {
                    val liquidHeight = (h - baseSurfaceY).coerceAtLeast(10f)
                    for (b in 0..4) {
                        val phaseOffset = (wavePhase / (2f * PI.toFloat()) + b * 0.21f) % 1f
                        val bx = w * (0.18f + b * 0.16f) + sin(wavePhase + b * 1.4f) * (w * 0.03f)
                        val by = h - phaseOffset * liquidHeight
                        if (by > baseSurfaceY + 6f) {
                            drawCircle(
                                color = Color.White.copy(alpha = 0.36f * (1f - phaseOffset)),
                                radius = (2.2f + (b % 3) * 1.1f).dp.toPx().coerceAtMost(5.dp.toPx()),
                                center = Offset(bx, by)
                            )
                        }
                    }
                }
            }

            if (config.showLabel) {
                Box(
                    modifier = Modifier
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = overlayLabel,
                            color = overlayTextColor,
                            fontSize = (if (colSpan <= 1) 14f else if (rowSpan >= 2) 22f else 16f).sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("tilt_fluid_label_${tile.id}")
                        )
                    }
                }
            }
        }
    }
}
