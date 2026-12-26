package com.example.service

import android.content.Context
import android.os.Build
import android.util.DisplayMetrics
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import com.example.data.PanelPreferences

/**
 * Configures overlay window layout params and view flags on legacy Android versions
 * (Android 11 / API 30 and lower) so the Quick Settings overlay sits directly over
 * both the navigation bar and status bar without inset cropping.
 */
object LegacyOverlayWindowHelper {

    /**
     * Returns true ONLY on Android 11 (API 30) and lower.
     */
    fun isLegacyOverlayOverSystemBarsSupported(sdkInt: Int = Build.VERSION.SDK_INT): Boolean {
        return sdkInt <= Build.VERSION_CODES.R
    }

    /**
     * Returns true when the legacy overlay-over-system-bars feature is enabled AND
     * running on Android 11 or lower.
     */
    fun shouldApplyLegacyOverlayOverSystemBars(
        enabled: Boolean = PanelPreferences.legacyOverlayOverSystemBars.value,
        sdkInt: Int = Build.VERSION.SDK_INT
    ): Boolean {
        return enabled && isLegacyOverlayOverSystemBarsSupported(sdkInt)
    }

    /**
     * Applies full-screen edge-to-edge WindowManager.LayoutParams flags, inset overrides,
     * and physical display dimensions on Android 11 and lower when enabled.
     */
    fun applyLegacyOverlayWindowParams(
        context: Context,
        params: WindowManager.LayoutParams,
        windowManager: WindowManager?,
        enabled: Boolean = PanelPreferences.legacyOverlayOverSystemBars.value,
        sdkInt: Int = Build.VERSION.SDK_INT
    ) {
        if (!shouldApplyLegacyOverlayOverSystemBars(enabled, sdkInt)) {
            return
        }

        @Suppress("DEPRECATION")
        val legacyFullscreenFlags =
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_INSET_DECOR or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS or
                WindowManager.LayoutParams.FLAG_FULLSCREEN

        params.flags = params.flags or legacyFullscreenFlags
        params.gravity = Gravity.TOP or Gravity.START
        params.x = 0
        params.y = 0

        if (sdkInt >= Build.VERSION_CODES.R && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            params.fitInsetsTypes = 0
            params.fitInsetsSides = 0
            params.isFitInsetsIgnoringVisibility = true
            params.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        } else if (sdkInt >= Build.VERSION_CODES.P && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            params.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }

        val (realWidth, realHeight) = resolveRealDisplaySize(context, windowManager)
        if (realWidth > 0 && realHeight > 0) {
            params.width = realWidth
            params.height = realHeight
        }
    }

    /**
     * Applies root overlay View flags so Android 11 and lower lay out the overlay
     * directly over the status bar and navigation bar without applying decor padding.
     */
    fun applyLegacyOverlayViewFlags(
        view: View,
        enabled: Boolean = PanelPreferences.legacyOverlayOverSystemBars.value,
        sdkInt: Int = Build.VERSION.SDK_INT
    ) {
        if (!shouldApplyLegacyOverlayOverSystemBars(enabled, sdkInt)) {
            return
        }
        view.fitsSystemWindows = false
        view.setOnApplyWindowInsetsListener { _, insets -> insets }
        @Suppress("DEPRECATION")
        view.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
                View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
            )
    }

    private fun resolveRealDisplaySize(
        context: Context,
        windowManager: WindowManager?
    ): Pair<Int, Int> {
        val wm = windowManager ?: context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
        if (wm != null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val bounds = runCatching { wm.maximumWindowMetrics.bounds }.getOrNull()
                if (bounds != null && bounds.width() > 0 && bounds.height() > 0) {
                    return bounds.width() to bounds.height()
                }
            }
            @Suppress("DEPRECATION")
            val dm = DisplayMetrics()
            @Suppress("DEPRECATION")
            val ok = runCatching {
                wm.defaultDisplay?.getRealMetrics(dm)
                dm.widthPixels > 0 && dm.heightPixels > 0
            }.getOrDefault(false)
            if (ok) {
                return dm.widthPixels to dm.heightPixels
            }
        }
        val fallbackDm = context.resources.displayMetrics
        return fallbackDm.widthPixels to fallbackDm.heightPixels
    }
}
