package com.example.ui.overlay

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BorderOuter
import androidx.compose.material.icons.filled.Gradient
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ViewQuilt
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.PanelPreferences
import com.example.model.LargeTileCustomStyle
import com.example.model.LargeTileStylePreset
import com.example.ui.shape.QsShapeItem
import com.example.ui.shape.QsShapeManager
import com.example.ui.theme.ExpressiveTheme
import kotlin.math.abs
import kotlin.math.roundToInt

internal enum class GlobalShapeTarget(val id: String, val label: String) {
    BOTH("both", "Both"),
    ACTIVE("active", "Active"),
    INACTIVE("inactive", "Inactive")
}

@Composable
internal fun GlobalOverridesNoticeBanner(
    message: String,
    testTag: String,
    onApplyToAll: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = scheme.primaryContainer.copy(alpha = 0.72f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = message,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
                color = scheme.onPrimaryContainer,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 6.dp)
            )
            val applyInteractionSource = remember { MutableInteractionSource() }
            val applyPressed by applyInteractionSource.collectIsPressedAsState()
            val applyScale by animateFloatAsState(
                targetValue = if (applyPressed) 0.92f else 1.0f,
                animationSpec = spring(dampingRatio = 0.72f, stiffness = 500f),
                label = "apply_scale"
            )
            Surface(
                onClick = onApplyToAll,
                shape = RoundedCornerShape(percent = 50),
                color = ExpressiveTheme.colors.buttonPrimary,
                interactionSource = applyInteractionSource,
                modifier = Modifier
                    .heightIn(min = 36.dp)
                    .graphicsLayer {
                        scaleX = applyScale
                        scaleY = applyScale
                    }
                    .testTag(testTag)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "Apply to All",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = scheme.onPrimary
                    )
                }
            }
        }
    }
}

@Composable
internal fun GlobalTileLivePreviewBanner(
    columns: Int = 4,
    advancedTileSpacingDp: Float = PanelPreferences.DEFAULT_ADVANCED_TILE_SPACING_DP,
    advancedTileHeightDp: Float = PanelPreferences.AUTO_ADVANCED_TILE_HEIGHT_DP,
    hasCustomRowHeight: Boolean = false,
    globalTileStyle: LargeTileCustomStyle,
    hideLabels: Boolean,
    labelsInside: Boolean,
    hideSubtitles: Boolean = false,
    subtitlesInside: Boolean = false,
    summaryTitle: String,
    summarySubtitle: String,
    maxViewportHeightDp: Dp = 160.dp,
    isQqsMode: Boolean = false,
    qqsTileSizeDp: Int = 48,
    asCategoryPreviewContent: Boolean = false
) {
    var isPreviewCollapsed by remember { mutableStateOf(false) }

    val safeColumns = columns.coerceAtLeast(1)
    val safeSpacing = advancedTileSpacingDp.coerceIn(
        PanelPreferences.MIN_ADVANCED_TILE_SPACING_DP,
        PanelPreferences.MAX_ADVANCED_TILE_SPACING_DP
    )
    val realisticCellWidthDp = if (isQqsMode) {
        qqsTileSizeDp.coerceIn(36, 72).dp
    } else {
        ((344f - safeSpacing * (safeColumns - 1)) / safeColumns)
            .coerceAtLeast(48f)
            .dp
    }
    val realisticRowHeightDp = if (isQqsMode) {
        if (advancedTileHeightDp > 0.5f) {
            advancedTileHeightDp.coerceIn(
                PanelPreferences.MIN_ADVANCED_TILE_HEIGHT_DP,
                PanelPreferences.MAX_ADVANCED_TILE_HEIGHT_DP
            ).dp
        } else {
            realisticCellWidthDp
        }
    } else {
        resolveEffectiveAdvancedRowHeightDp(
            advancedModeEnabled = true,
            customTileHeightDp = advancedTileHeightDp,
            disableLabels = hideLabels,
            labelsInside = labelsInside,
            defaultWithLabelsDp = 96.dp,
            hideSubtitles = hideSubtitles,
            subtitlesInside = subtitlesInside
        )
    }
    val noOutsideLabel = isQqsMode || hideLabels || labelsInside
    val hasOutsideSubtitle = !isQqsMode && !hideLabels && !hideSubtitles && !subtitlesInside
    val noOutsideText = noOutsideLabel && !hasOutsideSubtitle
    val baseShapeSize = computeAdvancedBaseShapeSize(
        columns = safeColumns,
        cellWidth = realisticCellWidthDp,
        hideLabels = noOutsideText
    )
    val (shapeW, shapeH) = if (isQqsMode) {
        realisticCellWidthDp to realisticRowHeightDp
    } else {
        computeAdvancedShapeBoxSize(
            tileWidth = realisticCellWidthDp,
            tileHeight = realisticRowHeightDp,
            singleCellWidth = realisticCellWidthDp,
            singleCellHeight = realisticRowHeightDp,
            baseShapeSize = baseShapeSize,
            isSquareAspect = !hasCustomRowHeight,
            noOutsideLabel = noOutsideText,
            hasCustomTileHeight = hasCustomRowHeight,
            reserveSubtitleSpace = hasOutsideSubtitle
        )
    }

    val previewActiveTile = remember {
        com.example.model.QsTileModel(
            id = "__global_preview_wifi",
            label = "Wi-Fi",
            subtitle = "Home",
            state = com.example.model.TileState.ACTIVE,
            category = com.example.model.TileCategory.CONNECTIVITY,
            iconVector = Icons.Default.Wifi
        )
    }
    val previewInactiveTile = remember {
        com.example.model.QsTileModel(
            id = "__global_preview_bt",
            label = "Bluetooth",
            subtitle = "Off",
            state = com.example.model.TileState.INACTIVE,
            category = com.example.model.TileCategory.CONNECTIVITY,
            iconVector = Icons.Default.Bluetooth
        )
    }
    val effectiveLargeStyle = globalTileStyle.takeIf { !it.isDefault }
    val currentScope = currentEffectiveTileStylingScope()
    val previewScope = if (isQqsMode) TileStylingScope.QQS else currentScope

    val previewTilesContent: @Composable () -> Unit = {
        ScaledRealTilePreviewBox(
            realWidthDp = realisticCellWidthDp * 2 + safeSpacing.dp,
            realHeightDp = realisticRowHeightDp,
            maxViewportHeightDp = maxViewportHeightDp
        ) { _, _ ->
            CompositionLocalProvider(
                LocalTileStylingScope provides previewScope,
                LocalUseQqsTileStyling provides isQqsMode,
                LocalForceHideTileOutsideLabels provides isQqsMode
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(safeSpacing.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.size(width = realisticCellWidthDp, height = realisticRowHeightDp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularQsTile(
                            tile = previewActiveTile,
                            morphProgress = if (isQqsMode) 0f else 1f,
                            tileWidth = realisticCellWidthDp,
                            isInteractive = false,
                            columns = safeColumns,
                            singleCellWidth = realisticCellWidthDp,
                            tileHeightOverride = realisticRowHeightDp,
                            customShapeWidth = shapeW,
                            customShapeHeight = shapeH,
                            allowCustomShape = !hasCustomRowHeight,
                            largeTileStyle = effectiveLargeStyle
                        )
                    }
                    Box(
                        modifier = Modifier.size(width = realisticCellWidthDp, height = realisticRowHeightDp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularQsTile(
                            tile = previewInactiveTile,
                            morphProgress = if (isQqsMode) 0f else 1f,
                            tileWidth = realisticCellWidthDp,
                            isInteractive = false,
                            columns = safeColumns,
                            singleCellWidth = realisticCellWidthDp,
                            tileHeightOverride = realisticRowHeightDp,
                            customShapeWidth = shapeW,
                            customShapeHeight = shapeH,
                            allowCustomShape = !hasCustomRowHeight,
                            largeTileStyle = effectiveLargeStyle
                        )
                    }
                }
            }
        }
    }

    if (asCategoryPreviewContent) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("global_preview_expanded_body"),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = summarySubtitle,
                fontSize = 11.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = ExpressiveTheme.colors.nestedElementSurface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    previewTilesContent()
                }
            }
        }
    } else {
        ExpressivePreviewStageCard(
            title = summaryTitle,
            subtitle = summarySubtitle,
            isExpanded = !isPreviewCollapsed,
            onToggleExpanded = { isPreviewCollapsed = !isPreviewCollapsed },
            cardTestTag = "global_preview_sticky_card",
            bodyTestTag = "global_preview_expanded_body",
            collapseBtnTestTag = "global_preview_collapse_toggle_btn"
        ) {
            previewTilesContent()
        }
    }
}

/**
 * Builds the Expressive bottom-bar category items for the Global `Shape` tab.
 */
internal fun buildGlobalShapeCategoryItems(
    allShapes: List<QsShapeItem>,
    baseRows: Int,
    shapeTarget: GlobalShapeTarget,
    onShapeTargetChange: (GlobalShapeTarget) -> Unit,
    replaceXmlWithRounded: Boolean,
    globalActiveCornerDp: Float,
    globalInactiveCornerDp: Float,
    advancedTileSpacingDp: Float,
    advancedTileHeightDp: Float,
    advancedAdditionalRows: Int,
    advancedAllowOverlapEditing: Boolean,
    enabledTileShapeId: String,
    disabledTileShapeId: String,
    onReplaceXmlChange: (Boolean) -> Unit,
    onActiveCornerChange: (Float) -> Unit,
    onInactiveCornerChange: (Float) -> Unit,
    onTileSpacingChange: (Float) -> Unit,
    onTileHeightChange: (Float) -> Unit,
    onAdditionalRowsChange: (Int) -> Unit,
    onAllowOverlapEditingChange: (Boolean) -> Unit,
    onSelectShape: (target: GlobalShapeTarget, shapeId: String) -> Unit,
    isQqsMode: Boolean = false,
    defaultTileSpacingDp: Float = PanelPreferences.DEFAULT_ADVANCED_TILE_SPACING_DP
): List<ExpressiveCategoryItem> {
    val activeTargetShapeId = when (shapeTarget) {
        GlobalShapeTarget.INACTIVE -> disabledTileShapeId
        else -> enabledTileShapeId
    }
    val selectedShapeItem = QsShapeManager.getShapeItem(activeTargetShapeId)
    val safeAdditionalRows = advancedAdditionalRows.coerceIn(
        PanelPreferences.MIN_ADVANCED_ADDITIONAL_ROWS,
        PanelPreferences.MAX_ADVANCED_ADDITIONAL_ROWS
    )
    val totalRows = resolveEffectiveAdvancedRows(
        baseRows = baseRows,
        additionalRows = safeAdditionalRows,
        advancedModeEnabled = true
    )

    val layoutCustomized = abs(advancedTileSpacingDp - defaultTileSpacingDp) > 0.05f ||
        advancedTileHeightDp > 0.5f ||
        (!isQqsMode && advancedAdditionalRows > 0) ||
        advancedAllowOverlapEditing

    val cornersCustomized = replaceXmlWithRounded ||
        abs(globalActiveCornerDp - 22f) > 0.05f ||
        abs(globalInactiveCornerDp - 22f) > 0.05f

    val shapesCustomized = enabledTileShapeId != "circle" || disabledTileShapeId != "circle"

    return listOf(
        // 1. Tile Layout & Spacing
        ExpressiveCategoryItem(
            id = "global_layout",
            label = "Layout",
            icon = Icons.Default.Tune,
            summary = if (isQqsMode) "${advancedTileSpacingDp.roundToInt()} dp" else "${advancedTileSpacingDp.roundToInt()} dp • $totalRows rows",
            hasOverride = layoutCustomized,
            testTag = "global_shape_cat_layout"
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Padding Between Tiles slider
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Padding Between Tiles",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${advancedTileSpacingDp.roundToInt()} dp",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = advancedTileSpacingDp.coerceIn(
                            PanelPreferences.MIN_ADVANCED_TILE_SPACING_DP,
                            PanelPreferences.MAX_ADVANCED_TILE_SPACING_DP
                        ),
                        onValueChange = { nextVal ->
                            onTileSpacingChange(
                                nextVal.roundToInt().toFloat().coerceIn(
                                    PanelPreferences.MIN_ADVANCED_TILE_SPACING_DP,
                                    PanelPreferences.MAX_ADVANCED_TILE_SPACING_DP
                                )
                            )
                        },
                        valueRange = PanelPreferences.MIN_ADVANCED_TILE_SPACING_DP..PanelPreferences.MAX_ADVANCED_TILE_SPACING_DP,
                        colors = SliderDefaults.colors(
                            thumbColor = MaterialTheme.colorScheme.primary,
                            activeTrackColor = MaterialTheme.colorScheme.primary,
                            inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.16f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("global_shape_tile_spacing_slider")
                    )
                }

                // Tile Height slider
                val isAutoTileHeight = advancedTileHeightDp <= 0.5f
                val sliderHeightVal = if (isAutoTileHeight) 96f else advancedTileHeightDp.coerceIn(
                    PanelPreferences.MIN_ADVANCED_TILE_HEIGHT_DP,
                    PanelPreferences.MAX_ADVANCED_TILE_HEIGHT_DP
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Tile Height",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (!isAutoTileHeight) {
                                val autoInteractionSource = remember { MutableInteractionSource() }
                                val isAutoPressed by autoInteractionSource.collectIsPressedAsState()
                                val autoScale by animateFloatAsState(
                                    targetValue = if (isAutoPressed) 0.92f else 1.0f,
                                    animationSpec = spring(dampingRatio = 0.72f, stiffness = 480f),
                                    label = "auto_btn_scale"
                                )
                                Surface(
                                    onClick = { onTileHeightChange(PanelPreferences.AUTO_ADVANCED_TILE_HEIGHT_DP) },
                                    shape = RoundedCornerShape(percent = 50),
                                    color = ExpressiveTheme.colors.nestedElementSurface,
                                    interactionSource = autoInteractionSource,
                                    modifier = Modifier
                                        .graphicsLayer {
                                            scaleX = autoScale
                                            scaleY = autoScale
                                        }
                                        .testTag("global_shape_tile_height_auto_btn")
                                ) {
                                    Text(
                                        text = "Auto",
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = if (isAutoTileHeight) "Auto" else "${advancedTileHeightDp.roundToInt()} dp",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Slider(
                        value = sliderHeightVal,
                        onValueChange = { nextVal ->
                            onTileHeightChange(
                                nextVal.roundToInt().toFloat().coerceIn(
                                    PanelPreferences.MIN_ADVANCED_TILE_HEIGHT_DP,
                                    PanelPreferences.MAX_ADVANCED_TILE_HEIGHT_DP
                                )
                            )
                        },
                        valueRange = PanelPreferences.MIN_ADVANCED_TILE_HEIGHT_DP..PanelPreferences.MAX_ADVANCED_TILE_HEIGHT_DP,
                        colors = SliderDefaults.colors(
                            thumbColor = MaterialTheme.colorScheme.primary,
                            activeTrackColor = MaterialTheme.colorScheme.primary,
                            inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.16f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("global_shape_tile_height_slider")
                    )
                }

                if (!isQqsMode) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                    )

                    // Additional Rows slider
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Additional Rows",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Expand beyond $baseRows base rows",
                                    fontSize = 10.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "+$safeAdditionalRows ($totalRows rows)",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Slider(
                            value = safeAdditionalRows.toFloat(),
                            onValueChange = { nextVal ->
                                val snapped = nextVal.roundToInt().coerceIn(
                                    PanelPreferences.MIN_ADVANCED_ADDITIONAL_ROWS,
                                    PanelPreferences.MAX_ADVANCED_ADDITIONAL_ROWS
                                )
                                if (snapped != safeAdditionalRows) {
                                    onAdditionalRowsChange(snapped)
                                }
                            },
                            valueRange = PanelPreferences.MIN_ADVANCED_ADDITIONAL_ROWS.toFloat()..PanelPreferences.MAX_ADVANCED_ADDITIONAL_ROWS.toFloat(),
                            steps = (PanelPreferences.MAX_ADVANCED_ADDITIONAL_ROWS - PanelPreferences.MIN_ADVANCED_ADDITIONAL_ROWS - 1).coerceAtLeast(0),
                            colors = SliderDefaults.colors(
                                thumbColor = MaterialTheme.colorScheme.primary,
                                activeTrackColor = MaterialTheme.colorScheme.primary,
                                inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.16f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("global_shape_additional_rows_slider")
                        )
                    }
                }

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                )

                // Allow Overlapping While Editing toggle
                GlobalStyleToggleRow(
                    title = "Allow Overlapping While Editing",
                    subtitle = "Tiles stay in place when dragging or resizing; disable Done button if tiles overlap.",
                    checked = advancedAllowOverlapEditing,
                    testTag = "global_shape_allow_overlap_editing_toggle",
                    onCheckedChange = onAllowOverlapEditingChange
                )
            }
        },

        // 2. Rounded Shape & Corners
        ExpressiveCategoryItem(
            id = "global_corners",
            label = "Corners",
            icon = Icons.Default.BorderOuter,
            summary = if (replaceXmlWithRounded) "${globalActiveCornerDp.roundToInt()} dp" else "Off",
            hasOverride = cornersCustomized,
            testTag = "global_shape_cat_corners"
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                GlobalStyleToggleRow(
                    title = "Rounded Shape (Replace XML)",
                    subtitle = "Use adjustable rounded corners across all tiles",
                    checked = replaceXmlWithRounded,
                    testTag = "global_shape_rounded_toggle",
                    onCheckedChange = onReplaceXmlChange
                )

                GlobalCornerSliderRow(
                    title = "Active Corner Radius",
                    valueDp = globalActiveCornerDp,
                    testTag = "global_shape_active_corner_slider",
                    onValueChange = onActiveCornerChange
                )

                GlobalCornerSliderRow(
                    title = "Inactive Corner Radius",
                    valueDp = globalInactiveCornerDp,
                    testTag = "global_shape_inactive_corner_slider",
                    onValueChange = onInactiveCornerChange
                )
            }
        },

        // 3. Combined Shapes & Target
        ExpressiveCategoryItem(
            id = "global_shapes",
            label = "Shapes",
            icon = Icons.Default.Widgets,
            summary = "${shapeTarget.label} • ${selectedShapeItem.label}",
            hasOverride = shapesCustomized || shapeTarget != GlobalShapeTarget.BOTH,
            testTag = "global_shape_cat_shapes"
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Target State",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val targets = GlobalShapeTarget.entries
                        targets.forEachIndexed { idx, target ->
                            val isSelected = shapeTarget == target
                            val interactionSource = remember { MutableInteractionSource() }
                            val isPressed by interactionSource.collectIsPressedAsState()

                            val targetTopStart = when {
                                isSelected || idx == 0 -> 20.dp
                                else -> 4.dp
                            }
                            val targetBottomStart = when {
                                isSelected || idx == 0 -> 20.dp
                                else -> 4.dp
                            }
                            val targetTopEnd = when {
                                isSelected || idx == targets.lastIndex -> 20.dp
                                else -> 4.dp
                            }
                            val targetBottomEnd = when {
                                isSelected || idx == targets.lastIndex -> 20.dp
                                else -> 4.dp
                            }

                            val topStartRadius by animateDpAsState(targetTopStart, spring(0.78f, 420f), label = "target_ts")
                            val bottomStartRadius by animateDpAsState(targetBottomStart, spring(0.78f, 420f), label = "target_bs")
                            val topEndRadius by animateDpAsState(targetTopEnd, spring(0.78f, 420f), label = "target_te")
                            val bottomEndRadius by animateDpAsState(targetBottomEnd, spring(0.78f, 420f), label = "target_be")

                            val containerColor by animateColorAsState(
                                if (isSelected) ExpressiveTheme.colors.selectorSelected else ExpressiveTheme.colors.nestedElementSurface,
                                tween(220),
                                label = "target_bg"
                            )
                            val contentColor by animateColorAsState(
                                if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                tween(220),
                                label = "target_fg"
                            )
                            val animatedWeight by animateFloatAsState(
                                if (isSelected) 1.2f else 1.0f,
                                spring(0.82f, 380f),
                                label = "target_weight"
                            )
                            val scale by animateFloatAsState(
                                when {
                                    isPressed -> 0.94f
                                    isSelected -> 1.0f
                                    else -> 0.98f
                                },
                                spring(0.72f, 500f),
                                label = "target_scale"
                            )

                            Surface(
                                onClick = { onShapeTargetChange(target) },
                                shape = RoundedCornerShape(
                                    topStart = topStartRadius,
                                    topEnd = topEndRadius,
                                    bottomEnd = bottomEndRadius,
                                    bottomStart = bottomStartRadius
                                ),
                                color = containerColor,
                                interactionSource = interactionSource,
                                modifier = Modifier
                                    .weight(animatedWeight)
                                    .heightIn(min = 40.dp)
                                    .graphicsLayer {
                                        scaleX = scale
                                        scaleY = scale
                                    }
                                    .testTag("global_shape_target_${target.id}")
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                                    Text(
                                        text = target.label,
                                        fontSize = 11.5.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = contentColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))

                PerTileXmlShapePickerSection(
                    tileId = "global_shape_${shapeTarget.id}",
                    allShapes = allShapes,
                    selectedShapeItem = selectedShapeItem,
                    currentPerTileShapeId = null,
                    globalShapeId = activeTargetShapeId,
                    embedWithoutOuterCard = true,
                    onSelectShape = { pickedId ->
                        if (!pickedId.isNullOrBlank()) {
                            onSelectShape(shapeTarget, pickedId)
                        }
                    }
                )
            }
        }
    )
}

@Composable
private fun GlobalCornerSliderRow(
    title: String,
    valueDp: Float,
    testTag: String,
    onValueChange: (Float) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "${valueDp.roundToInt()} dp",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Slider(
            value = valueDp.coerceIn(0f, PanelPreferences.MAX_TILE_CORNER_DP),
            onValueChange = { nextVal ->
                onValueChange(nextVal.roundToInt().toFloat().coerceIn(0f, PanelPreferences.MAX_TILE_CORNER_DP))
            },
            valueRange = 0f..PanelPreferences.MAX_TILE_CORNER_DP,
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.16f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag)
        )
    }
}

/**
 * Builds the Expressive bottom-bar category items for the Global `Style` tab.
 * Includes 7 distinct categories so the fixed bottom icon bar smoothly scrolls horizontally
 * when categories exceed available screen width.
 */
internal fun buildGlobalStyleCategoryItems(
    globalTileStyle: LargeTileCustomStyle,
    tileOutlineEnabled: Boolean,
    tileOutlineThicknessDp: Float,
    showQsTileGradient: Boolean,
    enableTileTopRim: Boolean,
    appWidgetRemoveBackground: Boolean,
    hideWidgetSubtitles: Boolean,
    appWidgetContentPaddingDp: Float,
    appWidgetWidthScale: Float,
    complicationWidthScale: Float,
    onGlobalTileStyleChange: (LargeTileCustomStyle?) -> Unit,
    onTileOutlineEnabledChange: (Boolean) -> Unit,
    onTileOutlineThicknessChange: (Float) -> Unit,
    onShowQsTileGradientChange: (Boolean) -> Unit,
    onEnableTileTopRimChange: (Boolean) -> Unit,
    onAppWidgetRemoveBackgroundChange: (Boolean) -> Unit,
    onHideWidgetSubtitlesChange: (Boolean) -> Unit,
    onAppWidgetContentPaddingChange: (Float) -> Unit,
    onAppWidgetWidthScaleChange: (Float) -> Unit,
    onComplicationWidthScaleChange: (Float) -> Unit
): List<ExpressiveCategoryItem> {
    val isOutlineActive = tileOutlineEnabled || globalTileStyle.preset == LargeTileStylePreset.OUTLINE
    val isGradientActive = showQsTileGradient || globalTileStyle.preset == LargeTileStylePreset.GRADIENT
    val isTopRimActive = globalTileStyle.topRimOverride ?: enableTileTopRim
    val widgetsCustomized = appWidgetRemoveBackground ||
        !hideWidgetSubtitles ||
        abs(appWidgetContentPaddingDp - PanelPreferences.DEFAULT_APP_WIDGET_CONTENT_PADDING_DP) > 0.05f ||
        abs(appWidgetWidthScale - PanelPreferences.DEFAULT_TILE_WIDTH_SCALE) > 0.005f
    val globalCompStyleCustomized = globalTileStyle.complicationSizeStyles.isNotEmpty() ||
        globalTileStyle.useQqsRow2x1Style == true ||
        globalTileStyle.qqsRow2x1HorizontalLine == true ||
        globalTileStyle.qqsRow2x1PerimeterProgress == true ||
        globalTileStyle.visualizerStyleId != null ||
        globalTileStyle.visualizerDensity != null ||
        globalTileStyle.visualizerEnergy != null ||
        globalTileStyle.visualizerRoundedCaps != null ||
        globalTileStyle.visualizerShowTrackInfo != null ||
        globalTileStyle.mediaLongStyleId != null
    val complicationsCustomized = abs(complicationWidthScale - PanelPreferences.DEFAULT_TILE_WIDTH_SCALE) > 0.005f
    val globalActionRailActive = isGlobalActionRailEnabled(globalTileStyle)
    val customCompStyleCount = globalTileStyle.complicationSizeStyles.size +
        (if (globalTileStyle.useQqsRow2x1Style == true && !globalTileStyle.complicationSizeStyles.containsKey("2x1")) 1 else 0) +
        (if (globalTileStyle.visualizerStyleId != null) 1 else 0) +
        (if (globalTileStyle.mediaLongStyleId != null) 1 else 0)

    return listOf(
        // 1. Style Preset
        ExpressiveCategoryItem(
            id = "global_preset",
            label = "Preset",
            icon = Icons.Default.AutoAwesome,
            summary = globalTileStyle.preset.label,
            hasOverride = globalTileStyle.preset != LargeTileStylePreset.DEFAULT,
            testTag = "global_style_cat_preset"
        ) {
            TileStylePresetControlsContent(
                resolved = globalTileStyle,
                showOutlineAndGradientPresets = false,
                onStyleChange = onGlobalTileStyleChange
            )
        },

        // 2. Accent Tint
        ExpressiveCategoryItem(
            id = "global_accent",
            label = "Accent",
            icon = Icons.Default.Palette,
            summary = if (globalTileStyle.customAccentArgb != null) "Custom" else "Theme",
            hasOverride = globalTileStyle.customAccentArgb != null,
            testTag = "global_style_cat_accent"
        ) {
            TileAccentTintControlsContent(
                resolved = globalTileStyle,
                onStyleChange = onGlobalTileStyleChange
            )
        },

        // 3. Tile Outline Mode
        ExpressiveCategoryItem(
            id = "global_outline",
            label = "Outline",
            icon = Icons.Default.BorderOuter,
            summary = if (isOutlineActive) "${(tileOutlineThicknessDp * 10f).roundToInt() / 10f} dp" else "Off",
            hasOverride = isOutlineActive || abs(tileOutlineThicknessDp - 2.0f) > 0.05f,
            testTag = "global_style_cat_outline"
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                GlobalStyleToggleRow(
                    title = "Tile Outline Mode",
                    subtitle = "Render all tiles as outlined strokes",
                    checked = isOutlineActive,
                    testTag = "global_style_outline_toggle",
                    onCheckedChange = onTileOutlineEnabledChange
                )

                if (isOutlineActive) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Outline Thickness",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${(tileOutlineThicknessDp * 10f).roundToInt() / 10f} dp",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Slider(
                            value = tileOutlineThicknessDp.coerceIn(0.5f, 6.0f),
                            onValueChange = { next ->
                                val snapped = (next * 2f).roundToInt() / 2f
                                onTileOutlineThicknessChange(snapped.coerceIn(0.5f, 6.0f))
                            },
                            valueRange = 0.5f..6.0f,
                            colors = SliderDefaults.colors(
                                thumbColor = MaterialTheme.colorScheme.primary,
                                activeTrackColor = MaterialTheme.colorScheme.primary,
                                inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.16f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("global_style_outline_thickness_slider")
                        )
                    }
                }
            }
        },

        // 4. Tile Gradient Fill
        ExpressiveCategoryItem(
            id = "global_gradient",
            label = "Gradient",
            icon = Icons.Default.Gradient,
            summary = if (isGradientActive) "On" else "Off",
            hasOverride = isGradientActive,
            testTag = "global_style_cat_gradient"
        ) {
            GlobalStyleToggleRow(
                title = "Tile Gradient Fill",
                subtitle = "Blend active tiles with theme tertiary gradient",
                checked = isGradientActive,
                testTag = "global_style_gradient_toggle",
                onCheckedChange = onShowQsTileGradientChange
            )
        },

        // 5. Top Rim Highlight
        ExpressiveCategoryItem(
            id = "global_top_rim",
            label = "Top Rim",
            icon = Icons.Default.Star,
            summary = if (isTopRimActive) "On" else "Off",
            hasOverride = isTopRimActive,
            testTag = "global_style_cat_top_rim"
        ) {
            GlobalStyleToggleRow(
                title = "Tile Top Rim Highlight",
                subtitle = "Subtle top edge glass highlight on tile surfaces",
                checked = isTopRimActive,
                testTag = "global_style_top_rim_toggle",
                onCheckedChange = onEnableTileTopRimChange
            )
        },

        // 6. App Widgets
        ExpressiveCategoryItem(
            id = "global_widgets",
            label = "Widgets",
            icon = Icons.Default.Widgets,
            summary = "${(appWidgetWidthScale * 100f).roundToInt()}%",
            hasOverride = widgetsCustomized,
            testTag = "global_style_cat_widgets"
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GlobalStyleToggleRow(
                    title = "Hide Widget Subtitles",
                    subtitle = "Hide subtitle labels beneath app widgets across the grid",
                    checked = hideWidgetSubtitles,
                    testTag = "global_style_app_widget_hide_subtitles_toggle",
                    onCheckedChange = onHideWidgetSubtitlesChange
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                GlobalStyleToggleRow(
                    title = "Remove App Widget Backgrounds",
                    subtitle = "Render all app widgets transparently without tile container backgrounds",
                    checked = appWidgetRemoveBackground,
                    testTag = "global_style_app_widget_remove_bg_toggle",
                    onCheckedChange = onAppWidgetRemoveBackgroundChange
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 10.dp)
                        ) {
                            Text(
                                text = "Widget Width",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Adjust horizontal width of app widgets inside their cells",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "${(appWidgetWidthScale * 100f).roundToInt()}%",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = appWidgetWidthScale.coerceIn(
                            PanelPreferences.MIN_TILE_WIDTH_SCALE,
                            PanelPreferences.MAX_TILE_WIDTH_SCALE
                        ),
                        onValueChange = { nextVal ->
                            val snapped = (nextVal * 20f).roundToInt() / 20f
                            onAppWidgetWidthScaleChange(snapped)
                        },
                        valueRange = PanelPreferences.MIN_TILE_WIDTH_SCALE..PanelPreferences.MAX_TILE_WIDTH_SCALE,
                        colors = SliderDefaults.colors(
                            thumbColor = MaterialTheme.colorScheme.primary,
                            activeTrackColor = MaterialTheme.colorScheme.primary,
                            inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.16f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("global_style_app_widget_width_slider")
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 10.dp)
                        ) {
                            Text(
                                text = "Widget Around Padding",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Negative expands widgets bigger; positive adds space around them",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "${appWidgetContentPaddingDp.roundToInt()} dp",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = appWidgetContentPaddingDp.coerceIn(
                            PanelPreferences.MIN_APP_WIDGET_CONTENT_PADDING_DP,
                            PanelPreferences.MAX_APP_WIDGET_CONTENT_PADDING_DP
                        ),
                        onValueChange = { nextVal ->
                            onAppWidgetContentPaddingChange(nextVal.roundToInt().toFloat())
                        },
                        valueRange = PanelPreferences.MIN_APP_WIDGET_CONTENT_PADDING_DP..PanelPreferences.MAX_APP_WIDGET_CONTENT_PADDING_DP,
                        colors = SliderDefaults.colors(
                            thumbColor = MaterialTheme.colorScheme.primary,
                            activeTrackColor = MaterialTheme.colorScheme.primary,
                            inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.16f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("global_style_app_widget_padding_slider")
                    )
                }
            }
        },

        // 7. Brand-new Complication Style Category (size-specific styles + 2×1 QQS Row + Visualizer)
        ExpressiveCategoryItem(
            id = "global_complication_style",
            label = "Comp Style",
            icon = Icons.Default.ViewQuilt,
            summary = when {
                globalActionRailActive -> "Action Rail"
                customCompStyleCount > 0 -> "$customCompStyleCount styled"
                else -> "Default"
            },
            hasOverride = globalCompStyleCustomized,
            testTag = "global_style_cat_complication_style"
        ) {
            GlobalComplicationStyleControlsContent(
                globalTileStyle = globalTileStyle,
                onGlobalTileStyleChange = onGlobalTileStyleChange
            )
        },

        // 8. Complications Width (up to 200%)
        ExpressiveCategoryItem(
            id = "global_complications",
            label = "Complications",
            icon = Icons.Default.SwapHoriz,
            summary = "${(complicationWidthScale * 100f).roundToInt()}%",
            hasOverride = complicationsCustomized,
            testTag = "global_style_cat_complications"
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 10.dp)
                        ) {
                            Text(
                                text = "Complication Width",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Adjust horizontal width of complication tiles and widgets (up to 200%)",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "${(complicationWidthScale * 100f).roundToInt()}%",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = complicationWidthScale.coerceIn(
                            PanelPreferences.MIN_TILE_WIDTH_SCALE,
                            PanelPreferences.MAX_COMPLICATION_WIDTH_SCALE
                        ),
                        onValueChange = { nextVal ->
                            val snapped = (nextVal * 20f).roundToInt() / 20f
                            onComplicationWidthScaleChange(snapped)
                        },
                        valueRange = PanelPreferences.MIN_TILE_WIDTH_SCALE..PanelPreferences.MAX_COMPLICATION_WIDTH_SCALE,
                        colors = SliderDefaults.colors(
                            thumbColor = MaterialTheme.colorScheme.primary,
                            activeTrackColor = MaterialTheme.colorScheme.primary,
                            inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.16f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("global_style_complication_width_slider")
                    )
                }
            }
        }
    )
}

@Composable
private fun GlobalStyleToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 6.dp)
        ) {
            Text(
                text = title,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        ExpressiveAnimatedSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = MaterialTheme.colorScheme.primary
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}

