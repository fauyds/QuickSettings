package com.example.ui.customizer

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.SettingsSuggest
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SyncAlt
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ConfigBackupManager
import com.example.data.PanelPreferences
import com.example.data.ThemeMode
import com.example.ui.theme.ExpressiveButton
import com.example.ui.theme.ExpressiveFilledTonalButton
import com.example.ui.theme.ExpressiveMotion
import com.example.ui.theme.ExpressiveOutlinedButton
import com.example.ui.theme.ExpressiveTextButton
import com.example.ui.theme.SegmentedButtonShapes
import com.example.ui.theme.rememberExpressivePressProgress
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.util.lerp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun BasicSettingsSection(
    modifier: Modifier = Modifier,
    sdkInt: Int = android.os.Build.VERSION.SDK_INT
) {
    val context = LocalContext.current
    val themeMode by PanelPreferences.themeMode.collectAsState()
    val showLegacySystemAccent = com.example.ui.theme.LegacySystemAccentResolver.isLegacySystemAccentSupported(sdkInt)
    val showLegacyOverlayOverSystemBars = com.example.service.LegacyOverlayWindowHelper.isLegacyOverlayOverSystemBarsSupported(sdkInt)

    var showExportDialog by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }

    val pinnedIds by PinnedCardsManager.getPinnedCardIds(CustomizeCategory.BASIC, context).collectAsState()
    val hiddenIds by PinnedCardsManager.getHiddenCardIds().collectAsState()
    val isHidden = { id: String -> HiddenFeatureCatalog.isCardHidden(id, hiddenIds) }

    val themeModeCard = @Composable { shape: androidx.compose.ui.graphics.Shape ->
        PinnableCardWrapper("theme_mode_card", CustomizeCategory.BASIC) {
            SettingsCard(
                shape = shape,
                modifier = Modifier.testTag("theme_mode_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(SettingsTypographyDefaults.TitleDescriptionSpacing)
                        ) {
                            Text(
                                text = "App Settings Theme Mode",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                lineHeight = SettingsTypographyDefaults.compactLineHeight(15.sp),
                                textAlign = TextAlign.Center,
                                style = SettingsTypographyDefaults.CompactTextStyle,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Customize the theme for the app settings. The Quick Settings panel retains its authentic system dark appearance.",
                                fontSize = 12.sp,
                                lineHeight = SettingsTypographyDefaults.compactLineHeight(12.sp),
                                textAlign = TextAlign.Center,
                                style = SettingsTypographyDefaults.CompactTextStyle,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(com.example.ui.theme.settingsOptionIconBackground(MaterialTheme.colorScheme.primaryContainer)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Palette,
                                contentDescription = null,
                                tint = com.example.ui.theme.settingsOptionIconTint(MaterialTheme.colorScheme.onPrimaryContainer),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ThemeMode.entries.forEachIndexed { index, mode ->
                            val isSelected = themeMode == mode
                            val segInteraction = remember { MutableInteractionSource() }
                            val segPress = rememberExpressivePressProgress(segInteraction)
                            val segScale = lerp(1f, 0.92f, segPress).coerceIn(0.84f, 1.07f)
                            val buttonShape = SegmentedButtonShapes.animateShape(
                                index = index,
                                count = ThemeMode.entries.size,
                                isSelected = isSelected,
                                pressProgress = segPress,
                                innerCorner = 8.dp,
                                pressedCorner = 10.dp
                            )
                            val isMaterial2 = com.example.ui.theme.LocalIsMaterial2Settings.current
                            val segBg by animateColorAsState(
                                targetValue = if (isSelected) MaterialTheme.colorScheme.primary else if (isMaterial2) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                animationSpec = ExpressiveMotion.effectsFast(),
                                label = "theme_seg_bg"
                            )
                            Surface(
                                onClick = { PanelPreferences.setThemeMode(context, mode) },
                                shape = buttonShape,
                                color = segBg,
                                border = if (isMaterial2) {
                                    androidx.compose.foundation.BorderStroke(
                                        width = 1.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                    )
                                } else null,
                                interactionSource = segInteraction,
                                modifier = Modifier
                                    .weight(1f)
                                    .graphicsLayer {
                                        scaleX = segScale
                                        scaleY = segScale
                                    }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = when (mode) {
                                            ThemeMode.SYSTEM -> Icons.Default.SettingsSuggest
                                            ThemeMode.LIGHT -> Icons.Default.WbSunny
                                            ThemeMode.DARK -> Icons.Default.DarkMode
                                        },
                                        contentDescription = mode.displayName,
                                        tint = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val material2SettingsDesignCard = @Composable { shape: androidx.compose.ui.graphics.Shape ->
        PinnableCardWrapper("material2_settings_design_card", CustomizeCategory.BASIC) {
            Material2SettingsDesignToggleCard(shape = shape)
        }
    }

    val legacySystemAccentCard = @Composable { shape: androidx.compose.ui.graphics.Shape ->
        PinnableCardWrapper("legacy_system_accent_card", CustomizeCategory.BASIC) {
            LegacySystemAccentToggleCard(shape = shape, sdkInt = sdkInt)
        }
    }

    val legacyOverlayOverSystemBarsCard = @Composable { shape: androidx.compose.ui.graphics.Shape ->
        PinnableCardWrapper("legacy_overlay_over_system_bars_card", CustomizeCategory.BASIC) {
            LegacyOverlayOverSystemBarsToggleCard(shape = shape, sdkInt = sdkInt)
        }
    }

    val collapseToggleCard = @Composable { shape: androidx.compose.ui.graphics.Shape ->
        PinnableCardWrapper("collapse_expand_options_card", CustomizeCategory.BASIC) {
            CollapseExpandToggleCard(shape = shape)
        }
    }

    val collapseSubheadersCard = @Composable { shape: androidx.compose.ui.graphics.Shape ->
        PinnableCardWrapper("collapse_expand_subheaders_card", CustomizeCategory.BASIC) {
            CollapseExpandSubheadersCard(shape = shape)
        }
    }

    val importExportCard = @Composable { shape: androidx.compose.ui.graphics.Shape ->
        PinnableCardWrapper("import_export_card", CustomizeCategory.BASIC) {
            SettingsCard(
                shape = shape,
                modifier = Modifier.testTag("import_export_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(SettingsTypographyDefaults.TitleDescriptionSpacing)
                        ) {
                            Text(
                                text = "Import & Export Settings",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                lineHeight = SettingsTypographyDefaults.compactLineHeight(15.sp),
                                textAlign = TextAlign.Center,
                                style = SettingsTypographyDefaults.CompactTextStyle,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Backup all settings, tiles, custom commands, saved themes, shapes, and notification categories to JSON or restore an existing setup.",
                                fontSize = 12.sp,
                                lineHeight = SettingsTypographyDefaults.compactLineHeight(12.sp),
                                textAlign = TextAlign.Center,
                                style = SettingsTypographyDefaults.CompactTextStyle,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(com.example.ui.theme.settingsOptionIconBackground(MaterialTheme.colorScheme.primaryContainer)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.SyncAlt,
                                contentDescription = null,
                                tint = com.example.ui.theme.settingsOptionIconTint(MaterialTheme.colorScheme.onPrimaryContainer),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ExpressiveFilledTonalButton(
                            onClick = { showExportDialog = true },
                            modifier = Modifier.weight(1f).testTag("export_settings_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.FileUpload,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = "Export", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }

                        ExpressiveButton(
                            onClick = { showImportDialog = true },
                            modifier = Modifier.weight(1f).testTag("import_settings_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.FileDownload,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = "Import", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }

    val isMaterial2 = com.example.ui.theme.LocalIsMaterial2Settings.current
    val sectionCardSpacing = if (isMaterial2) 0.dp else CustomizeCardShapes.CardSpacing

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(sectionCardSpacing),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 1. Pinned Cards at the very top of Basic Settings
        val pinnedCards = mutableListOf<@Composable (androidx.compose.ui.graphics.Shape) -> Unit>()
        if (!isHidden("theme_mode_card") && pinnedIds.contains("theme_mode_card")) pinnedCards.add(themeModeCard)
        if (!isHidden("material2_settings_design_card") && pinnedIds.contains("material2_settings_design_card")) pinnedCards.add(material2SettingsDesignCard)
        if (showLegacySystemAccent && !isHidden("legacy_system_accent_card") && pinnedIds.contains("legacy_system_accent_card")) pinnedCards.add(legacySystemAccentCard)
        if (showLegacyOverlayOverSystemBars && !isHidden("legacy_overlay_over_system_bars_card") && pinnedIds.contains("legacy_overlay_over_system_bars_card")) pinnedCards.add(legacyOverlayOverSystemBarsCard)
        if (!isHidden("collapse_expand_options_card") && pinnedIds.contains("collapse_expand_options_card")) pinnedCards.add(collapseToggleCard)
        if (!isHidden("collapse_expand_subheaders_card") && pinnedIds.contains("collapse_expand_subheaders_card")) pinnedCards.add(collapseSubheadersCard)
        if (!isHidden("import_export_card") && pinnedIds.contains("import_export_card")) pinnedCards.add(importExportCard)

        if (pinnedCards.isNotEmpty()) {
            ListSubheader(
                text = "Pinned",
                icon = androidx.compose.material.icons.Icons.Default.PushPin
            )
            pinnedCards.forEachIndexed { index, card ->
                card(CustomizeCardShapes.getShapeForIndex(index, pinnedCards.size))
            }
        }

        // 2. Unpinned Appearance & Theme Cards
        val unpinnedAppearance = mutableListOf<@Composable (androidx.compose.ui.graphics.Shape) -> Unit>()
        if (!isHidden("theme_mode_card") && !pinnedIds.contains("theme_mode_card")) unpinnedAppearance.add(themeModeCard)
        if (!isHidden("material2_settings_design_card") && !pinnedIds.contains("material2_settings_design_card")) unpinnedAppearance.add(material2SettingsDesignCard)
        if (showLegacySystemAccent && !isHidden("legacy_system_accent_card") && !pinnedIds.contains("legacy_system_accent_card")) unpinnedAppearance.add(legacySystemAccentCard)
        if (showLegacyOverlayOverSystemBars && !isHidden("legacy_overlay_over_system_bars_card") && !pinnedIds.contains("legacy_overlay_over_system_bars_card")) unpinnedAppearance.add(legacyOverlayOverSystemBarsCard)
        if (!isHidden("collapse_expand_options_card") && !pinnedIds.contains("collapse_expand_options_card")) unpinnedAppearance.add(collapseToggleCard)
        if (!isHidden("collapse_expand_subheaders_card") && !pinnedIds.contains("collapse_expand_subheaders_card")) unpinnedAppearance.add(collapseSubheadersCard)

        if (unpinnedAppearance.isNotEmpty()) {
            ListSubheader(
                text = "Appearance & Theme",
                icon = Icons.Default.Palette
            )
            unpinnedAppearance.forEachIndexed { index, card ->
                card(CustomizeCardShapes.getShapeForIndex(index, unpinnedAppearance.size))
            }
        }

        // 3. Unpinned Configuration Backup Card
        if (!isHidden("import_export_card") && !pinnedIds.contains("import_export_card")) {
            CollapsibleSubheaderSection(
                title = "Configuration Backup",
                icon = Icons.Default.SyncAlt
            ) {
                importExportCard(CustomizeCardShapes.SingleCard)
            }
        }

        if (pinnedCards.isEmpty() && unpinnedAppearance.isEmpty() && isHidden("import_export_card")) {
            AllSectionFeaturesHiddenCard(sectionTitle = "Basic Settings")
        }
    }

    if (showExportDialog) {
        ExportSettingsDialog(
            onDismiss = { showExportDialog = false }
        )
    }

    if (showImportDialog) {
        ImportSettingsDialog(
            onDismiss = { showImportDialog = false }
        )
    }
}

@Composable
fun ExportSettingsDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var jsonContent by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        isLoading = true
        jsonContent = ConfigBackupManager.exportFullBackupJson(context)
        isLoading = false
    }

    val previewText = remember(jsonContent) {
        if (jsonContent.length > 32_000) {
            jsonContent.take(32_000) + "\n\n... (Preview truncated — full ${jsonContent.length} chars will be copied/saved/shared)"
        } else {
            jsonContent
        }
    }

    val fileSaverLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null && jsonContent.isNotEmpty()) {
            scope.launch {
                try {
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                            outputStream.write(jsonContent.toByteArray(Charsets.UTF_8))
                        }
                    }
                    Toast.makeText(context, "Full configuration exported successfully!", Toast.LENGTH_SHORT).show()
                    onDismiss()
                } catch (e: Exception) {
                    Toast.makeText(context, "Failed to save file: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.FileUpload,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(text = "Export Settings", fontWeight = FontWeight.Bold, fontSize = 18.sp)
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Copy the JSON content below or save it as a file to back up every setting, tile, command, theme, shape, and notification category:",
                    fontSize = 12.sp,
                    lineHeight = SettingsTypographyDefaults.compactLineHeight(12.sp),
                    style = SettingsTypographyDefaults.CompactTextStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (isLoading) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(28.dp))
                    }
                } else {
                    OutlinedTextField(
                        value = previewText,
                        onValueChange = {},
                        readOnly = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp),
                        textStyle = TextStyle(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp
                        )
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ExpressiveOutlinedButton(
                        enabled = !isLoading && jsonContent.isNotEmpty(),
                        onClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            val clip = ClipData.newPlainText("QuickSettings_Backup", jsonContent)
                            clipboard.setPrimaryClip(clip)
                            Toast.makeText(context, "Copied to clipboard!", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(imageVector = Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Copy", fontSize = 12.sp)
                    }

                    ExpressiveOutlinedButton(
                        enabled = !isLoading && jsonContent.isNotEmpty(),
                        onClick = {
                            val sendIntent = Intent().apply {
                                action = Intent.ACTION_SEND
                                putExtra(Intent.EXTRA_TEXT, jsonContent)
                                type = "text/plain"
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "Share Settings JSON"))
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(imageVector = Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Share", fontSize = 12.sp)
                    }
                }
            }
        },
        confirmButton = {
            ExpressiveButton(
                enabled = !isLoading && jsonContent.isNotEmpty(),
                onClick = {
                    fileSaverLauncher.launch("quicksettings_config.json")
                }
            ) {
                Icon(imageVector = Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Save File")
            }
        },
        dismissButton = {
            ExpressiveTextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}

@Composable
fun ImportSettingsDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var importJsonText by remember { mutableStateOf("") }
    var isImporting by remember { mutableStateOf(false) }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    val loadedText = withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { reader ->
                            reader.readText()
                        } ?: ""
                    }
                    importJsonText = loadedText
                } catch (e: Exception) {
                    Toast.makeText(context, "Failed to read file: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = { if (!isImporting) onDismiss() },
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.FileDownload,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(text = "Import Settings", fontWeight = FontWeight.Bold, fontSize = 18.sp)
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Paste a JSON configuration string or choose a JSON file to restore all your settings and categories:",
                    fontSize = 12.sp,
                    lineHeight = SettingsTypographyDefaults.compactLineHeight(12.sp),
                    style = SettingsTypographyDefaults.CompactTextStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = importJsonText,
                    onValueChange = { importJsonText = it },
                    enabled = !isImporting,
                    placeholder = { Text("Paste JSON config here...", fontSize = 12.sp) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp),
                    textStyle = TextStyle(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp
                    )
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ExpressiveOutlinedButton(
                        enabled = !isImporting,
                        onClick = {
                            filePickerLauncher.launch(arrayOf("application/json", "text/*"))
                        }
                    ) {
                        Icon(imageVector = Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Pick JSON File", fontSize = 12.sp)
                    }

                    if (importJsonText.isNotEmpty() && !isImporting) {
                        ExpressiveTextButton(onClick = { importJsonText = "" }) {
                            Text("Clear", fontSize = 12.sp)
                        }
                    }
                }
            }
        },
        confirmButton = {
            ExpressiveButton(
                enabled = importJsonText.isNotBlank() && !isImporting,
                onClick = {
                    isImporting = true
                    scope.launch {
                        val success = ConfigBackupManager.importFullBackupJson(context, importJsonText.trim())
                        isImporting = false
                        if (success) {
                            Toast.makeText(context, "Settings restored successfully!", Toast.LENGTH_SHORT).show()
                            onDismiss()
                        } else {
                            Toast.makeText(context, "Invalid JSON settings format", Toast.LENGTH_LONG).show()
                        }
                    }
                }
            ) {
                if (isImporting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Icon(imageVector = Icons.Default.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (isImporting) "Restoring..." else "Restore Settings")
            }
        },
        dismissButton = {
            ExpressiveTextButton(
                enabled = !isImporting,
                onClick = onDismiss
            ) {
                Text("Cancel")
            }
        }
    )
}
