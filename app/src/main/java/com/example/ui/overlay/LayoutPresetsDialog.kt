package com.example.ui.overlay

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.example.data.PanelPreferences
import com.example.model.AppliedLayoutPresetResult
import com.example.model.QsTileModel
import com.example.model.SavedLayoutPreset
import com.example.model.TileGridPosition
import com.example.model.TileGridSpan
import com.example.ui.theme.ExpressiveTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LayoutPresetsDialog(
    currentActiveTiles: List<QsTileModel>,
    currentInactiveTiles: List<QsTileModel>,
    currentTileSpans: Map<String, TileGridSpan>,
    currentTilePositions: Map<String, TileGridPosition>,
    currentQqsActiveTiles: List<QsTileModel>? = null,
    currentQqsTileSpans: Map<String, TileGridSpan>? = null,
    currentQqsTilePositions: Map<String, TileGridPosition>? = null,
    onPresetApplied: (AppliedLayoutPresetResult) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scheme = MaterialTheme.colorScheme
    val savedPresets by PanelPreferences.savedLayoutPresets.collectAsState()

    var presetNameInput by remember { mutableStateOf("") }
    var renamingPresetId by remember { mutableStateOf<String?>(null) }
    var renameTextInput by remember { mutableStateOf("") }
    var statusBannerText by remember { mutableStateOf<String?>(null) }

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
                    .padding(horizontal = 16.dp, vertical = 20.dp)
                    .fillMaxWidth()
                    .widthIn(max = 412.dp)
                    .pointerInput(Unit) { detectTapGestures {} }
                    .testTag("layout_presets_dialog")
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
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(scheme.primary.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Bookmarks,
                                    contentDescription = "Layout presets",
                                    tint = scheme.primary,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "LAYOUT PRESETS",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp,
                                    color = scheme.primary
                                )
                                Text(
                                    text = "Save & Restore Full Setup",
                                    fontSize = 16.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = scheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("layout_presets_close_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close layout presets",
                                tint = scheme.onSurfaceVariant
                            )
                        }
                    }

                    // Scrollable Body
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Create / Save New Preset Card
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(ExpressiveTheme.colors.nestedElementSurface)
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "SAVE CURRENT LAYOUT",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.7.sp,
                                color = scheme.primary
                            )
                            OutlinedTextField(
                                value = presetNameInput,
                                onValueChange = { presetNameInput = it },
                                label = { Text("Preset name", fontSize = 12.sp) },
                                placeholder = {
                                    Text(
                                        text = "Preset ${savedPresets.size + 1}",
                                        fontSize = 13.sp
                                    )
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("layout_presets_name_input")
                            )
                            Text(
                                text = "Includes Global settings, QS & QQS layouts, icon/widget/complication styling, QQS rows, tile size, and icons/row.",
                                fontSize = 11.sp,
                                lineHeight = 15.sp,
                                color = scheme.onSurfaceVariant
                            )
                            Button(
                                onClick = {
                                    val saved = PanelPreferences.saveCustomLayoutPreset(
                                        context = context,
                                        name = presetNameInput,
                                        activeTiles = currentActiveTiles,
                                        tileSpansOverride = currentTileSpans,
                                        tilePositionsOverride = currentTilePositions,
                                        qqsActiveTiles = currentQqsActiveTiles,
                                        qqsTileSpansOverride = currentQqsTileSpans,
                                        qqsTilePositionsOverride = currentQqsTilePositions
                                    )
                                    presetNameInput = ""
                                    statusBannerText = "Saved preset \"${saved.name}\""
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                },
                                shape = RoundedCornerShape(percent = 50),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ExpressiveTheme.colors.buttonPrimary
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("layout_presets_save_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.BookmarkAdd,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Save Current Layout",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        statusBannerText?.let { msg ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = scheme.primary.copy(alpha = 0.12f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("layout_presets_status_banner")
                            ) {
                                Text(
                                    text = msg,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = scheme.primary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                                )
                            }
                        }

                        // Saved Presets List
                        Text(
                            text = "SAVED PRESETS (${savedPresets.size})",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.7.sp,
                            color = scheme.primary,
                            modifier = Modifier.padding(horizontal = 2.dp)
                        )

                        if (savedPresets.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(ExpressiveTheme.colors.nestedElementSurface)
                                    .padding(horizontal = 16.dp, vertical = 20.dp)
                                    .testTag("layout_presets_empty_state"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "No saved presets yet. Name your current layout above and tap Save Current Layout.",
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp,
                                    color = scheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        } else {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                savedPresets.forEachIndexed { idx, preset ->
                                    val cardShape = when {
                                        savedPresets.size == 1 -> RoundedCornerShape(16.dp)
                                        idx == 0 -> RoundedCornerShape(
                                            topStart = CornerSize(16.dp),
                                            topEnd = CornerSize(16.dp),
                                            bottomStart = CornerSize(4.dp),
                                            bottomEnd = CornerSize(4.dp)
                                        )
                                        idx == savedPresets.lastIndex -> RoundedCornerShape(
                                            topStart = CornerSize(4.dp),
                                            topEnd = CornerSize(4.dp),
                                            bottomStart = CornerSize(16.dp),
                                            bottomEnd = CornerSize(16.dp)
                                        )
                                        else -> RoundedCornerShape(4.dp)
                                    }

                                    SavedLayoutPresetCard(
                                        preset = preset,
                                        shape = cardShape,
                                        isRenaming = renamingPresetId == preset.id,
                                        renameText = renameTextInput,
                                        onRenameTextChange = { renameTextInput = it },
                                        onStartRename = {
                                            renamingPresetId = preset.id
                                            renameTextInput = preset.name
                                        },
                                        onConfirmRename = {
                                            PanelPreferences.renameCustomLayoutPreset(
                                                context = context,
                                                presetId = preset.id,
                                                newName = renameTextInput
                                            )
                                            renamingPresetId = null
                                            statusBannerText = "Renamed preset"
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        },
                                        onCancelRename = { renamingPresetId = null },
                                        onApply = {
                                            val result = PanelPreferences.applyCustomLayoutPreset(
                                                context = context,
                                                preset = preset,
                                                currentActiveTiles = currentActiveTiles,
                                                currentInactiveTiles = currentInactiveTiles
                                            )
                                            onPresetApplied(result)
                                            statusBannerText = "Applied \"${preset.name}\""
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        },
                                        onOverwrite = {
                                            val updated = PanelPreferences.overwriteCustomLayoutPreset(
                                                context = context,
                                                presetId = preset.id,
                                                activeTiles = currentActiveTiles,
                                                tileSpansOverride = currentTileSpans,
                                                tilePositionsOverride = currentTilePositions,
                                                qqsActiveTiles = currentQqsActiveTiles,
                                                qqsTileSpansOverride = currentQqsTileSpans,
                                                qqsTilePositionsOverride = currentQqsTilePositions
                                            )
                                            if (updated != null) {
                                                statusBannerText = "Updated \"${updated.name}\""
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            }
                                        },
                                        onDelete = {
                                            PanelPreferences.deleteCustomLayoutPreset(context, preset.id)
                                            if (renamingPresetId == preset.id) {
                                                renamingPresetId = null
                                            }
                                            statusBannerText = "Deleted \"${preset.name}\""
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // Footer Done button
                    Button(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(percent = 50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ExpressiveTheme.colors.buttonPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("layout_presets_done_btn")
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SavedLayoutPresetCard(
    preset: SavedLayoutPreset,
    shape: RoundedCornerShape,
    isRenaming: Boolean,
    renameText: String,
    onRenameTextChange: (String) -> Unit,
    onStartRename: () -> Unit,
    onConfirmRename: () -> Unit,
    onCancelRename: () -> Unit,
    onApply: () -> Unit,
    onOverwrite: () -> Unit,
    onDelete: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val styledTileCount = (
        preset.tileStyling.customActiveShapes.keys +
            preset.tileStyling.customInactiveShapes.keys +
            preset.tileStyling.cornerStyles.keys +
            preset.tileStyling.largeStyles.keys +
            preset.tileStyling.insideStyles.keys
        ).size
    val compStyledCount = (
        preset.complicationStyling.perTileStyling.customActiveShapes.keys +
            preset.complicationStyling.perTileStyling.customInactiveShapes.keys +
            preset.complicationStyling.perTileStyling.cornerStyles.keys +
            preset.complicationStyling.perTileStyling.largeStyles.keys +
            preset.complicationStyling.perTileStyling.insideStyles.keys
        ).size
    val widgetCount = maxOf(
        preset.widgetPositions.positions.size,
        preset.widgetPositions.activeOrderIndices.size,
        preset.widgetSizes.spans.size
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(ExpressiveTheme.colors.nestedElementSurface)
            .padding(12.dp)
            .testTag("layout_preset_card_${preset.id}"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (isRenaming) {
            OutlinedTextField(
                value = renameText,
                onValueChange = onRenameTextChange,
                label = { Text("Rename preset", fontSize = 11.5.sp) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("layout_preset_rename_input_${preset.id}")
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    onClick = onCancelRename,
                    shape = RoundedCornerShape(percent = 50),
                    color = ExpressiveTheme.colors.buttonTertiarySubtle,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("layout_preset_rename_cancel_btn_${preset.id}")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "Cancel",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = scheme.onTertiaryContainer
                        )
                    }
                }
                Button(
                    onClick = onConfirmRename,
                    shape = RoundedCornerShape(percent = 50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ExpressiveTheme.colors.buttonPrimary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("layout_preset_rename_confirm_btn_${preset.id}")
                ) {
                    Text("Save Name", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = preset.name,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = scheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${preset.activeTileIds.size} active tiles • $widgetCount widgets",
                        fontSize = 11.sp,
                        color = scheme.onSurfaceVariant
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(
                        onClick = onStartRename,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("layout_preset_rename_btn_${preset.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Rename ${preset.name}",
                            tint = scheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("layout_preset_delete_btn_${preset.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Delete ${preset.name}",
                            tint = scheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PresetScopeChip("Global")
                PresetScopeChip("Tiles (${preset.tilePositions.size}/${preset.tileSpans.size})")
                PresetScopeChip("Tile Styles ($styledTileCount)")
                PresetScopeChip("Complications ($compStyledCount)")
                PresetScopeChip("Widget Pos (${preset.widgetPositions.positions.size})")
                PresetScopeChip("Widget Size (${preset.widgetSizes.spans.size})")
                if (preset.qqsSection.isPresent) {
                    val qqsStyledCount = (
                        preset.qqsSection.iconStyling.customActiveShapes.keys +
                            preset.qqsSection.iconStyling.customInactiveShapes.keys +
                            preset.qqsSection.iconStyling.cornerStyles.keys +
                            preset.qqsSection.iconStyling.largeStyles.keys +
                            preset.qqsSection.iconStyling.insideStyles.keys +
                            preset.qqsSection.widgetStyling.customActiveShapes.keys +
                            preset.qqsSection.widgetStyling.customInactiveShapes.keys +
                            preset.qqsSection.widgetStyling.cornerStyles.keys +
                            preset.qqsSection.widgetStyling.largeStyles.keys +
                            preset.qqsSection.widgetStyling.insideStyles.keys +
                            preset.qqsSection.complicationStyling.customActiveShapes.keys +
                            preset.qqsSection.complicationStyling.customInactiveShapes.keys +
                            preset.qqsSection.complicationStyling.cornerStyles.keys +
                            preset.qqsSection.complicationStyling.largeStyles.keys +
                            preset.qqsSection.complicationStyling.insideStyles.keys
                        ).size
                    PresetScopeChip("QQS ${preset.qqsSection.rowCount}×${preset.qqsSection.iconsPerRow} • ${preset.qqsSection.tileSizeDp}dp")
                    if (qqsStyledCount > 0) {
                        PresetScopeChip("QQS Styles ($qqsStyledCount)")
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    onClick = onOverwrite,
                    shape = RoundedCornerShape(percent = 50),
                    color = ExpressiveTheme.colors.buttonTertiarySubtle,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("layout_preset_overwrite_btn_${preset.id}")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = null,
                            tint = scheme.onTertiaryContainer,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Update",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = scheme.onTertiaryContainer
                        )
                    }
                }
                Button(
                    onClick = onApply,
                    shape = RoundedCornerShape(percent = 50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ExpressiveTheme.colors.buttonPrimary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("layout_preset_apply_btn_${preset.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Apply",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun PresetScopeChip(label: String) {
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(percent = 50))
            .background(ExpressiveTheme.colors.cardSurface)
            .border(
                width = 0.8.dp,
                color = scheme.outlineVariant.copy(alpha = 0.6f),
                shape = RoundedCornerShape(percent = 50)
            )
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            color = scheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}
