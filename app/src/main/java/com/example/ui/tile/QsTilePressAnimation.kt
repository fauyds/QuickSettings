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
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.material3.ripple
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
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.example.data.PanelPreferences
import com.example.data.QsTilePressAnimation
import com.example.data.QsTileRippleEffect
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Applies the user-configured QS Tile on-press motion/physics animation
 * to any Compose QS tile.
 */
fun Modifier.qsTilePressAnimation(
    interactionSource: InteractionSource,
    enabled: Boolean = true,
    animationOverride: QsTilePressAnimation? = null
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

    val wobbleAngle by PanelPreferences.qsTilePressWobbleAngle.collectAsState()
    val wobbleScale by PanelPreferences.qsTilePressWobbleScale.collectAsState()
    val wobbleDurationMs by PanelPreferences.qsTilePressWobbleDurationMs.collectAsState()

    val popScale by PanelPreferences.qsTilePressPopScale.collectAsState()
    val popBounciness by PanelPreferences.qsTilePressPopBounciness.collectAsState()
    val popDurationMs by PanelPreferences.qsTilePressPopDurationMs.collectAsState()

    val jellyStrength by PanelPreferences.qsTilePressJellyStrength.collectAsState()
    val jellyDurationMs by PanelPreferences.qsTilePressJellyDurationMs.collectAsState()

    val spinAngle by PanelPreferences.qsTilePressSpinAngle.collectAsState()
    val spinScale by PanelPreferences.qsTilePressSpinScale.collectAsState()

    val heartbeatScale by PanelPreferences.qsTilePressHeartbeatScale.collectAsState()
    val heartbeatDurationMs by PanelPreferences.qsTilePressHeartbeatDurationMs.collectAsState()

    val hopHeightDp by PanelPreferences.qsTilePressHopHeightDp.collectAsState()
    val hopScale by PanelPreferences.qsTilePressHopScale.collectAsState()
    val hopBounciness by PanelPreferences.qsTilePressHopBounciness.collectAsState()

    val rubberStretch by PanelPreferences.qsTilePressRubberStretch.collectAsState()
    val rubberDurationMs by PanelPreferences.qsTilePressRubberDurationMs.collectAsState()

    val clickScale by PanelPreferences.qsTilePressClickScale.collectAsState()
    val clickDepthDp by PanelPreferences.qsTilePressClickDepthDp.collectAsState()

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
                        QsTilePressAnimation.WOBBLE -> 60L
                        QsTilePressAnimation.JELLY_SPRING -> 65L
                        QsTilePressAnimation.SPIN_NUDGE -> 70L
                        QsTilePressAnimation.HEARTBEAT -> 60L
                        QsTilePressAnimation.SPRING_HOP -> 75L
                        QsTilePressAnimation.RUBBER_BAND -> 65L
                        QsTilePressAnimation.TACTILE_CLICK -> 50L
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
            QsTilePressAnimation.JELLY_SPRING -> {
                if (visualPressed) {
                    spring(dampingRatio = 0.82f, stiffness = 1350f)
                } else {
                    spring(dampingRatio = 0.45f, stiffness = 460f)
                }
            }
            QsTilePressAnimation.SPIN_NUDGE -> {
                if (visualPressed) {
                    spring(dampingRatio = 0.85f, stiffness = 1400f)
                } else {
                    spring(dampingRatio = 0.55f, stiffness = 520f)
                }
            }
            QsTilePressAnimation.HEARTBEAT -> {
                spring(dampingRatio = 0.72f, stiffness = 900f)
            }
            QsTilePressAnimation.SPRING_HOP -> {
                if (visualPressed) {
                    spring(dampingRatio = 0.85f, stiffness = 1450f)
                } else {
                    spring(
                        dampingRatio = lerp(0.92f, 0.28f, hopBounciness),
                        stiffness = 460f
                    )
                }
            }
            QsTilePressAnimation.RUBBER_BAND -> {
                if (visualPressed) {
                    spring(dampingRatio = 0.84f, stiffness = 1300f)
                } else {
                    spring(dampingRatio = 0.45f, stiffness = 480f)
                }
            }
            QsTilePressAnimation.TACTILE_CLICK -> {
                spring(dampingRatio = 0.78f, stiffness = 2200f)
            }
            QsTilePressAnimation.NONE -> spring()
        },
        label = "qs_tile_press_progress"
    )

    val phaseAnim = remember { Animatable(0f) }
    LaunchedEffect(tapPulseCount, activeAnim) {
        if (tapPulseCount > 0) {
            val durMs = when (activeAnim) {
                QsTilePressAnimation.WOBBLE -> wobbleDurationMs.toInt().coerceIn(120, 400)
                QsTilePressAnimation.JELLY_SPRING -> jellyDurationMs.toInt().coerceIn(140, 450)
                QsTilePressAnimation.HEARTBEAT -> heartbeatDurationMs.toInt().coerceIn(180, 500)
                QsTilePressAnimation.RUBBER_BAND -> rubberDurationMs.toInt().coerceIn(140, 440)
                else -> 0
            }
            if (durMs > 0) {
                phaseAnim.snapTo(0f)
                phaseAnim.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = durMs,
                        easing = LinearEasing
                    )
                )
            }
        }
    }

    return@composed this.graphicsLayer {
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
            QsTilePressAnimation.WOBBLE -> {
                val p = phaseAnim.value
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
            QsTilePressAnimation.JELLY_SPRING -> {
                val p = phaseAnim.value
                if (p > 0f && p < 1f) {
                    val decay = (1f - p)
                    val osc = sin(p * 4.0 * PI).toFloat() * decay * jellyStrength
                    scaleX = (1f + osc).coerceIn(0.76f, 1.28f)
                    scaleY = (1f - osc).coerceIn(0.76f, 1.28f)
                } else {
                    val pressS = lerp(1f, 0.94f, pressProgress)
                    scaleX = pressS
                    scaleY = pressS
                }
            }
            QsTilePressAnimation.SPIN_NUDGE -> {
                rotationZ = lerp(0f, spinAngle, pressProgress)
                val s = lerp(1f, spinScale, pressProgress).coerceIn(0.78f, 1.12f)
                scaleX = s
                scaleY = s
            }
            QsTilePressAnimation.HEARTBEAT -> {
                val p = phaseAnim.value
                val beat = if (p > 0f && p < 1f) {
                    val wave = abs(sin(p * 2.0 * PI)).toFloat()
                    val envelope = if (p < 0.5f) 1f else 0.72f
                    wave * envelope
                } else {
                    0f
                }
                val s = lerp(1f, heartbeatScale, beat).coerceIn(0.88f, 1.28f)
                scaleX = s
                scaleY = s
            }
            QsTilePressAnimation.SPRING_HOP -> {
                val s = lerp(1f, hopScale, pressProgress).coerceIn(0.85f, 1.24f)
                scaleX = s
                scaleY = s
                translationY = lerp(0f, -hopHeightDp * density, pressProgress)
            }
            QsTilePressAnimation.RUBBER_BAND -> {
                val p = phaseAnim.value
                if (p > 0f && p < 1f) {
                    val amp = (rubberStretch - 1f).coerceAtLeast(0.02f)
                    val wave = sin(p * 3.0 * PI).toFloat() * (1f - p) * amp
                    val sx = (1f + wave).coerceIn(0.74f, 1.35f)
                    scaleX = sx
                    scaleY = (1f / sx).coerceIn(0.74f, 1.35f)
                } else {
                    val s = lerp(1f, 0.95f, pressProgress)
                    scaleX = s
                    scaleY = s
                }
            }
            QsTilePressAnimation.TACTILE_CLICK -> {
                val s = lerp(1f, clickScale, pressProgress).coerceIn(0.82f, 1.05f)
                scaleX = s
                scaleY = s
                translationY = lerp(0f, clickDepthDp * density, pressProgress)
            }
        }
    }
}

/**
 * Applies the user-configured QS Tile Ripple Effect
 * independently from press motion/physics animations.
 */
fun Modifier.qsTileRippleEffect(
    interactionSource: InteractionSource,
    enabled: Boolean = true,
    effectOverride: QsTileRippleEffect? = null,
    rippleShape: Shape? = null,
    rippleColor: Color = Color.White
): Modifier = composed {
    if (!enabled) return@composed this

    val selectedEffect by PanelPreferences.qsTileRippleEffect.collectAsState()
    val activeEffect = effectOverride ?: selectedEffect
    if (activeEffect == QsTileRippleEffect.NONE) return@composed this

    if (activeEffect == QsTileRippleEffect.STANDARD_RIPPLE) {
        return@composed this.indication(
            interactionSource = interactionSource,
            indication = ripple(bounded = true, color = rippleColor)
        )
    }

    val glowIntensity by PanelPreferences.qsTilePressGlowIntensity.collectAsState()
    val glowDurationMs by PanelPreferences.qsTilePressGlowDurationMs.collectAsState()

    var visualPressed by remember { mutableStateOf(false) }
    var tapPulseCount by remember { mutableIntStateOf(0) }

    LaunchedEffect(interactionSource) {
        interactionSource.interactions.collect { interaction ->
            when (interaction) {
                is PressInteraction.Press -> {
                    visualPressed = true
                    tapPulseCount++
                }
                is PressInteraction.Release,
                is PressInteraction.Cancel -> {
                    visualPressed = false
                }
            }
        }
    }

    val glowWave = remember { Animatable(0f) }
    LaunchedEffect(tapPulseCount, activeEffect) {
        if (tapPulseCount > 0) {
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

    return@composed this.drawWithContent {
        drawContent()
        val wave = glowWave.value
        val holdGlow = if (visualPressed) glowIntensity * 0.24f else 0f
        val waveAlpha = if (wave > 0f && wave < 1f) {
            glowIntensity * (1f - wave)
        } else {
            0f
        }
        val effectiveAlpha = maxOf(holdGlow, waveAlpha).coerceIn(0f, 0.95f)
        if (effectiveAlpha > 0.004f && size.width > 0f && size.height > 0f) {
            val drawEffect: () -> Unit = {
                val center = Offset(size.width / 2f, size.height / 2f)
                when (activeEffect) {
                    QsTileRippleEffect.GLOW_PULSE -> {
                        val maxRadius = (maxOf(size.width, size.height) * (0.35f + 0.55f * wave)).coerceAtLeast(1f)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    rippleColor.copy(alpha = effectiveAlpha * 0.72f),
                                    rippleColor.copy(alpha = effectiveAlpha * 0.28f),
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
                                color = rippleColor.copy(alpha = waveAlpha * 0.55f),
                                radius = ringRadius,
                                center = center,
                                style = Stroke(width = 2.dp.toPx())
                            )
                        }
                    }
                    QsTileRippleEffect.SOFT_FLASH -> {
                        drawRect(color = rippleColor.copy(alpha = effectiveAlpha * 0.45f))
                    }
                    QsTileRippleEffect.DOUBLE_RING -> {
                        if (wave in 0.01f..0.98f) {
                            val maxR = maxOf(size.width, size.height) * 0.65f
                            val r1 = (maxR * (0.15f + 0.85f * wave)).coerceAtLeast(1f)
                            drawCircle(
                                color = rippleColor.copy(alpha = (glowIntensity * (1f - wave) * 0.78f).coerceIn(0f, 0.9f)),
                                radius = r1,
                                center = center,
                                style = Stroke(width = 2.5.dp.toPx())
                            )
                            val wave2 = ((wave - 0.18f) / 0.82f).coerceIn(0f, 1f)
                            if (wave2 > 0.01f) {
                                val r2 = (maxR * (0.12f + 0.80f * wave2)).coerceAtLeast(1f)
                                drawCircle(
                                    color = rippleColor.copy(alpha = (glowIntensity * (1f - wave2) * 0.55f).coerceIn(0f, 0.9f)),
                                    radius = r2,
                                    center = center,
                                    style = Stroke(width = 1.75.dp.toPx())
                                )
                            }
                        } else if (visualPressed) {
                            drawCircle(
                                color = rippleColor.copy(alpha = holdGlow * 0.5f),
                                radius = minOf(size.width, size.height) * 0.35f,
                                center = center,
                                style = Stroke(width = 2.dp.toPx())
                            )
                        }
                    }
                    QsTileRippleEffect.BORDER_GLOW -> {
                        val outline = rippleShape?.createOutline(size, layoutDirection, this)
                            ?: androidx.compose.ui.graphics.Outline.Rectangle(
                                androidx.compose.ui.geometry.Rect(0f, 0f, size.width, size.height)
                            )
                        drawOutline(
                            outline = outline,
                            color = rippleColor.copy(alpha = (effectiveAlpha * 0.85f).coerceIn(0f, 0.95f)),
                            style = Stroke(width = 3.5.dp.toPx())
                        )
                        drawRect(color = rippleColor.copy(alpha = effectiveAlpha * 0.14f))
                    }
                    QsTileRippleEffect.SHIMMER_SWEEP -> {
                        if (wave in 0.01f..0.99f) {
                            val sweepX = lerp(-size.width * 0.6f, size.width * 1.6f, wave)
                            val beamWidth = (size.width * 0.45f).coerceAtLeast(16f)
                            drawRect(
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        rippleColor.copy(alpha = (glowIntensity * (1f - wave * 0.45f) * 0.68f).coerceIn(0f, 0.85f)),
                                        Color.Transparent
                                    ),
                                    start = Offset(sweepX - beamWidth, 0f),
                                    end = Offset(sweepX + beamWidth, size.height)
                                )
                            )
                        } else if (visualPressed) {
                            drawRect(color = rippleColor.copy(alpha = holdGlow * 0.35f))
                        }
                    }
                    QsTileRippleEffect.SPARK_BURST -> {
                        if (wave in 0.01f..0.98f) {
                            val rayAlpha = (glowIntensity * (1f - wave) * 0.85f).coerceIn(0f, 0.95f)
                            val maxR = minOf(size.width, size.height) * 0.48f
                            val startR = maxR * (0.15f + 0.45f * wave)
                            val endR = maxR * (0.35f + 0.65f * wave)
                            for (i in 0 until 8) {
                                val angleRad = (i * 45.0) * PI / 180.0
                                val cosA = cos(angleRad).toFloat()
                                val sinA = sin(angleRad).toFloat()
                                val p1 = Offset(center.x + cosA * startR, center.y + sinA * startR)
                                val p2 = Offset(center.x + cosA * endR, center.y + sinA * endR)
                                drawLine(
                                    color = rippleColor.copy(alpha = rayAlpha),
                                    start = p1,
                                    end = p2,
                                    strokeWidth = 2.dp.toPx(),
                                    cap = StrokeCap.Round
                                )
                                drawCircle(
                                    color = rippleColor.copy(alpha = rayAlpha),
                                    radius = 1.6.dp.toPx(),
                                    center = p2
                                )
                            }
                        } else if (visualPressed) {
                            drawCircle(
                                color = rippleColor.copy(alpha = holdGlow * 0.6f),
                                radius = 4.dp.toPx(),
                                center = center
                            )
                        }
                    }
                    QsTileRippleEffect.NONE,
                    QsTileRippleEffect.STANDARD_RIPPLE -> Unit
                }
            }

            if (rippleShape != null) {
                val outline = rippleShape.createOutline(size, layoutDirection, this)
                val clip = androidx.compose.ui.graphics.Path().apply {
                    when (outline) {
                        is androidx.compose.ui.graphics.Outline.Rectangle -> addRect(outline.rect)
                        is androidx.compose.ui.graphics.Outline.Rounded -> addRoundRect(outline.roundRect)
                        is androidx.compose.ui.graphics.Outline.Generic -> addPath(outline.path)
                    }
                }
                clipPath(clip) { drawEffect() }
            } else {
                drawEffect()
            }
        }
    }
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
        val rippleMode = PanelPreferences.qsTileRippleEffect.value
        val hasCustomRipple = rippleMode != QsTileRippleEffect.NONE && rippleMode != QsTileRippleEffect.STANDARD_RIPPLE
        if (animMode == QsTilePressAnimation.NONE && !hasCustomRipple) {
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
                    QsTilePressAnimation.JELLY_SPRING -> {
                        val j = PanelPreferences.qsTilePressJellyStrength.value
                        val dur = PanelPreferences.qsTilePressJellyDurationMs.value.toLong().coerceIn(140L, 450L)
                        ObjectAnimator.ofFloat(v, View.SCALE_X, 1f, 1f + j, 1f - j * 0.7f, 1f + j * 0.35f, 1f).apply {
                            duration = dur
                            start()
                        }
                        ObjectAnimator.ofFloat(v, View.SCALE_Y, 1f, 1f - j, 1f + j * 0.7f, 1f - j * 0.35f, 1f).apply {
                            duration = dur
                            start()
                        }
                    }
                    QsTilePressAnimation.SPIN_NUDGE -> {
                        val s = PanelPreferences.qsTilePressSpinScale.value
                        v.animate()
                            .rotation(PanelPreferences.qsTilePressSpinAngle.value)
                            .scaleX(s)
                            .scaleY(s)
                            .setDuration(75L)
                            .setInterpolator(DecelerateInterpolator())
                            .start()
                    }
                    QsTilePressAnimation.HEARTBEAT -> {
                        val s = PanelPreferences.qsTilePressHeartbeatScale.value
                        val dur = PanelPreferences.qsTilePressHeartbeatDurationMs.value.toLong().coerceIn(180L, 500L)
                        ObjectAnimator.ofFloat(v, View.SCALE_X, 1f, s, 1f, 1f + (s - 1f) * 0.7f, 1f).apply {
                            duration = dur
                            start()
                        }
                        ObjectAnimator.ofFloat(v, View.SCALE_Y, 1f, s, 1f, 1f + (s - 1f) * 0.7f, 1f).apply {
                            duration = dur
                            start()
                        }
                    }
                    QsTilePressAnimation.SPRING_HOP -> {
                        val s = PanelPreferences.qsTilePressHopScale.value
                        v.animate()
                            .translationY(-PanelPreferences.qsTilePressHopHeightDp.value * density)
                            .scaleX(s)
                            .scaleY(s)
                            .setDuration(75L)
                            .setInterpolator(DecelerateInterpolator())
                            .start()
                    }
                    QsTilePressAnimation.RUBBER_BAND -> {
                        val stretch = PanelPreferences.qsTilePressRubberStretch.value
                        val dur = PanelPreferences.qsTilePressRubberDurationMs.value.toLong().coerceIn(140L, 440L)
                        ObjectAnimator.ofFloat(v, View.SCALE_X, 1f, stretch, 1f / stretch * 0.98f, 1f).apply {
                            duration = dur
                            start()
                        }
                        ObjectAnimator.ofFloat(v, View.SCALE_Y, 1f, 1f / stretch, stretch * 0.98f, 1f).apply {
                            duration = dur
                            start()
                        }
                    }
                    QsTilePressAnimation.TACTILE_CLICK -> {
                        val s = PanelPreferences.qsTilePressClickScale.value
                        v.animate()
                            .scaleX(s)
                            .scaleY(s)
                            .translationY(PanelPreferences.qsTilePressClickDepthDp.value * density)
                            .setDuration(50L)
                            .setInterpolator(DecelerateInterpolator())
                            .start()
                    }
                    QsTilePressAnimation.NONE -> Unit
                }
                if (hasCustomRipple) {
                    val dur = (PanelPreferences.qsTilePressGlowDurationMs.value * 0.35f).toLong().coerceIn(55L, 120L)
                    v.animate()
                        .alpha((1f - PanelPreferences.qsTilePressGlowIntensity.value * 0.25f).coerceIn(0.65f, 1f))
                        .setDuration(dur)
                        .start()
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                val releaseDuration = when (animMode) {
                    QsTilePressAnimation.BOUNCE -> PanelPreferences.qsTilePressBounceDurationMs.value.toLong().coerceIn(90L, 320L)
                    QsTilePressAnimation.ELASTIC_SQUEEZE -> 200L
                    QsTilePressAnimation.DEPTH_TILT -> 160L
                    QsTilePressAnimation.WOBBLE -> 150L
                    QsTilePressAnimation.POP_EXPAND -> PanelPreferences.qsTilePressPopDurationMs.value.toLong().coerceIn(90L, 300L)
                    QsTilePressAnimation.JELLY_SPRING -> 180L
                    QsTilePressAnimation.SPIN_NUDGE -> 170L
                    QsTilePressAnimation.HEARTBEAT -> 160L
                    QsTilePressAnimation.SPRING_HOP -> 200L
                    QsTilePressAnimation.RUBBER_BAND -> 180L
                    QsTilePressAnimation.TACTILE_CLICK -> 110L
                    QsTilePressAnimation.NONE -> PanelPreferences.qsTilePressGlowDurationMs.value.toLong().coerceIn(120L, 450L)
                }
                val bounciness = when (animMode) {
                    QsTilePressAnimation.BOUNCE -> PanelPreferences.qsTilePressBounceBounciness.value
                    QsTilePressAnimation.ELASTIC_SQUEEZE -> PanelPreferences.qsTilePressSqueezeBounciness.value
                    QsTilePressAnimation.POP_EXPAND -> PanelPreferences.qsTilePressPopBounciness.value
                    QsTilePressAnimation.SPRING_HOP -> PanelPreferences.qsTilePressHopBounciness.value
                    else -> 0.35f
                }
                val tension = 0.8f + bounciness * 2.6f
                v.animate()
                    .scaleX(1f)
                    .scaleY(1f)
                    .rotation(0f)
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
