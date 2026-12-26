package com.example.ui.theme

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonElevation
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonColors
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.util.lerp
import kotlinx.coroutines.delay

/**
 * Material 3 Expressive Motion tokens and tactile interaction primitives.
 * Provides authentic physics-based spring animations for button shrinking,
 * release bouncing, dynamic corner morphing, and directional screen transitions.
 */
object ExpressiveMotion {
    // M3 Expressive Spatial Springs (used for position, scale, and shape/corner morphing)
    fun <T> spatialFast() = spring<T>(
        dampingRatio = 0.56f,
        stiffness = 750f
    )

    fun <T> spatialDefault() = spring<T>(
        dampingRatio = 0.62f,
        stiffness = 460f
    )

    fun <T> spatialSlow() = spring<T>(
        dampingRatio = 0.76f,
        stiffness = 280f
    )

    // M3 Expressive Press-down & Release Bounce Specs
    fun pressShrinkSpec() = spring<Float>(
        dampingRatio = 0.90f,
        stiffness = 1400f
    )

    fun releaseBounceSpec() = spring<Float>(
        dampingRatio = 0.48f,
        stiffness = 540f
    )

    // M3 Expressive Effects Springs (used for color, alpha, elevation)
    fun <T> effectsFast() = spring<T>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = 950f
    )

    fun <T> effectsDefault() = spring<T>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = 550f
    )

    /**
     * Directional Material 3 Expressive forward/backward screen transition.
     */
    fun screenTransition(isForward: Boolean): ContentTransform {
        val enterOffsetFactor = if (isForward) 0.16f else -0.16f
        val exitOffsetFactor = if (isForward) -0.08f else 0.08f
        return (slideInHorizontally(
            animationSpec = spring(dampingRatio = 0.80f, stiffness = 360f),
            initialOffsetX = { (it * enterOffsetFactor).toInt() }
        ) + scaleIn(
            initialScale = 0.96f,
            animationSpec = spring(dampingRatio = 0.76f, stiffness = 380f)
        ) + fadeIn(
            animationSpec = tween(durationMillis = 220)
        )) togetherWith (slideOutHorizontally(
            animationSpec = spring(dampingRatio = 0.92f, stiffness = 440f),
            targetOffsetX = { (it * exitOffsetFactor).toInt() }
        ) + scaleOut(
            targetScale = 0.97f,
            animationSpec = tween(durationMillis = 170)
        ) + fadeOut(
            animationSpec = tween(durationMillis = 150)
        ))
    }

    /**
     * Gentle horizontal + scale + fade transition for top-level tab switching.
     */
    fun tabTransition(isForward: Boolean): ContentTransform {
        val enterOffsetFactor = if (isForward) 0.09f else -0.09f
        val exitOffsetFactor = if (isForward) -0.06f else 0.06f
        return (slideInHorizontally(
            animationSpec = spring(dampingRatio = 0.84f, stiffness = 380f),
            initialOffsetX = { (it * enterOffsetFactor).toInt() }
        ) + scaleIn(
            initialScale = 0.975f,
            animationSpec = spring(dampingRatio = 0.80f, stiffness = 400f)
        ) + fadeIn(
            animationSpec = tween(durationMillis = 200)
        )) togetherWith (slideOutHorizontally(
            animationSpec = spring(dampingRatio = 0.92f, stiffness = 460f),
            targetOffsetX = { (it * exitOffsetFactor).toInt() }
        ) + scaleOut(
            targetScale = 0.985f,
            animationSpec = tween(durationMillis = 150)
        ) + fadeOut(
            animationSpec = tween(durationMillis = 140)
        ))
    }
}

/**
 * Tracks tactile press progress from [0f..1f] where:
 * - Press compresses quickly to 1f
 * - Even quick taps hold the visual compression for a ~65ms minimum beat so shrink + corner morph
 *   are clearly felt, then release with a bouncy spring back to 0f.
 * Note: `onClick` callbacks are never delayed; only the visual animation completes its pulse.
 */
@Composable
fun rememberExpressivePressProgress(
    interactionSource: InteractionSource
): Float {
    if (LocalIsMaterial2Settings.current) return 0f

    var visualPressed by remember { mutableStateOf(false) }
    var lastPressTimestamp by remember { mutableLongStateOf(0L) }

    LaunchedEffect(interactionSource) {
        interactionSource.interactions.collect { interaction ->
            when (interaction) {
                is PressInteraction.Press -> {
                    lastPressTimestamp = System.currentTimeMillis()
                    visualPressed = true
                }
                is PressInteraction.Release -> {
                    val elapsed = System.currentTimeMillis() - lastPressTimestamp
                    val minTapPulseMs = 65L
                    if (elapsed < minTapPulseMs) {
                        delay(minTapPulseMs - elapsed)
                    }
                    visualPressed = false
                }
                is PressInteraction.Cancel -> {
                    visualPressed = false
                }
            }
        }
    }

    val progress by animateFloatAsState(
        targetValue = if (visualPressed) 1f else 0f,
        animationSpec = if (visualPressed) {
            ExpressiveMotion.pressShrinkSpec()
        } else {
            ExpressiveMotion.releaseBounceSpec()
        },
        label = "expressive_press_progress"
    )
    return progress
}

/**
 * Applies shrinking on press and bouncy spring recovery on release via graphicsLayer scale.
 */
@Composable
fun Modifier.expressivePressScale(
    interactionSource: InteractionSource,
    pressedScale: Float = 0.93f
): Modifier {
    val pressProgress = rememberExpressivePressProgress(interactionSource)
    val scale = lerp(1f, pressedScale, pressProgress).coerceIn(0.82f, 1.08f)
    return this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Animates a uniform corner radius between [restingCorner] and [pressedCorner] with bounce.
 */
@Composable
fun rememberExpressiveButtonShape(
    interactionSource: InteractionSource,
    restingCorner: Dp = 50.dp,
    pressedCorner: Dp = 12.dp
): Shape {
    if (LocalIsMaterial2Settings.current) return RoundedCornerShape(4.dp)
    val pressProgress = rememberExpressivePressProgress(interactionSource)
    val animatedResting by animateDpAsState(
        targetValue = restingCorner,
        animationSpec = ExpressiveMotion.spatialDefault(),
        label = "resting_corner"
    )
    val currentCorner = lerp(animatedResting, pressedCorner, pressProgress).coerceAtLeast(0.dp)
    return RoundedCornerShape(currentCorner)
}

/**
 * Animates all four corners independently (with bouncy spring) and morphs on press.
 */
@Composable
fun animateExpressiveFourCornerShape(
    topStart: Dp,
    topEnd: Dp,
    bottomEnd: Dp,
    bottomStart: Dp,
    pressProgress: Float = 0f,
    pressedCorner: Dp = 12.dp
): Shape {
    if (LocalIsMaterial2Settings.current) return RoundedCornerShape(4.dp)
    val animTopStart by animateDpAsState(
        targetValue = topStart,
        animationSpec = ExpressiveMotion.spatialDefault(),
        label = "corner_ts"
    )
    val animTopEnd by animateDpAsState(
        targetValue = topEnd,
        animationSpec = ExpressiveMotion.spatialDefault(),
        label = "corner_te"
    )
    val animBottomEnd by animateDpAsState(
        targetValue = bottomEnd,
        animationSpec = ExpressiveMotion.spatialDefault(),
        label = "corner_be"
    )
    val animBottomStart by animateDpAsState(
        targetValue = bottomStart,
        animationSpec = ExpressiveMotion.spatialDefault(),
        label = "corner_bs"
    )

    val ts = lerp(animTopStart, pressedCorner, pressProgress).coerceAtLeast(0.dp)
    val te = lerp(animTopEnd, pressedCorner, pressProgress).coerceAtLeast(0.dp)
    val be = lerp(animBottomEnd, pressedCorner, pressProgress).coerceAtLeast(0.dp)
    val bs = lerp(animBottomStart, pressedCorner, pressProgress).coerceAtLeast(0.dp)

    return RoundedCornerShape(
        topStart = ts,
        topEnd = te,
        bottomEnd = be,
        bottomStart = bs
    )
}

@Composable
fun ExpressiveButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    restingCorner: Dp = 50.dp,
    pressedCorner: Dp = 12.dp,
    pressedScale: Float = 0.93f,
    colors: ButtonColors = ButtonDefaults.buttonColors(),
    elevation: ButtonElevation? = ButtonDefaults.buttonElevation(),
    border: BorderStroke? = null,
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    content: @Composable RowScope.() -> Unit
) {
    val isMaterial2 = LocalIsMaterial2Settings.current
    if (isMaterial2) {
        Button(
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
            shape = RoundedCornerShape(4.dp),
            colors = colors,
            elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp, pressedElevation = 6.dp),
            border = border,
            contentPadding = contentPadding,
            interactionSource = interactionSource,
            content = content
        )
        return
    }
    val pressProgress = rememberExpressivePressProgress(interactionSource)
    val scale = if (enabled) lerp(1f, pressedScale, pressProgress).coerceIn(0.84f, 1.07f) else 1f
    val animatedResting by animateDpAsState(
        targetValue = restingCorner,
        animationSpec = ExpressiveMotion.spatialDefault(),
        label = "btn_resting_corner"
    )
    val corner = lerp(animatedResting, pressedCorner, if (enabled) pressProgress else 0f).coerceAtLeast(0.dp)

    Button(
        onClick = onClick,
        modifier = modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
        },
        enabled = enabled,
        shape = RoundedCornerShape(corner),
        colors = colors,
        elevation = elevation,
        border = border,
        contentPadding = contentPadding,
        interactionSource = interactionSource,
        content = content
    )
}

@Composable
fun ExpressiveFilledTonalButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    restingCorner: Dp = 50.dp,
    pressedCorner: Dp = 12.dp,
    pressedScale: Float = 0.93f,
    colors: ButtonColors = ButtonDefaults.filledTonalButtonColors(),
    elevation: ButtonElevation? = ButtonDefaults.filledTonalButtonElevation(),
    border: BorderStroke? = null,
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    content: @Composable RowScope.() -> Unit
) {
    val isMaterial2 = LocalIsMaterial2Settings.current
    if (isMaterial2) {
        FilledTonalButton(
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
            shape = RoundedCornerShape(4.dp),
            colors = colors,
            elevation = elevation,
            border = border ?: BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            contentPadding = contentPadding,
            interactionSource = interactionSource,
            content = content
        )
        return
    }
    val pressProgress = rememberExpressivePressProgress(interactionSource)
    val scale = if (enabled) lerp(1f, pressedScale, pressProgress).coerceIn(0.84f, 1.07f) else 1f
    val animatedResting by animateDpAsState(
        targetValue = restingCorner,
        animationSpec = ExpressiveMotion.spatialDefault(),
        label = "tonal_resting_corner"
    )
    val corner = lerp(animatedResting, pressedCorner, if (enabled) pressProgress else 0f).coerceAtLeast(0.dp)

    FilledTonalButton(
        onClick = onClick,
        modifier = modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
        },
        enabled = enabled,
        shape = RoundedCornerShape(corner),
        colors = colors,
        elevation = elevation,
        border = border,
        contentPadding = contentPadding,
        interactionSource = interactionSource,
        content = content
    )
}

@Composable
fun ExpressiveOutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    restingCorner: Dp = 50.dp,
    pressedCorner: Dp = 12.dp,
    pressedScale: Float = 0.93f,
    colors: ButtonColors = ButtonDefaults.outlinedButtonColors(),
    elevation: ButtonElevation? = null,
    border: BorderStroke? = ButtonDefaults.outlinedButtonBorder(enabled),
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    content: @Composable RowScope.() -> Unit
) {
    val isMaterial2 = LocalIsMaterial2Settings.current
    if (isMaterial2) {
        OutlinedButton(
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
            shape = RoundedCornerShape(4.dp),
            colors = colors,
            elevation = elevation,
            border = border,
            contentPadding = contentPadding,
            interactionSource = interactionSource,
            content = content
        )
        return
    }
    val pressProgress = rememberExpressivePressProgress(interactionSource)
    val scale = if (enabled) lerp(1f, pressedScale, pressProgress).coerceIn(0.84f, 1.07f) else 1f
    val animatedResting by animateDpAsState(
        targetValue = restingCorner,
        animationSpec = ExpressiveMotion.spatialDefault(),
        label = "outlined_resting_corner"
    )
    val corner = lerp(animatedResting, pressedCorner, if (enabled) pressProgress else 0f).coerceAtLeast(0.dp)

    OutlinedButton(
        onClick = onClick,
        modifier = modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
        },
        enabled = enabled,
        shape = RoundedCornerShape(corner),
        colors = colors,
        elevation = elevation,
        border = border,
        contentPadding = contentPadding,
        interactionSource = interactionSource,
        content = content
    )
}

@Composable
fun ExpressiveTextButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    restingCorner: Dp = 50.dp,
    pressedCorner: Dp = 10.dp,
    pressedScale: Float = 0.92f,
    colors: ButtonColors = ButtonDefaults.textButtonColors(),
    elevation: ButtonElevation? = null,
    border: BorderStroke? = null,
    contentPadding: PaddingValues = ButtonDefaults.TextButtonContentPadding,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    content: @Composable RowScope.() -> Unit
) {
    val isMaterial2 = LocalIsMaterial2Settings.current
    if (isMaterial2) {
        TextButton(
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
            shape = RoundedCornerShape(4.dp),
            colors = colors,
            elevation = elevation,
            border = border,
            contentPadding = contentPadding,
            interactionSource = interactionSource,
            content = content
        )
        return
    }
    val pressProgress = rememberExpressivePressProgress(interactionSource)
    val scale = if (enabled) lerp(1f, pressedScale, pressProgress).coerceIn(0.84f, 1.07f) else 1f
    val animatedResting by animateDpAsState(
        targetValue = restingCorner,
        animationSpec = ExpressiveMotion.spatialDefault(),
        label = "textbtn_resting_corner"
    )
    val corner = lerp(animatedResting, pressedCorner, if (enabled) pressProgress else 0f).coerceAtLeast(0.dp)

    TextButton(
        onClick = onClick,
        modifier = modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
        },
        enabled = enabled,
        shape = RoundedCornerShape(corner),
        colors = colors,
        elevation = elevation,
        border = border,
        contentPadding = contentPadding,
        interactionSource = interactionSource,
        content = content
    )
}

@Composable
fun ExpressiveIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    pressedScale: Float = 0.88f,
    colors: IconButtonColors = IconButtonDefaults.iconButtonColors(),
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    content: @Composable () -> Unit
) {
    val pressProgress = rememberExpressivePressProgress(interactionSource)
    val scale = if (enabled) lerp(1f, pressedScale, pressProgress).coerceIn(0.80f, 1.10f) else 1f

    IconButton(
        onClick = onClick,
        modifier = modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
        },
        enabled = enabled,
        colors = colors,
        interactionSource = interactionSource,
        content = content
    )
}

@Composable
fun ExpressiveSurfaceButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    restingCorner: Dp = 50.dp,
    pressedCorner: Dp = 12.dp,
    pressedScale: Float = 0.94f,
    color: Color = MaterialTheme.colorScheme.surface,
    contentColor: Color = contentColorFor(color),
    tonalElevation: Dp = 0.dp,
    shadowElevation: Dp = 0.dp,
    border: BorderStroke? = null,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    content: @Composable () -> Unit
) {
    val isMaterial2 = LocalIsMaterial2Settings.current
    if (isMaterial2) {
        Surface(
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
            shape = RoundedCornerShape(4.dp),
            color = color,
            contentColor = contentColor,
            tonalElevation = 0.dp,
            shadowElevation = if (shadowElevation > 0.dp) shadowElevation else 1.dp,
            border = border ?: BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            interactionSource = interactionSource,
            content = content
        )
        return
    }
    val pressProgress = rememberExpressivePressProgress(interactionSource)
    val scale = if (enabled) lerp(1f, pressedScale, pressProgress).coerceIn(0.84f, 1.07f) else 1f
    val animatedResting by animateDpAsState(
        targetValue = restingCorner,
        animationSpec = ExpressiveMotion.spatialDefault(),
        label = "surf_resting_corner"
    )
    val corner = lerp(animatedResting, pressedCorner, if (enabled) pressProgress else 0f).coerceAtLeast(0.dp)

    Surface(
        onClick = onClick,
        modifier = modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
        },
        enabled = enabled,
        shape = RoundedCornerShape(corner),
        color = color,
        contentColor = contentColor,
        tonalElevation = tonalElevation,
        shadowElevation = shadowElevation,
        border = border,
        interactionSource = interactionSource,
        content = content
    )
}

@Composable
fun ExpressiveSegmentedFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    index: Int,
    count: Int,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: (@Composable () -> Unit)? = null,
    colors: androidx.compose.material3.SelectableChipColors = androidx.compose.material3.FilterChipDefaults.filterChipColors(),
    innerCorner: Dp = SegmentedButtonShapes.InnerCorner,
    outerCorner: Dp = SegmentedButtonShapes.OuterCorner,
    pressedCorner: Dp = 10.dp,
    pressedScale: Float = 0.92f,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() }
) {
    val isMaterial2 = LocalIsMaterial2Settings.current
    if (isMaterial2) {
        val isDark = LocalIsDarkTheme.current
        val m2ChipColors = androidx.compose.material3.FilterChipDefaults.filterChipColors(
            containerColor = MaterialTheme.colorScheme.surface,
            labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
            iconColor = MaterialTheme.colorScheme.onSurfaceVariant,
            selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.22f else 0.12f),
            selectedLabelColor = MaterialTheme.colorScheme.primary,
            selectedLeadingIconColor = MaterialTheme.colorScheme.primary
        )
        androidx.compose.material3.FilterChip(
            selected = selected,
            onClick = onClick,
            label = label,
            modifier = modifier,
            enabled = enabled,
            leadingIcon = leadingIcon,
            shape = RoundedCornerShape(4.dp),
            border = BorderStroke(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
            ),
            colors = m2ChipColors,
            interactionSource = interactionSource
        )
        return
    }
    val pressProgress = rememberExpressivePressProgress(interactionSource)
    val scale = if (enabled) lerp(1f, pressedScale, pressProgress).coerceIn(0.84f, 1.07f) else 1f
    val chipShape = SegmentedButtonShapes.animateShape(
        index = index,
        count = count,
        isSelected = selected,
        pressProgress = if (enabled) pressProgress else 0f,
        innerCorner = innerCorner,
        outerCorner = outerCorner,
        pressedCorner = pressedCorner
    )
    androidx.compose.material3.FilterChip(
        selected = selected,
        onClick = onClick,
        label = label,
        modifier = modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
        },
        enabled = enabled,
        leadingIcon = leadingIcon,
        shape = chipShape,
        border = null,
        colors = colors,
        interactionSource = interactionSource
    )
}

@Composable
fun <T> ExpressiveSegmentedFilterChip(
    item: T,
    items: List<T>,
    selectedItem: T?,
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: (@Composable () -> Unit)? = null,
    colors: androidx.compose.material3.SelectableChipColors = androidx.compose.material3.FilterChipDefaults.filterChipColors(),
    innerCorner: Dp = SegmentedButtonShapes.InnerCorner,
    outerCorner: Dp = SegmentedButtonShapes.OuterCorner,
    pressedCorner: Dp = 10.dp,
    pressedScale: Float = 0.92f,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() }
) {
    val index = items.indexOf(item).coerceAtLeast(0)
    val isSelected = (item == selectedItem)
    ExpressiveSegmentedFilterChip(
        selected = isSelected,
        onClick = onClick,
        index = index,
        count = items.size,
        label = label,
        modifier = modifier,
        enabled = enabled,
        leadingIcon = leadingIcon,
        colors = colors,
        innerCorner = innerCorner,
        outerCorner = outerCorner,
        pressedCorner = pressedCorner,
        pressedScale = pressedScale,
        interactionSource = interactionSource
    )
}

@Composable
fun ExpressiveFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: (@Composable () -> Unit)? = null,
    colors: androidx.compose.material3.SelectableChipColors = androidx.compose.material3.FilterChipDefaults.filterChipColors(),
    restingCorner: Dp = 50.dp,
    pressedCorner: Dp = 10.dp,
    pressedScale: Float = 0.92f,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() }
) {
    val isMaterial2 = LocalIsMaterial2Settings.current
    if (isMaterial2) {
        val isDark = LocalIsDarkTheme.current
        val m2ChipColors = androidx.compose.material3.FilterChipDefaults.filterChipColors(
            containerColor = MaterialTheme.colorScheme.surface,
            labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
            iconColor = MaterialTheme.colorScheme.onSurfaceVariant,
            selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.22f else 0.12f),
            selectedLabelColor = MaterialTheme.colorScheme.primary,
            selectedLeadingIconColor = MaterialTheme.colorScheme.primary
        )
        androidx.compose.material3.FilterChip(
            selected = selected,
            onClick = onClick,
            label = label,
            modifier = modifier,
            enabled = enabled,
            leadingIcon = leadingIcon,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
            ),
            colors = m2ChipColors,
            interactionSource = interactionSource
        )
        return
    }
    val pressProgress = rememberExpressivePressProgress(interactionSource)
    val scale = if (enabled) lerp(1f, pressedScale, pressProgress).coerceIn(0.84f, 1.07f) else 1f
    val corner = lerp(restingCorner, pressedCorner, if (enabled) pressProgress else 0f).coerceAtLeast(0.dp)
    androidx.compose.material3.FilterChip(
        selected = selected,
        onClick = onClick,
        label = label,
        modifier = modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
        },
        enabled = enabled,
        leadingIcon = leadingIcon,
        shape = RoundedCornerShape(corner),
        border = null,
        colors = colors,
        interactionSource = interactionSource
    )
}
