package com.example.service

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import com.example.system.ComplicationDataHub
import com.example.system.ComplicationMicroWindowType
import com.example.system.DecorativeComplicationStorage
import com.example.ui.overlay.QsExpansionStage

/**
 * Snapshot of the Quick Settings overlay UI state captured immediately before hiding the QS panel
 * to open a system image or font picker, so the panel can be restored to the exact same state
 * after the user finishes picking or cancels.
 */
data class MediaPickerPanelRestoreState(
    val reopenEditMode: Boolean,
    val reopenQqsEditorMode: Boolean,
    val reopenCustomizeTileId: String?,
    val reopenMicroWindowType: ComplicationMicroWindowType?,
    val reopenMicroWindowTileId: String?
)

/**
 * In-process state bridge tracking the active Quick Settings panel UI state and pending restore
 * snapshot across the hide -> system picker -> reopen lifecycle of [ComplicationMediaPickerActivity].
 */
object ComplicationMediaPickerBridge {
    @Volatile
    private var liveIsEditingTiles: Boolean = false

    @Volatile
    private var liveIsQqsEditorMode: Boolean = false

    @Volatile
    private var liveCustomizeTileId: String? = null

    @Volatile
    private var pendingPanelRestore: MediaPickerPanelRestoreState? = null

    @Volatile
    private var pendingEditStudioRestore: MediaPickerPanelRestoreState? = null

    fun updatePanelEditMode(isEditingTiles: Boolean) {
        liveIsEditingTiles = isEditingTiles
        if (!isEditingTiles) {
            liveIsQqsEditorMode = false
            liveCustomizeTileId = null
        }
    }

    fun updateEditStudioState(isQqsEditorMode: Boolean, customizeTileId: String?) {
        liveIsQqsEditorMode = isQqsEditorMode
        liveCustomizeTileId = customizeTileId
    }

    fun captureAndRequestReopen(
        microWindowType: ComplicationMicroWindowType? = ComplicationDataHub.activeMicroWindow.value,
        microWindowTileId: String? = ComplicationDataHub.activeMicroWindowTileId.value
    ): MediaPickerPanelRestoreState {
        val snapshot = MediaPickerPanelRestoreState(
            reopenEditMode = liveIsEditingTiles,
            reopenQqsEditorMode = liveIsEditingTiles && liveIsQqsEditorMode,
            reopenCustomizeTileId = if (liveIsEditingTiles) liveCustomizeTileId else null,
            reopenMicroWindowType = microWindowType,
            reopenMicroWindowTileId = microWindowTileId
        )
        pendingPanelRestore = snapshot
        pendingEditStudioRestore = if (snapshot.reopenEditMode) snapshot else null
        return snapshot
    }

    fun consumePendingPanelRestore(): MediaPickerPanelRestoreState? {
        val snapshot = pendingPanelRestore
        pendingPanelRestore = null
        return snapshot
    }

    fun consumePendingEditStudioRestore(): MediaPickerPanelRestoreState? {
        val snapshot = pendingEditStudioRestore
        pendingEditStudioRestore = null
        return snapshot
    }

    fun clearPendingRestore() {
        pendingPanelRestore = null
        pendingEditStudioRestore = null
    }

    fun resetForTest() {
        liveIsEditingTiles = false
        liveIsQqsEditorMode = false
        liveCustomizeTileId = null
        pendingPanelRestore = null
        pendingEditStudioRestore = null
    }
}

/**
 * Lightweight translucent Activity used when picking an image (`PickVisualMedia`) or importing a
 * custom `.ttf`/`.otf` font (`OpenDocument`) from inside the Quick Settings Overlay Service.
 * Automatically hides the Quick Settings overlay while the system picker is open and restores the
 * QS overlay in the exact same state (expansion stage, Edit Mode, QQS/QS mode, customizer, and
 * active complication sheet) once the user chooses a file or cancels.
 */
class ComplicationMediaPickerActivity : ComponentActivity() {

    private var mode: String = MODE_PICK_PHOTO
    private var instanceId: String = ""
    private var reopenOverlayOnFinish: Boolean = false
    private var reopenSource: String? = null
    private var reopenStage: QsExpansionStage = QsExpansionStage.FULL_QS
    private var hasScheduledReopen: Boolean = false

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
        finishAndRestoreOverlay()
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
        finishAndRestoreOverlay()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        mode = intent.getStringExtra(EXTRA_MODE).orEmpty().ifBlank { MODE_PICK_PHOTO }
        instanceId = intent.getStringExtra(EXTRA_INSTANCE_ID).orEmpty()
        reopenOverlayOnFinish = intent.getBooleanExtra(EXTRA_REOPEN_PANEL, false)
        reopenSource = intent.getStringExtra(EXTRA_REOPEN_SOURCE)
        reopenStage = parseReopenStage(intent.getStringExtra(EXTRA_REOPEN_STAGE))
        if (savedInstanceState != null) {
            return
        }
        if (instanceId.isBlank()) {
            finishAndRestoreOverlay()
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
        if (reopenOverlayOnFinish && !hasScheduledReopen) {
            scheduleOverlayReopen()
        }
        finish()
    }

    private fun scheduleOverlayReopen() {
        hasScheduledReopen = true
        val targetSource = reopenSource
        val targetStage = reopenStage
        Handler(Looper.getMainLooper()).postDelayed({
            when (targetSource) {
                SOURCE_OVERLAY_SERVICE -> {
                    QuickSettingsOverlayService.instance?.showOverlayPanel(targetStage)
                        ?: if (QuickPanelAccessibilityService.isRunning) {
                            QuickPanelAccessibilityService.showCustomPanel(targetStage)
                        } else Unit
                }
                SOURCE_ACCESSIBILITY -> {
                    if (QuickPanelAccessibilityService.isRunning) {
                        QuickPanelAccessibilityService.showCustomPanel(targetStage)
                    } else {
                        QuickSettingsOverlayService.instance?.showOverlayPanel(targetStage)
                    }
                }
                else -> {
                    if (QuickPanelAccessibilityService.isRunning) {
                        QuickPanelAccessibilityService.showCustomPanel(targetStage)
                    } else {
                        QuickSettingsOverlayService.instance?.showOverlayPanel(targetStage)
                    }
                }
            }
        }, 220L)
    }

    override fun finish() {
        super.finish()
        @Suppress("DEPRECATION")
        overridePendingTransition(0, 0)
    }

    companion object {
        const val EXTRA_MODE = "extra_mode"
        const val EXTRA_INSTANCE_ID = "extra_instance_id"
        const val EXTRA_REOPEN_PANEL = "extra_reopen_panel"
        const val EXTRA_REOPEN_SOURCE = "extra_reopen_source"
        const val EXTRA_REOPEN_STAGE = "extra_reopen_stage"
        const val SOURCE_ACCESSIBILITY = "accessibility"
        const val SOURCE_OVERLAY_SERVICE = "overlay_service"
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

        fun isOverlayCurrentlyShowing(): Boolean {
            return QuickPanelAccessibilityService.instance?.isPanelShowing == true ||
                QuickSettingsOverlayService.instance?.isPanelShowing == true
        }

        private fun parseReopenStage(raw: String?): QsExpansionStage {
            val parsed = raw?.let { name ->
                runCatching { QsExpansionStage.valueOf(name) }.getOrNull()
            }
            return when (parsed) {
                QsExpansionStage.QQS -> QsExpansionStage.QQS
                else -> QsExpansionStage.FULL_QS
            }
        }

        private data class HideOverlayResult(
            val reopen: Boolean,
            val source: String?,
            val stage: QsExpansionStage
        )

        private fun hideOverlayIfShowingAndCaptureState(): HideOverlayResult {
            val accService = QuickPanelAccessibilityService.instance
            val overlayService = QuickSettingsOverlayService.instance
            val accShowing = accService?.isPanelShowing == true
            val svcShowing = overlayService?.isPanelShowing == true
            val reopen = accShowing || svcShowing
            val source = when {
                accShowing -> SOURCE_ACCESSIBILITY
                svcShowing -> SOURCE_OVERLAY_SERVICE
                else -> null
            }
            val currentStage = when {
                accShowing -> accService?.currentExpansionStage
                svcShowing -> overlayService?.currentExpansionStage
                else -> null
            }.let { stage ->
                if (stage == QsExpansionStage.QQS) QsExpansionStage.QQS else QsExpansionStage.FULL_QS
            }

            if (reopen) {
                // Capture live Edit Mode, QQS/QS tab, active customizer, and active micro-window
                // BEFORE hiding the overlay destroys the Compose tree and closes micro-windows.
                ComplicationMediaPickerBridge.captureAndRequestReopen()
            }
            if (accShowing) {
                QuickPanelAccessibilityService.hideCustomPanel()
            }
            if (svcShowing) {
                overlayService?.hideOverlayPanelSmoothly()
            }
            return HideOverlayResult(reopen = reopen, source = source, stage = currentStage)
        }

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
            val hideResult = hideOverlayIfShowingAndCaptureState()
            val intent = Intent(context, ComplicationMediaPickerActivity::class.java).apply {
                putExtra(EXTRA_MODE, mode)
                putExtra(EXTRA_INSTANCE_ID, instanceId)
                putExtra(EXTRA_REOPEN_PANEL, hideResult.reopen)
                if (hideResult.source != null) {
                    putExtra(EXTRA_REOPEN_SOURCE, hideResult.source)
                }
                putExtra(EXTRA_REOPEN_STAGE, hideResult.stage.name)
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
