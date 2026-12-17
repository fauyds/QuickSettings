package com.example.ui.overlay

import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.BatterySaver
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.PanelPreferences
import com.example.model.BatteryComplicationGaugeStyle
import com.example.model.ComplicationAction
import com.example.model.LargeTileCustomStyle
import com.example.model.LargeTileStylePreset
import com.example.model.QsTileModel
import com.example.model.ResolvedComplicationElementsConfig
import com.example.model.resolveBatteryComplicationGaugeStyle
import com.example.ui.shape.insideShapeBorder
import com.example.ui.shape.panelTopRim
import com.example.ui.shape.panelTopRimBackground
import com.example.ui.theme.LocalIsDarkTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private data class Android16BatteryPalette(
    // Outer tile background container
    val containerBg: Color,
    val containerBrush: Brush?,
    val containerOutlineColor: Color?,
    val containerOutlineBrush: Brush?,
    val containerOutlineWidth: Dp,
    val topRimEnabled: Boolean,
    val rimBaseColor: Color,
    // Monet battery icon itself
    val batteryFillColor: Color,
    val batteryFillBrush: Brush?,
    val batteryShellBg: Color,
    val batteryShellBorder: Color,
    val batteryNubColor: Color,
    val onFillColor: Color,
    val onShellColor: Color,
    val onContainerTitle: Color,
    val onContainerSubtitle: Color
)

@Composable
private fun rememberAndroid16BatteryPalette(
    batteryPct: Int,
    isCharging: Boolean,
    isBatterySaver: Boolean,
    largeTileStyle: LargeTileCustomStyle?,
    accentColor: Color,
    inactiveTrackColor: Color,
    isDark: Boolean
): Android16BatteryPalette {
    val scheme = MaterialTheme.colorScheme
    val tileOutlineEnabled by PanelPreferences.tileOutlineEnabled.collectAsState()
    val tileOutlineThicknessDp by PanelPreferences.tileOutlineThicknessDp.collectAsState()
    val showQsTileGradient by PanelPreferences.showQsTileGradient.collectAsState()
    val enableTileTopRim by PanelPreferences.enableTileTopRim.collectAsState()

    val preset = largeTileStyle?.preset ?: LargeTileStylePreset.DEFAULT
    val isEffectiveOutline = tileOutlineEnabled || preset == LargeTileStylePreset.OUTLINE
    val useAnyGradient = showQsTileGradient || preset == LargeTileStylePreset.GRADIENT
    val effectiveTopRim = (largeTileStyle?.topRimOverride ?: enableTileTopRim) && !isEffectiveOutline

    // Pure Monet Material 3 dynamic palette for the battery itself
    val monetBaseFill = remember(batteryPct, isCharging, isBatterySaver, largeTileStyle, scheme) {
        when {
            largeTileStyle?.customAccentArgb != null -> Color(largeTileStyle.customAccentArgb)
            preset == LargeTileStylePreset.SECONDARY -> scheme.secondary
            preset == LargeTileStylePreset.TERTIARY -> scheme.tertiary
            batteryPct <= 15 && !isCharging -> scheme.error
            isBatterySaver -> scheme.tertiary
            else -> scheme.primary
        }
    }

    val monetShellBase = remember(batteryPct, isCharging, isBatterySaver, largeTileStyle, scheme, isDark) {
        when {
            largeTileStyle?.customAccentArgb != null ->
                Color(largeTileStyle.customAccentArgb).copy(alpha = if (isDark) 0.28f else 0.20f)
            preset == LargeTileStylePreset.SECONDARY -> scheme.secondaryContainer
            preset == LargeTileStylePreset.TERTIARY -> scheme.tertiaryContainer
            batteryPct <= 15 && !isCharging -> scheme.errorContainer
            isBatterySaver -> scheme.tertiaryContainer
            else -> scheme.primaryContainer
        }
    }

    val monetOnShell = remember(batteryPct, isCharging, isBatterySaver, largeTileStyle, scheme) {
        when {
            largeTileStyle?.customAccentArgb != null -> scheme.onSurface
            preset == LargeTileStylePreset.SECONDARY -> scheme.onSecondaryContainer
            preset == LargeTileStylePreset.TERTIARY -> scheme.onTertiaryContainer
            batteryPct <= 15 && !isCharging -> scheme.onErrorContainer
            isBatterySaver -> scheme.onTertiaryContainer
            else -> scheme.onPrimaryContainer
        }
    }

    val monetOnFill = remember(monetBaseFill, batteryPct, isCharging, isBatterySaver, largeTileStyle, scheme) {
        when {
            largeTileStyle?.customAccentArgb != null ->
                com.example.ui.theme.resolveOnTileAccentColor(
                    accentColor = monetBaseFill,
                    darkForeground = Color(0xFF101318)
                )
            preset == LargeTileStylePreset.SECONDARY -> scheme.onSecondary
            preset == LargeTileStylePreset.TERTIARY -> scheme.onTertiary
            batteryPct <= 15 && !isCharging -> scheme.onError
            isBatterySaver -> scheme.onTertiary
            else -> scheme.onPrimary
        }
    }

    val animatedFill by animateColorAsState(
        targetValue = monetBaseFill,
        animationSpec = tween(260),
        label = "android16BatteryFill"
    )
    val animatedShell by animateColorAsState(
        targetValue = monetShellBase,
        animationSpec = tween(260),
        label = "android16BatteryShell"
    )

    val isSolidGradient = !isEffectiveOutline && useAnyGradient
    val batteryFillBrush = if (!isSolidGradient && useAnyGradient) {
        Brush.linearGradient(colors = listOf(animatedFill, scheme.tertiary))
    } else null

    val batteryShellBorder = animatedFill.copy(alpha = if (isDark) 0.34f else 0.28f)
    val batteryNubColor = if (batteryPct >= 98) {
        animatedFill
    } else {
        animatedFill.copy(alpha = if (isDark) 0.62f else 0.52f)
    }

    // Outer tile background (matches Media 4x1/2x2/4x2 and QS complication tile containers)
    val containerAccent = largeTileStyle?.customAccentArgb?.let { Color(it) } ?: when (preset) {
        LargeTileStylePreset.SECONDARY -> scheme.secondary
        LargeTileStylePreset.TERTIARY -> scheme.tertiary
        else -> accentColor
    }
    val containerBg = when {
        isEffectiveOutline -> Color.Transparent
        isSolidGradient -> Color.Transparent
        preset == LargeTileStylePreset.TONAL -> containerAccent.copy(alpha = if (isDark) 0.22f else 0.14f)
        preset == LargeTileStylePreset.GLASS -> containerAccent.copy(alpha = 0.16f)
        preset == LargeTileStylePreset.CONTRAST -> if (isDark) Color(0xFF18181B) else Color(0xFFF4F4F5)
        else -> inactiveTrackColor
    }
    val containerBrush = if (isSolidGradient) {
        Brush.linearGradient(listOf(containerAccent, scheme.tertiary))
    } else null
    val containerOutlineBrush = if (isEffectiveOutline && useAnyGradient) {
        Brush.linearGradient(listOf(containerAccent, scheme.tertiary))
    } else null
    val containerOutlineColor = if (containerOutlineBrush != null) {
        null
    } else if (isEffectiveOutline) {
        containerAccent.copy(alpha = 0.85f)
    } else {
        when (preset) {
            LargeTileStylePreset.GLASS -> (if (isDark) Color.White else Color.Black).copy(alpha = 0.24f)
            LargeTileStylePreset.TONAL -> containerAccent.copy(alpha = 0.28f)
            else -> null
        }
    }
    val containerOutlineWidth = when {
        tileOutlineEnabled -> tileOutlineThicknessDp.coerceIn(0.5f, 6.0f).dp
        preset == LargeTileStylePreset.OUTLINE -> 1.5.dp
        else -> 1.dp
    }
    val rimBaseColor = when {
        isEffectiveOutline -> Color.Transparent
        isSolidGradient -> containerAccent
        else -> containerBg
    }

    val avgGradLuminance = (containerAccent.luminance() + scheme.tertiary.luminance()) * 0.5f
    val onGradientFg = if (avgGradLuminance > 0.33f) Color(0xFF101318) else Color.White
    val onGradientFillContent = if (onGradientFg == Color.White) {
        if (!com.example.ui.theme.isLightTileAccentColor(containerAccent)) containerAccent else Color(0xFF101318)
    } else {
        Color.White
    }
    val onContainerTitle = if (isSolidGradient) onGradientFg else scheme.onSurface
    val onContainerSubtitle = if (isSolidGradient) onGradientFg.copy(alpha = 0.78f) else scheme.onSurfaceVariant

    return Android16BatteryPalette(
        containerBg = containerBg,
        containerBrush = containerBrush,
        containerOutlineColor = containerOutlineColor,
        containerOutlineBrush = containerOutlineBrush,
        containerOutlineWidth = containerOutlineWidth,
        topRimEnabled = effectiveTopRim,
        rimBaseColor = rimBaseColor,
        batteryFillColor = if (isSolidGradient) onGradientFg else animatedFill,
        batteryFillBrush = batteryFillBrush,
        batteryShellBg = if (isSolidGradient) onGradientFg.copy(alpha = 0.22f) else animatedShell,
        batteryShellBorder = if (isSolidGradient) onGradientFg.copy(alpha = 0.52f) else batteryShellBorder,
        batteryNubColor = if (isSolidGradient) {
            onGradientFg.copy(alpha = if (batteryPct >= 98) 1f else 0.68f)
        } else {
            batteryNubColor
        },
        onFillColor = if (isSolidGradient) onGradientFillContent else monetOnFill,
        onShellColor = if (isSolidGradient) onGradientFg else monetOnShell,
        onContainerTitle = onContainerTitle,
        onContainerSubtitle = onContainerSubtitle
    )
}

/**
 * Material 3 Expressive Battery Complication Tile supporting 5 selectable gauge layouts
 * for both 2x1 (horizontal) and 1x2 (vertical) footprints, plus full Inside-tab customization.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Android16BatteryComplicationTile(
    batteryPct: Int,
    isCharging: Boolean,
    isBatterySaver: Boolean,
    isVertical: Boolean,
    cornerDp: Float,
    accentColor: Color,
    inactiveTrackColor: Color,
    isInteractive: Boolean,
    largeTileStyle: LargeTileCustomStyle? = null,
    batteryCornerDp: Float = PanelPreferences.DEFAULT_BATTERY_COMPLICATION_CORNER_DP,
    onClick: () -> Unit = {},
    onLongClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val isDark = LocalIsDarkTheme.current
    val clampedPct = batteryPct.coerceIn(0, 100)
    val animatedFraction by animateFloatAsState(
        targetValue = clampedPct / 100f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "android16BatteryLevel"
    )

    val gaugeStyle = remember(largeTileStyle) {
        resolveBatteryComplicationGaugeStyle(largeTileStyle, null)
    }
    val compElements = remember(largeTileStyle) {
        resolveComplicationElementsConfig(largeTileStyle, null)
    }

    val palette = rememberAndroid16BatteryPalette(
        batteryPct = clampedPct,
        isCharging = isCharging,
        isBatterySaver = isBatterySaver,
        largeTileStyle = largeTileStyle,
        accentColor = accentColor,
        inactiveTrackColor = inactiveTrackColor,
        isDark = isDark
    )

    val outerCorner = cornerDp.coerceIn(0f, com.example.data.PanelPreferences.MAX_TILE_CORNER_DP)
    val outerShape = RoundedCornerShape(outerCorner.dp)
    val clampedBatteryCorner = batteryCornerDp.coerceIn(0f, 20f)
    val batteryBodyShape = RoundedCornerShape(clampedBatteryCorner.dp)
    val nubOuterCorner = (clampedBatteryCorner * 0.35f).coerceIn(0.5f, 4f).dp
    val nubInnerCorner = (clampedBatteryCorner * 0.18f).coerceIn(0.5f, 2f).dp
    val interactionSource = remember { MutableInteractionSource() }

    val clickModifier = if (isInteractive) {
        Modifier.combinedClickable(
            interactionSource = interactionSource,
            indication = null,
            onClick = {
                runCatching { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
                onClick()
            },
            onLongClick = {
                runCatching { view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS) }
                onLongClick()
            }
        )
    } else Modifier

    val semanticsDesc = buildString {
        append("Battery $clampedPct%")
        if (isCharging) append(", charging")
        else if (isBatterySaver) append(", battery saver on")
    }
    val statusText = when {
        isCharging -> "Charging"
        isBatterySaver -> "Saver"
        clampedPct <= 15 -> "Low"
        else -> "Battery"
    }
    val batteryIcon: ImageVector = when {
        isCharging -> Icons.Default.Bolt
        isBatterySaver -> Icons.Default.BatterySaver
        else -> Icons.Default.BatteryFull
    }

    // Outer tile background container
    BoxWithConstraints(
        modifier = modifier
            .semantics { contentDescription = semanticsDesc }
            .panelTopRim(enabled = palette.topRimEnabled, shape = outerShape, baseColor = palette.rimBaseColor)
            .let { m ->
                when {
                    palette.containerOutlineBrush != null ->
                        m.insideShapeBorder(palette.containerOutlineWidth, palette.containerOutlineBrush, outerShape)
                    palette.containerOutlineColor != null ->
                        m.insideShapeBorder(palette.containerOutlineWidth, palette.containerOutlineColor, outerShape)
                    else -> m
                }
            }
            .clip(outerShape)
            .let { m ->
                if (palette.containerBrush != null) m.background(palette.containerBrush)
                else m.background(palette.containerBg)
            }
            .panelTopRimBackground(enabled = palette.topRimEnabled, baseColor = palette.rimBaseColor)
            .then(clickModifier)
            .testTag(if (isVertical) "battery_1x2_complication_tile" else "battery_2x1_complication_tile"),
        contentAlignment = Alignment.Center
    ) {
        val boxMaxWidth = maxWidth
        val boxMaxHeight = maxHeight
        Box(
            modifier = Modifier
                .fillMaxSize()
                .testTag("battery_gauge_layout_${gaugeStyle.id}"),
            contentAlignment = Alignment.Center
        ) {
            when (gaugeStyle) {
                BatteryComplicationGaugeStyle.ANDROID_16_PILL -> {
                    Android16PillGaugeContent(
                        batteryPct = clampedPct,
                        animatedFraction = animatedFraction,
                        isCharging = isCharging,
                        isBatterySaver = isBatterySaver,
                        isVertical = isVertical,
                        maxWidth = boxMaxWidth,
                        maxHeight = boxMaxHeight,
                        palette = palette,
                        batteryBodyShape = batteryBodyShape,
                        nubOuterCorner = nubOuterCorner,
                        nubInnerCorner = nubInnerCorner,
                        compElements = compElements
                    )
                }
                BatteryComplicationGaugeStyle.RING_GAUGE -> {
                    BatteryRingGaugeContent(
                        batteryPct = clampedPct,
                        animatedFraction = animatedFraction,
                        statusText = statusText,
                        icon = batteryIcon,
                        isVertical = isVertical,
                        maxWidth = boxMaxWidth,
                        maxHeight = boxMaxHeight,
                        palette = palette,
                        compElements = compElements
                    )
                }
                BatteryComplicationGaugeStyle.SEGMENTED_BAR -> {
                    BatterySegmentedGaugeContent(
                        batteryPct = clampedPct,
                        animatedFraction = animatedFraction,
                        statusText = statusText,
                        icon = batteryIcon,
                        isVertical = isVertical,
                        maxWidth = boxMaxWidth,
                        maxHeight = boxMaxHeight,
                        palette = palette,
                        compElements = compElements
                    )
                }
                BatteryComplicationGaugeStyle.LEVEL_CAPSULE -> {
                    BatteryFluidFillGaugeContent(
                        batteryPct = clampedPct,
                        animatedFraction = animatedFraction,
                        statusText = statusText,
                        icon = batteryIcon,
                        isVertical = isVertical,
                        palette = palette,
                        compElements = compElements
                    )
                }
                BatteryComplicationGaugeStyle.SPEEDOMETER_DIAL -> {
                    BatterySpeedometerDialGaugeContent(
                        batteryPct = clampedPct,
                        animatedFraction = animatedFraction,
                        statusText = statusText,
                        icon = batteryIcon,
                        isVertical = isVertical,
                        maxWidth = boxMaxWidth,
                        maxHeight = boxMaxHeight,
                        palette = palette,
                        compElements = compElements
                    )
                }
            }
        }
    }
}

@Composable
private fun Android16PillGaugeContent(
    batteryPct: Int,
    animatedFraction: Float,
    isCharging: Boolean,
    isBatterySaver: Boolean,
    isVertical: Boolean,
    maxWidth: Dp,
    maxHeight: Dp,
    palette: Android16BatteryPalette,
    batteryBodyShape: RoundedCornerShape,
    nubOuterCorner: Dp,
    nubInnerCorner: Dp,
    compElements: ResolvedComplicationElementsConfig
) {
    val s = compElements.innerScale
    if (!isVertical) {
        val innerBatteryHeight = (maxHeight * 0.48f * s).coerceIn(18.dp, maxHeight * 0.72f)
        val horizontalInset = (maxWidth * 0.085f).coerceIn(8.dp, 16.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = horizontalInset)
                .height(innerBatteryHeight),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            val nubBlock: @Composable () -> Unit = {
                if (compElements.showSecondaryMeta) {
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .height((innerBatteryHeight * 0.44f).coerceIn(9.dp, 14.dp))
                            .clip(
                                RoundedCornerShape(
                                    topStart = if (compElements.flipArrangement) nubOuterCorner else nubInnerCorner,
                                    bottomStart = if (compElements.flipArrangement) nubOuterCorner else nubInnerCorner,
                                    topEnd = if (compElements.flipArrangement) nubInnerCorner else nubOuterCorner,
                                    bottomEnd = if (compElements.flipArrangement) nubInnerCorner else nubOuterCorner
                                )
                            )
                            .background(palette.batteryNubColor)
                    )
                }
            }
            val bodyBlock: @Composable (Modifier) -> Unit = { mod ->
                Box(
                    modifier = mod
                        .fillMaxHeight()
                        .clip(batteryBodyShape)
                        .background(palette.batteryShellBg)
                        .insideShapeBorder(1.dp, palette.batteryShellBorder, batteryBodyShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (compElements.showIndicator) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val fillW = (size.width * animatedFraction).coerceIn(0f, size.width)
                            if (fillW > 0.5f) {
                                val startX = if (compElements.flipArrangement) size.width - fillW else 0f
                                val brush = palette.batteryFillBrush
                                if (brush != null) {
                                    drawRect(
                                        brush = brush,
                                        topLeft = Offset(startX, 0f),
                                        size = Size(fillW, size.height)
                                    )
                                } else {
                                    drawRect(
                                        color = palette.batteryFillColor,
                                        topLeft = Offset(startX, 0f),
                                        size = Size(fillW, size.height)
                                    )
                                }
                            }
                        }
                    }

                    if (compElements.showValue || compElements.showIcon) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .drawWithContent {
                                    if (!compElements.showIndicator) {
                                        drawContent()
                                    } else {
                                        val fillW = (size.width * animatedFraction).coerceIn(0f, size.width)
                                        val leftClip = if (compElements.flipArrangement) 0f else fillW
                                        val rightClip = if (compElements.flipArrangement) size.width - fillW else size.width
                                        clipRect(left = leftClip, top = 0f, right = rightClip, bottom = size.height) {
                                            this@drawWithContent.drawContent()
                                        }
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            HorizontalBatteryBadgeContent(
                                batteryPct = batteryPct,
                                isCharging = isCharging,
                                isBatterySaver = isBatterySaver,
                                contentColor = palette.onShellColor,
                                showIcon = compElements.showIcon,
                                showValue = compElements.showValue,
                                scale = s
                            )
                        }

                        if (compElements.showIndicator) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .drawWithContent {
                                        val fillW = (size.width * animatedFraction).coerceIn(0f, size.width)
                                        val leftClip = if (compElements.flipArrangement) size.width - fillW else 0f
                                        val rightClip = if (compElements.flipArrangement) size.width else fillW
                                        clipRect(left = leftClip, top = 0f, right = rightClip, bottom = size.height) {
                                            this@drawWithContent.drawContent()
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                HorizontalBatteryBadgeContent(
                                    batteryPct = batteryPct,
                                    isCharging = isCharging,
                                    isBatterySaver = isBatterySaver,
                                    contentColor = palette.onFillColor,
                                    showIcon = compElements.showIcon,
                                    showValue = compElements.showValue,
                                    scale = s
                                )
                            }
                        }
                    }
                }
            }
            if (compElements.flipArrangement) {
                nubBlock()
                bodyBlock(Modifier.weight(1f))
            } else {
                bodyBlock(Modifier.weight(1f))
                nubBlock()
            }
        }
    } else {
        val innerBatteryWidth = (maxWidth * 0.58f * s).coerceIn(24.dp, maxWidth * 0.82f)
        val innerBatteryHeight = (maxHeight * 0.64f * s).coerceIn(54.dp, maxHeight * 0.86f)
        Column(
            modifier = Modifier
                .width(innerBatteryWidth)
                .height(innerBatteryHeight),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            val nubBlock: @Composable () -> Unit = {
                if (compElements.showSecondaryMeta) {
                    Box(
                        modifier = Modifier
                            .width((innerBatteryWidth * 0.46f).coerceIn(12.dp, 18.dp))
                            .height(4.dp)
                            .clip(
                                RoundedCornerShape(
                                    topStart = if (compElements.flipArrangement) nubInnerCorner else nubOuterCorner,
                                    topEnd = if (compElements.flipArrangement) nubInnerCorner else nubOuterCorner,
                                    bottomStart = if (compElements.flipArrangement) nubOuterCorner else nubInnerCorner,
                                    bottomEnd = if (compElements.flipArrangement) nubOuterCorner else nubInnerCorner
                                )
                            )
                            .background(palette.batteryNubColor)
                    )
                }
            }
            val bodyBlock: @Composable (Modifier) -> Unit = { mod ->
                Box(
                    modifier = mod
                        .fillMaxWidth()
                        .clip(batteryBodyShape)
                        .background(palette.batteryShellBg)
                        .insideShapeBorder(1.dp, palette.batteryShellBorder, batteryBodyShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (compElements.showIndicator) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val fillH = (size.height * animatedFraction).coerceIn(0f, size.height)
                            val topY = if (compElements.flipArrangement) 0f else (size.height - fillH).coerceIn(0f, size.height)
                            if (fillH > 0.5f) {
                                val brush = palette.batteryFillBrush
                                if (brush != null) {
                                    drawRect(
                                        brush = brush,
                                        topLeft = Offset(0f, topY),
                                        size = Size(size.width, fillH)
                                    )
                                } else {
                                    drawRect(
                                        color = palette.batteryFillColor,
                                        topLeft = Offset(0f, topY),
                                        size = Size(size.width, fillH)
                                    )
                                }
                            }
                        }
                    }

                    if (compElements.showValue || compElements.showIcon) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .drawWithContent {
                                    if (!compElements.showIndicator) {
                                        drawContent()
                                    } else {
                                        val fillH = (size.height * animatedFraction).coerceIn(0f, size.height)
                                        val topClip = if (compElements.flipArrangement) fillH else 0f
                                        val bottomClip = if (compElements.flipArrangement) size.height else size.height - fillH
                                        clipRect(left = 0f, top = topClip, right = size.width, bottom = bottomClip) {
                                            this@drawWithContent.drawContent()
                                        }
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            VerticalBatteryBadgeContent(
                                batteryPct = batteryPct,
                                isCharging = isCharging,
                                isBatterySaver = isBatterySaver,
                                contentColor = palette.onShellColor,
                                showIcon = compElements.showIcon,
                                showValue = compElements.showValue,
                                scale = s
                            )
                        }

                        if (compElements.showIndicator) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .drawWithContent {
                                        val fillH = (size.height * animatedFraction).coerceIn(0f, size.height)
                                        val topClip = if (compElements.flipArrangement) 0f else size.height - fillH
                                        val bottomClip = if (compElements.flipArrangement) fillH else size.height
                                        clipRect(left = 0f, top = topClip, right = size.width, bottom = bottomClip) {
                                            this@drawWithContent.drawContent()
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                VerticalBatteryBadgeContent(
                                    batteryPct = batteryPct,
                                    isCharging = isCharging,
                                    isBatterySaver = isBatterySaver,
                                    contentColor = palette.onFillColor,
                                    showIcon = compElements.showIcon,
                                    showValue = compElements.showValue,
                                    scale = s
                                )
                            }
                        }
                    }
                }
            }
            if (compElements.flipArrangement) {
                bodyBlock(Modifier.weight(1f))
                nubBlock()
            } else {
                nubBlock()
                bodyBlock(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun BatteryRingGaugeContent(
    batteryPct: Int,
    animatedFraction: Float,
    statusText: String,
    icon: ImageVector,
    isVertical: Boolean,
    maxWidth: Dp,
    maxHeight: Dp,
    palette: Android16BatteryPalette,
    compElements: ResolvedComplicationElementsConfig
) {
    val s = compElements.innerScale
    val strokeDp = compElements.indicatorThickness.ringStrokeDp
    val ringSize = if (isVertical) {
        (maxWidth * 0.68f * s).coerceIn(34.dp, (maxWidth - 10.dp).coerceAtLeast(34.dp))
    } else {
        (maxHeight * 0.68f * s).coerceIn(30.dp, (maxHeight - 10.dp).coerceAtLeast(30.dp))
    }

    val ringBlock: @Composable () -> Unit = {
        Box(
            modifier = Modifier.size(ringSize),
            contentAlignment = Alignment.Center
        ) {
            if (compElements.showIndicator) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokePx = strokeDp.toPx().coerceAtMost(size.minDimension * 0.22f)
                    val inset = strokePx / 2f
                    val arcSize = Size(size.width - strokePx, size.height - strokePx)
                    drawArc(
                        color = palette.batteryShellBg,
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                    val sweep = (360f * animatedFraction).coerceIn(0f, 360f)
                    if (sweep > 0.5f) {
                        val brush = palette.batteryFillBrush
                        if (brush != null) {
                            drawArc(
                                brush = brush,
                                startAngle = -90f,
                                sweepAngle = sweep,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = arcSize,
                                style = Stroke(width = strokePx, cap = StrokeCap.Round)
                            )
                        } else {
                            drawArc(
                                color = palette.batteryFillColor,
                                startAngle = -90f,
                                sweepAngle = sweep,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = arcSize,
                                style = Stroke(width = strokePx, cap = StrokeCap.Round)
                            )
                        }
                    }
                }
            }
            if (compElements.showIcon) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = palette.batteryFillColor,
                    modifier = Modifier.size((ringSize * 0.42f).coerceIn(13.dp, 22.dp))
                )
            }
        }
    }

    val textBlock: @Composable (Alignment.Horizontal) -> Unit = { align ->
        Column(
            horizontalAlignment = align,
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            if (compElements.showValue) {
                Text(
                    text = "$batteryPct%",
                    style = tabularTextStyle(((if (isVertical) 14.5f else 15.5f) * s).coerceIn(11f, 22f), FontWeight.ExtraBold),
                    color = palette.onContainerTitle,
                    maxLines = 1
                )
            }
            if (compElements.showTitle || compElements.showSecondaryMeta) {
                Text(
                    text = statusText,
                    fontSize = (9.5f * s).coerceIn(8f, 13.5f).sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.onContainerSubtitle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                )
            }
        }
    }

    if (!isVertical) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)
        ) {
            if (compElements.flipArrangement) {
                textBlock(Alignment.End)
                ringBlock()
            } else {
                ringBlock()
                textBlock(Alignment.Start)
            }
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly
        ) {
            if (compElements.flipArrangement) {
                textBlock(Alignment.CenterHorizontally)
                ringBlock()
            } else {
                ringBlock()
                textBlock(Alignment.CenterHorizontally)
            }
        }
    }
}

@Composable
private fun BatterySegmentedGaugeContent(
    batteryPct: Int,
    animatedFraction: Float,
    statusText: String,
    icon: ImageVector,
    isVertical: Boolean,
    maxWidth: Dp,
    maxHeight: Dp,
    palette: Android16BatteryPalette,
    compElements: ResolvedComplicationElementsConfig
) {
    val s = compElements.innerScale
    val segmentCount = 8

    if (!isVertical) {
        val headerBlock: @Composable () -> Unit = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (compElements.showIcon) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = palette.batteryFillColor,
                            modifier = Modifier.size((14f * s).coerceIn(11f, 20f).dp)
                        )
                    }
                    if (compElements.showTitle) {
                        Text(
                            text = statusText,
                            fontSize = (10.5f * s).coerceIn(8.5f, 14f).sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.onContainerSubtitle,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                        )
                    }
                }
                if (compElements.showValue) {
                    Text(
                        text = "$batteryPct%",
                        style = tabularTextStyle((13f * s).coerceIn(10f, 19f), FontWeight.ExtraBold),
                        color = palette.onContainerTitle,
                        maxLines = 1
                    )
                }
            }
        }

        val barsBlock: @Composable () -> Unit = {
            if (compElements.showIndicator) {
                val barHeight = (compElements.indicatorThickness.barHeightDp * 2.1f).coerceIn(10.dp, 20.dp)
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(barHeight)
                ) {
                    val gapPx = 3.5.dp.toPx()
                    val segW = ((size.width - gapPx * (segmentCount - 1)) / segmentCount).coerceAtLeast(2f)
                    val radius = (segW * 0.35f).coerceAtMost(size.height * 0.4f)
                    val filledFloat = animatedFraction * segmentCount
                    for (i in 0 until segmentCount) {
                        val x = i * (segW + gapPx)
                        drawRoundRect(
                            color = palette.batteryShellBg,
                            topLeft = Offset(x, 0f),
                            size = Size(segW, size.height),
                            cornerRadius = CornerRadius(radius, radius)
                        )
                        val segFill = (filledFloat - i).coerceIn(0f, 1f)
                        if (segFill > 0.05f) {
                            drawRoundRect(
                                color = palette.batteryFillColor.copy(alpha = 0.35f + 0.65f * segFill),
                                topLeft = Offset(x, 0f),
                                size = Size(segW, size.height),
                                cornerRadius = CornerRadius(radius, radius)
                            )
                        }
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically)
        ) {
            if (compElements.flipArrangement) {
                barsBlock()
                headerBlock()
            } else {
                headerBlock()
                barsBlock()
            }
        }
    } else {
        val headerBlock: @Composable () -> Unit = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                if (compElements.showIcon) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = palette.batteryFillColor,
                        modifier = Modifier.size((15f * s).coerceIn(12f, 20f).dp)
                    )
                }
                if (compElements.showValue) {
                    Text(
                        text = "$batteryPct%",
                        style = tabularTextStyle((13f * s).coerceIn(10f, 18f), FontWeight.ExtraBold),
                        color = palette.onContainerTitle,
                        maxLines = 1
                    )
                }
            }
        }

        val barsBlock: @Composable (Modifier) -> Unit = { mod ->
            if (compElements.showIndicator) {
                Canvas(
                    modifier = mod
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp)
                ) {
                    val gapPx = 3.dp.toPx()
                    val segH = ((size.height - gapPx * (segmentCount - 1)) / segmentCount).coerceAtLeast(2f)
                    val radius = (segH * 0.45f).coerceAtMost(size.width * 0.28f)
                    val filledFloat = animatedFraction * segmentCount
                    for (i in 0 until segmentCount) {
                        val bottomIndex = segmentCount - 1 - i
                        val y = bottomIndex * (segH + gapPx)
                        drawRoundRect(
                            color = palette.batteryShellBg,
                            topLeft = Offset(0f, y),
                            size = Size(size.width, segH),
                            cornerRadius = CornerRadius(radius, radius)
                        )
                        val segFill = (filledFloat - i).coerceIn(0f, 1f)
                        if (segFill > 0.05f) {
                            drawRoundRect(
                                color = palette.batteryFillColor.copy(alpha = 0.35f + 0.65f * segFill),
                                topLeft = Offset(0f, y),
                                size = Size(size.width, segH),
                                cornerRadius = CornerRadius(radius, radius)
                            )
                        }
                    }
                }
            } else {
                Spacer(modifier = mod)
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp, vertical = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (compElements.flipArrangement) {
                barsBlock(Modifier.weight(1f))
                headerBlock()
            } else {
                headerBlock()
                barsBlock(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun BatteryFluidFillGaugeContent(
    batteryPct: Int,
    animatedFraction: Float,
    statusText: String,
    icon: ImageVector,
    isVertical: Boolean,
    palette: Android16BatteryPalette,
    compElements: ResolvedComplicationElementsConfig
) {
    val s = compElements.innerScale
    Box(modifier = Modifier.fillMaxSize()) {
        if (compElements.showIndicator) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val edgePx = compElements.indicatorThickness.barHeightDp.toPx().coerceIn(2.5.dp.toPx(), 5.dp.toPx())
                if (!isVertical) {
                    val fillW = (size.width * animatedFraction).coerceIn(0f, size.width)
                    if (fillW > 0.5f) {
                        val startX = if (compElements.flipArrangement) size.width - fillW else 0f
                        drawRect(
                            color = palette.batteryFillColor.copy(alpha = 0.24f),
                            topLeft = Offset(startX, 0f),
                            size = Size(fillW, size.height)
                        )
                        val edgeX = if (compElements.flipArrangement) startX else (fillW - edgePx).coerceAtLeast(0f)
                        drawRect(
                            color = palette.batteryFillColor,
                            topLeft = Offset(edgeX, 0f),
                            size = Size(edgePx, size.height)
                        )
                    }
                } else {
                    val fillH = (size.height * animatedFraction).coerceIn(0f, size.height)
                    if (fillH > 0.5f) {
                        val topY = if (compElements.flipArrangement) 0f else (size.height - fillH).coerceIn(0f, size.height)
                        drawRect(
                            color = palette.batteryFillColor.copy(alpha = 0.24f),
                            topLeft = Offset(0f, topY),
                            size = Size(size.width, fillH)
                        )
                        val edgeY = if (compElements.flipArrangement) (fillH - edgePx).coerceAtLeast(0f) else topY
                        drawRect(
                            color = palette.batteryFillColor,
                            topLeft = Offset(0f, edgeY),
                            size = Size(size.width, edgePx)
                        )
                    }
                }
            }
        }

        if (!isVertical) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val leftPart: @Composable () -> Unit = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (compElements.showIcon) {
                            Box(
                                modifier = Modifier
                                    .size((30f * s).coerceIn(22f, 38f).dp)
                                    .let { m -> if (compElements.showSecondaryMeta) m.clip(CircleShape).background(palette.batteryFillColor) else m },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = if (compElements.showSecondaryMeta) palette.onFillColor else palette.batteryFillColor,
                                    modifier = Modifier.size((16f * s).coerceIn(13f, 22f).dp)
                                )
                            }
                        }
                        if (compElements.showTitle) {
                            Text(
                                text = statusText,
                                fontSize = (12f * s).coerceIn(9.5f, 16f).sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.onContainerTitle,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                            )
                        }
                    }
                }
                val rightPart: @Composable () -> Unit = {
                    if (compElements.showValue) {
                        Text(
                            text = "$batteryPct%",
                            style = tabularTextStyle((17f * s).coerceIn(12f, 24f), FontWeight.ExtraBold),
                            color = palette.onContainerTitle,
                            maxLines = 1
                        )
                    }
                }
                if (compElements.flipArrangement) {
                    rightPart()
                    leftPart()
                } else {
                    leftPart()
                    rightPart()
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 6.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                val iconPart: @Composable () -> Unit = {
                    if (compElements.showIcon) {
                        Box(
                            modifier = Modifier
                                .size((30f * s).coerceIn(22f, 38f).dp)
                                .let { m -> if (compElements.showSecondaryMeta) m.clip(CircleShape).background(palette.batteryFillColor) else m },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (compElements.showSecondaryMeta) palette.onFillColor else palette.batteryFillColor,
                                modifier = Modifier.size((16f * s).coerceIn(13f, 22f).dp)
                            )
                        }
                    }
                }
                val valuePart: @Composable () -> Unit = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        if (compElements.showValue) {
                            Text(
                                text = "$batteryPct%",
                                style = tabularTextStyle((15.5f * s).coerceIn(11f, 22f), FontWeight.ExtraBold),
                                color = palette.onContainerTitle,
                                maxLines = 1
                            )
                        }
                        if (compElements.showTitle) {
                            Text(
                                text = statusText,
                                fontSize = (9.5f * s).coerceIn(8f, 13f).sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.onContainerSubtitle,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                            )
                        }
                    }
                }
                if (compElements.flipArrangement) {
                    valuePart()
                    iconPart()
                } else {
                    iconPart()
                    valuePart()
                }
            }
        }
    }
}

@Composable
private fun BatterySpeedometerDialGaugeContent(
    batteryPct: Int,
    animatedFraction: Float,
    statusText: String,
    icon: ImageVector,
    isVertical: Boolean,
    maxWidth: Dp,
    maxHeight: Dp,
    palette: Android16BatteryPalette,
    compElements: ResolvedComplicationElementsConfig
) {
    val s = compElements.innerScale
    val strokeDp = compElements.indicatorThickness.ringStrokeDp
    val dialSize = if (isVertical) {
        (maxWidth * 0.76f * s).coerceIn(38.dp, (maxWidth - 8.dp).coerceAtLeast(38.dp))
    } else {
        (maxHeight * 0.76f * s).coerceIn(34.dp, (maxHeight - 8.dp).coerceAtLeast(34.dp))
    }

    val dialBlock: @Composable () -> Unit = {
        Box(
            modifier = Modifier.size(dialSize),
            contentAlignment = Alignment.Center
        ) {
            if (compElements.showIndicator) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokePx = strokeDp.toPx().coerceAtMost(size.minDimension * 0.2f)
                    val tickPad = 3.dp.toPx()
                    val inset = strokePx / 2f + tickPad
                    val arcSize = Size(
                        (size.width - inset * 2f).coerceAtLeast(4f),
                        (size.height - inset * 2f).coerceAtLeast(4f)
                    )
                    val startAngle = 150f
                    val totalSweep = 240f
                    // Calibrated outer ticks
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val outerR = size.minDimension / 2f - 1.dp.toPx()
                    val innerR = outerR - 2.5.dp.toPx()
                    val tickCount = 9
                    for (t in 0 until tickCount) {
                        val frac = t.toFloat() / (tickCount - 1)
                        val deg = startAngle + totalSweep * frac
                        val rad = deg * (PI / 180.0)
                        val p1 = Offset(
                            center.x + (cos(rad) * innerR).toFloat(),
                            center.y + (sin(rad) * innerR).toFloat()
                        )
                        val p2 = Offset(
                            center.x + (cos(rad) * outerR).toFloat(),
                            center.y + (sin(rad) * outerR).toFloat()
                        )
                        val isLit = frac <= animatedFraction + 0.02f
                        drawLine(
                            color = if (isLit) palette.batteryFillColor else palette.batteryShellBorder,
                            start = p1,
                            end = p2,
                            strokeWidth = 1.5.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                    // Track arc
                    drawArc(
                        color = palette.batteryShellBg,
                        startAngle = startAngle,
                        sweepAngle = totalSweep,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                    // Active sweep arc
                    val sweep = (totalSweep * animatedFraction).coerceIn(0f, totalSweep)
                    if (sweep > 0.5f) {
                        val brush = palette.batteryFillBrush
                        if (brush != null) {
                            drawArc(
                                brush = brush,
                                startAngle = startAngle,
                                sweepAngle = sweep,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = arcSize,
                                style = Stroke(width = strokePx, cap = StrokeCap.Round)
                            )
                        } else {
                            drawArc(
                                color = palette.batteryFillColor,
                                startAngle = startAngle,
                                sweepAngle = sweep,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = arcSize,
                                style = Stroke(width = strokePx, cap = StrokeCap.Round)
                            )
                        }
                    }
                }
            }
            if (compElements.showIcon) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = palette.batteryFillColor,
                    modifier = Modifier.size((dialSize * 0.34f).coerceIn(12.dp, 20.dp))
                )
            }
        }
    }

    val readoutBlock: @Composable (Alignment.Horizontal) -> Unit = { align ->
        Column(
            horizontalAlignment = align,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            if (compElements.showValue) {
                Text(
                    text = "$batteryPct%",
                    style = tabularTextStyle(((if (isVertical) 15f else 16f) * s).coerceIn(11f, 22f), FontWeight.ExtraBold),
                    color = palette.onContainerTitle,
                    maxLines = 1
                )
            }
            if (compElements.showTitle || compElements.showSecondaryMeta) {
                Box(
                    modifier = Modifier
                        .let { m ->
                            if (compElements.showSecondaryMeta) {
                                m.clip(RoundedCornerShape(percent = 50))
                                    .background(palette.batteryShellBg)
                                    .padding(horizontal = 6.dp, vertical = 1.5.dp)
                            } else m
                        }
                ) {
                    Text(
                        text = statusText,
                        fontSize = (9f * s).coerceIn(7.5f, 13f).sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.onShellColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                    )
                }
            }
        }
    }

    if (!isVertical) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)
        ) {
            if (compElements.flipArrangement) {
                readoutBlock(Alignment.End)
                dialBlock()
            } else {
                dialBlock()
                readoutBlock(Alignment.Start)
            }
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp, vertical = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly
        ) {
            if (compElements.flipArrangement) {
                readoutBlock(Alignment.CenterHorizontally)
                dialBlock()
            } else {
                dialBlock()
                readoutBlock(Alignment.CenterHorizontally)
            }
        }
    }
}

@Composable
private fun HorizontalBatteryBadgeContent(
    batteryPct: Int,
    isCharging: Boolean,
    isBatterySaver: Boolean,
    contentColor: Color,
    showIcon: Boolean = true,
    showValue: Boolean = true,
    scale: Float = 1f
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        if (showIcon) {
            if (isCharging) {
                Icon(
                    imageVector = Icons.Default.Bolt,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size((13.5f * scale).coerceIn(10f, 18f).dp)
                )
            } else if (isBatterySaver) {
                Icon(
                    imageVector = Icons.Default.BatterySaver,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size((12.5f * scale).coerceIn(10f, 18f).dp)
                )
            }
        }
        if (showValue) {
            Text(
                text = "$batteryPct%",
                fontSize = (12.5f * scale).coerceIn(9.5f, 18f).sp,
                fontWeight = FontWeight.ExtraBold,
                color = contentColor,
                maxLines = 1,
                style = TextStyle(
                    fontFeatureSettings = "tnum",
                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                )
            )
        }
    }
}

@Composable
private fun VerticalBatteryBadgeContent(
    batteryPct: Int,
    isCharging: Boolean,
    isBatterySaver: Boolean,
    contentColor: Color,
    showIcon: Boolean = true,
    showValue: Boolean = true,
    scale: Float = 1f
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(1.5.dp)
    ) {
        if (showIcon) {
            if (isCharging) {
                Icon(
                    imageVector = Icons.Default.Bolt,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size((13.5f * scale).coerceIn(10f, 18f).dp)
                )
            } else if (isBatterySaver) {
                Icon(
                    imageVector = Icons.Default.BatterySaver,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size((12.5f * scale).coerceIn(10f, 18f).dp)
                )
            }
        }
        if (showValue) {
            Text(
                text = "$batteryPct",
                fontSize = ((if (batteryPct >= 100) 11f else 12.5f) * scale).coerceIn(9f, 17f).sp,
                fontWeight = FontWeight.ExtraBold,
                color = contentColor,
                maxLines = 1,
                style = TextStyle(
                    fontFeatureSettings = "tnum",
                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                )
            )
            Text(
                text = "%",
                fontSize = (8.5f * scale).coerceIn(7f, 12f).sp,
                fontWeight = FontWeight.Bold,
                color = contentColor.copy(alpha = 0.85f),
                maxLines = 1,
                style = TextStyle(
                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                )
            )
        }
    }
}

/**
 * Resolves live battery percentage, charging, and battery saver state from [QsTileModel] with a
 * live system sticky-broadcast fallback when rendered in edit/preview contexts.
 */
@Composable
fun rememberBatteryComplicationSnapshot(tile: QsTileModel): Triple<Int, Boolean, Boolean> {
    val context = LocalContext.current
    val systemFallback = remember(context) {
        runCatching {
            val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
            val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
            val pct = if (level >= 0 && scale > 0) {
                ((level * 100f) / scale.toFloat()).roundToInt().coerceIn(0, 100)
            } else {
                val bm = context.getSystemService(BatteryManager::class.java)
                val cap = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: -1
                if (cap in 0..100) cap else 82
            }
            val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL
            pct to charging
        }.getOrDefault(82 to false)
    }

    val spec = tile.complicationSpec
    val pct = when {
        spec != null -> (spec.progress * 100f).roundToInt().coerceIn(0, 100)
        else -> {
            val parsed = tile.subtitle.filter { it.isDigit() }.toIntOrNull()
            parsed?.coerceIn(0, 100) ?: systemFallback.first
        }
    }
    val isCharging = tile.subtitle.equals("Charging", ignoreCase = true) ||
        spec?.icon == Icons.Default.BatteryChargingFull ||
        (spec == null && systemFallback.second)
    val isBatterySaver = tile.subtitle.equals("Saver On", ignoreCase = true) ||
        spec?.icon == Icons.Default.BatterySaver ||
        (spec?.tapAction as? ComplicationAction.Toggle)?.isActive == true

    return Triple(pct, isCharging, isBatterySaver)
}

/**
 * Grid-cell wrapper for the 2x1 / 1x2 Battery Complication widget,
 * aligned identically with all other tiles and showing the outside tile label when enabled.
 */
@Composable
fun BatteryComplicationCell(
    tile: QsTileModel,
    isVertical: Boolean,
    cornerDp: Float,
    accentColor: Color,
    inactiveTrackColor: Color,
    isInteractive: Boolean,
    largeTileStyle: LargeTileCustomStyle? = null,
    tileWidth: Dp,
    tileHeight: Dp,
    shapeWidth: Dp,
    shapeHeight: Dp,
    onClick: () -> Unit = {},
    onLongClick: () -> Unit = {},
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
    val allowInsideStyle = experimentalAdvancedEditMode || isQqsSurface || isLandscapeQs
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
    val qsBatteryInnerCornerDp by PanelPreferences.batteryComplicationCornerDp.collectAsState()
    val batteryInnerCornerDp = if (isLandscapeQs) {
        qsLandscapeLayout.batteryComplicationCornerDp
    } else {
        qsBatteryInnerCornerDp
    }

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
    val effectiveLabel = tile.label.ifBlank { "Battery" }

    val (batteryPct, isCharging, isBatterySaver) = rememberBatteryComplicationSnapshot(tile)
    val effectiveSubtitle = when {
        isCharging -> "Charging"
        isBatterySaver -> "Saver On"
        else -> "$batteryPct%"
    }
    val showOutsideSubtitle = !forceHideOutsideLabels && !useQqsStyling && !effectiveHideLabels && !effectiveHideSubtitles && !effectiveSubtitlesInside && effectiveSubtitle.isNotBlank()
    val showAnyOutsideText = showOutsideLabel || showOutsideSubtitle
    val subtitleMaxLines = if (tileWidth < 115.dp && tileHeight > tileWidth * 1.25f) 2 else 1

    val labelReserveDp = computeComplicationOutsideLabelReserveDp(
        labelFontSizeSp = qsTileLabelFontSize,
        subtitleFontSizeSp = qsTileSubtitleFontSize,
        showOutsideLabel = showOutsideLabel,
        showOutsideSubtitle = showOutsideSubtitle,
        fontScale = fontScale,
        subtitleMaxLines = subtitleMaxLines,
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

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .width(tileWidth)
            .height(tileHeight)
            .wrapContentHeight(Alignment.CenterVertically)
    ) {
        Android16BatteryComplicationTile(
            batteryPct = batteryPct,
            isCharging = isCharging,
            isBatterySaver = isBatterySaver,
            isVertical = isVertical,
            cornerDp = cornerDp,
            accentColor = accentColor,
            inactiveTrackColor = inactiveTrackColor,
            isInteractive = isInteractive,
            largeTileStyle = largeTileStyle,
            batteryCornerDp = batteryInnerCornerDp,
            onClick = onClick,
            onLongClick = onLongClick,
            modifier = Modifier.size(
                width = resolvedShapeWidth,
                height = resolvedShapeHeight
            )
        )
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
                    text = effectiveSubtitle,
                    fontSize = qsTileSubtitleFontSize.sp,
                    lineHeight = (qsTileSubtitleFontSize * 1.16f).sp,
                    color = tileSubtitleColor,
                    textAlign = TextAlign.Center,
                    maxLines = subtitleMaxLines,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .padding(horizontal = 2.dp)
                        .offset(y = subtitleOffset),
                    style = TextStyle(
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    )
                )
            }
        }
    }
}
