package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.GlassBackdropMode
import com.example.data.PanelPreferences
import com.example.data.ThemeMode
import com.example.service.QuickPanelAccessibilityService
import com.example.ui.overlay.computeWindowBlurBehindRadiusPx
import com.example.ui.overlay.isAndroid16FrostedGlassSupported
import com.example.ui.overlay.isCrossWindowBlurSupported
import com.example.ui.overlay.isRuntimeShaderRefractionSupported
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30])
class OverlayPerformanceGuardTest {

    @Test
    fun `content change throttle skips rapid SystemUI bursts within interval and allows first or elapsed events`() {
        assertTrue(QuickPanelAccessibilityService.shouldProcessAccessibilityContentEvent(nowMs = 1000L, lastProcessedMs = 0L))
        assertFalse(QuickPanelAccessibilityService.shouldProcessAccessibilityContentEvent(nowMs = 1020L, lastProcessedMs = 1000L))
        assertFalse(QuickPanelAccessibilityService.shouldProcessAccessibilityContentEvent(nowMs = 1044L, lastProcessedMs = 1000L))
        assertTrue(QuickPanelAccessibilityService.shouldProcessAccessibilityContentEvent(nowMs = 1045L, lastProcessedMs = 1000L))
    }

    @Test
    fun `android 11 disables API 31 cross-window blur, API 33 runtime shader refraction, and API 36 frosted glass`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertFalse(isCrossWindowBlurSupported(context))
        assertFalse(isRuntimeShaderRefractionSupported())
        assertFalse(isAndroid16FrostedGlassSupported())
        assertEquals(
            0,
            computeWindowBlurBehindRadiusPx(enabled = false, density = 1.75f, fraction = 1f)
        )
    }

    @Test
    fun `android 11 balanced dark configuration persists cleanly without unsupported blur flags`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.getSharedPreferences(PanelPreferences.PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
        PanelPreferences.init(context, forceRefresh = true)

        PanelPreferences.setThemeMode(context, ThemeMode.DARK)
        PanelPreferences.setGlassBackdropMode(context, GlassBackdropMode.OFF)
        PanelPreferences.setEnableContainerBlur(context, false)
        PanelPreferences.setGlassPerformanceMode(context, true)
        PanelPreferences.setDisablePanelAnimations(context, false)
        PanelPreferences.init(context, forceRefresh = true)

        assertEquals(ThemeMode.DARK, PanelPreferences.themeMode.value)
        assertEquals(GlassBackdropMode.OFF, PanelPreferences.glassBackdropMode.value)
        assertFalse(PanelPreferences.enableContainerBlur.value)
        assertTrue(PanelPreferences.glassPerformanceMode.value)
        assertFalse(PanelPreferences.disablePanelAnimations.value)
    }
}
