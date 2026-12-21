package com.example.ui.overlay

import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.ui.geometry.CornerRadius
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
import com.example.data.BatteryIndicatorCategory
import com.example.data.BatteryIndicatorStyle
import com.example.data.PanelPreferences
import com.example.model.BATTERY_COMPLICATION_CLASSIC_PILL_ID
import com.example.model.BatteryComplicationStyleSelection
import com.example.model.ComplicationAction
import com.example.model.LargeTileCustomStyle
import com.example.model.LargeTileStylePreset
import com.example.model.QsTileModel
import com.example.model.ResolvedComplicationElementsConfig
import com.example.model.resolveBatteryComplicationStyle
import com.example.model.resolveBatteryInsideHeightScale
import com.example.ui.shape.insideShapeBorder
import com.example.ui.shape.panelTopRim
import com.example.ui.shape.panelTopRimBackground
import com.example.ui.theme.LocalIsDarkTheme
import kotlin.math.roundToInt

private data class BatteryComplicationPalette(
    val containerBg: Color,
    val containerBrush: Brush?,
    val containerOutlineColor: Color?,
    val containerOutlineBrush: Brush?,
    val containerOutlineWidth: Dp,
    val topRimEnabled: Boolean,
    val rimBaseColor: Color,
    val isSolidGradient: Boolean,
    val indicatorContentColor: Color,
    val indicatorAccentColor: Color,
    val indicatorOnAccentColor: Color,
    val indicatorChargingColor: Color,
    val indicatorLowColor: Color,
    val statusTextColor: Color
)

@Composable
private fun rememberBatteryComplicationPalette(
    batteryPct: Int,
    isCharging: Boolean,
    isBatterySaver: Boolean,
    largeTileStyle: LargeTileCustomStyle?,
    accentColor: Color,
    inactiveTrackColor: Color,
    isDark: Boolean
): BatteryComplicationPalette {
    val scheme = MaterialTheme.colorScheme
    val batteryScope = currentEffectiveTileStylingScope()
    val batteryQqsGlobal by PanelPreferences.qqsGlobalTileSettings.collectAsState()
    val batteryLandscapeLayout by PanelPreferences.qsLandscapeLayout.collectAsState()
    val qsTileOutlineEnabled by PanelPreferences.tileOutlineEnabled.collectAsState()
    val qsTileOutlineThicknessDp by PanelPreferences.tileOutlineThicknessDp.collectAsState()
    val qsShowQsTileGradient by PanelPreferences.showQsTileGradient.collectAsState()
    val qsEnableTileTopRim by PanelPreferences.enableTileTopRim.collectAsState()
    val tileOutlineEnabled = when (batteryScope) {
        TileStylingScope.QQS -> batteryQqsGlobal.tileOutlineEnabled
        TileStylingScope.LANDSCAPE_QS -> batteryLandscapeLayout.globalSettings.tileOutlineEnabled
        TileStylingScope.PORTRAIT_QS -> qsTileOutlineEnabled
    }
    val tileOutlineThicknessDp = when (batteryScope) {
        TileStylingScope.QQS -> batteryQqsGlobal.tileOutlineThicknessDp
        TileStylingScope.LANDSCAPE_QS -> batteryLandscapeLayout.globalSettings.tileOutlineThicknessDp
        TileStylingScope.PORTRAIT_QS -> qsTileOutlineThicknessDp
    }
    val showQsTileGradient = when (batteryScope) {
        TileStylingScope.QQS -> batteryQqsGlobal.showTileGradient
        TileStylingScope.LANDSCAPE_QS -> batteryLandscapeLayout.globalSettings.showTileGradient
        TileStylingScope.PORTRAIT_QS -> qsShowQsTileGradient
    }
    val enableTileTopRim = when (batteryScope) {
        TileStylingScope.QQS -> batteryQqsGlobal.enableTileTopRim
        TileStylingScope.LANDSCAPE_QS -> batteryLandscapeLayout.globalSettings.enableTileTopRim
        TileStylingScope.PORTRAIT_QS -> qsEnableTileTopRim
    }

    val preset = largeTileStyle?.preset ?: LargeTileStylePreset.DEFAULT
    val isEffectiveOutline = tileOutlineEnabled || preset == LargeTileStylePreset.OUTLINE
    val useAnyGradient = showQsTileGradient || preset == LargeTileStylePreset.GRADIENT
    val effectiveTopRim = (largeTileStyle?.topRimOverride ?: enableTileTopRim) && !isEffectiveOutline
    val isSolidGradient = !isEffectiveOutline && useAnyGradient

    val monetBaseFill = remember(batteryPct, isCharging, isBatterySaver, largeTileStyle, scheme, accentColor) {
        when {
            largeTileStyle?.customAccentArgb != null -> Color(largeTileStyle.customAccentArgb)
            preset == LargeTileStylePreset.SECONDARY -> scheme.secondary
            preset == LargeTileStylePreset.TERTIARY -> scheme.tertiary
            batteryPct <= 15 && !isCharging -> scheme.error
            isBatterySaver -> scheme.tertiary
            accentColor != Color.Unspecified -> accentColor
            else -> scheme.primary
        }
    }

    val monetOnFill = remember(monetBaseFill, batteryPct, isCharging, isBatterySaver, largeTileStyle, scheme, accentColor) {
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
            accentColor != Color.Unspecified ->
                com.example.ui.theme.resolveOnTileAccentColor(
                    accentColor = monetBaseFill,
                    darkForeground = Color(0xFF101318)
                )
            else -> scheme.onPrimary
        }
    }

    val animatedFill by animateColorAsState(
        targetValue = monetBaseFill,
        animationSpec = tween(260),
        label = "batteryComplicationFill"
    )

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

    val hasExplicitCustomAccent = largeTileStyle?.customAccentArgb != null
    val indicatorContentColor = if (isSolidGradient) onGradientFg else scheme.onSurface
    val indicatorAccentColor = if (isSolidGradient) onGradientFg else animatedFill
    val indicatorOnAccentColor = if (isSolidGradient) onGradientFillContent else monetOnFill
    val indicatorChargingColor = when {
        isSolidGradient -> onGradientFg
        else -> animatedFill
    }
    val indicatorLowColor = when {
        isSolidGradient -> onGradientFg
        hasExplicitCustomAccent -> animatedFill
        else -> scheme.error
    }
    val statusTextColor = if (isSolidGradient) onGradientFg.copy(alpha = 0.82f) else scheme.onSurfaceVariant

    return BatteryComplicationPalette(
        containerBg = containerBg,
        containerBrush = containerBrush,
        containerOutlineColor = containerOutlineColor,
        containerOutlineBrush = containerOutlineBrush,
        containerOutlineWidth = containerOutlineWidth,
        topRimEnabled = effectiveTopRim,
        rimBaseColor = rimBaseColor,
        isSolidGradient = isSolidGradient,
        indicatorContentColor = indicatorContentColor,
        indicatorAccentColor = indicatorAccentColor,
        indicatorOnAccentColor = indicatorOnAccentColor,
        indicatorChargingColor = indicatorChargingColor,
        indicatorLowColor = indicatorLowColor,
        statusTextColor = statusTextColor
    )
}

/**
 * Estimates the unscaled (scale = 1.0f) reference width & height (in dp) for a
 * [BatteryIndicatorStyle] so custom-sized battery complications (2x1, 1x2, 2x2, etc.)
 * scale cleanly to fill available space without clipping.
 */
private fun indicatorReferenceBoxDp(
    style: BatteryIndicatorStyle,
    showPercentage: Boolean
): Pair<Float, Float> {
    return when (style.category) {
        BatteryIndicatorCategory.RINGS -> when (style) {
            BatteryIndicatorStyle.SEMI_ARC -> 40f to 30f
            BatteryIndicatorStyle.EXPRESSIVE_PILL -> 58f to 26f
            BatteryIndicatorStyle.SPLIT_HALVES -> 46f to 28f
            else -> 36f to 36f
        }
        BatteryIndicatorCategory.CLASSIC -> when (style) {
            BatteryIndicatorStyle.VERTICAL_TUBE,
            BatteryIndicatorStyle.SOLID_BLOCK,
            BatteryIndicatorStyle.VERTICAL_SPLIT -> (if (showPercentage) 52f else 24f) to 28f
            BatteryIndicatorStyle.ICON_INSIDE -> 44f to 24f
            BatteryIndicatorStyle.TEXT_ONLY -> 44f to 22f
            BatteryIndicatorStyle.IOS_PILL -> 44f to 24f
            else -> (if (showPercentage) 74f else 36f) to 24f
        }
        BatteryIndicatorCategory.CAPSULES -> when (style) {
            BatteryIndicatorStyle.DUAL_BADGE,
            BatteryIndicatorStyle.SPLIT_VALUE,
            BatteryIndicatorStyle.PROGRESS_PILL,
            BatteryIndicatorStyle.MICRO_PILLS -> 78f to 26f
            BatteryIndicatorStyle.DOT_INDICATOR -> (if (showPercentage) 58f else 24f) to 24f
            else -> 64f to 24f
        }
        BatteryIndicatorCategory.BARS -> when (style) {
            BatteryIndicatorStyle.DOT_MATRIX,
            BatteryIndicatorStyle.DUAL_RAIL,
            BatteryIndicatorStyle.WAVE_BAR -> 76f to 28f
            else -> 72f to 26f
        }
    }
}

/**
 * Compact live preview of the classic full-bleed Android 16 Battery complication style
 * for use inside the Battery style chooser card.
 */
@Composable
fun ClassicAndroid16BatteryMiniPreview(
    percentage: Int,
    isCharging: Boolean,
    isVertical: Boolean,
    fillColor: Color,
    trackColor: Color,
    onFillColor: Color,
    onTrackColor: Color,
    capColor: Color,
    modifier: Modifier = Modifier
) {
    val pct = percentage.coerceIn(0, 100)
    val fraction = pct / 100f
    if (isVertical) {
        Column(
            modifier = modifier,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(12.dp)
                    .height(3.dp)
                    .clip(RoundedCornerShape(topStart = 2.dp, topEnd = 2.dp))
                    .background(capColor)
            )
            Box(
                modifier = Modifier
                    .width(28.dp)
                    .height(40.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(trackColor),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val fillH = size.height * fraction
                    if (fillH > 0f) {
                        drawRect(
                            color = fillColor,
                            topLeft = Offset(0f, size.height - fillH),
                            size = Size(size.width, fillH)
                        )
                    }
                }
                Text(
                    text = "$pct%",
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (fraction > 0.45f) onFillColor else onTrackColor,
                    maxLines = 1,
                    style = TextStyle(
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                        fontFeatureSettings = "tnum"
                    )
                )
            }
        }
    } else {
        Row(
            modifier = modifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.5.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(56.dp)
                    .height(26.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(trackColor),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val fillW = size.width * fraction
                    if (fillW > 0f) {
                        drawRect(
                            color = fillColor,
                            topLeft = Offset.Zero,
                            size = Size(fillW, size.height)
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    if (isCharging) {
                        Icon(
                            imageVector = Icons.Default.Bolt,
                            contentDescription = null,
                            tint = if (fraction > 0.45f) onFillColor else onTrackColor,
                            modifier = Modifier.size(11.dp)
                        )
                    }
                    Text(
                        text = "$pct%",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (fraction > 0.45f) onFillColor else onTrackColor,
                        maxLines = 1,
                        style = TextStyle(
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                            fontFeatureSettings = "tnum"
                        )
                    )
                }
            }
            Box(
                modifier = Modifier
                    .width(3.5.dp)
                    .height(11.dp)
                    .clip(RoundedCornerShape(topEnd = 2.dp, bottomEnd = 2.dp))
                    .background(capColor)
            )
        }
    }
}

/**
 * Restored classic Android 16 Battery complication body: full-bleed rounded battery capsule
 * with proportional horizontal or vertical charge fill, positive terminal cap, and dual-clip
 * high-contrast percentage + status icon readout.
 */
@Composable
private fun ClassicAndroid16BatteryContent(
    batteryPct: Int,
    isCharging: Boolean,
    isBatterySaver: Boolean,
    isVertical: Boolean,
    outerCornerDp: Float,
    palette: BatteryComplicationPalette,
    compElements: ResolvedComplicationElementsConfig,
    statusText: String,
    boxMaxWidth: Dp,
    boxMaxHeight: Dp,
    heightScale: Float = LargeTileCustomStyle.DEFAULT_BATTERY_INSIDE_HEIGHT_SCALE,
    modifier: Modifier = Modifier
) {
    val clampedPct = batteryPct.coerceIn(0, 100)
    val animatedFraction by animateFloatAsState(
        targetValue = clampedPct / 100f,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = 360f),
        label = "classicBatteryFillFraction"
    )
    val effectiveHeightFraction = heightScale.coerceIn(
        LargeTileCustomStyle.MIN_BATTERY_INSIDE_HEIGHT_SCALE,
        LargeTileCustomStyle.MAX_CLASSIC_BATTERY_INSIDE_HEIGHT_SCALE
    )
    val effectiveBatteryHeight = (boxMaxHeight * effectiveHeightFraction)
        .coerceAtLeast(22.dp.coerceAtMost(boxMaxHeight))
    val bodyShape = RoundedCornerShape(minOf(outerCornerDp.dp, effectiveBatteryHeight * 0.48f))
    val fillTint = when {
        palette.isSolidGradient -> palette.indicatorAccentColor.copy(alpha = 0.28f)
        isCharging -> palette.indicatorChargingColor
        clampedPct <= 15 -> palette.indicatorLowColor
        else -> palette.indicatorAccentColor
    }
    val onFillTextColor = if (palette.isSolidGradient) palette.indicatorContentColor else palette.indicatorOnAccentColor
    val onTrackTextColor = palette.indicatorContentColor
    val capColor = (if (palette.isSolidGradient) palette.indicatorContentColor else palette.indicatorAccentColor)
        .copy(alpha = if (clampedPct >= 98) 0.92f else 0.42f)

    val minSide = minOf(boxMaxWidth, effectiveBatteryHeight)
    val pctFontSp = (minSide.value * (if (isVertical) 0.28f else 0.34f) * compElements.innerScale)
        .coerceIn(12f, 34f)
    val iconSizeDp = (pctFontSp * 0.92f).coerceIn(12f, 28f).dp
    val showStatusLine = !isVertical && effectiveBatteryHeight >= 100.dp && (compElements.showTitle || compElements.showSecondaryMeta)
    val statusFontSp = (pctFontSp * 0.54f).coerceIn(10f, 15f)

    @Composable
    fun ReadoutLayer(textColor: Color) {
        if (isVertical) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
            ) {
                val showIconNow = compElements.showIcon && (isCharging || isBatterySaver)
                if (showIconNow && !compElements.flipArrangement) {
                    Icon(
                        imageVector = if (isCharging) Icons.Default.Bolt else Icons.Default.BatterySaver,
                        contentDescription = null,
                        tint = textColor,
                        modifier = Modifier.size(iconSizeDp)
                    )
                }
                if (compElements.showValue) {
                    Text(
                        text = "$clampedPct%",
                        fontSize = pctFontSp.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = textColor,
                        maxLines = 1,
                        textAlign = TextAlign.Center,
                        style = TextStyle(
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                            fontFeatureSettings = "tnum"
                        )
                    )
                }
                if (showIconNow && compElements.flipArrangement) {
                    Icon(
                        imageVector = if (isCharging) Icons.Default.Bolt else Icons.Default.BatterySaver,
                        contentDescription = null,
                        tint = textColor,
                        modifier = Modifier.size(iconSizeDp)
                    )
                }
            }
        } else {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)
                ) {
                    val showIconNow = compElements.showIcon && (isCharging || isBatterySaver)
                    if (showIconNow && !compElements.flipArrangement) {
                        Icon(
                            imageVector = if (isCharging) Icons.Default.Bolt else Icons.Default.BatterySaver,
                            contentDescription = null,
                            tint = textColor,
                            modifier = Modifier.size(iconSizeDp)
                        )
                    }
                    if (compElements.showValue) {
                        Text(
                            text = "$clampedPct%",
                            fontSize = pctFontSp.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = textColor,
                            maxLines = 1,
                            style = TextStyle(
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                                fontFeatureSettings = "tnum"
                            )
                        )
                    }
                    if (showIconNow && compElements.flipArrangement) {
                        Icon(
                            imageVector = if (isCharging) Icons.Default.Bolt else Icons.Default.BatterySaver,
                            contentDescription = null,
                            tint = textColor,
                            modifier = Modifier.size(iconSizeDp)
                        )
                    }
                }
                if (showStatusLine) {
                    Text(
                        text = statusText,
                        fontSize = statusFontSp.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = textColor.copy(alpha = 0.82f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                    )
                }
            }
        }
    }

    @Composable
    fun BatteryBodyBox(bodyModifier: Modifier) {
        Box(
            modifier = bodyModifier
                .panelTopRim(enabled = palette.topRimEnabled, shape = bodyShape, baseColor = palette.rimBaseColor)
                .let { m ->
                    when {
                        palette.containerOutlineBrush != null ->
                            m.insideShapeBorder(palette.containerOutlineWidth, palette.containerOutlineBrush, bodyShape)
                        palette.containerOutlineColor != null ->
                            m.insideShapeBorder(palette.containerOutlineWidth, palette.containerOutlineColor, bodyShape)
                        else -> m
                    }
                }
                .clip(bodyShape)
                .let { m ->
                    if (palette.containerBrush != null) m.background(palette.containerBrush)
                    else m.background(palette.containerBg)
                }
                .panelTopRimBackground(enabled = palette.topRimEnabled, baseColor = palette.rimBaseColor),
            contentAlignment = Alignment.Center
        ) {
            if (compElements.showIndicator) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    if (isVertical) {
                        val fillH = size.height * animatedFraction
                        if (fillH > 0f) {
                            drawRect(
                                color = fillTint,
                                topLeft = Offset(0f, size.height - fillH),
                                size = Size(size.width, fillH)
                            )
                        }
                    } else {
                        val fillW = size.width * animatedFraction
                        if (fillW > 0f) {
                            drawRect(
                                color = fillTint,
                                topLeft = Offset.Zero,
                                size = Size(fillW, size.height)
                            )
                        }
                    }
                }
            }

            // Base readout (visible on unfilled track region)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithContent {
                        if (!compElements.showIndicator) {
                            drawContent()
                        } else if (isVertical) {
                            val splitY = size.height * (1f - animatedFraction)
                            clipRect(bottom = splitY) { this@drawWithContent.drawContent() }
                        } else {
                            val splitX = size.width * animatedFraction
                            clipRect(left = splitX) { this@drawWithContent.drawContent() }
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                ReadoutLayer(textColor = onTrackTextColor)
            }

            // Inverted contrast readout (visible strictly over filled charge region)
            if (compElements.showIndicator && animatedFraction > 0.001f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawWithContent {
                            if (isVertical) {
                                val splitY = size.height * (1f - animatedFraction)
                                clipRect(top = splitY) { this@drawWithContent.drawContent() }
                            } else {
                                val splitX = size.width * animatedFraction
                                clipRect(right = splitX) { this@drawWithContent.drawContent() }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    ReadoutLayer(textColor = onFillTextColor)
                }
            }
        }
    }

    val capThickness = (minSide * 0.085f).coerceIn(4.dp, 8.dp)
    val capGap = 3.dp
    if (isVertical) {
        val capWidth = (boxMaxWidth * 0.36f).coerceIn(16.dp, 34.dp)
        Column(
            modifier = modifier
                .fillMaxWidth()
                .height(effectiveBatteryHeight)
                .testTag("battery_gauge_layout_$BATTERY_COMPLICATION_CLASSIC_PILL_ID"),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(capGap)
        ) {
            Box(
                modifier = Modifier
                    .width(capWidth)
                    .height(capThickness)
                    .clip(RoundedCornerShape(topStart = capThickness, topEnd = capThickness, bottomStart = 2.dp, bottomEnd = 2.dp))
                    .background(capColor)
            )
            BatteryBodyBox(
                bodyModifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )
        }
    } else {
        val capHeight = (effectiveBatteryHeight * 0.36f).coerceIn(10.dp, 36.dp)
        Row(
            modifier = modifier
                .fillMaxWidth()
                .height(effectiveBatteryHeight)
                .testTag("battery_gauge_layout_$BATTERY_COMPLICATION_CLASSIC_PILL_ID"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(capGap)
        ) {
            BatteryBodyBox(
                bodyModifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
            Box(
                modifier = Modifier
                    .width(capThickness)
                    .height(capHeight)
                    .clip(RoundedCornerShape(topStart = 2.dp, bottomStart = 2.dp, topEnd = capThickness, bottomEnd = capThickness))
                    .background(capColor)
            )
        }
    }
}

/**
 * Custom-size Battery Complication Tile rendering either the classic full-bleed Android 16 Battery
 * complication style or any of the 44 Battery Header Chooser styles ([BatteryIndicatorStyle])
 * across 2x1, 1x2, 2x2, and larger footprints with automatic vertical orientation and full tile theming.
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
    @Suppress("UNUSED_PARAMETER") batteryCornerDp: Float = PanelPreferences.DEFAULT_BATTERY_COMPLICATION_CORNER_DP,
    onClick: () -> Unit = {},
    onLongClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val isDark = LocalIsDarkTheme.current
    val clampedPct = batteryPct.coerceIn(0, 100)

    val styleSelection = remember(largeTileStyle) {
        resolveBatteryComplicationStyle(largeTileStyle, null)
    }
    val batteryHeightScale = remember(largeTileStyle) {
        resolveBatteryInsideHeightScale(largeTileStyle, null)
    }
    val compElements = remember(largeTileStyle) {
        resolveComplicationElementsConfig(largeTileStyle, null)
    }

    val palette = rememberBatteryComplicationPalette(
        batteryPct = clampedPct,
        isCharging = isCharging,
        isBatterySaver = isBatterySaver,
        largeTileStyle = largeTileStyle,
        accentColor = accentColor,
        inactiveTrackColor = inactiveTrackColor,
        isDark = isDark
    )

    val outerCorner = cornerDp.coerceIn(0f, PanelPreferences.MAX_TILE_CORNER_DP)
    val outerShape = RoundedCornerShape(outerCorner.dp)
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

    when (styleSelection) {
        is BatteryComplicationStyleSelection.ClassicAndroid16Pill -> {
            BoxWithConstraints(
                modifier = modifier
                    .semantics { contentDescription = semanticsDesc }
                    .then(clickModifier)
                    .testTag(if (isVertical) "battery_1x2_complication_tile" else "battery_2x1_complication_tile"),
                contentAlignment = Alignment.Center
            ) {
                val effectiveVertical = isVertical || (maxHeight > maxWidth * 1.22f)
                ClassicAndroid16BatteryContent(
                    batteryPct = clampedPct,
                    isCharging = isCharging,
                    isBatterySaver = isBatterySaver,
                    isVertical = effectiveVertical,
                    outerCornerDp = outerCorner,
                    palette = palette,
                    compElements = compElements,
                    statusText = statusText,
                    boxMaxWidth = maxWidth,
                    boxMaxHeight = maxHeight,
                    heightScale = batteryHeightScale
                )
            }
        }

        is BatteryComplicationStyleSelection.HeaderIndicator -> {
            val indicatorStyle = styleSelection.style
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
                val effectiveVertical = isVertical || (boxMaxHeight > boxMaxWidth * 1.22f)
                val padH = (boxMaxWidth * 0.08f).coerceIn(6.dp, 16.dp)
                val padV = (boxMaxHeight * 0.08f).coerceIn(6.dp, 14.dp)
                val showStatusLine = !effectiveVertical && boxMaxHeight >= 96.dp && (compElements.showTitle || compElements.showSecondaryMeta)
                val statusReserveDp = if (showStatusLine) 20f else 0f
                val availW = (boxMaxWidth - padH * 2).value.coerceAtLeast(36f)
                val availH = ((boxMaxHeight - padV * 2).value - statusReserveDp).coerceAtLeast(24f)

                val (refW, refH) = remember(indicatorStyle, compElements.showValue, effectiveVertical) {
                    if (effectiveVertical) {
                        verticalIndicatorReferenceBoxDp(indicatorStyle, compElements.showValue)
                    } else {
                        indicatorReferenceBoxDp(indicatorStyle, compElements.showValue)
                    }
                }
                val fitScale = minOf(availW / refW, availH / refH) * 0.88f * compElements.innerScale
                val resolvedScale = fitScale.coerceIn(0.68f, 2.85f)
                val heightCap = if (refH > 0f && resolvedScale > 0f) {
                    (availH / (refH * resolvedScale * 0.72f)).coerceIn(
                        1.0f,
                        LargeTileCustomStyle.MAX_BATTERY_INSIDE_HEIGHT_SCALE
                    )
                } else {
                    LargeTileCustomStyle.MAX_BATTERY_INSIDE_HEIGHT_SCALE
                }
                val widthCap = if (indicatorStyle.category == BatteryIndicatorCategory.RINGS && refW > 0f && resolvedScale > 0f) {
                    (availW / (refW * resolvedScale * 0.85f)).coerceIn(
                        1.0f,
                        LargeTileCustomStyle.MAX_BATTERY_INSIDE_HEIGHT_SCALE
                    )
                } else {
                    LargeTileCustomStyle.MAX_BATTERY_INSIDE_HEIGHT_SCALE
                }
                val effectiveIndicatorHeightScale = batteryHeightScale.coerceIn(
                    LargeTileCustomStyle.MIN_BATTERY_INSIDE_HEIGHT_SCALE,
                    minOf(heightCap, widthCap)
                )

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = padH, vertical = padV)
                        .testTag("battery_gauge_layout_${indicatorStyle.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    if (effectiveVertical) {
                        VerticalBatteryIndicatorDisplay(
                            percentage = clampedPct,
                            isCharging = isCharging,
                            style = indicatorStyle,
                            contentColor = palette.indicatorContentColor,
                            accentColor = palette.indicatorAccentColor,
                            onAccentColor = palette.indicatorOnAccentColor,
                            chargingColor = palette.indicatorChargingColor,
                            lowColor = palette.indicatorLowColor,
                            showPercentage = compElements.showValue,
                            sizeScale = resolvedScale,
                            maxScale = 2.85f,
                            heightScale = effectiveIndicatorHeightScale,
                            baseFontSize = 12.sp,
                            baseFontWeight = FontWeight.Bold,
                            iconFirst = compElements.flipArrangement
                        )
                    } else if (showStatusLine) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically)
                        ) {
                            if (compElements.flipArrangement) {
                                Text(
                                    text = statusText,
                                    fontSize = (11f * compElements.innerScale).coerceIn(9.5f, 15f).sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.statusTextColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center,
                                    style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                                )
                            }
                            BatteryIndicatorDisplay(
                                percentage = clampedPct,
                                isCharging = isCharging,
                                style = indicatorStyle,
                                contentColor = palette.indicatorContentColor,
                                accentColor = palette.indicatorAccentColor,
                                onAccentColor = palette.indicatorOnAccentColor,
                                chargingColor = palette.indicatorChargingColor,
                                lowColor = palette.indicatorLowColor,
                                showPercentage = compElements.showValue,
                                sizeScale = resolvedScale,
                                maxScale = 2.85f,
                                heightScale = effectiveIndicatorHeightScale,
                                baseFontSize = 12.sp,
                                baseFontWeight = FontWeight.Bold,
                                iconFirst = compElements.flipArrangement
                            )
                            if (!compElements.flipArrangement) {
                                Text(
                                    text = statusText,
                                    fontSize = (11f * compElements.innerScale).coerceIn(9.5f, 15f).sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.statusTextColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center,
                                    style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                                )
                            }
                        }
                    } else {
                        BatteryIndicatorDisplay(
                            percentage = clampedPct,
                            isCharging = isCharging,
                            style = indicatorStyle,
                            contentColor = palette.indicatorContentColor,
                            accentColor = palette.indicatorAccentColor,
                            onAccentColor = palette.indicatorOnAccentColor,
                            chargingColor = palette.indicatorChargingColor,
                            lowColor = palette.indicatorLowColor,
                            showPercentage = compElements.showValue,
                            sizeScale = resolvedScale,
                            maxScale = 2.85f,
                            heightScale = effectiveIndicatorHeightScale,
                            baseFontSize = 12.sp,
                            baseFontWeight = FontWeight.Bold,
                            iconFirst = compElements.flipArrangement
                        )
                    }
                }
            }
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
 * Grid-cell wrapper for custom-sized Battery Complication widgets (2x1, 1x2, 2x2, etc.),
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
