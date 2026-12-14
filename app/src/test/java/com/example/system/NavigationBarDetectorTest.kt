package com.example.system

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class NavigationBarDetectorTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
    }

    @Test
    fun detect_returnsValidInfoWithElevatedSafeClearance() {
        val info = NavigationBarDetector.detect(context)

        assertNotNull(info)
        assertNotNull(info.mode)
        assertTrue(
            "Recommended clearance (${info.recommendedClearanceDp}dp) must be at least 26dp to raise content safely above navigation bar",
            info.recommendedClearanceDp >= 26f
        )
    }

    @Test
    fun detect_withComposeInsets_incorporatesHeightAndElevatesClearance() {
        // Simulating a 48dp 3-button navigation bar inset
        val info = NavigationBarDetector.detect(
            context = context,
            composeNavBottomDp = 48f
        )

        assertTrue("Height in dp should be at least 48dp", info.heightDp >= 48f)
        assertTrue(
            "Recommended clearance (${info.recommendedClearanceDp}dp) should be >= 48dp + 8dp buffer",
            info.recommendedClearanceDp >= 56f
        )
    }

    @Test
    fun detect_withGestureInsets_elevatesClearanceAppropriately() {
        // Simulating a 24dp gesture navigation bar inset
        val info = NavigationBarDetector.detect(
            context = context,
            composeNavBottomDp = 24f
        )

        assertTrue(
            "Recommended clearance (${info.recommendedClearanceDp}dp) should be at least MIN_GESTURE_CLEARANCE_DP + buffer",
            info.recommendedClearanceDp >= (NavigationBarDetector.MIN_GESTURE_CLEARANCE_DP + NavigationBarDetector.ELEVATION_BUFFER_DP)
        )
    }
}
