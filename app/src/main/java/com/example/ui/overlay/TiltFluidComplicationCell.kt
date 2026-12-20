package com.example.ui.overlay

import android.content.BroadcastReceiver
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
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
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
import com.example.model.LargeTileStylePreset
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
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

internal fun readBatteryPercentAndCharging(context: Context): Pair<Int, Boolean> {
    val intent = runCatching {
        context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    }.getOrNull() ?: return 55 to false
    val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, 55)
    val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
    val pct = ((level * 100f) / scale.toFloat()).toInt().coerceIn(0, 100)
    val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
    val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
        status == BatteryManager.BATTERY_STATUS_FULL
    return pct to charging
}

/**
 * Pure helper computing the resolved liquid fill fraction `(0.08f..0.94f)` and overlay label
 * for a Tilt Fluid Pill instance.
 */
internal fun resolveTiltFluidFillState(
    config: TiltFluidComplicationConfig,
    batteryPercent: Int,
    isCharging: Boolean
): Pair<Float, String> {
    return when (config.fillMode) {
        TiltFluidFillMode.BATTERY -> {
            val clampedPct = batteryPercent.coerceIn(0, 100)
            val fraction = (clampedPct / 100f).coerceIn(0.08f, 0.94f)
            val label = when {
                config.customLabel.isNotBlank() -> config.customLabel
                isCharging -> "$clampedPct% ⚡"
                else -> "$clampedPct%"
            }
            fraction to label
        }
        TiltFluidFillMode.CUSTOM -> {
            val pct = config.safeCustomFillPercent
            val fraction = (pct / 100f).coerceIn(0.08f, 0.94f)
            val label = config.customLabel.ifBlank { "$pct%" }
            fraction to label
        }
    }
}

/**
 * Resolves the top/bottom liquid fill colors for [TiltFluidComplicationCard].
 *
 * In [TiltFluidColorMode.MONET], the fluid follows the active Material You / Monet scheme
 * (`accentColor`, [ColorScheme], and any per-tile/global [LargeTileCustomStyle] preset) without
 * overriding the Monet hue with hardcoded charging green.
 */
internal fun resolveTiltFluidColors(
    config: TiltFluidComplicationConfig,
    accentColor: Color,
    colorScheme: ColorScheme,
    largeTileStyle: LargeTileCustomStyle?,
    isDark: Boolean,
    isCharging: Boolean,
    useGradientPreset: Boolean = false
): Pair<Color, Color> {
    val preset = largeTileStyle?.preset ?: LargeTileStylePreset.DEFAULT
    val resolvedAccent = when {
        largeTileStyle?.customAccentArgb != null -> Color(largeTileStyle.customAccentArgb)
        preset == LargeTileStylePreset.SECONDARY -> colorScheme.secondary
        preset == LargeTileStylePreset.TERTIARY -> colorScheme.tertiary
        preset == LargeTileStylePreset.CONTRAST -> if (isDark) Color(0xFFF3F4F6) else Color(0xFF18181B)
        accentColor != Color.Unspecified -> accentColor
        else -> colorScheme.primary
    }

    val baseTop: Color
    val baseBottom: Color
    when (config.colorMode) {
        TiltFluidColorMode.MONET -> {
            if (preset == LargeTileStylePreset.GRADIENT || (useGradientPreset && preset == LargeTileStylePreset.DEFAULT)) {
                baseTop = resolvedAccent
                baseBottom = colorScheme.tertiary
            } else {
                baseTop = lerp(resolvedAccent, Color.White, 0.08f)
                baseBottom = resolvedAccent
            }
        }
        TiltFluidColorMode.SOLID -> {
            val c = Color(config.solidColorArgb)
            baseTop = c
            baseBottom = c
        }
        TiltFluidColorMode.GRADIENT -> {
            baseTop = Color(config.gradientTopArgb)
            baseBottom = Color(config.gradientBottomArgb)
        }
    }

    return if (config.fillMode == TiltFluidFillMode.BATTERY && isCharging) {
        // Subtle brightness lift while charging + animated bubbles preserves 100% of the Monet/selected hue
        lerp(baseTop, Color.White, 0.06f) to lerp(baseBottom, Color.White, 0.03f)
    } else {
        baseTop to baseBottom
    }
}

/**
 * Multi-instance **Tilt Fluid Pill** complication powered by a real 64-particle 2D
 * Position-Based Fluids (SPH/PBF) hydrodynamics simulation rendered via an Android 13+ GPU AGSL
 * metaball isosurface [android.graphics.RuntimeShader] (with a zero-allocation 2D particle Canvas
 * fallback on API < 33).
 *
 * - Reacts in full 360° 2D to phone tilt (left, right, sideways, even upside-down!) and shakes
 *   via [TiltSensorBus]
 * - Hardware sensors are acquired only while visible and unregistered immediately on dispose
 * - Uses passive pointer-down tracking + `combinedClickable` so QS swipe/scroll gestures are never
 *   intercepted while taps launch directional 2D water splashes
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
    val density = LocalDensity.current
    val isDark = LocalIsDarkTheme.current
    val scheme = MaterialTheme.colorScheme
    val snapshot by ComplicationDataHub.snapshot.collectAsState()
    val config = configOverride ?: snapshot.tiltFluidFor(tile.id)

    // Register hardware gravity + linear-acceleration sensor lease strictly while visible
    DisposableEffect(context, isInteractive) {
        if (isInteractive) {
            TiltSensorBus.acquire(context)
        }
        onDispose {
            if (isInteractive) {
                TiltSensorBus.release()
            }
        }
    }

    var liveBatteryPct by remember { mutableIntStateOf(readBatteryPercentAndCharging(context).first) }
    var liveIsCharging by remember { mutableIntStateOf(if (readBatteryPercentAndCharging(context).second) 1 else 0) }
    DisposableEffect(context, config.fillMode, batteryPercentOverride) {
        if (batteryPercentOverride != null || config.fillMode != TiltFluidFillMode.BATTERY) {
            return@DisposableEffect onDispose {}
        }
        val (pct, chg) = readBatteryPercentAndCharging(context)
        liveBatteryPct = pct
        liveIsCharging = if (chg) 1 else 0
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                if (intent == null) return
                val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, liveBatteryPct)
                val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
                liveBatteryPct = ((level * 100f) / scale.toFloat()).toInt().coerceIn(0, 100)
                val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
                liveIsCharging = if (status == BatteryManager.BATTERY_STATUS_CHARGING ||
                    status == BatteryManager.BATTERY_STATUS_FULL
                ) 1 else 0
            }
        }
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.registerReceiver(receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED), Context.RECEIVER_NOT_EXPORTED)
            } else {
                context.registerReceiver(receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            }
        }
        onDispose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }

    val batteryPct = batteryPercentOverride ?: liveBatteryPct
    val isCharging = isChargingOverride ?: (liveIsCharging == 1)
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
    val lastTapNorm = remember(tile.id) { floatArrayOf(0.5f, 0.65f) }
    val measuredSizePx = remember(tile.id) { FloatArray(2) }

    val slosh = config.safeSloshiness
    val particleSize = config.safeParticleSize
    val outerCornerDp = cornerDp.coerceIn(12f, PanelPreferences.MAX_TILE_CORNER_DP).dp
    val cardShape = RoundedCornerShape(outerCornerDp)
    val outerCornerPx = with(density) { outerCornerDp.toPx() }
    val fallbackWidthPx = with(density) { shapeWidth.toPx().coerceAtLeast(48f) }
    val fallbackHeightPx = with(density) { shapeHeight.toPx().coerceAtLeast(48f) }

    LaunchedEffect(tile.id, isInteractive, slosh, fillFraction, particleSize) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                val dt = if (lastNanos == 0L) {
                    0.016f
                } else {
                    ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0.004f, 0.026f)
                }
                lastNanos = frameNanos

                val wPx = if (measuredSizePx[0] > 1f) measuredSizePx[0] else fallbackWidthPx
                val hPx = if (measuredSizePx[1] > 1f) measuredSizePx[1] else fallbackHeightPx
                val aspect = (wPx / hPx).coerceIn(TiltFluidWaterSim.MIN_ASPECT, TiltFluidWaterSim.MAX_ASPECT)
                val cornerNorm = (outerCornerPx / hPx).coerceIn(0.03f, min(aspect, 1f) * 0.49f)

                val gx: Float
                val gy: Float
                val jx: Float
                val jy: Float
                if (isInteractive) {
                    // Read StateFlow values directly in the render loop to avoid 50Hz Compose recompositions
                    gx = TiltSensorBus.gravityX.value
                    gy = TiltSensorBus.gravityY.value
                    jx = TiltSensorBus.joltX.value
                    jy = TiltSensorBus.joltY.value
                } else {
                    // Gentle rocking gravity inside non-interactive Edit/Customizer previews
                    val swayAngle = sin(waterSim.elapsedSec * 1.4f) * 0.36f
                    gx = sin(swayAngle)
                    gy = cos(swayAngle)
                    jx = 0f
                    jy = 0f
                }

                waterSim.step(
                    dtSec = dt,
                    gravityX = gx,
                    gravityY = gy,
                    joltX = jx,
                    joltY = jy,
                    sloshiness = slosh,
                    aspectRatio = aspect,
                    cornerRadiusNorm = cornerNorm,
                    fillFraction = fillFraction,
                    particleSize = particleSize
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

    val scope = currentEffectiveTileStylingScope()
    val qqsGlobal by PanelPreferences.qqsGlobalTileSettings.collectAsState()
    val qsLandscapeLayout by PanelPreferences.qsLandscapeLayout.collectAsState()
    val qsShowTileGradient by PanelPreferences.showQsTileGradient.collectAsState()
    val showTileGradient = when (scope) {
        TileStylingScope.QQS -> qqsGlobal.showTileGradient
        TileStylingScope.LANDSCAPE_QS -> qsLandscapeLayout.globalSettings.showTileGradient
        TileStylingScope.PORTRAIT_QS -> qsShowTileGradient
    }

    val (fluidTopColor, fluidBottomColor) = remember(
        config.colorMode,
        config.solidColorArgb,
        config.gradientTopArgb,
        config.gradientBottomArgb,
        accentColor,
        scheme,
        largeTileStyle,
        isDark,
        isCharging,
        config.fillMode,
        showTileGradient
    ) {
        resolveTiltFluidColors(
            config = config,
            accentColor = accentColor,
            colorScheme = scheme,
            largeTileStyle = largeTileStyle,
            isDark = isDark,
            isCharging = isCharging,
            useGradientPreset = showTileGradient
        )
    }

    val overlayTextColor = remember(fluidBottomColor, palette.titleColor, fillFraction) {
        if (fillFraction >= 0.48f) {
            com.example.ui.theme.resolveOnTileAccentColor(
                accentColor = fluidBottomColor,
                darkForeground = Color(0xFF111318),
                lightForeground = Color.White
            )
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
        // Observe touch coordinates passively (NEVER consuming pointer events) so QS swipes work smoothly
        val passiveTouchTracker = if (isInteractive) {
            Modifier.pointerInput(tile.id) {
                awaitPointerEventScope {
                    while (true) {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        if (size.width > 0 && size.height > 0) {
                            lastTapNorm[0] = (down.position.x / size.width.toFloat()).coerceIn(0.06f, 0.94f)
                            lastTapNorm[1] = (down.position.y / size.height.toFloat()).coerceIn(0.06f, 0.94f)
                        }
                    }
                }
            }
        } else Modifier

        // Use combinedClickable so swipe/scroll gestures on the QS shade are NEVER intercepted
        val clickMod = if (isInteractive) {
            Modifier.combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    runCatching { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
                    waterSim.splashAt(
                        normalizedX = lastTapNorm[0],
                        normalizedY = lastTapNorm[1],
                        strength = 0.95f + slosh * 0.65f
                    )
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
                .then(passiveTouchTracker)
                .then(clickMod)
                .testTag("tilt_fluid_card_${tile.id}"),
            contentAlignment = Alignment.Center
        ) {
            val showBubbles = config.fillMode == TiltFluidFillMode.BATTERY && isCharging

            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("tilt_fluid_canvas_${tile.id}")
            ) {
                // Observe frameTick so Compose redraws every physics step
                val _tick = frameTick
                if (size.width <= 0f || size.height <= 0f) return@Canvas
                measuredSizePx[0] = size.width
                measuredSizePx[1] = size.height

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && runtimeShader != null) {
                    updateTiltFluidShaderUniforms(
                        shader = runtimeShader,
                        widthPx = size.width,
                        heightPx = size.height,
                        cornerRadiusPx = outerCornerPx,
                        sim = waterSim,
                        topColor = fluidTopColor,
                        bottomColor = fluidBottomColor,
                        isCharging = showBubbles
                    )
                    drawIntoCanvas { canvas ->
                        // Re-bind shader on native Paint so HWUI uploads fresh particle buffers every frame
                        fluidShaderPaint.shader = null
                        fluidShaderPaint.shader = runtimeShader
                        canvas.nativeCanvas.drawRect(0f, 0f, size.width, size.height, fluidShaderPaint)
                    }
                } else {
                    drawTiltFluidFallbackCanvas(
                        sim = waterSim,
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
