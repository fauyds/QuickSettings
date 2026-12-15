package com.example.service

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat

/**
 * Translucent runtime permission prompt activity used when requesting `RECORD_AUDIO`
 * for the live output-mix Audio Visualizer from the overlay or settings sheet.
 */
class VisualizerPermissionPromptActivity : ComponentActivity() {

    private val audioPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        AudioVisualizerCaptureEngine.onSystemPermissionResult(this)
        if (!isGranted) {
            Toast.makeText(
                this,
                "Audio permission is needed for live visualizer",
                Toast.LENGTH_SHORT
            ).show()
        }
        finish()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val granted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            AudioVisualizerCaptureEngine.onSystemPermissionResult(this)
            finish()
        } else {
            runCatching {
                audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }.onFailure {
                finish()
            }
        }
    }

    override fun finish() {
        super.finish()
        @Suppress("DEPRECATION")
        overridePendingTransition(0, 0)
    }

    companion object {
        fun start(context: Context) {
            val intent = Intent(context, VisualizerPermissionPromptActivity::class.java).apply {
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
