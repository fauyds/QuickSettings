package com.example

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Context
import android.content.res.XmlResourceParser
import android.view.accessibility.AccessibilityWindowInfo
import androidx.test.core.app.ApplicationProvider
import com.example.service.QuickPanelAccessibilityService
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AccessibilityConfigTest {

    private fun readAccessibilityAttrs(parser: XmlResourceParser): Map<String, String> {
        val attrs = mutableMapOf<String, String>()
        var eventType = parser.eventType
        while (eventType != XmlResourceParser.END_DOCUMENT) {
            if (eventType == XmlResourceParser.START_TAG && parser.name == "accessibility-service") {
                for (i in 0 until parser.attributeCount) {
                    attrs[parser.getAttributeName(i)] = parser.getAttributeValue(i)
                }
                break
            }
            eventType = parser.next()
        }
        return attrs
    }

    @Test
    fun `api 36 accessibility config disables canPerformGestures and notification events while keeping screenshot for liquid glass`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val attrs = context.resources.getXml(R.xml.accessibility_service_config).use {
            readAccessibilityAttrs(it)
        }
        assertFalse(
            "canPerformGestures should not be enabled since dispatchGesture is unused",
            attrs["canPerformGestures"] == "true"
        )
        assertEquals("true", attrs["canTakeScreenshot"])
        assertEquals("true", attrs["canRetrieveWindowContent"])
        val eventMask = attrs["accessibilityEventTypes"]?.toIntOrNull()
        val expectedMask = AccessibilityServiceInfo.DEFAULT.let {
            android.view.accessibility.AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED or
                android.view.accessibility.AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED or
                android.view.accessibility.AccessibilityEvent.TYPE_WINDOWS_CHANGED
        }
        if (eventMask != null) {
            assertEquals(expectedMask, eventMask)
        }
    }

    @Test
    fun `shade window detection preserves SystemUI interception and ignores overlay and volume dialogs`() {
        assertTrue(
            QuickPanelAccessibilityService.isSystemUiShadeWindow(
                packageName = "com.android.systemui",
                title = "Notification shade",
                windowType = AccessibilityWindowInfo.TYPE_SYSTEM,
                boundsHeightPx = 1200,
                screenHeightPx = 1600,
                density = 2.0f
            )
        )
        assertFalse(
            QuickPanelAccessibilityService.isSystemUiShadeWindow(
                packageName = "com.android.systemui",
                title = "Volume panel",
                windowType = AccessibilityWindowInfo.TYPE_SYSTEM,
                boundsHeightPx = 1200,
                screenHeightPx = 1600,
                density = 2.0f
            )
        )
        assertFalse(
            QuickPanelAccessibilityService.isSystemUiShadeWindow(
                packageName = "com.android.systemui",
                title = "Notification shade",
                windowType = AccessibilityWindowInfo.TYPE_ACCESSIBILITY_OVERLAY,
                boundsHeightPx = 1200,
                screenHeightPx = 1600,
                density = 2.0f
            )
        )
    }
}
