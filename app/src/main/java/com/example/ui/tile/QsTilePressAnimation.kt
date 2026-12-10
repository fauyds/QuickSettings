package com.example.ui.tile

import android.animation.ObjectAnimator
import android.view.MotionEvent
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.util.lerp
import com.example.data.PanelPreferences
import com.example.data.QsTilePressAnimation
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.sin

/**
 * Applies the user-configured QS Tile on-press animation (with its live slider parameters)
 * to any Compose QS tile, complication card, or chooser preview tile.
 *
 * Works cleanly for both quick taps (enforcing a short visual pulse beat) and press-and-hold
 * without delaying click callbacks.
 */
fun Modifier.qsTilePressAnimation(
    interactionSource: InteractionSource,
    enabled: Boolean = true,
    animationOverride: QsTilePressAnimation? = null,
    glowShape: Shape? = null
): Modifier = composed {
    if (!enabled) return@composed this

    val selectedAnim by PanelPreferences.qsTilePressAnimation.collectAsState()
    val activeAnim = animationOverride ?: selectedAnim
    if (activeAnim == QsTilePressAnimation.NONE) return@composed this

    val bounceScale by PanelPreferences.qsTilePressBounceScale.collectAsState()
    val bounceBounciness by PanelPreferences.qsTilePressBounceBounciness.collectAsState()
    val bounceDurationMs by PanelPreferences.qsTilePressBounceDurationMs.collectAsState()

    val squeezeScaleY by PanelPreferences.qsTilePressSqueezeScaleY.collectAsState()
    val squeezeScaleX by PanelPreferences.qsTilePressSqueezeScaleX.collectAsState()
    val squeezeBounciness by PanelPreferences.qsTilePressSqueezeBounciness.collectAsState()

    val tiltAngle by PanelPreferences.qsTilePressTiltAngle.collectAsState()
    val tiltScale by PanelPreferences.qsTilePressTiltScale.collectAsState()
    val tiltDepthDp by PanelPreferences.qsTilePressTiltDepthDp.collectAsState()

    val glowIntensity by PanelPreferences.qsTilePressGlowIntensity.collectAsState()
    val glowScale by PanelPreferences.qsTilePressGlowScale.collectAsState()
    val glowDurationMs by PanelPreferences.qsTilePressGlowDurationMs.collectAsState()

    val wobbleAngle by PanelPreferences.qsTilePressWobbleAngle.collectAsState()
    val wobbleScale by PanelPreferences.qsTilePressWobbleScale.collectAsState()
    val wobbleDurationMs by PanelPreferences.qsTilePressWobbleDurationMs.collectAsState()

    val popScale by PanelPreferences.qsTilePressPopScale.collectAsState()
    val popBounciness by PanelPreferences.qsTilePressPopBounciness.collectAsState()
    val popDurationMs by PanelPreferences.qsTilePressPopDurationMs.collectAsState()

    var visualPressed by remember { mutableStateOf(false) }
    var lastPressTimestamp by remember { mutableLongStateOf(0L) }
    var tapPulseCount by remember { mutableIntStateOf(0) }

    LaunchedEffect(interactionSource, activeAnim, bounceDurationMs, popDurationMs) {
        interactionSource.interactions.collect { interaction ->
            when (interaction) {
                is PressInteraction.Press -> {
                    lastPressTimestamp = System.currentTimeMillis()
                    visualPressed = true
                    tapPulseCount++
                }
                is PressInteraction.Release -> {
                    val elapsed = System.currentTimeMillis() - lastPressTimestamp
                    val minBeatMs = when (activeAnim) {
                        QsTilePressAnimation.BOUNCE -> (bounceDurationMs * 0.45f).toLong().coerceIn(55L, 120L)
                        QsTilePressAnimation.POP_EXPAND -> (popDurationMs * 0.45f).toLong().coerceIn(55L, 120L)
                        QsTilePressAnimation.ELASTIC_SQUEEZE -> 75L
                        QsTilePressAnimation.DEPTH_TILT -> 75L
                        QsTilePressAnimation.GLOW_PULSE -> 65L
                        QsTilePressAnimation.WOBBLE -> 60L
                        QsTilePressAnimation.NONE -> 0L
                    }
                    if (elapsed < minBeatMs) {
                        delay(minBeatMs - elapsed)
                    }
                    visualPressed = false
                }
                is PressInteraction.Cancel -> {
                    visualPressed = false
                }
            }
        }
    }

    val targetPress = if (visualPressed) 1f else 0f

    val pressProgress by animateFloatAsState(
        targetValue = targetPress,
        animationSpec = when (activeAnim) {
            QsTilePressAnimation.BOUNCE -> {
                val pressT = ((bounceDurationMs - 80f) / 240f).coerceIn(0f, 1f)
                if (visualPressed) {
                    spring(
                        dampingRatio = 0.88f,
                        stiffness = lerp(1800f, 480f, pressT)
                    )
                } else {
                    spring(
                        dampingRatio = lerp(0.95f, 0.30f, bounceBounciness),
                        stiffness = lerp(920f, 240f, pressT)
                    )
                }
            }
            QsTilePressAnimation.ELASTIC_SQUEEZE -> {
                if (visualPressed) {
                    spring(dampingRatio = 0.85f, stiffness = 1300f)
                } else {
                    spring(
                        dampingRatio = lerp(0.92f, 0.28f, squeezeBounciness),
                        stiffness = 440f
                    )
                }
            }
            QsTilePressAnimation.DEPTH_TILT -> {
                if (visualPressed) {
                    spring(dampingRatio = 0.90f, stiffness = 1350f)
                } else {
                    spring(dampingRatio = 0.58f, stiffness = 520f)
                }
            }
            QsTilePressAnimation.GLOW_PULSE -> {
                if (visualPressed) {
                    spring(dampingRatio = 0.88f, stiffness = 1200f)
                } else {
                    spring(dampingRatio = 0.65f, stiffness = 500f)
                }
            }
            QsTilePressAnimation.WOBBLE -> {
                if (visualPressed) {
                    spring(dampingRatio = 0.85f, stiffness = 1300f)
                } else {
                    spring(dampingRatio = 0.56f, stiffness = 480f)
                }
            }
            QsTilePressAnimation.POP_EXPAND -> {
                val pressT = ((popDurationMs - 80f) / 220f).coerceIn(0f, 1f)
                if (visualPressed) {
                    spring(
                        dampingRatio = 0.82f,
                        stiffness = lerp(1700f, 460f, pressT)
                    )
                } else {
                    spring(
                        dampingRatio = lerp(0.95f, 0.32f, popBounciness),
                        stiffness = lerp(880f, 240f, pressT)
                    )
                }
            }
            QsTilePressAnimation.NONE -> spring()
        },
        label = "qs_tile_press_progress"
    )

    val glowWave = remember { Animatable(0f) }
    LaunchedEffect(tapPulseCount, activeAnim) {
        if (tapPulseCount > 0 && activeAnim == QsTilePressAnimation.GLOW_PULSE) {
            glowWave.snapTo(0f)
            glowWave.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = glowDurationMs.toInt().coerceIn(120, 450),
                    easing = FastOutSlowInEasing
                )
            )
        }
    }

    val wobblePhase = remember { Animatable(0f) }
    LaunchedEffect(tapPulseCount, activeAnim) {
        if (tapPulseCount > 0 && activeAnim == QsTilePressAnimation.WOBBLE) {
            wobblePhase.snapTo(0f)
            wobblePhase.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = wobbleDurationMs.toInt().coerceIn(120, 400),
                    easing = LinearEasing
                )
            )
        }
    }

    val transformModifier = Modifier.graphicsLayer {
        when (activeAnim) {
            QsTilePressAnimation.NONE -> Unit
            QsTilePressAnimation.BOUNCE -> {
                val s = lerp(1f, bounceScale, pressProgress).coerceIn(0.65f, 1.18f)
                scaleX = s
                scaleY = s
            }
            QsTilePressAnimation.ELASTIC_SQUEEZE -> {
                scaleX = lerp(1f, squeezeScaleX, pressProgress).coerceIn(0.84f, 1.32f)
                scaleY = lerp(1f, squeezeScaleY, pressProgress).coerceIn(0.65f, 1.22f)
            }
            QsTilePressAnimation.DEPTH_TILT -> {
                cameraDistance = 10f * density
                rotationX = lerp(0f, -tiltAngle, pressProgress)
                val s = lerp(1f, tiltScale, pressProgress).coerceIn(0.78f, 1.08f)
                scaleX = s
                scaleY = s
                translationY = lerp(0f, tiltDepthDp * density, pressProgress)
            }
            QsTilePressAnimation.GLOW_PULSE -> {
                val s = lerp(1f, glowScale, pressProgress).coerceIn(0.76f, 1.08f)
                scaleX = s
                scaleY = s
            }
            QsTilePressAnimation.WOBBLE -> {
                val p = wobblePhase.value
                val rotZ = if (p > 0f && p < 1f) {
                    (sin(p * 3.0 * PI) * (1f - p) * wobbleAngle).toFloat()
                } else {
                    0f
                }
                rotationZ = rotZ
                val s = lerp(1f, wobbleScale, pressProgress).coerceIn(0.76f, 1.08f)
                scaleX = s
                scaleY = s
            }
            QsTilePressAnimation.POP_EXPAND -> {
                val s = lerp(1f, popScale, pressProgress).coerceIn(0.85f, 1.32f)
                scaleX = s
                scaleY = s
            }
        }
    }

    val glowModifier = if (activeAnim == QsTilePressAnimation.GLOW_PULSE) {
        Modifier.drawWithContent {
            drawContent()
            val wave = glowWave.value
            val holdGlow = if (visualPressed) glowIntensity * 0.24f * pressProgress else 0f
            val waveAlpha = if (wave > 0f && wave < 1f) {
                glowIntensity * (1f - wave)
            } else {
                0f
            }
            val effectiveAlpha = maxOf(holdGlow, waveAlpha).coerceIn(0f, 0.95f)
            if (effectiveAlpha > 0.004f && size.width > 0f && size.height > 0f) {
                val drawBloom: () -> Unit = {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val maxRadius = (maxOf(size.width, size.height) * (0.35f + 0.55f * wave)).coerceAtLeast(1f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = effectiveAlpha * 0.72f),
                                Color.White.copy(alpha = effectiveAlpha * 0.28f),
                                Color.Transparent
                            ),
                            center = center,
                            radius = maxRadius
                        ),
                        radius = maxRadius,
                        center = center
                    )
                    if (wave in 0.02f..0.96f) {
                        val ringRadius = (minOf(size.width, size.height) * (0.20f + 0.45f * wave)).coerceAtLeast(1f)
                        drawCircle(
                            color = Color.White.copy(alpha = waveAlpha * 0.55f),
                            radius = ringRadius,
                            center = center,
                            style = Stroke(width = 2.dp.toPx())
                        )
                    }
                }

                if (glowShape != null) {
                    val outline = glowShape.createOutline(size, layoutDirection, this)
                    val clip = androidx.compose.ui.graphics.Path().apply {
                        when (outline) {
                            is androidx.compose.ui.graphics.Outline.Rectangle -> addRect(outline.rect)
                            is androidx.compose.ui.graphics.Outline.Rounded -> addRoundRect(outline.roundRect)
                            is androidx.compose.ui.graphics.Outline.Generic -> addPath(outline.path)
                        }
                    }
                    clipPath(clip) { drawBloom() }
                } else {
                    drawBloom()
                }
            }
        }
    } else {
        Modifier
    }

    return@composed this
        .then(transformModifier)
        .then(glowModifier)
}

/**
 * Attaches the user-configured QS Tile on-press animation to legacy View-based tiles
 * (e.g., KitKat RecyclerView tile cards or View-based tile helpers).
 */
fun View.attachQsTilePressTouchAnimation(enabled: Boolean = true) {
    if (!enabled) {
        setOnTouchListener(null)
        animate().cancel()
        scaleX = 1f
        scaleY = 1f
        rotation = 0f
        rotationX = 0f
        translationY = 0f
        alpha = 1f
        return
    }

    setOnTouchListener { v, event ->
        val animMode = PanelPreferences.qsTilePressAnimation.value
        if (animMode == QsTilePressAnimation.NONE) {
            return@setOnTouchListener false
        }
        val density = v.resources.displayMetrics.density
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                v.animate().cancel()
                when (animMode) {
                    QsTilePressAnimation.BOUNCE -> {
                        val s = PanelPreferences.qsTilePressBounceScale.value
                        val dur = (PanelPreferences.qsTilePressBounceDurationMs.value * 0.45f).toLong().coerceIn(45L, 140L)
                        v.animate()
                            .scaleX(s)
                            .scaleY(s)
                            .setDuration(dur)
                            .setInterpolator(DecelerateInterpolator())
                            .start()
                    }
                    QsTilePressAnimation.ELASTIC_SQUEEZE -> {
                        v.animate()
                            .scaleX(PanelPreferences.qsTilePressSqueezeScaleX.value)
                            .scaleY(PanelPreferences.qsTilePressSqueezeScaleY.value)
                            .setDuration(75L)
                            .setInterpolator(DecelerateInterpolator())
                            .start()
                    }
                    QsTilePressAnimation.DEPTH_TILT -> {
                        val s = PanelPreferences.qsTilePressTiltScale.value
                        v.cameraDistance = 8000f * density
                        v.animate()
                            .scaleX(s)
                            .scaleY(s)
                            .rotationX(-PanelPreferences.qsTilePressTiltAngle.value)
                            .translationY(PanelPreferences.qsTilePressTiltDepthDp.value * density)
                            .setDuration(80L)
                            .setInterpolator(DecelerateInterpolator())
                            .start()
                    }
                    QsTilePressAnimation.GLOW_PULSE -> {
                        val s = PanelPreferences.qsTilePressGlowScale.value
                        val dur = (PanelPreferences.qsTilePressGlowDurationMs.value * 0.35f).toLong().coerceIn(55L, 120L)
                        v.animate()
                            .scaleX(s)
                            .scaleY(s)
                            .alpha((1f - PanelPreferences.qsTilePressGlowIntensity.value * 0.25f).coerceIn(0.65f, 1f))
                            .setDuration(dur)
                            .start()
                    }
                    QsTilePressAnimation.WOBBLE -> {
                        val angle = PanelPreferences.qsTilePressWobbleAngle.value
                        val dur = PanelPreferences.qsTilePressWobbleDurationMs.value.toLong().coerceIn(120L, 400L)
                        val s = PanelPreferences.qsTilePressWobbleScale.value
                        v.animate().scaleX(s).scaleY(s).setDuration(70L).start()
                        ObjectAnimator.ofFloat(v, View.ROTATION, 0f, -angle, angle * 0.7f, -angle * 0.35f, 0f).apply {
                            duration = dur
                            start()
                        }
                    }
                    QsTilePressAnimation.POP_EXPAND -> {
                        val s = PanelPreferences.qsTilePressPopScale.value
                        val dur = (PanelPreferences.qsTilePressPopDurationMs.value * 0.45f).toLong().coerceIn(45L, 140L)
                        v.animate()
                            .scaleX(s)
                            .scaleY(s)
                            .setDuration(dur)
                            .setInterpolator(DecelerateInterpolator())
                            .start()
                    }
                    QsTilePressAnimation.NONE -> Unit
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                val releaseDuration = when (animMode) {
                    QsTilePressAnimation.BOUNCE -> PanelPreferences.qsTilePressBounceDurationMs.value.toLong().coerceIn(90L, 320L)
                    QsTilePressAnimation.ELASTIC_SQUEEZE -> 200L
                    QsTilePressAnimation.DEPTH_TILT -> 160L
                    QsTilePressAnimation.GLOW_PULSE -> PanelPreferences.qsTilePressGlowDurationMs.value.toLong().coerceIn(120L, 450L)
                    QsTilePressAnimation.WOBBLE -> 150L
                    QsTilePressAnimation.POP_EXPAND -> PanelPreferences.qsTilePressPopDurationMs.value.toLong().coerceIn(90L, 300L)
                    QsTilePressAnimation.NONE -> 100L
                }
                val bounciness = when (animMode) {
                    QsTilePressAnimation.BOUNCE -> PanelPreferences.qsTilePressBounceBounciness.value
                    QsTilePressAnimation.ELASTIC_SQUEEZE -> PanelPreferences.qsTilePressSqueezeBounciness.value
                    QsTilePressAnimation.POP_EXPAND -> PanelPreferences.qsTilePressPopBounciness.value
                    else -> 0.35f
                }
                val tension = 0.8f + bounciness * 2.6f
                v.animate()
                    .scaleX(1f)
                    .scaleY(1f)
                    .rotationX(0f)
                    .translationY(0f)
                    .alpha(1f)
                    .setDuration(releaseDuration)
                    .setInterpolator(if (bounciness > 0.1f) OvershootInterpolator(tension) else DecelerateInterpolator())
                    .start()
            }
        }
        false
    }
}
