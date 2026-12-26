package com.example.ui.customizer

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import com.example.ui.theme.ExpressiveTextButton
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.BrightnessMedium
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VerticalAlignBottom
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.IconButton
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.HorizontalRule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SimCard
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.text.style.LineHeightStyle
import com.example.data.BatteryPercentageLocation
import com.example.data.ClearAllFabPosition
import com.example.data.DatePosition
import com.example.data.EditButtonPosition
import com.example.data.IndicatorIconsPosition
import com.example.data.PanelPreferences
import com.example.data.SettingsIconLocation
import com.example.model.QsGridLayout
import com.example.ui.theme.ExpressiveCardShapes
import com.example.ui.theme.ExpressiveIconButton
import com.example.ui.theme.ExpressiveMotion
import com.example.ui.theme.ExpressiveSegmentedFilterChip
import com.example.ui.theme.SegmentedButtonShapes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedButton
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import androidx.compose.foundation.background

import androidx.compose.material3.HorizontalDivider

@Composable
fun QsTweaksSection(
    modifier: Modifier = Modifier,
    subPage: QsTweaksSubPage? = null
) {
    val context = LocalContext.current
    val isAndroidOreoStyle by PanelPreferences.isAndroidOreoStyle.collectAsState()
    val isAndroidMarshmallowStyle by PanelPreferences.isAndroidMarshmallowStyle.collectAsState()
    val isAndroidKitKatStyle by PanelPreferences.isAndroidKitKatStyle.collectAsState()
    val isClassicStyle = isAndroidOreoStyle || isAndroidMarshmallowStyle || isAndroidKitKatStyle
    val gridLayout by PanelPreferences.gridLayout.collectAsState()
    val enableQqsHorizontalScroll by PanelPreferences.enableQqsHorizontalScroll.collectAsState()
    val experimentalAdvancedEditMode by PanelPreferences.experimentalAdvancedEditMode.collectAsState()
    val dragHandleLength by PanelPreferences.dragHandleLength.collectAsState()
    val datePosition by PanelPreferences.datePosition.collectAsState()
    val editButtonPosition by PanelPreferences.editButtonPosition.collectAsState()
    val batteryPercentageLocation by PanelPreferences.batteryPercentageLocation.collectAsState()
    val indicatorIconsPosition by PanelPreferences.indicatorIconsPosition.collectAsState()
    val settingsIconLocation by PanelPreferences.settingsIconLocation.collectAsState()
    val hideQqsDragHandle by PanelPreferences.hideQqsDragHandle.collectAsState()
    val hideQqsTiles by PanelPreferences.hideQqsTiles.collectAsState()
    val hideQqsEmptyNotifLabels by PanelPreferences.hideQqsEmptyNotifLabels.collectAsState()
    val qsTileLabelFontSize by PanelPreferences.qsTileLabelFontSize.collectAsState()
    val qsTileSubtitleFontSize by PanelPreferences.qsTileSubtitleFontSize.collectAsState()
    val hideDateInExpanded by PanelPreferences.hideDateInExpanded.collectAsState()
    val disableLabelsInExpanded by PanelPreferences.disableLabelsInExpanded.collectAsState()
    val collapseExpandOptions by PanelPreferences.collapseExpandOptions.collectAsState()
    val hideBrightnessSlider by PanelPreferences.hideBrightnessSlider.collectAsState()
    val brightnessAtBottom by PanelPreferences.brightnessAtBottom.collectAsState()
    val hideBrightnessPercentage by PanelPreferences.hideBrightnessPercentage.collectAsState()
    val hideBrightnessIcon by PanelPreferences.hideBrightnessIcon.collectAsState()
    val showBrightnessPlusMinus by PanelPreferences.showBrightnessPlusMinus.collectAsState()
    val disableClearAllBackground by PanelPreferences.disableClearAllBackground.collectAsState()
    val clearAllFabOffsetX by PanelPreferences.clearAllFabOffsetX.collectAsState()
    val clearAllFabOffsetY by PanelPreferences.clearAllFabOffsetY.collectAsState()
    val clearAllFabSize by PanelPreferences.clearAllFabSize.collectAsState()
    val clearAllFabPosition by PanelPreferences.clearAllFabPosition.collectAsState()
    val useClearAllFab by PanelPreferences.useClearAllFab.collectAsState()
    val enablePanelShadows by PanelPreferences.enablePanelShadows.collectAsState()
    val panelShadowElevation by PanelPreferences.panelShadowElevation.collectAsState()
    val panelShadowOffsetY by PanelPreferences.panelShadowOffsetY.collectAsState()
    val panelShadowAlpha by PanelPreferences.panelShadowAlpha.collectAsState()
    val showCarrier by PanelPreferences.showCarrier.collectAsState()
    val showCarrierDivider by PanelPreferences.showCarrierDivider.collectAsState()
    val carrierDividerAsLine by PanelPreferences.carrierDividerAsLine.collectAsState()
    val hideCarrierInExpanded by PanelPreferences.hideCarrierInExpanded.collectAsState()

    var fontSizesExpanded by rememberSaveable { mutableStateOf(false) }
    var dragHandleExpanded by rememberSaveable { mutableStateOf(false) }
    var qqsCarrierExpandSizeExpanded by rememberSaveable { mutableStateOf(false) }

    val pinnedIds by PinnedCardsManager.getPinnedCardIds(CustomizeCategory.QS_TWEAKS, context).collectAsState()
    val hiddenIds by PinnedCardsManager.getHiddenCardIds().collectAsState()
    val isUserHidden = { id: String -> HiddenFeatureCatalog.isCardHidden(id, hiddenIds) }

    val gridDensityCard = @Composable { shape: androidx.compose.ui.graphics.Shape ->
        PinnableCardWrapper("qs_grid_density_card", CustomizeCategory.QS_TWEAKS) {
            SettingsCard(
                shape = shape,
                modifier = Modifier.testTag("qs_grid_density_card")
            ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(androidx.compose.foundation.shape.CircleShape)
                            .background(com.example.ui.theme.settingsOptionIconBackground(MaterialTheme.colorScheme.primaryContainer)),
                        contentAlignment = Alignment.Center
                    ) {
                        androidx.compose.material3.Icon(
                            imageVector = androidx.compose.material.icons.Icons.Default.GridView,
                            contentDescription = null,
                            tint = com.example.ui.theme.settingsOptionIconTint(MaterialTheme.colorScheme.onPrimaryContainer),
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    SettingsTitleDescription(
                        title = "QS Grid Layout Density",
                        description = "Choose column and row dimensions for expanded Quick Settings tiles.",
                        modifier = Modifier.weight(1f),
                        descriptionFontSize = 12.sp
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val allGrids = QsGridLayout.entries
                    allGrids.forEach { grid ->
                        ExpressiveSegmentedFilterChip(
                            item = grid,
                            items = allGrids,
                            selectedItem = gridLayout,
                            onClick = { PanelPreferences.setGridLayout(context, grid) },
                            label = { Text(grid.label, fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                containerColor = MaterialTheme.colorScheme.background,
                                labelColor = MaterialTheme.colorScheme.onSurface
                            ),
                            modifier = Modifier.testTag("grid_col_${grid.id}")
                        )
                    }
                }
            }
        }
    }
}

    val enableQqsHorizontalScrollCard = @Composable { shape: androidx.compose.ui.graphics.Shape ->
        PinnableCardWrapper("enable_qqs_horizontal_scroll_card", CustomizeCategory.QS_TWEAKS, "QQS Horizontal Scroll") {
            SettingsCard(
                shape = shape,
                modifier = Modifier.testTag("enable_qqs_horizontal_scroll_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(com.example.ui.theme.settingsOptionIconBackground(MaterialTheme.colorScheme.primaryContainer)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.SwapHoriz,
                                contentDescription = null,
                                tint = com.example.ui.theme.settingsOptionIconTint(MaterialTheme.colorScheme.onPrimaryContainer),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        SettingsTitleDescription(
                            title = "Horizontal Scroll QS Tiles",
                            description = "Allow horizontally scrolling through all active QQS tiles in collapsed header.",
                            modifier = Modifier.weight(1f),
                            descriptionFontSize = 12.sp
                        )
                    }
                    Switch(
                        checked = enableQqsHorizontalScroll,
                        onCheckedChange = { PanelPreferences.setEnableQqsHorizontalScroll(context, it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                            checkedTrackColor = MaterialTheme.colorScheme.primary,
                            uncheckedThumbColor = MaterialTheme.colorScheme.outline,
                            uncheckedTrackColor = MaterialTheme.colorScheme.surface
                        ),
                        modifier = Modifier.testTag("enable_qqs_horizontal_scroll_switch")
                    )
                }
            }
        }
    }

    val experimentalAdvancedEditModeCard = @Composable { shape: androidx.compose.ui.graphics.Shape ->
        PinnableCardWrapper("experimental_advanced_edit_mode_card", CustomizeCategory.QS_TWEAKS, "Advanced Edit Mode") {
            SettingsCard(
                shape = shape,
                modifier = Modifier.testTag("experimental_advanced_edit_mode_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(com.example.ui.theme.settingsOptionIconBackground(MaterialTheme.colorScheme.primaryContainer)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AspectRatio,
                                    contentDescription = null,
                                    tint = com.example.ui.theme.settingsOptionIconTint(MaterialTheme.colorScheme.onPrimaryContainer),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            SettingsTitleDescription(
                                title = "Advanced Edit Mode",
                                description = "Switch tile editor to free-form grid resizing with bottom-right handles. Non-1:1 tiles temporarily use rounded rectangles until resized back to 1:1.",
                                modifier = Modifier.weight(1f),
                                descriptionFontSize = 12.sp
                            )
                        }
                        Switch(
                            checked = experimentalAdvancedEditMode,
                            onCheckedChange = { PanelPreferences.setExperimentalAdvancedEditMode(context, it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                checkedTrackColor = MaterialTheme.colorScheme.primary,
                                uncheckedThumbColor = MaterialTheme.colorScheme.outline,
                                uncheckedTrackColor = MaterialTheme.colorScheme.surface
                            ),
                            modifier = Modifier.testTag("experimental_advanced_edit_mode_switch")
                        )
                    }
                    androidx.compose.material3.Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = "EXPERIMENTAL",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }

    val dragHandleLengthCard = @Composable { shape: androidx.compose.ui.graphics.Shape ->
        PinnableCardWrapper("qs_drag_handle_length_card", CustomizeCategory.QS_TWEAKS) {
            SettingsCard(
                shape = shape,
                modifier = Modifier.testTag("qs_drag_handle_length_card")
            ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .then(
                                if (collapseExpandOptions) Modifier.pinnableClickable { dragHandleExpanded = !dragHandleExpanded } else Modifier
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(androidx.compose.foundation.shape.CircleShape)
                                .background(com.example.ui.theme.settingsOptionIconBackground(MaterialTheme.colorScheme.primaryContainer)),
                            contentAlignment = Alignment.Center
                        ) {
                            androidx.compose.material3.Icon(
                                imageVector = androidx.compose.material.icons.Icons.Default.DragHandle,
                                contentDescription = null,
                                tint = com.example.ui.theme.settingsOptionIconTint(MaterialTheme.colorScheme.onPrimaryContainer),
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        SettingsTitleDescription(
                            title = "Drag Handle Length",
                            description = "Customize the width of the quick settings expansion drag pill indicator.",
                            modifier = Modifier.weight(1f),
                            descriptionFontSize = 12.sp
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "${dragHandleLength.toInt()} dp",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            lineHeight = SettingsTypographyDefaults.compactLineHeight(13.sp),
                            style = SettingsTypographyDefaults.CompactTextStyle,
                            color = MaterialTheme.colorScheme.primary
                        )

                        if (collapseExpandOptions) {
                            val dragHandleChevron by animateFloatAsState(
                                targetValue = if (dragHandleExpanded) 180f else 0f,
                                animationSpec = ExpressiveMotion.spatialFast(),
                                label = "drag_handle_chevron"
                            )
                            ExpressiveIconButton(
                                onClick = { dragHandleExpanded = !dragHandleExpanded },
                                modifier = Modifier.size(36.dp).testTag("toggle_expand_drag_handle")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ExpandMore,
                                    contentDescription = if (dragHandleExpanded) "Collapse" else "Expand",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.graphicsLayer { rotationZ = dragHandleChevron }
                                )
                            }
                        }
                    }
                }

                AnimatedVisibility(
                    visible = !collapseExpandOptions || dragHandleExpanded,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Slider(
                            value = dragHandleLength,
                            onValueChange = { PanelPreferences.setDragHandleLength(context, it) },
                            valueRange = 20f..80f,
                            modifier = Modifier.fillMaxWidth(),
                            colors = SliderDefaults.colors(
                                thumbColor = MaterialTheme.colorScheme.primary,
                                activeTrackColor = MaterialTheme.colorScheme.primary,
                                inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f)
                            )
                        )

                        if (!isUserHidden("hide_qqs_drag_handle_card")) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SettingsTitleDescription(
                                    title = "Hide QQS Drag Handle",
                                    description = "Hide the visual drag pill indicator at the bottom of the compact QQS panel.",
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 12.dp),
                                    titleFontSize = 13.sp,
                                    titleFontWeight = FontWeight.SemiBold,
                                    descriptionFontSize = 11.5.sp
                                )

                                Switch(
                                    checked = hideQqsDragHandle,
                                    onCheckedChange = { PanelPreferences.setHideQqsDragHandle(context, it) },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                        checkedTrackColor = MaterialTheme.colorScheme.primary,
                                        uncheckedThumbColor = MaterialTheme.colorScheme.outline,
                                        uncheckedTrackColor = MaterialTheme.colorScheme.surface
                                    ),
                                    modifier = Modifier.testTag("hide_qqs_drag_handle_toggle")
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

    val datePositionCard = @Composable { shape: androidx.compose.ui.graphics.Shape ->
        PinnableCardWrapper("date_position_card", CustomizeCategory.QS_TWEAKS) {
            SettingsCard(
                shape = shape,
                modifier = Modifier.testTag("date_position_card")
            ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(androidx.compose.foundation.shape.CircleShape)
                            .background(com.example.ui.theme.settingsOptionIconBackground(MaterialTheme.colorScheme.primaryContainer)),
                        contentAlignment = Alignment.Center
                    ) {
                        androidx.compose.material3.Icon(
                            imageVector = androidx.compose.material.icons.Icons.Default.Event,
                            contentDescription = null,
                            tint = com.example.ui.theme.settingsOptionIconTint(MaterialTheme.colorScheme.onPrimaryContainer),
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    SettingsTitleDescription(
                        title = "Date Position in Header",
                        description = "Choose where to place the date display relative to the clock time in the QQS header bar.",
                        modifier = Modifier.weight(1f),
                        descriptionFontSize = 12.sp
                    )
                }

                if (isClassicStyle) {
                    val isHidden = datePosition == DatePosition.HIDDEN
                    val options = listOf("Shown", "Hidden")
                    val selectedOption = if (isHidden) "Hidden" else "Shown"
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        options.forEach { opt ->
                            ExpressiveSegmentedFilterChip(
                                item = opt,
                                items = options,
                                selectedItem = selectedOption,
                                onClick = {
                                    if (opt == "Shown") {
                                        PanelPreferences.setDatePosition(context, DatePosition.BELOW_TIME)
                                    } else {
                                        PanelPreferences.setDatePosition(context, DatePosition.HIDDEN)
                                    }
                                },
                                label = { Text(opt, fontSize = 10.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                    containerColor = MaterialTheme.colorScheme.background,
                                    labelColor = MaterialTheme.colorScheme.onSurface
                                ),
                                modifier = Modifier.testTag("date_pos_oreo_${opt.lowercase()}")
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val allDatePositions = DatePosition.entries
                        allDatePositions.forEach { pos ->
                            ExpressiveSegmentedFilterChip(
                                item = pos,
                                items = allDatePositions,
                                selectedItem = datePosition,
                                onClick = { PanelPreferences.setDatePosition(context, pos) },
                                label = { Text(pos.label, fontSize = 10.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                    containerColor = MaterialTheme.colorScheme.background,
                                    labelColor = MaterialTheme.colorScheme.onSurface
                                ),
                                modifier = Modifier.testTag("date_pos_${pos.id}")
                            )
                        }
                    }
                }

                if (!isClassicStyle && !isUserHidden("hide_date_in_expanded_card")) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SettingsTitleDescription(
                            title = "Hide Date in Expanded QS",
                            description = "Hide the date display when the Quick Settings panel is fully expanded.",
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 12.dp),
                            titleFontSize = 13.sp,
                            titleFontWeight = FontWeight.SemiBold,
                            descriptionFontSize = 11.5.sp
                        )

                        Switch(
                            checked = hideDateInExpanded,
                            onCheckedChange = { PanelPreferences.setHideDateInExpanded(context, it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                checkedTrackColor = MaterialTheme.colorScheme.primary,
                                uncheckedThumbColor = MaterialTheme.colorScheme.outline,
                                uncheckedTrackColor = MaterialTheme.colorScheme.surface
                            ),
                            modifier = Modifier.testTag("hide_date_in_expanded_toggle")
                        )
                    }
                }
            }
        }
    }
}

    val editPencilLocationCard = @Composable { shape: androidx.compose.ui.graphics.Shape ->
        PinnableCardWrapper("edit_pencil_location_card", CustomizeCategory.QS_TWEAKS) {
            SettingsCard(
                shape = shape,
                modifier = Modifier.testTag("edit_pencil_location_card")
            ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(androidx.compose.foundation.shape.CircleShape)
                            .background(com.example.ui.theme.settingsOptionIconBackground(MaterialTheme.colorScheme.primaryContainer)),
                        contentAlignment = Alignment.Center
                    ) {
                        androidx.compose.material3.Icon(
                            imageVector = androidx.compose.material.icons.Icons.Default.Edit,
                            contentDescription = null,
                            tint = com.example.ui.theme.settingsOptionIconTint(MaterialTheme.colorScheme.onPrimaryContainer),
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    SettingsTitleDescription(
                        title = "Edit Pencil Icon Location",
                        description = "Choose whether the edit (pencil) icon is located in the QS footer, top header, both, or hidden.",
                        modifier = Modifier.weight(1f),
                        descriptionFontSize = 12.sp
                    )
                }

                if (isClassicStyle) {
                    val isHidden = editButtonPosition == EditButtonPosition.NONE
                    val options = listOf("Shown", "Hidden")
                    val selectedOption = if (isHidden) "Hidden" else "Shown"
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        options.forEach { opt ->
                            ExpressiveSegmentedFilterChip(
                                item = opt,
                                items = options,
                                selectedItem = selectedOption,
                                onClick = {
                                    if (opt == "Shown") {
                                        PanelPreferences.setEditButtonPosition(context, EditButtonPosition.FOOTER)
                                    } else {
                                        PanelPreferences.setEditButtonPosition(context, EditButtonPosition.NONE)
                                    }
                                },
                                label = { Text(opt, fontSize = 10.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                    containerColor = MaterialTheme.colorScheme.background,
                                    labelColor = MaterialTheme.colorScheme.onSurface
                                ),
                                modifier = Modifier.testTag("edit_pos_oreo_${opt.lowercase()}")
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val allEditPositions = EditButtonPosition.entries
                        allEditPositions.forEach { pos ->
                            ExpressiveSegmentedFilterChip(
                                item = pos,
                                items = allEditPositions,
                                selectedItem = editButtonPosition,
                                onClick = { PanelPreferences.setEditButtonPosition(context, pos) },
                                label = { Text(pos.label, fontSize = 10.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                    containerColor = MaterialTheme.colorScheme.background,
                                    labelColor = MaterialTheme.colorScheme.onSurface
                                ),
                                modifier = Modifier.testTag("edit_pos_${pos.id}")
                            )
                        }
                    }
                }
            }
        }
    }
}

    val moveCollapseToQqsFooterCard = @Composable { shape: androidx.compose.ui.graphics.Shape ->
        PinnableCardWrapper("move_collapse_to_qqs_footer_card", CustomizeCategory.QS_TWEAKS, "Collapse Button in QQS Footer") {
            SettingsCard(
                shape = shape,
                modifier = Modifier.testTag("move_collapse_to_qqs_footer_card")
            ) {
                val moveCollapseToQqsFooter by PanelPreferences.moveCollapseToQqsFooter.collectAsState()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(com.example.ui.theme.settingsOptionIconBackground(MaterialTheme.colorScheme.primaryContainer)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.ExpandMore,
                                contentDescription = null,
                                tint = com.example.ui.theme.settingsOptionIconTint(MaterialTheme.colorScheme.onPrimaryContainer),
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        SettingsTitleDescription(
                            title = "Move Collapse Button to QQS Footer",
                            description = "Show the expand/collapse chevron button directly inside the QQS footer bar",
                            modifier = Modifier.weight(1f),
                            descriptionFontSize = 12.sp
                        )
                    }

                    Switch(
                        checked = moveCollapseToQqsFooter,
                        onCheckedChange = { PanelPreferences.setMoveCollapseToQqsFooter(context, it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                            checkedTrackColor = MaterialTheme.colorScheme.primary,
                            uncheckedThumbColor = MaterialTheme.colorScheme.outline,
                            uncheckedTrackColor = MaterialTheme.colorScheme.surface
                        ),
                        modifier = Modifier.testTag("move_collapse_to_qqs_footer_toggle")
                    )
                }
            }
        }
    }

    val batteryPercentageLocationCard = @Composable { shape: androidx.compose.ui.graphics.Shape ->
        PinnableCardWrapper("battery_percentage_location_card", CustomizeCategory.QS_TWEAKS) {
            SettingsCard(
                shape = shape,
                modifier = Modifier.testTag("battery_percentage_location_card")
            ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(androidx.compose.foundation.shape.CircleShape)
                            .background(com.example.ui.theme.settingsOptionIconBackground(MaterialTheme.colorScheme.primaryContainer)),
                        contentAlignment = Alignment.Center
                    ) {
                        androidx.compose.material3.Icon(
                            imageVector = androidx.compose.material.icons.Icons.Default.BatteryFull,
                            contentDescription = null,
                            tint = com.example.ui.theme.settingsOptionIconTint(MaterialTheme.colorScheme.onPrimaryContainer),
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    SettingsTitleDescription(
                        title = "Battery Percentage Location",
                        description = "Choose where to place the battery percentage indicator.",
                        modifier = Modifier.weight(1f),
                        descriptionFontSize = 12.sp
                    )
                }

                if (isClassicStyle) {
                    val isHidden = batteryPercentageLocation == BatteryPercentageLocation.HIDDEN
                    val options = listOf("Shown", "Hidden")
                    val selectedOption = if (isHidden) "Hidden" else "Shown"
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        options.forEach { opt ->
                            ExpressiveSegmentedFilterChip(
                                item = opt,
                                items = options,
                                selectedItem = selectedOption,
                                onClick = {
                                    if (opt == "Shown") {
                                        PanelPreferences.setBatteryPercentageLocation(context, BatteryPercentageLocation.HEADER)
                                    } else {
                                        PanelPreferences.setBatteryPercentageLocation(context, BatteryPercentageLocation.HIDDEN)
                                    }
                                },
                                label = { Text(opt, fontSize = 10.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                    containerColor = MaterialTheme.colorScheme.background,
                                    labelColor = MaterialTheme.colorScheme.onSurface
                                ),
                                modifier = Modifier.testTag("battery_pos_oreo_${opt.lowercase()}")
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val allBatteryLocs = BatteryPercentageLocation.entries
                        allBatteryLocs.forEach { loc ->
                            ExpressiveSegmentedFilterChip(
                                item = loc,
                                items = allBatteryLocs,
                                selectedItem = batteryPercentageLocation,
                                onClick = { PanelPreferences.setBatteryPercentageLocation(context, loc) },
                                label = { Text(loc.label, fontSize = 10.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                    containerColor = MaterialTheme.colorScheme.background,
                                    labelColor = MaterialTheme.colorScheme.onSurface
                                ),
                                modifier = Modifier.testTag("battery_pos_${loc.id}")
                            )
                        }
                    }
                }
            }
        }
    }
}

    val indicatorIconsPositionCard = @Composable { shape: androidx.compose.ui.graphics.Shape ->
        PinnableCardWrapper("indicator_icons_position_card", CustomizeCategory.QS_TWEAKS) {
            SettingsCard(
                shape = shape,
                modifier = Modifier.testTag("indicator_icons_position_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(androidx.compose.foundation.shape.CircleShape)
                                .background(com.example.ui.theme.settingsOptionIconBackground(MaterialTheme.colorScheme.primaryContainer)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Wifi,
                                contentDescription = null,
                                tint = com.example.ui.theme.settingsOptionIconTint(MaterialTheme.colorScheme.onPrimaryContainer),
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        SettingsTitleDescription(
                            title = "Indicator Icons Position",
                            description = "Choose where Bluetooth, Mobile Data, Hotspot, Ringer Mode, and Wi-Fi status icons appear.",
                            modifier = Modifier.weight(1f),
                            descriptionFontSize = 12.sp
                        )
                    }

                    val positionOptions = remember(isClassicStyle) {
                        if (isClassicStyle) {
                            IndicatorIconsPosition.entries.filter { it != IndicatorIconsPosition.QQS_PANEL }
                        } else {
                            IndicatorIconsPosition.entries
                        }
                    }
                    val selectedPos = if (isClassicStyle && indicatorIconsPosition == IndicatorIconsPosition.QQS_PANEL) {
                        IndicatorIconsPosition.ABOVE_BATTERY
                    } else {
                        indicatorIconsPosition
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        positionOptions.forEach { pos ->
                            ExpressiveSegmentedFilterChip(
                                item = pos,
                                items = positionOptions,
                                selectedItem = selectedPos,
                                onClick = { PanelPreferences.setIndicatorIconsPosition(context, pos) },
                                label = { Text(pos.label, fontSize = 10.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                    containerColor = MaterialTheme.colorScheme.background,
                                    labelColor = MaterialTheme.colorScheme.onSurface
                                ),
                                modifier = Modifier.testTag("indicator_icons_pos_${pos.id}")
                            )
                        }
                    }
                }
            }
        }
    }

    val settingsIconLocationCard = @Composable { shape: androidx.compose.ui.graphics.Shape ->
        PinnableCardWrapper("settings_icon_location_card", CustomizeCategory.QS_TWEAKS) {
            SettingsCard(
                shape = shape,
                modifier = Modifier.testTag("settings_icon_location_card")
            ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(androidx.compose.foundation.shape.CircleShape)
                            .background(com.example.ui.theme.settingsOptionIconBackground(MaterialTheme.colorScheme.primaryContainer)),
                        contentAlignment = Alignment.Center
                    ) {
                        androidx.compose.material3.Icon(
                            imageVector = androidx.compose.material.icons.Icons.Default.Settings,
                            contentDescription = null,
                            tint = com.example.ui.theme.settingsOptionIconTint(MaterialTheme.colorScheme.onPrimaryContainer),
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    SettingsTitleDescription(
                        title = "Settings Icon Location",
                        description = "Choose where the system settings icon is placed.",
                        modifier = Modifier.weight(1f),
                        descriptionFontSize = 12.sp
                    )
                }

                if (isClassicStyle) {
                    val isHidden = settingsIconLocation == SettingsIconLocation.HIDDEN
                    val options = listOf("Shown", "Hidden")
                    val selectedOption = if (isHidden) "Hidden" else "Shown"
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        options.forEach { opt ->
                            ExpressiveSegmentedFilterChip(
                                item = opt,
                                items = options,
                                selectedItem = selectedOption,
                                onClick = {
                                    if (opt == "Shown") {
                                        PanelPreferences.setSettingsIconLocation(context, SettingsIconLocation.EXPANDED_QS)
                                    } else {
                                        PanelPreferences.setSettingsIconLocation(context, SettingsIconLocation.HIDDEN)
                                    }
                                },
                                label = { Text(opt, fontSize = 10.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                    containerColor = MaterialTheme.colorScheme.background,
                                    labelColor = MaterialTheme.colorScheme.onSurface
                                ),
                                modifier = Modifier.testTag("settings_pos_oreo_${opt.lowercase()}")
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val allSettingsLocs = SettingsIconLocation.entries
                        allSettingsLocs.forEach { loc ->
                            ExpressiveSegmentedFilterChip(
                                item = loc,
                                items = allSettingsLocs,
                                selectedItem = settingsIconLocation,
                                onClick = { PanelPreferences.setSettingsIconLocation(context, loc) },
                                label = { Text(loc.label, fontSize = 10.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                    containerColor = MaterialTheme.colorScheme.background,
                                    labelColor = MaterialTheme.colorScheme.onSurface
                                ),
                                modifier = Modifier.testTag("settings_pos_${loc.id}")
                            )
                        }
                    }
                }
            }
        }
    }
}

    val tileFontSizeCard = @Composable { shape: androidx.compose.ui.graphics.Shape ->
        PinnableCardWrapper("qs_tile_font_size_card", CustomizeCategory.QS_TWEAKS) {
            SettingsCard(
                shape = shape,
                modifier = Modifier.testTag("qs_tile_font_size_card")
            ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .then(
                                if (collapseExpandOptions) Modifier.pinnableClickable { fontSizesExpanded = !fontSizesExpanded } else Modifier
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(androidx.compose.foundation.shape.CircleShape)
                                .background(com.example.ui.theme.settingsOptionIconBackground(MaterialTheme.colorScheme.primaryContainer)),
                            contentAlignment = Alignment.Center
                        ) {
                            androidx.compose.material3.Icon(
                                imageVector = androidx.compose.material.icons.Icons.Default.TextFields,
                                contentDescription = null,
                                tint = com.example.ui.theme.settingsOptionIconTint(MaterialTheme.colorScheme.onPrimaryContainer),
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        SettingsTitleDescription(
                            title = "Tile Label & Subtitle Font Size",
                            description = "Adjust the typography scale for Quick Settings tile labels and subtitles.",
                            modifier = Modifier.weight(1f),
                            descriptionFontSize = 12.sp
                        )
                    }

                    if (collapseExpandOptions) {
                        val fontChevron by animateFloatAsState(
                            targetValue = if (fontSizesExpanded) 180f else 0f,
                            animationSpec = ExpressiveMotion.spatialFast(),
                            label = "font_sizes_chevron"
                        )
                        ExpressiveIconButton(
                            onClick = { fontSizesExpanded = !fontSizesExpanded },
                            modifier = Modifier.size(36.dp).testTag("toggle_expand_font_size")
                        ) {
                            Icon(
                                imageVector = Icons.Default.ExpandMore,
                                contentDescription = if (fontSizesExpanded) "Collapse" else "Expand",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.graphicsLayer { rotationZ = fontChevron }
                            )
                        }
                    }
                }

                AnimatedVisibility(
                    visible = !collapseExpandOptions || fontSizesExpanded,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // 1. Label Font Size Slider
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Label Font Size",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${String.format("%.1f", qsTileLabelFontSize)} sp",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            Slider(
                                value = qsTileLabelFontSize,
                                onValueChange = { PanelPreferences.setQsTileLabelFontSize(context, it) },
                                valueRange = 8f..18f,
                                steps = 19,
                                modifier = Modifier.fillMaxWidth().testTag("tile_label_font_size_slider"),
                                colors = SliderDefaults.colors(
                                    thumbColor = MaterialTheme.colorScheme.primary,
                                    activeTrackColor = MaterialTheme.colorScheme.primary,
                                    inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f)
                                )
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                        // 2. Subtitle Font Size Slider
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Subtitle Font Size",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${String.format("%.1f", qsTileSubtitleFontSize)} sp",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            Slider(
                                value = qsTileSubtitleFontSize,
                                onValueChange = { PanelPreferences.setQsTileSubtitleFontSize(context, it) },
                                valueRange = 6f..14f,
                                steps = 15,
                                modifier = Modifier.fillMaxWidth().testTag("tile_subtitle_font_size_slider"),
                                colors = SliderDefaults.colors(
                                    thumbColor = MaterialTheme.colorScheme.primary,
                                    activeTrackColor = MaterialTheme.colorScheme.primary,
                                    inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f)
                                )
                            )
                        }
                    }
                }

                if (!isUserHidden("disable_labels_in_expanded_card")) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SettingsTitleDescription(
                            title = "Disable Labels in Expanded QS",
                            description = "Hide text labels in expanded QS panel and scale tiles bigger automatically.",
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 12.dp),
                            titleFontSize = 13.sp,
                            titleFontWeight = FontWeight.SemiBold,
                            descriptionFontSize = 11.5.sp
                        )

                        Switch(
                            checked = disableLabelsInExpanded,
                            onCheckedChange = { PanelPreferences.setDisableLabelsInExpanded(context, it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                checkedTrackColor = MaterialTheme.colorScheme.primary,
                                uncheckedThumbColor = MaterialTheme.colorScheme.outline,
                                uncheckedTrackColor = MaterialTheme.colorScheme.surface
                            ),
                            modifier = Modifier.testTag("disable_labels_in_expanded_toggle")
                        )
                    }
                }
            }
        }
    }
}

    val hideQqsTilesCard = @Composable { shape: androidx.compose.ui.graphics.Shape ->
        PinnableCardWrapper("hide_qqs_tiles_card", CustomizeCategory.QS_TWEAKS) {
            SettingsCard(
                shape = shape,
                modifier = Modifier.testTag("hide_qqs_tiles_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(androidx.compose.foundation.shape.CircleShape)
                                .background(com.example.ui.theme.settingsOptionIconBackground(MaterialTheme.colorScheme.primaryContainer)),
                            contentAlignment = Alignment.Center
                        ) {
                            androidx.compose.material3.Icon(
                                imageVector = androidx.compose.material.icons.Icons.Default.VisibilityOff,
                                contentDescription = null,
                                tint = com.example.ui.theme.settingsOptionIconTint(MaterialTheme.colorScheme.onPrimaryContainer),
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        SettingsTitleDescription(
                            title = "Hide QQS Tiles",
                            description = "Completely hide the quick tiles row/grid in the collapsed Quick-Quick Settings panel.",
                            descriptionFontSize = 12.sp
                        )
                    }

                    Switch(
                        checked = hideQqsTiles,
                        onCheckedChange = { PanelPreferences.setHideQqsTiles(context, it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                            checkedTrackColor = MaterialTheme.colorScheme.primary,
                            uncheckedThumbColor = MaterialTheme.colorScheme.outline,
                            uncheckedTrackColor = MaterialTheme.colorScheme.surface
                        ),
                        modifier = Modifier.testTag("hide_qqs_tiles_toggle")
                    )
                }
            }
        }
    }

    val hideQqsEmptyNotifLabelsCard = @Composable { shape: androidx.compose.ui.graphics.Shape ->
        PinnableCardWrapper("hide_qqs_empty_notif_labels_card", CustomizeCategory.QS_TWEAKS) {
            SettingsCard(
                shape = shape,
                modifier = Modifier.testTag("hide_qqs_empty_notif_labels_card")
            ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(androidx.compose.foundation.shape.CircleShape)
                            .background(com.example.ui.theme.settingsOptionIconBackground(MaterialTheme.colorScheme.primaryContainer)),
                        contentAlignment = Alignment.Center
                    ) {
                        androidx.compose.material3.Icon(
                            imageVector = androidx.compose.material.icons.Icons.Default.NotificationsOff,
                            contentDescription = null,
                            tint = com.example.ui.theme.settingsOptionIconTint(MaterialTheme.colorScheme.onPrimaryContainer),
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    SettingsTitleDescription(
                        title = "Disable Empty Notification Labels",
                        description = "Hide the 'Notifications' header and 'No new notifications' label in QQS when there are no active notifications.",
                        descriptionFontSize = 12.sp
                    )
                }

                Switch(
                    checked = hideQqsEmptyNotifLabels,
                    onCheckedChange = { PanelPreferences.setHideQqsEmptyNotifLabels(context, it) },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                        checkedTrackColor = MaterialTheme.colorScheme.primary,
                        uncheckedThumbColor = MaterialTheme.colorScheme.outline,
                        uncheckedTrackColor = MaterialTheme.colorScheme.surface
                    ),
                    modifier = Modifier.testTag("hide_qqs_empty_notif_labels_toggle")
                )
            }
        }
    }
}

    val hideBrightnessPercentageCard = @Composable { shape: androidx.compose.ui.graphics.Shape ->
        PinnableCardWrapper("hide_brightness_percentage_card", CustomizeCategory.QS_TWEAKS) {
            SettingsCard(
                shape = shape,
                modifier = Modifier.testTag("hide_brightness_percentage_card")
            ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(androidx.compose.foundation.shape.CircleShape)
                            .background(com.example.ui.theme.settingsOptionIconBackground(MaterialTheme.colorScheme.primaryContainer)),
                        contentAlignment = Alignment.Center
                    ) {
                        androidx.compose.material3.Icon(
                            imageVector = androidx.compose.material.icons.Icons.Default.TextFields,
                            contentDescription = null,
                            tint = com.example.ui.theme.settingsOptionIconTint(MaterialTheme.colorScheme.onPrimaryContainer),
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    SettingsTitleDescription(
                        title = "Hide Brightness Percentage",
                        description = "Hide the percentage text indicator next to the brightness slider.",
                        descriptionFontSize = 12.sp
                    )
                }

                Switch(
                    checked = hideBrightnessPercentage,
                    onCheckedChange = { PanelPreferences.setHideBrightnessPercentage(context, it) },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                        checkedTrackColor = MaterialTheme.colorScheme.primary,
                        uncheckedThumbColor = MaterialTheme.colorScheme.outline,
                        uncheckedTrackColor = MaterialTheme.colorScheme.surface
                    ),
                    modifier = Modifier.testTag("hide_brightness_percentage_toggle")
                )
            }
        }
    }
}

    val hideBrightnessIconCard = @Composable { shape: androidx.compose.ui.graphics.Shape ->
        PinnableCardWrapper("hide_brightness_icon_card", CustomizeCategory.QS_TWEAKS) {
            SettingsCard(
                shape = shape,
                modifier = Modifier.testTag("hide_brightness_icon_card")
            ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(androidx.compose.foundation.shape.CircleShape)
                            .background(com.example.ui.theme.settingsOptionIconBackground(MaterialTheme.colorScheme.primaryContainer)),
                        contentAlignment = Alignment.Center
                    ) {
                        androidx.compose.material3.Icon(
                            imageVector = androidx.compose.material.icons.Icons.Default.BrightnessMedium,
                            contentDescription = null,
                            tint = com.example.ui.theme.settingsOptionIconTint(MaterialTheme.colorScheme.onPrimaryContainer),
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    SettingsTitleDescription(
                        title = "Hide Brightness Icon",
                        description = "Hide the brightness icon on the left side of the brightness slider.",
                        descriptionFontSize = 12.sp
                    )
                }

                Switch(
                    checked = hideBrightnessIcon,
                    onCheckedChange = { PanelPreferences.setHideBrightnessIcon(context, it) },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                        checkedTrackColor = MaterialTheme.colorScheme.primary,
                        uncheckedThumbColor = MaterialTheme.colorScheme.outline,
                        uncheckedTrackColor = MaterialTheme.colorScheme.surface
                    ),
                    modifier = Modifier.testTag("hide_brightness_icon_toggle")
                )
            }
        }
    }
}

    val showBrightnessPlusMinusCard = @Composable { shape: androidx.compose.ui.graphics.Shape ->
        PinnableCardWrapper("show_brightness_plus_minus_card", CustomizeCategory.QS_TWEAKS) {
            SettingsCard(
                shape = shape,
                modifier = Modifier.testTag("show_brightness_plus_minus_card")
            ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(androidx.compose.foundation.shape.CircleShape)
                            .background(com.example.ui.theme.settingsOptionIconBackground(MaterialTheme.colorScheme.primaryContainer)),
                        contentAlignment = Alignment.Center
                    ) {
                        androidx.compose.material3.Icon(
                            imageVector = androidx.compose.material.icons.Icons.Default.Tune,
                            contentDescription = null,
                            tint = com.example.ui.theme.settingsOptionIconTint(MaterialTheme.colorScheme.onPrimaryContainer),
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    SettingsTitleDescription(
                        title = "Show Brightness +/- Buttons",
                        description = "Add minus (-) and plus (+) buttons to the sides of the brightness slider for fine control.",
                        descriptionFontSize = 12.sp
                    )
                }

                Switch(
                    checked = showBrightnessPlusMinus,
                    onCheckedChange = { PanelPreferences.setShowBrightnessPlusMinus(context, it) },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                        checkedTrackColor = MaterialTheme.colorScheme.primary,
                        uncheckedThumbColor = MaterialTheme.colorScheme.outline,
                        uncheckedTrackColor = MaterialTheme.colorScheme.surface
                    ),
                    modifier = Modifier.testTag("show_brightness_plus_minus_toggle")
                )
            }
        }
    }
}

    val hideBrightnessSliderCard = @Composable { shape: androidx.compose.ui.graphics.Shape ->
        PinnableCardWrapper("hide_brightness_slider_card", CustomizeCategory.QS_TWEAKS, "Hide Brightness Slider") {
            SettingsCard(
                shape = shape,
                modifier = Modifier.testTag("hide_brightness_slider_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(com.example.ui.theme.settingsOptionIconBackground(MaterialTheme.colorScheme.primaryContainer)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.VisibilityOff,
                                contentDescription = null,
                                tint = com.example.ui.theme.settingsOptionIconTint(MaterialTheme.colorScheme.onPrimaryContainer),
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        SettingsTitleDescription(
                            title = "Hide Brightness Slider",
                            description = "Hide the brightness slider bar from Quick Settings and Quick-Quick Settings.",
                            descriptionFontSize = 12.sp
                        )
                    }

                    Switch(
                        checked = hideBrightnessSlider,
                        onCheckedChange = { PanelPreferences.setHideBrightnessSlider(context, it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                            checkedTrackColor = MaterialTheme.colorScheme.primary,
                            uncheckedThumbColor = MaterialTheme.colorScheme.outline,
                            uncheckedTrackColor = MaterialTheme.colorScheme.surface
                        ),
                        modifier = Modifier.testTag("hide_brightness_slider_toggle")
                    )
                }
            }
        }
    }

    val moveBrightnessBottomCard = @Composable { shape: androidx.compose.ui.graphics.Shape ->
        PinnableCardWrapper("move_brightness_bottom_card", CustomizeCategory.QS_TWEAKS, "Move Brightness to Bottom") {
            SettingsCard(
                shape = shape,
                modifier = Modifier.testTag("move_brightness_bottom_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(com.example.ui.theme.settingsOptionIconBackground(MaterialTheme.colorScheme.primaryContainer)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.VerticalAlignBottom,
                                contentDescription = null,
                                tint = com.example.ui.theme.settingsOptionIconTint(MaterialTheme.colorScheme.onPrimaryContainer),
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        SettingsTitleDescription(
                            title = "Move Brightness to Bottom",
                            description = "Move the brightness slider bar to the bottom of the QS panel (just above the footer).",
                            descriptionFontSize = 12.sp
                        )
                    }

                    Switch(
                        checked = brightnessAtBottom,
                        onCheckedChange = { PanelPreferences.setBrightnessAtBottom(context, it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                            checkedTrackColor = MaterialTheme.colorScheme.primary,
                            uncheckedThumbColor = MaterialTheme.colorScheme.outline,
                            uncheckedTrackColor = MaterialTheme.colorScheme.surface
                        ),
                        modifier = Modifier.testTag("brightness_at_bottom_toggle")
                    )
                }
            }
        }
    }

    val disableClearAllBgCard = @Composable { shape: androidx.compose.ui.graphics.Shape ->
        val disableClearAllLabel by PanelPreferences.disableClearAllLabel.collectAsState()
        val clearAllIconSize by PanelPreferences.clearAllIconSize.collectAsState()

        PinnableCardWrapper("disable_clear_all_bg_card", CustomizeCategory.QS_TWEAKS, "Disable Clear All Background") {
            SettingsCard(
                shape = shape,
                modifier = Modifier.testTag("disable_clear_all_bg_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(com.example.ui.theme.settingsOptionIconBackground(MaterialTheme.colorScheme.primaryContainer)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.NotificationsOff,
                                    contentDescription = null,
                                    tint = com.example.ui.theme.settingsOptionIconTint(MaterialTheme.colorScheme.onPrimaryContainer),
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            SettingsTitleDescription(
                                title = "Disable Clear All Background",
                                description = "Remove the background container tint from the notification clear all button.",
                                descriptionFontSize = 12.sp
                            )
                        }

                        Switch(
                            checked = disableClearAllBackground,
                            onCheckedChange = { PanelPreferences.setDisableClearAllBackground(context, it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                checkedTrackColor = MaterialTheme.colorScheme.primary,
                                uncheckedThumbColor = MaterialTheme.colorScheme.outline,
                                uncheckedTrackColor = MaterialTheme.colorScheme.surface
                            ),
                            modifier = Modifier.testTag("disable_clear_all_bg_toggle")
                        )
                    }

                    if (!isUserHidden("disable_clear_all_label_card")) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("disable_clear_all_label_card"),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SettingsTitleDescription(
                                    title = "Disable Clear All Label",
                                    description = "Hide the 'Clear All' text label, remove pill background, and keep only the clear icon.",
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 12.dp),
                                    titleFontSize = 13.sp,
                                    titleFontWeight = FontWeight.SemiBold,
                                    descriptionFontSize = 11.5.sp
                                )

                                Switch(
                                    checked = disableClearAllLabel,
                                    onCheckedChange = { PanelPreferences.setDisableClearAllLabel(context, it) },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                        checkedTrackColor = MaterialTheme.colorScheme.primary,
                                        uncheckedThumbColor = MaterialTheme.colorScheme.outline,
                                        uncheckedTrackColor = MaterialTheme.colorScheme.surface
                                    ),
                                    modifier = Modifier.testTag("disable_clear_all_label_toggle")
                                )
                            }

                            AnimatedVisibility(
                                visible = disableClearAllLabel,
                                enter = expandVertically() + fadeIn(),
                                exit = shrinkVertically() + fadeOut()
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Clear All Icon Size",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "${clearAllIconSize}dp",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Slider(
                                        value = clearAllIconSize.toFloat(),
                                        onValueChange = { PanelPreferences.setClearAllIconSize(context, kotlin.math.round(it).toInt()) },
                                        valueRange = 16f..48f,
                                        steps = 31,
                                        colors = SliderDefaults.colors(
                                            thumbColor = MaterialTheme.colorScheme.primary,
                                            activeTrackColor = MaterialTheme.colorScheme.primary
                                        ),
                                        modifier = Modifier.testTag("clear_all_icon_size_slider")
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // --- SIM CARD CARRIER CARDS ---

    // Show SIM Card Carrier Card
    val showCarrierCard = @Composable { shape: androidx.compose.ui.graphics.Shape ->
        PinnableCardWrapper("show_carrier_card", CustomizeCategory.QS_TWEAKS, "Show SIM Card Carrier") {
            SettingsCard(
                shape = shape,
                modifier = Modifier.testTag("show_carrier_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(com.example.ui.theme.settingsOptionIconBackground(MaterialTheme.colorScheme.primaryContainer)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.SimCard,
                                contentDescription = null,
                                tint = com.example.ui.theme.settingsOptionIconTint(MaterialTheme.colorScheme.onPrimaryContainer),
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        SettingsTitleDescription(
                            title = "Show SIM Card Carrier",
                            description = "Show the dynamic SIM card network operator name on the bottom left of the QQS container.",
                            modifier = Modifier.weight(1f),
                            descriptionFontSize = 12.sp
                        )
                    }

                    Switch(
                        checked = showCarrier,
                        onCheckedChange = { PanelPreferences.setShowCarrier(context, it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                            checkedTrackColor = MaterialTheme.colorScheme.primary,
                            uncheckedThumbColor = MaterialTheme.colorScheme.outline,
                            uncheckedTrackColor = MaterialTheme.colorScheme.surface
                        ),
                        modifier = Modifier.testTag("show_carrier_toggle")
                    )
                }
            }
        }
    }

    // Divider Between Carrier & QQS Tiles Card
    val carrierDividerCard = @Composable { shape: androidx.compose.ui.graphics.Shape ->
        PinnableCardWrapper("carrier_divider_card", CustomizeCategory.QS_TWEAKS, "Carrier Divider") {
            SettingsCard(
                shape = shape,
                modifier = Modifier.testTag("carrier_divider_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(com.example.ui.theme.settingsOptionIconBackground(MaterialTheme.colorScheme.primaryContainer)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.HorizontalRule,
                                    contentDescription = null,
                                    tint = com.example.ui.theme.settingsOptionIconTint(MaterialTheme.colorScheme.onPrimaryContainer),
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            SettingsTitleDescription(
                                title = "Divider Between Carrier & QQS Tiles",
                                description = "Show a divider separating the SIM card carrier name and QQS tiles",
                                modifier = Modifier.weight(1f),
                                descriptionFontSize = 12.sp
                            )
                        }

                        Switch(
                            checked = showCarrierDivider,
                            onCheckedChange = { PanelPreferences.setShowCarrierDivider(context, it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                checkedTrackColor = MaterialTheme.colorScheme.primary,
                                uncheckedThumbColor = MaterialTheme.colorScheme.outline,
                                uncheckedTrackColor = MaterialTheme.colorScheme.surface
                            ),
                            modifier = Modifier.testTag("show_carrier_divider_toggle")
                        )
                    }

                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SettingsTitleDescription(
                            title = "Replace Carrier Divider with Line",
                            description = "Keep carrier and tiles inside one card with a crisp divider line instead of splitting cards",
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 12.dp),
                            titleFontSize = 13.sp,
                            titleFontWeight = FontWeight.SemiBold,
                            descriptionFontSize = 11.5.sp
                        )

                        Switch(
                            checked = carrierDividerAsLine,
                            onCheckedChange = { PanelPreferences.setCarrierDividerAsLine(context, it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                checkedTrackColor = MaterialTheme.colorScheme.primary,
                                uncheckedThumbColor = MaterialTheme.colorScheme.outline,
                                uncheckedTrackColor = MaterialTheme.colorScheme.surface
                            ),
                            modifier = Modifier.testTag("carrier_divider_as_line_toggle")
                        )
                    }
                }
            }
        }
    }

    // Hide Carrier in Expanded QS Card
    val hideCarrierInExpandedCard = @Composable { shape: androidx.compose.ui.graphics.Shape ->
        PinnableCardWrapper("hide_carrier_in_expanded_card", CustomizeCategory.QS_TWEAKS, "Hide Carrier in Expanded QS") {
            SettingsCard(
                shape = shape,
                modifier = Modifier.testTag("hide_carrier_in_expanded_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(com.example.ui.theme.settingsOptionIconBackground(MaterialTheme.colorScheme.primaryContainer)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.VisibilityOff,
                                contentDescription = null,
                                tint = com.example.ui.theme.settingsOptionIconTint(MaterialTheme.colorScheme.onPrimaryContainer),
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        SettingsTitleDescription(
                            title = "Hide Carrier in Expanded QS",
                            description = "Hide the SIM card carrier label when Quick Settings is fully expanded",
                            modifier = Modifier.weight(1f),
                            descriptionFontSize = 12.sp
                        )
                    }

                    Switch(
                        checked = hideCarrierInExpanded,
                        onCheckedChange = { PanelPreferences.setHideCarrierInExpanded(context, it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                            checkedTrackColor = MaterialTheme.colorScheme.primary,
                            uncheckedThumbColor = MaterialTheme.colorScheme.outline,
                            uncheckedTrackColor = MaterialTheme.colorScheme.surface
                        ),
                        modifier = Modifier.testTag("hide_carrier_in_expanded_toggle")
                    )
                }
            }
        }
    }

    val enablePanelShadowsCard = @Composable { shape: androidx.compose.ui.graphics.Shape ->
        var panelShadowsExpanded by rememberSaveable { mutableStateOf(false) }
        PinnableCardWrapper("enable_panel_shadows_card", CustomizeCategory.QS_TWEAKS) {
            SettingsCard(
                shape = shape,
                modifier = Modifier.testTag("enable_panel_shadows_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .then(
                                    if (collapseExpandOptions) Modifier.pinnableClickable { panelShadowsExpanded = !panelShadowsExpanded } else Modifier
                                )
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(com.example.ui.theme.settingsOptionIconBackground(MaterialTheme.colorScheme.primaryContainer)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Tune,
                                    contentDescription = null,
                                    tint = com.example.ui.theme.settingsOptionIconTint(MaterialTheme.colorScheme.onPrimaryContainer),
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            SettingsTitleDescription(
                                title = "Panel & Notification Shadows",
                                description = "Enable depth shadows under QS panel cards, notification items, and the Clear All button.",
                                descriptionFontSize = 12.sp
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (enablePanelShadows && (panelShadowElevation != 8f || panelShadowOffsetY != 0f || Math.abs(panelShadowAlpha - 0.35f) > 0.01f)) {
                                ExpressiveIconButton(
                                    onClick = { PanelPreferences.resetPanelShadowParams(context) },
                                    modifier = Modifier
                                        .size(36.dp)
                                        .testTag("panel_shadow_reset_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.RestartAlt,
                                        contentDescription = "Reset Shadow Parameters",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            if (collapseExpandOptions) {
                                val shadowsChevron by animateFloatAsState(
                                    targetValue = if (panelShadowsExpanded) 180f else 0f,
                                    animationSpec = ExpressiveMotion.spatialFast(),
                                    label = "panel_shadows_chevron"
                                )
                                ExpressiveIconButton(
                                    onClick = { panelShadowsExpanded = !panelShadowsExpanded },
                                    modifier = Modifier
                                        .size(36.dp)
                                        .testTag("toggle_expand_panel_shadows")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ExpandMore,
                                        contentDescription = if (panelShadowsExpanded) "Collapse" else "Expand",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.graphicsLayer { rotationZ = shadowsChevron }
                                    )
                                }
                            }

                            Switch(
                                checked = enablePanelShadows,
                                onCheckedChange = { PanelPreferences.setEnablePanelShadows(context, it) },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                    checkedTrackColor = MaterialTheme.colorScheme.primary,
                                    uncheckedThumbColor = MaterialTheme.colorScheme.outline,
                                    uncheckedTrackColor = MaterialTheme.colorScheme.surface
                                ),
                                modifier = Modifier.testTag("enable_panel_shadows_toggle")
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = enablePanelShadows && (!collapseExpandOptions || panelShadowsExpanded),
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                            // 1. Shadow Elevation / Size Slider
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    SettingsTitleDescription(
                                        title = "Shadow Size / Elevation",
                                        description = if (panelShadowElevation.toInt() == 8) "Default (8 dp)"
                                                      else if (panelShadowElevation < 8) "Subtle Shadow"
                                                      else "Deep Shadow",
                                        titleFontSize = 13.sp,
                                        titleFontWeight = FontWeight.SemiBold,
                                        descriptionFontSize = 11.sp
                                    )
                                    Text(
                                        text = "${panelShadowElevation.toInt()} dp",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }

                                Slider(
                                    value = panelShadowElevation,
                                    onValueChange = { PanelPreferences.setPanelShadowElevation(context, Math.round(it).toFloat()) },
                                    valueRange = 2f..32f,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("panel_shadow_elevation_slider"),
                                    colors = SliderDefaults.colors(
                                        thumbColor = MaterialTheme.colorScheme.primary,
                                        activeTrackColor = MaterialTheme.colorScheme.primary,
                                        inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f)
                                    )
                                )
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                            // 2. Vertical Offset Slider
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    SettingsTitleDescription(
                                        title = "Shadow Vertical Offset",
                                        description = if (panelShadowOffsetY.toInt() == 0) "Default (Centered / 0 dp)"
                                                      else if (panelShadowOffsetY < 0) "Moved Upwards"
                                                      else "Moved Downwards",
                                        titleFontSize = 13.sp,
                                        titleFontWeight = FontWeight.SemiBold,
                                        descriptionFontSize = 11.sp
                                    )
                                    Text(
                                        text = "${if (panelShadowOffsetY.toInt() > 0) "+" else ""}${panelShadowOffsetY.toInt()} dp",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }

                                Slider(
                                    value = panelShadowOffsetY,
                                    onValueChange = { PanelPreferences.setPanelShadowOffsetY(context, Math.round(it).toFloat()) },
                                    valueRange = -20f..20f,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("panel_shadow_offset_y_slider"),
                                    colors = SliderDefaults.colors(
                                        thumbColor = MaterialTheme.colorScheme.primary,
                                        activeTrackColor = MaterialTheme.colorScheme.primary,
                                        inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f)
                                    )
                                )
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                            // 3. Shadow Transparency / Opacity Slider
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    SettingsTitleDescription(
                                        title = "Shadow Transparency",
                                        description = if (Math.abs(panelShadowAlpha - 0.35f) < 0.03f) "Default (35% Opacity)"
                                                      else if (panelShadowAlpha < 0.35f) "More Transparent"
                                                      else "More Opaque",
                                        titleFontSize = 13.sp,
                                        titleFontWeight = FontWeight.SemiBold,
                                        descriptionFontSize = 11.sp
                                    )
                                    Text(
                                        text = "${Math.round(panelShadowAlpha * 100)}%",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }

                                Slider(
                                    value = panelShadowAlpha,
                                    onValueChange = { PanelPreferences.setPanelShadowAlpha(context, it) },
                                    valueRange = 0.05f..0.90f,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("panel_shadow_transparency_slider"),
                                    colors = SliderDefaults.colors(
                                        thumbColor = MaterialTheme.colorScheme.primary,
                                        activeTrackColor = MaterialTheme.colorScheme.primary,
                                        inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f)
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    val clearAllFabOffsetsCard = @Composable { shape: androidx.compose.ui.graphics.Shape ->
        var clearAllFabOffsetsExpanded by rememberSaveable { mutableStateOf(false) }
        PinnableCardWrapper("clear_all_fab_offset_card", CustomizeCategory.QS_TWEAKS, "Clear All FAB Button & Size") {
            SettingsCard(
                shape = shape,
                modifier = Modifier.testTag("clear_all_fab_offset_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Header Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .then(
                                    if (collapseExpandOptions) Modifier.pinnableClickable { clearAllFabOffsetsExpanded = !clearAllFabOffsetsExpanded } else Modifier
                                )
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(com.example.ui.theme.settingsOptionIconBackground(MaterialTheme.colorScheme.primaryContainer)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Tune,
                                    contentDescription = null,
                                    tint = com.example.ui.theme.settingsOptionIconTint(MaterialTheme.colorScheme.onPrimaryContainer),
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            SettingsTitleDescription(
                                title = "Clear All FAB Button & Size",
                                description = "Adjust the horizontal position, vertical position, and size of the floating Clear All button.",
                                descriptionFontSize = 12.sp
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (clearAllFabOffsetX != 0f || clearAllFabOffsetY != 0f || clearAllFabSize != 64) {
                                ExpressiveIconButton(
                                    onClick = { PanelPreferences.resetClearAllFabOffsets(context) },
                                    modifier = Modifier
                                        .size(36.dp)
                                        .testTag("clear_all_fab_reset_offsets_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.RestartAlt,
                                        contentDescription = "Reset FAB Offsets and Size",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            if (collapseExpandOptions) {
                                val fabOffsetChevron by animateFloatAsState(
                                    targetValue = if (clearAllFabOffsetsExpanded) 180f else 0f,
                                    animationSpec = ExpressiveMotion.spatialFast(),
                                    label = "clear_fab_offset_chevron"
                                )
                                ExpressiveIconButton(
                                    onClick = { clearAllFabOffsetsExpanded = !clearAllFabOffsetsExpanded },
                                    modifier = Modifier
                                        .size(36.dp)
                                        .testTag("toggle_expand_clear_all_fab_offsets")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ExpandMore,
                                        contentDescription = if (clearAllFabOffsetsExpanded) "Collapse" else "Expand",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.graphicsLayer { rotationZ = fabOffsetChevron }
                                    )
                                }
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = !collapseExpandOptions || clearAllFabOffsetsExpanded,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            // 0. Anchor Alignment Preset
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "Anchor Alignment Preset",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val allPositions = ClearAllFabPosition.entries
                                    allPositions.forEach { pos ->
                                        ExpressiveSegmentedFilterChip(
                                            item = pos,
                                            items = allPositions,
                                            selectedItem = clearAllFabPosition,
                                            onClick = { PanelPreferences.setClearAllFabPosition(context, pos) },
                                            label = { Text(pos.label, fontSize = 11.sp) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                                containerColor = MaterialTheme.colorScheme.background,
                                                labelColor = MaterialTheme.colorScheme.onSurface
                                            ),
                                            modifier = Modifier.testTag("clear_all_fab_pos_${pos.id}")
                                        )
                                    }
                                }
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                            // 1. Horizontal Offset Slider
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    SettingsTitleDescription(
                                        title = "Horizontal Offset",
                                        description = if (clearAllFabOffsetX.toInt() == 0) "Default (Centered / Anchored)"
                                                      else if (clearAllFabOffsetX < 0) "Shifted Left"
                                                      else "Shifted Right",
                                        titleFontSize = 13.sp,
                                        titleFontWeight = FontWeight.SemiBold,
                                        descriptionFontSize = 11.sp
                                    )
                                    Text(
                                        text = "${if (clearAllFabOffsetX.toInt() > 0) "+" else ""}${clearAllFabOffsetX.toInt()} dp",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }

                                Slider(
                                    value = clearAllFabOffsetX,
                                    onValueChange = { PanelPreferences.setClearAllFabOffsetX(context, Math.round(it).toFloat()) },
                                    valueRange = -180f..180f,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("clear_all_fab_offset_x_slider"),
                                    colors = SliderDefaults.colors(
                                        thumbColor = MaterialTheme.colorScheme.primary,
                                        activeTrackColor = MaterialTheme.colorScheme.primary,
                                        inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f)
                                    )
                                )
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                            // 2. Vertical Offset Slider
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    SettingsTitleDescription(
                                        title = "Vertical Offset",
                                        description = if (clearAllFabOffsetY.toInt() == 0) "Default (Bottom Floating)"
                                                      else if (clearAllFabOffsetY < 0) "Lowered towards Edge"
                                                      else "Raised Upwards",
                                        titleFontSize = 13.sp,
                                        titleFontWeight = FontWeight.SemiBold,
                                        descriptionFontSize = 11.sp
                                    )
                                    Text(
                                        text = "${if (clearAllFabOffsetY.toInt() > 0) "+" else ""}${clearAllFabOffsetY.toInt()} dp",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }

                                Slider(
                                    value = clearAllFabOffsetY,
                                    onValueChange = { PanelPreferences.setClearAllFabOffsetY(context, Math.round(it).toFloat()) },
                                    valueRange = -40f..180f,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("clear_all_fab_offset_y_slider"),
                                    colors = SliderDefaults.colors(
                                        thumbColor = MaterialTheme.colorScheme.primary,
                                        activeTrackColor = MaterialTheme.colorScheme.primary,
                                        inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f)
                                    )
                                )
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                            // 3. FAB Button Size Slider
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    SettingsTitleDescription(
                                        title = "FAB Button Size",
                                        description = if (clearAllFabSize == 64) "Default Size (64 dp)"
                                                      else if (clearAllFabSize < 64) "Compact"
                                                      else "Large",
                                        titleFontSize = 13.sp,
                                        titleFontWeight = FontWeight.SemiBold,
                                        descriptionFontSize = 11.sp
                                    )
                                    Text(
                                        text = "$clearAllFabSize dp",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }

                                Slider(
                                    value = clearAllFabSize.toFloat(),
                                    onValueChange = { PanelPreferences.setClearAllFabSize(context, Math.round(it)) },
                                    valueRange = 40f..96f,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("clear_all_fab_size_slider"),
                                    colors = SliderDefaults.colors(
                                        thumbColor = MaterialTheme.colorScheme.primary,
                                        activeTrackColor = MaterialTheme.colorScheme.primary,
                                        inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f)
                                    )
                                )
                            }

                            if (!useClearAllFab) {
                                Text(
                                    text = "Note: Enable \"Clear All FAB Button\" under Customize → QS Design to display the floating button.",
                                    fontSize = 11.sp,
                                    lineHeight = SettingsTypographyDefaults.compactLineHeight(11.sp),
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                                    style = SettingsTypographyDefaults.CompactTextStyle
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    val qqsCarrierExpandSizeCard = @Composable { shape: androidx.compose.ui.graphics.Shape ->
        PinnableCardWrapper("qqs_carrier_expand_size_card", CustomizeCategory.QS_TWEAKS, "QQS Carrier & Expand Button Size") {
            SettingsCard(
                shape = shape,
                modifier = Modifier.testTag("qqs_carrier_expand_size_card")
            ) {
                val carrierSizeScale by PanelPreferences.qqsCarrierSizeScale.collectAsState()
                val carrierSizePercent = kotlin.math.round(carrierSizeScale * 100f).toInt()
                val expandButtonSizeScale by PanelPreferences.qqsExpandButtonSizeScale.collectAsState()
                val expandButtonSizePercent = kotlin.math.round(expandButtonSizeScale * 100f).toInt()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .then(
                                    if (collapseExpandOptions) Modifier.pinnableClickable { qqsCarrierExpandSizeExpanded = !qqsCarrierExpandSizeExpanded } else Modifier
                                )
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(com.example.ui.theme.settingsOptionIconBackground(MaterialTheme.colorScheme.primaryContainer)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Tune,
                                    contentDescription = null,
                                    tint = com.example.ui.theme.settingsOptionIconTint(MaterialTheme.colorScheme.onPrimaryContainer),
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            SettingsTitleDescription(
                                title = "QQS Carrier & Expand Button Size",
                                description = "Adjust the scale of the QQS SIM carrier label and the QQS expand/collapse button.",
                                modifier = Modifier.weight(1f),
                                descriptionFontSize = 12.sp
                            )
                        }

                        if (collapseExpandOptions) {
                            val qqsCarrierChevron by animateFloatAsState(
                                targetValue = if (qqsCarrierExpandSizeExpanded) 180f else 0f,
                                animationSpec = ExpressiveMotion.spatialFast(),
                                label = "qqs_carrier_expand_size_chevron"
                            )
                            ExpressiveIconButton(
                                onClick = { qqsCarrierExpandSizeExpanded = !qqsCarrierExpandSizeExpanded },
                                modifier = Modifier.size(36.dp).testTag("toggle_expand_qqs_carrier_size")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ExpandMore,
                                    contentDescription = if (qqsCarrierExpandSizeExpanded) "Collapse" else "Expand",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.graphicsLayer { rotationZ = qqsCarrierChevron }
                                )
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = !collapseExpandOptions || qqsCarrierExpandSizeExpanded,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "QQS Carrier Label Size",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (carrierSizePercent != 100) {
                                    ExpressiveTextButton(
                                        onClick = { PanelPreferences.setQqsCarrierSizeScale(context, 1.0f) },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                        modifier = Modifier.heightIn(min = 28.dp)
                                    ) {
                                        Text(
                                            text = "Reset",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                                Text(
                                    text = "$carrierSizePercent%",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Slider(
                            value = carrierSizeScale,
                            onValueChange = { PanelPreferences.setQqsCarrierSizeScale(context, it) },
                            valueRange = 0.65f..1.50f,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("qqs_carrier_size_slider"),
                            colors = SliderDefaults.colors(
                                thumbColor = MaterialTheme.colorScheme.primary,
                                activeTrackColor = MaterialTheme.colorScheme.primary,
                                inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f)
                            )
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "QQS Expand Button Size",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (expandButtonSizePercent != 100) {
                                    ExpressiveTextButton(
                                        onClick = { PanelPreferences.setQqsExpandButtonSizeScale(context, 1.0f) },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                        modifier = Modifier.heightIn(min = 28.dp)
                                    ) {
                                        Text(
                                            text = "Reset",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                                Text(
                                    text = "$expandButtonSizePercent%",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Slider(
                            value = expandButtonSizeScale,
                            onValueChange = { PanelPreferences.setQqsExpandButtonSizeScale(context, it) },
                            valueRange = 0.65f..1.50f,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("qqs_expand_button_size_slider"),
                            colors = SliderDefaults.colors(
                                thumbColor = MaterialTheme.colorScheme.primary,
                                activeTrackColor = MaterialTheme.colorScheme.primary,
                                inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f)
                            )
                        )
                    }
                        }
                    }
                }
            }
        }
    }

    val pinnedCardsMap = mapOf<String, @Composable (androidx.compose.ui.graphics.Shape) -> Unit>(
        "qs_drag_handle_length_card" to dragHandleLengthCard,
        "move_collapse_to_qqs_footer_card" to moveCollapseToQqsFooterCard,
        "disable_clear_all_bg_card" to disableClearAllBgCard,
        "clear_all_fab_offset_card" to clearAllFabOffsetsCard,
        "qqs_carrier_expand_size_card" to qqsCarrierExpandSizeCard,
        "show_carrier_card" to showCarrierCard,
        "carrier_divider_card" to carrierDividerCard,
        "hide_qqs_tiles_card" to hideQqsTilesCard,
        "hide_qqs_empty_notif_labels_card" to hideQqsEmptyNotifLabelsCard,
        "enable_qqs_horizontal_scroll_card" to enableQqsHorizontalScrollCard,
        "experimental_advanced_edit_mode_card" to experimentalAdvancedEditModeCard,
        "hide_carrier_in_expanded_card" to hideCarrierInExpandedCard,
        "qs_grid_density_card" to gridDensityCard,
        "qs_tile_font_size_card" to tileFontSizeCard,
        "date_position_card" to datePositionCard,
        "battery_percentage_location_card" to batteryPercentageLocationCard,
        "indicator_icons_position_card" to indicatorIconsPositionCard,
        "settings_icon_location_card" to settingsIconLocationCard,
        "edit_pencil_location_card" to editPencilLocationCard,
        "enable_panel_shadows_card" to enablePanelShadowsCard,
        "hide_brightness_slider_card" to hideBrightnessSliderCard,
        "move_brightness_bottom_card" to moveBrightnessBottomCard,
        "hide_brightness_percentage_card" to hideBrightnessPercentageCard,
        "hide_brightness_icon_card" to hideBrightnessIconCard,
        "show_brightness_plus_minus_card" to showBrightnessPlusMinusCard
    )

    val hiddenInOreoTweakIds = buildSet {
        if (isClassicStyle) {
            add("qs_drag_handle_length_card")
        }
        if (isAndroidOreoStyle) {
            add("show_carrier_card")
            add("carrier_divider_card")
            add("hide_carrier_in_expanded_card")
        }
        if (isAndroidKitKatStyle || isAndroidMarshmallowStyle) {
            add("qs_grid_density_card")
            add("enable_qqs_horizontal_scroll_card")
            add("experimental_advanced_edit_mode_card")
            add("move_collapse_to_qqs_footer_card")
        }
        if (isAndroidKitKatStyle) {
            add("battery_percentage_location_card")
            add("indicator_icons_position_card")
            add("settings_icon_location_card")
            add("edit_pencil_location_card")
            add("enable_panel_shadows_card")
            add("disable_clear_all_bg_card")
            add("clear_all_fab_offset_card")
            add("carrier_divider_card")
            add("hide_carrier_in_expanded_card")
            add("qqs_carrier_expand_size_card")
        }
    }

    val subPageForCardId: (String) -> QsTweaksSubPage? = { id ->
        when (id) {
            "qs_drag_handle_length_card",
            "move_collapse_to_qqs_footer_card",
            "disable_clear_all_bg_card",
            "clear_all_fab_offset_card",
            "show_carrier_card",
            "carrier_divider_card",
            "qqs_carrier_expand_size_card",
            "hide_qqs_tiles_card",
            "hide_qqs_empty_notif_labels_card" -> QsTweaksSubPage.QQS

            "enable_qqs_horizontal_scroll_card",
            "experimental_advanced_edit_mode_card",
            "hide_carrier_in_expanded_card",
            "qs_grid_density_card" -> QsTweaksSubPage.QS

            "qs_tile_font_size_card",
            "date_position_card",
            "battery_percentage_location_card",
            "indicator_icons_position_card",
            "settings_icon_location_card",
            "edit_pencil_location_card",
            "enable_panel_shadows_card",
            "hide_brightness_slider_card",
            "move_brightness_bottom_card",
            "hide_brightness_percentage_card",
            "hide_brightness_icon_card",
            "show_brightness_plus_minus_card" -> QsTweaksSubPage.OVERALL

            else -> null
        }
    }

    val isVisibleUnpinned: (String) -> Boolean = { cardId ->
        !hiddenInOreoTweakIds.contains(cardId) && !isUserHidden(cardId) && !pinnedIds.contains(cardId)
    }

    val unpinnedQqs = buildList {
        if (isVisibleUnpinned("qs_drag_handle_length_card")) add(dragHandleLengthCard)
        if (isVisibleUnpinned("move_collapse_to_qqs_footer_card")) add(moveCollapseToQqsFooterCard)
        if (isVisibleUnpinned("disable_clear_all_bg_card")) add(disableClearAllBgCard)
        if (isVisibleUnpinned("clear_all_fab_offset_card")) add(clearAllFabOffsetsCard)
        if (isVisibleUnpinned("show_carrier_card")) add(showCarrierCard)
        if (isVisibleUnpinned("carrier_divider_card")) add(carrierDividerCard)
        if (isVisibleUnpinned("qqs_carrier_expand_size_card")) add(qqsCarrierExpandSizeCard)
        if (isVisibleUnpinned("hide_qqs_tiles_card")) add(hideQqsTilesCard)
        if (isVisibleUnpinned("hide_qqs_empty_notif_labels_card")) add(hideQqsEmptyNotifLabelsCard)
    }

    val unpinnedQs = buildList {
        if (isVisibleUnpinned("enable_qqs_horizontal_scroll_card")) add(enableQqsHorizontalScrollCard)
        if (isVisibleUnpinned("hide_carrier_in_expanded_card")) add(hideCarrierInExpandedCard)
        if (isVisibleUnpinned("qs_grid_density_card")) add(gridDensityCard)
        if (isVisibleUnpinned("experimental_advanced_edit_mode_card")) add(experimentalAdvancedEditModeCard)
    }

    val unpinnedOverall = buildList {
        if (isVisibleUnpinned("qs_tile_font_size_card")) add(tileFontSizeCard)
        if (isVisibleUnpinned("date_position_card")) add(datePositionCard)
        if (isVisibleUnpinned("battery_percentage_location_card")) add(batteryPercentageLocationCard)
        if (isVisibleUnpinned("indicator_icons_position_card")) add(indicatorIconsPositionCard)
        if (isVisibleUnpinned("settings_icon_location_card")) add(settingsIconLocationCard)
        if (isVisibleUnpinned("edit_pencil_location_card")) add(editPencilLocationCard)
        if (isVisibleUnpinned("enable_panel_shadows_card")) add(enablePanelShadowsCard)
        if (isVisibleUnpinned("hide_brightness_slider_card")) add(hideBrightnessSliderCard)
        if (isVisibleUnpinned("move_brightness_bottom_card")) add(moveBrightnessBottomCard)
        if (isVisibleUnpinned("hide_brightness_percentage_card")) add(hideBrightnessPercentageCard)
        if (isVisibleUnpinned("hide_brightness_icon_card")) add(hideBrightnessIconCard)
        if (isVisibleUnpinned("show_brightness_plus_minus_card")) add(showBrightnessPlusMinusCard)
    }

    val pinnedCards = pinnedIds
        .filter { !hiddenInOreoTweakIds.contains(it) && !isUserHidden(it) && (subPage == null || subPageForCardId(it) == subPage) }
        .distinct()
        .mapNotNull { pinnedCardsMap[it] }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(com.example.ui.theme.settingsCardSpacing())
    ) {
        if (pinnedCards.isNotEmpty()) {
            ListSubheader(
                text = "Pinned",
                icon = Icons.Default.PushPin
            )
            pinnedCards.forEachIndexed { index, card ->
                card(CustomizeCardShapes.getShapeForIndex(index, pinnedCards.size))
            }
        }

        if (subPage != null) {
            val activeUnpinned = when (subPage) {
                QsTweaksSubPage.QQS -> unpinnedQqs
                QsTweaksSubPage.QS -> unpinnedQs
                QsTweaksSubPage.OVERALL -> unpinnedOverall
            }

            if (activeUnpinned.isNotEmpty()) {
                activeUnpinned.forEachIndexed { index, card ->
                    card(CustomizeCardShapes.getShapeForIndex(index, activeUnpinned.size))
                }
            } else if (pinnedCards.isEmpty()) {
                AllSectionFeaturesHiddenCard(sectionTitle = subPage.title)
            }
        } else {
            if (unpinnedQqs.isNotEmpty()) {
                CollapsibleSubheaderSection(
                    title = QsTweaksSubPage.QQS.title,
                    icon = QsTweaksSubPage.QQS.icon
                ) {
                    unpinnedQqs.forEachIndexed { index, card ->
                        card(CustomizeCardShapes.getShapeForIndex(index, unpinnedQqs.size))
                    }
                }
            }

            if (unpinnedQs.isNotEmpty()) {
                CollapsibleSubheaderSection(
                    title = QsTweaksSubPage.QS.title,
                    icon = QsTweaksSubPage.QS.icon
                ) {
                    unpinnedQs.forEachIndexed { index, card ->
                        card(CustomizeCardShapes.getShapeForIndex(index, unpinnedQs.size))
                    }
                }
            }

            if (unpinnedOverall.isNotEmpty()) {
                CollapsibleSubheaderSection(
                    title = QsTweaksSubPage.OVERALL.title,
                    icon = QsTweaksSubPage.OVERALL.icon
                ) {
                    unpinnedOverall.forEachIndexed { index, card ->
                        card(CustomizeCardShapes.getShapeForIndex(index, unpinnedOverall.size))
                    }
                }
            }

            if (pinnedCards.isEmpty() &&
                unpinnedQqs.isEmpty() &&
                unpinnedQs.isEmpty() &&
                unpinnedOverall.isEmpty()
            ) {
                AllSectionFeaturesHiddenCard(sectionTitle = "Quick Settings Tweaks")
            }
        }
    }
}
