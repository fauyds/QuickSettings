package com.example.ui.overlay

import android.content.Context
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.data.PanelPreferences
import com.example.model.LargeTileCustomStyle
import com.example.model.LargeTileStylePreset
import com.example.model.QsTileModel
import com.example.model.TileCategory
import com.example.model.TileIconBgStyle
import com.example.model.TileState
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.QuickPanelTheme
import com.example.ui.theme.isLightTileAccentColor
import com.example.ui.theme.resolveOnTileAccentColor
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
class LightTileAccentForegroundContrastTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("panel_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        PanelPreferences.init(context)
        PanelPreferences.setExperimentalAdvancedEditMode(context, true)
    }

    @After
    fun tearDown() {
        PanelPreferences.setTileLabelsInside(context, false)
        PanelPreferences.setTileSubtitlesInside(context, false)
        PanelPreferences.setExperimentalAdvancedEditMode(context, false)
    }

    @Test
    fun lightAccentDetection_distinguishesLightAndDarkAccentsAccurately() {
        val lightAccents = listOf(
            Color(0xFF03A9F4), // Light Blue
            Color(0xFF00BCD4), // Cyan
            Color(0xFF8BC34A), // Light Green
            Color(0xFFF59E0B), // Amber
            Color(0xFFFFEB3B), // Yellow
            Color(0xFFE0F2FE), // Pastel Sky
            Color(0xFFFFD8E4), // Pastel Pink
            Color(0xFF9E9E9E)  // Grey
        )
        lightAccents.forEach { accent ->
            assertTrue("Expected $accent to be classified as light", isLightTileAccentColor(accent))
            assertEquals(Color(0xFF111827), resolveOnTileAccentColor(accent))
        }

        val darkAccents = listOf(
            Color(0xFF0EA5E9), // Ocean
            Color(0xFF2196F3), // Blue
            Color(0xFFEF4444), // Coral/Red
            Color(0xFF8B5CF6), // Violet
            Color(0xFFEC4899), // Rose
            Color(0xFF1F2937)  // Slate
        )
        darkAccents.forEach { accent ->
            assertFalse("Expected $accent to be classified as dark", isLightTileAccentColor(accent))
            assertEquals(Color.White, resolveOnTileAccentColor(accent))
        }
    }

    @Test
    fun tileIconBgForegroundTint_preservesDarkInsideWhenLightAccentAndContrastsFilledBadge() {
        val darkInsideFg = Color(0xFF111827)
        assertEquals(
            darkInsideFg,
            resolveTileIconBgForegroundTint(
                iconBgEnabled = false,
                iconBgStyle = TileIconBgStyle.SOFT_TINTED,
                baseFgColor = darkInsideFg,
                gradientStart = Color(0xFF8BC34A),
                gradientEnd = Color(0xFFFFEB3B),
                isDark = true,
                isActive = true
            )
        )
        assertEquals(
            Color.White,
            resolveTileIconBgForegroundTint(
                iconBgEnabled = true,
                iconBgStyle = TileIconBgStyle.FILLED,
                baseFgColor = darkInsideFg,
                gradientStart = Color(0xFF8BC34A),
                gradientEnd = Color(0xFFFFEB3B),
                isDark = true,
                isActive = true
            )
        )
        assertEquals(
            darkInsideFg,
            resolveTileIconBgForegroundTint(
                iconBgEnabled = true,
                iconBgStyle = TileIconBgStyle.GRADIENT,
                baseFgColor = darkInsideFg,
                gradientStart = Color(0xFF8BC34A),
                gradientEnd = Color(0xFFFFEB3B),
                isDark = true,
                isActive = true
            )
        )
    }

    @Test
    fun circularQsTile_lightAccentMakesInsideLabelAndSubtitleDark_onlyInside() {
        PanelPreferences.setTileLabelsInside(context, true)
        PanelPreferences.setTileSubtitlesInside(context, true)

        val wifiTile = QsTileModel(
            id = "wifi",
            label = "Wi-Fi",
            subtitle = "HomeNet",
            state = TileState.ACTIVE,
            category = TileCategory.CONNECTIVITY,
            iconVector = Icons.Default.Wifi
        )

        composeRule.setContent {
            QuickPanelTheme(darkTheme = true) {
                CompositionLocalProvider(LocalIsDarkTheme provides true) {
                    CircularQsTile(
                        tile = wifiTile,
                        morphProgress = 1f,
                        tileWidth = 110.dp,
                        columns = 3,
                        tileHeightOverride = 96.dp,
                        customShapeWidth = 104.dp,
                        customShapeHeight = 84.dp,
                        isCustomSizedTile = true,
                        largeTileStyle = LargeTileCustomStyle(
                            preset = LargeTileStylePreset.DEFAULT,
                            customAccentArgb = 0xFF8BC34A.toInt()
                        )
                    )
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tile_wifi").assertIsDisplayed()
        assertSameRgb(Color(0xFF111827), extractRenderedTextColor("Wi-Fi"))
        assertSameRgb(Color(0xFF111827), extractRenderedTextColor("HomeNet"))
    }

    @Test
    fun circularQsTile_lightAccentDoesNotDarkenOutsideLabelAndSubtitleOnDarkPanel() {
        PanelPreferences.setTileLabelsInside(context, false)
        PanelPreferences.setTileSubtitlesInside(context, false)

        val wifiTile = QsTileModel(
            id = "wifi",
            label = "Wi-Fi",
            subtitle = "HomeNet",
            state = TileState.ACTIVE,
            category = TileCategory.CONNECTIVITY,
            iconVector = Icons.Default.Wifi
        )

        composeRule.setContent {
            QuickPanelTheme(darkTheme = true) {
                CompositionLocalProvider(LocalIsDarkTheme provides true) {
                    CircularQsTile(
                        tile = wifiTile,
                        morphProgress = 1f,
                        tileWidth = 104.dp,
                        columns = 3,
                        largeTileStyle = LargeTileCustomStyle(
                            preset = LargeTileStylePreset.DEFAULT,
                            customAccentArgb = 0xFF03A9F4.toInt()
                        )
                    )
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tile_wifi").assertIsDisplayed()
        assertSameRgb(Color(0xFFCCCCCC), extractRenderedTextColor("Wi-Fi"))
        val outsideSubtitleColor = extractRenderedTextColor("HomeNet")
        assertTrue(
            "Expected outside subtitle on dark panel to stay bright instead of dark, was $outsideSubtitleColor",
            isLightTileAccentColor(outsideSubtitleColor)
        )
    }

    @Test
    fun circularQsTile_darkAccentKeepsInsideLabelAndSubtitleLight() {
        PanelPreferences.setTileLabelsInside(context, true)
        PanelPreferences.setTileSubtitlesInside(context, true)

        val wifiTile = QsTileModel(
            id = "wifi",
            label = "Wi-Fi",
            subtitle = "HomeNet",
            state = TileState.ACTIVE,
            category = TileCategory.CONNECTIVITY,
            iconVector = Icons.Default.Wifi
        )

        composeRule.setContent {
            QuickPanelTheme(darkTheme = true) {
                CompositionLocalProvider(LocalIsDarkTheme provides true) {
                    CircularQsTile(
                        tile = wifiTile,
                        morphProgress = 1f,
                        tileWidth = 110.dp,
                        columns = 3,
                        tileHeightOverride = 96.dp,
                        customShapeWidth = 104.dp,
                        customShapeHeight = 84.dp,
                        isCustomSizedTile = true,
                        largeTileStyle = LargeTileCustomStyle(
                            preset = LargeTileStylePreset.DEFAULT,
                            customAccentArgb = 0xFF8B5CF6.toInt()
                        )
                    )
                }
            }
        }

        composeRule.waitForIdle()
        assertSameRgb(Color.White, extractRenderedTextColor("Wi-Fi"))
        assertSameRgb(Color.White, extractRenderedTextColor("HomeNet"))
    }

    private fun assertSameRgb(expected: Color, actual: Color) {
        assertEquals(expected.red, actual.red, 0.01f)
        assertEquals(expected.green, actual.green, 0.01f)
        assertEquals(expected.blue, actual.blue, 0.01f)
    }

    private fun extractRenderedTextColor(text: String): Color {
        val node = composeRule.onNodeWithText(text).assertIsDisplayed().fetchSemanticsNode()
        val results = mutableListOf<TextLayoutResult>()
        node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(results)
        assertTrue("Expected TextLayoutResult for '$text'", results.isNotEmpty())
        return results.first().layoutInput.style.color
    }
}
