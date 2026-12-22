package com.example.ui.overlay

import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.BrightnessHigh
import androidx.compose.material.icons.filled.BrightnessLow
import androidx.compose.material.icons.filled.BrightnessMedium
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.VolumeDown
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.core.graphics.ColorUtils
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.PanelPreferences
import com.example.model.BrightnessTileSliderStyle
import com.example.model.LargeTileCustomStyle
import com.example.model.LargeTileStylePreset
import com.example.model.QsTileModel
import com.example.ui.shape.insideShapeBorder
import com.example.ui.shape.panelTopRim
import com.example.ui.shape.panelTopRimBackground
import com.example.ui.theme.LocalIsDarkTheme
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

enum class ComplicationSliderKind {
    BRIGHTNESS,
    VOLUME
}

/**
 * Interactive 2x1+ (horizontal) or 1x2+ (vertical) Brightness / Volume Complication slider tile.
 * Supports 5 visual slider styles selectable via the tile's customize icon in Advanced Edit Mode.
 */
@Composable
fun BrightnessComplicationSliderTile(
    brightness: Int,
    minBrightness: Int,
    maxBrightness: Int,
    isVertical: Boolean,
    style: BrightnessTileSliderStyle,
    cornerDp: Float,
    accentColor: Color,
    inactiveTrackColor: Color,
    isInteractive: Boolean,
    largeTileStyle: LargeTileCustomStyle? = null,
    label: String = "",
    showLabelInside: Boolean = false,
    hasOutsideLabel: Boolean = false,
    sliderKind: ComplicationSliderKind = ComplicationSliderKind.BRIGHTNESS,
    onBrightnessChange: (Int) -> Unit,
    onDoubleTap: (() -> Unit)? = null,
    suppressOuterContainerGradient: Boolean = false,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val isDark = LocalIsDarkTheme.current
    val scheme = MaterialTheme.colorScheme

    val safeMin = if (sliderKind == ComplicationSliderKind.VOLUME) {
        minBrightness.coerceAtLeast(0)
    } else {
        minBrightness.coerceAtLeast(1)
    }
    val safeMax = maxBrightness.coerceAtLeast(safeMin + 1)
    val rangeSpan = (safeMax - safeMin).toFloat().coerceAtLeast(1f)
    val normalizedExternal = ((brightness.coerceIn(safeMin, safeMax) - safeMin) / rangeSpan).coerceIn(0f, 1f)

    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(normalizedExternal) }
    val targetFraction = if (isDragging) dragFraction else normalizedExternal
    val animatedFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = if (isDragging) tween(durationMillis = 0) else spring(stiffness = 650f, dampingRatio = 0.85f),
        label = "brightnessTileFraction"
    )

    val currentMin by rememberUpdatedState(safeMin)
    val currentMax by rememberUpdatedState(safeMax)
    val currentCallback by rememberUpdatedState(onBrightnessChange)
    val currentDoubleTap by rememberUpdatedState(onDoubleTap)

    val resolvedAccent = remember(largeTileStyle, accentColor, scheme, isDark) {
        when {
            largeTileStyle?.customAccentArgb != null -> Color(largeTileStyle.customAccentArgb)
            largeTileStyle?.preset == LargeTileStylePreset.SECONDARY -> scheme.secondary
            largeTileStyle?.preset == LargeTileStylePreset.TERTIARY -> scheme.tertiary
            largeTileStyle?.preset == LargeTileStylePreset.CONTRAST ->
                if (isDark) Color(0xFFF3F4F6) else Color(0xFF18181B)
            else -> accentColor
        }
    }
    val secondaryAccent = scheme.tertiary
    val sliderScope = currentEffectiveTileStylingScope()
    val sliderQqsGlobal by PanelPreferences.qqsGlobalTileSettings.collectAsState()
    val sliderLandscapeLayout by PanelPreferences.qsLandscapeLayout.collectAsState()
    val qsTileOutlineEnabled by PanelPreferences.tileOutlineEnabled.collectAsState()
    val qsTileOutlineThicknessDp by PanelPreferences.tileOutlineThicknessDp.collectAsState()
    val qsShowQsTileGradient by PanelPreferences.showQsTileGradient.collectAsState()
    val qsEnableTileTopRim by PanelPreferences.enableTileTopRim.collectAsState()
    val tileOutlineEnabled = when (sliderScope) {
        TileStylingScope.QQS -> sliderQqsGlobal.tileOutlineEnabled
        TileStylingScope.LANDSCAPE_QS -> sliderLandscapeLayout.globalSettings.tileOutlineEnabled
        TileStylingScope.PORTRAIT_QS -> qsTileOutlineEnabled
    }
    val tileOutlineThicknessDp = when (sliderScope) {
        TileStylingScope.QQS -> sliderQqsGlobal.tileOutlineThicknessDp
        TileStylingScope.LANDSCAPE_QS -> sliderLandscapeLayout.globalSettings.tileOutlineThicknessDp
        TileStylingScope.PORTRAIT_QS -> qsTileOutlineThicknessDp
    }
    val showQsTileGradient = when (sliderScope) {
        TileStylingScope.QQS -> sliderQqsGlobal.showTileGradient
        TileStylingScope.LANDSCAPE_QS -> sliderLandscapeLayout.globalSettings.showTileGradient
        TileStylingScope.PORTRAIT_QS -> qsShowQsTileGradient
    }
    val enableTileTopRim = when (sliderScope) {
        TileStylingScope.QQS -> sliderQqsGlobal.enableTileTopRim
        TileStylingScope.LANDSCAPE_QS -> sliderLandscapeLayout.globalSettings.enableTileTopRim
        TileStylingScope.PORTRAIT_QS -> qsEnableTileTopRim
    }

    val preset = largeTileStyle?.preset ?: LargeTileStylePreset.DEFAULT
    val isEffectiveOutline = tileOutlineEnabled || preset == LargeTileStylePreset.OUTLINE
    val useAnyGradient = showQsTileGradient || preset == LargeTileStylePreset.GRADIENT
    val isSolidGradient = !isEffectiveOutline && useAnyGradient
    val effectiveTopRim = !suppressOuterContainerGradient && (largeTileStyle?.topRimOverride ?: enableTileTopRim) && !isEffectiveOutline

    val avgGradLuminance = (resolvedAccent.luminance() + secondaryAccent.luminance()) * 0.5f
    val onGradientFg = if (avgGradLuminance > 0.22f) Color(0xFF101318) else Color.White
    val onGradientBtnContent = if (onGradientFg == Color.White) {
        if (ColorUtils.calculateContrast(resolvedAccent.toArgb(), 0xFFFFFFFF.toInt()) >= 3.0) {
            resolvedAccent
        } else {
            Color(0xFF101318)
        }
    } else {
        Color.White
    }

    val containerBg = remember(preset, isEffectiveOutline, isSolidGradient, suppressOuterContainerGradient, inactiveTrackColor, resolvedAccent, onGradientFg, isDark) {
        when {
            suppressOuterContainerGradient && isSolidGradient -> onGradientFg.copy(alpha = 0.20f)
            suppressOuterContainerGradient -> inactiveTrackColor
            isEffectiveOutline -> Color.Transparent
            isSolidGradient -> Color.Transparent
            preset == LargeTileStylePreset.TONAL -> resolvedAccent.copy(alpha = if (isDark) 0.22f else 0.14f)
            preset == LargeTileStylePreset.GLASS -> resolvedAccent.copy(alpha = 0.18f)
            preset == LargeTileStylePreset.CONTRAST -> if (isDark) Color(0xFF18181B) else Color(0xFFF4F4F5)
            else -> inactiveTrackColor
        }
    }
    val containerBrush = remember(isEffectiveOutline, isSolidGradient, suppressOuterContainerGradient, resolvedAccent, secondaryAccent) {
        if (!suppressOuterContainerGradient && isSolidGradient) {
            Brush.linearGradient(listOf(resolvedAccent, secondaryAccent))
        } else null
    }
    val outlineBrush = if (!suppressOuterContainerGradient && isEffectiveOutline && useAnyGradient) {
        Brush.linearGradient(listOf(resolvedAccent, secondaryAccent))
    } else null
    val outlineColor = if (suppressOuterContainerGradient || outlineBrush != null) {
        null
    } else if (isEffectiveOutline) {
        resolvedAccent.copy(alpha = 0.85f)
    } else {
        when (preset) {
            LargeTileStylePreset.GLASS -> (if (isDark) Color.White else Color.Black).copy(alpha = 0.24f)
            LargeTileStylePreset.TONAL -> resolvedAccent.copy(alpha = 0.28f)
            else -> null
        }
    }
    val outlineWidth = when {
        tileOutlineEnabled -> tileOutlineThicknessDp.coerceIn(0.5f, 6.0f).dp
        preset == LargeTileStylePreset.OUTLINE -> 1.5.dp
        else -> 1.dp
    }
    val rimBaseColor = when {
        isEffectiveOutline -> Color.Transparent
        isSolidGradient -> resolvedAccent
        else -> containerBg
    }

    val maxCorner = com.example.data.PanelPreferences.MAX_TILE_CORNER_DP
    val effectiveCorner = resolveBrightnessSliderEffectiveCornerDp(
        style = style,
        cornerDp = cornerDp,
        maxCornerDp = maxCorner
    )
    val outerShape = RoundedCornerShape(effectiveCorner.dp)

    val pct = (targetFraction * 100f).roundToInt().coerceIn(0, 100)
    val brightnessIcon = when (sliderKind) {
        ComplicationSliderKind.VOLUME -> when {
            pct == 0 -> Icons.Default.VolumeOff
            pct < 45 -> Icons.Default.VolumeDown
            else -> Icons.Default.VolumeUp
        }
        ComplicationSliderKind.BRIGHTNESS -> when {
            pct >= 70 -> Icons.Default.BrightnessHigh
            pct >= 32 -> Icons.Default.BrightnessMedium
            else -> Icons.Default.BrightnessLow
        }
    }
    val sliderKindName = if (sliderKind == ComplicationSliderKind.VOLUME) "Volume" else "Brightness"
    val sliderTestTag = if (sliderKind == ComplicationSliderKind.VOLUME) {
        "volume_complication_slider_tile"
    } else {
        "brightness_complication_slider_tile"
    }

    val hasCustomAccent = largeTileStyle?.customAccentArgb != null
    val onResolvedAccentColor = resolveComplicationOnAccentColor(
        fillAccent = resolvedAccent,
        isDark = isDark,
        preset = preset,
        hasCustomAccent = hasCustomAccent
    )
    val onSecondaryAccentColor = resolveComplicationOnAccentColor(
        fillAccent = secondaryAccent,
        isDark = isDark,
        preset = LargeTileStylePreset.TERTIARY,
        hasCustomAccent = false
    )
    val sliderPrimaryFg = if (isSolidGradient) onGradientFg else resolvedAccent
    val onFillContentColor = if (isSolidGradient) onGradientBtnContent else onResolvedAccentColor
    val onTrackContentColor = when {
        isSolidGradient -> onGradientFg
        isDark -> Color.White
        else -> Color(0xFF1F2937)
    }

    val wavePhase by if (style == BrightnessTileSliderStyle.WAVY) {
        rememberInfiniteTransition(label = "brightnessTileWave").animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1600, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "brightnessTileWavePhase"
        )
    } else {
        remember { mutableFloatStateOf(0f) }
    }

    fun dispatchFraction(fraction: Float, haptic: Boolean = false) {
        val clamped = fraction.coerceIn(0f, 1f)
        dragFraction = clamped
        val nextVal = (currentMin + clamped * (currentMax - currentMin)).roundToInt().coerceIn(currentMin, currentMax)
        if (haptic) {
            runCatching { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
        }
        currentCallback(nextVal)
    }

    val currentSliderInteractionChanged by rememberUpdatedState(LocalOnSliderInteractionChanged.current)

    val dragModifier = if (isInteractive) {
        Modifier.pointerInput(isVertical, style, hasOutsideLabel, currentMin, currentMax, sliderKind) {
            var lastQuickTapUpMs = 0L
            var lastQuickTapPos = Offset.Zero
            val touchSlopPx = viewConfiguration.touchSlop.coerceAtLeast(12f)
            val pillPadPx = 4.dp.toPx()
            val isPillSlider = style == BrightnessTileSliderStyle.PILL || style == BrightnessTileSliderStyle.GRADIENT_PILL
            val isSplitCapsule = style == BrightnessTileSliderStyle.SPLIT_CAPSULE
            val splitHandleThicknessPx = (if (hasOutsideLabel) 4.5.dp else 4.dp).toPx()
            val splitEdgePadPx = splitHandleThicknessPx * 0.5f + 2.dp.toPx()
            val m3TopPadPx = 14.dp.toPx()
            val minimalTopPadPx = 26.dp.toPx()
            val iconTrackBottomInsetPx = 34.dp.toPx()
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                val downTimeMs = android.os.SystemClock.uptimeMillis()
                val downPos = down.position
                var didDrag = false
                var interactionNotified = false
                var volumeGuardNotified = false
                try {
                    view.parent?.requestDisallowInterceptTouchEvent(true)
                    isDragging = true
                    currentSliderInteractionChanged(true)
                    interactionNotified = true
                    if (sliderKind == ComplicationSliderKind.VOLUME) {
                        com.example.system.NativeTileManager.setInternalVolumeInteractionActive(true)
                        volumeGuardNotified = true
                    }
                    val w = size.width.toFloat().coerceAtLeast(1f)
                    val h = size.height.toFloat().coerceAtLeast(1f)
                    val innerW = (w - pillPadPx * 2f).coerceAtLeast(1f)
                    val innerH = (h - pillPadPx * 2f).coerceAtLeast(1f)
                    val oneToOnePx = minOf(innerW, innerH)

                    fun computeFrac(pos: Offset): Float {
                        return if (isVertical) {
                            when {
                                isPillSlider -> {
                                    val bottomEdge = h - pillPadPx - oneToOnePx * 0.5f
                                    val topEdge = pillPadPx
                                    val usable = (bottomEdge - topEdge).coerceAtLeast(1f)
                                    (1f - ((pos.y - topEdge) / usable)).coerceIn(0f, 1f)
                                }
                                isSplitCapsule -> {
                                    val topEdge = splitEdgePadPx
                                    val bottomEdge = (h - splitEdgePadPx).coerceAtLeast(topEdge + 1f)
                                    (1f - ((pos.y - topEdge) / (bottomEdge - topEdge))).coerceIn(0f, 1f)
                                }
                                else -> {
                                    val topEdge = if (style == BrightnessTileSliderStyle.MINIMAL) minimalTopPadPx else m3TopPadPx
                                    val bottomEdge = (h - iconTrackBottomInsetPx).coerceAtLeast(topEdge + 12f)
                                    val usable = (bottomEdge - topEdge).coerceAtLeast(1f)
                                    (1f - ((pos.y - topEdge) / usable)).coerceIn(0f, 1f)
                                }
                            }
                        } else {
                            when {
                                isPillSlider -> {
                                    val startEdge = pillPadPx + oneToOnePx * 0.5f
                                    val endEdge = w - pillPadPx
                                    val usable = (endEdge - startEdge).coerceAtLeast(1f)
                                    ((pos.x - startEdge) / usable).coerceIn(0f, 1f)
                                }
                                isSplitCapsule -> {
                                    val startEdge = splitEdgePadPx
                                    val endEdge = (w - splitEdgePadPx).coerceAtLeast(startEdge + 1f)
                                    ((pos.x - startEdge) / (endEdge - startEdge)).coerceIn(0f, 1f)
                                }
                                else -> {
                                    val pad = (w * 0.05f).coerceIn(6f, 20f)
                                    val usable = (w - pad * 2f).coerceAtLeast(1f)
                                    ((pos.x - pad) / usable).coerceIn(0f, 1f)
                                }
                            }
                        }
                    }

                    val isPotentialDoubleTap = currentDoubleTap != null &&
                        (downTimeMs - lastQuickTapUpMs) in 1L..340L &&
                        (downPos - lastQuickTapPos).getDistance() <= touchSlopPx * 3f

                    down.consume()
                    if (!isPotentialDoubleTap) {
                        if (sliderKind == ComplicationSliderKind.VOLUME) {
                            com.example.system.NativeTileManager.markInternalVolumeAdjustment()
                        }
                        dispatchFraction(computeFrac(down.position), haptic = true)
                    }

                    var pointerId = down.id
                    while (true) {
                        val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                        val change = event.changes.firstOrNull { it.id == pointerId }
                            ?: event.changes.firstOrNull()
                            ?: break
                        pointerId = change.id
                        change.consume()
                        if (!change.pressed) {
                            if (event.changes.none { it.pressed }) {
                                break
                            }
                            continue
                        }
                        if (!didDrag && (change.position - downPos).getDistance() > touchSlopPx) {
                            didDrag = true
                        }
                        if (didDrag || !isPotentialDoubleTap) {
                            if (sliderKind == ComplicationSliderKind.VOLUME) {
                                com.example.system.NativeTileManager.markInternalVolumeAdjustment()
                            }
                            dispatchFraction(computeFrac(change.position), haptic = false)
                        }
                    }

                    val upTimeMs = android.os.SystemClock.uptimeMillis()
                    val isQuickTap = !didDrag && (upTimeMs - downTimeMs) <= 240L
                    if (isQuickTap && currentDoubleTap != null) {
                        if (isPotentialDoubleTap) {
                            lastQuickTapUpMs = 0L
                            runCatching { view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS) }
                            currentDoubleTap?.invoke()
                        } else {
                            lastQuickTapUpMs = upTimeMs
                            lastQuickTapPos = downPos
                        }
                    } else {
                        lastQuickTapUpMs = 0L
                    }
                } finally {
                    isDragging = false
                    if (volumeGuardNotified) {
                        com.example.system.NativeTileManager.setInternalVolumeInteractionActive(false)
                    }
                    if (interactionNotified) {
                        currentSliderInteractionChanged(false)
                    }
                    view.parent?.requestDisallowInterceptTouchEvent(false)
                }
            }
        }
    } else {
        Modifier
    }

    val baseModifier = if (style == BrightnessTileSliderStyle.SPLIT_CAPSULE) {
        modifier
            .then(dragModifier)
            .testTag(sliderTestTag)
    } else {
        modifier
            .panelTopRim(enabled = effectiveTopRim, shape = outerShape, baseColor = rimBaseColor)
            .let { m ->
                when {
                    outlineBrush != null -> m.insideShapeBorder(outlineWidth, outlineBrush, outerShape)
                    outlineColor != null -> m.insideShapeBorder(outlineWidth, outlineColor, outerShape)
                    else -> m
                }
            }
            .clip(outerShape)
            .let { m ->
                if (containerBrush != null) m.background(containerBrush) else m.background(containerBg)
            }
            .panelTopRimBackground(enabled = effectiveTopRim, baseColor = rimBaseColor)
            .then(dragModifier)
            .testTag(sliderTestTag)
    }

    BoxWithConstraints(
        modifier = baseModifier,
        contentAlignment = Alignment.Center
    ) {
        val wDp = maxWidth
        val hDp = maxHeight

        when (style) {
            BrightnessTileSliderStyle.PILL, BrightnessTileSliderStyle.GRADIENT_PILL -> {
                val isGrad = style == BrightnessTileSliderStyle.GRADIENT_PILL || useAnyGradient
                val innerPadDp = 4.dp
                val innerWDp = (wDp - innerPadDp * 2).coerceAtLeast(1.dp)
                val innerHDp = (hDp - innerPadDp * 2).coerceAtLeast(1.dp)
                val oneToOneDp = minOf(innerWDp, innerHDp)
                val iconSizeDp = (oneToOneDp * 0.44f).coerceIn(16.dp, 22.dp)

                Canvas(modifier = Modifier.fillMaxSize()) {
                    val pad = 4.dp.toPx()
                    val innerW = (size.width - pad * 2f).coerceAtLeast(1f)
                    val innerH = (size.height - pad * 2f).coerceAtLeast(1f)
                    val oneToOnePx = minOf(innerW, innerH)
                    val maxCorner = (oneToOnePx / 2f).coerceAtLeast(1f)
                    val innerCorner = (effectiveCorner.dp.toPx() - pad).coerceIn(6f.coerceAtMost(maxCorner), maxCorner)

                    if (isVertical) {
                        val minFillH = oneToOnePx
                        val fillH = (minFillH + (innerH - minFillH) * animatedFraction).coerceIn(minFillH, innerH)
                        val topY = pad + (innerH - fillH)
                        val fillBrush = when {
                            isSolidGradient -> Brush.verticalGradient(listOf(onGradientFg, onGradientFg))
                            isGrad -> Brush.verticalGradient(listOf(secondaryAccent, resolvedAccent))
                            else -> Brush.verticalGradient(listOf(resolvedAccent, resolvedAccent))
                        }
                        drawRoundRect(
                            brush = fillBrush,
                            topLeft = Offset(pad, topY),
                            size = Size(innerW, fillH),
                            cornerRadius = CornerRadius(innerCorner, innerCorner)
                        )
                    } else {
                        val minFillW = oneToOnePx
                        val fillW = (minFillW + (innerW - minFillW) * animatedFraction).coerceIn(minFillW, innerW)
                        val fillBrush = when {
                            isSolidGradient -> Brush.horizontalGradient(listOf(onGradientFg, onGradientFg))
                            isGrad -> Brush.horizontalGradient(listOf(resolvedAccent, secondaryAccent))
                            else -> Brush.horizontalGradient(listOf(resolvedAccent, resolvedAccent))
                        }
                        drawRoundRect(
                            brush = fillBrush,
                            topLeft = Offset(pad, pad),
                            size = Size(fillW, innerH),
                            cornerRadius = CornerRadius(innerCorner, innerCorner)
                        )
                    }
                }

                if (isVertical) {
                    val travelDp = (innerHDp - oneToOneDp).coerceAtLeast(1.dp)
                    val pctOnFill = if (travelDp <= 18.dp) {
                        true
                    } else {
                        animatedFraction >= ((travelDp - 14.dp) / travelDp).coerceIn(0.65f, 0.92f)
                    }
                    val pctOnGradColor = if (isGrad && !isSolidGradient) onSecondaryAccentColor else onFillContentColor
                    Text(
                        text = "${pct}%",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (pctOnFill) pctOnGradColor else onTrackContentColor,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 10.dp, start = 4.dp, end = 4.dp)
                    )

                    // Icon centered inside the 1:1 bottom pill box
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = innerPadDp)
                            .size(width = innerWDp, height = oneToOneDp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = brightnessIcon,
                            contentDescription = "$sliderKindName $pct percent",
                            tint = onFillContentColor,
                            modifier = Modifier.size(iconSizeDp)
                        )
                    }
                } else {
                    val travelDp = (innerWDp - oneToOneDp).coerceAtLeast(1.dp)
                    val pctOnFill = if (travelDp <= 28.dp) {
                        true
                    } else {
                        animatedFraction >= ((travelDp - 24.dp) / travelDp).coerceIn(0.70f, 0.92f)
                    }
                    // Icon centered inside the 1:1 start pill box
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(start = innerPadDp)
                            .size(width = oneToOneDp, height = innerHDp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = brightnessIcon,
                            contentDescription = "$sliderKindName $pct percent",
                            tint = onFillContentColor,
                            modifier = Modifier.size(iconSizeDp)
                        )
                    }

                    if (sliderKind != ComplicationSliderKind.BRIGHTNESS) {
                        val pctOnGradColor = if (isGrad && !isSolidGradient) onSecondaryAccentColor else onFillContentColor
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(start = innerPadDp + oneToOneDp + 8.dp, end = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.End
                        ) {
                            Text(
                                text = "${pct}%",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (pctOnFill) pctOnGradColor else onTrackContentColor
                            )
                        }
                    }
                }
            }

            BrightnessTileSliderStyle.MATERIAL_3 -> {
                val trackTint = if (isSolidGradient) {
                    onGradientFg.copy(alpha = 0.28f)
                } else {
                    resolvedAccent.copy(alpha = 0.22f)
                }
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val gapPx = 5.dp.toPx()
                    if (isVertical) {
                        val centerX = size.width / 2f
                        val startY = 14.dp.toPx()
                        val bottomInset = 34.dp.toPx()
                        val endY = (size.height - bottomInset).coerceAtLeast(startY + 24f)
                        val trackH = (endY - startY).coerceAtLeast(12f)
                        val trackW = (size.width * 0.24f).coerceIn(10.dp.toPx(), 16.dp.toPx())
                        val thumbY = endY - trackH * animatedFraction
                        val thumbBarW = (trackW * 1.45f).coerceAtLeast(14.dp.toPx())
                        val thumbBarH = 4.dp.toPx()

                        // Top inactive segment
                        val inactiveBottom = (thumbY - gapPx).coerceAtLeast(startY)
                        if (inactiveBottom > startY + 2f) {
                            drawRoundRect(
                                color = trackTint,
                                topLeft = Offset(centerX - trackW / 2f, startY),
                                size = Size(trackW, inactiveBottom - startY),
                                cornerRadius = CornerRadius(trackW / 2f, trackW / 2f)
                            )
                        }
                        // Bottom active segment
                        val activeTop = (thumbY + gapPx).coerceAtMost(endY)
                        if (endY > activeTop + 2f) {
                            drawRoundRect(
                                color = sliderPrimaryFg,
                                topLeft = Offset(centerX - trackW / 2f, activeTop),
                                size = Size(trackW, endY - activeTop),
                                cornerRadius = CornerRadius(trackW / 2f, trackW / 2f)
                            )
                        }
                        // M3 handle bar
                        drawRoundRect(
                            color = sliderPrimaryFg,
                            topLeft = Offset(centerX - thumbBarW / 2f, thumbY - thumbBarH / 2f),
                            size = Size(thumbBarW, thumbBarH),
                            cornerRadius = CornerRadius(thumbBarH / 2f, thumbBarH / 2f)
                        )
                    } else {
                        val startX = 40.dp.toPx()
                        val endX = (size.width - 14.dp.toPx()).coerceAtLeast(startX + 24f)
                        val trackW = (endX - startX).coerceAtLeast(12f)
                        val trackH = (size.height * 0.28f).coerceIn(9.dp.toPx(), 15.dp.toPx())
                        val centerY = size.height / 2f
                        val thumbX = startX + trackW * animatedFraction
                        val thumbBarW = 4.dp.toPx()
                        val thumbBarH = (trackH * 1.45f).coerceAtLeast(15.dp.toPx())

                        // Left active segment
                        val activeRight = (thumbX - gapPx).coerceAtLeast(startX)
                        if (activeRight > startX + 2f) {
                            drawRoundRect(
                                color = sliderPrimaryFg,
                                topLeft = Offset(startX, centerY - trackH / 2f),
                                size = Size(activeRight - startX, trackH),
                                cornerRadius = CornerRadius(trackH / 2f, trackH / 2f)
                            )
                        }
                        // Right inactive segment
                        val inactiveLeft = (thumbX + gapPx).coerceAtMost(endX)
                        if (endX > inactiveLeft + 2f) {
                            drawRoundRect(
                                color = trackTint,
                                topLeft = Offset(inactiveLeft, centerY - trackH / 2f),
                                size = Size(endX - inactiveLeft, trackH),
                                cornerRadius = CornerRadius(trackH / 2f, trackH / 2f)
                            )
                        }
                        // M3 vertical handle
                        drawRoundRect(
                            color = sliderPrimaryFg,
                            topLeft = Offset(thumbX - thumbBarW / 2f, centerY - thumbBarH / 2f),
                            size = Size(thumbBarW, thumbBarH),
                            cornerRadius = CornerRadius(thumbBarW / 2f, thumbBarW / 2f)
                        )
                        // Stop indicator dot
                        drawCircle(
                            color = sliderPrimaryFg.copy(alpha = 0.65f),
                            radius = 2.dp.toPx(),
                            center = Offset(endX - trackH * 0.35f, centerY)
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            horizontal = if (isVertical) 4.dp else 12.dp,
                            vertical = 10.dp
                        ),
                    contentAlignment = if (isVertical) Alignment.BottomCenter else Alignment.CenterStart
                ) {
                    Icon(
                        imageVector = brightnessIcon,
                        contentDescription = "$sliderKindName $pct percent",
                        tint = sliderPrimaryFg,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }

            BrightnessTileSliderStyle.WAVY -> {
                val trackTint = if (isSolidGradient) {
                    onGradientFg.copy(alpha = 0.28f)
                } else {
                    resolvedAccent.copy(alpha = 0.24f)
                }
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokePx = 4.dp.toPx()
                    val waveAmp = 3.5.dp.toPx()
                    val waveLen = 22.dp.toPx()
                    val steps = ((if (isVertical) size.height else size.width) / 4.dp.toPx())
                        .roundToInt()
                        .coerceIn(48, 120)

                    if (isVertical) {
                        val centerX = size.width / 2f
                        val startY = 14.dp.toPx()
                        val bottomInset = 34.dp.toPx()
                        val endY = (size.height - bottomInset).coerceAtLeast(startY + 24f)
                        val trackH = (endY - startY).coerceAtLeast(12f)
                        val thumbY = endY - trackH * animatedFraction

                        drawLine(
                            color = trackTint,
                            start = Offset(centerX, startY),
                            end = Offset(centerX, thumbY),
                            strokeWidth = strokePx,
                            cap = StrokeCap.Round
                        )
                        val activeLen = (endY - thumbY).coerceAtLeast(0f)
                        if (activeLen > 2f) {
                            val path = Path()
                            for (i in 0..steps) {
                                val t = i / steps.toFloat()
                                val y = endY - t * activeLen
                                val envelope = sin(t * PI).toFloat()
                                val x = centerX + sin((y / waveLen) * 2f * PI + wavePhase).toFloat() * waveAmp * envelope
                                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                            }
                            drawPath(
                                path = path,
                                color = sliderPrimaryFg,
                                style = Stroke(width = strokePx, cap = StrokeCap.Round)
                            )
                        }
                        drawCircle(
                            color = sliderPrimaryFg,
                            radius = 6.dp.toPx(),
                            center = Offset(centerX, thumbY)
                        )
                    } else {
                        val startX = 40.dp.toPx()
                        val endX = (size.width - 14.dp.toPx()).coerceAtLeast(startX + 24f)
                        val trackW = (endX - startX).coerceAtLeast(12f)
                        val centerY = size.height / 2f
                        val thumbX = startX + trackW * animatedFraction

                        drawLine(
                            color = trackTint,
                            start = Offset(thumbX, centerY),
                            end = Offset(endX, centerY),
                            strokeWidth = strokePx,
                            cap = StrokeCap.Round
                        )
                        val activeLen = (thumbX - startX).coerceAtLeast(0f)
                        if (activeLen > 2f) {
                            val path = Path()
                            for (i in 0..steps) {
                                val t = i / steps.toFloat()
                                val x = startX + t * activeLen
                                val envelope = sin(t * PI).toFloat()
                                val y = centerY + sin((x / waveLen) * 2f * PI + wavePhase).toFloat() * waveAmp * envelope
                                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                            }
                            drawPath(
                                path = path,
                                color = sliderPrimaryFg,
                                style = Stroke(width = strokePx, cap = StrokeCap.Round)
                            )
                        }
                        drawCircle(
                            color = sliderPrimaryFg,
                            radius = 6.dp.toPx(),
                            center = Offset(thumbX, centerY)
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            horizontal = if (isVertical) 4.dp else 12.dp,
                            vertical = 10.dp
                        ),
                    contentAlignment = if (isVertical) Alignment.BottomCenter else Alignment.CenterStart
                ) {
                    Icon(
                        imageVector = brightnessIcon,
                        contentDescription = "$sliderKindName $pct percent",
                        tint = sliderPrimaryFg,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }

            BrightnessTileSliderStyle.MINIMAL -> {
                val trackTint = onTrackContentColor.copy(alpha = if (isSolidGradient) 0.28f else 0.22f)
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokePx = 3.dp.toPx()
                    if (isVertical) {
                        val centerX = size.width / 2f
                        val startY = 26.dp.toPx()
                        val bottomInset = 34.dp.toPx()
                        val endY = (size.height - bottomInset).coerceAtLeast(startY + 20f)
                        val trackH = (endY - startY).coerceAtLeast(10f)
                        val thumbY = endY - trackH * animatedFraction

                        drawLine(
                            color = trackTint,
                            start = Offset(centerX, startY),
                            end = Offset(centerX, endY),
                            strokeWidth = strokePx,
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = sliderPrimaryFg,
                            start = Offset(centerX, endY),
                            end = Offset(centerX, thumbY),
                            strokeWidth = strokePx,
                            cap = StrokeCap.Round
                        )
                        drawCircle(
                            color = sliderPrimaryFg.copy(alpha = 0.28f),
                            radius = 9.dp.toPx(),
                            center = Offset(centerX, thumbY)
                        )
                        drawCircle(
                            color = sliderPrimaryFg,
                            radius = 4.5.dp.toPx(),
                            center = Offset(centerX, thumbY)
                        )
                    } else {
                        val startX = 40.dp.toPx()
                        val rightInsetPx = if (sliderKind == ComplicationSliderKind.BRIGHTNESS) 14.dp.toPx() else 42.dp.toPx()
                        val endX = (size.width - rightInsetPx).coerceAtLeast(startX + 20f)
                        val trackW = (endX - startX).coerceAtLeast(10f)
                        val centerY = size.height / 2f
                        val thumbX = startX + trackW * animatedFraction

                        drawLine(
                            color = trackTint,
                            start = Offset(startX, centerY),
                            end = Offset(endX, centerY),
                            strokeWidth = strokePx,
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = sliderPrimaryFg,
                            start = Offset(startX, centerY),
                            end = Offset(thumbX, centerY),
                            strokeWidth = strokePx,
                            cap = StrokeCap.Round
                        )
                        drawCircle(
                            color = sliderPrimaryFg.copy(alpha = 0.28f),
                            radius = 9.dp.toPx(),
                            center = Offset(thumbX, centerY)
                        )
                        drawCircle(
                            color = sliderPrimaryFg,
                            radius = 4.5.dp.toPx(),
                            center = Offset(thumbX, centerY)
                        )
                    }
                }
                if (isVertical) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(vertical = 7.dp, horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${pct}%",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = onTrackContentColor
                        )
                        Icon(
                            imageVector = brightnessIcon,
                            contentDescription = "$sliderKindName $pct percent",
                            tint = sliderPrimaryFg,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Icon(
                            imageVector = brightnessIcon,
                            contentDescription = "$sliderKindName $pct percent",
                            tint = sliderPrimaryFg,
                            modifier = Modifier.size(18.dp)
                        )
                        if (sliderKind != ComplicationSliderKind.BRIGHTNESS) {
                            Text(
                                text = "${pct}%",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = onTrackContentColor
                            )
                        }
                    }
                }
            }

            BrightnessTileSliderStyle.SPLIT_CAPSULE -> {
                val crossDp = minOf(wDp, hDp)
                val handleThicknessDp = if (hasOutsideLabel) 4.5.dp else 4.dp
                val splitGapDp = if (hasOutsideLabel) 4.5.dp else 4.dp
                val edgePadDp = 2.dp
                val handleOverhangDp = if (hasOutsideLabel) {
                    (crossDp * 0.065f).coerceIn(2.5.dp, 4.5.dp)
                } else {
                    (crossDp * 0.06f).coerceIn(2.5.dp, 4.dp)
                }
                val handleEdgeInsetDp = when {
                    hasOutsideLabel -> 0.dp
                    suppressOuterContainerGradient -> (crossDp * 0.06f).coerceIn(2.dp, 5.dp)
                    else -> (crossDp * 0.12f).coerceIn(5.dp, 10.dp)
                }
                val bodyCrossInsetDp = handleEdgeInsetDp + handleOverhangDp
                val bodyCrossDp = (crossDp - bodyCrossInsetDp * 2).coerceAtLeast(24.dp)

                val splitInactiveBg = remember(
                    preset,
                    isEffectiveOutline,
                    isSolidGradient,
                    suppressOuterContainerGradient,
                    inactiveTrackColor,
                    resolvedAccent,
                    onGradientFg,
                    isDark
                ) {
                    when {
                        isEffectiveOutline -> Color.Transparent
                        suppressOuterContainerGradient && isSolidGradient -> onGradientFg.copy(alpha = 0.22f)
                        preset == LargeTileStylePreset.TONAL -> resolvedAccent.copy(alpha = if (isDark) 0.22f else 0.14f)
                        preset == LargeTileStylePreset.GLASS -> resolvedAccent.copy(alpha = 0.18f)
                        preset == LargeTileStylePreset.CONTRAST -> if (isDark) Color(0xFF18181B) else Color(0xFFF4F4F5)
                        else -> inactiveTrackColor
                    }
                }
                val splitActiveSolidColor = if (suppressOuterContainerGradient && isSolidGradient) {
                    onGradientFg
                } else {
                    resolvedAccent
                }
                val splitOnActiveColor = when {
                    isEffectiveOutline -> resolvedAccent
                    suppressOuterContainerGradient && isSolidGradient -> onGradientBtnContent
                    isSolidGradient -> onResolvedAccentColor
                    else -> resolveComplicationOnAccentColor(
                        fillAccent = splitActiveSolidColor,
                        isDark = isDark,
                        preset = preset,
                        hasCustomAccent = hasCustomAccent || (suppressOuterContainerGradient && isSolidGradient)
                    )
                }
                val splitOnInactiveColor = when {
                    isEffectiveOutline -> if (isDark) Color.White else Color(0xFF1F2937)
                    suppressOuterContainerGradient && isSolidGradient -> onGradientFg
                    splitInactiveBg.alpha >= 0.5f ->
                        if (splitInactiveBg.luminance() > 0.52f) Color(0xFF181C24) else Color.White
                    else -> if (isDark) Color.White else Color(0xFF1F2937)
                }
                val splitIcon = when (sliderKind) {
                    ComplicationSliderKind.VOLUME -> if (pct == 0) Icons.Default.VolumeOff else Icons.Default.MusicNote
                    ComplicationSliderKind.BRIGHTNESS -> Icons.Default.Brightness6
                }
                val splitIconSizeDp = if (hasOutsideLabel) {
                    (crossDp * 0.34f).coerceIn(18.dp, 26.dp)
                } else {
                    (bodyCrossDp * 0.44f).coerceIn(17.dp, 23.dp)
                }

                Canvas(modifier = Modifier.fillMaxSize()) {
                    val handleInsetPx = handleEdgeInsetDp.toPx()
                    val bodyInsetPx = bodyCrossInsetDp.toPx()
                    val handlePx = handleThicknessDp.toPx()
                    val gapPx = splitGapDp.toPx()
                    val edgePadPx = edgePadDp.toPx()
                    val innerCornerPx = resolveSplitCapsuleInnerCornerDp(
                        outerCornerDp = effectiveCorner,
                        hasOutsideLabel = hasOutsideLabel
                    ).dp.toPx()
                    val handleCornerPx = minOf(handlePx * 0.5f, effectiveCorner.dp.toPx())
                    val strokePx = outlineWidth.toPx()
                    val inactiveStrokeColor = outlineColor ?: onTrackContentColor.copy(alpha = 0.42f)

                    if (isVertical) {
                        val bodyLeft = bodyInsetPx
                        val bodyRight = (size.width - bodyInsetPx).coerceAtLeast(bodyLeft + 1f)
                        val bodyW = (bodyRight - bodyLeft).coerceAtLeast(1f)
                        val handleLeft = handleInsetPx
                        val handleW = (size.width - handleInsetPx * 2f).coerceAtLeast(bodyW)
                        val targetOuterR = effectiveCorner.dp.toPx().coerceAtMost(bodyW * 0.5f)

                        val minCenterY = handlePx * 0.5f + edgePadPx
                        val maxCenterY = (size.height - handlePx * 0.5f - edgePadPx).coerceAtLeast(minCenterY)
                        val handleCenterY = maxCenterY - (maxCenterY - minCenterY) * animatedFraction

                        val inactiveBottom = (handleCenterY - handlePx * 0.5f - gapPx).coerceAtLeast(0f)
                        val activeTop = (handleCenterY + handlePx * 0.5f + gapPx).coerceAtMost(size.height)
                        val activeH = (size.height - activeTop).coerceAtLeast(0f)

                        // Top inactive segment
                        if (inactiveBottom >= 2.dp.toPx()) {
                            val clampedInner = innerCornerPx.coerceAtMost(inactiveBottom * 0.35f)
                            val clampedOuter = targetOuterR.coerceAtMost((inactiveBottom - clampedInner).coerceAtLeast(0f))
                            val topPath = Path().apply {
                                addRoundRect(
                                    RoundRect(
                                        left = bodyLeft,
                                        top = 0f,
                                        right = bodyRight,
                                        bottom = inactiveBottom,
                                        topLeftCornerRadius = CornerRadius(clampedOuter, clampedOuter),
                                        topRightCornerRadius = CornerRadius(clampedOuter, clampedOuter),
                                        bottomRightCornerRadius = CornerRadius(clampedInner, clampedInner),
                                        bottomLeftCornerRadius = CornerRadius(clampedInner, clampedInner)
                                    )
                                )
                            }
                            if (!isEffectiveOutline) {
                                drawPath(path = topPath, color = splitInactiveBg)
                                if (preset == LargeTileStylePreset.GLASS || preset == LargeTileStylePreset.TONAL) {
                                    drawPath(path = topPath, color = inactiveStrokeColor, style = Stroke(width = 1.dp.toPx()))
                                }
                            } else if (outlineBrush != null) {
                                drawPath(path = topPath, brush = outlineBrush, style = Stroke(width = strokePx))
                            } else {
                                drawPath(path = topPath, color = inactiveStrokeColor, style = Stroke(width = strokePx))
                            }
                        }

                        // Bottom active segment
                        if (activeH >= 2.dp.toPx()) {
                            val clampedInner = innerCornerPx.coerceAtMost(activeH * 0.35f)
                            val clampedOuter = targetOuterR.coerceAtMost((activeH - clampedInner).coerceAtLeast(0f))
                            val bottomPath = Path().apply {
                                addRoundRect(
                                    RoundRect(
                                        left = bodyLeft,
                                        top = activeTop,
                                        right = bodyRight,
                                        bottom = size.height,
                                        topLeftCornerRadius = CornerRadius(clampedInner, clampedInner),
                                        topRightCornerRadius = CornerRadius(clampedInner, clampedInner),
                                        bottomRightCornerRadius = CornerRadius(clampedOuter, clampedOuter),
                                        bottomLeftCornerRadius = CornerRadius(clampedOuter, clampedOuter)
                                    )
                                )
                            }
                            val activeGradBrush = if (!suppressOuterContainerGradient && useAnyGradient) {
                                Brush.verticalGradient(listOf(secondaryAccent, resolvedAccent))
                            } else null
                            if (!isEffectiveOutline) {
                                if (activeGradBrush != null) {
                                    drawPath(path = bottomPath, brush = activeGradBrush)
                                } else {
                                    drawPath(path = bottomPath, color = splitActiveSolidColor)
                                }
                            } else if (outlineBrush != null) {
                                drawPath(path = bottomPath, brush = outlineBrush, style = Stroke(width = strokePx))
                            } else {
                                drawPath(path = bottomPath, color = splitActiveSolidColor, style = Stroke(width = strokePx))
                            }
                        }

                        // Protruding horizontal handle bar extending slightly past capsule edges
                        val handleTop = (handleCenterY - handlePx * 0.5f).coerceIn(0f, (size.height - handlePx).coerceAtLeast(0f))
                        val handleGradBrush = if (!suppressOuterContainerGradient && useAnyGradient) {
                            Brush.horizontalGradient(listOf(resolvedAccent, secondaryAccent))
                        } else null
                        if (handleGradBrush != null) {
                            drawRoundRect(
                                brush = handleGradBrush,
                                topLeft = Offset(handleLeft, handleTop),
                                size = Size(handleW, handlePx),
                                cornerRadius = CornerRadius(handleCornerPx, handleCornerPx)
                            )
                        } else {
                            drawRoundRect(
                                color = splitActiveSolidColor,
                                topLeft = Offset(handleLeft, handleTop),
                                size = Size(handleW, handlePx),
                                cornerRadius = CornerRadius(handleCornerPx, handleCornerPx)
                            )
                        }
                    } else {
                        val bodyTop = bodyInsetPx
                        val bodyBottom = (size.height - bodyInsetPx).coerceAtLeast(bodyTop + 1f)
                        val bodyH = (bodyBottom - bodyTop).coerceAtLeast(1f)
                        val handleTop = handleInsetPx
                        val handleH = (size.height - handleInsetPx * 2f).coerceAtLeast(bodyH)
                        val targetOuterR = effectiveCorner.dp.toPx().coerceAtMost(bodyH * 0.5f)

                        val minCenterX = handlePx * 0.5f + edgePadPx
                        val maxCenterX = (size.width - handlePx * 0.5f - edgePadPx).coerceAtLeast(minCenterX)
                        val handleCenterX = minCenterX + (maxCenterX - minCenterX) * animatedFraction

                        val activeRight = (handleCenterX - handlePx * 0.5f - gapPx).coerceAtLeast(0f)
                        val inactiveLeft = (handleCenterX + handlePx * 0.5f + gapPx).coerceAtMost(size.width)
                        val inactiveW = (size.width - inactiveLeft).coerceAtLeast(0f)

                        // Left active segment
                        if (activeRight >= 2.dp.toPx()) {
                            val clampedInner = innerCornerPx.coerceAtMost(activeRight * 0.35f)
                            val clampedOuter = targetOuterR.coerceAtMost((activeRight - clampedInner).coerceAtLeast(0f))
                            val leftPath = Path().apply {
                                addRoundRect(
                                    RoundRect(
                                        left = 0f,
                                        top = bodyTop,
                                        right = activeRight,
                                        bottom = bodyBottom,
                                        topLeftCornerRadius = CornerRadius(clampedOuter, clampedOuter),
                                        topRightCornerRadius = CornerRadius(clampedInner, clampedInner),
                                        bottomRightCornerRadius = CornerRadius(clampedInner, clampedInner),
                                        bottomLeftCornerRadius = CornerRadius(clampedOuter, clampedOuter)
                                    )
                                )
                            }
                            val activeGradBrush = if (!suppressOuterContainerGradient && useAnyGradient) {
                                Brush.horizontalGradient(listOf(resolvedAccent, secondaryAccent))
                            } else null
                            if (!isEffectiveOutline) {
                                if (activeGradBrush != null) {
                                    drawPath(path = leftPath, brush = activeGradBrush)
                                } else {
                                    drawPath(path = leftPath, color = splitActiveSolidColor)
                                }
                            } else if (outlineBrush != null) {
                                drawPath(path = leftPath, brush = outlineBrush, style = Stroke(width = strokePx))
                            } else {
                                drawPath(path = leftPath, color = splitActiveSolidColor, style = Stroke(width = strokePx))
                            }
                        }

                        // Right inactive segment
                        if (inactiveW >= 2.dp.toPx()) {
                            val clampedInner = innerCornerPx.coerceAtMost(inactiveW * 0.35f)
                            val clampedOuter = targetOuterR.coerceAtMost((inactiveW - clampedInner).coerceAtLeast(0f))
                            val rightPath = Path().apply {
                                addRoundRect(
                                    RoundRect(
                                        left = inactiveLeft,
                                        top = bodyTop,
                                        right = size.width,
                                        bottom = bodyBottom,
                                        topLeftCornerRadius = CornerRadius(clampedInner, clampedInner),
                                        topRightCornerRadius = CornerRadius(clampedOuter, clampedOuter),
                                        bottomRightCornerRadius = CornerRadius(clampedOuter, clampedOuter),
                                        bottomLeftCornerRadius = CornerRadius(clampedInner, clampedInner)
                                    )
                                )
                            }
                            if (!isEffectiveOutline) {
                                drawPath(path = rightPath, color = splitInactiveBg)
                                if (preset == LargeTileStylePreset.GLASS || preset == LargeTileStylePreset.TONAL) {
                                    drawPath(path = rightPath, color = inactiveStrokeColor, style = Stroke(width = 1.dp.toPx()))
                                }
                            } else if (outlineBrush != null) {
                                drawPath(path = rightPath, brush = outlineBrush, style = Stroke(width = strokePx))
                            } else {
                                drawPath(path = rightPath, color = inactiveStrokeColor, style = Stroke(width = strokePx))
                            }
                        }

                        // Protruding vertical handle bar extending slightly past capsule edges
                        val handleLeft = (handleCenterX - handlePx * 0.5f).coerceIn(0f, (size.width - handlePx).coerceAtLeast(0f))
                        val handleGradBrush = if (!suppressOuterContainerGradient && useAnyGradient) {
                            Brush.verticalGradient(listOf(secondaryAccent, resolvedAccent))
                        } else null
                        if (handleGradBrush != null) {
                            drawRoundRect(
                                brush = handleGradBrush,
                                topLeft = Offset(handleLeft, handleTop),
                                size = Size(handlePx, handleH),
                                cornerRadius = CornerRadius(handleCornerPx, handleCornerPx)
                            )
                        } else {
                            drawRoundRect(
                                color = splitActiveSolidColor,
                                topLeft = Offset(handleLeft, handleTop),
                                size = Size(handlePx, handleH),
                                cornerRadius = CornerRadius(handleCornerPx, handleCornerPx)
                            )
                        }
                    }
                }

                // Position icon right alongside the drag handle inside the active segment,
                // flipping across the handle to the inactive segment only when space gets tight.
                val handleIconMarginDp = if (hasOutsideLabel) 10.dp else 9.dp
                val minIconFitDp = splitIconSizeDp + handleIconMarginDp * 2

                if (isVertical) {
                    val minCenterYDp = handleThicknessDp * 0.5f + edgePadDp
                    val maxCenterYDp = (hDp - handleThicknessDp * 0.5f - edgePadDp).coerceAtLeast(minCenterYDp)
                    val handleCenterYDp = maxCenterYDp - (maxCenterYDp - minCenterYDp) * animatedFraction
                    val inactiveHDp = (handleCenterYDp - handleThicknessDp * 0.5f - splitGapDp).coerceAtLeast(0.dp)
                    val activeTopDp = (handleCenterYDp + handleThicknessDp * 0.5f + splitGapDp).coerceAtMost(hDp)
                    val activeHDp = (hDp - activeTopDp).coerceAtLeast(0.dp)
                    val iconInActive = when {
                        activeHDp >= minIconFitDp -> true
                        inactiveHDp >= minIconFitDp -> false
                        else -> activeHDp >= inactiveHDp
                    }
                    val hostSegmentHDp = if (iconInActive) activeHDp else inactiveHDp
                    val edgePadAlongHandleDp = handleIconMarginDp.coerceAtMost(
                        ((hostSegmentHDp - splitIconSizeDp) * 0.5f).coerceAtLeast(2.dp)
                    )
                    val iconTint by animateColorAsState(
                        targetValue = if (iconInActive) splitOnActiveColor else splitOnInactiveColor,
                        animationSpec = tween(durationMillis = 150),
                        label = "splitCapsuleIconTintV"
                    )

                    Box(
                        modifier = Modifier
                            .align(if (iconInActive) Alignment.BottomCenter else Alignment.TopCenter)
                            .fillMaxWidth()
                            .height(hostSegmentHDp)
                            .padding(
                                start = bodyCrossInsetDp + 2.dp,
                                end = bodyCrossInsetDp + 2.dp,
                                top = if (iconInActive) edgePadAlongHandleDp else 2.dp,
                                bottom = if (iconInActive) 2.dp else edgePadAlongHandleDp
                            ),
                        contentAlignment = if (iconInActive) Alignment.TopCenter else Alignment.BottomCenter
                    ) {
                        Icon(
                            imageVector = splitIcon,
                            contentDescription = "$sliderKindName $pct percent",
                            tint = iconTint,
                            modifier = Modifier.size(splitIconSizeDp)
                        )
                    }
                } else {
                    val minCenterXDp = handleThicknessDp * 0.5f + edgePadDp
                    val maxCenterXDp = (wDp - handleThicknessDp * 0.5f - edgePadDp).coerceAtLeast(minCenterXDp)
                    val handleCenterXDp = minCenterXDp + (maxCenterXDp - minCenterXDp) * animatedFraction
                    val activeWDp = (handleCenterXDp - handleThicknessDp * 0.5f - splitGapDp).coerceAtLeast(0.dp)
                    val inactiveLeftDp = (handleCenterXDp + handleThicknessDp * 0.5f + splitGapDp).coerceAtMost(wDp)
                    val inactiveWDp = (wDp - inactiveLeftDp).coerceAtLeast(0.dp)
                    val iconInActive = when {
                        activeWDp >= minIconFitDp -> true
                        inactiveWDp >= minIconFitDp -> false
                        else -> activeWDp >= inactiveWDp
                    }
                    val hostSegmentWDp = if (iconInActive) activeWDp else inactiveWDp
                    val edgePadAlongHandleDp = handleIconMarginDp.coerceAtMost(
                        ((hostSegmentWDp - splitIconSizeDp) * 0.5f).coerceAtLeast(2.dp)
                    )
                    val iconTint by animateColorAsState(
                        targetValue = if (iconInActive) splitOnActiveColor else splitOnInactiveColor,
                        animationSpec = tween(durationMillis = 150),
                        label = "splitCapsuleIconTintH"
                    )

                    Box(
                        modifier = Modifier
                            .align(if (iconInActive) Alignment.CenterStart else Alignment.CenterEnd)
                            .fillMaxHeight()
                            .width(hostSegmentWDp)
                            .padding(
                                top = bodyCrossInsetDp + 2.dp,
                                bottom = bodyCrossInsetDp + 2.dp,
                                start = if (iconInActive) 4.dp else edgePadAlongHandleDp,
                                end = if (iconInActive) edgePadAlongHandleDp else 4.dp
                            ),
                        contentAlignment = if (iconInActive) Alignment.CenterEnd else Alignment.CenterStart
                    ) {
                        Icon(
                            imageVector = splitIcon,
                            contentDescription = "$sliderKindName $pct percent",
                            tint = iconTint,
                            modifier = Modifier.size(splitIconSizeDp)
                        )
                    }
                }
            }
        }

        // Subtle spacer so unused width/height doesn't warn; keeps responsive constraint reads clean.
        if (wDp <= 0.dp || hDp <= 0.dp) {
            Spacer(modifier = Modifier.size(0.dp))
        }
    }
}

/**
 * Full grid-cell wrapper for [BrightnessComplicationSliderTile] that keeps the Brightness
 * complication label always visible: below the slider aligned with adjacent QS tiles when outside
 * labels are enabled, or cleanly inside the slider when outside labels are hidden/moved inside.
 */
@Composable
fun BrightnessComplicationSliderCell(
    tile: QsTileModel,
    brightness: Int,
    minBrightness: Int,
    maxBrightness: Int,
    isVertical: Boolean,
    style: BrightnessTileSliderStyle,
    cornerDp: Float,
    accentColor: Color,
    inactiveTrackColor: Color,
    isInteractive: Boolean,
    largeTileStyle: LargeTileCustomStyle? = null,
    tileWidth: Dp,
    tileHeight: Dp,
    shapeWidth: Dp,
    shapeHeight: Dp,
    sliderKind: ComplicationSliderKind = ComplicationSliderKind.BRIGHTNESS,
    onBrightnessChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val fontScale = LocalDensity.current.fontScale
    val experimentalAdvancedEditMode by PanelPreferences.experimentalAdvancedEditMode.collectAsState()
    val scope = currentEffectiveTileStylingScope()
    val isQqsSurface = scope == TileStylingScope.QQS
    val isLandscapeQs = scope == TileStylingScope.LANDSCAPE_QS
    val useQqsGlobalStyling = isQqsSurface
    val qqsGlobal by PanelPreferences.qqsGlobalTileSettings.collectAsState()
    val qsLandscapeLayout by PanelPreferences.qsLandscapeLayout.collectAsState()
    val portraitInsideStyles by PanelPreferences.tileInsideStyles.collectAsState()
    val qqsInsideStyles by PanelPreferences.qqsTileInsideStyles.collectAsState()
    val tileInsideStyles = when (scope) {
        TileStylingScope.QQS -> qqsInsideStyles
        TileStylingScope.LANDSCAPE_QS -> qsLandscapeLayout.tileInsideStyles
        TileStylingScope.PORTRAIT_QS -> portraitInsideStyles
    }
    val allowInsideStyle = experimentalAdvancedEditMode || isQqsSurface
    val perTileInside = if (allowInsideStyle) {
        tileInsideStyles[tile.id]?.takeIf { !it.isDefault }
    } else {
        null
    }
    val qsDisableLabelsInExpanded by PanelPreferences.disableLabelsInExpanded.collectAsState()
    val qsTileLabelsInside by PanelPreferences.tileLabelsInside.collectAsState()
    val qsHideTileSubtitles by PanelPreferences.hideTileSubtitles.collectAsState()
    val qsTileSubtitlesInside by PanelPreferences.tileSubtitlesInside.collectAsState()
    val disableLabelsInExpanded = when {
        useQqsGlobalStyling -> qqsGlobal.hideLabels
        isLandscapeQs -> qsLandscapeLayout.globalSettings.hideLabels
        else -> qsDisableLabelsInExpanded
    }
    val tileLabelsInside = when {
        useQqsGlobalStyling -> qqsGlobal.labelsInside
        isLandscapeQs -> qsLandscapeLayout.globalSettings.labelsInside
        else -> qsTileLabelsInside
    }
    val hideTileSubtitles = when {
        useQqsGlobalStyling -> qqsGlobal.hideSubtitles
        isLandscapeQs -> qsLandscapeLayout.globalSettings.hideSubtitles
        else -> qsHideTileSubtitles
    }
    val tileSubtitlesInside = when {
        useQqsGlobalStyling -> qqsGlobal.subtitlesInside
        isLandscapeQs -> qsLandscapeLayout.globalSettings.subtitlesInside
        else -> qsTileSubtitlesInside
    }
    val useQqsStyling = isQqsSurface
    val qsTileLabelFontSize by PanelPreferences.qsTileLabelFontSize.collectAsState()
    val qsTileSubtitleFontSize by PanelPreferences.qsTileSubtitleFontSize.collectAsState()
    val isAndroidOreoStyle by PanelPreferences.isAndroidOreoStyle.collectAsState()
    val isAndroidMarshmallowStyle by PanelPreferences.isAndroidMarshmallowStyle.collectAsState()

    val forceHideOutsideLabels = LocalForceHideTileOutsideLabels.current
    val effectiveHideLabels = perTileInside?.hideLabel ?: disableLabelsInExpanded
    val effectiveLabelsInside = if (allowInsideStyle) {
        perTileInside?.labelsInside ?: tileLabelsInside
    } else {
        false
    }
    val effectiveHideSubtitles = effectiveHideLabels || (
        if (allowInsideStyle) {
            perTileInside?.hideSubtitle ?: hideTileSubtitles
        } else {
            false
        }
    )
    val effectiveSubtitlesInside = if (allowInsideStyle) {
        perTileInside?.subtitlesInside ?: tileSubtitlesInside
    } else {
        false
    }
    val showOutsideLabel = !forceHideOutsideLabels && !useQqsStyling && !effectiveHideLabels && !effectiveLabelsInside
    val showOutsideSubtitle = !forceHideOutsideLabels && !useQqsStyling && !effectiveHideLabels && !effectiveHideSubtitles && !effectiveSubtitlesInside
    val showAnyOutsideText = showOutsideLabel || showOutsideSubtitle
    val defaultFallbackLabel = if (sliderKind == ComplicationSliderKind.VOLUME) "Volume" else "Brightness"
    val effectiveLabel = tile.label.ifBlank { defaultFallbackLabel }
    val safeMin = if (sliderKind == ComplicationSliderKind.VOLUME) {
        minBrightness.coerceAtLeast(0)
    } else {
        minBrightness.coerceAtLeast(1)
    }
    val safeMax = maxBrightness.coerceAtLeast(safeMin + 1)
    val pct = (((brightness.coerceIn(safeMin, safeMax) - safeMin).toFloat() / (safeMax - safeMin).toFloat()) * 100f)
        .roundToInt()
        .coerceIn(0, 100)

    val labelReserveDp = computeComplicationOutsideLabelReserveDp(
        labelFontSizeSp = qsTileLabelFontSize,
        subtitleFontSizeSp = qsTileSubtitleFontSize,
        showOutsideLabel = showOutsideLabel,
        showOutsideSubtitle = showOutsideSubtitle,
        fontScale = fontScale,
        subtitleMaxLines = 1,
        hasExtraMarshmallowOffset = isAndroidMarshmallowStyle
    )

    val (resolvedShapeWidth, resolvedShapeHeight) = resolveComplicationCellShapeDimensions(
        tileWidth = tileWidth,
        tileHeight = tileHeight,
        shapeWidth = shapeWidth,
        shapeHeight = shapeHeight,
        showOutsideLabel = showAnyOutsideText,
        labelReserveDp = labelReserveDp
    )

    val currentSliderInteractionChanged by rememberUpdatedState(LocalOnSliderInteractionChanged.current)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .width(tileWidth)
            .height(tileHeight)
            .wrapContentHeight(Alignment.CenterVertically)
            .verticalComplicationCellGuard(
                enabled = isVertical && isInteractive,
                onSliderInteractionChanged = currentSliderInteractionChanged
            )
    ) {
        Box(
            modifier = if (resolvedShapeWidth > tileWidth) {
                Modifier.wrapContentWidth(Alignment.CenterHorizontally, unbounded = true)
            } else {
                Modifier
            },
            contentAlignment = Alignment.Center
        ) {
            BrightnessComplicationSliderTile(
                brightness = brightness,
                minBrightness = minBrightness,
                maxBrightness = maxBrightness,
                isVertical = isVertical,
                style = style,
                cornerDp = cornerDp,
                accentColor = accentColor,
                inactiveTrackColor = inactiveTrackColor,
                isInteractive = isInteractive,
                largeTileStyle = largeTileStyle,
                label = effectiveLabel,
                showLabelInside = false,
                hasOutsideLabel = showAnyOutsideText,
                sliderKind = sliderKind,
                onBrightnessChange = onBrightnessChange,
                modifier = Modifier.size(width = resolvedShapeWidth, height = resolvedShapeHeight)
            )
        }
        if (showAnyOutsideText) {
            Spacer(modifier = Modifier.height(4.dp))
            val tileLabelColor = when {
                isAndroidOreoStyle -> accentColor
                else -> if (isDark) Color(0xFFCCCCCC) else Color(0xFF333333)
            }
            val tileSubtitleColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
            if (showOutsideLabel) {
                Text(
                    text = effectiveLabel,
                    fontSize = qsTileLabelFontSize.sp,
                    fontWeight = FontWeight.Bold,
                    color = tileLabelColor,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = TextStyle(
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    )
                )
            }
            if (showOutsideSubtitle) {
                val subtitleOffset = if (isAndroidMarshmallowStyle) 1.dp else 0.dp
                Text(
                    text = "${pct}%",
                    fontSize = qsTileSubtitleFontSize.sp,
                    color = tileSubtitleColor,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.offset(y = subtitleOffset),
                    style = TextStyle(
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    )
                )
            }
        }
    }
}

/**
 * Full grid-cell wrapper for the Volume complication slider (2x1+ horizontal or 1x2+ vertical),
 * delegating to [BrightnessComplicationSliderCell] with [ComplicationSliderKind.VOLUME] and 0..1f scaling.
 */
@Composable
fun VolumeComplicationSliderCell(
    tile: QsTileModel,
    volume: Float,
    isVertical: Boolean,
    style: BrightnessTileSliderStyle,
    cornerDp: Float,
    accentColor: Color,
    inactiveTrackColor: Color,
    isInteractive: Boolean,
    largeTileStyle: LargeTileCustomStyle? = null,
    tileWidth: Dp,
    tileHeight: Dp,
    shapeWidth: Dp,
    shapeHeight: Dp,
    onVolumeChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val scaledValue = (volume.coerceIn(0f, 1f) * 1000f).roundToInt().coerceIn(0, 1000)
    BrightnessComplicationSliderCell(
        tile = tile,
        brightness = scaledValue,
        minBrightness = 0,
        maxBrightness = 1000,
        isVertical = isVertical,
        style = style,
        cornerDp = cornerDp,
        accentColor = accentColor,
        inactiveTrackColor = inactiveTrackColor,
        isInteractive = isInteractive,
        largeTileStyle = largeTileStyle,
        tileWidth = tileWidth,
        tileHeight = tileHeight,
        shapeWidth = shapeWidth,
        shapeHeight = shapeHeight,
        sliderKind = ComplicationSliderKind.VOLUME,
        onBrightnessChange = { next ->
            onVolumeChange((next / 1000f).coerceIn(0f, 1f))
        },
        modifier = modifier
    )
}

internal fun resolveBrightnessSliderEffectiveCornerDp(
    style: BrightnessTileSliderStyle,
    cornerDp: Float,
    maxCornerDp: Float = com.example.data.PanelPreferences.MAX_TILE_CORNER_DP
): Float {
    val safeMax = maxCornerDp.coerceAtLeast(0f)
    return when (style) {
        BrightnessTileSliderStyle.PILL, BrightnessTileSliderStyle.GRADIENT_PILL ->
            cornerDp.coerceIn(minOf(14f, safeMax), safeMax)
        BrightnessTileSliderStyle.SPLIT_CAPSULE -> cornerDp.coerceIn(0f, safeMax)
        else -> cornerDp.coerceIn(0f, safeMax)
    }
}

internal fun resolveSplitCapsuleInnerCornerDp(
    outerCornerDp: Float,
    hasOutsideLabel: Boolean
): Float {
    val maxInner = if (hasOutsideLabel) 4.5f else 4f
    return outerCornerDp.coerceIn(0f, maxInner)
}

private val DARK_ON_COMPLICATION_FILL = Color(0xFF111827)

internal fun bestBwContrastColor(bgColor: Color): Color {
    val bgArgb = bgColor.toArgb()
    val darkContrast = ColorUtils.calculateContrast(DARK_ON_COMPLICATION_FILL.toArgb(), bgArgb)
    val whiteContrast = ColorUtils.calculateContrast(0xFFFFFFFF.toInt(), bgArgb)
    return if (darkContrast >= whiteContrast) DARK_ON_COMPLICATION_FILL else Color.White
}

@Composable
internal fun resolveComplicationOnAccentColor(
    fillAccent: Color,
    isDark: Boolean,
    preset: LargeTileStylePreset,
    hasCustomAccent: Boolean
): Color {
    val scheme = MaterialTheme.colorScheme
    val themeElementColor = com.example.ui.theme.getQsTilesElementColor(isDark)
    val themeOnElementColor = com.example.ui.theme.getQsTilesOnElementColor(isDark)
    return remember(fillAccent, isDark, preset, hasCustomAccent, scheme, themeElementColor, themeOnElementColor) {
        val candidate = when {
            hasCustomAccent -> bestBwContrastColor(fillAccent)
            preset == LargeTileStylePreset.SECONDARY -> scheme.onSecondary
            preset == LargeTileStylePreset.TERTIARY -> scheme.onTertiary
            preset == LargeTileStylePreset.CONTRAST ->
                if (isDark) Color(0xFF18181B) else Color(0xFFF4F4F5)
            fillAccent.toArgb() == themeElementColor.toArgb() -> themeOnElementColor
            else -> bestBwContrastColor(fillAccent)
        }
        val contrast = ColorUtils.calculateContrast(candidate.toArgb(), fillAccent.toArgb())
        if (contrast >= 3.0) candidate else bestBwContrastColor(fillAccent)
    }
}

internal fun Modifier.verticalComplicationCellGuard(
    enabled: Boolean,
    onSliderInteractionChanged: (Boolean) -> Unit
): Modifier {
    if (!enabled) return this
    return this.pointerInput(enabled) {
        val verticalGuardSlopPx = (viewConfiguration.touchSlop * 0.45f).coerceIn(4f, 12f)
        val horizontalExitSlopPx = (viewConfiguration.touchSlop * 1.15f).coerceAtLeast(14f)
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            var totalDx = 0f
            var totalDy = 0f
            var lockedVertical = false
            var pointerId = down.id
            try {
                while (true) {
                    val event = awaitPointerEvent()
                    if (event.changes.none { it.pressed }) break
                    val change = event.changes.firstOrNull { it.id == pointerId }
                        ?: event.changes.firstOrNull { it.pressed }
                        ?: break
                    pointerId = change.id
                    if (change.isConsumed) {
                        if (lockedVertical) continue else break
                    }
                    val delta = change.positionChange()
                    totalDx += abs(delta.x)
                    totalDy += abs(delta.y)
                    if (!lockedVertical) {
                        if (totalDx > horizontalExitSlopPx && totalDx > totalDy * 1.4f) {
                            break
                        }
                        if (totalDy > verticalGuardSlopPx && totalDy >= totalDx * 0.7f) {
                            lockedVertical = true
                            onSliderInteractionChanged(true)
                            change.consume()
                        }
                    } else {
                        change.consume()
                    }
                }
            } finally {
                if (lockedVertical) {
                    onSliderInteractionChanged(false)
                }
            }
        }
    }
}


