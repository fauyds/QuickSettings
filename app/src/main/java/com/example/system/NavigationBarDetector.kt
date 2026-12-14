package com.example.system

import android.content.Context
import android.graphics.Point
import android.os.Build
import android.provider.Settings
import android.view.KeyCharacterMap
import android.view.KeyEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowManager
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.systemBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

/**
 * Android Navigation Bar Modes.
 */
enum class NavigationBarMode(val label: String) {
    /** Modern full gesture navigation (single gesture pill / no buttons). */
    GESTURE("Gesture Navigation"),
    /** Traditional 3-button navigation (Back, Home, Recents). */
    THREE_BUTTON("3-Button Navigation"),
    /** 2-button navigation (pill + back button). */
    TWO_BUTTON("2-Button Navigation"),
    /** Hardware physical keys (no on-screen navigation bar). */
    PHYSICAL_KEYS("Hardware Keys"),
    /** Unknown / undetected navigation mode. */
    UNKNOWN("Unknown")
}

/**
 * Diagnostic and layout information about the device's navigation bar.
 */
data class NavigationBarInfo(
    val isPresent: Boolean,
    val mode: NavigationBarMode,
    val heightPx: Int,
    val heightDp: Float,
    val gestureInsetPx: Int,
    val gestureInsetDp: Float,
    val recommendedClearanceDp: Float
)

/**
 * Navigation Bar Detector.
 *
 * Reliably detects the presence, mode (Gesture vs 3-Button vs 2-Button vs Hardware keys),
 * and dimensions of the Android navigation bar across all Android versions, window types,
 * Compose Popups, and accessibility overlay services.
 */
object NavigationBarDetector {

    private const val GESTURE_MODE_SETTING_VAL = 2
    private const val TWO_BUTTON_MODE_SETTING_VAL = 1
    private const val THREE_BUTTON_MODE_SETTING_VAL = 0

    // Calibrated clearances (in DP) for comfortable category container thickness and safe gesture breathing room
    const val MIN_GESTURE_CLEARANCE_DP = 26f
    const val MIN_THREE_BUTTON_CLEARANCE_DP = 48f
    const val MIN_DEFAULT_CLEARANCE_DP = 28f
    const val ELEVATION_BUFFER_DP = 8f

    /**
     * Detects navigation bar information using all available system signals.
     */
    fun detect(
        context: Context,
        view: View? = null,
        composeNavBottomDp: Float = 0f,
        composeSysBottomDp: Float = 0f,
        composeSafeBottomDp: Float = 0f
    ): NavigationBarInfo {
        val density = context.resources.displayMetrics.density.coerceAtLeast(1f)

        // 1. Check system settings for navigation mode (Settings.Secure.navigation_mode)
        val modeSetting = try {
            Settings.Secure.getInt(context.contentResolver, "navigation_mode", -1)
        } catch (_: Throwable) {
            -1
        }

        // 2. Hardware keys check
        val hasPermanentMenuKey = try {
            ViewConfiguration.get(context).hasPermanentMenuKey()
        } catch (_: Throwable) {
            false
        }
        val hasBackKey = try {
            KeyCharacterMap.deviceHasKey(KeyEvent.KEYCODE_BACK)
        } catch (_: Throwable) {
            false
        }
        val hasHomeKey = try {
            KeyCharacterMap.deviceHasKey(KeyEvent.KEYCODE_HOME)
        } catch (_: Throwable) {
            false
        }
        val hasHardwareKeys = hasPermanentMenuKey && hasBackKey && hasHomeKey

        // 3. System framework boolean config_showNavigationBar
        val configShowNavBar = try {
            val resId = context.resources.getIdentifier("config_showNavigationBar", "bool", "android")
            if (resId > 0) context.resources.getBoolean(resId) else null
        } catch (_: Throwable) {
            null
        }

        // 4. WindowMetrics navigation bar insets (API 30+)
        var metricsNavHeightPx = 0
        var metricsGestureInsetPx = 0
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                val wm = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
                val currentMetrics = wm?.currentWindowMetrics
                val insets = currentMetrics?.windowInsets
                val navInsets = insets?.getInsetsIgnoringVisibility(android.view.WindowInsets.Type.navigationBars())
                val gestureInsets = insets?.getInsets(android.view.WindowInsets.Type.mandatorySystemGestures())
                metricsNavHeightPx = navInsets?.bottom ?: 0
                metricsGestureInsetPx = gestureInsets?.bottom ?: 0
            } catch (_: Throwable) {}
        }

        // 5. ViewCompat root window insets
        var viewNavHeightPx = 0
        var viewGestureInsetPx = 0
        if (view != null) {
            try {
                val root = view.rootView ?: view
                val insets = ViewCompat.getRootWindowInsets(root)
                val nav = insets?.getInsets(WindowInsetsCompat.Type.navigationBars())?.bottom ?: 0
                val sys = insets?.getInsets(WindowInsetsCompat.Type.systemBars())?.bottom ?: 0
                viewNavHeightPx = maxOf(nav, sys)
                viewGestureInsetPx = insets?.getInsets(WindowInsetsCompat.Type.mandatorySystemGestures())?.bottom ?: 0
            } catch (_: Throwable) {}
        }

        // 6. Framework resource dimensions (navigation_bar_height)
        val resourceNavHeightPx = try {
            val resId = context.resources.getIdentifier("navigation_bar_height", "dimen", "android")
            if (resId > 0) context.resources.getDimensionPixelSize(resId) else 0
        } catch (_: Throwable) {
            0
        }

        // 7. Display real vs visible difference fallback
        var displayDiffPx = 0
        try {
            val wm = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
            val display = wm?.defaultDisplay
            if (display != null) {
                val realSize = Point()
                val appSize = Point()
                display.getRealSize(realSize)
                display.getSize(appSize)
                if (realSize.y > appSize.y) {
                    displayDiffPx = realSize.y - appSize.y
                }
            }
        } catch (_: Throwable) {}

        // Combine pixel heights
        val composeNavBottomPx = (composeNavBottomDp * density).toInt()
        val composeSysBottomPx = (composeSysBottomDp * density).toInt()
        val composeSafeBottomPx = (composeSafeBottomDp * density).toInt()

        val rawHeightPx = maxOf(
            metricsNavHeightPx,
            viewNavHeightPx,
            resourceNavHeightPx,
            displayDiffPx,
            composeNavBottomPx,
            composeSysBottomPx,
            composeSafeBottomPx
        )
        val rawGestureInsetPx = maxOf(metricsGestureInsetPx, viewGestureInsetPx)

        // Resolve mode
        val resolvedMode = when {
            modeSetting == GESTURE_MODE_SETTING_VAL -> NavigationBarMode.GESTURE
            modeSetting == THREE_BUTTON_MODE_SETTING_VAL -> NavigationBarMode.THREE_BUTTON
            modeSetting == TWO_BUTTON_MODE_SETTING_VAL -> NavigationBarMode.TWO_BUTTON
            hasHardwareKeys && (configShowNavBar == false || rawHeightPx == 0) -> NavigationBarMode.PHYSICAL_KEYS
            rawHeightPx > 0 -> {
                val hDp = rawHeightPx / density
                if (hDp <= 32f) NavigationBarMode.GESTURE else NavigationBarMode.THREE_BUTTON
            }
            configShowNavBar == false -> NavigationBarMode.PHYSICAL_KEYS
            else -> NavigationBarMode.UNKNOWN
        }

        val isPresent = when {
            configShowNavBar == false && hasHardwareKeys -> false
            resolvedMode == NavigationBarMode.PHYSICAL_KEYS -> false
            rawHeightPx > 0 -> true
            configShowNavBar == true -> true
            else -> true
        }

        val heightPx = if (isPresent) rawHeightPx else 0
        val heightDp = heightPx / density
        val gestureInsetDp = rawGestureInsetPx / density

        // Compute recommended clearance to raise content well above navigation bar
        val baseClearanceDp = when (resolvedMode) {
            NavigationBarMode.GESTURE -> maxOf(heightDp, MIN_GESTURE_CLEARANCE_DP)
            NavigationBarMode.THREE_BUTTON, NavigationBarMode.TWO_BUTTON -> maxOf(heightDp, MIN_THREE_BUTTON_CLEARANCE_DP)
            NavigationBarMode.PHYSICAL_KEYS -> 16f
            NavigationBarMode.UNKNOWN -> maxOf(heightDp, MIN_DEFAULT_CLEARANCE_DP)
        }
        val recommendedClearanceDp = baseClearanceDp + ELEVATION_BUFFER_DP

        return NavigationBarInfo(
            isPresent = isPresent,
            mode = resolvedMode,
            heightPx = heightPx,
            heightDp = heightDp,
            gestureInsetPx = rawGestureInsetPx,
            gestureInsetDp = gestureInsetDp,
            recommendedClearanceDp = recommendedClearanceDp
        )
    }
}

/**
 * Remembers active [NavigationBarInfo] using [NavigationBarDetector].
 */
@Composable
fun rememberNavigationBarInfo(): NavigationBarInfo {
    val context = LocalContext.current
    val view = LocalView.current
    val composeNavBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val composeSysBottom = WindowInsets.systemBars.asPaddingValues().calculateBottomPadding()
    val composeSafeBottom = WindowInsets.safeDrawing.asPaddingValues().calculateBottomPadding()

    return remember(context, view, composeNavBottom, composeSysBottom, composeSafeBottom) {
        NavigationBarDetector.detect(
            context = context,
            view = view,
            composeNavBottomDp = composeNavBottom.value,
            composeSysBottomDp = composeSysBottom.value,
            composeSafeBottomDp = composeSafeBottom.value
        )
    }
}

/**
 * Returns elevated safe bottom padding guaranteed to raise bottom sheet controls
 * well above any detected navigation bar or gesture pill.
 */
@Composable
fun rememberSafeNavigationBarBottomPadding(extraElevationDp: Dp = 0.dp): Dp {
    val info = rememberNavigationBarInfo()
    return remember(info, extraElevationDp) {
        (info.recommendedClearanceDp.dp + extraElevationDp).coerceAtLeast(30.dp)
    }
}
