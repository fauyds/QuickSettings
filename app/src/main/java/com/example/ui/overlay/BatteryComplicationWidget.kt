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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.luminance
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
import com.example.model.ComplicationAction
import com.example.model.LargeTileCustomStyle
import com.example.model.LargeTileStylePreset
import com.example.model.QsTileModel
import com.example.ui.shape.insideShapeBorder
import com.example.ui.shape.panelTopRim
import com.example.ui.shape.panelTopRimBackground
import com.example.ui.theme.LocalIsDarkTheme
import kotlin.math.roundToInt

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
    val onShellColor: Color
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
        onShellColor = if (isSolidGradient) onGradientFg else monetOnShell
    )
}

/**
 * Android 16 Material 3 Expressive Battery Complication Tile:
 * - Outer rounded tile background matching other QS complication widgets
 * - Inner Monet-themed Android 16 battery icon:
 *   - Horizontal (`2x1`): Pill battery body + detached right terminal nub, left-to-right animated fill,
 *     and dual-contrast clipped percentage + charging/saver icon.
 *   - Vertical (`1x2`): Detached top terminal cap + upright pill battery body, bottom-to-top animated fill,
 *     and dual-contrast clipped percentage + charging/saver icon.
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
        if (!isVertical) {
            // 2x1 HORIZONTAL MONET ANDROID 16 BATTERY (sleek, lower profile centered inside tile background)
            val innerBatteryHeight = (maxHeight * 0.48f).coerceIn(20.dp, 28.dp)
            val horizontalInset = (maxWidth * 0.085f).coerceIn(10.dp, 16.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = horizontalInset)
                    .height(innerBatteryHeight),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                // Monet pill battery body
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(batteryBodyShape)
                        .background(palette.batteryShellBg)
                        .insideShapeBorder(1.dp, palette.batteryShellBorder, batteryBodyShape),
                    contentAlignment = Alignment.Center
                ) {
                    // Smooth left-to-right Monet fill
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val fillW = (size.width * animatedFraction).coerceIn(0f, size.width)
                        if (fillW > 0.5f) {
                            val brush = palette.batteryFillBrush
                            if (brush != null) {
                                drawRect(
                                    brush = brush,
                                    topLeft = Offset.Zero,
                                    size = Size(fillW, size.height)
                                )
                            } else {
                                drawRect(
                                    color = palette.batteryFillColor,
                                    topLeft = Offset.Zero,
                                    size = Size(fillW, size.height)
                                )
                            }
                        }
                    }

                    // Dual-layer clipped percentage + status badge (unfilled region)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .drawWithContent {
                                val splitX = (size.width * animatedFraction).coerceIn(0f, size.width)
                                clipRect(left = splitX, top = 0f, right = size.width, bottom = size.height) {
                                    this@drawWithContent.drawContent()
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        HorizontalBatteryBadgeContent(
                            batteryPct = clampedPct,
                            isCharging = isCharging,
                            isBatterySaver = isBatterySaver,
                            contentColor = palette.onShellColor
                        )
                    }

                    // Dual-layer clipped percentage + status badge (filled region)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .drawWithContent {
                                val splitX = (size.width * animatedFraction).coerceIn(0f, size.width)
                                clipRect(left = 0f, top = 0f, right = splitX, bottom = size.height) {
                                    this@drawWithContent.drawContent()
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        HorizontalBatteryBadgeContent(
                            batteryPct = clampedPct,
                            isCharging = isCharging,
                            isBatterySaver = isBatterySaver,
                            contentColor = palette.onFillColor
                        )
                    }
                }

                // Detached Android 16 right terminal nub
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height((innerBatteryHeight * 0.44f).coerceIn(9.dp, 13.dp))
                        .clip(
                            RoundedCornerShape(
                                topStart = nubInnerCorner,
                                bottomStart = nubInnerCorner,
                                topEnd = nubOuterCorner,
                                bottomEnd = nubOuterCorner
                            )
                        )
                        .background(palette.batteryNubColor)
                )
            }
        } else {
            // 1x2+ VERTICAL MONET ANDROID 16 BATTERY (compact, centered inside tile background)
            val innerBatteryWidth = (maxWidth * 0.58f).coerceIn(26.dp, 36.dp)
            val innerBatteryHeight = (maxHeight * 0.64f).coerceIn(58.dp, 190.dp)
            Column(
                modifier = Modifier
                    .width(innerBatteryWidth)
                    .height(innerBatteryHeight),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                // Detached Android 16 top terminal cap
                Box(
                    modifier = Modifier
                        .width((innerBatteryWidth * 0.46f).coerceIn(12.dp, 18.dp))
                        .height(4.dp)
                        .clip(
                            RoundedCornerShape(
                                topStart = nubOuterCorner,
                                topEnd = nubOuterCorner,
                                bottomStart = nubInnerCorner,
                                bottomEnd = nubInnerCorner
                            )
                        )
                        .background(palette.batteryNubColor)
                )

                // Upright Monet pill battery body
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(batteryBodyShape)
                        .background(palette.batteryShellBg)
                        .insideShapeBorder(1.dp, palette.batteryShellBorder, batteryBodyShape),
                    contentAlignment = Alignment.Center
                ) {
                    // Smooth bottom-to-top Monet fill
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val fillH = (size.height * animatedFraction).coerceIn(0f, size.height)
                        val topY = (size.height - fillH).coerceIn(0f, size.height)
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

                    // Dual-layer clipped percentage + status badge (unfilled top region)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .drawWithContent {
                                val splitY = (size.height * (1f - animatedFraction)).coerceIn(0f, size.height)
                                clipRect(left = 0f, top = 0f, right = size.width, bottom = splitY) {
                                    this@drawWithContent.drawContent()
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        VerticalBatteryBadgeContent(
                            batteryPct = clampedPct,
                            isCharging = isCharging,
                            isBatterySaver = isBatterySaver,
                            contentColor = palette.onShellColor
                        )
                    }

                    // Dual-layer clipped percentage + status badge (filled bottom region)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .drawWithContent {
                                val splitY = (size.height * (1f - animatedFraction)).coerceIn(0f, size.height)
                                clipRect(left = 0f, top = splitY, right = size.width, bottom = size.height) {
                                    this@drawWithContent.drawContent()
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        VerticalBatteryBadgeContent(
                            batteryPct = clampedPct,
                            isCharging = isCharging,
                            isBatterySaver = isBatterySaver,
                            contentColor = palette.onFillColor
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HorizontalBatteryBadgeContent(
    batteryPct: Int,
    isCharging: Boolean,
    isBatterySaver: Boolean,
    contentColor: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        if (isCharging) {
            Icon(
                imageVector = Icons.Default.Bolt,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(13.5.dp)
            )
        } else if (isBatterySaver) {
            Icon(
                imageVector = Icons.Default.BatterySaver,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(12.5.dp)
            )
        }
        Text(
            text = "$batteryPct%",
            fontSize = 12.5.sp,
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

@Composable
private fun VerticalBatteryBadgeContent(
    batteryPct: Int,
    isCharging: Boolean,
    isBatterySaver: Boolean,
    contentColor: Color
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(1.5.dp)
    ) {
        if (isCharging) {
            Icon(
                imageVector = Icons.Default.Bolt,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(13.5.dp)
            )
        } else if (isBatterySaver) {
            Icon(
                imageVector = Icons.Default.BatterySaver,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(12.5.dp)
            )
        }
        Text(
            text = "$batteryPct",
            fontSize = if (batteryPct >= 100) 11.sp else 12.5.sp,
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
            fontSize = 8.5.sp,
            fontWeight = FontWeight.Bold,
            color = contentColor.copy(alpha = 0.85f),
            maxLines = 1,
            style = TextStyle(
                platformStyle = PlatformTextStyle(includeFontPadding = false)
            )
        )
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
 * Grid-cell wrapper for the 2x1 / 1x2 Android 16 Battery Complication widget,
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
