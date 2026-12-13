package com.example.ui.overlay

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.example.data.PanelPreferences
import com.example.model.LargeTileCustomStyle
import com.example.model.TileIconBgStyle
import com.example.model.TileInsideIconPosition
import com.example.model.TileInsideLabelPosition
import com.example.model.TileInsideStyle
import com.example.ui.shape.QsShapeManager
import com.example.ui.theme.ExpressiveTheme
import kotlin.math.roundToInt

private enum class GlobalTileCustomizeTab(val id: String, val label: String) {
    SHAPE("shape", "Shape"),
    STYLE("style", "Style"),
    INSIDE("inside", "Inside")
}

/**
 * Global tile customization popup launched from the Global button alongside "Done"
 * inside the Quick Settings Tile Editor.
 *
 * Provides three unified tabs that update all tiles in real time across the panel:
 * - **Shape**: Rounded-shape toggle, active/inactive corner radii, and XML shape picker (Both/Active/Inactive)
 * - **Style**: Global visual preset, accent tint, top rim override, outline mode & thickness, gradient fill
 * - **Inside**: Icon position, icon size/padding, icon backdrop shape/corners, label visibility/placement/size/padding
 */
@Composable
fun GlobalTileInsideStylePopup(
    activePageCount: Int = 2,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scheme = MaterialTheme.colorScheme
    val allShapes by QsShapeManager.allShapes.collectAsState()

    var selectedTab by remember { mutableStateOf(GlobalTileCustomizeTab.SHAPE) }

    // Shape state
    val gridLayout by PanelPreferences.gridLayout.collectAsState()
    val enabledTileShapeId by PanelPreferences.enabledTileShapeId.collectAsState()
    val disabledTileShapeId by PanelPreferences.disabledTileShapeId.collectAsState()
    val replaceXmlWithRounded by PanelPreferences.replaceCustomXmlWithRoundedShape.collectAsState()
    val globalActiveCornerDp by PanelPreferences.globalTileActiveCornerDp.collectAsState()
    val globalInactiveCornerDp by PanelPreferences.globalTileInactiveCornerDp.collectAsState()
    val advancedTileSpacingDp by PanelPreferences.advancedTileSpacingDp.collectAsState()
    val advancedTileHeightDp by PanelPreferences.advancedTileHeightDp.collectAsState()
    val advancedAdditionalRows by PanelPreferences.advancedAdditionalRows.collectAsState()
    val separateRowHeight by PanelPreferences.advancedSeparateRowHeight.collectAsState()
    val pageRowHeights by PanelPreferences.advancedPageRowHeights.collectAsState()
    val advancedAllowOverlapEditing by PanelPreferences.advancedAllowOverlapEditing.collectAsState()
    val perTileCustomShapes by PanelPreferences.tileCustomShapes.collectAsState()
    val perTileCustomInactiveShapes by PanelPreferences.tileCustomInactiveShapes.collectAsState()
    val perTileCornerStyles by PanelPreferences.tileCornerStyles.collectAsState()

    // Style state
    val globalTileStyle by PanelPreferences.globalTileStyle.collectAsState()
    val tileOutlineEnabled by PanelPreferences.tileOutlineEnabled.collectAsState()
    val tileOutlineThicknessDp by PanelPreferences.tileOutlineThicknessDp.collectAsState()
    val showQsTileGradient by PanelPreferences.showQsTileGradient.collectAsState()
    val enableTileTopRim by PanelPreferences.enableTileTopRim.collectAsState()
    val perTileLargeStyles by PanelPreferences.largeTileStyles.collectAsState()
    val appWidgetRemoveBackground by PanelPreferences.appWidgetRemoveBackground.collectAsState()
    val hideWidgetSubtitles by PanelPreferences.hideWidgetSubtitles.collectAsState()
    val appWidgetContentPaddingDp by PanelPreferences.appWidgetContentPaddingDp.collectAsState()
    val appWidgetWidthScale by PanelPreferences.appWidgetWidthScale.collectAsState()
    val complicationWidthScale by PanelPreferences.complicationWidthScale.collectAsState()

    // Inside state
    val iconPosition by PanelPreferences.tileInsideIconPosition.collectAsState()
    val iconBgEnabled by PanelPreferences.tileIconBgEnabled.collectAsState()
    val iconBgUseRounded by PanelPreferences.tileIconBgUseRounded.collectAsState()
    val iconBgCornerDp by PanelPreferences.tileIconBgCornerDp.collectAsState()
    val iconBgShapeId by PanelPreferences.tileIconBgShapeId.collectAsState()
    val iconBgStyle by PanelPreferences.tileIconBgStyle.collectAsState()
    val hideLabels by PanelPreferences.disableLabelsInExpanded.collectAsState()
    val labelsInside by PanelPreferences.tileLabelsInside.collectAsState()
    val hideSubtitles by PanelPreferences.hideTileSubtitles.collectAsState()
    val subtitlesInside by PanelPreferences.tileSubtitlesInside.collectAsState()
    val labelPosition by PanelPreferences.tileInsideLabelPosition.collectAsState()
    val iconSizeDp by PanelPreferences.tileInsideIconSizeDp.collectAsState()
    val labelSizeSp by PanelPreferences.tileInsideLabelSizeSp.collectAsState()
    val iconOffsetPaddingDp by PanelPreferences.tileInsideIconOffsetPaddingDp.collectAsState()
    val labelOffsetPaddingDp by PanelPreferences.tileInsideLabelOffsetPaddingDp.collectAsState()
    val perTileInsideStyles by PanelPreferences.tileInsideStyles.collectAsState()

    val hasCustomRowHeightConfigured = advancedTileHeightDp > 0.5f || (separateRowHeight && pageRowHeights.isNotEmpty())
    val previewUsesRounded = replaceXmlWithRounded || hasCustomRowHeightConfigured
    val previewActiveShape = remember(enabledTileShapeId, previewUsesRounded, globalActiveCornerDp) {
        if (previewUsesRounded) {
            RoundedCornerShape(globalActiveCornerDp.dp)
        } else {
            QsShapeManager.getComposeShape(enabledTileShapeId)
        }
    }
    val previewInactiveShape = remember(disabledTileShapeId, previewUsesRounded, globalInactiveCornerDp) {
        if (previewUsesRounded) {
            RoundedCornerShape(globalInactiveCornerDp.dp)
        } else {
            QsShapeManager.getComposeShape(disabledTileShapeId)
        }
    }
    val previewIconBgShape = remember(iconBgUseRounded, iconBgCornerDp, iconBgShapeId) {
        if (iconBgUseRounded) {
            RoundedCornerShape(iconBgCornerDp.coerceIn(0f, 28f).dp)
        } else {
            QsShapeManager.getComposeShape(iconBgShapeId)
        }
    }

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

    val isShapeCustomized = replaceXmlWithRounded ||
        kotlin.math.abs(globalActiveCornerDp - 22f) > 0.05f ||
        kotlin.math.abs(globalInactiveCornerDp - 22f) > 0.05f ||
        kotlin.math.abs(advancedTileSpacingDp - PanelPreferences.DEFAULT_ADVANCED_TILE_SPACING_DP) > 0.05f ||
        advancedTileHeightDp > 0.5f ||
        advancedAdditionalRows > 0 ||
        separateRowHeight ||
        pageRowHeights.isNotEmpty() ||
        advancedAllowOverlapEditing ||
        enabledTileShapeId != "circle" ||
        disabledTileShapeId != "circle" ||
        perTileShapeOverrideCount > 0

    val isStyleCustomized = !globalTileStyle.isDefault ||
        tileOutlineEnabled ||
        kotlin.math.abs(tileOutlineThicknessDp - 2.0f) > 0.05f ||
        showQsTileGradient ||
        enableTileTopRim ||
        appWidgetRemoveBackground ||
        !hideWidgetSubtitles ||
        kotlin.math.abs(appWidgetContentPaddingDp - PanelPreferences.DEFAULT_APP_WIDGET_CONTENT_PADDING_DP) > 0.05f ||
        kotlin.math.abs(appWidgetWidthScale - PanelPreferences.DEFAULT_TILE_WIDTH_SCALE) > 0.005f ||
        kotlin.math.abs(complicationWidthScale - PanelPreferences.DEFAULT_TILE_WIDTH_SCALE) > 0.005f ||
        perTileLargeStyles.isNotEmpty()

    val isInsideCustomized = iconPosition != TileInsideIconPosition.CENTER ||
        iconBgEnabled ||
        !iconBgUseRounded ||
        kotlin.math.abs(iconBgCornerDp - 12f) > 0.05f ||
        iconBgShapeId != "circle" ||
        iconBgStyle != TileIconBgStyle.SOFT_TINTED ||
        hideLabels ||
        labelsInside ||
        hideSubtitles ||
        subtitlesInside ||
        labelPosition != TileInsideLabelPosition.BOTTOM_CENTER ||
        kotlin.math.abs(iconSizeDp - TileInsideStyle.DEFAULT_ICON_SIZE_DP) > 0.05f ||
        kotlin.math.abs(labelSizeSp - TileInsideStyle.DEFAULT_LABEL_SIZE_SP) > 0.05f ||
        kotlin.math.abs(iconOffsetPaddingDp - TileInsideStyle.DEFAULT_OFFSET_PADDING_DP) > 0.05f ||
        kotlin.math.abs(labelOffsetPaddingDp - TileInsideStyle.DEFAULT_OFFSET_PADDING_DP) > 0.05f ||
        perTileInsideStyles.isNotEmpty()

    val showResetForTab = when (selectedTab) {
        GlobalTileCustomizeTab.SHAPE -> isShapeCustomized
        GlobalTileCustomizeTab.STYLE -> isStyleCustomized
        GlobalTileCustomizeTab.INSIDE -> isInsideCustomized
    }

    val (summaryTitle, summarySubtitle) = when (selectedTab) {
        GlobalTileCustomizeTab.SHAPE -> {
            val activeName = if (replaceXmlWithRounded) {
                "Rounded (${globalActiveCornerDp.roundToInt()} dp)"
            } else {
                QsShapeManager.getShapeItem(enabledTileShapeId).label
            }
            val totalRows = resolveEffectiveAdvancedRows(gridLayout.rows, advancedAdditionalRows, true)
            val heightText = if (advancedTileHeightDp > 0.5f) "${advancedTileHeightDp.roundToInt()}dp" else "Auto"
            val extraInfo = buildList {
                add(activeName)
                if (advancedAdditionalRows > 0) add("$totalRows rows")
                if (separateRowHeight) add("Per-row H")
                if (advancedAllowOverlapEditing) add("Free Placement")
                add("Gap ${advancedTileSpacingDp.roundToInt()}dp")
                if (advancedTileHeightDp > 0.5f) add("H $heightText")
            }
            "Global Shape" to extraInfo.joinToString(" • ")
        }
        GlobalTileCustomizeTab.STYLE -> {
            val parts = buildList {
                add(globalTileStyle.preset.label)
                if (tileOutlineEnabled) add("Outline ${(tileOutlineThicknessDp * 10f).roundToInt() / 10f}dp")
                if (showQsTileGradient) add("Gradient")
                if (enableTileTopRim) add("Top Rim")
                if (kotlin.math.abs(appWidgetContentPaddingDp) > 0.05f) add("Widget Pad ${appWidgetContentPaddingDp.roundToInt()}dp")
            }
            "Global Style" to parts.joinToString(" • ")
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
                        else -> "Labels below"
                    }
                )
                if (!hideLabels) {
                    append(" • ")
                    append(
                        when {
                            hideSubtitles -> "Subtitles hidden"
                            subtitlesInside -> "Subtitles inside"
                            else -> "Subtitles below"
                        }
                    )
                }
            }
            "Icon: ${iconPosition.label}" to subtitle
        }
    }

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
                color = ExpressiveTheme.colors.cardSurface,
                tonalElevation = 6.dp,
                shadowElevation = 18.dp,
                modifier = Modifier
                    .padding(horizontal = 20.dp, vertical = 24.dp)
                    .fillMaxWidth()
                    .widthIn(max = 396.dp)
                    .pointerInput(Unit) { detectTapGestures {} }
                    .testTag("global_tile_inside_style_dialog")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Header (pinned)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "GLOBAL TILE CUSTOMIZATION",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp,
                                color = scheme.primary
                            )
                            Text(
                                text = "Shape, Style & Inside for All Tiles",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = scheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("global_inside_style_close_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close global tile customization",
                                tint = scheme.onSurfaceVariant
                            )
                        }
                    }

                    // Sticky Collapsible Live Active + Inactive Preview Banner (renders real CircularQsTile)
                    GlobalTileLivePreviewBanner(
                        columns = gridLayout.columns.coerceAtLeast(1),
                        advancedTileSpacingDp = advancedTileSpacingDp,
                        advancedTileHeightDp = advancedTileHeightDp,
                        hasCustomRowHeight = hasCustomRowHeightConfigured,
                        globalTileStyle = globalTileStyle,
                        hideLabels = hideLabels,
                        labelsInside = labelsInside,
                        hideSubtitles = hideSubtitles,
                        subtitlesInside = subtitlesInside,
                        summaryTitle = summaryTitle,
                        summarySubtitle = summarySubtitle
                    )

                    // Expressive 3-Tab Segmented Bar (Shape / Style / Inside) — pinned
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val tabs = GlobalTileCustomizeTab.entries
                        tabs.forEachIndexed { idx, tab ->
                            val isSelected = selectedTab == tab
                            val segShape = when {
                                isSelected -> RoundedCornerShape(percent = 50)
                                idx == 0 -> RoundedCornerShape(
                                    topStart = CornerSize(50),
                                    bottomStart = CornerSize(50),
                                    topEnd = CornerSize(4.dp),
                                    bottomEnd = CornerSize(4.dp)
                                )
                                idx == tabs.lastIndex -> RoundedCornerShape(
                                    topStart = CornerSize(4.dp),
                                    bottomStart = CornerSize(4.dp),
                                    topEnd = CornerSize(50),
                                    bottomEnd = CornerSize(50)
                                )
                                else -> RoundedCornerShape(4.dp)
                            }
                            Surface(
                                onClick = {
                                    selectedTab = tab
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                },
                                shape = segShape,
                                color = if (isSelected) {
                                    ExpressiveTheme.colors.selectorSelected
                                } else {
                                    ExpressiveTheme.colors.nestedElementSurface
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 44.dp)
                                    .testTag("global_tile_tab_${tab.id}")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 8.dp)
                                ) {
                                    Text(
                                        text = tab.label,
                                        fontSize = 12.5.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) {
                                            scheme.onPrimary
                                        } else {
                                            scheme.onSurfaceVariant
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    // Scrollable Active Tab Body (keeps sticky preview visible during scrolling)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                    when (selectedTab) {
                        GlobalTileCustomizeTab.SHAPE -> {
                            GlobalTileShapeTabSection(
                                allShapes = allShapes,
                                baseRows = gridLayout.rows.coerceAtLeast(1),
                                replaceXmlWithRounded = replaceXmlWithRounded,
                                globalActiveCornerDp = globalActiveCornerDp,
                                globalInactiveCornerDp = globalInactiveCornerDp,
                                advancedTileSpacingDp = advancedTileSpacingDp,
                                advancedTileHeightDp = advancedTileHeightDp,
                                advancedAdditionalRows = advancedAdditionalRows,
                                advancedAllowOverlapEditing = advancedAllowOverlapEditing,
                                enabledTileShapeId = enabledTileShapeId,
                                disabledTileShapeId = disabledTileShapeId,
                                perTileShapeOverrideCount = perTileShapeOverrideCount,
                                onReplaceXmlChange = { replace ->
                                    PanelPreferences.setReplaceCustomXmlWithRoundedShape(context, replace)
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                },
                                onActiveCornerChange = { nextDp ->
                                    PanelPreferences.setGlobalTileActiveCornerDp(context, nextDp)
                                },
                                onInactiveCornerChange = { nextDp ->
                                    PanelPreferences.setGlobalTileInactiveCornerDp(context, nextDp)
                                },
                                onTileSpacingChange = { nextSpacing ->
                                    PanelPreferences.setAdvancedTileSpacingDp(context, nextSpacing)
                                },
                                onTileHeightChange = { nextHeight ->
                                    PanelPreferences.setAdvancedTileHeightDp(context, nextHeight)
                                },
                                onAdditionalRowsChange = { nextExtraRows ->
                                    PanelPreferences.setAdvancedAdditionalRows(context, nextExtraRows)
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                },
                                onAllowOverlapEditingChange = { allowOverlap ->
                                    PanelPreferences.setAdvancedAllowOverlapEditing(context, allowOverlap)
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                },
                                onSelectShape = { target, shapeId ->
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
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                },
                                onClearPerTileOverrides = {
                                    PanelPreferences.resetAllTileCustomShapes(context)
                                    PanelPreferences.resetAllTileCornerStyles(context)
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            )
                        }

                        GlobalTileCustomizeTab.STYLE -> {
                            GlobalTileStyleTabSection(
                                globalTileStyle = globalTileStyle,
                                tileOutlineEnabled = tileOutlineEnabled,
                                tileOutlineThicknessDp = tileOutlineThicknessDp,
                                showQsTileGradient = showQsTileGradient,
                                enableTileTopRim = enableTileTopRim,
                                perTileStyleOverrideCount = perTileLargeStyles.size,
                                onGlobalTileStyleChange = { updated ->
                                    PanelPreferences.setGlobalTileStyle(context, updated)
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                },
                                onTileOutlineEnabledChange = { enabled ->
                                    PanelPreferences.setTileOutlineEnabled(context, enabled)
                                    if (!enabled && globalTileStyle.preset == com.example.model.LargeTileStylePreset.OUTLINE) {
                                        val cleared = globalTileStyle.copy(preset = com.example.model.LargeTileStylePreset.DEFAULT)
                                        PanelPreferences.setGlobalTileStyle(context, cleared.takeIf { !it.isDefault })
                                    }
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                },
                                onTileOutlineThicknessChange = { thickness ->
                                    PanelPreferences.setTileOutlineThicknessDp(context, thickness)
                                },
                                onShowQsTileGradientChange = { enabled ->
                                    PanelPreferences.setShowQsTileGradient(context, enabled)
                                    if (!enabled && globalTileStyle.preset == com.example.model.LargeTileStylePreset.GRADIENT) {
                                        val cleared = globalTileStyle.copy(preset = com.example.model.LargeTileStylePreset.DEFAULT)
                                        PanelPreferences.setGlobalTileStyle(context, cleared.takeIf { !it.isDefault })
                                    }
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                },
                                onEnableTileTopRimChange = { enabled ->
                                    PanelPreferences.setEnableTileTopRim(context, enabled)
                                    if (globalTileStyle.topRimOverride != null) {
                                        val cleared = globalTileStyle.copy(topRimOverride = null)
                                        PanelPreferences.setGlobalTileStyle(context, cleared.takeIf { !it.isDefault })
                                    }
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                },
                                onClearPerTileOverrides = {
                                    PanelPreferences.resetAllLargeTileStyles(context)
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            )
                        }

                        GlobalTileCustomizeTab.INSIDE -> {
                            if (perTileInsideStyles.isNotEmpty()) {
                                GlobalOverridesNoticeBanner(
                                    message = "${perTileInsideStyles.size} tile(s) have custom inside overrides",
                                    testTag = "global_inside_clear_overrides_btn",
                                    onApplyToAll = {
                                        PanelPreferences.resetAllTileInsideStyles(context)
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                )
                            }

                            PerTileInsideStyleSection(
                                tileId = "global",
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

                                    if (nextIconPos != iconPosition) {
                                        PanelPreferences.setTileInsideIconPosition(context, nextIconPos)
                                    }
                                    if (nextBgEnabled != iconBgEnabled) {
                                        PanelPreferences.setTileIconBgEnabled(context, nextBgEnabled)
                                    }
                                    if (nextBgRounded != iconBgUseRounded) {
                                        PanelPreferences.setTileIconBgUseRounded(context, nextBgRounded)
                                    }
                                    if (kotlin.math.abs(nextBgCorner - iconBgCornerDp) > 0.01f) {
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
                                    if (kotlin.math.abs(nextIconSize - iconSizeDp) > 0.01f) {
                                        PanelPreferences.setTileInsideIconSizeDp(context, nextIconSize)
                                    }
                                    if (kotlin.math.abs(nextLabelSize - labelSizeSp) > 0.01f) {
                                        PanelPreferences.setTileInsideLabelSizeSp(context, nextLabelSize)
                                    }
                                    if (kotlin.math.abs(nextIconPad - iconOffsetPaddingDp) > 0.01f) {
                                        PanelPreferences.setTileInsideIconOffsetPaddingDp(context, nextIconPad)
                                    }
                                    if (kotlin.math.abs(nextLabelPad - labelOffsetPaddingDp) > 0.01f) {
                                        PanelPreferences.setTileInsideLabelOffsetPaddingDp(context, nextLabelPad)
                                    }
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            )
                        }
                    }
                    }

                    // Footer Actions (pinned)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (showResetForTab) {
                            OutlinedButton(
                                onClick = {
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
                                            PanelPreferences.setAdvancedAllowOverlapEditing(context, false)
                                            PanelPreferences.resetAdvancedTilePositions(context)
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
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                },
                                shape = RoundedCornerShape(percent = 50),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("global_inside_style_reset_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Reset ${selectedTab.label}", fontSize = 12.5.sp)
                            }
                        }
                        Button(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(percent = 50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ExpressiveTheme.colors.buttonPrimary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("global_inside_style_done_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Done", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}
