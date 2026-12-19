package com.example.service

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import com.example.system.ComplicationDataHub
import com.example.system.DecorativeComplicationStorage

/**
 * Lightweight translucent Activity used when picking an image (`PickVisualMedia`) or importing a
 * custom `.ttf`/`.otf` font (`OpenDocument`) from inside the Quick Settings Overlay Service where
 * no `ActivityResultRegistryOwner` is attached directly to the Compose tree.
 */
class ComplicationMediaPickerActivity : ComponentActivity() {

    private var mode: String = MODE_PICK_PHOTO
    private var instanceId: String = ""

    private val pickVisualMediaLauncher = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null && instanceId.isNotBlank()) {
            val isBadge = mode == MODE_PICK_BADGE_AVATAR
            val result = DecorativeComplicationStorage.copyImageFromUri(
                context = this,
                uri = uri,
                instanceId = instanceId,
                isBadgeAvatar = isBadge
            )
            result.onSuccess { savedPath ->
                if (isBadge) {
                    ComplicationDataHub.setTextNameBadgeImage(instanceId, savedPath)
                } else {
                    ComplicationDataHub.setPhotoComplicationImage(instanceId, savedPath)
                }
            }.onFailure { err ->
                Toast.makeText(
                    this,
                    err.message ?: "Unable to load selected image",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
        finish()
    }

    private val openFontDocumentLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null && instanceId.isNotBlank()) {
            val result = DecorativeComplicationStorage.importCustomFontFromUri(
                context = this,
                uri = uri,
                instanceId = instanceId
            )
            result.onSuccess { info ->
                ComplicationDataHub.setTextNameCustomFont(
                    instanceId = instanceId,
                    fontPath = info.path,
                    fontName = info.displayName
                )
            }.onFailure { err ->
                val msg = err.message ?: "Invalid or corrupt font file"
                ComplicationDataHub.reportCustomFontImportError(instanceId, msg)
                Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
            }
        }
        finish()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        mode = intent.getStringExtra(EXTRA_MODE).orEmpty().ifBlank { MODE_PICK_PHOTO }
        instanceId = intent.getStringExtra(EXTRA_INSTANCE_ID).orEmpty()
        if (instanceId.isBlank()) {
            finish()
            return
        }
        runCatching {
            when (mode) {
                MODE_IMPORT_FONT -> {
                    openFontDocumentLauncher.launch(FONT_MIME_TYPES)
                }
                else -> {
                    pickVisualMediaLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                }
            }
        }.onFailure {
            Toast.makeText(this, "Unable to open system picker", Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    override fun finish() {
        super.finish()
        @Suppress("DEPRECATION")
        overridePendingTransition(0, 0)
    }

    companion object {
        const val EXTRA_MODE = "extra_mode"
        const val EXTRA_INSTANCE_ID = "extra_instance_id"
        const val MODE_PICK_PHOTO = "pick_photo"
        const val MODE_PICK_BADGE_AVATAR = "pick_badge_avatar"
        const val MODE_IMPORT_FONT = "import_font"

        val FONT_MIME_TYPES = arrayOf(
            "font/ttf",
            "font/otf",
            "application/x-font-ttf",
            "application/x-font-otf",
            "application/octet-stream",
            "*/*"
        )

        fun launchPickPhoto(context: Context, instanceId: String) {
            startInternal(context, MODE_PICK_PHOTO, instanceId)
        }

        fun launchPickBadgeAvatar(context: Context, instanceId: String) {
            startInternal(context, MODE_PICK_BADGE_AVATAR, instanceId)
        }

        fun launchImportFont(context: Context, instanceId: String) {
            startInternal(context, MODE_IMPORT_FONT, instanceId)
        }

        private fun startInternal(context: Context, mode: String, instanceId: String) {
            val intent = Intent(context, ComplicationMediaPickerActivity::class.java).apply {
                putExtra(EXTRA_MODE, mode)
                putExtra(EXTRA_INSTANCE_ID, instanceId)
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
