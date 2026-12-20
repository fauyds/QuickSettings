package com.example.ui.overlay

import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Info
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
import com.example.data.LayoutJsonBackupManager
import com.example.data.LayoutJsonPickerEvent
import com.example.data.LayoutJsonTransferBridge
import com.example.data.PanelPreferences
import com.example.data.ParsedLayoutImport
import com.example.model.AppliedLayoutPresetResult
import com.example.model.QsTileModel
import com.example.model.SavedLayoutPreset
import com.example.model.TileGridPosition
import com.example.model.TileGridSpan
import com.example.service.LayoutJsonPickerActivity
import com.example.ui.theme.ExpressiveTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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
    val scope = rememberCoroutineScope()
    val savedPresets by PanelPreferences.savedLayoutPresets.collectAsState()
    val bridgeEvent by LayoutJsonTransferBridge.events.collectAsState()

    var presetNameInput by remember { mutableStateOf("") }
    var renamingPresetId by remember { mutableStateOf<String?>(null) }
    var renameTextInput by remember { mutableStateOf("") }
    var statusBannerText by remember { mutableStateOf<String?>(null) }
    var statusBannerIsError by remember { mutableStateOf(false) }

    var pendingImport by remember { mutableStateOf<ParsedLayoutImport?>(null) }
    var pendingImportFileName by remember { mutableStateOf<String?>(null) }
    var pendingExportPayload by remember { mutableStateOf<String?>(null) }
    var pendingExportFileName by remember { mutableStateOf(LayoutJsonBackupManager.defaultExportFileName()) }
    var pendingExportPresetName by remember { mutableStateOf<String?>(null) }

    fun showStatus(message: String, isError: Boolean = false, showToast: Boolean = false) {
        statusBannerText = message
        statusBannerIsError = isError
        if (showToast) {
            Toast.makeText(
                context,
                message,
                if (isError) Toast.LENGTH_LONG else Toast.LENGTH_SHORT
            ).show()
        }
    }

    fun handleIncomingJsonForImport(rawJson: String, fileName: String?) {
        val parsedResult = LayoutJsonBackupManager.parseAndValidateLayoutJson(rawJson)
        parsedResult.onSuccess { parsed ->
            pendingImport = parsed
            pendingImportFileName = fileName
            statusBannerText = null
            statusBannerIsError = false
        }.onFailure { err ->
            val msg = err.message ?: "Invalid layout JSON file. Current layout was not changed."
            pendingImport = null
            pendingImportFileName = null
            showStatus(msg, isError = true, showToast = true)
        }
    }

    // Receive results from LayoutJsonPickerActivity when running inside the Overlay Service
    LaunchedEffect(bridgeEvent) {
        val event = bridgeEvent ?: return@LaunchedEffect
        LayoutJsonTransferBridge.consumeEvent(event.eventId)
        when (event) {
            is LayoutJsonPickerEvent.ExportSuccess -> {
                val exportedLabel = event.presetName?.takeIf { it.isNotBlank() }?.let { "\"$it\"" } ?: "layout"
                showStatus("Exported $exportedLabel to ${event.fileName}", isError = false, showToast = false)
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            }
            is LayoutJsonPickerEvent.ExportError -> {
                showStatus(event.message, isError = true, showToast = false)
            }
            is LayoutJsonPickerEvent.ImportLoaded -> {
                handleIncomingJsonForImport(event.rawJson, event.fileName)
            }
            is LayoutJsonPickerEvent.ImportError -> {
                showStatus(event.message, isError = true, showToast = false)
            }
        }
    }

    fun buildPresetExportPayload(preset: SavedLayoutPreset): Pair<String, String> {
        val suggestedName = LayoutJsonBackupManager.defaultExportFileNameForPreset(preset.name)
        val json = LayoutJsonBackupManager.exportSavedPresetJson(
            context = context,
            preset = preset
        )
        return json to suggestedName
    }

    val launchExportPresetJson = rememberOverlaySafeJsonExporter(
        onPreparePayload = { preset ->
            val (json, fileName) = buildPresetExportPayload(preset)
            pendingExportPayload = json
            pendingExportFileName = fileName
            pendingExportPresetName = preset.name
            json to fileName
        },
        onWriteUri = { uri ->
            val payload = pendingExportPayload
            val fallbackName = pendingExportFileName
            val exportedPresetName = pendingExportPresetName
            if (payload.isNullOrBlank()) {
                showStatus("Unable to export layout: empty payload.", isError = true, showToast = true)
            } else {
                scope.launch {
                    val writeResult = withContext(Dispatchers.IO) {
                        runCatching {
                            context.contentResolver.openOutputStream(uri)?.use { out ->
                                out.write(payload.toByteArray(Charsets.UTF_8))
                                out.flush()
                            } ?: error("Unable to open destination file")
                            resolveUriDisplayName(context, uri) ?: fallbackName
                        }
                    }
                    writeResult.onSuccess { savedName ->
                        pendingExportPayload = null
                        pendingExportPresetName = null
                        val exportedLabel = exportedPresetName?.takeIf { it.isNotBlank() }?.let { "\"$it\"" } ?: "layout"
                        showStatus("Exported $exportedLabel to $savedName", isError = false, showToast = true)
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    }.onFailure { err ->
                        showStatus(
                            "Export failed: ${err.message ?: "Unable to write file"}",
                            isError = true,
                            showToast = true
                        )
                    }
                }
            }
        }
    )

    val launchImportJson = rememberOverlaySafeJsonImporter(
        onReadUri = { uri ->
            scope.launch {
                val readResult = withContext(Dispatchers.IO) {
                    runCatching {
                        val content = context.contentResolver.openInputStream(uri)
                            ?.bufferedReader(Charsets.UTF_8)
                            ?.use { it.readText() }
                            ?: error("Unable to read selected file")
                        content to resolveUriDisplayName(context, uri)
                    }
                }
                readResult.onSuccess { (rawText, fileName) ->
                    handleIncomingJsonForImport(rawText, fileName)
                }.onFailure { err ->
                    showStatus(
                        "Failed to read file: ${err.message ?: "Unknown error"}",
                        isError = true,
                        showToast = true
                    )
                }
            }
        }
    )

    Popup(
        alignment = Alignment.Center,
        onDismissRequest = {
            if (pendingImport != null) {
                pendingImport = null
                pendingImportFileName = null
            } else {
                onDismiss()
            }
        },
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
                        onClick = {
                            if (pendingImport != null) {
                                pendingImport = null
                                pendingImportFileName = null
                            } else {
                                onDismiss()
                            }
                        }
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
                        verticalArrangement = Arrangement.spacedBy(10.dp)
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
                                    showStatus("Saved preset \"${saved.name}\"", isError = false)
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

                        // JSON Backup & Restore Card (Import kept in place; Export lives on each saved preset)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(ExpressiveTheme.colors.nestedElementSurface)
                                .padding(12.dp)
                                .testTag("layout_presets_json_card"),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "JSON BACKUP & RESTORE",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.7.sp,
                                color = scheme.primary
                            )
                            Text(
                                text = "Import a .json layout file to restore QS/QQS grids, tile spans, multi-complications, and Monet design. Export any saved preset below.",
                                fontSize = 11.sp,
                                lineHeight = 14.5.sp,
                                color = scheme.onSurfaceVariant
                            )
                            Surface(
                                onClick = { launchImportJson() },
                                shape = RoundedCornerShape(percent = 50),
                                color = ExpressiveTheme.colors.buttonTertiarySubtle,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("layout_presets_import_json_btn")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.FileDownload,
                                        contentDescription = null,
                                        tint = scheme.onTertiaryContainer,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Import Layout (JSON)",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = scheme.onTertiaryContainer,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        statusBannerText?.let { msg ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (statusBannerIsError) {
                                    scheme.errorContainer
                                } else {
                                    scheme.primary.copy(alpha = 0.12f)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("layout_presets_status_banner")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                                ) {
                                    if (statusBannerIsError) {
                                        Icon(
                                            imageVector = Icons.Default.ErrorOutline,
                                            contentDescription = null,
                                            tint = scheme.onErrorContainer,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Text(
                                        text = msg,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (statusBannerIsError) {
                                            scheme.onErrorContainer
                                        } else {
                                            scheme.primary
                                        }
                                    )
                                }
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
                                            showStatus("Renamed preset", isError = false)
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
                                            showStatus("Applied \"${preset.name}\"", isError = false)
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
                                                showStatus("Updated \"${updated.name}\"", isError = false)
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            }
                                        },
                                        onExportJson = {
                                            launchExportPresetJson(preset)
                                        },
                                        onDelete = {
                                            PanelPreferences.deleteCustomLayoutPreset(context, preset.id)
                                            if (renamingPresetId == preset.id) {
                                                renamingPresetId = null
                                            }
                                            showStatus("Deleted \"${preset.name}\"", isError = false)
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

            // Confirmation dialog overlay before overwriting the active layout on JSON import
            pendingImport?.let { parsed ->
                LayoutJsonImportConfirmOverlay(
                    parsed = parsed,
                    fileName = pendingImportFileName,
                    onCancel = {
                        pendingImport = null
                        pendingImportFileName = null
                    },
                    onConfirm = {
                        val applied = LayoutJsonBackupManager.applyImportedLayout(
                            context = context,
                            parsed = parsed,
                            currentActiveTiles = currentActiveTiles,
                            currentInactiveTiles = currentInactiveTiles
                        )
                        pendingImport = null
                        pendingImportFileName = null
                        onPresetApplied(applied.presetResult)
                        val fallbackSuffix = if (applied.missingLocalMediaCount > 0) {
                            " (${applied.missingLocalMediaCount} missing local media/font fell back to default)"
                        } else {
                            ""
                        }
                        showStatus(
                            "Imported \"${applied.layoutName}\"$fallbackSuffix",
                            isError = false,
                            showToast = true
                        )
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LayoutJsonImportConfirmOverlay(
    parsed: ParsedLayoutImport,
    fileName: String?,
    onCancel: () -> Unit,
    onConfirm: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.45f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onCancel
            ),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = ExpressiveTheme.colors.cardSurface,
            tonalElevation = 8.dp,
            shadowElevation = 22.dp,
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .fillMaxWidth()
                .widthIn(max = 368.dp)
                .pointerInput(Unit) { detectTapGestures {} }
                .testTag("layout_import_confirm_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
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
                            imageVector = Icons.Default.FileDownload,
                            contentDescription = "Confirm layout import",
                            tint = scheme.primary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "IMPORT LAYOUT (JSON)",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            color = scheme.primary
                        )
                        Text(
                            text = "Overwrite Active Layout?",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = scheme.onSurface
                        )
                    }
                }

                Text(
                    text = "Importing \"${parsed.layoutName}\"${fileName?.let { " ($it)" } ?: ""} will replace your current QS & QQS grid placement, tile sizes, styling, and multi-complication settings.",
                    fontSize = 12.5.sp,
                    lineHeight = 17.sp,
                    color = scheme.onSurfaceVariant
                )

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PresetScopeChip("Schema v${parsed.schemaVersion}")
                    PresetScopeChip("${parsed.activeTileCount} QS tiles")
                    if (parsed.qqsTileCount > 0) {
                        PresetScopeChip("${parsed.qqsTileCount} QQS tiles")
                    }
                    if (parsed.multiComplicationCount > 0) {
                        PresetScopeChip("${parsed.multiComplicationCount} multi-complications")
                    }
                }

                if (parsed.missingLocalMediaCount > 0) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(ExpressiveTheme.colors.nestedElementSurface)
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                            .testTag("layout_import_missing_media_notice"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = scheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "${parsed.missingLocalMediaCount} local image or custom font reference(s) aren't on this device and will safely fall back to defaults.",
                            fontSize = 11.sp,
                            lineHeight = 14.5.sp,
                            color = scheme.onSurfaceVariant
                        )
                    }
                }

                if (parsed.isNewerSchemaWarning) {
                    Text(
                        text = "Note: This file uses a newer schema version (v${parsed.schemaVersion}); unsupported fields will be safely skipped.",
                        fontSize = 11.sp,
                        lineHeight = 14.5.sp,
                        color = scheme.onSurfaceVariant
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        onClick = onCancel,
                        shape = RoundedCornerShape(percent = 50),
                        color = ExpressiveTheme.colors.buttonTertiarySubtle,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("layout_import_cancel_btn")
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
                        onClick = onConfirm,
                        shape = RoundedCornerShape(percent = 50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ExpressiveTheme.colors.buttonPrimary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("layout_import_confirm_btn")
                    ) {
                        Text(
                            text = "Overwrite",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun rememberOverlaySafeJsonExporter(
    onPreparePayload: (SavedLayoutPreset) -> Pair<String, String>,
    onWriteUri: (Uri) -> Unit
): (SavedLayoutPreset) -> Unit {
    val context = LocalContext.current
    val hasRegistryOwner = LocalActivityResultRegistryOwner.current != null
    if (hasRegistryOwner) {
        val launcher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.CreateDocument("application/json")
        ) { uri ->
            if (uri != null) {
                onWriteUri(uri)
            }
        }
        return { preset ->
            val (json, suggestedName) = onPreparePayload(preset)
            if (LayoutJsonPickerActivity.isOverlayCurrentlyShowing()) {
                LayoutJsonPickerActivity.launchExport(context, json, suggestedName, preset.name)
            } else {
                runCatching {
                    launcher.launch(suggestedName)
                }.onFailure {
                    LayoutJsonPickerActivity.launchExport(context, json, suggestedName, preset.name)
                }
            }
        }
    }
    return { preset ->
        val (json, suggestedName) = onPreparePayload(preset)
        LayoutJsonPickerActivity.launchExport(context, json, suggestedName, preset.name)
    }
}

@Composable
private fun rememberOverlaySafeJsonImporter(
    onReadUri: (Uri) -> Unit
): () -> Unit {
    val context = LocalContext.current
    val hasRegistryOwner = LocalActivityResultRegistryOwner.current != null
    if (hasRegistryOwner) {
        val launcher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenDocument()
        ) { uri ->
            if (uri != null) {
                onReadUri(uri)
            }
        }
        return {
            if (LayoutJsonPickerActivity.isOverlayCurrentlyShowing()) {
                LayoutJsonPickerActivity.launchImport(context)
            } else {
                runCatching {
                    launcher.launch(LayoutJsonPickerActivity.JSON_MIME_TYPES)
                }.onFailure {
                    LayoutJsonPickerActivity.launchImport(context)
                }
            }
        }
    }
    return {
        LayoutJsonPickerActivity.launchImport(context)
    }
}

private fun resolveUriDisplayName(context: android.content.Context, uri: Uri): String? {
    return runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) cursor.getString(idx)?.takeIf { it.isNotBlank() } else null
            } else {
                null
            }
        }
    }.getOrNull()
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
    onExportJson: () -> Unit,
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
                horizontalArrangement = Arrangement.spacedBy(6.dp)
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
                        modifier = Modifier.padding(horizontal = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = null,
                            tint = scheme.onTertiaryContainer,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Update",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = scheme.onTertiaryContainer,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Surface(
                    onClick = onExportJson,
                    shape = RoundedCornerShape(percent = 50),
                    color = ExpressiveTheme.colors.buttonTertiarySubtle,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("layout_preset_export_btn_${preset.id}")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.FileUpload,
                            contentDescription = "Export ${preset.name} as JSON",
                            tint = scheme.onTertiaryContainer,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Export",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = scheme.onTertiaryContainer,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Button(
                    onClick = onApply,
                    shape = RoundedCornerShape(percent = 50),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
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
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Apply",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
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
