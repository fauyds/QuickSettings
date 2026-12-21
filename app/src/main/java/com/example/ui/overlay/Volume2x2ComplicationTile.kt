package com.example.ui.overlay

import android.media.AudioManager
import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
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
import com.example.model.Volume2x2Variant
import com.example.ui.shape.insideShapeBorder
import com.example.ui.shape.panelTopRim
import com.example.ui.shape.panelTopRimBackground
import com.example.ui.theme.LocalIsDarkTheme
import kotlin.math.roundToInt

/**
 * Dedicated 2x2 Volume Complication widget supporting two switchable variants:
 * - [Volume2x2Variant.SLIDER_STEPPER]: vertical volume slider on the left side,
 *   "+" button in the top-right corner, and "-" button in the bottom-right corner.
 * - [Volume2x2Variant.SOUND_MODES]: Sound ON button across the top,
 *   Vibrate button at the bottom-left, and Silent button at the bottom-right.
 */
@Composable
fun Volume2x2ComplicationTile(
    volume: Float,
    ringerMode: Int,
    variant: Volume2x2Variant,
    style: BrightnessTileSliderStyle,
    cornerDp: Float,
    accentColor: Color,
    inactiveTrackColor: Color,
    isInteractive: Boolean,
    largeTileStyle: LargeTileCustomStyle? = null,
    label: String = "",
    showLabelInside: Boolean = false,
    onVolumeChange: (Float) -> Unit,
    onRingerModeChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val isDark = LocalIsDarkTheme.current
    val scheme = MaterialTheme.colorScheme

    val clampedVolume = volume.coerceIn(0f, 1f)
    val scaledVolume = (clampedVolume * 1000f).roundToInt().coerceIn(0, 1000)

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
    val volScope = currentEffectiveTileStylingScope()
    val volQqsGlobal by PanelPreferences.qqsGlobalTileSettings.collectAsState()
    val volLandscapeLayout by PanelPreferences.qsLandscapeLayout.collectAsState()
    val qsTileOutlineEnabled by PanelPreferences.tileOutlineEnabled.collectAsState()
    val qsTileOutlineThicknessDp by PanelPreferences.tileOutlineThicknessDp.collectAsState()
    val qsShowQsTileGradient by PanelPreferences.showQsTileGradient.collectAsState()
    val qsEnableTileTopRim by PanelPreferences.enableTileTopRim.collectAsState()
    val tileOutlineEnabled = when (volScope) {
        TileStylingScope.QQS -> volQqsGlobal.tileOutlineEnabled
        TileStylingScope.LANDSCAPE_QS -> volLandscapeLayout.globalSettings.tileOutlineEnabled
        TileStylingScope.PORTRAIT_QS -> qsTileOutlineEnabled
    }
    val tileOutlineThicknessDp = when (volScope) {
        TileStylingScope.QQS -> volQqsGlobal.tileOutlineThicknessDp
        TileStylingScope.LANDSCAPE_QS -> volLandscapeLayout.globalSettings.tileOutlineThicknessDp
        TileStylingScope.PORTRAIT_QS -> qsTileOutlineThicknessDp
    }
    val showQsTileGradient = when (volScope) {
        TileStylingScope.QQS -> volQqsGlobal.showTileGradient
        TileStylingScope.LANDSCAPE_QS -> volLandscapeLayout.globalSettings.showTileGradient
        TileStylingScope.PORTRAIT_QS -> qsShowQsTileGradient
    }
    val enableTileTopRim = when (volScope) {
        TileStylingScope.QQS -> volQqsGlobal.enableTileTopRim
        TileStylingScope.LANDSCAPE_QS -> volLandscapeLayout.globalSettings.enableTileTopRim
        TileStylingScope.PORTRAIT_QS -> qsEnableTileTopRim
    }

    val preset = largeTileStyle?.preset ?: LargeTileStylePreset.DEFAULT
    val onAccentColor = resolveComplicationOnAccentColor(
        fillAccent = resolvedAccent,
        isDark = isDark,
        preset = preset,
        hasCustomAccent = largeTileStyle?.customAccentArgb != null
    )
    val isEffectiveOutline = tileOutlineEnabled || preset == LargeTileStylePreset.OUTLINE
    val useAnyGradient = showQsTileGradient || preset == LargeTileStylePreset.GRADIENT
    val isSolidGradient = !isEffectiveOutline && useAnyGradient
    val effectiveTopRim = (largeTileStyle?.topRimOverride ?: enableTileTopRim) && !isEffectiveOutline

    val avgGradLuminance = (resolvedAccent.luminance() + scheme.tertiary.luminance()) * 0.5f
    val onGradientFg = if (avgGradLuminance > 0.22f) Color(0xFF101318) else Color.White
    val onGradientBtnContent = if (onGradientFg == Color.White) {
        bestBwContrastColor(Color.White)
    } else {
        Color.White
    }

    val containerBg = remember(preset, isEffectiveOutline, isSolidGradient, inactiveTrackColor, resolvedAccent, isDark) {
        when {
            isEffectiveOutline -> Color.Transparent
            isSolidGradient -> Color.Transparent
            preset == LargeTileStylePreset.TONAL -> resolvedAccent.copy(alpha = if (isDark) 0.20f else 0.12f)
            preset == LargeTileStylePreset.GLASS -> resolvedAccent.copy(alpha = 0.16f)
            preset == LargeTileStylePreset.CONTRAST -> if (isDark) Color(0xFF18181B) else Color(0xFFF4F4F5)
            else -> inactiveTrackColor
        }
    }
    val containerBrush = remember(isSolidGradient, resolvedAccent, scheme.tertiary) {
        if (isSolidGradient) {
            Brush.linearGradient(listOf(resolvedAccent, scheme.tertiary))
        } else null
    }
    val outlineBrush = if (isEffectiveOutline && useAnyGradient) {
        Brush.linearGradient(listOf(resolvedAccent, scheme.tertiary))
    } else null
    val outlineColor = if (outlineBrush != null) {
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

    val effectiveCorner = cornerDp.coerceIn(12f, 36f)
    val outerShape = RoundedCornerShape(effectiveCorner.dp)
    val innerCorner = (effectiveCorner - 6f).coerceIn(10f, 22f)
    val innerShape = RoundedCornerShape(innerCorner.dp)

    val innerSliderTrackBg = if (isDark) {
        Color.White.copy(alpha = 0.08f)
    } else {
        Color.Black.copy(alpha = 0.06f)
    }
    val plusButtonBg = if (isSolidGradient) {
        onGradientFg.copy(alpha = 0.28f)
    } else {
        resolvedAccent.copy(alpha = if (isDark) 0.26f else 0.18f)
    }
    val plusIconColor = if (isSolidGradient) onGradientFg else resolvedAccent
    val inactiveButtonBg = if (isSolidGradient) {
        onGradientFg.copy(alpha = 0.18f)
    } else if (isDark) {
        Color.White.copy(alpha = 0.11f)
    } else {
        Color.Black.copy(alpha = 0.07f)
    }
    val inactiveIconColor = if (isSolidGradient) {
        onGradientFg
    } else if (isDark) {
        Color.White
    } else {
        Color(0xFF1F2937)
    }
    val activeModeBg = if (isSolidGradient) onGradientFg else resolvedAccent
    val activeModeFg = if (isSolidGradient) onGradientBtnContent else onAccentColor
    val buttonBorderColor = if (isEffectiveOutline) {
        resolvedAccent.copy(alpha = 0.55f)
    } else if (preset == LargeTileStylePreset.GLASS) {
        (if (isDark) Color.White else Color.Black).copy(alpha = 0.18f)
    } else {
        null
    }

    val currentSliderInteractionChanged by rememberUpdatedState(LocalOnSliderInteractionChanged.current)

    Box(
        modifier = modifier
            .verticalComplicationCellGuard(
                enabled = isInteractive && variant == Volume2x2Variant.SLIDER_STEPPER,
                onSliderInteractionChanged = currentSliderInteractionChanged
            )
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
            .padding(8.dp)
            .testTag("volume_2x2_complication_tile")
    ) {
        when (variant) {
            Volume2x2Variant.SLIDER_STEPPER -> {
                val canStepUp = clampedVolume < 0.995f
                val canStepDown = clampedVolume > 0.005f

                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left side: vertical volume slider
                    BrightnessComplicationSliderTile(
                        brightness = scaledVolume,
                        minBrightness = 0,
                        maxBrightness = 1000,
                        isVertical = true,
                        style = style,
                        cornerDp = if (style == BrightnessTileSliderStyle.SPLIT_CAPSULE) {
                            cornerDp.coerceIn(0f, com.example.data.PanelPreferences.MAX_TILE_CORNER_DP)
                        } else {
                            innerCorner
                        },
                        accentColor = accentColor,
                        inactiveTrackColor = innerSliderTrackBg,
                        isInteractive = isInteractive,
                        largeTileStyle = largeTileStyle,
                        label = label,
                        showLabelInside = false,
                        sliderKind = ComplicationSliderKind.VOLUME,
                        onBrightnessChange = { next ->
                            onVolumeChange((next / 1000f).coerceIn(0f, 1f))
                        },
                        suppressOuterContainerGradient = true,
                        modifier = Modifier
                            .weight(1.08f)
                            .fillMaxHeight()
                    )

                    // Right side: + button top-right, - button bottom-right
                    Column(
                        modifier = Modifier
                            .weight(0.92f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .clip(innerShape)
                                .background(plusButtonBg)
                                .let { m ->
                                    if (buttonBorderColor != null) {
                                        m.insideShapeBorder(1.dp, buttonBorderColor, innerShape)
                                    } else m
                                }
                                .then(
                                    if (isInteractive) {
                                        Modifier.clickable {
                                            val next = (clampedVolume + 0.10f).coerceIn(0f, 1f)
                                            com.example.system.NativeTileManager.markInternalVolumeAdjustment()
                                            runCatching {
                                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                            }
                                            onVolumeChange(next)
                                        }
                                    } else Modifier
                                )
                                .testTag("volume_2x2_plus_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Increase volume",
                                tint = plusIconColor.copy(alpha = if (canStepUp || !isInteractive) 1f else 0.45f),
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .clip(innerShape)
                                .background(inactiveButtonBg)
                                .let { m ->
                                    if (buttonBorderColor != null) {
                                        m.insideShapeBorder(1.dp, buttonBorderColor, innerShape)
                                    } else m
                                }
                                .then(
                                    if (isInteractive) {
                                        Modifier.clickable {
                                            val next = (clampedVolume - 0.10f).coerceIn(0f, 1f)
                                            com.example.system.NativeTileManager.markInternalVolumeAdjustment()
                                            runCatching {
                                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                            }
                                            onVolumeChange(next)
                                        }
                                    } else Modifier
                                )
                                .testTag("volume_2x2_minus_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Remove,
                                contentDescription = "Decrease volume",
                                tint = inactiveIconColor.copy(alpha = if (canStepDown || !isInteractive) 1f else 0.45f),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }

            Volume2x2Variant.SOUND_MODES -> {
                val isSoundOn = ringerMode == AudioManager.RINGER_MODE_NORMAL
                val isVibrate = ringerMode == AudioManager.RINGER_MODE_VIBRATE
                val isSilent = ringerMode == AudioManager.RINGER_MODE_SILENT

                val soundBg by animateColorAsState(
                    targetValue = if (isSoundOn) activeModeBg else inactiveButtonBg,
                    animationSpec = tween(180),
                    label = "vol2x2SoundBg"
                )
                val soundFg by animateColorAsState(
                    targetValue = if (isSoundOn) activeModeFg else inactiveIconColor,
                    animationSpec = tween(180),
                    label = "vol2x2SoundFg"
                )
                val vibrateBg by animateColorAsState(
                    targetValue = if (isVibrate) activeModeBg else inactiveButtonBg,
                    animationSpec = tween(180),
                    label = "vol2x2VibrateBg"
                )
                val vibrateFg by animateColorAsState(
                    targetValue = if (isVibrate) activeModeFg else inactiveIconColor,
                    animationSpec = tween(180),
                    label = "vol2x2VibrateFg"
                )
                val silentBg by animateColorAsState(
                    targetValue = if (isSilent) activeModeBg else inactiveButtonBg,
                    animationSpec = tween(180),
                    label = "vol2x2SilentBg"
                )
                val silentFg by animateColorAsState(
                    targetValue = if (isSilent) activeModeFg else inactiveIconColor,
                    animationSpec = tween(180),
                    label = "vol2x2SilentFg"
                )

                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Top: Sound ON button (full width)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .clip(innerShape)
                            .background(soundBg)
                            .let { m ->
                                if (buttonBorderColor != null && !isSoundOn) {
                                    m.insideShapeBorder(1.dp, buttonBorderColor, innerShape)
                                } else m
                            }
                            .then(
                                if (isInteractive) {
                                    Modifier.clickable {
                                        com.example.system.NativeTileManager.markInternalVolumeAdjustment()
                                        runCatching {
                                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        }
                                        onRingerModeChange(AudioManager.RINGER_MODE_NORMAL)
                                    }
                                } else Modifier
                            )
                            .padding(horizontal = 8.dp)
                            .testTag("volume_2x2_sound_on_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.VolumeUp,
                                contentDescription = "Sound on",
                                tint = soundFg,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Sound ON",
                                fontSize = 11.5.sp,
                                fontWeight = if (isSoundOn) FontWeight.Bold else FontWeight.SemiBold,
                                color = soundFg,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = TextStyle(
                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                )
                            )
                        }
                    }

                    // Bottom row: Vibrate (left) & Silent (right)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Bottom-left: Vibrate
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(innerShape)
                                .background(vibrateBg)
                                .let { m ->
                                    if (buttonBorderColor != null && !isVibrate) {
                                        m.insideShapeBorder(1.dp, buttonBorderColor, innerShape)
                                    } else m
                                }
                                .then(
                                    if (isInteractive) {
                                        Modifier.clickable {
                                            com.example.system.NativeTileManager.markInternalVolumeAdjustment()
                                            runCatching {
                                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                            }
                                            onRingerModeChange(AudioManager.RINGER_MODE_VIBRATE)
                                        }
                                    } else Modifier
                                )
                                .padding(horizontal = 4.dp, vertical = 4.dp)
                                .testTag("volume_2x2_vibrate_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Vibration,
                                    contentDescription = "Vibrate",
                                    tint = vibrateFg,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Vibrate",
                                    fontSize = 9.5.sp,
                                    fontWeight = if (isVibrate) FontWeight.Bold else FontWeight.Medium,
                                    color = vibrateFg,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = TextStyle(
                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                    )
                                )
                            }
                        }

                        // Bottom-right: Silent
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(innerShape)
                                .background(silentBg)
                                .let { m ->
                                    if (buttonBorderColor != null && !isSilent) {
                                        m.insideShapeBorder(1.dp, buttonBorderColor, innerShape)
                                    } else m
                                }
                                .then(
                                    if (isInteractive) {
                                        Modifier.clickable {
                                            com.example.system.NativeTileManager.markInternalVolumeAdjustment()
                                            runCatching {
                                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                            }
                                            onRingerModeChange(AudioManager.RINGER_MODE_SILENT)
                                        }
                                    } else Modifier
                                )
                                .padding(horizontal = 4.dp, vertical = 4.dp)
                                .testTag("volume_2x2_silent_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.VolumeOff,
                                    contentDescription = "Silent",
                                    tint = silentFg,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Silent",
                                    fontSize = 9.5.sp,
                                    fontWeight = if (isSilent) FontWeight.Bold else FontWeight.Medium,
                                    color = silentFg,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = TextStyle(
                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Full grid-cell wrapper for [Volume2x2ComplicationTile] keeping the Volume label visible
 * below the tile (aligned with adjacent tiles) or inside the left slider when outside labels are off.
 */
@Composable
fun Volume2x2ComplicationCell(
    tile: QsTileModel,
    volume: Float,
    ringerMode: Int,
    variant: Volume2x2Variant,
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
    onRingerModeChange: (Int) -> Unit,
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
    val effectiveLabel = tile.label.ifBlank { "Volume" }
    val pct = (volume.coerceIn(0f, 1f) * 100f).roundToInt().coerceIn(0, 100)
    val subtitleText = when (variant) {
        Volume2x2Variant.SLIDER_STEPPER -> "${pct}%"
        Volume2x2Variant.SOUND_MODES -> when (ringerMode) {
            AudioManager.RINGER_MODE_VIBRATE -> "Vibrate"
            AudioManager.RINGER_MODE_SILENT -> "Silent"
            else -> "Sound ON"
        }
    }
    val showOutsideSubtitle = !forceHideOutsideLabels && !useQqsStyling && !effectiveHideLabels && !effectiveHideSubtitles && !effectiveSubtitlesInside && subtitleText.isNotBlank()
    val showAnyOutsideText = showOutsideLabel || showOutsideSubtitle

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

    val currentCellSliderInteractionChanged by rememberUpdatedState(LocalOnSliderInteractionChanged.current)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .width(tileWidth)
            .height(tileHeight)
            .wrapContentHeight(Alignment.CenterVertically)
            .verticalComplicationCellGuard(
                enabled = isInteractive && variant == Volume2x2Variant.SLIDER_STEPPER,
                onSliderInteractionChanged = currentCellSliderInteractionChanged
            )
    ) {
        Volume2x2ComplicationTile(
            volume = volume,
            ringerMode = ringerMode,
            variant = variant,
            style = style,
            cornerDp = cornerDp,
            accentColor = accentColor,
            inactiveTrackColor = inactiveTrackColor,
            isInteractive = isInteractive,
            largeTileStyle = largeTileStyle,
            label = effectiveLabel,
            showLabelInside = false,
            onVolumeChange = onVolumeChange,
            onRingerModeChange = onRingerModeChange,
            modifier = Modifier.size(width = resolvedShapeWidth, height = resolvedShapeHeight)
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
                    text = subtitleText,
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
