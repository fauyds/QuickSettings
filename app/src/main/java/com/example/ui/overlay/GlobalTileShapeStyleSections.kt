package com.example.ui.overlay

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BorderOuter
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.PanelPreferences
import com.example.model.LargeTileCustomStyle
import com.example.model.LargeTileStylePreset
import com.example.model.TileIconBgStyle
import com.example.model.TileInsideIconPosition
import com.example.model.TileInsideLabelPosition
import com.example.ui.shape.QsShapeItem
import com.example.ui.shape.QsShapeManager
import com.example.ui.shape.insideShapeBorder
import com.example.ui.shape.panelTopRim
import com.example.ui.shape.panelTopRimBackground
import com.example.ui.theme.ExpressiveTheme
import com.example.ui.theme.LocalIsDarkTheme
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
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(scheme.primary.copy(alpha = 0.12f))
            .border(
                width = 1.dp,
                color = scheme.primary.copy(alpha = 0.28f),
                shape = RoundedCornerShape(14.dp)
            )
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = message,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = scheme.onSurface,
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp)
        )
        Surface(
            onClick = onApplyToAll,
            shape = RoundedCornerShape(percent = 50),
            color = scheme.primary,
            modifier = Modifier.testTag(testTag)
        ) {
            Text(
                text = "Apply to All",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = scheme.onPrimary,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
            )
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
    summarySubtitle: String
) {
    val scheme = MaterialTheme.colorScheme
    var isPreviewCollapsed by remember { mutableStateOf(false) }

    val safeColumns = columns.coerceAtLeast(1)
    val safeSpacing = advancedTileSpacingDp.coerceIn(
        PanelPreferences.MIN_ADVANCED_TILE_SPACING_DP,
        PanelPreferences.MAX_ADVANCED_TILE_SPACING_DP
    )
    val realisticCellWidthDp = ((344f - safeSpacing * (safeColumns - 1)) / safeColumns)
        .coerceAtLeast(48f)
        .dp
    val realisticRowHeightDp = resolveEffectiveAdvancedRowHeightDp(
        advancedModeEnabled = true,
        customTileHeightDp = advancedTileHeightDp,
        disableLabels = hideLabels,
        labelsInside = labelsInside,
        defaultWithLabelsDp = 96.dp,
        hideSubtitles = hideSubtitles,
        subtitlesInside = subtitlesInside
    )
    val noOutsideLabel = hideLabels || labelsInside
    val hasOutsideSubtitle = !hideLabels && !hideSubtitles && !subtitlesInside
    val noOutsideText = noOutsideLabel && !hasOutsideSubtitle
    val baseShapeSize = computeAdvancedBaseShapeSize(
        columns = safeColumns,
        cellWidth = realisticCellWidthDp,
        hideLabels = noOutsideText
    )
    val (shapeW, shapeH) = computeAdvancedShapeBoxSize(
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

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(ExpressiveTheme.colors.nestedElementSurface)
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .testTag("global_preview_sticky_card"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Header row with summary + Collapse/Expand toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = summaryTitle,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = summarySubtitle,
                    fontSize = 10.5.sp,
                    color = scheme.onSurfaceVariant,
                    maxLines = if (isPreviewCollapsed) 1 else 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Surface(
                onClick = { isPreviewCollapsed = !isPreviewCollapsed },
                shape = RoundedCornerShape(percent = 50),
                color = ExpressiveTheme.colors.cardSurface,
                modifier = Modifier
                    .heightIn(min = 36.dp)
                    .testTag("global_preview_collapse_toggle_btn")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = if (isPreviewCollapsed) "Show" else "Hide",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = scheme.onSurfaceVariant
                    )
                    Icon(
                        imageVector = if (isPreviewCollapsed) Icons.Default.KeyboardArrowDown else Icons.Default.KeyboardArrowUp,
                        contentDescription = if (isPreviewCollapsed) "Expand live preview" else "Collapse live preview",
                        tint = scheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        AnimatedVisibility(visible = !isPreviewCollapsed) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("global_preview_expanded_body"),
                contentAlignment = Alignment.Center
            ) {
                ScaledRealTilePreviewBox(
                    realWidthDp = realisticCellWidthDp * 2 + safeSpacing.dp,
                    realHeightDp = realisticRowHeightDp,
                    maxViewportHeightDp = 160.dp
                ) { _, _ ->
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
    }
}

@Composable
internal fun GlobalTileShapeTabSection(
    allShapes: List<QsShapeItem>,
    baseRows: Int,
    replaceXmlWithRounded: Boolean,
    globalActiveCornerDp: Float,
    globalInactiveCornerDp: Float,
    advancedTileSpacingDp: Float,
    advancedTileHeightDp: Float,
    advancedAdditionalRows: Int,
    advancedAllowOverlapEditing: Boolean,
    enabledTileShapeId: String,
    disabledTileShapeId: String,
    perTileShapeOverrideCount: Int,
    onReplaceXmlChange: (Boolean) -> Unit,
    onActiveCornerChange: (Float) -> Unit,
    onInactiveCornerChange: (Float) -> Unit,
    onTileSpacingChange: (Float) -> Unit,
    onTileHeightChange: (Float) -> Unit,
    onAdditionalRowsChange: (Int) -> Unit,
    onAllowOverlapEditingChange: (Boolean) -> Unit,
    onSelectShape: (target: GlobalShapeTarget, shapeId: String) -> Unit,
    onClearPerTileOverrides: () -> Unit
) {
    var shapeTarget by remember { mutableStateOf(GlobalShapeTarget.BOTH) }
    val activeTargetShapeId = when (shapeTarget) {
        GlobalShapeTarget.INACTIVE -> disabledTileShapeId
        else -> enabledTileShapeId
    }
    val selectedShapeItem = remember(activeTargetShapeId, allShapes) {
        QsShapeManager.getShapeItem(activeTargetShapeId)
    }

    val expandedSections = remember { mutableStateMapOf<String, Boolean>() }
    fun isSecExp(key: String): Boolean = expandedSections.getOrDefault(key, true)
    fun toggleSec(key: String) { expandedSections[key] = !isSecExp(key) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (perTileShapeOverrideCount > 0) {
            GlobalOverridesNoticeBanner(
                message = "$perTileShapeOverrideCount tile(s) have custom shape or corner overrides",
                testTag = "global_shape_clear_overrides_btn",
                onApplyToAll = onClearPerTileOverrides
            )
        }

        // 1. Tile Spacing & Row Height Section
        val isSpacingExp = isSecExp("shape_spacing")
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(ExpressiveTheme.colors.nestedElementSurface)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { toggleSec("shape_spacing") }
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    Icon(
                        imageVector = Icons.Default.Tune,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "TILE LAYOUT & SPACING",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.7.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Icon(
                    imageVector = if (isSpacingExp) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = if (isSpacingExp) "Collapse" else "Expand",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }

            AnimatedVisibility(visible = isSpacingExp) {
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
                                    Surface(
                                        onClick = { onTileHeightChange(PanelPreferences.AUTO_ADVANCED_TILE_HEIGHT_DP) },
                                        shape = RoundedCornerShape(percent = 50),
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                        modifier = Modifier.testTag("global_shape_tile_height_auto_btn")
                                    ) {
                                        Text(
                                            text = "Auto",
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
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

                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                    )

                    // Additional Rows slider
                    val safeAdditionalRows = advancedAdditionalRows.coerceIn(
                        PanelPreferences.MIN_ADVANCED_ADDITIONAL_ROWS,
                        PanelPreferences.MAX_ADVANCED_ADDITIONAL_ROWS
                    )
                    val totalRows = resolveEffectiveAdvancedRows(
                        baseRows = baseRows,
                        additionalRows = safeAdditionalRows,
                        advancedModeEnabled = true
                    )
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

                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                    )

                    // Allow Overlapping While Editing toggle (Free Placement / No Auto-Push)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Allow Overlapping While Editing",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Tiles stay in place when dragging or resizing; disable Done button if tiles overlap.",
                                fontSize = 11.sp,
                                lineHeight = 14.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = advancedAllowOverlapEditing,
                            onCheckedChange = onAllowOverlapEditingChange,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                checkedTrackColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier.testTag("global_shape_allow_overlap_editing_toggle")
                        )
                    }
                }
            }
        }

        // 2. Rounded corners & XML replacement controls Section
        val isRoundedExp = isSecExp("shape_rounded")
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(ExpressiveTheme.colors.nestedElementSurface)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { toggleSec("shape_rounded") }
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    Icon(
                        imageVector = Icons.Default.BorderOuter,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "ROUNDED SHAPE & CORNERS",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.7.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Icon(
                    imageVector = if (isRoundedExp) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = if (isRoundedExp) "Collapse" else "Expand",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }

            AnimatedVisibility(visible = isRoundedExp) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                                text = "Rounded Shape (Replace XML)",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Use adjustable rounded corners across all tiles",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = replaceXmlWithRounded,
                            onCheckedChange = onReplaceXmlChange,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                checkedTrackColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier.testTag("global_shape_rounded_toggle")
                        )
                    }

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
            }
        }

        // 3. XML Shape Target Selector Section
        val isTargetExp = isSecExp("shape_target")
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(ExpressiveTheme.colors.nestedElementSurface)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { toggleSec("shape_target") }
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    Icon(
                        imageVector = Icons.Default.Palette,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "TILE XML SHAPE TARGET",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.7.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Icon(
                    imageVector = if (isTargetExp) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = if (isTargetExp) "Collapse" else "Expand",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }

            AnimatedVisibility(visible = isTargetExp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val targets = GlobalShapeTarget.entries
                    targets.forEachIndexed { idx, target ->
                        val isSelected = shapeTarget == target
                        val segShape = when {
                            isSelected -> RoundedCornerShape(percent = 50)
                            idx == 0 -> RoundedCornerShape(
                                topStart = CornerSize(50),
                                bottomStart = CornerSize(50),
                                topEnd = CornerSize(4.dp),
                                bottomEnd = CornerSize(4.dp)
                            )
                            idx == targets.lastIndex -> RoundedCornerShape(
                                topStart = CornerSize(4.dp),
                                bottomStart = CornerSize(4.dp),
                                topEnd = CornerSize(50),
                                bottomEnd = CornerSize(50)
                            )
                            else -> RoundedCornerShape(4.dp)
                        }
                        Surface(
                            onClick = { shapeTarget = target },
                            shape = segShape,
                            color = if (isSelected) {
                                ExpressiveTheme.colors.selectorSelected
                            } else {
                                ExpressiveTheme.colors.nestedElementSurface
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 42.dp)
                                .testTag("global_shape_target_${target.id}")
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                                Text(
                                    text = target.label,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4. Per-Tile XML Shape Picker Section
        val isPickerExp = isSecExp("shape_picker")
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(ExpressiveTheme.colors.nestedElementSurface)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { toggleSec("shape_picker") }
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    Icon(
                        imageVector = Icons.Default.Widgets,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "XML SHAPE PICKER (${shapeTarget.label})",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.7.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Icon(
                    imageVector = if (isPickerExp) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = if (isPickerExp) "Collapse" else "Expand",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }

            AnimatedVisibility(visible = isPickerExp) {
                PerTileXmlShapePickerSection(
                    tileId = "global_shape_${shapeTarget.id}",
                    allShapes = allShapes,
                    selectedShapeItem = selectedShapeItem,
                    currentPerTileShapeId = null,
                    globalShapeId = activeTargetShapeId,
                    onSelectShape = { pickedId ->
                        if (!pickedId.isNullOrBlank()) {
                            onSelectShape(shapeTarget, pickedId)
                        }
                    }
                )
            }
        }
    }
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
            value = valueDp.coerceIn(0f, 48f),
            onValueChange = { nextVal ->
                onValueChange(nextVal.roundToInt().toFloat().coerceIn(0f, 48f))
            },
            valueRange = 0f..48f,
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

@Composable
internal fun GlobalTileStyleTabSection(
    globalTileStyle: LargeTileCustomStyle,
    tileOutlineEnabled: Boolean,
    tileOutlineThicknessDp: Float,
    showQsTileGradient: Boolean,
    enableTileTopRim: Boolean,
    perTileStyleOverrideCount: Int,
    onGlobalTileStyleChange: (LargeTileCustomStyle?) -> Unit,
    onTileOutlineEnabledChange: (Boolean) -> Unit,
    onTileOutlineThicknessChange: (Float) -> Unit,
    onShowQsTileGradientChange: (Boolean) -> Unit,
    onEnableTileTopRimChange: (Boolean) -> Unit,
    onClearPerTileOverrides: () -> Unit
) {
    val expandedSections = remember { mutableStateMapOf<String, Boolean>() }
    fun isSecExp(key: String): Boolean = expandedSections.getOrDefault(key, true)
    fun toggleSec(key: String) { expandedSections[key] = !isSecExp(key) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (perTileStyleOverrideCount > 0) {
            GlobalOverridesNoticeBanner(
                message = "$perTileStyleOverrideCount tile(s) have custom per-tile style overrides",
                testTag = "global_style_clear_overrides_btn",
                onApplyToAll = onClearPerTileOverrides
            )
        }

        LargeTileAppearanceSection(
            resolved = globalTileStyle,
            showOutlineAndGradientPresets = false,
            showTopRimControl = false,
            onStyleChange = onGlobalTileStyleChange
        )

        val isOutlineActive = tileOutlineEnabled || globalTileStyle.preset == LargeTileStylePreset.OUTLINE
        val isGradientActive = showQsTileGradient || globalTileStyle.preset == LargeTileStylePreset.GRADIENT
        val isTopRimActive = globalTileStyle.topRimOverride ?: enableTileTopRim

        // Global surface effects card with expandable sections
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(ExpressiveTheme.colors.nestedElementSurface)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 1. Outline Mode Section
            val isOutlineExp = isSecExp("global_outline")
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(ExpressiveTheme.colors.nestedElementSurface.copy(alpha = 0.5f))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { toggleSec("global_outline") }
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        Icon(
                            imageVector = Icons.Default.BorderOuter,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "TILE OUTLINE MODE",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Icon(
                        imageVector = if (isOutlineExp) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = if (isOutlineExp) "Collapse" else "Expand",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }

                AnimatedVisibility(visible = isOutlineExp) {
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
                }
            }

            // 2. Gradient Fill Section
            val isGradExp = isSecExp("global_gradient")
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(ExpressiveTheme.colors.nestedElementSurface.copy(alpha = 0.5f))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { toggleSec("global_gradient") }
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "TILE GRADIENT FILL",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Icon(
                        imageVector = if (isGradExp) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = if (isGradExp) "Collapse" else "Expand",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }

                AnimatedVisibility(visible = isGradExp) {
                    GlobalStyleToggleRow(
                        title = "Tile Gradient Fill",
                        subtitle = "Blend active tiles with theme tertiary gradient",
                        checked = isGradientActive,
                        testTag = "global_style_gradient_toggle",
                        onCheckedChange = onShowQsTileGradientChange
                    )
                }
            }

            // 3. Top Rim Highlight Section
            val isRimExp = isSecExp("global_rim")
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(ExpressiveTheme.colors.nestedElementSurface.copy(alpha = 0.5f))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { toggleSec("global_rim") }
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "TILE TOP RIM HIGHLIGHT",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Icon(
                        imageVector = if (isRimExp) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = if (isRimExp) "Collapse" else "Expand",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }

                AnimatedVisibility(visible = isRimExp) {
                    GlobalStyleToggleRow(
                        title = "Tile Top Rim Highlight",
                        subtitle = "Subtle top edge glass highlight on tile surfaces",
                        checked = isTopRimActive,
                        testTag = "global_style_top_rim_toggle",
                        onCheckedChange = onEnableTileTopRimChange
                    )
                }
            }

            // 4. App Widgets Section (Background & Around Padding)
            val isWidgetBgExp = isSecExp("global_widget_bg")
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(ExpressiveTheme.colors.nestedElementSurface.copy(alpha = 0.5f))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { toggleSec("global_widget_bg") }
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Widgets,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "APP WIDGETS",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Icon(
                        imageVector = if (isWidgetBgExp) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = if (isWidgetBgExp) "Collapse" else "Expand",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }

                AnimatedVisibility(visible = isWidgetBgExp) {
                    val context = androidx.compose.ui.platform.LocalContext.current
                    val globalRemoveWidgetBg by PanelPreferences.appWidgetRemoveBackground.collectAsState()
                    val globalHideWidgetSubtitles by PanelPreferences.hideWidgetSubtitles.collectAsState()
                    val globalWidgetPaddingDp by PanelPreferences.appWidgetContentPaddingDp.collectAsState()
                    val globalWidgetWidthScale by PanelPreferences.appWidgetWidthScale.collectAsState()
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        GlobalStyleToggleRow(
                            title = "Hide Widget Subtitles",
                            subtitle = "Hide subtitle labels beneath app widgets across the grid",
                            checked = globalHideWidgetSubtitles,
                            testTag = "global_style_app_widget_hide_subtitles_toggle",
                            onCheckedChange = { PanelPreferences.setHideWidgetSubtitles(context, it) }
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                        GlobalStyleToggleRow(
                            title = "Remove App Widget Backgrounds",
                            subtitle = "Render all app widgets transparently without tile container backgrounds",
                            checked = globalRemoveWidgetBg,
                            testTag = "global_style_app_widget_remove_bg_toggle",
                            onCheckedChange = { PanelPreferences.setAppWidgetRemoveBackground(context, it) }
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
                                    text = "${(globalWidgetWidthScale * 100f).roundToInt()}%",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Slider(
                                value = globalWidgetWidthScale.coerceIn(
                                    PanelPreferences.MIN_TILE_WIDTH_SCALE,
                                    PanelPreferences.MAX_TILE_WIDTH_SCALE
                                ),
                                onValueChange = { nextVal ->
                                    val snapped = (nextVal * 20f).roundToInt() / 20f
                                    PanelPreferences.setAppWidgetWidthScale(context, snapped)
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
                                    text = "${globalWidgetPaddingDp.roundToInt()} dp",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Slider(
                                value = globalWidgetPaddingDp.coerceIn(
                                    PanelPreferences.MIN_APP_WIDGET_CONTENT_PADDING_DP,
                                    PanelPreferences.MAX_APP_WIDGET_CONTENT_PADDING_DP
                                ),
                                onValueChange = { nextVal ->
                                    PanelPreferences.setAppWidgetContentPaddingDp(
                                        context,
                                        nextVal.roundToInt().toFloat()
                                    )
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
                }
            }

            // 5. Complications Width Section
            val isCompStyleExp = isSecExp("global_complication_width")
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(ExpressiveTheme.colors.nestedElementSurface.copy(alpha = 0.5f))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { toggleSec("global_complication_width") }
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "COMPLICATIONS",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Icon(
                        imageVector = if (isCompStyleExp) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = if (isCompStyleExp) "Collapse" else "Expand",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }

                AnimatedVisibility(visible = isCompStyleExp) {
                    val context = androidx.compose.ui.platform.LocalContext.current
                    val globalCompWidthScale by PanelPreferences.complicationWidthScale.collectAsState()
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
                                    text = "Adjust horizontal width of complication tiles and widgets",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "${(globalCompWidthScale * 100f).roundToInt()}%",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Slider(
                            value = globalCompWidthScale.coerceIn(
                                PanelPreferences.MIN_TILE_WIDTH_SCALE,
                                PanelPreferences.MAX_TILE_WIDTH_SCALE
                            ),
                            onValueChange = { nextVal ->
                                val snapped = (nextVal * 20f).roundToInt() / 20f
                                PanelPreferences.setComplicationWidthScale(context, snapped)
                            },
                            valueRange = PanelPreferences.MIN_TILE_WIDTH_SCALE..PanelPreferences.MAX_TILE_WIDTH_SCALE,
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
        }
    }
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
                .padding(end = 10.dp)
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
        Switch(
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
