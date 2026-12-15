package com.example.ui.overlay

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.data.PanelPreferences
import com.example.model.BrightnessTileSliderStyle
import com.example.model.LargeTileCustomStyle
import com.example.model.LargeTileStylePreset
import com.example.model.Media4x1Config
import com.example.model.QsGridLayout
import com.example.model.QsTileModel
import com.example.model.TileCategory
import com.example.model.TileCornerStyle
import com.example.model.TileGridPosition
import com.example.model.TileGridSpan
import com.example.model.TileIconBgStyle
import com.example.model.TileInsideIconPosition
import com.example.model.TileInsideLabelPosition
import com.example.model.TileInsideStyle
import com.example.model.TileState
import com.example.model.Volume2x2Variant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w840dp-h411dp-land-xxhdpi")
class LandscapeSplitEditorAndDecouplingTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context

    private val wifiTile = QsTileModel(
        id = "wifi",
        label = "Wi-Fi",
        subtitle = "Home5G",
        iconVector = Icons.Default.Wifi,
        state = TileState.ACTIVE,
        category = TileCategory.CONNECTIVITY,
        isVisible = true
    )

    private val btTile = QsTileModel(
        id = "bluetooth",
        label = "Bluetooth",
        subtitle = "On",
        iconVector = Icons.Default.Bluetooth,
        state = TileState.INACTIVE,
        category = TileCategory.CONNECTIVITY,
        isVisible = true
    )

    private val flashTile = QsTileModel(
        id = "flashlight",
        label = "Flashlight",
        subtitle = "",
        iconVector = Icons.Default.FlashlightOn,
        state = TileState.INACTIVE,
        category = TileCategory.SYSTEM,
        isVisible = false
    )

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        PanelPreferences.init(context, forceRefresh = true)
        PanelPreferences.setExperimentalAdvancedEditMode(context, true)
        PanelPreferences.resetQsLandscapeLayout(context)
        PanelPreferences.setGlobalTileStyle(context, LargeTileCustomStyle())
        PanelPreferences.setGlobalTileActiveCornerDp(context, 22f)
        PanelPreferences.setTileLabelsInside(context, false)
        PanelPreferences.setTileIconBgEnabled(context, false)
        PanelPreferences.setAdvancedTileSpacingDp(context, 10f)
        PanelPreferences.resetAdvancedTileLayout(context)
        PanelPreferences.resetAllTileInsideStyles(context)
        PanelPreferences.resetAllTileCustomShapes(context)
        PanelPreferences.resetAllLargeTileStyles(context)
        PanelPreferences.resetAllTileCornerStyles(context)
    }

    @Test
    fun landscapeQsGlobalPerTileAndLayoutSettingsAreCompletelyDecoupledFromPortraitQs() {
        // Configure Portrait QS across globals, per-tile, widget variants, and layout
        PanelPreferences.setGlobalTileStyle(context, LargeTileCustomStyle(preset = LargeTileStylePreset.GLASS))
        PanelPreferences.setGlobalTileActiveCornerDp(context, 22f)
        PanelPreferences.setAdvancedTileSpacingDp(context, 12f)
        PanelPreferences.setTileLabelsInside(context, false)
        PanelPreferences.setTileIconBgEnabled(context, false)
        PanelPreferences.setComplicationTileShapeId(context, "pill")
        PanelPreferences.setComplicationOutlineEnabled(context, false)
        PanelPreferences.setComplicationArcThicknessDp(context, 2.5f)
        PanelPreferences.setTileCustomShapeId(context, "wifi", "circle")
        PanelPreferences.setTileCornerStyle(context, "wifi", TileCornerStyle(activeCornerDp = 16f, replaceXmlWithRounded = true))
        PanelPreferences.setLargeTileCustomStyle(context, "wifi", LargeTileCustomStyle(preset = LargeTileStylePreset.GLASS))
        PanelPreferences.setTileInsideStyle(context, "wifi", TileInsideStyle(hideLabel = false, iconSizeDp = 22f))
        PanelPreferences.setBrightnessTileSliderStyle(context, BrightnessTileSliderStyle.PILL)
        PanelPreferences.setVolumeTileSliderStyle(context, BrightnessTileSliderStyle.PILL)
        PanelPreferences.setVolume2x2Variant(context, Volume2x2Variant.SLIDER_STEPPER)
        PanelPreferences.setMedia4x1Config(context, Media4x1Config(hideArtwork = false))
        PanelPreferences.setBatteryComplicationCornerDp(context, 18f)
        PanelPreferences.setTileCellSpan(context, "wifi", 2, 1)
        PanelPreferences.setAdvancedTilePositions(context, mapOf("wifi" to TileGridPosition(0, 0, 0)))

        // Configure Landscape QS completely differently
        PanelPreferences.updateQsLandscapeGlobalSettings(context) { cur ->
            cur.copy(
                replaceCustomXmlWithRoundedShape = true,
                activeCornerDp = 10f,
                tileSpacingDp = 16f,
                globalTileStyle = LargeTileCustomStyle(preset = LargeTileStylePreset.TONAL),
                tileOutlineEnabled = true,
                iconPosition = TileInsideIconPosition.TOP_START,
                iconBgEnabled = true,
                iconBgStyle = TileIconBgStyle.FILLED,
                labelsInside = true,
                subtitlesInside = true,
                labelPosition = TileInsideLabelPosition.BOTTOM_CENTER,
                separateRowHeight = true
            )
        }
        PanelPreferences.setQsLandscapeComplicationTileShapeId(context, "squircle")
        PanelPreferences.setQsLandscapeInactiveComplicationTileShapeId(context, "circle")
        PanelPreferences.setQsLandscapeComplicationOutlineEnabled(context, true)
        PanelPreferences.setQsLandscapeComplicationArcThicknessDp(context, 4.5f)
        PanelPreferences.setQsLandscapeTileCustomActiveShapeId(context, "wifi", "clover")
        PanelPreferences.setQsLandscapeTileCornerStyle(context, "wifi", TileCornerStyle(activeCornerDp = 8f, replaceXmlWithRounded = true))
        PanelPreferences.setQsLandscapeLargeTileCustomStyle(context, "wifi", LargeTileCustomStyle(preset = LargeTileStylePreset.OUTLINE))
        PanelPreferences.setQsLandscapeTileInsideStyle(context, "wifi", TileInsideStyle(hideLabel = true, iconSizeDp = 28f))
        PanelPreferences.setQsLandscapeBrightnessTileSliderStyle(context, BrightnessTileSliderStyle.WAVY)
        PanelPreferences.setQsLandscapeVolumeTileSliderStyle(context, BrightnessTileSliderStyle.MINIMAL)
        PanelPreferences.setQsLandscapeVolume2x2Variant(context, Volume2x2Variant.SOUND_MODES)
        PanelPreferences.setQsLandscapeMedia4x1Config(context, Media4x1Config(hideArtwork = true))
        PanelPreferences.setQsLandscapeBatteryComplicationCornerDp(context, 6f)
        PanelPreferences.setQsLandscapeActiveTileIds(context, listOf("bluetooth", "wifi"))
        PanelPreferences.setQsLandscapeTileCellSpan(context, "wifi", 2, 2)
        PanelPreferences.setQsLandscapeAdvancedTilePositions(context, mapOf("wifi" to TileGridPosition(0, 2, 1)))

        // Portrait QS must remain completely unaffected
        assertEquals(LargeTileStylePreset.GLASS, PanelPreferences.globalTileStyle.value.preset)
        assertEquals(22f, PanelPreferences.globalTileActiveCornerDp.value, 0.01f)
        assertEquals(12f, PanelPreferences.advancedTileSpacingDp.value, 0.01f)
        assertFalse(PanelPreferences.tileLabelsInside.value)
        assertFalse(PanelPreferences.tileIconBgEnabled.value)
        assertEquals("pill", PanelPreferences.complicationTileShapeId.value)
        assertFalse(PanelPreferences.complicationOutlineEnabled.value)
        assertEquals(2.5f, PanelPreferences.complicationArcThicknessDp.value, 0.01f)
        assertEquals("circle", PanelPreferences.tileCustomShapes.value["wifi"])
        assertEquals(16f, PanelPreferences.tileCornerStyles.value["wifi"]?.activeCornerDp ?: 0f, 0.01f)
        assertEquals(LargeTileStylePreset.GLASS, PanelPreferences.largeTileStyles.value["wifi"]?.preset)
        assertFalse(PanelPreferences.tileInsideStyles.value["wifi"]?.hideLabel == true)
        assertEquals(22f, PanelPreferences.tileInsideStyles.value["wifi"]?.iconSizeDp ?: 0f, 0.01f)
        assertEquals(BrightnessTileSliderStyle.PILL, PanelPreferences.brightnessTileSliderStyle.value)
        assertEquals(BrightnessTileSliderStyle.PILL, PanelPreferences.volumeTileSliderStyle.value)
        assertEquals(Volume2x2Variant.SLIDER_STEPPER, PanelPreferences.volume2x2Variant.value)
        assertFalse(PanelPreferences.media4x1Config.value.hideArtwork)
        assertEquals(18f, PanelPreferences.batteryComplicationCornerDp.value, 0.01f)
        assertEquals(TileGridSpan(2, 1), PanelPreferences.tileCellSpans.value["wifi"])
        assertEquals(TileGridPosition(0, 0, 0), PanelPreferences.advancedTilePositions.value["wifi"])

        // Landscape QS persists cleanly across re-init
        PanelPreferences.init(context, forceRefresh = true)
        val restored = PanelPreferences.qsLandscapeLayout.value
        assertEquals(LargeTileStylePreset.TONAL, restored.globalSettings.globalTileStyle.preset)
        assertEquals(10f, restored.globalSettings.activeCornerDp, 0.01f)
        assertEquals(16f, restored.globalSettings.tileSpacingDp, 0.01f)
        assertTrue(restored.globalSettings.labelsInside)
        assertTrue(restored.globalSettings.separateRowHeight)
        assertEquals("squircle", restored.complicationTileShapeId)
        assertEquals("circle", restored.inactiveComplicationTileShapeId)
        assertTrue(restored.complicationOutlineEnabled)
        assertEquals(4.5f, restored.complicationArcThicknessDp, 0.01f)
        assertEquals("clover", restored.tileCustomShapes["wifi"])
        assertEquals(8f, restored.tileCornerStyles["wifi"]?.activeCornerDp ?: 0f, 0.01f)
        assertEquals(LargeTileStylePreset.OUTLINE, restored.largeTileStyles["wifi"]?.preset)
        assertTrue(restored.tileInsideStyles["wifi"]?.hideLabel == true)
        assertEquals(28f, restored.tileInsideStyles["wifi"]?.iconSizeDp ?: 0f, 0.01f)
        assertEquals(BrightnessTileSliderStyle.WAVY, restored.brightnessTileSliderStyle)
        assertEquals(BrightnessTileSliderStyle.MINIMAL, restored.volumeTileSliderStyle)
        assertEquals(Volume2x2Variant.SOUND_MODES, restored.volume2x2Variant)
        assertTrue(restored.media4x1Config.hideArtwork)
        assertEquals(6f, restored.batteryComplicationCornerDp, 0.01f)
        assertEquals(TileGridSpan(2, 2), restored.tileCellSpans["wifi"])
        assertEquals(TileGridPosition(0, 2, 1), restored.advancedTilePositions["wifi"])

        // Resetting Portrait QS does not wipe Landscape QS
        PanelPreferences.setGlobalTileStyle(context, LargeTileCustomStyle())
        PanelPreferences.setGlobalTileActiveCornerDp(context, 22f)
        PanelPreferences.resetAllTileInsideStyles(context)
        assertEquals(LargeTileStylePreset.TONAL, PanelPreferences.qsLandscapeLayout.value.globalSettings.globalTileStyle.preset)
        assertTrue(PanelPreferences.qsLandscapeLayout.value.tileInsideStyles["wifi"]?.hideLabel == true)
    }

    @Test
    fun landscapeEditStudioSplitsLeftGridAndRightVerticalRailCustomizerWithoutOverlap() {
        PanelPreferences.setQsLandscapeActiveTileIds(context, listOf("wifi", "bluetooth"))

        composeTestRule.setContent {
            MaterialTheme {
                Box(modifier = Modifier.fillMaxSize()) {
                    EditModeTileStudio(
                        activeTiles = listOf(wifiTile, btTile),
                        inactiveTiles = listOf(flashTile),
                        gridLayout = QsGridLayout.GRID_4X2,
                        editScrollState = rememberScrollState(),
                        onTilesUpdated = { _, _ -> },
                        onDone = {}
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        // Split container renders left and right panes side-by-side without overlapping
        val leftPaneNode = composeTestRule.onNodeWithTag("landscape_edit_left_pane")
        val rightPaneNode = composeTestRule.onNodeWithTag("landscape_edit_right_pane")
        leftPaneNode.assertIsDisplayed()
        rightPaneNode.assertIsDisplayed()

        val leftBounds = leftPaneNode.fetchSemanticsNode().boundsInRoot
        val rightBounds = rightPaneNode.fetchSemanticsNode().boundsInRoot
        assertTrue(
            "Expected left pane (${leftBounds.right}) to sit strictly left of right pane (${rightBounds.left})",
            leftBounds.right <= rightBounds.left + 1f
        )

        // Default right-pane view is Global QS with far-right vertical category rail & NO sticky top preview
        composeTestRule.onNodeWithTag("global_tile_inside_style_bottom_sheet").assertIsDisplayed()
        val railNode = composeTestRule.onNodeWithTag("landscape_category_rail")
        railNode.assertIsDisplayed()
        assertEquals(0, composeTestRule.onAllNodesWithTag("global_preview_sticky_card").fetchSemanticsNodes().size)
        assertEquals(0, composeTestRule.onAllNodesWithTag("global_scope_selector").fetchSemanticsNodes().size)

        val railBounds = railNode.fetchSemanticsNode().boundsInRoot
        assertTrue(
            "Expected category rail (${railBounds.left}) on the right side inside right pane (${rightBounds.left}..${rightBounds.right})",
            railBounds.left >= rightBounds.left && railBounds.right <= rightBounds.right + 1f
        )

        // Clicking Tile Preview category in Global QS opens the horizontal preview drawer inside right pane without covering left pane
        composeTestRule.onNodeWithTag("global_tile_cat_preview").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        val globalPanel = composeTestRule.onNodeWithTag("global_tile_customize_options_panel")
        globalPanel.assertIsDisplayed()
        composeTestRule.onNodeWithTag("global_tile_customize_options_panel_body_preview").assertIsDisplayed()
        val globalPanelBounds = globalPanel.fetchSemanticsNode().boundsInRoot
        assertTrue(
            "Expected expanded global preview (${globalPanelBounds.left}) to stay inside right pane without overlapping left pane (${leftBounds.right})",
            globalPanelBounds.left >= leftBounds.right - 1f
        )

        // Opening Inside Labels in Global QS mutates Landscape QS only, not Portrait QS
        composeTestRule.onNodeWithTag("global_tile_tab_inside").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("global_inside_cat_labels").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("per_tile_labels_inside_toggle").performClick()
        composeTestRule.waitForIdle()
        assertTrue(PanelPreferences.qsLandscapeLayout.value.globalSettings.labelsInside)
        assertFalse(PanelPreferences.tileLabelsInside.value)

        // Selecting a tile switches right pane to per-tile customizer & highlights selected tile
        composeTestRule.onNodeWithTag("tile_customize_button_wifi").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("unified_tile_customize_bottom_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tile_selected_highlight_wifi").assertExists()
        assertEquals(0, composeTestRule.onAllNodesWithTag("tile_preview_sticky_card").fetchSemanticsNodes().size)

        // Tile Preview category inside right rail opens tile preview horizontally inside right pane
        composeTestRule.onNodeWithTag("unified_tile_cat_preview").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        val tilePanel = composeTestRule.onNodeWithTag("unified_tile_customize_options_panel")
        tilePanel.assertIsDisplayed()
        composeTestRule.onNodeWithTag("unified_tile_customize_options_panel_body_preview").assertIsDisplayed()
        val tilePanelBounds = tilePanel.fetchSemanticsNode().boundsInRoot
        assertTrue(
            "Expected expanded tile preview (${tilePanelBounds.left}) to stay inside right pane without overlapping left pane (${leftBounds.right})",
            tilePanelBounds.left >= leftBounds.right - 1f
        )

        // Changing per-tile Inside Hide Label updates Landscape QS per-tile map without touching Portrait QS
        composeTestRule.onNodeWithTag("unified_tile_tab_inside").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("unified_tile_cat_inside_labels").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("per_tile_hide_labels_toggle").performClick()
        composeTestRule.waitForIdle()
        assertTrue(PanelPreferences.qsLandscapeLayout.value.tileInsideStyles["wifi"]?.hideLabel == true)
        assertNull(PanelPreferences.tileInsideStyles.value["wifi"])

        // Tapping Global (QS) from '+' menu switches right pane back to Global QS
        composeTestRule.onNodeWithTag("edit_studio_plus_menu_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("edit_studio_menu_global_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("global_tile_inside_style_bottom_sheet").assertIsDisplayed()
        assertEquals(0, composeTestRule.onAllNodesWithTag("unified_tile_customize_bottom_sheet").fetchSemanticsNodes().size)
    }
}
