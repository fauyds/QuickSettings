package com.example.ui.theme

import androidx.annotation.IntRange
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.DividerDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SliderColors
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.material3.HorizontalDivider as Material3HorizontalDivider
import androidx.compose.material3.Slider as Material3Slider
import androidx.compose.material3.Switch as Material3Switch

/**
 * Drop-in Switch for Settings screens.
 * - When [LocalIsMaterial2Settings] is false (Material 3 Expressive), delegates directly to M3 Switch.
 * - When [LocalIsMaterial2Settings] is true, renders an authentic Material Design 2 switch:
 *   a slim 36x14dp pill rail (50% accent when checked, 30% onSurface when unchecked)
 *   with a 20dp circular overhanging elevated thumb.
 */
@Composable
fun Switch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    thumbContent: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
    colors: SwitchColors = SwitchDefaults.colors(),
    interactionSource: MutableInteractionSource? = null
) {
    if (!LocalIsMaterial2Settings.current) {
        Material3Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = modifier,
            thumbContent = thumbContent,
            enabled = enabled,
            colors = colors,
            interactionSource = interactionSource
        )
        return
    }

    val isDark = LocalIsDarkTheme.current
    val resolvedInteractionSource = interactionSource ?: remember { MutableInteractionSource() }
    val primaryColor = MaterialTheme.colorScheme.primary

    val targetTrackColor = when {
        !enabled && checked -> primaryColor.copy(alpha = 0.20f)
        !enabled -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
        checked -> primaryColor.copy(alpha = 0.50f)
        isDark -> Color(0xFFFFFFFF).copy(alpha = 0.30f)
        else -> Color(0xFF000000).copy(alpha = 0.32f)
    }
    val targetThumbColor = when {
        !enabled && checked -> primaryColor.copy(alpha = 0.45f)
        !enabled -> if (isDark) Color(0xFF616161) else Color(0xFFBDBDBD)
        checked -> primaryColor
        isDark -> Color(0xFFBDBDBD)
        else -> Color(0xFFFAFAFA)
    }

    val trackColor by animateColorAsState(
        targetValue = targetTrackColor,
        animationSpec = tween(durationMillis = 150),
        label = "m2_switch_track"
    )
    val thumbColor by animateColorAsState(
        targetValue = targetThumbColor,
        animationSpec = tween(durationMillis = 150),
        label = "m2_switch_thumb"
    )
    val thumbOffsetX by animateDpAsState(
        targetValue = if (checked) 16.dp else 0.dp,
        animationSpec = tween(durationMillis = 150),
        label = "m2_switch_offset"
    )

    val interactiveModifier = if (onCheckedChange != null) {
        Modifier.toggleable(
            value = checked,
            enabled = enabled,
            role = Role.Switch,
            interactionSource = resolvedInteractionSource,
            indication = null,
            onValueChange = onCheckedChange
        )
    } else {
        Modifier.semantics {
            role = Role.Switch
            toggleableState = ToggleableState(checked)
        }
    }

    val thumbRipple = ripple(
        bounded = false,
        radius = 20.dp,
        color = if (checked) primaryColor else MaterialTheme.colorScheme.onSurface
    )

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .then(interactiveModifier),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier.size(width = 36.dp, height = 20.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            // Classic slim Material 2 track rail (36 x 14 dp)
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(width = 36.dp, height = 14.dp)
                    .clip(CircleShape)
                    .background(trackColor)
            )

            // Classic overhanging circular Material 2 thumb (20 x 20 dp)
            Box(
                modifier = Modifier
                    .offset(x = thumbOffsetX)
                    .size(20.dp)
                    .shadow(
                        elevation = if (enabled) 2.dp else 0.dp,
                        shape = CircleShape,
                        clip = false
                    )
                    .clip(CircleShape)
                    .background(thumbColor)
                    .then(
                        if (!checked && !isDark && enabled) {
                            Modifier.border(0.5.dp, Color(0x26000000), CircleShape)
                        } else {
                            Modifier
                        }
                    )
                    .then(
                        if (onCheckedChange != null) {
                            Modifier.indication(
                                interactionSource = resolvedInteractionSource,
                                indication = thumbRipple
                            )
                        } else {
                            Modifier
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                thumbContent?.invoke()
            }
        }
    }
}

/**
 * Drop-in Slider for Settings screens.
 * - When [LocalIsMaterial2Settings] is false (Material 3 Expressive), delegates directly to M3 Slider.
 * - When [LocalIsMaterial2Settings] is true, renders an authentic Material Design 2 slider:
 *   a 4dp solid active track, 2dp 24%-alpha inactive track, optional discrete tick dots,
 *   and a classic 16dp circular elevated thumb with a translucent press/drag halo.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Slider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    @IntRange(from = 0) steps: Int = 0,
    onValueChangeFinished: (() -> Unit)? = null,
    colors: SliderColors = SliderDefaults.colors(),
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() }
) {
    if (!LocalIsMaterial2Settings.current) {
        Material3Slider(
            value = value,
            onValueChange = onValueChange,
            modifier = modifier,
            enabled = enabled,
            valueRange = valueRange,
            steps = steps,
            onValueChangeFinished = onValueChangeFinished,
            colors = colors,
            interactionSource = interactionSource
        )
        return
    }

    val primaryColor = MaterialTheme.colorScheme.primary
    val activeTrackColor = if (colors.activeTrackColor != Color.Unspecified) {
        colors.activeTrackColor
    } else {
        primaryColor
    }
    val thumbColor = if (colors.thumbColor != Color.Unspecified) {
        colors.thumbColor
    } else {
        activeTrackColor
    }
    val disabledColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
    val disabledTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
    val tickActiveColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.54f)

    val isPressed by interactionSource.collectIsPressedAsState()
    val isDragged by interactionSource.collectIsDraggedAsState()
    val isInteracting = isPressed || isDragged

    val haloAlpha by animateFloatAsState(
        targetValue = if (isInteracting && enabled) 0.18f else 0f,
        animationSpec = tween(durationMillis = 120),
        label = "m2_slider_halo"
    )
    val thumbSize by animateDpAsState(
        targetValue = if (isInteracting && enabled) 18.dp else 16.dp,
        animationSpec = tween(durationMillis = 120),
        label = "m2_slider_thumb_size"
    )

    Material3Slider(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        enabled = enabled,
        valueRange = valueRange,
        steps = steps,
        onValueChangeFinished = onValueChangeFinished,
        colors = colors,
        interactionSource = interactionSource,
        thumb = {
            val resolvedThumbColor = if (enabled) thumbColor else disabledColor
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .drawBehind {
                        if (haloAlpha > 0f) {
                            drawCircle(
                                color = resolvedThumbColor.copy(alpha = haloAlpha),
                                radius = 16.dp.toPx(),
                                center = center
                            )
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(thumbSize)
                        .shadow(
                            elevation = if (enabled) 2.dp else 0.dp,
                            shape = CircleShape,
                            clip = false
                        )
                        .clip(CircleShape)
                        .background(resolvedThumbColor)
                )
            }
        },
        track = { sliderState ->
            val range = sliderState.valueRange.endInclusive - sliderState.valueRange.start
            val fraction = if (range > 0f) {
                ((sliderState.value - sliderState.valueRange.start) / range).coerceIn(0f, 1f)
            } else {
                0f
            }
            val resolvedActive = if (enabled) activeTrackColor else disabledColor
            val resolvedInactive = if (enabled) activeTrackColor.copy(alpha = 0.24f) else disabledTrackColor

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(16.dp)
            ) {
                val centerY = size.height / 2f
                val activeEndX = size.width * fraction

                // Classic Material 2 thin inactive rail (2dp)
                drawLine(
                    color = resolvedInactive,
                    start = Offset(0f, centerY),
                    end = Offset(size.width, centerY),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )

                // Classic Material 2 thicker active rail (4dp)
                if (activeEndX > 0f) {
                    drawLine(
                        color = resolvedActive,
                        start = Offset(0f, centerY),
                        end = Offset(activeEndX, centerY),
                        strokeWidth = 4.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                // Classic Material 2 discrete tick marks
                if (sliderState.steps > 0) {
                    val tickCount = sliderState.steps + 2
                    val tickRadius = 1.dp.toPx()
                    for (i in 0 until tickCount) {
                        val tickFraction = i.toFloat() / (tickCount - 1).toFloat()
                        val tickX = size.width * tickFraction
                        drawCircle(
                            color = if (tickFraction <= fraction) {
                                tickActiveColor
                            } else {
                                resolvedActive.copy(alpha = 0.54f)
                            },
                            radius = tickRadius,
                            center = Offset(tickX, centerY)
                        )
                    }
                }
            }
        }
    )
}

/**
 * Container color for chooser tiles and segmented toggle options.
 * In Material 2 mode, uses classic M2 outlined toggle styling: a soft primary tint (12% light / 22% dark)
 * when selected and clean surface when unselected.
 */
@Composable
fun settingsChooserContainerColor(
    isSelected: Boolean,
    material3Selected: Color = ExpressiveTheme.colors.selectorSelected,
    material3Unselected: Color = ExpressiveTheme.colors.nestedElementSurface
): Color {
    if (!LocalIsMaterial2Settings.current) {
        return if (isSelected) material3Selected else material3Unselected
    }
    val isDark = LocalIsDarkTheme.current
    return if (isSelected) {
        MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.22f else 0.12f)
    } else {
        MaterialTheme.colorScheme.surface
    }
}

/**
 * Primary text/icon color for chooser tiles and segmented options.
 */
@Composable
fun settingsChooserContentColor(
    isSelected: Boolean,
    material3Selected: Color = MaterialTheme.colorScheme.onPrimary,
    material3Unselected: Color = MaterialTheme.colorScheme.onSurfaceVariant
): Color {
    if (!LocalIsMaterial2Settings.current) {
        return if (isSelected) material3Selected else material3Unselected
    }
    return if (isSelected) {
        MaterialTheme.colorScheme.primary
    } else {
        material3Unselected
    }
}

/**
 * Title text color inside style chooser grid tiles (keeps crisp contrast on M2 tinted selection surfaces).
 */
@Composable
fun settingsChooserTitleColor(
    isSelected: Boolean,
    material3Selected: Color = MaterialTheme.colorScheme.onPrimary,
    material3Unselected: Color = MaterialTheme.colorScheme.onSurface
): Color {
    if (!LocalIsMaterial2Settings.current) {
        return if (isSelected) material3Selected else material3Unselected
    }
    return if (isSelected) {
        MaterialTheme.colorScheme.primary
    } else {
        material3Unselected
    }
}

/**
 * Subtitle text color inside style chooser grid tiles.
 */
@Composable
fun settingsChooserSubtitleColor(
    isSelected: Boolean,
    material3Selected: Color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
    material3Unselected: Color = MaterialTheme.colorScheme.onSurfaceVariant
): Color {
    if (!LocalIsMaterial2Settings.current) {
        return if (isSelected) material3Selected else material3Unselected
    }
    return if (isSelected) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
    } else {
        material3Unselected
    }
}

/**
 * Hairline Material 2 border for chooser tiles and segmented selectors.
 * Returns null in Material 3 Expressive mode.
 */
@Composable
fun settingsChooserBorder(isSelected: Boolean): BorderStroke? {
    if (!LocalIsMaterial2Settings.current) return null
    return BorderStroke(
        width = if (isSelected) 1.5.dp else 1.dp,
        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
    )
}

/**
 * Container color for pager category / page tab bars inside choosers.
 * In Material 2 mode, tabs sit cleanly on a flat transparent bar with an active bottom indicator.
 */
@Composable
fun settingsChooserTabContainerColor(
    isTabActive: Boolean,
    material3Selected: Color = ExpressiveTheme.colors.selectorSelected,
    material3Unselected: Color = ExpressiveTheme.colors.nestedElementSurface
): Color {
    if (!LocalIsMaterial2Settings.current) {
        return if (isTabActive) material3Selected else material3Unselected
    }
    return Color.Transparent
}

/**
 * Label/icon color for pager category / page tab bars inside choosers.
 */
@Composable
fun settingsChooserTabContentColor(
    isTabActive: Boolean,
    material3Selected: Color = MaterialTheme.colorScheme.onPrimary,
    material3Unselected: Color = MaterialTheme.colorScheme.onSurfaceVariant
): Color {
    if (!LocalIsMaterial2Settings.current) {
        return if (isTabActive) material3Selected else material3Unselected
    }
    return if (isTabActive) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
}

/**
 * Classic Material Design 2 tab indicator: a subtle full-width baseline divider
 * with a crisp 2dp primary bar along the bottom edge of the active tab.
 * No-op in Material 3 Expressive mode.
 */
@Composable
fun Modifier.material2TabIndicator(isSelected: Boolean): Modifier {
    if (!LocalIsMaterial2Settings.current) return this
    val primaryColor = MaterialTheme.colorScheme.primary
    val baselineColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
    return this.drawBehind {
        val baselineHeight = 1.dp.toPx()
        drawLine(
            color = baselineColor,
            start = Offset(0f, size.height - baselineHeight / 2f),
            end = Offset(size.width, size.height - baselineHeight / 2f),
            strokeWidth = baselineHeight
        )
        if (isSelected) {
            val indicatorHeight = 2.5.dp.toPx()
            drawLine(
                color = primaryColor,
                start = Offset(0f, size.height - indicatorHeight / 2f),
                end = Offset(size.width, size.height - indicatorHeight / 2f),
                strokeWidth = indicatorHeight
            )
        }
    }
}

/**
 * Drop-in HorizontalDivider for separating options inside settings screens.
 * - When [LocalIsMaterial2Settings] is true, renders nothing so Material 2 options flow without separator lines.
 * - When [LocalIsMaterial2Settings] is false (Material 3 Expressive), delegates directly to Material 3 HorizontalDivider.
 */
@Composable
fun HorizontalDivider(
    modifier: Modifier = Modifier,
    thickness: Dp = DividerDefaults.Thickness,
    color: Color = DividerDefaults.color
) {
    if (LocalIsMaterial2Settings.current) return
    Material3HorizontalDivider(
        modifier = modifier,
        thickness = thickness,
        color = color
    )
}
