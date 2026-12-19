package com.example.service

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import com.example.data.LayoutJsonBackupManager
import com.example.data.LayoutJsonTransferBridge

/**
 * Lightweight translucent Activity used to launch Storage Access Framework (SAF)
 * `CreateDocument("application/json")` and `OpenDocument` pickers when Layout Presets is opened
 * inside the Quick Settings Overlay Service (where no `ActivityResultRegistryOwner` is present).
 */
class LayoutJsonPickerActivity : ComponentActivity() {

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
                    LayoutJsonTransferBridge.pendingExportJson = null
                    LayoutJsonTransferBridge.emitExportSuccess(savedName)
                    Toast.makeText(this, "Layout exported to $savedName", Toast.LENGTH_SHORT).show()
                }.onFailure { err ->
                    val msg = "Export failed: ${err.message ?: "Unable to write file"}"
                    LayoutJsonTransferBridge.emitExportError(msg)
                    Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
                }
            }
        }
        finish()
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
        finish()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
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
                else -> finish()
            }
        }.onFailure {
            Toast.makeText(this, "Unable to open system file picker", Toast.LENGTH_SHORT).show()
            finish()
        }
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
        const val MODE_EXPORT_JSON = "export_json"
        const val MODE_IMPORT_JSON = "import_json"

        val JSON_MIME_TYPES = arrayOf("application/json")

        fun launchExport(context: Context, jsonPayload: String, suggestedFileName: String) {
            LayoutJsonTransferBridge.pendingExportJson = jsonPayload
            LayoutJsonTransferBridge.pendingExportFileName = suggestedFileName
            val intent = Intent(context, LayoutJsonPickerActivity::class.java).apply {
                putExtra(EXTRA_MODE, MODE_EXPORT_JSON)
                putExtra(EXTRA_FILE_NAME, suggestedFileName)
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS
                )
            }
            context.startActivity(intent)
        }

        fun launchImport(context: Context) {
            val intent = Intent(context, LayoutJsonPickerActivity::class.java).apply {
                putExtra(EXTRA_MODE, MODE_IMPORT_JSON)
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
