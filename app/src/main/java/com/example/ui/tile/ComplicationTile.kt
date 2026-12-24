package com.example.ui.tile

import android.content.Context
import android.content.res.Configuration
import android.provider.Settings
import android.util.AttributeSet
import android.view.LayoutInflater
import android.widget.FrameLayout
import androidx.annotation.ColorInt
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.BrightnessMedium
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionContext
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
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
import com.example.R
import com.example.model.ComplicationAction
import com.example.model.ComplicationLayoutMode
import com.example.model.ComplicationSublinePlacement
import com.example.model.ComplicationTileModel
import com.example.model.TileIconBgStyle
import com.example.model.TileInsideIconPosition
import com.example.model.TileInsideLabelPosition
import com.example.data.PanelPreferences
import com.example.ui.overlay.TileInsideIconAndLabelLayout
import com.example.ui.overlay.resolveTileIconBgForegroundTint
import com.example.ui.overlay.tileIconBackdropModifier
import com.example.ui.shape.QsShapeItem
import com.example.ui.shape.QsShapeManager
import com.example.ui.shape.insideShapeBorder
import com.example.ui.shape.panelTopRim
import com.example.ui.shape.panelTopRimBackground
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.QuickPanelTheme
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.floor

/**
 * XML-inflatable Wear OS Complication + Quick Settings Tile hybrid View component.
 *
 * Inflates [R.layout.view_complication_tile] containing a Jetpack Compose [ComposeView] that draws
 * the circular container, centered icon, animated Canvas progress arc, and dynamic subline.
 *
 * Supports XML attributes via [R.styleable.ComplicationTile] as well as runtime [bind] updates.
 */
class ComplicationTile @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : FrameLayout(context, attrs, defStyleAttr) {

    private val composeView: ComposeView
    private val modelState = mutableStateOf(defaultInitialModel(context, attrs))
    private val darkThemeState = mutableStateOf(resolveSystemDarkMode(context))
    private val showSurfaceCardState = mutableStateOf(true)
    private val isInteractiveState = mutableStateOf(true)
    private val showTitleState = mutableStateOf(true)
    private val showBelowSublineState = mutableStateOf(true)
    private val showRingBackgroundState = mutableStateOf(true)
    private val showInsideSublineState = mutableStateOf(true)

    var onActionListener: ((ComplicationAction) -> Unit)? = null
    var onSettingsListener: ((String) -> Unit)? = null

    private var isComposing = false

    init {
        clipChildren = false
        clipToPadding = false
        LayoutInflater.from(context).inflate(R.layout.view_complication_tile, this, true)
        composeView = findViewById(R.id.compose_complication_tile)
        composeView.setViewCompositionStrategy(
            ViewCompositionStrategy.DisposeOnDetachedFromWindowOrReleasedFromPool
        )
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (!isComposing) {
            isComposing = true
            setupComposeContent()
        }
    }

    private fun setupComposeContent() {
        composeView.setContent {
            val currentModel = modelState.value
            val isDark = darkThemeState.value
            val showCard = showSurfaceCardState.value
            val interactive = isInteractiveState.value
            val showTitle = showTitleState.value
            val showBelowSubline = showBelowSublineState.value
            val showRingBackground = showRingBackgroundState.value
            val showInsideSubline = showInsideSublineState.value

            QuickPanelTheme(darkTheme = isDark) {
                ComplicationTileView(
                    model = currentModel,
                    showGridCardContainer = showCard,
                    isInteractive = interactive,
                    showTitle = showTitle,
                    showBelowSubline = showBelowSubline,
                    showRingBackground = showRingBackground,
                    showInsideSubline = showInsideSubline,
                    onAction = { action ->
                        val customListener = onActionListener
                        if (customListener != null) {
                            customListener.invoke(action)
                        } else {
                            ComplicationTileController.executeAction(context, action)
                        }
                    },
                    onOpenSettings = { settingsAction ->
                        val customSettings = onSettingsListener
                        if (customSettings != null) {
                            customSettings.invoke(settingsAction)
                        } else {
                            ComplicationTileController.openSettings(context, settingsAction)
                        }
                    }
                )
            }
        }
    }

    fun setParentComposition(parent: CompositionContext) {
        composeView.setParentCompositionContext(parent)
    }

    fun bind(model: ComplicationTileModel) {
        modelState.value = model
    }

    var model: ComplicationTileModel
        get() = modelState.value
        set(value) {
            modelState.value = value
        }

    fun setProgress(progress: Float) {
        modelState.value = modelState.value.copy(progress = progress.coerceIn(0f, 1f))
    }

    fun setSubline(subline: String) {
        modelState.value = modelState.value.copy(subline = subline)
    }

    fun setTitle(title: String) {
        modelState.value = modelState.value.copy(title = title)
    }

    fun setAccentColor(@ColorInt color: Int) {
        modelState.value = modelState.value.copy(accentColor = Color(color))
    }

    fun setSublinePlacement(placement: ComplicationSublinePlacement) {
        modelState.value = modelState.value.copy(sublinePlacement = placement)
    }

    fun setLayoutMode(mode: ComplicationLayoutMode) {
        modelState.value = modelState.value.copy(layoutMode = mode)
    }

    fun setDarkTheme(isDark: Boolean) {
        darkThemeState.value = isDark
    }

    fun setShowGridCardContainer(show: Boolean) {
        showSurfaceCardState.value = show
    }

    fun setInteractive(interactive: Boolean) {
        isInteractiveState.value = interactive
    }

    fun setShowTitle(show: Boolean) {
        showTitleState.value = show
    }

    fun setShowBelowSubline(show: Boolean) {
        showBelowSublineState.value = show
    }

    fun setShowRingBackground(show: Boolean) {
        showRingBackgroundState.value = show
    }

    fun setShowInsideSubline(show: Boolean) {
        showInsideSublineState.value = show
    }

    companion object {
        private fun resolveSystemDarkMode(context: Context): Boolean {
            val nightMask = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
            return nightMask == Configuration.UI_MODE_NIGHT_YES
        }

        private fun defaultInitialModel(context: Context, attrs: AttributeSet?): ComplicationTileModel {
            if (attrs == null) {
                return ComplicationTileModel(
                    id = "complication_tile",
                    title = "Status",
                    subline = "78%",
                    progress = 0.78f,
                    icon = Icons.Default.Speed,
                    tapAction = ComplicationAction.Toggle(tileId = "battery_saver"),
                    settingsAction = Settings.ACTION_SETTINGS
                )
            }

            val typedArray = context.obtainStyledAttributes(attrs, R.styleable.ComplicationTile)
            return try {
                val title = typedArray.getString(R.styleable.ComplicationTile_ctTitle) ?: "Metric"
                val subline = typedArray.getString(R.styleable.ComplicationTile_ctSubline) ?: "0%"
                val progress = typedArray.getFloat(R.styleable.ComplicationTile_ctProgress, 0.5f).coerceIn(0f, 1f)
                val accentInt = if (typedArray.hasValue(R.styleable.ComplicationTile_ctAccentColor)) {
                    typedArray.getColor(R.styleable.ComplicationTile_ctAccentColor, 0)
                } else {
                    0
                }
                val trackInt = if (typedArray.hasValue(R.styleable.ComplicationTile_ctTrackColor)) {
                    typedArray.getColor(R.styleable.ComplicationTile_ctTrackColor, 0)
                } else {
                    0
                }
                val iconResId = typedArray.getResourceId(R.styleable.ComplicationTile_ctIcon, 0).takeIf { it != 0 }
                val isActive = typedArray.getBoolean(R.styleable.ComplicationTile_ctIsActive, false)
                val placementIdx = typedArray.getInt(R.styleable.ComplicationTile_ctSublinePlacement, 0)
                val layoutModeIdx = typedArray.getInt(R.styleable.ComplicationTile_ctLayoutMode, 0)
                val actionTypeIdx = typedArray.getInt(R.styleable.ComplicationTile_ctActionType, 0)
                val actionTarget = typedArray.getString(R.styleable.ComplicationTile_ctActionTarget) ?: "battery_saver"
                val settingsAction = typedArray.getString(R.styleable.ComplicationTile_ctSettingsAction) ?: Settings.ACTION_SETTINGS

                val placement = if (placementIdx == 1) {
                    ComplicationSublinePlacement.BELOW_RING
                } else {
                    ComplicationSublinePlacement.INSIDE_RING
                }
                val layoutMode = when (layoutModeIdx) {
                    1 -> ComplicationLayoutMode.HEADER_ROW
                    2 -> ComplicationLayoutMode.GRID_TILE
                    else -> ComplicationLayoutMode.ADAPTIVE
                }
                val tapAction = when (actionTypeIdx) {
                    1 -> ComplicationAction.LaunchApp(packageName = actionTarget)
                    2 -> ComplicationAction.Shortcut(
                        shortcutId = actionTarget,
                        intentAction = actionTarget.takeIf { it.contains(".") }
                    )
                    else -> ComplicationAction.Toggle(tileId = actionTarget, isActive = isActive)
                }

                val fallbackIcon = inferDefaultIcon(actionTarget, title)

                ComplicationTileModel(
                    id = "xml_${title.lowercase().replace(' ', '_')}",
                    title = title,
                    subline = subline,
                    progress = progress,
                    icon = if (iconResId == null) fallbackIcon else null,
                    iconResId = iconResId,
                    accentColor = if (accentInt != 0) Color(accentInt) else null,
                    trackColor = if (trackInt != 0) Color(trackInt) else null,
                    isActive = isActive,
                    sublinePlacement = placement,
                    layoutMode = layoutMode,
                    tapAction = tapAction,
                    settingsAction = settingsAction
                )
            } finally {
                typedArray.recycle()
            }
        }

        private fun inferDefaultIcon(target: String, title: String): ImageVector {
            val key = "$target $title".lowercase()
            return when {
                "battery" in key -> Icons.Default.BatteryFull
                "bright" in key -> Icons.Default.BrightnessMedium
                "storage" in key -> Icons.Default.Storage
                "sound" in key || "volume" in key || "dnd" in key -> Icons.Default.VolumeUp
                else -> Icons.Default.Bolt
            }
        }
    }
}

/**
 * Pure Compose Wear OS Complication + Quick Settings Tile hybrid component.
 * Uses [BoxWithConstraints] to adapt cleanly between compact header rows and full grid layouts.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ComplicationTileView(
    model: ComplicationTileModel,
    modifier: Modifier = Modifier,
    showGridCardContainer: Boolean = false,
    isInteractive: Boolean = true,
    showTitle: Boolean = true,
    showBelowSubline: Boolean = true,
    showRingBackground: Boolean = true,
    showProgressArc: Boolean = showRingBackground,
    showInsideSubline: Boolean = showRingBackground || showProgressArc,
    customRingSize: Dp? = null,
    customIconSize: Dp? = null,
    customBoxWidth: Dp? = null,
    customBoxHeight: Dp? = null,
    forceRoundedRectShape: Boolean = false,
    roundedCornerDp: Dp = com.example.ui.overlay.AdvancedNonSquareCornerDp,
    customShapeIdOverride: String? = null,
    customInactiveShapeIdOverride: String? = customShapeIdOverride,
    largeTileStyle: com.example.model.LargeTileCustomStyle? = null,
    inactiveIconTintOverride: Color? = null,
    enableTopRim: Boolean? = null,
    insideIconPosition: TileInsideIconPosition = TileInsideIconPosition.CENTER,
    iconBgEnabled: Boolean = false,
    iconBgUseRounded: Boolean = true,
    iconBgCornerDp: Float = 12f,
    iconBgShapeId: String = "circle",
    iconBgStyle: TileIconBgStyle = TileIconBgStyle.SOFT_TINTED,
    insideLabelText: String? = null,
    insideSubtitleText: String? = null,
    insideLabelPosition: TileInsideLabelPosition = TileInsideLabelPosition.BOTTOM_CENTER,
    insideLabelFontSizeSp: Float = 10f,
    insideIconOffsetPaddingDp: Float = com.example.model.TileInsideStyle.DEFAULT_OFFSET_PADDING_DP,
    insideLabelOffsetPaddingDp: Float = com.example.model.TileInsideStyle.DEFAULT_OFFSET_PADDING_DP,
    ignoreGlobalStyling: Boolean = false,
    onClickOverride: (() -> Unit)? = null,
    onLongClickOverride: (() -> Unit)? = null,
    onAction: ((ComplicationAction) -> Unit)? = null,
    onOpenSettings: ((String) -> Unit)? = null
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val isDark = LocalIsDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme

    val activeLargeStyle = if (ignoreGlobalStyling) null else largeTileStyle?.takeIf { !it.isDefault }
    val qsTilesElementColor = com.example.ui.theme.getQsTilesElementColor(isDark)
    val styleAccentOverride = activeLargeStyle?.let { st ->
        st.customAccentArgb?.let { Color(it) } ?: when (st.preset) {
            com.example.model.LargeTileStylePreset.SECONDARY -> colorScheme.secondary
            com.example.model.LargeTileStylePreset.TERTIARY -> colorScheme.tertiary
            else -> null
        }
    }
    val resolvedAccentTarget = styleAccentOverride ?: model.accentColor ?: qsTilesElementColor
    val animatedAccent by animateColorAsState(
        targetValue = resolvedAccentTarget,
        animationSpec = tween(durationMillis = 300),
        label = "complication_accent_${model.id}"
    )

    val animatedProgress by animateFloatAsState(
        targetValue = model.progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
        label = "complication_progress_${model.id}"
    )

    val inactiveTileColor = com.example.ui.theme.getInactiveTilesElementColor(isDark)
    val isInactiveTilesCustomized = PanelPreferences.getInactiveTilesUseCustom(isDark).collectAsState().value ||
        PanelPreferences.getInactiveTilesColorMode(isDark).collectAsState().value != com.example.data.ComplicationArcMonetMode.DEFAULT ||
        PanelPreferences.getInactiveTilesHue(isDark).collectAsState().value != 0f ||
        PanelPreferences.getInactiveTilesSat(isDark).collectAsState().value != 1f ||
        PanelPreferences.getInactiveTilesVal(isDark).collectAsState().value != 1f

    val activeArcOverride = com.example.ui.theme.resolveActiveComplicationArcOverride(isDark)
    val inactiveArcOverride = com.example.ui.theme.resolveInactiveComplicationArcOverride(isDark)
    val trackOverride = com.example.ui.theme.resolveComplicationArcTrackOverride(isDark)

    val scope = com.example.ui.overlay.currentEffectiveTileStylingScope()
    val useQqsStyling = scope == com.example.ui.overlay.TileStylingScope.QQS
    val isLandscapeQs = scope == com.example.ui.overlay.TileStylingScope.LANDSCAPE_QS
    val qqsGlobal by PanelPreferences.qqsGlobalTileSettings.collectAsState()
    val qsLandscapeLayout by PanelPreferences.qsLandscapeLayout.collectAsState()
    val qsComplicationOutlineEnabled by PanelPreferences.complicationOutlineEnabled.collectAsState()
    val qsTileOutlineThicknessDp by PanelPreferences.tileOutlineThicknessDp.collectAsState()
    val qsTileTopRimPref by PanelPreferences.enableTileTopRim.collectAsState()
    val complicationOutlineEnabled = if (ignoreGlobalStyling) {
        false
    } else when {
        useQqsStyling -> qqsGlobal.complicationOutlineEnabled
        isLandscapeQs -> qsLandscapeLayout.complicationOutlineEnabled
        else -> qsComplicationOutlineEnabled
    }
    val tileOutlineThicknessDp = if (ignoreGlobalStyling) {
        2.0f
    } else when {
        useQqsStyling -> qqsGlobal.tileOutlineThicknessDp
        isLandscapeQs -> qsLandscapeLayout.globalSettings.tileOutlineThicknessDp
        else -> qsTileOutlineThicknessDp
    }
    val tileTopRimPref = if (ignoreGlobalStyling) {
        false
    } else when {
        useQqsStyling -> qqsGlobal.enableTileTopRim
        isLandscapeQs -> qsLandscapeLayout.globalSettings.enableTileTopRim
        else -> qsTileTopRimPref
    }
    val effectiveTopRim = if (ignoreGlobalStyling) false else (activeLargeStyle?.topRimOverride ?: enableTopRim ?: tileTopRimPref)
    val isOutlinePreset = activeLargeStyle?.preset == com.example.model.LargeTileStylePreset.OUTLINE
    val isOutlineMode = showRingBackground && (complicationOutlineEnabled || isOutlinePreset)
    val isTransparentInner = !showRingBackground || isOutlineMode

    val styledTargetFillColor = if (isTransparentInner) {
        Color.Transparent
    } else if (activeLargeStyle != null) {
        when (activeLargeStyle.preset) {
            com.example.model.LargeTileStylePreset.TONAL -> if (model.isActive) {
                animatedAccent.copy(alpha = if (isDark) 0.34f else 0.22f)
            } else {
                inactiveTileColor.copy(alpha = 0.72f)
            }
            com.example.model.LargeTileStylePreset.GLASS -> if (model.isActive) {
                animatedAccent.copy(alpha = 0.24f)
            } else {
                (if (isDark) Color.White else Color.Black).copy(alpha = 0.12f)
            }
            com.example.model.LargeTileStylePreset.CONTRAST -> if (model.isActive) {
                if (isDark) Color(0xFFF3F4F6) else Color(0xFF18181B)
            } else {
                if (isDark) Color(0xFF27272A) else Color(0xFFE4E4E7)
            }
            else -> if (model.isActive) animatedAccent else inactiveTileColor
        }
    } else if (model.isActive) {
        animatedAccent
    } else {
        inactiveTileColor
    }

    val ringFillColor by animateColorAsState(
        targetValue = styledTargetFillColor,
        animationSpec = tween(durationMillis = 250),
        label = "complication_fill_${model.id}"
    )

    val activeOnTileColor = com.example.ui.theme.getQsTilesOnElementColor(isDark)
    val inactiveOnTileColor = com.example.ui.theme.getInactiveTilesOnElementColor(isDark)
    val foregroundColors = resolveComplicationForegroundColors(
        isDark = isDark,
        isActive = model.isActive,
        isTransparentInner = isTransparentInner,
        isInactiveTilesCustomized = isInactiveTilesCustomized,
        animatedAccent = animatedAccent,
        inactiveTileColor = inactiveTileColor,
        activeOnTileColor = activeOnTileColor,
        inactiveOnTileColor = inactiveOnTileColor,
        onSurfaceColor = colorScheme.onSurface,
        onSurfaceVariantColor = colorScheme.onSurfaceVariant,
        inactiveIconTintOverride = inactiveIconTintOverride
    )
    val qsShowQsTileGradient by PanelPreferences.showQsTileGradient.collectAsState()
    val showQsTileGradient = if (ignoreGlobalStyling) {
        false
    } else when {
        useQqsStyling -> qqsGlobal.showTileGradient
        isLandscapeQs -> qsLandscapeLayout.globalSettings.showTileGradient
        else -> qsShowQsTileGradient
    }
    val useAnyGradient = (model.layoutMode == ComplicationLayoutMode.GRID_TILE && showQsTileGradient) ||
        activeLargeStyle?.preset == com.example.model.LargeTileStylePreset.GRADIENT
    val avgCompGradientLum = (animatedAccent.luminance() + colorScheme.tertiary.luminance()) * 0.5f
    val isLightCompGradientFill = useAnyGradient && (
        avgCompGradientLum > 0.33f ||
            (com.example.ui.theme.isLightTileAccentColor(animatedAccent) && colorScheme.tertiary.luminance() > 0.20f)
        )
    val tonalOrGlassActiveCompFg = when {
        isDark -> Color.White
        com.example.ui.theme.isLightTileAccentColor(animatedAccent) -> Color(0xFF111827)
        else -> animatedAccent
    }
    val styledFgOverride: Color? = if (!isTransparentInner) {
        when {
            activeLargeStyle?.preset == com.example.model.LargeTileStylePreset.TONAL ->
                if (model.isActive) tonalOrGlassActiveCompFg else null
            activeLargeStyle?.preset == com.example.model.LargeTileStylePreset.GLASS -> if (model.isActive) {
                tonalOrGlassActiveCompFg
            } else {
                if (isDark) Color.White.copy(alpha = 0.85f) else Color(0xFF1E293B)
            }
            activeLargeStyle?.preset == com.example.model.LargeTileStylePreset.CONTRAST -> if (model.isActive) {
                if (isDark) Color(0xFF111827) else Color(0xFFF9FAFB)
            } else {
                if (isDark) Color(0xFFF4F4F5) else Color(0xFF18181B)
            }
            model.isActive && useAnyGradient ->
                if (isLightCompGradientFill) Color(0xFF111827) else Color.White
            model.isActive && activeLargeStyle != null && (
                activeLargeStyle.customAccentArgb != null ||
                    activeLargeStyle.preset == com.example.model.LargeTileStylePreset.SECONDARY ||
                    activeLargeStyle.preset == com.example.model.LargeTileStylePreset.TERTIARY
                ) -> com.example.ui.theme.resolveOnTileAccentColor(animatedAccent)
            else -> null
        }
    } else null
    val iconTint = styledFgOverride ?: foregroundColors.iconTint
    val insideSublineColor = styledFgOverride ?: foregroundColors.insideSublineColor
    val belowSublineColor = foregroundColors.belowSublineColor

    val isLightActiveRingFill = !isTransparentInner && model.isActive && (
        (activeLargeStyle?.preset == com.example.model.LargeTileStylePreset.CONTRAST && isDark) ||
            (styledFgOverride == Color(0xFF111827)) ||
            (styledFgOverride == null && com.example.ui.theme.isLightTileAccentColor(animatedAccent) &&
                activeLargeStyle?.preset != com.example.model.LargeTileStylePreset.TONAL &&
                activeLargeStyle?.preset != com.example.model.LargeTileStylePreset.GLASS &&
                activeLargeStyle?.preset != com.example.model.LargeTileStylePreset.CONTRAST)
        )
    val defaultTrackColor = if (isTransparentInner) {
        if (model.isActive) {
            animatedAccent.copy(alpha = 0.22f)
        } else {
            if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.12f)
        }
    } else if (model.isActive) {
        if (isLightActiveRingFill) {
            Color.Black.copy(alpha = 0.18f)
        } else {
            Color.White.copy(alpha = 0.28f)
        }
    } else {
        if (isDark) animatedAccent.copy(alpha = 0.20f) else animatedAccent.copy(alpha = 0.16f)
    }
    val trackColor = trackOverride ?: defaultTrackColor

    val defaultProgressArcColor = if (isTransparentInner) {
        animatedAccent
    } else if (model.isActive) {
        if (isLightActiveRingFill) {
            Color(0xFF111827)
        } else {
            Color.White
        }
    } else {
        animatedAccent
    }
    val progressArcColor by animateColorAsState(
        targetValue = if (model.isActive) {
            activeArcOverride ?: defaultProgressArcColor
        } else {
            inactiveArcOverride ?: defaultProgressArcColor
        },
        animationSpec = tween(durationMillis = 250),
        label = "complication_arc_${model.id}"
    )

    val handleTap = {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        if (onClickOverride != null) {
            onClickOverride.invoke()
        } else if (onAction != null) {
            onAction.invoke(model.tapAction)
        } else {
            ComplicationTileController.executeAction(context, model.tapAction)
        }
    }

    val handleLongPress = {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        if (onLongClickOverride != null) {
            onLongClickOverride.invoke()
        } else if (onOpenSettings != null) {
            onOpenSettings.invoke(model.settingsAction)
        } else {
            ComplicationTileController.openSettings(context, model.settingsAction)
        }
    }

    Box(
        modifier = modifier
            .semantics(mergeDescendants = true) {
                contentDescription = model.contentDescription
            }
            .testTag("complication_tile_${model.id}"),
        contentAlignment = Alignment.Center
    ) {
        val isCompactHeader = when (model.layoutMode) {
            ComplicationLayoutMode.HEADER_ROW -> true
            ComplicationLayoutMode.GRID_TILE -> false
            ComplicationLayoutMode.ADAPTIVE -> false
        }

        val ringSize: Dp = customRingSize ?: if (isCompactHeader) {
            if (model.sublinePlacement == ComplicationSublinePlacement.INSIDE_RING) 46.dp else 40.dp
        } else {
            56.dp
        }

        val resolvedBoxWidth = customBoxWidth ?: ringSize
        val resolvedBoxHeight = customBoxHeight ?: ringSize
        val effectiveSquareSide = minOf(resolvedBoxWidth, resolvedBoxHeight)

        val compElements = remember(activeLargeStyle, largeTileStyle, ignoreGlobalStyling) {
            if (ignoreGlobalStyling) {
                com.example.ui.overlay.resolveComplicationElementsConfig(null, null)
            } else {
                com.example.ui.overlay.resolveComplicationElementsConfig(activeLargeStyle ?: largeTileStyle, null)
            }
        }
        val effectiveShowProgressArc = showProgressArc && compElements.showIndicator
        val qsComplicationArcThicknessDp by PanelPreferences.complicationArcThicknessDp.collectAsState()
        val complicationArcThicknessDp = if (ignoreGlobalStyling) {
            4.0f
        } else when {
            useQqsStyling -> qqsGlobal.complicationArcThicknessDp
            isLandscapeQs -> qsLandscapeLayout.complicationArcThicknessDp
            else -> qsComplicationArcThicknessDp
        }
        val strokeWidthDp: Dp = if (effectiveSquareSide <= 48.dp) {
            (complicationArcThicknessDp * 0.85f * compElements.indicatorThickness.strokeMultiplier).coerceIn(1f, 9f).dp
        } else {
            (complicationArcThicknessDp * compElements.indicatorThickness.strokeMultiplier).coerceIn(1f, 9f).dp
        }
        val hasInsideSubline = showInsideSubline &&
            compElements.showValue &&
            model.sublinePlacement == ComplicationSublinePlacement.INSIDE_RING &&
            model.subline.isNotBlank()
        val iconSize: Dp = customIconSize ?: when {
            effectiveSquareSide <= 48.dp && hasInsideSubline ->
                (effectiveSquareSide * 0.44f * compElements.innerScale).coerceIn(14.dp, 26.dp)
            effectiveSquareSide <= 48.dp && !showRingBackground && !effectiveShowProgressArc -> effectiveSquareSide
            effectiveSquareSide <= 48.dp -> (effectiveSquareSide * 0.48f).coerceIn(20.dp, 25.dp)
            hasInsideSubline ->
                (effectiveSquareSide * 0.42f).coerceIn(22.dp, 30.dp)
            !showRingBackground && !showProgressArc -> 28.dp
            else -> (effectiveSquareSide * 0.46f).coerceIn(24.dp, 34.dp)
        }

        val showOuterGridCard = !isCompactHeader && showGridCardContainer
        val gridCardShape = remember { RoundedCornerShape(16.dp) }
        val containerBgModifier = if (showOuterGridCard) {
            val gridCardBg = if (isDark) colorScheme.surfaceContainer.copy(alpha = 0.72f) else colorScheme.surface
            Modifier
                .fillMaxWidth()
                .panelTopRim(enabled = effectiveTopRim, shape = gridCardShape, baseColor = gridCardBg)
                .clip(gridCardShape)
                .background(gridCardBg)
                .panelTopRimBackground(enabled = effectiveTopRim, baseColor = gridCardBg)
                .border(
                    width = 0.8.dp,
                    color = colorScheme.outlineVariant.copy(alpha = 0.35f),
                    shape = gridCardShape
                )
                .padding(horizontal = 8.dp, vertical = 10.dp)
        } else if (customRingSize != null) {
            Modifier
        } else {
            Modifier.padding(horizontal = 2.dp, vertical = 2.dp)
        }

        val cardInteractionSource = remember { MutableInteractionSource() }
        Column(
            modifier = Modifier
                .then(
                    if (isInteractive && showOuterGridCard) {
                        Modifier.qsTilePressAnimation(
                            interactionSource = cardInteractionSource,
                            enabled = true
                        )
                    } else {
                        Modifier
                    }
                )
                .then(containerBgModifier)
                .then(
                    if (isInteractive && showOuterGridCard) {
                        Modifier
                            .qsTileRippleEffect(
                                interactionSource = cardInteractionSource,
                                enabled = true,
                                rippleShape = gridCardShape,
                                rippleColor = animatedAccent
                            )
                            .combinedClickable(
                                interactionSource = cardInteractionSource,
                                indication = null,
                                role = Role.Button,
                                onClick = handleTap,
                                onLongClick = handleLongPress
                            )
                    } else {
                        Modifier
                    }
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Complication Container clipped to selected Complication Shape (active vs inactive, or per-tile 1:1 override)
            val qsActiveComplicationShapeId by PanelPreferences.complicationTileShapeId.collectAsState()
            val qsInactiveComplicationShapeId by PanelPreferences.inactiveComplicationTileShapeId.collectAsState()
            val activeComplicationShapeId = if (ignoreGlobalStyling) {
                "circle"
            } else when {
                useQqsStyling -> qqsGlobal.complicationTileShapeId
                isLandscapeQs -> qsLandscapeLayout.complicationTileShapeId
                else -> qsActiveComplicationShapeId
            }
            val inactiveComplicationShapeId = if (ignoreGlobalStyling) {
                "circle"
            } else when {
                useQqsStyling -> qqsGlobal.inactiveComplicationTileShapeId
                isLandscapeQs -> qsLandscapeLayout.inactiveComplicationTileShapeId
                else -> qsInactiveComplicationShapeId
            }
            val effectiveForceRoundedRectShape = !ignoreGlobalStyling && forceRoundedRectShape
            val complicationShapeId = if (ignoreGlobalStyling) {
                "circle"
            } else {
                com.example.ui.overlay.resolvePerTileCustomShapeIdForState(
                    isActive = model.isActive,
                    perTileActiveShapeId = customShapeIdOverride,
                    perTileInactiveShapeId = customInactiveShapeIdOverride,
                    globalActiveShapeId = activeComplicationShapeId,
                    globalInactiveShapeId = inactiveComplicationShapeId
                )
            }
            val allShapes by QsShapeManager.allShapes.collectAsState()
            val shapeItem = remember(complicationShapeId, allShapes) {
                QsShapeManager.getShapeItem(complicationShapeId)
            }
            val complicationShape = remember(shapeItem.id, shapeItem.pathData, effectiveForceRoundedRectShape, roundedCornerDp) {
                if (effectiveForceRoundedRectShape) {
                    RoundedCornerShape(roundedCornerDp)
                } else {
                    QsShapeManager.getComposeShape(shapeItem.id)
                }
            }
            val normalizedContour = remember(shapeItem.id, shapeItem.pathData, shapeItem.viewportWidth, shapeItem.viewportHeight, effectiveForceRoundedRectShape) {
                if (effectiveForceRoundedRectShape) null else buildNormalizedShapeContour(shapeItem)
            }
            val trackComposePath = remember { Path() }
            val progressComposePath = remember { Path() }
            val pathMeasure = remember { androidx.compose.ui.graphics.PathMeasure() }

            val outlineStrokeColor = if (model.isActive) animatedAccent else inactiveTileColor
            val useLargeGradient = !isTransparentInner && model.isActive && useAnyGradient
            val largeGradientBrush = remember(animatedAccent, colorScheme.tertiary) {
                Brush.linearGradient(
                    colors = listOf(animatedAccent, colorScheme.tertiary),
                    start = Offset.Zero,
                    end = Offset.Infinite
                )
            }
            val ringBoxModifier = if (!showRingBackground && !showProgressArc && ringSize < 40.dp && customBoxWidth == null && customBoxHeight == null) {
                Modifier
                    .height(ringSize)
                    .widthIn(min = ringSize)
            } else {
                val applyRingRim = effectiveTopRim && showRingBackground
                Modifier
                    .size(width = resolvedBoxWidth, height = resolvedBoxHeight)
                    .panelTopRim(enabled = applyRingRim, shape = complicationShape, baseColor = ringFillColor)
                    .then(
                        when {
                            isOutlineMode -> {
                                if (model.isActive && useAnyGradient) {
                                    Modifier.insideShapeBorder(tileOutlineThicknessDp.dp, largeGradientBrush, complicationShape)
                                } else {
                                    Modifier.insideShapeBorder(tileOutlineThicknessDp.dp, outlineStrokeColor, complicationShape)
                                }
                            }
                            activeLargeStyle?.preset == com.example.model.LargeTileStylePreset.TONAL ->
                                Modifier.insideShapeBorder(1.dp, animatedAccent.copy(alpha = 0.35f), complicationShape)
                            activeLargeStyle?.preset == com.example.model.LargeTileStylePreset.GLASS ->
                                Modifier.insideShapeBorder(1.dp, (if (isDark) Color.White else Color.Black).copy(alpha = 0.28f), complicationShape)
                            else -> Modifier
                        }
                    )
                    .clip(complicationShape)
                    .then(
                        if (useLargeGradient) {
                            Modifier.background(largeGradientBrush)
                        } else {
                            Modifier.background(ringFillColor)
                        }
                    )
                    .panelTopRimBackground(enabled = applyRingRim, baseColor = ringFillColor)
            }
            val ringInteractionSource = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .then(
                        if (isInteractive && !showOuterGridCard) {
                            Modifier.qsTilePressAnimation(
                                interactionSource = ringInteractionSource,
                                enabled = true
                            )
                        } else {
                            Modifier
                        }
                    )
                    .then(ringBoxModifier)
                    .then(
                        if (isInteractive && !showOuterGridCard) {
                            Modifier
                                .qsTileRippleEffect(
                                    interactionSource = ringInteractionSource,
                                    enabled = true,
                                    rippleShape = complicationShape,
                                    rippleColor = animatedAccent
                                )
                                .combinedClickable(
                                    interactionSource = ringInteractionSource,
                                    indication = null,
                                    role = Role.Button,
                                    onClick = handleTap,
                                    onLongClick = handleLongPress
                                )
                        } else {
                            Modifier
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                // Smooth shape-matched progress arc drawn via Compose Canvas
                if (effectiveShowProgressArc) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokePx = strokeWidthDp.toPx()
                        if (!strokePx.isFinite() || strokePx <= 0f) return@Canvas
                        val baseMargin = if (shapeItem.id == "circle") 1.dp.toPx() else 2.25.dp.toPx()
                        val outlineGap = if (isOutlineMode) tileOutlineThicknessDp.dp.toPx() + 1.5.dp.toPx() else 0f
                        val extraMargin = maxOf(baseMargin, outlineGap)
                        val inset = strokePx / 2f + extraMargin
                        val drawW = size.width - inset * 2f
                        val drawH = size.height - inset * 2f
                        if (!drawW.isFinite() || !drawH.isFinite() || drawW <= 2f || drawH <= 2f) return@Canvas

                        val safeProgress = animatedProgress.takeIf { it.isFinite() }?.coerceIn(0f, 1f) ?: 0f
                        val contour = normalizedContour
                        if (forceRoundedRectShape) {
                            val cornerRadiusPx = roundedCornerDp.toPx()
                                .coerceAtMost(minOf(drawW, drawH) / 2f)
                            val strokeStyle = Stroke(
                                width = strokePx,
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                            trackComposePath.reset()
                            trackComposePath.addRoundRect(
                                androidx.compose.ui.geometry.RoundRect(
                                    left = inset,
                                    top = inset,
                                    right = inset + drawW,
                                    bottom = inset + drawH,
                                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(cornerRadiusPx, cornerRadiusPx)
                                )
                            )
                            drawPath(
                                path = trackComposePath,
                                color = trackColor,
                                style = strokeStyle
                            )
                            if (safeProgress > 0.005f) {
                                if (safeProgress >= 0.995f) {
                                    drawPath(
                                        path = trackComposePath,
                                        color = progressArcColor,
                                        style = strokeStyle
                                    )
                                } else {
                                    progressComposePath.reset()
                                    pathMeasure.setPath(trackComposePath, forceClosed = true)
                                    pathMeasure.getSegment(
                                        startDistance = 0f,
                                        stopDistance = pathMeasure.length * safeProgress,
                                        destination = progressComposePath,
                                        startWithMoveTo = true
                                    )
                                    drawPath(
                                        path = progressComposePath,
                                        color = progressArcColor,
                                        style = strokeStyle
                                    )
                                }
                            }
                        } else if (shapeItem.id == "circle" || contour == null || contour.pointCount < 4) {
                            val arcSize = Size(width = drawW, height = drawH)
                            val topLeft = Offset(inset, inset)

                            drawArc(
                                color = trackColor,
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = strokePx, cap = StrokeCap.Round)
                            )

                            if (safeProgress > 0.005f) {
                                drawArc(
                                    color = progressArcColor,
                                    startAngle = -90f,
                                    sweepAngle = 360f * safeProgress,
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                                )
                            }
                        } else {
                            val n = contour.pointCount
                            trackComposePath.reset()
                            trackComposePath.moveTo(
                                inset + contour.xs[0] * drawW,
                                inset + contour.ys[0] * drawH
                            )
                            for (i in 1 until n) {
                                trackComposePath.lineTo(
                                    inset + contour.xs[i] * drawW,
                                    inset + contour.ys[i] * drawH
                                )
                            }
                            trackComposePath.close()

                            val strokeStyle = Stroke(
                                width = strokePx,
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )

                            drawPath(
                                path = trackComposePath,
                                color = trackColor,
                                style = strokeStyle
                            )

                            if (safeProgress > 0.005f) {
                                if (safeProgress >= 0.995f) {
                                    drawPath(
                                        path = trackComposePath,
                                        color = progressArcColor,
                                        style = strokeStyle
                                    )
                                } else {
                                    val exactIndex = safeProgress * n
                                    val wholeSteps = floor(exactIndex).toInt().coerceIn(0, n - 1)
                                    val frac = (exactIndex - wholeSteps).coerceIn(0f, 1f)

                                    progressComposePath.reset()
                                    progressComposePath.moveTo(
                                        inset + contour.xs[0] * drawW,
                                        inset + contour.ys[0] * drawH
                                    )
                                    for (i in 1..wholeSteps) {
                                        progressComposePath.lineTo(
                                            inset + contour.xs[i] * drawW,
                                            inset + contour.ys[i] * drawH
                                        )
                                    }
                                    if (frac > 0.001f) {
                                        val nextIdx = (wholeSteps + 1) % n
                                        val x0 = inset + contour.xs[wholeSteps] * drawW
                                        val y0 = inset + contour.ys[wholeSteps] * drawH
                                        val x1 = inset + contour.xs[nextIdx] * drawW
                                        val y1 = inset + contour.ys[nextIdx] * drawH
                                        progressComposePath.lineTo(
                                            x0 + (x1 - x0) * frac,
                                            y0 + (y1 - y0) * frac
                                        )
                                    }

                                    drawPath(
                                        path = progressComposePath,
                                        color = progressArcColor,
                                        style = strokeStyle
                                    )
                                }
                            }
                        }
                    }
                }

                // Center / Inside-styled content: Icon (+ optional inside subline) & optional inside label/subtitle
                val hasInsideLabel = !insideLabelText.isNullOrBlank() && compElements.showTitle
                val hasInsideSubtitle = !insideSubtitleText.isNullOrBlank() && compElements.showValue
                val effectiveIconBgEnabled = iconBgEnabled && compElements.showSecondaryMeta
                val insideMetrics = resolveComplicationInsideMetrics(
                    boxWidthDp = resolvedBoxWidth.value,
                    boxHeightDp = resolvedBoxHeight.value,
                    strokeWidthDp = strokeWidthDp.value,
                    showProgressArc = effectiveShowProgressArc && !isOutlineMode,
                    sublineText = model.subline,
                    isCompactHeader = isCompactHeader,
                    customIconSizeDp = customIconSize?.value
                )
                val useCustomInsideBox = effectiveIconBgEnabled ||
                    insideIconPosition != TileInsideIconPosition.CENTER ||
                    hasInsideLabel ||
                    hasInsideSubtitle ||
                    kotlin.math.abs(insideIconOffsetPaddingDp - com.example.model.TileInsideStyle.DEFAULT_OFFSET_PADDING_DP) > 0.05f ||
                    kotlin.math.abs(insideLabelOffsetPaddingDp - com.example.model.TileInsideStyle.DEFAULT_OFFSET_PADDING_DP) > 0.05f
                if (!useCustomInsideBox) {
                    if (hasInsideSubline) {
                        val iconPart: @Composable () -> Unit = {
                            if (compElements.showIcon) {
                                ComplicationCenterIcon(
                                    icon = model.icon,
                                    iconResId = model.iconResId,
                                    tint = iconTint,
                                    size = (insideMetrics.iconSizeDp * compElements.innerScale).coerceIn(12f, 34f).dp,
                                    contentDescription = null
                                )
                            }
                        }
                        val valuePart: @Composable () -> Unit = {
                            Text(
                                text = model.subline,
                                fontSize = (insideMetrics.sublineFontSizeSp * compElements.innerScale).coerceIn(6.5f, 18f).sp,
                                fontWeight = FontWeight.Bold,
                                color = insideSublineColor,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.testTag("complication_inside_subline_${model.id}"),
                                style = TextStyle(
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                    fontFeatureSettings = "tnum"
                                )
                            )
                        }
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(
                                insideMetrics.verticalGapDp.dp,
                                Alignment.CenterVertically
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = insideMetrics.horizontalInsetDp.dp)
                        ) {
                            if (compElements.flipArrangement) {
                                valuePart()
                                iconPart()
                            } else {
                                iconPart()
                                valuePart()
                            }
                        }
                    } else if (compElements.showIcon) {
                        ComplicationCenterIcon(
                            icon = model.icon,
                            iconResId = model.iconResId,
                            tint = iconTint,
                            size = (iconSize.value * compElements.innerScale).coerceIn(12f, 40f).dp,
                            contentDescription = null
                        )
                    }
                } else {
                    val iconBackdropShape = remember(iconBgUseRounded, iconBgCornerDp, iconBgShapeId) {
                        if (iconBgUseRounded) {
                            RoundedCornerShape(iconBgCornerDp.coerceIn(0f, 28f).dp)
                        } else {
                            QsShapeManager.getComposeShape(iconBgShapeId)
                        }
                    }
                    val baseInnerIconSize = when {
                        customIconSize != null -> customIconSize
                        (hasInsideLabel || hasInsideSubtitle) && resolvedBoxHeight < 90.dp ->
                            (effectiveSquareSide * 0.36f).coerceIn(18.dp, 24.dp)
                        hasInsideSubline -> insideMetrics.iconSizeDp.dp
                        else -> iconSize
                    }
                    val effectiveInnerIconSize = (baseInnerIconSize.value * compElements.innerScale).coerceIn(12f, 40f).dp
                    val iconBackdropSize = (effectiveInnerIconSize * 1.45f).coerceIn(22.dp, 56.dp)
                    val safeIconPadDp = insideIconOffsetPaddingDp.coerceIn(0f, 24f).dp
                    val safeLabelPadDp = insideLabelOffsetPaddingDp.coerceIn(0f, 24f).dp
                    val safeLabelSp = (insideLabelFontSizeSp * compElements.innerScale).coerceIn(7f, 20f).sp
                    val safeSubtitleSp = (insideLabelFontSizeSp * 0.84f * compElements.innerScale).coerceIn(6.5f, 16f).sp
                    val iconInBgTint = resolveTileIconBgForegroundTint(
                        iconBgEnabled = effectiveIconBgEnabled,
                        iconBgStyle = iconBgStyle,
                        baseFgColor = iconTint,
                        gradientStart = animatedAccent,
                        gradientEnd = colorScheme.tertiary,
                        isDark = isDark,
                        isActive = model.isActive
                    )

                    val isDefaultIconOffset = kotlin.math.abs(
                        insideIconOffsetPaddingDp - com.example.model.TileInsideStyle.DEFAULT_OFFSET_PADDING_DP
                    ) <= 0.05f
                    val isDefaultLabelOffset = kotlin.math.abs(
                        insideLabelOffsetPaddingDp - com.example.model.TileInsideStyle.DEFAULT_OFFSET_PADDING_DP
                    ) <= 0.05f

                    val renderSublineStackDirect = hasInsideSubline &&
                        !hasInsideLabel &&
                        !hasInsideSubtitle &&
                        insideIconPosition == TileInsideIconPosition.CENTER &&
                        isDefaultIconOffset

                    val renderCompactCenteredLabelStack = (hasInsideLabel || hasInsideSubtitle) &&
                        insideIconPosition == TileInsideIconPosition.CENTER &&
                        insideLabelPosition == TileInsideLabelPosition.BOTTOM_CENTER &&
                        isDefaultIconOffset &&
                        isDefaultLabelOffset &&
                        resolvedBoxHeight <= 84.dp

                    val arcMarginDp = if (effectiveShowProgressArc && !isOutlineMode) strokeWidthDp.value * 2f + 6f else 6f

                    if (renderSublineStackDirect) {
                        val sublineSp = (insideMetrics.sublineFontSizeSp * compElements.innerScale).coerceIn(6.5f, 18f)
                        val sublineReserveDp = sublineSp * 1.25f + insideMetrics.verticalGapDp
                        val maxBadgeDp = (resolvedBoxHeight.value - arcMarginDp - sublineReserveDp).coerceIn(14f, 38f)
                        val compactBackdropSize = (effectiveInnerIconSize * 1.32f).coerceIn(14.dp, maxBadgeDp.dp.coerceAtLeast(14.dp))
                        val compactIconInBackdrop = if (effectiveIconBgEnabled) {
                            (compactBackdropSize * 0.66f).coerceIn(10.dp, effectiveInnerIconSize.coerceAtLeast(10.dp))
                        } else {
                            effectiveInnerIconSize.coerceAtMost(maxBadgeDp.dp)
                        }
                        val iconPart: @Composable () -> Unit = {
                            if (compElements.showIcon) {
                                Box(
                                    modifier = Modifier.tileIconBackdropModifier(
                                        enabled = effectiveIconBgEnabled,
                                        size = compactBackdropSize,
                                        shape = iconBackdropShape,
                                        style = iconBgStyle,
                                        fgColor = iconTint,
                                        gradientStart = animatedAccent,
                                        gradientEnd = colorScheme.tertiary,
                                        isDark = isDark,
                                        isActive = model.isActive
                                    ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    ComplicationCenterIcon(
                                        icon = model.icon,
                                        iconResId = model.iconResId,
                                        tint = iconInBgTint,
                                        size = compactIconInBackdrop,
                                        contentDescription = null
                                    )
                                }
                            }
                        }
                        val valuePart: @Composable () -> Unit = {
                            Text(
                                text = model.subline,
                                fontSize = sublineSp.sp,
                                fontWeight = FontWeight.Bold,
                                color = insideSublineColor,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.testTag("complication_inside_subline_${model.id}"),
                                style = TextStyle(
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                    fontFeatureSettings = "tnum"
                                )
                            )
                        }
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(
                                insideMetrics.verticalGapDp.dp,
                                Alignment.CenterVertically
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = insideMetrics.horizontalInsetDp.dp)
                        ) {
                            if (compElements.flipArrangement) {
                                valuePart()
                                iconPart()
                            } else {
                                iconPart()
                                valuePart()
                            }
                        }
                    } else if (renderCompactCenteredLabelStack) {
                        val labelLinesReserveDp = (if (hasInsideLabel) safeLabelSp.value * 1.25f else 0f) +
                            (if (hasInsideSubtitle) safeSubtitleSp.value * 1.25f + 1f else 0f) + 2f
                        val maxTopSlotDp = (resolvedBoxHeight.value - arcMarginDp - labelLinesReserveDp).coerceIn(14f, 38f)
                        val compactBackdropSize = (effectiveInnerIconSize * 1.32f).coerceIn(14.dp, maxTopSlotDp.dp.coerceAtLeast(14.dp))
                        val compactIconSize = if (effectiveIconBgEnabled) {
                            (compactBackdropSize * 0.66f).coerceIn(10.dp, effectiveInnerIconSize.coerceAtLeast(10.dp))
                        } else {
                            effectiveInnerIconSize.coerceAtMost(maxTopSlotDp.dp)
                        }
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(1.5.dp, Alignment.CenterVertically),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = insideMetrics.horizontalInsetDp.dp)
                        ) {
                            if (compElements.showIcon) {
                                Box(
                                    modifier = Modifier.tileIconBackdropModifier(
                                        enabled = effectiveIconBgEnabled,
                                        size = compactBackdropSize,
                                        shape = iconBackdropShape,
                                        style = iconBgStyle,
                                        fgColor = iconTint,
                                        gradientStart = animatedAccent,
                                        gradientEnd = colorScheme.tertiary,
                                        isDark = isDark,
                                        isActive = model.isActive
                                    ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    ComplicationCenterIcon(
                                        icon = model.icon,
                                        iconResId = model.iconResId,
                                        tint = iconInBgTint,
                                        size = compactIconSize,
                                        contentDescription = null
                                    )
                                }
                            }
                            if (hasInsideLabel) {
                                Text(
                                    text = insideLabelText ?: "",
                                    fontSize = safeLabelSp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = insideSublineColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.testTag("complication_inside_label_${model.id}"),
                                    style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                                )
                            }
                            if (hasInsideSubtitle) {
                                Text(
                                    text = insideSubtitleText ?: "",
                                    fontSize = safeSubtitleSp,
                                    fontWeight = FontWeight.Medium,
                                    color = insideSublineColor.copy(alpha = 0.80f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.testTag("complication_inside_subtitle_${model.id}"),
                                    style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                                )
                            }
                        }
                    } else {
                        TileInsideIconAndLabelLayout(
                            showInsideLabel = hasInsideLabel,
                            iconPosition = insideIconPosition,
                            labelPosition = insideLabelPosition,
                            iconPadding = safeIconPadDp,
                            labelPadding = safeLabelPadDp,
                            labelText = insideLabelText ?: "",
                            labelFontSize = safeLabelSp,
                            labelFontWeight = FontWeight.SemiBold,
                            labelColor = insideSublineColor,
                            showInsideSubtitle = hasInsideSubtitle,
                            subtitleText = insideSubtitleText ?: "",
                            subtitleFontSize = safeSubtitleSp,
                            subtitleColor = insideSublineColor.copy(alpha = 0.80f)
                        ) {
                            if (hasInsideSubline && !hasInsideLabel && !hasInsideSubtitle) {
                                val sublineSp = (insideMetrics.sublineFontSizeSp * compElements.innerScale).coerceIn(6.5f, 18f)
                                val sublineReserveDp = sublineSp * 1.25f + insideMetrics.verticalGapDp
                                val maxBadgeDp = (resolvedBoxHeight.value - arcMarginDp - sublineReserveDp).coerceIn(14f, 38f)
                                val compactBackdropSize = (effectiveInnerIconSize * 1.32f).coerceIn(14.dp, maxBadgeDp.dp.coerceAtLeast(14.dp))
                                val compactIconInBackdrop = if (effectiveIconBgEnabled) {
                                    (compactBackdropSize * 0.66f).coerceIn(10.dp, effectiveInnerIconSize.coerceAtLeast(10.dp))
                                } else {
                                    effectiveInnerIconSize.coerceAtMost(maxBadgeDp.dp)
                                }
                                val iconPart: @Composable () -> Unit = {
                                    if (compElements.showIcon) {
                                        Box(
                                            modifier = Modifier.tileIconBackdropModifier(
                                                enabled = effectiveIconBgEnabled,
                                                size = compactBackdropSize,
                                                shape = iconBackdropShape,
                                                style = iconBgStyle,
                                                fgColor = iconTint,
                                                gradientStart = animatedAccent,
                                                gradientEnd = colorScheme.tertiary,
                                                isDark = isDark,
                                                isActive = model.isActive
                                            ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            ComplicationCenterIcon(
                                                icon = model.icon,
                                                iconResId = model.iconResId,
                                                tint = iconInBgTint,
                                                size = compactIconInBackdrop,
                                                contentDescription = null
                                            )
                                        }
                                    }
                                }
                                val valuePart: @Composable () -> Unit = {
                                    Text(
                                        text = model.subline,
                                        fontSize = sublineSp.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = insideSublineColor,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.testTag("complication_inside_subline_${model.id}"),
                                        style = TextStyle(
                                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                                            fontFeatureSettings = "tnum"
                                        )
                                    )
                                }
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(
                                        insideMetrics.verticalGapDp.dp,
                                        Alignment.CenterVertically
                                    ),
                                    modifier = Modifier.padding(
                                        horizontal = if (effectiveIconBgEnabled) 2.dp else insideMetrics.horizontalInsetDp.dp
                                    )
                                ) {
                                    if (compElements.flipArrangement) {
                                        valuePart()
                                        iconPart()
                                    } else {
                                        iconPart()
                                        valuePart()
                                    }
                                }
                            } else {
                                Box(
                                    modifier = Modifier.tileIconBackdropModifier(
                                        enabled = effectiveIconBgEnabled,
                                        size = iconBackdropSize,
                                        shape = iconBackdropShape,
                                        style = iconBgStyle,
                                        fgColor = iconTint,
                                        gradientStart = animatedAccent,
                                        gradientEnd = colorScheme.tertiary,
                                        isDark = isDark,
                                        isActive = model.isActive
                                    ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (compElements.showIcon) {
                                        ComplicationCenterIcon(
                                            icon = model.icon,
                                            iconResId = model.iconResId,
                                            tint = iconInBgTint,
                                            size = effectiveInnerIconSize,
                                            contentDescription = null
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Below-Ring dynamic subline and/or Grid Tile title
            val showSublineBelow = showBelowSubline && compElements.showValue && model.sublinePlacement == ComplicationSublinePlacement.BELOW_RING && model.subline.isNotBlank()
            val showTitleBelow = showTitle && compElements.showTitle && !isCompactHeader && model.title.isNotBlank()

            if (showSublineBelow || showTitleBelow) {
                Spacer(modifier = Modifier.height(if (isCompactHeader || !showTitle) 2.dp else 5.dp))
            }

            if (showTitleBelow) {
                Text(
                    text = model.title,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.widthIn(max = if (customBoxWidth != null && customBoxWidth > 96.dp) customBoxWidth else 96.dp),
                    style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                )
            }

            if (showSublineBelow) {
                val isNarrowTallBelowSubline = customBoxWidth != null &&
                    customBoxHeight != null &&
                    customBoxWidth < 115.dp &&
                    customBoxHeight > customBoxWidth * 1.25f
                Text(
                    text = model.subline,
                    fontSize = if (isCompactHeader) 10.sp else 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = belowSublineColor,
                    maxLines = if (isNarrowTallBelowSubline) 2 else 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = if (isNarrowTallBelowSubline && customBoxWidth != null) {
                        Modifier.widthIn(max = customBoxWidth)
                    } else {
                        Modifier
                    },
                    style = TextStyle(
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                        fontFeatureSettings = "tnum"
                    )
                )
            }
        }
    }
}

internal data class ComplicationInsideMetrics(
    val iconSizeDp: Float,
    val sublineFontSizeSp: Float,
    val horizontalInsetDp: Float,
    val verticalGapDp: Float
)

/**
 * Computes responsive icon size, subline font size, and arc-aware horizontal inset
 * so complication sublines stay completely inside circular or shaped tile bounds
 * without clipping even when Advanced Edit Mode is turned off.
 */
internal fun resolveComplicationInsideMetrics(
    boxWidthDp: Float,
    boxHeightDp: Float,
    strokeWidthDp: Float,
    showProgressArc: Boolean,
    sublineText: String,
    isCompactHeader: Boolean,
    customIconSizeDp: Float? = null
): ComplicationInsideMetrics {
    val minSide = minOf(boxWidthDp, boxHeightDp).coerceAtLeast(32f)
    val arcInset = if (showProgressArc) (strokeWidthDp + 2.5f) else 2.5f
    val horizontalInset = (arcInset + (minSide * 0.05f)).coerceIn(5f, (minSide * 0.24f).coerceAtLeast(5f))
    val safeInnerWidth = (boxWidthDp - horizontalInset * 2f).coerceAtLeast(22f)
    val trimmedLen = sublineText.trim().length.coerceAtLeast(1)

    val baseSp = when {
        isCompactHeader || minSide <= 46f -> 8.5f
        minSide <= 58f -> 9.5f
        else -> 10.5f
    }
    val widthConstrainedSp = (safeInnerWidth / (trimmedLen * 0.62f)).coerceIn(6.5f, baseSp.coerceAtLeast(6.5f))
    val sublineSp = when {
        trimmedLen >= 7 -> minOf(widthConstrainedSp, baseSp - 1.5f).coerceAtLeast(6.5f)
        trimmedLen >= 5 -> minOf(widthConstrainedSp, baseSp - 0.8f).coerceAtLeast(7.0f)
        else -> widthConstrainedSp.coerceAtLeast(7.5f)
    }

    val safeInnerHeight = (boxHeightDp - arcInset * 2f).coerceAtLeast(24f)
    val estimatedSublineHeight = sublineSp * 1.25f
    val verticalGap = if (minSide <= 48f) 0.5f else 1.5f
    val maxIconForHeight = (safeInnerHeight - estimatedSublineHeight - verticalGap).coerceIn(14f, 34f)
    val defaultIconDp = if (isCompactHeader || minSide <= 48f) {
        (minSide * 0.44f).coerceIn(17f, 22f)
    } else {
        (minSide * 0.42f).coerceIn(22f, 30f)
    }
    val resolvedIconDp = (customIconSizeDp ?: defaultIconDp).coerceAtMost(maxIconForHeight)

    return ComplicationInsideMetrics(
        iconSizeDp = resolvedIconDp,
        sublineFontSizeSp = sublineSp,
        horizontalInsetDp = horizontalInset,
        verticalGapDp = verticalGap
    )
}

internal data class ComplicationForegroundColors(
    val iconTint: Color,
    val insideSublineColor: Color,
    val belowSublineColor: Color
)

internal fun resolveComplicationForegroundColors(
    isDark: Boolean,
    isActive: Boolean,
    isTransparentInner: Boolean,
    isInactiveTilesCustomized: Boolean,
    animatedAccent: Color,
    inactiveTileColor: Color,
    activeOnTileColor: Color,
    inactiveOnTileColor: Color,
    onSurfaceColor: Color,
    onSurfaceVariantColor: Color,
    inactiveIconTintOverride: Color? = null
): ComplicationForegroundColors {
    val iconTint = if (isTransparentInner) {
        if (isActive) {
            animatedAccent
        } else {
            inactiveIconTintOverride ?: if (isInactiveTilesCustomized) {
                inactiveTileColor
            } else if (isDark) {
                Color(0xFFCCCCCC)
            } else {
                Color(0xFF555555)
            }
        }
    } else if (isActive) {
        activeOnTileColor
    } else {
        inactiveIconTintOverride ?: if (isInactiveTilesCustomized) {
            inactiveOnTileColor
        } else {
            onSurfaceColor
        }
    }

    val insideSublineColor = if (isTransparentInner) {
        if (isActive) {
            animatedAccent
        } else {
            inactiveIconTintOverride?.copy(alpha = 0.92f) ?: if (isInactiveTilesCustomized) {
                inactiveTileColor
            } else if (isDark) {
                Color(0xFFCCCCCC)
            } else {
                onSurfaceVariantColor
            }
        }
    } else if (isActive) {
        activeOnTileColor.copy(alpha = 0.92f)
    } else {
        inactiveIconTintOverride?.copy(alpha = 0.92f) ?: if (isInactiveTilesCustomized) {
            inactiveOnTileColor.copy(alpha = 0.92f)
        } else {
            onSurfaceVariantColor
        }
    }

    val belowSublineColor = if (isDark) {
        Color.White.copy(alpha = 0.72f)
    } else {
        onSurfaceVariantColor
    }

    return ComplicationForegroundColors(
        iconTint = iconTint,
        insideSublineColor = insideSublineColor,
        belowSublineColor = belowSublineColor
    )
}

@Composable
private fun ComplicationCenterIcon(
    icon: ImageVector?,
    iconResId: Int?,
    tint: Color,
    size: Dp,
    contentDescription: String?
) {
    when {
        icon != null -> {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(size)
            )
        }
        iconResId != null -> {
            Image(
                painter = painterResource(id = iconResId),
                contentDescription = contentDescription,
                colorFilter = ColorFilter.tint(tint),
                modifier = Modifier.size(size)
            )
        }
        else -> {
            Icon(
                imageVector = Icons.Default.Speed,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(size)
            )
        }
    }
}

private class NormalizedShapeContour(
    val xs: FloatArray,
    val ys: FloatArray
) {
    val pointCount: Int get() = xs.size
}

/**
 * Samples the longest valid contour of [shapeItem] into normalized [0..1] coordinates,
 * enforces clockwise winding in screen coordinates (+y down), and rotates the starting
 * index to 12 o'clock (top-center). Returns null on any invalid/empty/degenerate shape
 * so the caller cleanly falls back to a circular arc without crashing.
 */
private fun buildNormalizedShapeContour(shapeItem: QsShapeItem): NormalizedShapeContour? {
    if (shapeItem.id == "circle" || shapeItem.pathData.isBlank()) return null
    return try {
        val rawPath = androidx.core.graphics.PathParser.createPathFromPathData(shapeItem.pathData)
        if (rawPath.isEmpty) return null

        val safeVpW = shapeItem.viewportWidth.takeIf { it.isFinite() && it > 0f } ?: 100f
        val safeVpH = shapeItem.viewportHeight.takeIf { it.isFinite() && it > 0f } ?: 100f

        val scaledPath = android.graphics.Path()
        val scaleMatrix = android.graphics.Matrix().apply {
            setScale(100f / safeVpW, 100f / safeVpH)
        }
        rawPath.transform(scaleMatrix, scaledPath)
        if (scaledPath.isEmpty) return null

        val inspectMeasure = android.graphics.PathMeasure(scaledPath, false)
        var bestContourIndex = -1
        var bestLength = 0f
        var currentIndex = 0
        do {
            val len = inspectMeasure.length
            if (len.isFinite() && len > bestLength) {
                bestLength = len
                bestContourIndex = currentIndex
            }
            currentIndex++
        } while (inspectMeasure.nextContour())

        if (bestContourIndex < 0 || !bestLength.isFinite() || bestLength <= 1f) return null

        val measure = android.graphics.PathMeasure(scaledPath, false)
        repeat(bestContourIndex) {
            if (!measure.nextContour()) return null
        }
        val totalLen = measure.length
        if (!totalLen.isFinite() || totalLen <= 1f) return null

        val sampleCount = 240
        val rawXs = FloatArray(sampleCount)
        val rawYs = FloatArray(sampleCount)
        val pos = FloatArray(2)
        var minX = Float.POSITIVE_INFINITY
        var maxX = Float.NEGATIVE_INFINITY
        var minY = Float.POSITIVE_INFINITY
        var maxY = Float.NEGATIVE_INFINITY

        for (i in 0 until sampleCount) {
            val dist = (i.toFloat() / sampleCount.toFloat()) * totalLen
            if (!measure.getPosTan(dist, pos, null)) return null
            val px = pos[0]
            val py = pos[1]
            if (!px.isFinite() || !py.isFinite()) return null
            rawXs[i] = px
            rawYs[i] = py
            if (px < minX) minX = px
            if (px > maxX) maxX = px
            if (py < minY) minY = py
            if (py > maxY) maxY = py
        }

        val spanX = maxX - minX
        val spanY = maxY - minY
        if (!spanX.isFinite() || !spanY.isFinite() || spanX <= 0.1f || spanY <= 0.1f) {
            return null
        }

        // Normalize into [0..1]: keep exact viewport alignment for standard paths,
        // and re-fit shifted/oversized custom paths cleanly into the canvas bounds.
        val outOfBounds = minX < -5f || minY < -5f || maxX > 105f || maxY > 105f
        val xs = FloatArray(sampleCount)
        val ys = FloatArray(sampleCount)
        var normMinX = Float.POSITIVE_INFINITY
        var normMaxX = Float.NEGATIVE_INFINITY
        var normMinY = Float.POSITIVE_INFINITY
        var normMaxY = Float.NEGATIVE_INFINITY

        for (i in 0 until sampleCount) {
            val nx = if (outOfBounds) ((rawXs[i] - minX) / spanX) else (rawXs[i] / 100f)
            val ny = if (outOfBounds) ((rawYs[i] - minY) / spanY) else (rawYs[i] / 100f)
            if (!nx.isFinite() || !ny.isFinite()) return null
            xs[i] = nx
            ys[i] = ny
            if (nx < normMinX) normMinX = nx
            if (nx > normMaxX) normMaxX = nx
            if (ny < normMinY) normMinY = ny
            if (ny > normMaxY) normMaxY = ny
        }

        // In screen coordinates (+x right, +y down), clockwise has signedArea < 0f.
        var signedArea = 0f
        for (i in 0 until sampleCount) {
            val next = (i + 1) % sampleCount
            signedArea += (xs[next] - xs[i]) * (ys[next] + ys[i])
        }
        if (!signedArea.isFinite()) return null
        if (signedArea > 0f) {
            xs.reverse()
            ys.reverse()
        }

        // Rotate start index to 12 o'clock (top-center, angle = -PI / 2).
        val cx = (normMinX + normMaxX) * 0.5f
        val cy = (normMinY + normMaxY) * 0.5f
        var startIdx = 0
        var bestAngleDiff = Double.POSITIVE_INFINITY
        for (i in 0 until sampleCount) {
            val dx = (xs[i] - cx).toDouble()
            val dy = (ys[i] - cy).toDouble()
            if (dx == 0.0 && dy == 0.0) continue
            var diff = atan2(dy, dx) - (-PI / 2.0)
            while (diff > PI) diff -= 2.0 * PI
            while (diff <= -PI) diff += 2.0 * PI
            val absDiff = abs(diff)
            if (absDiff < bestAngleDiff) {
                bestAngleDiff = absDiff
                startIdx = i
            }
        }

        if (startIdx == 0) {
            NormalizedShapeContour(xs, ys)
        } else {
            val rotatedXs = FloatArray(sampleCount)
            val rotatedYs = FloatArray(sampleCount)
            for (i in 0 until sampleCount) {
                val srcIdx = (startIdx + i) % sampleCount
                rotatedXs[i] = xs[srcIdx]
                rotatedYs[i] = ys[srcIdx]
            }
            NormalizedShapeContour(rotatedXs, rotatedYs)
        }
    } catch (_: Throwable) {
        null
    }
}
