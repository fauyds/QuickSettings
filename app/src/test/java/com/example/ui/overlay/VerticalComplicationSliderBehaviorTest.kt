package com.example.ui.overlay

import android.content.Context
import android.media.AudioManager
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import androidx.core.graphics.ColorUtils
import androidx.test.core.app.ApplicationProvider
import com.example.data.PanelPreferences
import com.example.model.BrightnessTileSliderStyle
import com.example.model.LargeTileStylePreset
import com.example.model.QsGridLayout
import com.example.model.QsTileModel
import com.example.model.TileCategory
import com.example.model.TileState
import com.example.model.Volume2x2Variant
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.QuickPanelTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class VerticalComplicationSliderBehaviorTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun darkModeMonetPrimaryUsesContrastingDarkIconTintInsteadOfWhite() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        PanelPreferences.init(context)
        PanelPreferences.setQsTilesUseCustom(context, isDark = true, useCustom = false)

        // Typical dark-mode Monet pastel primary colors whose luminance is <= 0.52f
        val monetPastelBlue = Color(0xFF8AB4F8) // lum ~ 0.45f
        val monetPastelTeal = Color(0xFF70BFA8) // lum ~ 0.44f
        val monetOnPrimary = Color(0xFF062E6F)
        val deepBlue = Color(0xFF1F4E75) // lum ~ 0.07f -> should stay White

        var resolvedDefaultMonet: Color? = null
        var resolvedCustomPastel: Color? = null
        var resolvedDeepAccent: Color? = null
        var resolvedLightMode: Color? = null

        composeTestRule.setContent {
            CompositionLocalProvider(LocalIsDarkTheme provides true) {
                MaterialTheme(
                    colorScheme = darkColorScheme(
                        primary = monetPastelBlue,
                        onPrimary = monetOnPrimary,
                        secondary = monetPastelTeal,
                        onSecondary = Color(0xFF00382B)
                    )
                ) {
                    resolvedDefaultMonet = resolveComplicationOnAccentColor(
                        fillAccent = monetPastelBlue,
                        isDark = true,
                        preset = LargeTileStylePreset.DEFAULT,
                        hasCustomAccent = false
                    )
                    resolvedCustomPastel = resolveComplicationOnAccentColor(
                        fillAccent = monetPastelTeal,
                        isDark = true,
                        preset = LargeTileStylePreset.DEFAULT,
                        hasCustomAccent = true
                    )
                    resolvedDeepAccent = resolveComplicationOnAccentColor(
                        fillAccent = deepBlue,
                        isDark = true,
                        preset = LargeTileStylePreset.DEFAULT,
                        hasCustomAccent = true
                    )
                }
            }
            CompositionLocalProvider(LocalIsDarkTheme provides false) {
                MaterialTheme(
                    colorScheme = lightColorScheme(
                        primary = deepBlue,
                        onPrimary = Color.White
                    )
                ) {
                    resolvedLightMode = resolveComplicationOnAccentColor(
                        fillAccent = deepBlue,
                        isDark = false,
                        preset = LargeTileStylePreset.DEFAULT,
                        hasCustomAccent = false
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        assertTrue("Monet pastel luminance should be <= 0.52f", monetPastelBlue.luminance() <= 0.52f)
        assertNotEquals(Color.White, resolvedDefaultMonet)
        assertTrue(
            "Default dark Monet on-fill must have strong contrast against pastel primary",
            ColorUtils.calculateContrast(resolvedDefaultMonet!!.toArgb(), monetPastelBlue.toArgb()) >= 4.5
        )
        assertNotEquals(Color.White, resolvedCustomPastel)
        assertTrue(
            "Custom pastel on-fill must have strong contrast",
            ColorUtils.calculateContrast(resolvedCustomPastel!!.toArgb(), monetPastelTeal.toArgb()) >= 4.5
        )
        assertEquals(Color.White, resolvedDeepAccent)
        assertEquals(Color.White, resolvedLightMode)
    }

    @Test
    fun vertical1x2SlidersSeekWithoutCollapsingFullQsOrClosingQqs() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        PanelPreferences.init(context)
        PanelPreferences.setDisablePanelAnimations(context, true)
        PanelPreferences.setExperimentalAdvancedEditMode(context, true)
        PanelPreferences.setBrightnessTileSliderStyle(context, BrightnessTileSliderStyle.PILL)
        PanelPreferences.setVolumeTileSliderStyle(context, BrightnessTileSliderStyle.SPLIT_CAPSULE)
        PanelPreferences.setTileCellSpansBatch(
            context,
            mapOf(
                BRIGHTNESS_COMPLICATION_TILE_ID to com.example.model.TileGridSpan(1, 2),
                VOLUME_COMPLICATION_TILE_ID to com.example.model.TileGridSpan(1, 2)
            )
        )

        var stage by mutableStateOf(QsExpansionStage.FULL_QS)
        var brightness by mutableIntStateOf(500)
        var mediaVolume by mutableFloatStateOf(0.4f)

        val tiles = listOf(
            QsTileModel(id = BRIGHTNESS_COMPLICATION_TILE_ID, label = "Brightness", subtitle = "", state = TileState.ACTIVE, category = TileCategory.SYSTEM, isVisible = true),
            QsTileModel(id = VOLUME_COMPLICATION_TILE_ID, label = "Volume", subtitle = "", state = TileState.ACTIVE, category = TileCategory.SYSTEM, isVisible = true),
            QsTileModel(id = "wifi", label = "Wi-Fi", subtitle = "Home", state = TileState.ACTIVE, category = TileCategory.CONNECTIVITY, isVisible = true),
            QsTileModel(id = "bluetooth", label = "Bluetooth", subtitle = "On", state = TileState.ACTIVE, category = TileCategory.CONNECTIVITY, isVisible = true),
            QsTileModel(id = "flashlight", label = "Flashlight", subtitle = "Off", state = TileState.INACTIVE, category = TileCategory.SYSTEM, isVisible = true)
        )

        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val maxMusicVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(10)
        audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, (maxMusicVol * 0.7f).toInt(), 0)
        val initialStreamVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)

        composeTestRule.setContent {
            QuickPanelTheme(darkTheme = true) {
                QuickSettingsPanel(
                    expansionStage = stage,
                    onStageChange = { stage = it },
                    tiles = tiles,
                    onTileClick = {},
                    onTileLongClick = {},
                    brightness = brightness,
                    onBrightnessChange = { brightness = it },
                    mediaVolume = mediaVolume,
                    onVolumeChange = { _, fraction -> mediaVolume = fraction },
                    gridLayout = QsGridLayout.DEFAULT
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("brightness_complication_slider_tile").assertIsDisplayed()
        composeTestRule.onNodeWithTag("volume_complication_slider_tile").assertIsDisplayed()

        // Drag UP steeply on vertical Brightness slider -> increases brightness & NEVER collapses FULL_QS
        val initialBrightness = brightness
        composeTestRule.onNodeWithTag("brightness_complication_slider_tile").performTouchInput {
            swipeUp(startY = bottom * 0.85f, endY = top + (height * 0.12f), durationMillis = 120L)
        }
        composeTestRule.waitForIdle()
        assertEquals("Seeking vertical brightness slider up must keep FULL_QS open", QsExpansionStage.FULL_QS, stage)
        assertTrue("Expected brightness ($brightness) > $initialBrightness after swipeUp", brightness > initialBrightness)

        // Drag DOWN steeply on vertical Volume slider -> decreases volume & NEVER collapses FULL_QS
        composeTestRule.onNodeWithTag("volume_complication_slider_tile").performTouchInput {
            swipeDown(startY = height * 0.25f, endY = bottom * 0.92f, durationMillis = 120L)
        }
        composeTestRule.waitForIdle()
        val afterStreamVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        assertEquals("Seeking vertical volume slider down must keep FULL_QS open", QsExpansionStage.FULL_QS, stage)
        assertTrue("Expected volume ($afterStreamVol) < $initialStreamVol after swipeDown", afterStreamVol < initialStreamVol)

        // Drag slightly diagonally UP across the label/margin area under Brightness -> still must NOT collapse FULL_QS
        composeTestRule.onNodeWithText("Brightness").performTouchInput {
            down(center)
            moveBy(Offset(6f, -120f))
            moveBy(Offset(-3f, -120f))
            up()
        }
        composeTestRule.waitForIdle()
        assertEquals("Dragging vertically on vertical slider label must not collapse FULL_QS", QsExpansionStage.FULL_QS, stage)

        // Verify normal non-slider tile swipe UP still collapses FULL_QS -> QQS
        composeTestRule.onNodeWithText("Wi-Fi").performTouchInput {
            swipeUp(startY = bottom, endY = top - 240f, durationMillis = 140L)
        }
        composeTestRule.waitForIdle()
        assertEquals("Swiping up on regular tile should collapse FULL_QS to QQS", QsExpansionStage.QQS, stage)

        // Reset span cleanup
        PanelPreferences.resetAllTileCellSpans(context)
        PanelPreferences.setExperimentalAdvancedEditMode(context, false)
    }

    @Test
    fun vertical2x2WidgetGuardsSteppersAndKeepsPlusMinusClickable() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        PanelPreferences.init(context)
        PanelPreferences.setDisablePanelAnimations(context, true)
        PanelPreferences.setExperimentalAdvancedEditMode(context, true)
        PanelPreferences.setTileCellSpansBatch(
            context,
            mapOf(
                BRIGHTNESS_COMPLICATION_TILE_ID to com.example.model.TileGridSpan(2, 2),
                VOLUME_COMPLICATION_TILE_ID to com.example.model.TileGridSpan(2, 2)
            )
        )
        PanelPreferences.setVolume2x2Variant(context, Volume2x2Variant.SLIDER_STEPPER)

        var stage by mutableStateOf(QsExpansionStage.FULL_QS)
        var brightness by mutableIntStateOf(400)
        var mediaVolume by mutableFloatStateOf(0.5f)

        val tiles = listOf(
            QsTileModel(id = BRIGHTNESS_COMPLICATION_TILE_ID, label = "Brightness", subtitle = "", state = TileState.ACTIVE, category = TileCategory.SYSTEM, isVisible = true),
            QsTileModel(id = VOLUME_COMPLICATION_TILE_ID, label = "Volume", subtitle = "", state = TileState.ACTIVE, category = TileCategory.SYSTEM, isVisible = true),
            QsTileModel(id = "wifi", label = "Wi-Fi", subtitle = "Home", state = TileState.ACTIVE, category = TileCategory.CONNECTIVITY, isVisible = true)
        )

        composeTestRule.setContent {
            QuickPanelTheme(darkTheme = true) {
                QuickSettingsPanel(
                    expansionStage = stage,
                    onStageChange = { stage = it },
                    tiles = tiles,
                    onTileClick = {},
                    onTileLongClick = {},
                    brightness = brightness,
                    onBrightnessChange = { brightness = it },
                    mediaVolume = mediaVolume,
                    onVolumeChange = { _, fraction -> mediaVolume = fraction },
                    gridLayout = QsGridLayout.DEFAULT
                )
            }
        }
        composeTestRule.waitForIdle()

        // Tap "+" and "-" buttons in 2x2 Brightness widget
        val beforePlus = brightness
        composeTestRule.onNodeWithTag("brightness_2x2_plus_button").performClick()
        composeTestRule.waitForIdle()
        assertTrue("2x2 + click should increase brightness", brightness > beforePlus)

        val beforeMinus = brightness
        composeTestRule.onNodeWithTag("brightness_2x2_minus_button").performClick()
        composeTestRule.waitForIdle()
        assertTrue("2x2 - click should decrease brightness", brightness < beforeMinus)

        // Swipe up across the 2x2 "+" button and slight X wobble -> must NOT collapse FULL_QS
        composeTestRule.onNodeWithTag("brightness_2x2_plus_button").performTouchInput {
            down(center)
            moveBy(Offset(8f, -15f))
            moveBy(Offset(0f, -180f))
            up()
        }
        composeTestRule.waitForIdle()
        assertEquals("Vertical drag on 2x2 brightness stepper must keep FULL_QS open", QsExpansionStage.FULL_QS, stage)

        // Swipe up across the 2x2 Volume label -> must NOT collapse FULL_QS
        composeTestRule.onNodeWithText("Volume").performTouchInput {
            swipeUp(startY = bottom, endY = top - 200f, durationMillis = 120L)
        }
        composeTestRule.waitForIdle()
        assertEquals("Vertical drag on 2x2 volume label must keep FULL_QS open", QsExpansionStage.FULL_QS, stage)

        // Clean up preferences
        PanelPreferences.resetAllTileCellSpans(context)
        PanelPreferences.setExperimentalAdvancedEditMode(context, false)
    }
}
