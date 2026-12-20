package com.example.service

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import com.example.data.LayoutJsonBackupManager
import com.example.data.LayoutJsonTransferBridge
import com.example.ui.overlay.QsExpansionStage

/**
 * Lightweight translucent Activity used to launch Storage Access Framework (SAF)
 * `CreateDocument("application/json")` and `OpenDocument` pickers when Layout Presets is opened
 * inside the Quick Settings Overlay Service (where no `ActivityResultRegistryOwner` is present).
 * Automatically hides the Quick Settings overlay while the picker is open and restores it afterward.
 */
class LayoutJsonPickerActivity : ComponentActivity() {

    private var reopenOverlayOnFinish: Boolean = false
    private var reopenSource: String? = null
    private var hasScheduledReopen: Boolean = false

    private val createDocumentLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            val payload = LayoutJsonTransferBridge.pendingExportJson
            if (payload.isNullOrBlank()) {
                LayoutJsonTransferBridge.emitExportError("Nothing to export.")
            } else {
                runCatching {
                    contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(payload.toByteArray(Charsets.UTF_8))
                        out.flush()
                    } ?: error("Unable to open output file")
                }.onSuccess {
                    val savedName = resolveDisplayName(uri) ?: LayoutJsonTransferBridge.pendingExportFileName
                    val presetName = LayoutJsonTransferBridge.pendingExportPresetName
                    LayoutJsonTransferBridge.pendingExportJson = null
                    LayoutJsonTransferBridge.pendingExportPresetName = null
                    LayoutJsonTransferBridge.emitExportSuccess(savedName, presetName)
                    val toastText = if (!presetName.isNullOrBlank()) {
                        "Exported \"$presetName\" to $savedName"
                    } else {
                        "Layout exported to $savedName"
                    }
                    Toast.makeText(this, toastText, Toast.LENGTH_SHORT).show()
                }.onFailure { err ->
                    val msg = "Export failed: ${err.message ?: "Unable to write file"}"
                    LayoutJsonTransferBridge.emitExportError(msg)
                    Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
                }
            }
        }
        finishAndRestoreOverlay()
    }

    private val openDocumentLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { reader ->
                    reader.readText()
                } ?: error("Unable to read selected file")
            }.onSuccess { text ->
                LayoutJsonTransferBridge.emitImportLoaded(
                    rawJson = text,
                    fileName = resolveDisplayName(uri)
                )
            }.onFailure { err ->
                val msg = "Unable to read file: ${err.message ?: "Unknown error"}"
                LayoutJsonTransferBridge.emitImportError(msg)
                Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
            }
        }
        finishAndRestoreOverlay()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        reopenOverlayOnFinish = intent.getBooleanExtra(EXTRA_REOPEN_PANEL, false)
        reopenSource = intent.getStringExtra(EXTRA_REOPEN_SOURCE)
        if (savedInstanceState != null) {
            return
        }
        val mode = intent.getStringExtra(EXTRA_MODE).orEmpty()
        runCatching {
            when (mode) {
                MODE_EXPORT_JSON -> {
                    val suggestedName = intent.getStringExtra(EXTRA_FILE_NAME)
                        ?.takeIf { it.isNotBlank() }
                        ?: LayoutJsonBackupManager.defaultExportFileName()
                    createDocumentLauncher.launch(suggestedName)
                }
                MODE_IMPORT_JSON -> {
                    openDocumentLauncher.launch(JSON_MIME_TYPES)
                }
                else -> finishAndRestoreOverlay()
            }
        }.onFailure {
            Toast.makeText(this, "Unable to open system file picker", Toast.LENGTH_SHORT).show()
            finishAndRestoreOverlay()
        }
    }

    override fun onDestroy() {
        if (isFinishing && reopenOverlayOnFinish && !hasScheduledReopen) {
            scheduleOverlayReopen()
        }
        super.onDestroy()
    }

    private fun finishAndRestoreOverlay() {
        val shouldReopen = reopenOverlayOnFinish && !hasScheduledReopen
        if (shouldReopen) {
            scheduleOverlayReopen()
        }
        finish()
    }

    private fun scheduleOverlayReopen() {
        hasScheduledReopen = true
        val targetSource = reopenSource
        Handler(Looper.getMainLooper()).postDelayed({
            when (targetSource) {
                SOURCE_OVERLAY_SERVICE -> {
                    QuickSettingsOverlayService.instance?.showOverlayPanel(QsExpansionStage.FULL_QS)
                        ?: if (QuickPanelAccessibilityService.isRunning) {
                            QuickPanelAccessibilityService.showCustomPanel(QsExpansionStage.FULL_QS)
                        } else Unit
                }
                SOURCE_ACCESSIBILITY -> {
                    if (QuickPanelAccessibilityService.isRunning) {
                        QuickPanelAccessibilityService.showCustomPanel(QsExpansionStage.FULL_QS)
                    } else {
                        QuickSettingsOverlayService.instance?.showOverlayPanel(QsExpansionStage.FULL_QS)
                    }
                }
                else -> {
                    if (QuickPanelAccessibilityService.isRunning) {
                        QuickPanelAccessibilityService.showCustomPanel(QsExpansionStage.FULL_QS)
                    } else {
                        QuickSettingsOverlayService.instance?.showOverlayPanel(QsExpansionStage.FULL_QS)
                    }
                }
            }
        }, 220L)
    }

    private fun resolveDisplayName(uri: Uri): String? {
        return runCatching {
            contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx)?.takeIf { it.isNotBlank() } else null
                } else {
                    null
                }
            }
        }.getOrNull()
    }

    override fun finish() {
        super.finish()
        @Suppress("DEPRECATION")
        overridePendingTransition(0, 0)
    }

    companion object {
        const val EXTRA_MODE = "extra_mode"
        const val EXTRA_FILE_NAME = "extra_file_name"
        const val EXTRA_REOPEN_PANEL = "extra_reopen_panel"
        const val EXTRA_REOPEN_SOURCE = "extra_reopen_source"
        const val SOURCE_ACCESSIBILITY = "accessibility"
        const val SOURCE_OVERLAY_SERVICE = "overlay_service"
        const val MODE_EXPORT_JSON = "export_json"
        const val MODE_IMPORT_JSON = "import_json"

        val JSON_MIME_TYPES = arrayOf("application/json")

        fun isOverlayCurrentlyShowing(): Boolean {
            return QuickPanelAccessibilityService.instance?.isPanelShowing == true ||
                QuickSettingsOverlayService.instance?.isPanelShowing == true
        }

        private fun hideOverlayIfShowingAndMarkReopen(): Pair<Boolean, String?> {
            val accShowing = QuickPanelAccessibilityService.instance?.isPanelShowing == true
            val svcShowing = QuickSettingsOverlayService.instance?.isPanelShowing == true
            val reopen = accShowing || svcShowing
            val source = when {
                accShowing -> SOURCE_ACCESSIBILITY
                svcShowing -> SOURCE_OVERLAY_SERVICE
                else -> null
            }
            if (reopen) {
                LayoutJsonTransferBridge.requestReopenLayoutPresets()
            }
            if (accShowing) {
                QuickPanelAccessibilityService.hideCustomPanel()
            }
            if (svcShowing) {
                QuickSettingsOverlayService.instance?.hideOverlayPanelSmoothly()
            }
            return reopen to source
        }

        fun launchExport(
            context: Context,
            jsonPayload: String,
            suggestedFileName: String,
            presetName: String? = null
        ) {
            val (reopen, source) = hideOverlayIfShowingAndMarkReopen()
            LayoutJsonTransferBridge.pendingExportJson = jsonPayload
            LayoutJsonTransferBridge.pendingExportFileName = suggestedFileName
            LayoutJsonTransferBridge.pendingExportPresetName = presetName
            val intent = Intent(context, LayoutJsonPickerActivity::class.java).apply {
                putExtra(EXTRA_MODE, MODE_EXPORT_JSON)
                putExtra(EXTRA_FILE_NAME, suggestedFileName)
                putExtra(EXTRA_REOPEN_PANEL, reopen)
                if (source != null) {
                    putExtra(EXTRA_REOPEN_SOURCE, source)
                }
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS
                )
            }
            context.startActivity(intent)
        }

        fun launchImport(context: Context) {
            val (reopen, source) = hideOverlayIfShowingAndMarkReopen()
            val intent = Intent(context, LayoutJsonPickerActivity::class.java).apply {
                putExtra(EXTRA_MODE, MODE_IMPORT_JSON)
                putExtra(EXTRA_REOPEN_PANEL, reopen)
                if (source != null) {
                    putExtra(EXTRA_REOPEN_SOURCE, source)
                }
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS
                )
            }
            context.startActivity(intent)
        }
    }
}
