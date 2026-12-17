package com.example.ui.overlay

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.example.data.PanelPreferences
import com.example.model.DEFAULT_LANDSCAPE_QS_TILE_SPACING_DP
import com.example.model.LargeTileCustomStyle
import com.example.model.LargeTileStylePreset
import com.example.model.TileIconBgStyle
import com.example.model.TileInsideIconPosition
import com.example.model.TileInsideLabelPosition
import com.example.model.TileInsideStyle
import com.example.ui.shape.QsShapeManager
import com.example.ui.theme.ExpressiveTheme
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class GlobalTileCustomizeTab(
    val id: String,
    val label: String,
    val icon: ImageVector
) {
    SHAPE("shape", "Shape", Icons.Default.Widgets),
    STYLE("style", "Style", Icons.Default.Palette),
    INSIDE("inside", "Inside", Icons.Default.Layers)
}

/**
 * Global tile customization bottom sheet launched from the Quick Settings Tile Editor's `+` menu.
 *
 * Separates global settings cleanly between **QS** (Expanded Quick Settings) and **QQS**
 * (Quick Quick Settings), defaulting to whichever mode is currently active in the editor.
 */
@Composable
fun GlobalTileInsideStylePopup(
    activePageCount: Int = 2,
    initialIsQqs: Boolean = false,
    embeddedInSplitPane: Boolean = false,
    openTrigger: Int = 0,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val isDeviceLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val allShapes by QsShapeManager.allShapes.collectAsState()

    var isQqsScope by remember(initialIsQqs, isDeviceLandscape) { mutableStateOf(initialIsQqs && !isDeviceLandscape) }
    val currentLocalScope = LocalTileStylingScope.current
    val isLandscapeQsScope = !isQqsScope && (currentLocalScope == TileStylingScope.LANDSCAPE_QS || isDeviceLandscape)
    var selectedTab by remember { mutableStateOf(GlobalTileCustomizeTab.SHAPE) }
    var shapeTarget by remember { mutableStateOf(GlobalShapeTarget.BOTH) }

    // --- QS Global State (Portrait QS + Landscape QS) ---
    val gridLayout by PanelPreferences.gridLayout.collectAsState()
    val qsLandscapeLayout by PanelPreferences.qsLandscapeLayout.collectAsState()
    val portraitQsEnabledTileShapeId by PanelPreferences.enabledTileShapeId.collectAsState()
    val portraitQsDisabledTileShapeId by PanelPreferences.disabledTileShapeId.collectAsState()
    val portraitQsReplaceXmlWithRounded by PanelPreferences.replaceCustomXmlWithRoundedShape.collectAsState()
    val portraitQsGlobalActiveCornerDp by PanelPreferences.globalTileActiveCornerDp.collectAsState()
    val portraitQsGlobalInactiveCornerDp by PanelPreferences.globalTileInactiveCornerDp.collectAsState()
    val portraitQsTileSpacingDp by PanelPreferences.advancedTileSpacingDp.collectAsState()
    val portraitQsTileHeightDp by PanelPreferences.advancedTileHeightDp.collectAsState()
    val portraitQsAdditionalRows by PanelPreferences.advancedAdditionalRows.collectAsState()
    val portraitQsSeparateRowHeight by PanelPreferences.advancedSeparateRowHeight.collectAsState()
    val portraitQsPageRowHeights by PanelPreferences.advancedPageRowHeights.collectAsState()
    val portraitQsAllowOverlapEditing by PanelPreferences.advancedAllowOverlapEditing.collectAsState()
    val portraitQsPerTileCustomShapes by PanelPreferences.tileCustomShapes.collectAsState()
    val portraitQsPerTileCustomInactiveShapes by PanelPreferences.tileCustomInactiveShapes.collectAsState()
    val portraitQsPerTileCornerStyles by PanelPreferences.tileCornerStyles.collectAsState()

    val portraitQsGlobalTileStyle by PanelPreferences.globalTileStyle.collectAsState()
    val portraitQsTileOutlineEnabled by PanelPreferences.tileOutlineEnabled.collectAsState()
    val portraitQsTileOutlineThicknessDp by PanelPreferences.tileOutlineThicknessDp.collectAsState()
    val portraitQsShowTileGradient by PanelPreferences.showQsTileGradient.collectAsState()
    val portraitQsEnableTileTopRim by PanelPreferences.enableTileTopRim.collectAsState()
    val portraitQsPerTileLargeStyles by PanelPreferences.largeTileStyles.collectAsState()
    val portraitQsAppWidgetRemoveBackground by PanelPreferences.appWidgetRemoveBackground.collectAsState()
    val portraitQsHideWidgetSubtitles by PanelPreferences.hideWidgetSubtitles.collectAsState()
    val portraitQsAppWidgetContentPaddingDp by PanelPreferences.appWidgetContentPaddingDp.collectAsState()
    val portraitQsAppWidgetWidthScale by PanelPreferences.appWidgetWidthScale.collectAsState()
    val portraitQsComplicationWidthScale by PanelPreferences.complicationWidthScale.collectAsState()

    val portraitQsIconPosition by PanelPreferences.tileInsideIconPosition.collectAsState()
    val portraitQsIconBgEnabled by PanelPreferences.tileIconBgEnabled.collectAsState()
    val portraitQsIconBgUseRounded by PanelPreferences.tileIconBgUseRounded.collectAsState()
    val portraitQsIconBgCornerDp by PanelPreferences.tileIconBgCornerDp.collectAsState()
    val portraitQsIconBgShapeId by PanelPreferences.tileIconBgShapeId.collectAsState()
    val portraitQsIconBgStyle by PanelPreferences.tileIconBgStyle.collectAsState()
    val portraitQsHideLabels by PanelPreferences.disableLabelsInExpanded.collectAsState()
    val portraitQsLabelsInside by PanelPreferences.tileLabelsInside.collectAsState()
    val portraitQsHideSubtitles by PanelPreferences.hideTileSubtitles.collectAsState()
    val portraitQsSubtitlesInside by PanelPreferences.tileSubtitlesInside.collectAsState()
    val portraitQsLabelPosition by PanelPreferences.tileInsideLabelPosition.collectAsState()
    val portraitQsIconSizeDp by PanelPreferences.tileInsideIconSizeDp.collectAsState()
    val portraitQsLabelSizeSp by PanelPreferences.tileInsideLabelSizeSp.collectAsState()
    val portraitQsIconOffsetPaddingDp by PanelPreferences.tileInsideIconOffsetPaddingDp.collectAsState()
    val portraitQsLabelOffsetPaddingDp by PanelPreferences.tileInsideLabelOffsetPaddingDp.collectAsState()
    val portraitQsPerTileInsideStyles by PanelPreferences.tileInsideStyles.collectAsState()

    val qsEnabledTileShapeId = if (isLandscapeQsScope) qsLandscapeLayout.globalSettings.enabledTileShapeId else portraitQsEnabledTileShapeId
    val qsDisabledTileShapeId = if (isLandscapeQsScope) qsLandscapeLayout.globalSettings.disabledTileShapeId else portraitQsDisabledTileShapeId
    val qsReplaceXmlWithRounded = if (isLandscapeQsScope) qsLandscapeLayout.globalSettings.replaceCustomXmlWithRoundedShape else portraitQsReplaceXmlWithRounded
    val qsGlobalActiveCornerDp = if (isLandscapeQsScope) qsLandscapeLayout.globalSettings.activeCornerDp else portraitQsGlobalActiveCornerDp
    val qsGlobalInactiveCornerDp = if (isLandscapeQsScope) qsLandscapeLayout.globalSettings.inactiveCornerDp else portraitQsGlobalInactiveCornerDp
    val qsTileSpacingDp = if (isLandscapeQsScope) qsLandscapeLayout.globalSettings.tileSpacingDp else portraitQsTileSpacingDp
    val qsTileHeightDp = if (isLandscapeQsScope) qsLandscapeLayout.globalSettings.tileHeightDp else portraitQsTileHeightDp
    val qsAdditionalRows = if (isLandscapeQsScope) qsLandscapeLayout.additionalRows else portraitQsAdditionalRows
    val qsSeparateRowHeight = if (isLandscapeQsScope) qsLandscapeLayout.globalSettings.separateRowHeight else portraitQsSeparateRowHeight
    val qsPageRowHeights = if (isLandscapeQsScope) qsLandscapeLayout.pageRowHeights else portraitQsPageRowHeights
    val qsAllowOverlapEditing = if (isLandscapeQsScope) qsLandscapeLayout.globalSettings.allowOverlapEditing else portraitQsAllowOverlapEditing
    val qsPerTileCustomShapes = if (isLandscapeQsScope) qsLandscapeLayout.tileCustomShapes else portraitQsPerTileCustomShapes
    val qsPerTileCustomInactiveShapes = if (isLandscapeQsScope) qsLandscapeLayout.tileCustomInactiveShapes else portraitQsPerTileCustomInactiveShapes
    val qsPerTileCornerStyles = if (isLandscapeQsScope) qsLandscapeLayout.tileCornerStyles else portraitQsPerTileCornerStyles

    val qsGlobalTileStyle = if (isLandscapeQsScope) qsLandscapeLayout.globalSettings.globalTileStyle else portraitQsGlobalTileStyle
    val qsTileOutlineEnabled = if (isLandscapeQsScope) qsLandscapeLayout.globalSettings.tileOutlineEnabled else portraitQsTileOutlineEnabled
    val qsTileOutlineThicknessDp = if (isLandscapeQsScope) qsLandscapeLayout.globalSettings.tileOutlineThicknessDp else portraitQsTileOutlineThicknessDp
    val qsShowTileGradient = if (isLandscapeQsScope) qsLandscapeLayout.globalSettings.showTileGradient else portraitQsShowTileGradient
    val qsEnableTileTopRim = if (isLandscapeQsScope) qsLandscapeLayout.globalSettings.enableTileTopRim else portraitQsEnableTileTopRim
    val qsPerTileLargeStyles = if (isLandscapeQsScope) qsLandscapeLayout.largeTileStyles else portraitQsPerTileLargeStyles
    val qsAppWidgetRemoveBackground = if (isLandscapeQsScope) qsLandscapeLayout.globalSettings.appWidgetRemoveBackground else portraitQsAppWidgetRemoveBackground
    val qsHideWidgetSubtitles = if (isLandscapeQsScope) qsLandscapeLayout.globalSettings.hideWidgetSubtitles else portraitQsHideWidgetSubtitles
    val qsAppWidgetContentPaddingDp = if (isLandscapeQsScope) qsLandscapeLayout.globalSettings.appWidgetContentPaddingDp else portraitQsAppWidgetContentPaddingDp
    val qsAppWidgetWidthScale = if (isLandscapeQsScope) qsLandscapeLayout.globalSettings.appWidgetWidthScale else portraitQsAppWidgetWidthScale
    val qsComplicationWidthScale = if (isLandscapeQsScope) qsLandscapeLayout.globalSettings.complicationWidthScale else portraitQsComplicationWidthScale

    val qsIconPosition = if (isLandscapeQsScope) qsLandscapeLayout.globalSettings.iconPosition else portraitQsIconPosition
    val qsIconBgEnabled = if (isLandscapeQsScope) qsLandscapeLayout.globalSettings.iconBgEnabled else portraitQsIconBgEnabled
    val qsIconBgUseRounded = if (isLandscapeQsScope) qsLandscapeLayout.globalSettings.iconBgUseRounded else portraitQsIconBgUseRounded
    val qsIconBgCornerDp = if (isLandscapeQsScope) qsLandscapeLayout.globalSettings.iconBgCornerDp else portraitQsIconBgCornerDp
    val qsIconBgShapeId = if (isLandscapeQsScope) qsLandscapeLayout.globalSettings.iconBgShapeId else portraitQsIconBgShapeId
    val qsIconBgStyle = if (isLandscapeQsScope) qsLandscapeLayout.globalSettings.iconBgStyle else portraitQsIconBgStyle
    val qsHideLabels = if (isLandscapeQsScope) qsLandscapeLayout.globalSettings.hideLabels else portraitQsHideLabels
    val qsLabelsInside = if (isLandscapeQsScope) qsLandscapeLayout.globalSettings.labelsInside else portraitQsLabelsInside
    val qsHideSubtitles = if (isLandscapeQsScope) qsLandscapeLayout.globalSettings.hideSubtitles else portraitQsHideSubtitles
    val qsSubtitlesInside = if (isLandscapeQsScope) qsLandscapeLayout.globalSettings.subtitlesInside else portraitQsSubtitlesInside
    val qsLabelPosition = if (isLandscapeQsScope) qsLandscapeLayout.globalSettings.labelPosition else portraitQsLabelPosition
    val qsIconSizeDp = if (isLandscapeQsScope) qsLandscapeLayout.globalSettings.iconSizeDp else portraitQsIconSizeDp
    val qsLabelSizeSp = if (isLandscapeQsScope) qsLandscapeLayout.globalSettings.labelSizeSp else portraitQsLabelSizeSp
    val qsIconOffsetPaddingDp = if (isLandscapeQsScope) qsLandscapeLayout.globalSettings.iconOffsetPaddingDp else portraitQsIconOffsetPaddingDp
    val qsLabelOffsetPaddingDp = if (isLandscapeQsScope) qsLandscapeLayout.globalSettings.labelOffsetPaddingDp else portraitQsLabelOffsetPaddingDp
    val qsPerTileInsideStyles = if (isLandscapeQsScope) qsLandscapeLayout.tileInsideStyles else portraitQsPerTileInsideStyles

    // --- QQS Global State ---
    val qqsGlobal by PanelPreferences.qqsGlobalTileSettings.collectAsState()
    var syncOnlyJustCompleted by remember { mutableStateOf(false) }
    var showSyncStyleDirectionPopup by remember { mutableStateOf(false) }
    LaunchedEffect(syncOnlyJustCompleted) {
        if (syncOnlyJustCompleted) {
            delay(1800)
            syncOnlyJustCompleted = false
        }
    }
    val qqsTileCount by PanelPreferences.qqsTileCount.collectAsState()
    val qqsTileSize by PanelPreferences.qqsTileSize.collectAsState()
    val qqsRowCount by PanelPreferences.qqsRowCount.collectAsState()
    val qqsPageRowHeights by PanelPreferences.qqsPageRowHeights.collectAsState()
    val qqsPerTileCustomShapes by PanelPreferences.qqsTileCustomShapes.collectAsState()
    val qqsPerTileCustomInactiveShapes by PanelPreferences.qqsTileCustomInactiveShapes.collectAsState()
    val qqsPerTileCornerStyles by PanelPreferences.qqsTileCornerStyles.collectAsState()
    val qqsPerTileLargeStyles by PanelPreferences.qqsLargeTileStyles.collectAsState()
    val qqsPerTileInsideStyles by PanelPreferences.qqsTileInsideStyles.collectAsState()

    // --- Effective Active Scope Values ---
    val enabledTileShapeId = if (isQqsScope) qqsGlobal.enabledTileShapeId else qsEnabledTileShapeId
    val disabledTileShapeId = if (isQqsScope) qqsGlobal.disabledTileShapeId else qsDisabledTileShapeId
    val replaceXmlWithRounded = if (isQqsScope) qqsGlobal.replaceCustomXmlWithRoundedShape else qsReplaceXmlWithRounded
    val globalActiveCornerDp = if (isQqsScope) qqsGlobal.activeCornerDp else qsGlobalActiveCornerDp
    val globalInactiveCornerDp = if (isQqsScope) qqsGlobal.inactiveCornerDp else qsGlobalInactiveCornerDp
    val advancedTileSpacingDp = if (isQqsScope) qqsGlobal.tileSpacingDp else qsTileSpacingDp
    val advancedTileHeightDp = if (isQqsScope) qqsGlobal.tileHeightDp else qsTileHeightDp
    val advancedAdditionalRows = if (isQqsScope) 0 else qsAdditionalRows
    val separateRowHeight = if (isQqsScope) qqsGlobal.separateRowHeight else qsSeparateRowHeight
    val pageRowHeights = if (isQqsScope) qqsPageRowHeights else qsPageRowHeights
    val advancedAllowOverlapEditing = if (isQqsScope) qqsGlobal.allowOverlapEditing else qsAllowOverlapEditing
    val perTileCustomShapes = if (isQqsScope) qqsPerTileCustomShapes else qsPerTileCustomShapes
    val perTileCustomInactiveShapes = if (isQqsScope) qqsPerTileCustomInactiveShapes else qsPerTileCustomInactiveShapes
    val perTileCornerStyles = if (isQqsScope) qqsPerTileCornerStyles else qsPerTileCornerStyles

    val globalTileStyle = if (isQqsScope) qqsGlobal.globalTileStyle else qsGlobalTileStyle
    val tileOutlineEnabled = if (isQqsScope) qqsGlobal.tileOutlineEnabled else qsTileOutlineEnabled
    val tileOutlineThicknessDp = if (isQqsScope) qqsGlobal.tileOutlineThicknessDp else qsTileOutlineThicknessDp
    val showQsTileGradient = if (isQqsScope) qqsGlobal.showTileGradient else qsShowTileGradient
    val enableTileTopRim = if (isQqsScope) qqsGlobal.enableTileTopRim else qsEnableTileTopRim
    val perTileLargeStyles = if (isQqsScope) qqsPerTileLargeStyles else qsPerTileLargeStyles
    val appWidgetRemoveBackground = if (isQqsScope) qqsGlobal.appWidgetRemoveBackground else qsAppWidgetRemoveBackground
    val hideWidgetSubtitles = if (isQqsScope) qqsGlobal.hideWidgetSubtitles else qsHideWidgetSubtitles
    val appWidgetContentPaddingDp = if (isQqsScope) qqsGlobal.appWidgetContentPaddingDp else qsAppWidgetContentPaddingDp
    val appWidgetWidthScale = if (isQqsScope) qqsGlobal.appWidgetWidthScale else qsAppWidgetWidthScale
    val complicationWidthScale = if (isQqsScope) qqsGlobal.complicationWidthScale else qsComplicationWidthScale

    val iconPosition = if (isQqsScope) qqsGlobal.iconPosition else qsIconPosition
    val iconBgEnabled = if (isQqsScope) qqsGlobal.iconBgEnabled else qsIconBgEnabled
    val iconBgUseRounded = if (isQqsScope) qqsGlobal.iconBgUseRounded else qsIconBgUseRounded
    val iconBgCornerDp = if (isQqsScope) qqsGlobal.iconBgCornerDp else qsIconBgCornerDp
    val iconBgShapeId = if (isQqsScope) qqsGlobal.iconBgShapeId else qsIconBgShapeId
    val iconBgStyle = if (isQqsScope) qqsGlobal.iconBgStyle else qsIconBgStyle
    val hideLabels = if (isQqsScope) qqsGlobal.hideLabels else qsHideLabels
    val labelsInside = if (isQqsScope) qqsGlobal.labelsInside else qsLabelsInside
    val hideSubtitles = if (isQqsScope) qqsGlobal.hideSubtitles else qsHideSubtitles
    val subtitlesInside = if (isQqsScope) qqsGlobal.subtitlesInside else qsSubtitlesInside
    val labelPosition = if (isQqsScope) qqsGlobal.labelPosition else qsLabelPosition
    val iconSizeDp = if (isQqsScope) qqsGlobal.iconSizeDp else qsIconSizeDp
    val labelSizeSp = if (isQqsScope) qqsGlobal.labelSizeSp else qsLabelSizeSp
    val iconOffsetPaddingDp = if (isQqsScope) qqsGlobal.iconOffsetPaddingDp else qsIconOffsetPaddingDp
    val labelOffsetPaddingDp = if (isQqsScope) qqsGlobal.labelOffsetPaddingDp else qsLabelOffsetPaddingDp
    val perTileInsideStyles = if (isQqsScope) qqsPerTileInsideStyles else qsPerTileInsideStyles

    val hasCustomRowHeightConfigured = advancedTileHeightDp > 0.5f || (!isQqsScope && separateRowHeight && pageRowHeights.isNotEmpty())

    val currentAsInsideStyle = remember(
        iconPosition,
        iconBgEnabled,
        iconBgUseRounded,
        iconBgCornerDp,
        iconBgShapeId,
        iconBgStyle,
        hideLabels,
        labelsInside,
        hideSubtitles,
        subtitlesInside,
        labelPosition,
        iconSizeDp,
        labelSizeSp,
        iconOffsetPaddingDp,
        labelOffsetPaddingDp
    ) {
        TileInsideStyle(
            iconPosition = iconPosition,
            iconBgEnabled = iconBgEnabled,
            iconBgUseRounded = iconBgUseRounded,
            iconBgCornerDp = iconBgCornerDp,
            iconBgShapeId = iconBgShapeId,
            iconBgStyle = iconBgStyle,
            hideLabel = hideLabels,
            labelsInside = labelsInside,
            labelPosition = labelPosition,
            iconSizeDp = iconSizeDp,
            labelSizeSp = labelSizeSp,
            iconOffsetPaddingDp = iconOffsetPaddingDp,
            labelOffsetPaddingDp = labelOffsetPaddingDp,
            hideSubtitle = hideSubtitles,
            subtitlesInside = subtitlesInside
        )
    }

    val perTileShapeOverrideCount = remember(perTileCustomShapes, perTileCustomInactiveShapes, perTileCornerStyles) {
        (perTileCustomShapes.keys + perTileCustomInactiveShapes.keys + perTileCornerStyles.keys).size
    }

    val isShapeCustomized = when {
        isQqsScope -> qqsGlobal.hasCustomShape || perTileShapeOverrideCount > 0
        isLandscapeQsScope -> {
            qsLandscapeLayout.globalSettings.hasCustomShapeForDefaultSpacing(DEFAULT_LANDSCAPE_QS_TILE_SPACING_DP) ||
                qsLandscapeLayout.additionalRows > 0 ||
                qsLandscapeLayout.pageRowHeights.isNotEmpty() ||
                perTileShapeOverrideCount > 0
        }
        else -> {
            replaceXmlWithRounded ||
                abs(globalActiveCornerDp - 22f) > 0.05f ||
                abs(globalInactiveCornerDp - 22f) > 0.05f ||
                abs(advancedTileSpacingDp - PanelPreferences.DEFAULT_ADVANCED_TILE_SPACING_DP) > 0.05f ||
                advancedTileHeightDp > 0.5f ||
                advancedAdditionalRows > 0 ||
                separateRowHeight ||
                pageRowHeights.isNotEmpty() ||
                advancedAllowOverlapEditing ||
                enabledTileShapeId != "circle" ||
                disabledTileShapeId != "circle" ||
                perTileShapeOverrideCount > 0
        }
    }

    val isStyleCustomized = when {
        isQqsScope -> qqsGlobal.hasCustomStyle || perTileLargeStyles.isNotEmpty()
        isLandscapeQsScope -> qsLandscapeLayout.globalSettings.hasCustomStyle || perTileLargeStyles.isNotEmpty()
        else -> {
            !globalTileStyle.isDefault ||
                tileOutlineEnabled ||
                abs(tileOutlineThicknessDp - 2.0f) > 0.05f ||
                showQsTileGradient ||
                enableTileTopRim ||
                appWidgetRemoveBackground ||
                !hideWidgetSubtitles ||
                abs(appWidgetContentPaddingDp - PanelPreferences.DEFAULT_APP_WIDGET_CONTENT_PADDING_DP) > 0.05f ||
                abs(appWidgetWidthScale - PanelPreferences.DEFAULT_TILE_WIDTH_SCALE) > 0.005f ||
                abs(complicationWidthScale - PanelPreferences.DEFAULT_TILE_WIDTH_SCALE) > 0.005f ||
                perTileLargeStyles.isNotEmpty()
        }
    }

    val isInsideCustomized = when {
        isQqsScope -> qqsGlobal.hasCustomInside || perTileInsideStyles.isNotEmpty()
        isLandscapeQsScope -> qsLandscapeLayout.globalSettings.hasCustomInside || perTileInsideStyles.isNotEmpty()
        else -> {
            iconPosition != TileInsideIconPosition.CENTER ||
                iconBgEnabled ||
                !iconBgUseRounded ||
                abs(iconBgCornerDp - 12f) > 0.05f ||
                iconBgShapeId != "circle" ||
                iconBgStyle != TileIconBgStyle.SOFT_TINTED ||
                hideLabels ||
                labelsInside ||
                hideSubtitles ||
                subtitlesInside ||
                labelPosition != TileInsideLabelPosition.BOTTOM_CENTER ||
                abs(iconSizeDp - TileInsideStyle.DEFAULT_ICON_SIZE_DP) > 0.05f ||
                abs(labelSizeSp - TileInsideStyle.DEFAULT_LABEL_SIZE_SP) > 0.05f ||
                abs(iconOffsetPaddingDp - TileInsideStyle.DEFAULT_OFFSET_PADDING_DP) > 0.05f ||
                abs(labelOffsetPaddingDp - TileInsideStyle.DEFAULT_OFFSET_PADDING_DP) > 0.05f ||
                perTileInsideStyles.isNotEmpty()
        }
    }

    val showResetForTab = when (selectedTab) {
        GlobalTileCustomizeTab.SHAPE -> isShapeCustomized
        GlobalTileCustomizeTab.STYLE -> isStyleCustomized
        GlobalTileCustomizeTab.INSIDE -> isInsideCustomized
    }

    val scopeLabel = if (isQqsScope) "QQS" else "QS"
    val totalRows = resolveEffectiveAdvancedRows(gridLayout.rows, advancedAdditionalRows, true)
    val (summaryTitle, summarySubtitle) = when (selectedTab) {
        GlobalTileCustomizeTab.SHAPE -> {
            val activeName = if (replaceXmlWithRounded) {
                "Rounded (${globalActiveCornerDp.roundToInt()} dp)"
            } else {
                QsShapeManager.getShapeItem(enabledTileShapeId).label
            }
            val heightText = if (advancedTileHeightDp > 0.5f) "${advancedTileHeightDp.roundToInt()}dp" else "Auto"
            val extraInfo = buildList {
                add(activeName)
                if (!isQqsScope && advancedAdditionalRows > 0) add("$totalRows rows")
                if (separateRowHeight) add("Per-row H")
                if (advancedAllowOverlapEditing) add("Free Placement")
                add("Gap ${advancedTileSpacingDp.roundToInt()}dp")
                if (advancedTileHeightDp > 0.5f) add("H $heightText")
            }
            "$scopeLabel Global Shape" to extraInfo.joinToString(" • ")
        }
        GlobalTileCustomizeTab.STYLE -> {
            val parts = buildList {
                add(globalTileStyle.preset.label)
                if (tileOutlineEnabled) add("Outline ${(tileOutlineThicknessDp * 10f).roundToInt() / 10f}dp")
                if (showQsTileGradient) add("Gradient")
                if (enableTileTopRim) add("Top Rim")
                if (abs(appWidgetContentPaddingDp) > 0.05f) add("Widget Pad ${appWidgetContentPaddingDp.roundToInt()}dp")
                if (abs(complicationWidthScale - PanelPreferences.DEFAULT_TILE_WIDTH_SCALE) > 0.005f) {
                    add("Comp ${(complicationWidthScale * 100f).roundToInt()}%")
                }
            }
            "$scopeLabel Global Style" to parts.joinToString(" • ")
        }
        GlobalTileCustomizeTab.INSIDE -> {
            val subtitle = buildString {
                append(
                    when {
                        !iconBgEnabled -> "No backdrop"
                        else -> "${iconBgStyle.label} backdrop"
                    }
                )
                append(" • ")
                append(
                    when {
                        hideLabels -> "Labels hidden"
                        labelsInside -> "Inside (${labelPosition.label})"
                        isQqsScope -> "No outside labels"
                        else -> "Labels below"
                    }
                )
                if (!hideLabels) {
                    append(" • ")
                    append(
                        when {
                            hideSubtitles -> "Subtitles hidden"
                            subtitlesInside -> "Subtitles inside"
                            isQqsScope -> "No outside subtitles"
                            else -> "Subtitles below"
                        }
                    )
                }
            }
            "$scopeLabel Icon: ${iconPosition.label}" to subtitle
        }
    }

    val tabItems = remember(isShapeCustomized, isStyleCustomized, isInsideCustomized) {
        GlobalTileCustomizeTab.entries.map { tab ->
            ExpressiveTabItem(
                value = tab,
                label = tab.label,
                icon = tab.icon,
                hasDot = when (tab) {
                    GlobalTileCustomizeTab.SHAPE -> isShapeCustomized
                    GlobalTileCustomizeTab.STYLE -> isStyleCustomized
                    GlobalTileCustomizeTab.INSIDE -> isInsideCustomized
                },
                testTag = "global_tile_tab_${tab.id}"
            )
        }
    }

    val currentTabCategories: List<ExpressiveCategoryItem> = when (selectedTab) {
        GlobalTileCustomizeTab.SHAPE -> buildGlobalShapeCategoryItems(
            allShapes = allShapes,
            baseRows = if (isQqsScope) qqsRowCount else gridLayout.rows.coerceAtLeast(1),
            shapeTarget = shapeTarget,
            onShapeTargetChange = { nextTarget ->
                shapeTarget = nextTarget
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            },
            replaceXmlWithRounded = replaceXmlWithRounded,
            globalActiveCornerDp = globalActiveCornerDp,
            globalInactiveCornerDp = globalInactiveCornerDp,
            advancedTileSpacingDp = advancedTileSpacingDp,
            advancedTileHeightDp = advancedTileHeightDp,
            advancedAdditionalRows = advancedAdditionalRows,
            advancedAllowOverlapEditing = advancedAllowOverlapEditing,
            enabledTileShapeId = enabledTileShapeId,
            disabledTileShapeId = disabledTileShapeId,
            onReplaceXmlChange = { replace ->
                when {
                    isQqsScope -> PanelPreferences.updateQqsGlobalTileSettings(context) {
                        it.copy(replaceCustomXmlWithRoundedShape = replace)
                    }
                    isLandscapeQsScope -> PanelPreferences.updateQsLandscapeGlobalSettings(context) {
                        it.copy(replaceCustomXmlWithRoundedShape = replace)
                    }
                    else -> PanelPreferences.setReplaceCustomXmlWithRoundedShape(context, replace)
                }
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            },
            onActiveCornerChange = { nextDp ->
                when {
                    isQqsScope -> PanelPreferences.updateQqsGlobalTileSettings(context) { it.copy(activeCornerDp = nextDp) }
                    isLandscapeQsScope -> PanelPreferences.updateQsLandscapeGlobalSettings(context) { it.copy(activeCornerDp = nextDp) }
                    else -> PanelPreferences.setGlobalTileActiveCornerDp(context, nextDp)
                }
            },
            onInactiveCornerChange = { nextDp ->
                when {
                    isQqsScope -> PanelPreferences.updateQqsGlobalTileSettings(context) { it.copy(inactiveCornerDp = nextDp) }
                    isLandscapeQsScope -> PanelPreferences.updateQsLandscapeGlobalSettings(context) { it.copy(inactiveCornerDp = nextDp) }
                    else -> PanelPreferences.setGlobalTileInactiveCornerDp(context, nextDp)
                }
            },
            onTileSpacingChange = { nextSpacing ->
                when {
                    isQqsScope -> PanelPreferences.updateQqsGlobalTileSettings(context) { it.copy(tileSpacingDp = nextSpacing) }
                    isLandscapeQsScope -> PanelPreferences.updateQsLandscapeGlobalSettings(context) { it.copy(tileSpacingDp = nextSpacing) }
                    else -> PanelPreferences.setAdvancedTileSpacingDp(context, nextSpacing)
                }
            },
            onTileHeightChange = { nextHeight ->
                when {
                    isQqsScope -> PanelPreferences.updateQqsGlobalTileSettings(context) { it.copy(tileHeightDp = nextHeight) }
                    isLandscapeQsScope -> PanelPreferences.updateQsLandscapeGlobalSettings(context) { it.copy(tileHeightDp = nextHeight) }
                    else -> PanelPreferences.setAdvancedTileHeightDp(context, nextHeight)
                }
            },
            onAdditionalRowsChange = { nextExtraRows ->
                if (!isQqsScope) {
                    if (isLandscapeQsScope) {
                        PanelPreferences.setQsLandscapeAdditionalRows(context, nextExtraRows)
                    } else {
                        PanelPreferences.setAdvancedAdditionalRows(context, nextExtraRows)
                    }
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
            },
            onAllowOverlapEditingChange = { allowOverlap ->
                when {
                    isQqsScope -> PanelPreferences.updateQqsGlobalTileSettings(context) {
                        it.copy(allowOverlapEditing = allowOverlap)
                    }
                    isLandscapeQsScope -> PanelPreferences.updateQsLandscapeGlobalSettings(context) {
                        it.copy(allowOverlapEditing = allowOverlap)
                    }
                    else -> PanelPreferences.setAdvancedAllowOverlapEditing(context, allowOverlap)
                }
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            },
            onSelectShape = { target, shapeId ->
                when {
                    isQqsScope -> PanelPreferences.updateQqsGlobalTileSettings(context) { cur ->
                        when (target) {
                            GlobalShapeTarget.BOTH -> cur.copy(
                                enabledTileShapeId = shapeId,
                                disabledTileShapeId = shapeId
                            )
                            GlobalShapeTarget.ACTIVE -> cur.copy(enabledTileShapeId = shapeId)
                            GlobalShapeTarget.INACTIVE -> cur.copy(disabledTileShapeId = shapeId)
                        }
                    }
                    isLandscapeQsScope -> PanelPreferences.updateQsLandscapeGlobalSettings(context) { cur ->
                        when (target) {
                            GlobalShapeTarget.BOTH -> cur.copy(
                                enabledTileShapeId = shapeId,
                                disabledTileShapeId = shapeId
                            )
                            GlobalShapeTarget.ACTIVE -> cur.copy(enabledTileShapeId = shapeId)
                            GlobalShapeTarget.INACTIVE -> cur.copy(disabledTileShapeId = shapeId)
                        }
                    }
                    else -> {
                        when (target) {
                            GlobalShapeTarget.BOTH -> {
                                PanelPreferences.setEnabledTileShapeId(context, shapeId)
                                PanelPreferences.setDisabledTileShapeId(context, shapeId)
                            }
                            GlobalShapeTarget.ACTIVE -> {
                                PanelPreferences.setEnabledTileShapeId(context, shapeId)
                            }
                            GlobalShapeTarget.INACTIVE -> {
                                PanelPreferences.setDisabledTileShapeId(context, shapeId)
                            }
                        }
                    }
                }
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            },
            isQqsMode = isQqsScope,
            defaultTileSpacingDp = if (isLandscapeQsScope) DEFAULT_LANDSCAPE_QS_TILE_SPACING_DP else PanelPreferences.DEFAULT_ADVANCED_TILE_SPACING_DP
        )

        GlobalTileCustomizeTab.STYLE -> buildGlobalStyleCategoryItems(
            globalTileStyle = globalTileStyle,
            tileOutlineEnabled = tileOutlineEnabled,
            tileOutlineThicknessDp = tileOutlineThicknessDp,
            showQsTileGradient = showQsTileGradient,
            enableTileTopRim = enableTileTopRim,
            appWidgetRemoveBackground = appWidgetRemoveBackground,
            hideWidgetSubtitles = hideWidgetSubtitles,
            appWidgetContentPaddingDp = appWidgetContentPaddingDp,
            appWidgetWidthScale = appWidgetWidthScale,
            complicationWidthScale = complicationWidthScale,
            onGlobalTileStyleChange = { updated ->
                when {
                    isQqsScope -> PanelPreferences.updateQqsGlobalTileSettings(context) {
                        it.copy(globalTileStyle = updated ?: LargeTileCustomStyle())
                    }
                    isLandscapeQsScope -> PanelPreferences.updateQsLandscapeGlobalSettings(context) {
                        it.copy(globalTileStyle = updated ?: LargeTileCustomStyle())
                    }
                    else -> PanelPreferences.setGlobalTileStyle(context, updated)
                }
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            },
            onTileOutlineEnabledChange = { enabled ->
                when {
                    isQqsScope -> PanelPreferences.updateQqsGlobalTileSettings(context) { cur ->
                        val nextStyle = if (!enabled && cur.globalTileStyle.preset == LargeTileStylePreset.OUTLINE) {
                            cur.globalTileStyle.copy(preset = LargeTileStylePreset.DEFAULT)
                        } else cur.globalTileStyle
                        cur.copy(tileOutlineEnabled = enabled, globalTileStyle = nextStyle)
                    }
                    isLandscapeQsScope -> PanelPreferences.updateQsLandscapeGlobalSettings(context) { cur ->
                        val nextStyle = if (!enabled && cur.globalTileStyle.preset == LargeTileStylePreset.OUTLINE) {
                            cur.globalTileStyle.copy(preset = LargeTileStylePreset.DEFAULT)
                        } else cur.globalTileStyle
                        cur.copy(tileOutlineEnabled = enabled, globalTileStyle = nextStyle)
                    }
                    else -> {
                        PanelPreferences.setTileOutlineEnabled(context, enabled)
                        if (!enabled && globalTileStyle.preset == LargeTileStylePreset.OUTLINE) {
                            val cleared = globalTileStyle.copy(preset = LargeTileStylePreset.DEFAULT)
                            PanelPreferences.setGlobalTileStyle(context, cleared.takeIf { !it.isDefault })
                        }
                    }
                }
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            },
            onTileOutlineThicknessChange = { thickness ->
                when {
                    isQqsScope -> PanelPreferences.updateQqsGlobalTileSettings(context) {
                        it.copy(tileOutlineThicknessDp = thickness)
                    }
                    isLandscapeQsScope -> PanelPreferences.updateQsLandscapeGlobalSettings(context) {
                        it.copy(tileOutlineThicknessDp = thickness)
                    }
                    else -> PanelPreferences.setTileOutlineThicknessDp(context, thickness)
                }
            },
            onShowQsTileGradientChange = { enabled ->
                when {
                    isQqsScope -> PanelPreferences.updateQqsGlobalTileSettings(context) { cur ->
                        val nextStyle = if (!enabled && cur.globalTileStyle.preset == LargeTileStylePreset.GRADIENT) {
                            cur.globalTileStyle.copy(preset = LargeTileStylePreset.DEFAULT)
                        } else cur.globalTileStyle
                        cur.copy(showTileGradient = enabled, globalTileStyle = nextStyle)
                    }
                    isLandscapeQsScope -> PanelPreferences.updateQsLandscapeGlobalSettings(context) { cur ->
                        val nextStyle = if (!enabled && cur.globalTileStyle.preset == LargeTileStylePreset.GRADIENT) {
                            cur.globalTileStyle.copy(preset = LargeTileStylePreset.DEFAULT)
                        } else cur.globalTileStyle
                        cur.copy(showTileGradient = enabled, globalTileStyle = nextStyle)
                    }
                    else -> {
                        PanelPreferences.setShowQsTileGradient(context, enabled)
                        if (!enabled && globalTileStyle.preset == LargeTileStylePreset.GRADIENT) {
                            val cleared = globalTileStyle.copy(preset = LargeTileStylePreset.DEFAULT)
                            PanelPreferences.setGlobalTileStyle(context, cleared.takeIf { !it.isDefault })
                        }
                    }
                }
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            },
            onEnableTileTopRimChange = { enabled ->
                when {
                    isQqsScope -> PanelPreferences.updateQqsGlobalTileSettings(context) { cur ->
                        val nextStyle = if (cur.globalTileStyle.topRimOverride != null) {
                            cur.globalTileStyle.copy(topRimOverride = null)
                        } else cur.globalTileStyle
                        cur.copy(enableTileTopRim = enabled, globalTileStyle = nextStyle)
                    }
                    isLandscapeQsScope -> PanelPreferences.updateQsLandscapeGlobalSettings(context) { cur ->
                        val nextStyle = if (cur.globalTileStyle.topRimOverride != null) {
                            cur.globalTileStyle.copy(topRimOverride = null)
                        } else cur.globalTileStyle
                        cur.copy(enableTileTopRim = enabled, globalTileStyle = nextStyle)
                    }
                    else -> {
                        PanelPreferences.setEnableTileTopRim(context, enabled)
                        if (globalTileStyle.topRimOverride != null) {
                            val cleared = globalTileStyle.copy(topRimOverride = null)
                            PanelPreferences.setGlobalTileStyle(context, cleared.takeIf { !it.isDefault })
                        }
                    }
                }
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            },
            onAppWidgetRemoveBackgroundChange = { removeBg ->
                when {
                    isQqsScope -> PanelPreferences.updateQqsGlobalTileSettings(context) {
                        it.copy(appWidgetRemoveBackground = removeBg)
                    }
                    isLandscapeQsScope -> PanelPreferences.updateQsLandscapeGlobalSettings(context) {
                        it.copy(appWidgetRemoveBackground = removeBg)
                    }
                    else -> PanelPreferences.setAppWidgetRemoveBackground(context, removeBg)
                }
            },
            onHideWidgetSubtitlesChange = { hideSubs ->
                when {
                    isQqsScope -> PanelPreferences.updateQqsGlobalTileSettings(context) {
                        it.copy(hideWidgetSubtitles = hideSubs)
                    }
                    isLandscapeQsScope -> PanelPreferences.updateQsLandscapeGlobalSettings(context) {
                        it.copy(hideWidgetSubtitles = hideSubs)
                    }
                    else -> PanelPreferences.setHideWidgetSubtitles(context, hideSubs)
                }
            },
            onAppWidgetContentPaddingChange = { padDp ->
                when {
                    isQqsScope -> PanelPreferences.updateQqsGlobalTileSettings(context) {
                        it.copy(appWidgetContentPaddingDp = padDp)
                    }
                    isLandscapeQsScope -> PanelPreferences.updateQsLandscapeGlobalSettings(context) {
                        it.copy(appWidgetContentPaddingDp = padDp)
                    }
                    else -> PanelPreferences.setAppWidgetContentPaddingDp(context, padDp)
                }
            },
            onAppWidgetWidthScaleChange = { scale ->
                when {
                    isQqsScope -> PanelPreferences.updateQqsGlobalTileSettings(context) {
                        it.copy(appWidgetWidthScale = scale)
                    }
                    isLandscapeQsScope -> PanelPreferences.updateQsLandscapeGlobalSettings(context) {
                        it.copy(appWidgetWidthScale = scale)
                    }
                    else -> PanelPreferences.setAppWidgetWidthScale(context, scale)
                }
            },
            onComplicationWidthScaleChange = { scale ->
                when {
                    isQqsScope -> PanelPreferences.updateQqsGlobalTileSettings(context) {
                        it.copy(complicationWidthScale = scale)
                    }
                    isLandscapeQsScope -> PanelPreferences.updateQsLandscapeGlobalSettings(context) {
                        it.copy(complicationWidthScale = scale)
                    }
                    else -> PanelPreferences.setComplicationWidthScale(context, scale)
                }
            }
        )

        GlobalTileCustomizeTab.INSIDE -> buildTileInsideCategoryItems(
            tileId = if (isQqsScope) "global_qqs" else if (isLandscapeQsScope) "global_qs_landscape" else "global",
            currentInsideStyle = currentAsInsideStyle,
            globalIconPosition = TileInsideIconPosition.CENTER,
            globalIconBgEnabled = false,
            globalIconBgUseRounded = true,
            globalIconBgCornerDp = 12.0f,
            globalIconBgShapeId = "circle",
            globalIconBgStyle = TileIconBgStyle.SOFT_TINTED,
            globalHideLabels = false,
            globalLabelsInside = false,
            globalHideSubtitles = false,
            globalSubtitlesInside = false,
            globalLabelPosition = TileInsideLabelPosition.BOTTOM_CENTER,
            globalIconSizeDp = TileInsideStyle.DEFAULT_ICON_SIZE_DP,
            globalLabelSizeSp = TileInsideStyle.DEFAULT_LABEL_SIZE_SP,
            globalIconOffsetPaddingDp = TileInsideStyle.DEFAULT_OFFSET_PADDING_DP,
            globalLabelOffsetPaddingDp = TileInsideStyle.DEFAULT_OFFSET_PADDING_DP,
            allShapes = allShapes,
            tagPrefix = "global_inside_cat",
            onInsideStyleChange = { updated ->
                val next = updated ?: TileInsideStyle()
                val nextIconPos = next.iconPosition ?: TileInsideIconPosition.CENTER
                val nextBgEnabled = next.iconBgEnabled ?: false
                val nextBgRounded = next.iconBgUseRounded ?: true
                val nextBgCorner = next.iconBgCornerDp ?: 12.0f
                val nextBgShape = next.iconBgShapeId ?: "circle"
                val nextBgStyle = next.iconBgStyle ?: TileIconBgStyle.SOFT_TINTED
                val nextHideLabels = next.hideLabel ?: false
                val nextLabelsInside = next.labelsInside ?: false
                val nextHideSubtitles = next.hideSubtitle ?: false
                val nextSubtitlesInside = next.subtitlesInside ?: false
                val nextLabelPos = next.labelPosition ?: TileInsideLabelPosition.BOTTOM_CENTER
                val nextIconSize = next.iconSizeDp ?: TileInsideStyle.DEFAULT_ICON_SIZE_DP
                val nextLabelSize = next.labelSizeSp ?: TileInsideStyle.DEFAULT_LABEL_SIZE_SP
                val nextIconPad = next.iconOffsetPaddingDp ?: TileInsideStyle.DEFAULT_OFFSET_PADDING_DP
                val nextLabelPad = next.labelOffsetPaddingDp ?: TileInsideStyle.DEFAULT_OFFSET_PADDING_DP

                when {
                    isQqsScope -> {
                        val iconSizeChanged = abs(nextIconSize - iconSizeDp) > 0.01f
                        PanelPreferences.updateQqsGlobalTileSettings(context) { cur ->
                            cur.copy(
                                iconPosition = nextIconPos,
                                iconBgEnabled = nextBgEnabled,
                                iconBgUseRounded = nextBgRounded,
                                iconBgCornerDp = nextBgCorner,
                                iconBgShapeId = nextBgShape,
                                iconBgStyle = nextBgStyle,
                                hideLabels = nextHideLabels,
                                labelsInside = nextLabelsInside,
                                hideSubtitles = nextHideSubtitles,
                                subtitlesInside = nextSubtitlesInside,
                                labelPosition = nextLabelPos,
                                iconSizeDp = nextIconSize,
                                iconSizeCustomized = cur.iconSizeCustomized || iconSizeChanged || abs(nextIconSize - TileInsideStyle.DEFAULT_ICON_SIZE_DP) > 0.05f,
                                labelSizeSp = nextLabelSize,
                                iconOffsetPaddingDp = nextIconPad,
                                labelOffsetPaddingDp = nextLabelPad
                            )
                        }
                    }
                    isLandscapeQsScope -> {
                        val iconSizeChanged = abs(nextIconSize - iconSizeDp) > 0.01f
                        PanelPreferences.updateQsLandscapeGlobalSettings(context) { cur ->
                            cur.copy(
                                iconPosition = nextIconPos,
                                iconBgEnabled = nextBgEnabled,
                                iconBgUseRounded = nextBgRounded,
                                iconBgCornerDp = nextBgCorner,
                                iconBgShapeId = nextBgShape,
                                iconBgStyle = nextBgStyle,
                                hideLabels = nextHideLabels,
                                labelsInside = nextLabelsInside,
                                hideSubtitles = nextHideSubtitles,
                                subtitlesInside = nextSubtitlesInside,
                                labelPosition = nextLabelPos,
                                iconSizeDp = nextIconSize,
                                iconSizeCustomized = cur.iconSizeCustomized || iconSizeChanged || abs(nextIconSize - TileInsideStyle.DEFAULT_ICON_SIZE_DP) > 0.05f,
                                labelSizeSp = nextLabelSize,
                                iconOffsetPaddingDp = nextIconPad,
                                labelOffsetPaddingDp = nextLabelPad
                            )
                        }
                    }
                    else -> {
                        if (nextIconPos != iconPosition) {
                            PanelPreferences.setTileInsideIconPosition(context, nextIconPos)
                        }
                        if (nextBgEnabled != iconBgEnabled) {
                            PanelPreferences.setTileIconBgEnabled(context, nextBgEnabled)
                        }
                        if (nextBgRounded != iconBgUseRounded) {
                            PanelPreferences.setTileIconBgUseRounded(context, nextBgRounded)
                        }
                        if (abs(nextBgCorner - iconBgCornerDp) > 0.01f) {
                            PanelPreferences.setTileIconBgCornerDp(context, nextBgCorner)
                        }
                        if (nextBgShape != iconBgShapeId) {
                            PanelPreferences.setTileIconBgShapeId(context, nextBgShape)
                        }
                        if (nextBgStyle != iconBgStyle) {
                            PanelPreferences.setTileIconBgStyle(context, nextBgStyle)
                        }
                        if (nextHideLabels != hideLabels) {
                            PanelPreferences.setDisableLabelsInExpanded(context, nextHideLabels)
                        }
                        if (nextLabelsInside != labelsInside) {
                            PanelPreferences.setTileLabelsInside(context, nextLabelsInside)
                        }
                        if (nextHideSubtitles != hideSubtitles) {
                            PanelPreferences.setHideTileSubtitles(context, nextHideSubtitles)
                        }
                        if (nextSubtitlesInside != subtitlesInside) {
                            PanelPreferences.setTileSubtitlesInside(context, nextSubtitlesInside)
                        }
                        if (nextLabelPos != labelPosition) {
                            PanelPreferences.setTileInsideLabelPosition(context, nextLabelPos)
                        }
                        if (abs(nextIconSize - iconSizeDp) > 0.01f) {
                            PanelPreferences.setTileInsideIconSizeDp(context, nextIconSize)
                        }
                        if (abs(nextLabelSize - labelSizeSp) > 0.01f) {
                            PanelPreferences.setTileInsideLabelSizeSp(context, nextLabelSize)
                        }
                        if (abs(nextIconPad - iconOffsetPaddingDp) > 0.01f) {
                            PanelPreferences.setTileInsideIconOffsetPaddingDp(context, nextIconPad)
                        }
                        if (abs(nextLabelPad - labelOffsetPaddingDp) > 0.01f) {
                            PanelPreferences.setTileInsideLabelOffsetPaddingDp(context, nextLabelPad)
                        }
                    }
                }
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
        )
    }

    val activeTabNotice: (@Composable () -> Unit)? = when (selectedTab) {
        GlobalTileCustomizeTab.SHAPE -> if (perTileShapeOverrideCount > 0) {
            {
                GlobalOverridesNoticeBanner(
                    message = "$perTileShapeOverrideCount $scopeLabel tile(s) have custom shape or corner overrides",
                    testTag = "global_shape_clear_overrides_btn",
                    onApplyToAll = {
                        when {
                            isQqsScope -> {
                                PanelPreferences.resetAllQqsTileCustomShapes(context)
                                PanelPreferences.resetAllQqsTileCornerStyles(context)
                            }
                            isLandscapeQsScope -> {
                                PanelPreferences.resetAllQsLandscapeTileCustomShapes(context)
                                PanelPreferences.resetAllQsLandscapeTileCornerStyles(context)
                            }
                            else -> {
                                PanelPreferences.resetAllTileCustomShapes(context)
                                PanelPreferences.resetAllTileCornerStyles(context)
                            }
                        }
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                )
            }
        } else null

        GlobalTileCustomizeTab.STYLE -> if (perTileLargeStyles.isNotEmpty()) {
            {
                GlobalOverridesNoticeBanner(
                    message = "${perTileLargeStyles.size} $scopeLabel tile(s) have custom per-tile style overrides",
                    testTag = "global_style_clear_overrides_btn",
                    onApplyToAll = {
                        when {
                            isQqsScope -> PanelPreferences.resetAllQqsLargeTileStyles(context)
                            isLandscapeQsScope -> PanelPreferences.resetAllQsLandscapeLargeTileStyles(context)
                            else -> PanelPreferences.resetAllLargeTileStyles(context)
                        }
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                )
            }
        } else null

        GlobalTileCustomizeTab.INSIDE -> if (perTileInsideStyles.isNotEmpty()) {
            {
                GlobalOverridesNoticeBanner(
                    message = "${perTileInsideStyles.size} $scopeLabel tile(s) have custom inside overrides",
                    testTag = "global_inside_clear_overrides_btn",
                    onApplyToAll = {
                        when {
                            isQqsScope -> PanelPreferences.resetAllQqsTileInsideStyles(context)
                            isLandscapeQsScope -> PanelPreferences.resetAllQsLandscapeTileInsideStyles(context)
                            else -> PanelPreferences.resetAllTileInsideStyles(context)
                        }
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                )
            }
        } else null
    }

    val combinedNotice: (@Composable () -> Unit)? = if (!isDeviceLandscape || activeTabNotice != null) {
        {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (!isDeviceLandscape) {
                    QqsSyncStyleBar(
                        syncJustCompleted = syncOnlyJustCompleted,
                        onSyncStyleClick = {
                            showSyncStyleDirectionPopup = true
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    )
                }
                activeTabNotice?.invoke()
            }
        }
    } else null

    val previewScope = when {
        isQqsScope -> TileStylingScope.QQS
        isLandscapeQsScope -> TileStylingScope.LANDSCAPE_QS
        else -> TileStylingScope.PORTRAIT_QS
    }

    ExpressiveCustomizeBottomSheetShell(
        animationKey = when {
            isQqsScope -> "global_qqs_tile_customize"
            isLandscapeQsScope -> "global_landscape_qs_tile_customize"
            else -> "global_tile_customize"
        },
        tabKey = selectedTab,
        title = when {
            isQqsScope -> "Global QQS Style"
            isLandscapeQsScope -> "Landscape QS Style"
            else -> "Global QS Style"
        },
        subtitle = if (isQqsScope) {
            "QQS tiles • ${qqsTileCount.coerceIn(2, 6)}×$qqsRowCount grid"
        } else {
            "QS tiles • ${gridLayout.columns}×$totalRows grid"
        },
        isEdited = isShapeCustomized || isStyleCustomized || isInsideCustomized,
        editedBadgeTestTag = "global_tile_customize_edited_badge",
        sheetTestTag = "global_tile_inside_style_bottom_sheet",
        dragHandleTestTag = "global_tile_customize_drag_handle",
        optionsPanelTestTag = "global_tile_customize_options_panel",
        categoryBarTestTag = "global_tile_customize_category_bar",
        showReset = showResetForTab,
        resetLabel = "Reset $scopeLabel ${selectedTab.label}",
        resetBtnTestTag = "global_inside_style_reset_btn",
        doneBtnTestTag = "global_inside_style_done_btn",
        onReset = {
            when {
                isQqsScope -> {
                    when (selectedTab) {
                        GlobalTileCustomizeTab.SHAPE -> {
                            PanelPreferences.resetQqsGlobalShapeSettings(context)
                            PanelPreferences.resetAllQqsTileCustomShapes(context)
                            PanelPreferences.resetAllQqsTileCornerStyles(context)
                        }
                        GlobalTileCustomizeTab.STYLE -> {
                            PanelPreferences.resetQqsGlobalStyleSettings(context)
                            PanelPreferences.resetAllQqsLargeTileStyles(context)
                        }
                        GlobalTileCustomizeTab.INSIDE -> {
                            PanelPreferences.resetQqsGlobalInsideSettings(context)
                            PanelPreferences.resetAllQqsTileInsideStyles(context)
                        }
                    }
                }
                isLandscapeQsScope -> {
                    when (selectedTab) {
                        GlobalTileCustomizeTab.SHAPE -> {
                            PanelPreferences.resetQsLandscapeGlobalShapeSettings(context)
                            PanelPreferences.setQsLandscapeAdditionalRows(context, PanelPreferences.DEFAULT_ADVANCED_ADDITIONAL_ROWS)
                            PanelPreferences.resetQsLandscapePageRowHeights(context)
                            PanelPreferences.resetQsLandscapeAdvancedTilePositions(context)
                            PanelPreferences.resetAllQsLandscapeTileCustomShapes(context)
                            PanelPreferences.resetAllQsLandscapeTileCornerStyles(context)
                        }
                        GlobalTileCustomizeTab.STYLE -> {
                            PanelPreferences.resetQsLandscapeGlobalStyleSettings(context)
                            PanelPreferences.resetAllQsLandscapeLargeTileStyles(context)
                        }
                        GlobalTileCustomizeTab.INSIDE -> {
                            PanelPreferences.resetQsLandscapeGlobalInsideSettings(context)
                            PanelPreferences.resetAllQsLandscapeTileInsideStyles(context)
                        }
                    }
                }
                else -> {
                    when (selectedTab) {
                        GlobalTileCustomizeTab.SHAPE -> {
                            PanelPreferences.setReplaceCustomXmlWithRoundedShape(context, false)
                            PanelPreferences.setGlobalTileActiveCornerDp(context, 22.0f)
                            PanelPreferences.setGlobalTileInactiveCornerDp(context, 22.0f)
                            PanelPreferences.setAdvancedTileSpacingDp(context, PanelPreferences.DEFAULT_ADVANCED_TILE_SPACING_DP)
                            PanelPreferences.setAdvancedTileHeightDp(context, PanelPreferences.AUTO_ADVANCED_TILE_HEIGHT_DP)
                            PanelPreferences.setAdvancedAdditionalRows(context, PanelPreferences.DEFAULT_ADVANCED_ADDITIONAL_ROWS)
                            PanelPreferences.setAdvancedSeparateRowHeight(context, false)
                            PanelPreferences.resetAdvancedPageRowHeights(context)
                            PanelPreferences.resetAdvancedTilePositions(context)
                            PanelPreferences.setAdvancedAllowOverlapEditing(context, false)
                            PanelPreferences.setEnabledTileShapeId(context, "circle")
                            PanelPreferences.setDisabledTileShapeId(context, "circle")
                            PanelPreferences.resetAllTileCustomShapes(context)
                            PanelPreferences.resetAllTileCornerStyles(context)
                        }
                        GlobalTileCustomizeTab.STYLE -> {
                            PanelPreferences.setGlobalTileStyle(context, LargeTileCustomStyle())
                            PanelPreferences.setTileOutlineEnabled(context, false)
                            PanelPreferences.setTileOutlineThicknessDp(context, 2.0f)
                            PanelPreferences.setShowQsTileGradient(context, false)
                            PanelPreferences.setEnableTileTopRim(context, false)
                            PanelPreferences.setAppWidgetRemoveBackground(context, false)
                            PanelPreferences.setHideWidgetSubtitles(context, true)
                            PanelPreferences.setAppWidgetContentPaddingDp(
                                context,
                                PanelPreferences.DEFAULT_APP_WIDGET_CONTENT_PADDING_DP
                            )
                            PanelPreferences.setAppWidgetWidthScale(
                                context,
                                PanelPreferences.DEFAULT_TILE_WIDTH_SCALE
                            )
                            PanelPreferences.setComplicationWidthScale(
                                context,
                                PanelPreferences.DEFAULT_TILE_WIDTH_SCALE
                            )
                            PanelPreferences.resetAllLargeTileStyles(context)
                        }
                        GlobalTileCustomizeTab.INSIDE -> {
                            PanelPreferences.setTileInsideIconPosition(context, TileInsideIconPosition.CENTER)
                            PanelPreferences.setTileIconBgEnabled(context, false)
                            PanelPreferences.setTileIconBgUseRounded(context, true)
                            PanelPreferences.setTileIconBgCornerDp(context, 12.0f)
                            PanelPreferences.setTileIconBgShapeId(context, "circle")
                            PanelPreferences.setTileIconBgStyle(context, TileIconBgStyle.SOFT_TINTED)
                            PanelPreferences.setDisableLabelsInExpanded(context, false)
                            PanelPreferences.setTileLabelsInside(context, false)
                            PanelPreferences.setHideTileSubtitles(context, false)
                            PanelPreferences.setTileSubtitlesInside(context, false)
                            PanelPreferences.setTileInsideLabelPosition(context, TileInsideLabelPosition.BOTTOM_CENTER)
                            PanelPreferences.setTileInsideIconSizeDp(context, TileInsideStyle.DEFAULT_ICON_SIZE_DP)
                            PanelPreferences.setTileInsideLabelSizeSp(context, TileInsideStyle.DEFAULT_LABEL_SIZE_SP)
                            PanelPreferences.setTileInsideIconOffsetPaddingDp(context, TileInsideStyle.DEFAULT_OFFSET_PADDING_DP)
                            PanelPreferences.setTileInsideLabelOffsetPaddingDp(context, TileInsideStyle.DEFAULT_OFFSET_PADDING_DP)
                            PanelPreferences.resetAllTileInsideStyles(context)
                        }
                    }
                }
            }
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        },
        onDismiss = onDismiss,
        categories = currentTabCategories,
        topNotice = combinedNotice,
        tabs = tabItems,
        selectedTab = selectedTab,
        onSelectTab = { tab ->
            selectedTab = tab
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        },
        tabBarTestTag = "global_tile_customize_tabs",
        embeddedInSplitPane = embeddedInSplitPane,
        openTrigger = openTrigger,
        landscapePreviewCategory = ExpressiveCategoryItem(
            id = "preview",
            label = "Preview",
            icon = Icons.Default.Visibility,
            summary = summaryTitle,
            testTag = "global_tile_cat_preview"
        ) {
            CompositionLocalProvider(LocalTileStylingScope provides previewScope) {
                GlobalTileLivePreviewBanner(
                    columns = if (isQqsScope) qqsTileCount.coerceIn(2, 6) else gridLayout.columns.coerceAtLeast(1),
                    advancedTileSpacingDp = advancedTileSpacingDp,
                    advancedTileHeightDp = advancedTileHeightDp,
                    hasCustomRowHeight = hasCustomRowHeightConfigured,
                    globalTileStyle = globalTileStyle,
                    hideLabels = hideLabels,
                    labelsInside = labelsInside,
                    hideSubtitles = hideSubtitles,
                    subtitlesInside = subtitlesInside,
                    summaryTitle = summaryTitle,
                    summarySubtitle = summarySubtitle,
                    maxViewportHeightDp = 156.dp,
                    isQqsMode = isQqsScope,
                    qqsTileSizeDp = qqsTileSize,
                    asCategoryPreviewContent = true
                )
            }
        },
        pinnedPreview = { adaptivePreviewMaxHeightDp ->
            CompositionLocalProvider(LocalTileStylingScope provides previewScope) {
                GlobalTileLivePreviewBanner(
                    columns = if (isQqsScope) qqsTileCount.coerceIn(2, 6) else gridLayout.columns.coerceAtLeast(1),
                    advancedTileSpacingDp = advancedTileSpacingDp,
                    advancedTileHeightDp = advancedTileHeightDp,
                    hasCustomRowHeight = hasCustomRowHeightConfigured,
                    globalTileStyle = globalTileStyle,
                    hideLabels = hideLabels,
                    labelsInside = labelsInside,
                    hideSubtitles = hideSubtitles,
                    subtitlesInside = subtitlesInside,
                    summaryTitle = summaryTitle,
                    summarySubtitle = summarySubtitle,
                    maxViewportHeightDp = adaptivePreviewMaxHeightDp.coerceAtMost(156.dp),
                    isQqsMode = isQqsScope,
                    qqsTileSizeDp = qqsTileSize
                )
            }
        },
        pinnedTabs = {
            if (!isDeviceLandscape) {
                GlobalScopeSegmentedSelector(
                    isQqsScope = isQqsScope,
                    onSelectScope = { qqs ->
                        isQqsScope = qqs
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                )
            }
        }
    )

    if (showSyncStyleDirectionPopup) {
        SyncStyleDirectionConfirmPopup(
            onSyncQsToQqs = {
                PanelPreferences.syncOnlyStylesBetweenQsAndQqs(
                    context = context,
                    fromQsToQqs = true
                )
                syncOnlyJustCompleted = true
                showSyncStyleDirectionPopup = false
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            },
            onSyncQqsToQs = {
                PanelPreferences.syncOnlyStylesBetweenQsAndQqs(
                    context = context,
                    fromQsToQqs = false
                )
                syncOnlyJustCompleted = true
                showSyncStyleDirectionPopup = false
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            },
            onDismiss = { showSyncStyleDirectionPopup = false }
        )
    }
}

@Composable
private fun GlobalScopeSegmentedSelector(
    isQqsScope: Boolean,
    onSelectScope: (Boolean) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val expressive = ExpressiveTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("global_scope_selector"),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        val qsSelected = !isQqsScope
        val qqsSelected = isQqsScope

        Surface(
            onClick = { onSelectScope(false) },
            shape = resolveSegmentedItemShape(0, 2, qsSelected),
            color = if (qsSelected) expressive.selectorSelected else expressive.selectorUnselected,
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .testTag("global_scope_qs")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.GridView,
                    contentDescription = "QS Global Settings",
                    tint = if (qsSelected) scheme.onPrimary else scheme.onSurfaceVariant
                )
                Text(
                    text = "QS Global",
                    fontSize = 12.5.sp,
                    fontWeight = if (qsSelected) FontWeight.Bold else FontWeight.SemiBold,
                    color = if (qsSelected) scheme.onPrimary else scheme.onSurface
                )
            }
        }

        Surface(
            onClick = { onSelectScope(true) },
            shape = resolveSegmentedItemShape(1, 2, qqsSelected),
            color = if (qqsSelected) expressive.selectorSelected else expressive.selectorUnselected,
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .testTag("global_scope_qqs")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.ViewAgenda,
                    contentDescription = "QQS Global Settings",
                    tint = if (qqsSelected) scheme.onPrimary else scheme.onSurfaceVariant
                )
                Text(
                    text = "QQS Global",
                    fontSize = 12.5.sp,
                    fontWeight = if (qqsSelected) FontWeight.Bold else FontWeight.SemiBold,
                    color = if (qqsSelected) scheme.onPrimary else scheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun QqsSyncStyleBar(
    syncJustCompleted: Boolean,
    onSyncStyleClick: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val expressive = ExpressiveTheme.colors
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = expressive.cardSurface,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("global_qqs_sync_style_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Sync Style Between QS & QQS",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Copies global & per-tile styles without layout",
                    fontSize = 10.sp,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Surface(
                onClick = onSyncStyleClick,
                shape = RoundedCornerShape(percent = 50),
                color = if (syncJustCompleted) expressive.buttonPrimary else expressive.buttonTertiarySubtle,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("global_sync_style_btn")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Sync,
                        contentDescription = "Sync Style",
                        tint = if (syncJustCompleted) scheme.onPrimary else scheme.onTertiaryContainer,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = if (syncJustCompleted) "Synced" else "Sync Style",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (syncJustCompleted) scheme.onPrimary else scheme.onTertiaryContainer,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

@Composable
fun SyncStyleDirectionConfirmPopup(
    onSyncQsToQqs: () -> Unit,
    onSyncQqsToQs: () -> Unit,
    onDismiss: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val expressive = ExpressiveTheme.colors
    Popup(
        alignment = Alignment.Center,
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true)
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.56f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss
                    )
            )
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = expressive.cardSurface,
                tonalElevation = 6.dp,
                shadowElevation = 18.dp,
                modifier = Modifier
                    .padding(horizontal = 24.dp)
                    .fillMaxWidth()
                    .widthIn(max = 380.dp)
                    .pointerInput(Unit) { detectTapGestures {} }
                    .testTag("sync_style_direction_dialog")
            ) {
                val tightInsetTextStyle = LocalTextStyle.current.copy(
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                    lineHeightStyle = LineHeightStyle(
                        alignment = LineHeightStyle.Alignment.Center,
                        trim = LineHeightStyle.Trim.Both
                    )
                )
                CompositionLocalProvider(LocalTextStyle provides tightInsetTextStyle) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(expressive.buttonPrimary.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Sync,
                                contentDescription = "Sync Style",
                                tint = expressive.buttonPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Sync Style",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = scheme.onSurface
                            )
                            Text(
                                text = "Choose which style to copy without changing tile order, sizes, or grid positions.",
                                fontSize = 12.sp,
                                color = scheme.onSurfaceVariant
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            onClick = onSyncQsToQqs,
                            shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 4.dp, bottomEnd = 4.dp),
                            color = expressive.nestedElementSurface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .testTag("sync_style_qs_to_qqs_btn")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ArrowDownward,
                                    contentDescription = "QS to QQS",
                                    tint = expressive.buttonPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "QS to QQS",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = scheme.onSurface
                                    )
                                    Text(
                                        text = "Copy QS global and per-tile styles onto QQS",
                                        fontSize = 11.5.sp,
                                        color = scheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        Surface(
                            onClick = onSyncQqsToQs,
                            shape = RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomStart = 16.dp, bottomEnd = 16.dp),
                            color = expressive.nestedElementSurface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .testTag("sync_style_qqs_to_qs_btn")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ArrowUpward,
                                    contentDescription = "QQS to QS",
                                    tint = expressive.buttonPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "QQS to QS",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = scheme.onSurface
                                    )
                                    Text(
                                        text = "Copy QQS global and per-tile styles onto QS",
                                        fontSize = 11.5.sp,
                                        color = scheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Surface(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(percent = 50),
                            color = expressive.buttonTertiarySubtle,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("sync_style_cancel_btn")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "Cancel",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = scheme.onTertiaryContainer
                                )
                            }
                        }
                    }
                }
                }
            }
        }
    }
}

