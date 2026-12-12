package com.example.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.ui.graphics.vector.ImageVector

enum class TileCategory(val title: String) {
    CONNECTIVITY("Connectivity"),
    HARDWARE("Hardware & Device"),
    AUDIO_DISPLAY("Sound & Screen"),
    SYSTEM("System & Modes"),
    EXTERNAL("Third-Party Tiles"),
    THIRD_PARTY("Third-Party Tiles"),
    COMPLICATION("Complications"),
    WIDGET("App Widgets");

    companion object {
        fun fromString(name: String?): TileCategory {
            if (name == null) return SYSTEM
            return try {
                valueOf(name.uppercase())
            } catch (e: Exception) {
                when {
                    name.contains("widget", ignoreCase = true) -> WIDGET
                    name.contains("third", ignoreCase = true) || name.contains("external", ignoreCase = true) -> THIRD_PARTY
                    else -> SYSTEM
                }
            }
        }
    }
}

val TileCategory.icon: ImageVector
    get() = when (this) {
        TileCategory.CONNECTIVITY -> Icons.Default.Wifi
        TileCategory.HARDWARE -> Icons.Default.Smartphone
        TileCategory.AUDIO_DISPLAY -> Icons.Default.VolumeUp
        TileCategory.SYSTEM -> Icons.Default.Tune
        TileCategory.EXTERNAL,
        TileCategory.THIRD_PARTY -> Icons.Default.Apps
        TileCategory.COMPLICATION -> Icons.Filled.AutoAwesome
        TileCategory.WIDGET -> Icons.Default.Widgets
    }
