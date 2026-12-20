package com.example.ui.overlay

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.nativeCanvas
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
import kotlin.math.sin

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
 * Accelerometer/gravity-driven sloshing liquid pill complication powered by a real 16-column
 * coupled shallow-water wave simulation ([TiltFluidWaterSim]) rendered via an Android 13+
 * AGSL [android.graphics.RuntimeShader] (with a high-fidelity Canvas fallback on API < 33).
 *
 * Uses zero swipe-gesture interception, tap splash wave impulses, charging bubbles in Battery
 * mode, standard external bottom label/subtitle across all grid spans, and ref-counted
 * [TiltSensorBus] registration only while visible.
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
    val liveJoltX by TiltSensorBus.joltX.collectAsState()
    val (liveBatteryPct, liveIsCharging) = remember(context, snapshot.tickCount) {
        readBatteryPercentAndCharging(context)
    }
    val batteryPct = batteryPercentOverride ?: liveBatteryPct
    val isCharging = isChargingOverride ?: liveIsCharging
    val (fillFraction, overlayLabel) = remember(config, batteryPct, isCharging) {
        resolveTiltFluidFillState(config, batteryPct, isCharging)
    }

    val waterSim = remember(tile.id) { TiltFluidWaterSim() }
    val runtimeShader = remember(tile.id) { createTiltFluidRuntimeShader() }
    val fluidShaderPaint = remember(tile.id) {
        android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            isDither = true
        }
    }
    var frameTick by remember(tile.id) { mutableLongStateOf(0L) }
    var tapCount by remember(tile.id) { mutableIntStateOf(0) }

    val slosh = config.safeSloshiness

    LaunchedEffect(tile.id, isInteractive, slosh) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                val dt = if (lastNanos == 0L) {
                    0.016f
                } else {
                    ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0.004f, 0.032f)
                }
                lastNanos = frameNanos

                val effectiveTiltX = if (isInteractive) {
                    liveTiltX
                } else {
                    // Gentle living ocean sway inside non-interactive preview sheets
                    sin(waterSim.elapsedSec * 1.45f) * 0.24f
                }
                val effectiveJoltX = if (isInteractive) liveJoltX else 0f

                waterSim.step(
                    dtSec = dt,
                    targetTiltX = effectiveTiltX,
                    joltX = effectiveJoltX,
                    sloshiness = slosh
                )
                frameTick = frameNanos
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
                baseTop = lerp(accentColor, Color.White, 0.18f)
                baseBottom = lerp(accentColor, Color.Black, 0.22f)
            }
            TiltFluidColorMode.SOLID -> {
                val c = Color(config.solidColorArgb)
                baseTop = lerp(c, Color.White, 0.14f)
                baseBottom = lerp(c, Color.Black, 0.12f)
            }
            TiltFluidColorMode.GRADIENT -> {
                baseTop = Color(config.gradientTopArgb)
                baseBottom = Color(config.gradientBottomArgb)
            }
        }
        if (config.fillMode == TiltFluidFillMode.BATTERY && isCharging) {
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
                    // Vary splash impact point organically so consecutive taps create colliding ripples
                    val splashX = when (tapCount % 3) {
                        0 -> 0.50f
                        1 -> 0.34f
                        else -> 0.66f
                    }
                    tapCount += 1
                    waterSim.splashAt(normalizedX = splashX, strength = 0.85f + slosh * 0.55f)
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
            // Keep empty air region transparent in the AGSL shader so the tile's glass surface & top rim show through
            val shaderBgColor = Color.Transparent
            val showBubbles = config.fillMode == TiltFluidFillMode.BATTERY && isCharging

            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("tilt_fluid_canvas_${tile.id}")
            ) {
                // Observe frameTick so Compose redraws every physics step
                val _tick = frameTick
                if (size.width <= 0f || size.height <= 0f) return@Canvas

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && runtimeShader != null) {
                    updateTiltFluidShaderUniforms(
                        shader = runtimeShader,
                        widthPx = size.width,
                        heightPx = size.height,
                        fillFraction = fillFraction,
                        sim = waterSim,
                        topColor = fluidTopColor,
                        bottomColor = fluidBottomColor,
                        bgColor = shaderBgColor,
                        isCharging = showBubbles
                    )
                    drawIntoCanvas { canvas ->
                        // Re-bind shader on native Paint so HWUI uploads fresh uniform buffers every frame
                        fluidShaderPaint.shader = null
                        fluidShaderPaint.shader = runtimeShader
                        canvas.nativeCanvas.drawRect(0f, 0f, size.width, size.height, fluidShaderPaint)
                    }
                } else {
                    drawTiltFluidFallbackCanvas(
                        sim = waterSim,
                        fillFraction = fillFraction,
                        topColor = fluidTopColor,
                        bottomColor = fluidBottomColor,
                        isCharging = showBubbles
                    )
                }
            }

            if (config.showLabel) {
                Box(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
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
