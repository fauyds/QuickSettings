package com.example.ui.overlay

import android.content.Context
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SignalCellularAlt
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.data.PanelPreferences
import com.example.model.QsTileModel
import com.example.model.TileCategory
import com.example.model.TileIconBgStyle
import com.example.model.TileInsideIconPosition
import com.example.model.TileInsideLabelPosition
import com.example.model.TileState
import com.example.ui.theme.QuickPanelTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class DisabledTileIconBackdropTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun lightModeDisabledIconBackdropIsSubtlyDarkerAndKeepsForegroundTint() {
        val lightInactiveFg = Color(0xFF1E293B)
        val gradientStart = Color(0xFF1A73E8)
        val gradientEnd = Color(0xFF9333EA)

        TileIconBgStyle.entries.forEach { style ->
            val resolvedTint = resolveTileIconBgForegroundTint(
                iconBgEnabled = true,
                iconBgStyle = style,
                baseFgColor = lightInactiveFg,
                gradientStart = gradientStart,
                gradientEnd = gradientEnd,
                isDark = false,
                isActive = false
            )
            assertEquals(
                "Light mode disabled icon tint should stay dark ($style)",
                lightInactiveFg,
                resolvedTint
            )
        }

        // Solid styles in light mode disabled should apply subtle black tint over tile surface
        assertEquals(
            Color.Black.copy(alpha = 0.08f),
            resolveTileIconBackdropSolidColor(TileIconBgStyle.SOFT_TINTED, lightInactiveFg, isDark = false, isActive = false)
        )
        assertEquals(
            Color.Black.copy(alpha = 0.11f),
            resolveTileIconBackdropSolidColor(TileIconBgStyle.FILLED, lightInactiveFg, isDark = false, isActive = false)
        )
        assertEquals(
            Color.Black.copy(alpha = 0.07f),
            resolveTileIconBackdropSolidColor(TileIconBgStyle.OUTLINED, lightInactiveFg, isDark = false, isActive = false)
        )
        assertEquals(
            Color.Black.copy(alpha = 0.09f),
            resolveTileIconBackdropSolidColor(TileIconBgStyle.TONAL_RING, lightInactiveFg, isDark = false, isActive = false)
        )

        // Gradient styles in light mode disabled should also darken gently instead of using bright active colors
        assertEquals(
            listOf(Color.Black.copy(alpha = 0.10f), Color.Black.copy(alpha = 0.05f)),
            resolveTileIconBackdropGradientStops(
                TileIconBgStyle.GLASS,
                lightInactiveFg,
                gradientStart,
                gradientEnd,
                isDark = false,
                isActive = false
            )
        )
        assertEquals(
            listOf(Color.Black.copy(alpha = 0.12f), Color.Black.copy(alpha = 0.06f)),
            resolveTileIconBackdropGradientStops(
                TileIconBgStyle.GRADIENT,
                lightInactiveFg,
                gradientStart,
                gradientEnd,
                isDark = false,
                isActive = false
            )
        )
    }

    @Test
    fun darkModeDisabledIconBackdropRemainsTotallyIntact() {
        val darkInactiveFg = Color.White.copy(alpha = 0.90f)
        val gradientStart = Color(0xFF8AB4F8)
        val gradientEnd = Color(0xFFC58AF9)

        TileIconBgStyle.entries.forEach { style ->
            val resolvedTint = resolveTileIconBgForegroundTint(
                iconBgEnabled = true,
                iconBgStyle = style,
                baseFgColor = darkInactiveFg,
                gradientStart = gradientStart,
                gradientEnd = gradientEnd,
                isDark = true,
                isActive = false
            )
            assertEquals(
                "Dark mode disabled icon tint must stay unchanged ($style)",
                darkInactiveFg,
                resolvedTint
            )
        }

        assertEquals(
            Color.Black.copy(alpha = 0.30f),
            resolveTileIconBackdropSolidColor(TileIconBgStyle.SOFT_TINTED, darkInactiveFg, isDark = true, isActive = false)
        )
        assertEquals(
            Color.Black.copy(alpha = 0.36f),
            resolveTileIconBackdropSolidColor(TileIconBgStyle.FILLED, darkInactiveFg, isDark = true, isActive = false)
        )
        assertEquals(
            Color.Black.copy(alpha = 0.22f),
            resolveTileIconBackdropSolidColor(TileIconBgStyle.OUTLINED, darkInactiveFg, isDark = true, isActive = false)
        )
        assertEquals(
            Color.Black.copy(alpha = 0.30f),
            resolveTileIconBackdropSolidColor(TileIconBgStyle.TONAL_RING, darkInactiveFg, isDark = true, isActive = false)
        )
        assertEquals(
            listOf(Color.Black.copy(alpha = 0.32f), Color.Black.copy(alpha = 0.16f)),
            resolveTileIconBackdropGradientStops(
                TileIconBgStyle.GLASS,
                darkInactiveFg,
                gradientStart,
                gradientEnd,
                isDark = true,
                isActive = false
            )
        )
        assertEquals(
            listOf(Color.Black.copy(alpha = 0.42f), Color.Black.copy(alpha = 0.22f)),
            resolveTileIconBackdropGradientStops(
                TileIconBgStyle.GRADIENT,
                darkInactiveFg,
                gradientStart,
                gradientEnd,
                isDark = true,
                isActive = false
            )
        )
    }

    @Test
    fun activeTileIconBackdropAndContrastForegroundRemainIntact() {
        val activeDarkFg = Color(0xFF111827)
        val activeLightFg = Color.White
        val gradientStart = Color(0xFF1E3A8A)
        val gradientEnd = Color(0xFF581C87)

        assertEquals(
            Color.White,
            resolveTileIconBgForegroundTint(
                iconBgEnabled = true,
                iconBgStyle = TileIconBgStyle.FILLED,
                baseFgColor = activeDarkFg,
                gradientStart = gradientStart,
                gradientEnd = gradientEnd,
                isDark = false,
                isActive = true
            )
        )
        assertEquals(
            Color.White,
            resolveTileIconBgForegroundTint(
                iconBgEnabled = true,
                iconBgStyle = TileIconBgStyle.GRADIENT,
                baseFgColor = activeLightFg,
                gradientStart = gradientStart,
                gradientEnd = gradientEnd,
                isDark = false,
                isActive = true
            )
        )
        val filledActiveBg = resolveTileIconBackdropSolidColor(
            TileIconBgStyle.FILLED,
            activeDarkFg,
            isDark = false,
            isActive = true
        )
        assertNotNull(filledActiveBg)
        assertTrue(filledActiveBg!!.alpha > 0.9f)
        assertNull(
            resolveTileIconBackdropSolidColor(
                TileIconBgStyle.OUTLINED,
                activeDarkFg,
                isDark = false,
                isActive = true
            )
        )
    }

    @Test
    fun inactiveWideTileInLightModeWithFilledIconBgRendersCleanly() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        PanelPreferences.init(context)
        PanelPreferences.setExperimentalAdvancedEditMode(context, true)
        PanelPreferences.setTileIconBgEnabled(context, true)
        PanelPreferences.setTileIconBgStyle(context, TileIconBgStyle.FILLED)
        PanelPreferences.setTileLabelsInside(context, true)
        PanelPreferences.setTileInsideIconPosition(context, TileInsideIconPosition.CENTER_START)
        PanelPreferences.setTileInsideLabelPosition(context, TileInsideLabelPosition.CENTER_START)

        val mobileDataTile = QsTileModel(
            id = "mobile_data",
            label = "Mobile Data",
            subtitle = "Off",
            state = TileState.INACTIVE,
            category = TileCategory.CONNECTIVITY,
            iconVector = Icons.Default.SignalCellularAlt
        )

        composeTestRule.setContent {
            QuickPanelTheme(darkTheme = false) {
                CircularQsTile(
                    tile = mobileDataTile,
                    morphProgress = 1f,
                    tileWidth = 180.dp,
                    customShapeWidth = 180.dp,
                    customShapeHeight = 68.dp,
                    isInteractive = true
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("tile_mobile_data").assertIsDisplayed()
        composeTestRule.onNodeWithText("Mobile Data").assertIsDisplayed()
    }
}
