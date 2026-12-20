package com.example.ui.overlay

import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.foundation.layout.BoxWithConstraintsScope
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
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
import com.example.model.LargeTileCustomStyle
import com.example.model.LargeTileStylePreset
import com.example.model.QsTileModel
import com.example.ui.shape.insideShapeBorder
import com.example.ui.shape.panelTopRim
import com.example.ui.shape.panelTopRimBackground
import com.example.ui.theme.LocalIsDarkTheme

enum class ComplicationWidgetLayoutMode {
    HORIZONTAL,
    VERTICAL,
    EXPANDED
}

fun resolveComplicationWidgetLayoutMode(colSpan: Int, rowSpan: Int): ComplicationWidgetLayoutMode =
    when {
        colSpan <= 1 && rowSpan >= 2 -> ComplicationWidgetLayoutMode.VERTICAL
        colSpan >= 2 && rowSpan <= 1 -> ComplicationWidgetLayoutMode.HORIZONTAL
        else -> ComplicationWidgetLayoutMode.EXPANDED
    }

data class ComplicationWidgetPalette(
    val containerBg: Color,
    val containerBrush: Brush?,
    val containerOutlineColor: Color?,
    val containerOutlineBrush: Brush?,
    val containerOutlineWidth: Dp,
    val topRimEnabled: Boolean,
    val rimBaseColor: Color,
    val primaryFill: Color,
    val trackFill: Color,
    val iconContainerBg: Color,
    val titleColor: Color,
    val subtitleColor: Color,
    val onFillColor: Color
)

@Composable
fun rememberComplicationWidgetPalette(
    accentColor: Color,
    inactiveTrackColor: Color,
    largeTileStyle: LargeTileCustomStyle?,
    isDark: Boolean,
    isActive: Boolean = false,
    semanticAccentOverride: Color? = null
): ComplicationWidgetPalette {
    val scheme = MaterialTheme.colorScheme
    val scope = currentEffectiveTileStylingScope()
    val isQqsSurface = scope == TileStylingScope.QQS
    val isLandscapeQs = scope == TileStylingScope.LANDSCAPE_QS
    val qqsGlobal by PanelPreferences.qqsGlobalTileSettings.collectAsState()
    val qsLandscapeLayout by PanelPreferences.qsLandscapeLayout.collectAsState()
    val qsTileOutlineEnabled by PanelPreferences.tileOutlineEnabled.collectAsState()
    val qsTileOutlineThicknessDp by PanelPreferences.tileOutlineThicknessDp.collectAsState()
    val qsShowQsTileGradient by PanelPreferences.showQsTileGradient.collectAsState()
    val qsEnableTileTopRim by PanelPreferences.enableTileTopRim.collectAsState()
    val tileOutlineEnabled = when {
        isQqsSurface -> qqsGlobal.tileOutlineEnabled
        isLandscapeQs -> qsLandscapeLayout.globalSettings.tileOutlineEnabled
        else -> qsTileOutlineEnabled
    }
    val tileOutlineThicknessDp = when {
        isQqsSurface -> qqsGlobal.tileOutlineThicknessDp
        isLandscapeQs -> qsLandscapeLayout.globalSettings.tileOutlineThicknessDp
        else -> qsTileOutlineThicknessDp
    }
    val showQsTileGradient = when {
        isQqsSurface -> qqsGlobal.showTileGradient
        isLandscapeQs -> qsLandscapeLayout.globalSettings.showTileGradient
        else -> qsShowQsTileGradient
    }
    val enableTileTopRim = when {
        isQqsSurface -> qqsGlobal.enableTileTopRim
        isLandscapeQs -> qsLandscapeLayout.globalSettings.enableTileTopRim
        else -> qsEnableTileTopRim
    }

    val preset = largeTileStyle?.preset ?: LargeTileStylePreset.DEFAULT
    val isEffectiveOutline = tileOutlineEnabled || preset == LargeTileStylePreset.OUTLINE
    val useAnyGradient = showQsTileGradient || preset == LargeTileStylePreset.GRADIENT
    val effectiveTopRim = (largeTileStyle?.topRimOverride ?: enableTileTopRim) && !isEffectiveOutline

    val rawAccent = largeTileStyle?.customAccentArgb?.let { Color(it) }
        ?: semanticAccentOverride
        ?: when (preset) {
            LargeTileStylePreset.SECONDARY -> scheme.secondary
            LargeTileStylePreset.TERTIARY -> scheme.tertiary
            LargeTileStylePreset.CONTRAST -> if (isDark) Color(0xFFF3F4F6) else Color(0xFF18181B)
            else -> accentColor
        }

    val primaryFill by animateColorAsState(
        targetValue = rawAccent,
        animationSpec = tween(240),
        label = "compWidgetPrimary"
    )

    val isSolidGradient = !isEffectiveOutline && useAnyGradient
    val containerBg = when {
        isEffectiveOutline -> Color.Transparent
        isSolidGradient -> Color.Transparent
        preset == LargeTileStylePreset.TONAL -> primaryFill.copy(alpha = if (isDark) 0.22f else 0.14f)
        preset == LargeTileStylePreset.GLASS -> primaryFill.copy(alpha = 0.16f)
        preset == LargeTileStylePreset.CONTRAST -> if (isDark) Color(0xFF18181B) else Color(0xFFF4F4F5)
        else -> inactiveTrackColor
    }

    val containerBrush = if (isSolidGradient) {
        Brush.linearGradient(listOf(primaryFill, scheme.tertiary))
    } else null

    val containerOutlineBrush = if (
        isEffectiveOutline &&
        useAnyGradient &&
        (isActive || preset == LargeTileStylePreset.GRADIENT || preset == LargeTileStylePreset.OUTLINE)
    ) {
        Brush.linearGradient(listOf(primaryFill, scheme.tertiary))
    } else null

    val containerOutlineColor = if (containerOutlineBrush != null) {
        null
    } else if (isEffectiveOutline) {
        when {
            preset == LargeTileStylePreset.OUTLINE -> primaryFill.copy(alpha = 0.85f)
            isActive -> primaryFill
            else -> inactiveTrackColor
        }
    } else {
        when (preset) {
            LargeTileStylePreset.GLASS -> (if (isDark) Color.White else Color.Black).copy(alpha = 0.24f)
            LargeTileStylePreset.TONAL -> primaryFill.copy(alpha = 0.28f)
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
        isSolidGradient -> primaryFill
        else -> containerBg
    }

    val avgGradLuminance = (primaryFill.luminance() + scheme.tertiary.luminance()) * 0.5f
    val onGradientFg = if (avgGradLuminance > 0.33f) Color(0xFF101318) else Color.White
    val onGradientBtnContent = if (onGradientFg == Color.White) {
        if (!com.example.ui.theme.isLightTileAccentColor(primaryFill)) primaryFill else Color(0xFF101318)
    } else {
        Color.White
    }

    val isContrast = preset == LargeTileStylePreset.CONTRAST
    val titleColor = when {
        isSolidGradient -> onGradientFg
        isContrast && isDark -> Color(0xFFF4F4F5)
        isContrast -> Color(0xFF18181B)
        else -> scheme.onSurface
    }
    val subtitleColor = when {
        isSolidGradient -> onGradientFg.copy(alpha = 0.82f)
        isContrast && isDark -> Color(0xFFA1A1AA)
        isContrast -> Color(0xFF52525B)
        else -> scheme.onSurfaceVariant
    }
    val effectivePrimaryFill = if (isSolidGradient) onGradientFg else primaryFill
    val trackFill = if (isSolidGradient) {
        onGradientFg.copy(alpha = 0.28f)
    } else {
        primaryFill.copy(alpha = if (isDark) 0.22f else 0.16f)
    }
    val iconContainerBg = if (isSolidGradient) {
        onGradientFg.copy(alpha = 0.22f)
    } else {
        primaryFill.copy(alpha = if (isDark) 0.24f else 0.16f)
    }
    val onFillColor = when {
        isSolidGradient -> onGradientBtnContent
        com.example.ui.theme.isLightTileAccentColor(primaryFill) -> Color(0xFF101318)
        else -> Color.White
    }

    return ComplicationWidgetPalette(
        containerBg = containerBg,
        containerBrush = containerBrush,
        containerOutlineColor = containerOutlineColor,
        containerOutlineBrush = containerOutlineBrush,
        containerOutlineWidth = containerOutlineWidth,
        topRimEnabled = effectiveTopRim,
        rimBaseColor = rimBaseColor,
        primaryFill = effectivePrimaryFill,
        trackFill = trackFill,
        iconContainerBg = iconContainerBg,
        titleColor = titleColor,
        subtitleColor = subtitleColor,
        onFillColor = onFillColor
    )
}

/**
 * Tile-authentic styling tokens for individual quadrant slots inside the 4-Slot Tile Grid
 * and App Launcher complications (Split Quadrants style), matching regular Quick Settings tiles
 * (`CircularQsTile`) 1:1 across active/inactive/unavailable states, global/per-tile presets
 * (Default, Secondary, Tertiary, Tonal, Glass, Contrast, Outline, Gradient), custom element
 * colors, tile outline thickness, tile top rim, and Oreo/Marshmallow legacy flat mode.
 */
data class SplitQuadrantSlotStyle(
    val backgroundColor: Color,
    val backgroundBrush: Brush?,
    val contentColor: Color,
    val outlineColor: Color?,
    val outlineBrush: Brush?,
    val outlineWidth: Dp,
    val topRimEnabled: Boolean,
    val rimBaseColor: Color,
    val iconContainerBg: Color,
    val primaryAccent: Color,
    val renderShapeBg: Boolean = true,
    val primaryThemeColor: Color = primaryAccent,
    val tertiaryThemeColor: Color = primaryAccent
)

@Composable
fun rememberSplitQuadrantSlotStyle(
    state: com.example.model.TileState,
    accentColor: Color,
    inactiveTrackColor: Color,
    largeTileStyle: LargeTileCustomStyle?,
    isDark: Boolean,
    isEmptySlot: Boolean = false
): SplitQuadrantSlotStyle {
    val scheme = MaterialTheme.colorScheme
    val scope = currentEffectiveTileStylingScope()
    val isQqsSurface = scope == TileStylingScope.QQS
    val isLandscapeQs = scope == TileStylingScope.LANDSCAPE_QS
    val qqsGlobal by PanelPreferences.qqsGlobalTileSettings.collectAsState()
    val qsLandscapeLayout by PanelPreferences.qsLandscapeLayout.collectAsState()
    val qsTileOutlineEnabled by PanelPreferences.tileOutlineEnabled.collectAsState()
    val qsTileOutlineThicknessDp by PanelPreferences.tileOutlineThicknessDp.collectAsState()
    val qsShowQsTileGradient by PanelPreferences.showQsTileGradient.collectAsState()
    val qsEnableTileTopRim by PanelPreferences.enableTileTopRim.collectAsState()
    val qsGlobalTileStyle by PanelPreferences.globalTileStyle.collectAsState()
    val isAndroidOreoStyle by PanelPreferences.isAndroidOreoStyle.collectAsState()
    val isAndroidMarshmallowStyle by PanelPreferences.isAndroidMarshmallowStyle.collectAsState()
    val enableLegacyTileShapes by PanelPreferences.enableLegacyTileShapes.collectAsState()

    val renderShapeBg = (!isAndroidOreoStyle && !isAndroidMarshmallowStyle) || enableLegacyTileShapes

    val tileOutlineEnabled = when {
        isQqsSurface -> qqsGlobal.tileOutlineEnabled
        isLandscapeQs -> qsLandscapeLayout.globalSettings.tileOutlineEnabled
        else -> qsTileOutlineEnabled
    }
    val tileOutlineThicknessDp = when {
        isQqsSurface -> qqsGlobal.tileOutlineThicknessDp
        isLandscapeQs -> qsLandscapeLayout.globalSettings.tileOutlineThicknessDp
        else -> qsTileOutlineThicknessDp
    }
    val showQsTileGradient = when {
        isQqsSurface -> qqsGlobal.showTileGradient
        isLandscapeQs -> qsLandscapeLayout.globalSettings.showTileGradient
        else -> qsShowQsTileGradient
    }
    val enableTileTopRim = when {
        isQqsSurface -> qqsGlobal.enableTileTopRim
        isLandscapeQs -> qsLandscapeLayout.globalSettings.enableTileTopRim
        else -> qsEnableTileTopRim
    }
    val globalTileStyle = when {
        isQqsSurface -> qqsGlobal.globalTileStyle
        isLandscapeQs -> qsLandscapeLayout.globalSettings.globalTileStyle
        else -> qsGlobalTileStyle
    }

    // Merge per-tile overrides on top of global tile style field-by-field so per-tile
    // complication inside overrides (e.g. compShowTitle) never wipe out the global preset/accent.
    val preset = when {
        largeTileStyle != null && largeTileStyle.preset != LargeTileStylePreset.DEFAULT -> largeTileStyle.preset
        else -> globalTileStyle.preset
    }
    val effectiveCustomAccentArgb = largeTileStyle?.customAccentArgb ?: globalTileStyle.customAccentArgb
    val effectiveTopRimOverride = largeTileStyle?.topRimOverride ?: globalTileStyle.topRimOverride

    val isInactiveTilesCustomized = PanelPreferences.getInactiveTilesUseCustom(isDark).collectAsState().value ||
        PanelPreferences.getInactiveTilesColorMode(isDark).collectAsState().value != com.example.data.ComplicationArcMonetMode.DEFAULT ||
        PanelPreferences.getInactiveTilesHue(isDark).collectAsState().value != 0f ||
        PanelPreferences.getInactiveTilesSat(isDark).collectAsState().value != 1f ||
        PanelPreferences.getInactiveTilesVal(isDark).collectAsState().value != 1f
    val inactiveOnTileColor = com.example.ui.theme.getInactiveTilesOnElementColor(isDark)
    val onPrimaryColor = com.example.ui.theme.getQsTilesOnElementColor(isDark)

    val styledPrimaryColor = effectiveCustomAccentArgb?.let { Color(it) } ?: when (preset) {
        LargeTileStylePreset.SECONDARY -> scheme.secondary
        LargeTileStylePreset.TERTIARY -> scheme.tertiary
        else -> accentColor
    }

    val styledOnPrimaryColor = if (effectiveCustomAccentArgb != null) {
        com.example.ui.theme.resolveOnTileAccentColor(styledPrimaryColor)
    } else when (preset) {
        LargeTileStylePreset.SECONDARY -> scheme.onSecondary
        LargeTileStylePreset.TERTIARY -> scheme.onTertiary
        else -> onPrimaryColor
    }

    val useLargeGradient = preset == LargeTileStylePreset.GRADIENT
    val useAnyGradient = showQsTileGradient || useLargeGradient
    val isEffectiveOutline = tileOutlineEnabled || preset == LargeTileStylePreset.OUTLINE
    val effectiveTopRim = (effectiveTopRimOverride ?: enableTileTopRim) && renderShapeBg

    val primaryThemeColor = if (effectiveCustomAccentArgb != null) styledPrimaryColor else scheme.primary
    val tertiaryThemeColor = scheme.tertiary
    val tileGradientBrush = remember(primaryThemeColor, tertiaryThemeColor) {
        Brush.linearGradient(
            colors = listOf(primaryThemeColor, tertiaryThemeColor),
            start = Offset.Zero,
            end = Offset.Infinite
        )
    }
    val avgGradientLuminance = (primaryThemeColor.luminance() + tertiaryThemeColor.luminance()) * 0.5f
    val isLightGradientFill = avgGradientLuminance > 0.33f ||
        (effectiveCustomAccentArgb != null &&
            com.example.ui.theme.isLightTileAccentColor(styledPrimaryColor) &&
            tertiaryThemeColor.luminance() > 0.20f)

    val effectiveState = if (isEmptySlot) com.example.model.TileState.INACTIVE else state
    val isActive = effectiveState == com.example.model.TileState.ACTIVE

    val disabledGrayTint = (if (isDark) Color(0xFF9E9E9E) else Color(0xFF757575)).copy(alpha = 0.50f)
    val unavailableBg = (if (isDark) Color(0xFF555555) else Color(0xFFBDBDBD)).copy(alpha = 0.35f)
    val inactiveText = if (!isEffectiveOutline && isInactiveTilesCustomized) {
        inactiveOnTileColor
    } else if (isDark) {
        Color.White.copy(alpha = 0.90f)
    } else {
        Color(0xFF1E293B)
    }
    val effectiveOutlineWidth = if (isEffectiveOutline) {
        tileOutlineThicknessDp.coerceIn(0.5f, 6.0f).dp
    } else {
        1.dp
    }

    val useFilledGradient = renderShapeBg && !isEffectiveOutline && isActive && useAnyGradient

    val rawBg = when {
        !renderShapeBg -> Color.Transparent
        isEffectiveOutline -> Color.Transparent
        useFilledGradient -> Color.Transparent
        preset == LargeTileStylePreset.TONAL -> when (effectiveState) {
            com.example.model.TileState.ACTIVE -> styledPrimaryColor.copy(alpha = if (isDark) 0.34f else 0.22f)
            com.example.model.TileState.INACTIVE -> inactiveTrackColor.copy(alpha = 0.72f)
            com.example.model.TileState.UNAVAILABLE -> unavailableBg
        }
        preset == LargeTileStylePreset.GLASS -> when (effectiveState) {
            com.example.model.TileState.ACTIVE -> styledPrimaryColor.copy(alpha = 0.24f)
            com.example.model.TileState.INACTIVE -> (if (isDark) Color.White else Color.Black).copy(alpha = 0.12f)
            com.example.model.TileState.UNAVAILABLE -> unavailableBg
        }
        preset == LargeTileStylePreset.CONTRAST -> when (effectiveState) {
            com.example.model.TileState.ACTIVE -> if (isDark) Color(0xFFF3F4F6) else Color(0xFF18181B)
            com.example.model.TileState.INACTIVE -> if (isDark) Color(0xFF27272A) else Color(0xFFE4E4E7)
            com.example.model.TileState.UNAVAILABLE -> unavailableBg
        }
        else -> when (effectiveState) {
            com.example.model.TileState.ACTIVE -> styledPrimaryColor
            com.example.model.TileState.INACTIVE -> inactiveTrackColor
            com.example.model.TileState.UNAVAILABLE -> unavailableBg
        }
    }

    val tonalOrGlassActiveFg = when {
        isDark -> Color.White
        com.example.ui.theme.isLightTileAccentColor(styledPrimaryColor) -> Color(0xFF111827)
        else -> styledPrimaryColor
    }
    val solidActiveFg = if (useAnyGradient && isLightGradientFill) {
        Color(0xFF111827)
    } else if (useAnyGradient && effectiveCustomAccentArgb == null) {
        if (isLightGradientFill) Color(0xFF111827) else Color.White
    } else {
        styledOnPrimaryColor
    }

    val baseContent = when {
        !renderShapeBg -> {
            val legacyInactiveFg = if (isInactiveTilesCustomized) {
                inactiveTrackColor
            } else if (isDark) {
                Color(0xFFCCCCCC)
            } else {
                Color(0xFF555555)
            }
            when (effectiveState) {
                com.example.model.TileState.ACTIVE -> styledPrimaryColor
                com.example.model.TileState.INACTIVE -> legacyInactiveFg
                com.example.model.TileState.UNAVAILABLE -> disabledGrayTint
            }
        }
        isEffectiveOutline -> when (effectiveState) {
            com.example.model.TileState.ACTIVE -> styledPrimaryColor
            com.example.model.TileState.INACTIVE -> inactiveText
            com.example.model.TileState.UNAVAILABLE -> disabledGrayTint
        }
        preset == LargeTileStylePreset.TONAL -> when (effectiveState) {
            com.example.model.TileState.ACTIVE -> tonalOrGlassActiveFg
            com.example.model.TileState.INACTIVE -> inactiveText
            com.example.model.TileState.UNAVAILABLE -> disabledGrayTint
        }
        preset == LargeTileStylePreset.GLASS -> when (effectiveState) {
            com.example.model.TileState.ACTIVE -> tonalOrGlassActiveFg
            com.example.model.TileState.INACTIVE -> if (isDark) Color.White.copy(alpha = 0.88f) else Color(0xFF1E293B)
            com.example.model.TileState.UNAVAILABLE -> disabledGrayTint
        }
        preset == LargeTileStylePreset.CONTRAST -> when (effectiveState) {
            com.example.model.TileState.ACTIVE -> if (isDark) Color(0xFF111827) else Color(0xFFF9FAFB)
            com.example.model.TileState.INACTIVE -> if (isDark) Color(0xFFF4F4F5) else Color(0xFF18181B)
            com.example.model.TileState.UNAVAILABLE -> disabledGrayTint
        }
        else -> when (effectiveState) {
            com.example.model.TileState.ACTIVE -> solidActiveFg
            com.example.model.TileState.INACTIVE -> inactiveText
            com.example.model.TileState.UNAVAILABLE -> disabledGrayTint
        }
    }
    val rawContent = if (isEmptySlot) {
        baseContent.copy(alpha = baseContent.alpha * 0.68f)
    } else {
        baseContent
    }

    val animatedBg by animateColorAsState(
        targetValue = rawBg,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "splitQuadrantBg"
    )
    val animatedContent by animateColorAsState(
        targetValue = rawContent,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "splitQuadrantContent"
    )

    val outlineBrush = if (renderShapeBg && isEffectiveOutline && isActive && useAnyGradient) {
        tileGradientBrush
    } else {
        null
    }
    val outlineColor = when {
        !renderShapeBg -> null
        outlineBrush != null -> null
        isEffectiveOutline -> when (effectiveState) {
            com.example.model.TileState.ACTIVE -> styledPrimaryColor
            com.example.model.TileState.UNAVAILABLE -> (if (isDark) Color(0xFF8E918F) else Color(0xFF9E9E9E)).copy(alpha = 0.38f)
            com.example.model.TileState.INACTIVE -> inactiveTrackColor
        }
        preset == LargeTileStylePreset.TONAL -> styledPrimaryColor.copy(alpha = 0.35f)
        preset == LargeTileStylePreset.GLASS -> (if (isDark) Color.White else Color.Black).copy(alpha = 0.28f)
        else -> null
    }
    val rimBaseColor = when {
        isEffectiveOutline -> Color.Transparent
        useFilledGradient -> primaryThemeColor
        else -> animatedBg
    }
    val iconContainerBg = if (useFilledGradient) {
        solidActiveFg.copy(alpha = 0.22f)
    } else {
        styledPrimaryColor.copy(alpha = if (isDark) 0.24f else 0.16f)
    }

    return SplitQuadrantSlotStyle(
        backgroundColor = animatedBg,
        backgroundBrush = if (useFilledGradient) tileGradientBrush else null,
        contentColor = animatedContent,
        outlineColor = outlineColor,
        outlineBrush = outlineBrush,
        outlineWidth = effectiveOutlineWidth,
        topRimEnabled = effectiveTopRim,
        rimBaseColor = rimBaseColor,
        iconContainerBg = iconContainerBg,
        primaryAccent = if (useFilledGradient) solidActiveFg else styledPrimaryColor,
        renderShapeBg = renderShapeBg,
        primaryThemeColor = primaryThemeColor,
        tertiaryThemeColor = tertiaryThemeColor
    )
}

internal data class SplitQuadrantIconBackdropConfig(
    val enabled: Boolean,
    val shape: Shape,
    val style: com.example.model.TileIconBgStyle
)

@Composable
internal fun rememberSplitQuadrantIconBackdropConfig(tileId: String): SplitQuadrantIconBackdropConfig {
    val scope = currentEffectiveTileStylingScope()
    val useQqsGlobalStyling = scope == TileStylingScope.QQS
    val useLandscapeQsStyling = scope == TileStylingScope.LANDSCAPE_QS
    val experimentalAdvancedEditMode by PanelPreferences.experimentalAdvancedEditMode.collectAsState()
    val allowAdvancedOrQqs = experimentalAdvancedEditMode || useQqsGlobalStyling || useLandscapeQsStyling
    val qqsGlobal by PanelPreferences.qqsGlobalTileSettings.collectAsState()
    val qsLandscapeLayout by PanelPreferences.qsLandscapeLayout.collectAsState()
    val landscapeGlobals = qsLandscapeLayout.globalSettings
    val qsTileInsideStyles by PanelPreferences.tileInsideStyles.collectAsState()
    val qqsTileInsideStylesMap by PanelPreferences.qqsTileInsideStyles.collectAsState()
    val tileInsideStyles = when {
        useQqsGlobalStyling -> qqsTileInsideStylesMap
        useLandscapeQsStyling -> qsLandscapeLayout.tileInsideStyles
        else -> qsTileInsideStyles
    }
    val perTileInside = if (allowAdvancedOrQqs) tileInsideStyles[tileId]?.takeIf { !it.isDefault } else null

    val qsTileIconBgEnabled by PanelPreferences.tileIconBgEnabled.collectAsState()
    val qsTileIconBgUseRounded by PanelPreferences.tileIconBgUseRounded.collectAsState()
    val qsTileIconBgCornerDp by PanelPreferences.tileIconBgCornerDp.collectAsState()
    val qsTileIconBgShapeId by PanelPreferences.tileIconBgShapeId.collectAsState()
    val qsTileIconBgStyle by PanelPreferences.tileIconBgStyle.collectAsState()

    val globalEnabled = when {
        useQqsGlobalStyling -> qqsGlobal.iconBgEnabled
        useLandscapeQsStyling -> landscapeGlobals.iconBgEnabled
        else -> qsTileIconBgEnabled
    }
    val globalUseRounded = when {
        useQqsGlobalStyling -> qqsGlobal.iconBgUseRounded
        useLandscapeQsStyling -> landscapeGlobals.iconBgUseRounded
        else -> qsTileIconBgUseRounded
    }
    val globalCornerDp = when {
        useQqsGlobalStyling -> qqsGlobal.iconBgCornerDp
        useLandscapeQsStyling -> landscapeGlobals.iconBgCornerDp
        else -> qsTileIconBgCornerDp
    }
    val globalShapeId = when {
        useQqsGlobalStyling -> qqsGlobal.iconBgShapeId
        useLandscapeQsStyling -> landscapeGlobals.iconBgShapeId
        else -> qsTileIconBgShapeId
    }
    val globalStyle = when {
        useQqsGlobalStyling -> qqsGlobal.iconBgStyle
        useLandscapeQsStyling -> landscapeGlobals.iconBgStyle
        else -> qsTileIconBgStyle
    }

    val enabled = allowAdvancedOrQqs && (perTileInside?.iconBgEnabled ?: globalEnabled)
    val useRounded = perTileInside?.iconBgUseRounded ?: globalUseRounded
    val cornerDp = (perTileInside?.iconBgCornerDp ?: globalCornerDp).coerceIn(0f, 28f)
    val shapeId = perTileInside?.iconBgShapeId?.takeIf { it.isNotBlank() } ?: globalShapeId
    val style = if (allowAdvancedOrQqs) (perTileInside?.iconBgStyle ?: globalStyle) else com.example.model.TileIconBgStyle.SOFT_TINTED
    val shape = remember(useRounded, cornerDp, shapeId) {
        if (useRounded) {
            RoundedCornerShape(cornerDp.dp)
        } else {
            com.example.ui.shape.QsShapeManager.getComposeShape(shapeId)
        }
    }
    return SplitQuadrantIconBackdropConfig(
        enabled = enabled,
        shape = shape,
        style = style
    )
}

@Composable
internal fun rememberSplitQuadrantOuterCornerDp(
    tileId: String,
    isActive: Boolean,
    fallbackCornerDp: Float
): Dp {
    val scope = currentEffectiveTileStylingScope()
    val useQqsGlobalStyling = scope == TileStylingScope.QQS
    val useLandscapeQsStyling = scope == TileStylingScope.LANDSCAPE_QS
    val qqsGlobal by PanelPreferences.qqsGlobalTileSettings.collectAsState()
    val qsLandscapeLayout by PanelPreferences.qsLandscapeLayout.collectAsState()
    val landscapeGlobals = qsLandscapeLayout.globalSettings
    val qsGlobalActive by PanelPreferences.globalTileActiveCornerDp.collectAsState()
    val qsGlobalInactive by PanelPreferences.globalTileInactiveCornerDp.collectAsState()
    val qsTileCornerStyles by PanelPreferences.tileCornerStyles.collectAsState()
    val qqsTileCornerStyles by PanelPreferences.qqsTileCornerStyles.collectAsState()

    val globalActiveCornerDp = when {
        useQqsGlobalStyling -> qqsGlobal.activeCornerDp
        useLandscapeQsStyling -> landscapeGlobals.activeCornerDp
        else -> qsGlobalActive
    }
    val globalInactiveCornerDp = when {
        useQqsGlobalStyling -> qqsGlobal.inactiveCornerDp
        useLandscapeQsStyling -> landscapeGlobals.inactiveCornerDp
        else -> qsGlobalInactive
    }
    val tileCornerStyles = when {
        useQqsGlobalStyling -> qqsTileCornerStyles
        useLandscapeQsStyling -> qsLandscapeLayout.tileCornerStyles
        else -> qsTileCornerStyles
    }
    val perTileCornerStyle = tileCornerStyles[tileId]
    val hasDistinctStateCorners = perTileCornerStyle != null ||
        kotlin.math.abs(globalActiveCornerDp - globalInactiveCornerDp) > 0.05f

    val targetCornerDp = if (hasDistinctStateCorners) {
        resolveEffectiveTileCornerDp(
            isActive = isActive,
            perTileCornerStyle = perTileCornerStyle,
            globalActiveCornerDp = globalActiveCornerDp,
            globalInactiveCornerDp = globalInactiveCornerDp
        )
    } else {
        fallbackCornerDp
    }.coerceIn(0f, PanelPreferences.MAX_TILE_CORNER_DP).dp

    val animatedCorner by animateDpAsState(
        targetValue = targetCornerDp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "splitQuadrantOuterCorner_$tileId"
    )
    return animatedCorner
}

@Composable
fun Modifier.splitQuadrantTileSurface(
    style: SplitQuadrantSlotStyle,
    shape: RoundedCornerShape
): Modifier = if (!style.renderShapeBg) {
    this
} else {
    this
        .panelTopRim(enabled = style.topRimEnabled, shape = shape, baseColor = style.rimBaseColor)
        .let { m ->
            when {
                style.outlineBrush != null -> m.insideShapeBorder(style.outlineWidth, style.outlineBrush, shape)
                style.outlineColor != null -> m.insideShapeBorder(style.outlineWidth, style.outlineColor, shape)
                else -> m
            }
        }
        .clip(shape)
        .let { m ->
            if (style.backgroundBrush != null) m.background(style.backgroundBrush)
            else m.background(style.backgroundColor)
        }
        .panelTopRimBackground(enabled = style.topRimEnabled, baseColor = style.rimBaseColor)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ComplicationWidgetCardSurface(
    palette: ComplicationWidgetPalette,
    cornerDp: Float,
    isInteractive: Boolean,
    semanticDescription: String,
    tag: String,
    onClick: () -> Unit = {},
    onLongClick: () -> Unit = {},
    useTransparentOuterSurface: Boolean = false,
    modifier: Modifier = Modifier,
    content: @Composable BoxWithConstraintsScope.() -> Unit
) {
    val view = LocalView.current
    val outerShape = RoundedCornerShape(cornerDp.coerceIn(0f, com.example.data.PanelPreferences.MAX_TILE_CORNER_DP).dp)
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

    val surfaceModifier = if (useTransparentOuterSurface) {
        Modifier.clip(outerShape)
    } else {
        Modifier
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
    }

    BoxWithConstraints(
        modifier = modifier
            .semantics { contentDescription = semanticDescription }
            .then(surfaceModifier)
            .then(clickModifier)
            .testTag(tag),
        contentAlignment = Alignment.Center,
        content = content
    )
}

fun computeComplicationOutsideLabelReserveDp(
    labelFontSizeSp: Float,
    subtitleFontSizeSp: Float,
    showOutsideLabel: Boolean,
    showOutsideSubtitle: Boolean,
    fontScale: Float = 1f,
    subtitleMaxLines: Int = 1,
    hasExtraMarshmallowOffset: Boolean = false
): Dp {
    if (!showOutsideLabel && !showOutsideSubtitle) return 0.dp
    val safeFontScale = fontScale.coerceIn(0.85f, 1.8f)
    val spacerDp = 4f
    val labelHeightDp = if (showOutsideLabel) {
        labelFontSizeSp * 1.24f * safeFontScale
    } else 0f
    val subtitleHeightDp = if (showOutsideSubtitle) {
        val lines = subtitleMaxLines.coerceIn(1, 2)
        (subtitleFontSizeSp * 1.24f * lines * safeFontScale) +
            if (hasExtraMarshmallowOffset) 1f else 0f
    } else 0f
    return (spacerDp + labelHeightDp + subtitleHeightDp + 3f).dp
}

val LocalForceHideTileOutsideLabels = androidx.compose.runtime.compositionLocalOf { false }

fun resolveComplicationCellShapeDimensions(
    tileWidth: Dp,
    tileHeight: Dp,
    shapeWidth: Dp,
    shapeHeight: Dp,
    showOutsideLabel: Boolean,
    labelReserveDp: Dp = 34.dp
): Pair<Dp, Dp> {
    val resolvedWidth = shapeWidth.coerceAtLeast(32.dp)
    val minShapeHeight = minOf(40.dp, (tileHeight - labelReserveDp).coerceAtLeast(24.dp))
    val resolvedHeight = if (showOutsideLabel && (tileHeight - shapeHeight) < labelReserveDp) {
        (tileHeight - labelReserveDp).coerceAtLeast(minShapeHeight).coerceAtMost(shapeHeight)
    } else {
        shapeHeight.coerceAtMost(tileHeight)
    }
    val isInputSquare = kotlin.math.abs(shapeWidth.value - shapeHeight.value) <= 0.5f
    val finalWidth = if (isInputSquare && resolvedHeight < resolvedWidth) {
        resolvedHeight.coerceAtLeast(24.dp)
    } else {
        resolvedWidth
    }
    return finalWidth to resolvedHeight
}

enum class TileStylingScope {
    PORTRAIT_QS,
    LANDSCAPE_QS,
    QQS
}

val LocalUseQqsTileStyling = compositionLocalOf { false }
val LocalTileStylingScope = compositionLocalOf { TileStylingScope.PORTRAIT_QS }

@Composable
fun currentEffectiveTileStylingScope(): TileStylingScope =
    if (LocalUseQqsTileStyling.current) TileStylingScope.QQS else LocalTileStylingScope.current

@Composable
fun ComplicationWidgetGridCellWrapper(
    tile: QsTileModel,
    fallbackLabel: String,
    subtitleOverride: String?,
    accentColor: Color,
    tileWidth: Dp,
    tileHeight: Dp,
    shapeWidth: Dp,
    shapeHeight: Dp,
    modifier: Modifier = Modifier,
    forceHideOutsideLabel: Boolean = false,
    cardContent: @Composable (cardWidth: Dp, cardHeight: Dp, showInsideLabel: Boolean) -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val fontScale = LocalDensity.current.fontScale
    val forceHideOutsideLabels = LocalForceHideTileOutsideLabels.current || forceHideOutsideLabel
    val scope = currentEffectiveTileStylingScope()
    val isQqsSurface = scope == TileStylingScope.QQS
    val isLandscapeQs = scope == TileStylingScope.LANDSCAPE_QS
    val useQqsGlobalStyling = isQqsSurface
    val qqsGlobal by PanelPreferences.qqsGlobalTileSettings.collectAsState()
    val qsLandscapeLayout by PanelPreferences.qsLandscapeLayout.collectAsState()
    val experimentalAdvancedEditMode by PanelPreferences.experimentalAdvancedEditMode.collectAsState()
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
    val qsHideWidgetSubtitles by PanelPreferences.hideWidgetSubtitles.collectAsState()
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
    val hideWidgetSubtitles = when {
        useQqsGlobalStyling -> qqsGlobal.hideWidgetSubtitles
        isLandscapeQs -> qsLandscapeLayout.globalSettings.hideWidgetSubtitles
        else -> qsHideWidgetSubtitles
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

    val isAppWidgetTile = isAppWidgetTileId(tile.id)
    val effectiveHideLabels = perTileInside?.hideLabel ?: disableLabelsInExpanded
    val effectiveLabelsInside = if (allowInsideStyle) {
        perTileInside?.labelsInside ?: tileLabelsInside
    } else {
        false
    }
    val effectiveHideSubtitles = effectiveHideLabels || (
        if (isAppWidgetTile) {
            if (allowInsideStyle) {
                perTileInside?.hideSubtitle ?: (hideWidgetSubtitles || hideTileSubtitles)
            } else {
                hideWidgetSubtitles
            }
        } else if (allowInsideStyle) {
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
    val showInsideLabel = !effectiveHideLabels && effectiveLabelsInside
    val effectiveLabel = tile.label.ifBlank { fallbackLabel }
    val effectiveSubtitle = subtitleOverride?.takeIf { it.isNotBlank() }
        ?: tile.complicationSpec?.subline?.takeIf { it.isNotBlank() }
        ?: tile.subtitle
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
    val upwardShiftPadding = if (showOutsideLabel && !showOutsideSubtitle) {
        val unusedVertical = (tileHeight - resolvedShapeHeight - labelReserveDp).coerceAtLeast(0.dp)
        (unusedVertical * 0.45f).coerceIn(0.dp, 12.dp)
    } else {
        0.dp
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .width(tileWidth)
            .height(tileHeight)
            .wrapContentHeight(Alignment.CenterVertically)
            .padding(bottom = upwardShiftPadding)
    ) {
        Box(
            modifier = if (resolvedShapeWidth > tileWidth) {
                Modifier.wrapContentWidth(Alignment.CenterHorizontally, unbounded = true)
            } else {
                Modifier
            },
            contentAlignment = Alignment.Center
        ) {
            cardContent(resolvedShapeWidth, resolvedShapeHeight, showInsideLabel)
        }
        if (showAnyOutsideText) {
            Spacer(modifier = Modifier.height(4.dp))
            val tileLabelColor = if (isAndroidOreoStyle) {
                accentColor
            } else if (isDark) Color(0xFFCCCCCC) else Color(0xFF333333)
            val tileSubtitleColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
            if (showOutsideLabel) {
                Text(
                    text = effectiveLabel,
                    fontSize = qsTileLabelFontSize.sp,
                    lineHeight = (qsTileLabelFontSize * 1.16f).sp,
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

@Composable
fun LinearMetricBar(
    progress: Float,
    fillColor: Color,
    trackColor: Color,
    isVertical: Boolean = false,
    modifier: Modifier = Modifier
) {
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "linearMetricProgress"
    )
    Canvas(modifier = modifier) {
        val radius = (minOf(size.width, size.height) / 2f).coerceAtLeast(2f)
        drawRoundRect(
            color = trackColor,
            topLeft = Offset.Zero,
            size = size,
            cornerRadius = CornerRadius(radius, radius)
        )
        if (animated > 0.01f) {
            if (isVertical) {
                val h = (size.height * animated).coerceAtLeast(radius * 2f).coerceAtMost(size.height)
                drawRoundRect(
                    color = fillColor,
                    topLeft = Offset(0f, size.height - h),
                    size = Size(size.width, h),
                    cornerRadius = CornerRadius(radius, radius)
                )
            } else {
                val w = (size.width * animated).coerceAtLeast(radius * 2f).coerceAtMost(size.width)
                drawRoundRect(
                    color = fillColor,
                    topLeft = Offset.Zero,
                    size = Size(w, size.height),
                    cornerRadius = CornerRadius(radius, radius)
                )
            }
        }
    }
}

@Composable
fun SteppedSignalBars(
    strengthFraction: Float,
    activeColor: Color,
    inactiveColor: Color,
    barCount: Int = 5,
    modifier: Modifier = Modifier
) {
    val activeBars = (strengthFraction.coerceIn(0f, 1f) * barCount + 0.35f).toInt().coerceIn(0, barCount)
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        for (i in 1..barCount) {
            val hFrac = (0.28f + 0.72f * (i.toFloat() / barCount)).coerceIn(0.28f, 1f)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(hFrac)
                    .clip(RoundedCornerShape(percent = 50))
                    .background(if (i <= activeBars) activeColor else inactiveColor)
            )
        }
    }
}

fun tabularTextStyle(fontSizeSp: Float, weight: FontWeight = FontWeight.Bold): TextStyle = TextStyle(
    fontSize = fontSizeSp.sp,
    fontWeight = weight,
    fontFeatureSettings = "tnum",
    platformStyle = PlatformTextStyle(includeFontPadding = false)
)
