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
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.data.PanelPreferences
import com.example.model.BrightnessTileSliderStyle
import com.example.model.LargeTileCustomStyle
import com.example.model.LargeTileStylePreset
import com.example.model.Media4x1Config
import com.example.model.NotificationItem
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
import com.example.ui.theme.QuickPanelTheme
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
        PanelPreferences.setAndroidOreoStyle(context, false)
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
    fun landscapeEditStudioUsesTwoSeparateContainersRightSideIconTabsAndOpensGlobalQs() {
        PanelPreferences.setQsLandscapeActiveTileIds(context, listOf("wifi", "bluetooth"))

        composeTestRule.setContent {
            QuickPanelTheme(darkTheme = false) {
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

        // 1. Two distinct containers side-by-side with clear spacing between them
        val leftContainerNode = composeTestRule.onNodeWithTag("landscape_edit_left_container")
        val rightContainerNode = composeTestRule.onNodeWithTag("landscape_edit_right_container")
        leftContainerNode.assertIsDisplayed()
        rightContainerNode.assertIsDisplayed()

        val leftContainerBounds = leftContainerNode.fetchSemanticsNode().boundsInRoot
        val rightContainerBounds = rightContainerNode.fetchSemanticsNode().boundsInRoot
        assertTrue(
            "Expected left container (${leftContainerBounds.right}) to have visible spacing before right container (${rightContainerBounds.left})",
            leftContainerBounds.right <= rightContainerBounds.left - 8f
        )

        val leftPaneNode = composeTestRule.onNodeWithTag("landscape_edit_left_pane")
        val rightPaneNode = composeTestRule.onNodeWithTag("landscape_edit_right_pane")
        leftPaneNode.assertIsDisplayed()
        rightPaneNode.assertIsDisplayed()
        val leftBounds = leftPaneNode.fetchSemanticsNode().boundsInRoot
        val rightBounds = rightPaneNode.fetchSemanticsNode().boundsInRoot

        // 2. Global QS settings open immediately on the right side (no empty placeholder)
        composeTestRule.onNodeWithTag("global_tile_inside_style_bottom_sheet").assertIsDisplayed()
        val initialGlobalPanel = composeTestRule.onNodeWithTag("global_tile_customize_options_panel")
        initialGlobalPanel.assertIsDisplayed()
        composeTestRule.onNodeWithTag("global_tile_customize_options_panel_body_global_layout").assertIsDisplayed()
        assertEquals(0, composeTestRule.onAllNodesWithTag("landscape_customizer_empty_hint").fetchSemanticsNodes().size)
        assertEquals(0, composeTestRule.onAllNodesWithTag("global_preview_sticky_card").fetchSemanticsNodes().size)
        assertEquals(0, composeTestRule.onAllNodesWithTag("global_scope_selector").fetchSemanticsNodes().size)

        // 3. Shape, Style, Inside tabs and category buttons are thin, full height, animated vertical buttons on the right side
        val catRailNode = composeTestRule.onNodeWithTag("landscape_category_rail")
        val tabRailNode = composeTestRule.onNodeWithTag("global_tile_customize_tabs")
        catRailNode.assertIsDisplayed()
        tabRailNode.assertIsDisplayed()
        composeTestRule.onNodeWithTag("global_tile_tab_shape").assertIsDisplayed()
        composeTestRule.onNodeWithTag("global_tile_tab_style").assertIsDisplayed()
        composeTestRule.onNodeWithTag("global_tile_tab_inside").assertIsDisplayed()
        // Chosen tab (Shape) displays its label vertically; unselected tabs do not display text labels
        composeTestRule.onNodeWithText("Shape").assertIsDisplayed()
        assertEquals(0, composeTestRule.onAllNodesWithText("Inside").fetchSemanticsNodes().size)
        assertEquals(0, composeTestRule.onAllNodesWithText("Style").fetchSemanticsNodes().size)

        val catRailBounds = catRailNode.fetchSemanticsNode().boundsInRoot
        val tabRailBounds = tabRailNode.fetchSemanticsNode().boundsInRoot
        val shapeTabBounds = composeTestRule.onNodeWithTag("global_tile_tab_shape").fetchSemanticsNode().boundsInRoot
        val layoutCatBounds = composeTestRule.onNodeWithTag("global_shape_cat_layout").fetchSemanticsNode().boundsInRoot
        val initialPanelBounds = initialGlobalPanel.fetchSemanticsNode().boundsInRoot
        val density = context.resources.displayMetrics.density
        assertTrue(
            "Expected thicker category rail width (${catRailBounds.width}) >= 40dp (${40f * density})",
            catRailBounds.width >= 40f * density
        )
        assertTrue(
            "Expected thicker tab rail width (${tabRailBounds.width}) >= 40dp (${40f * density})",
            tabRailBounds.width >= 40f * density
        )
        val styleTabBounds = composeTestRule.onNodeWithTag("global_tile_tab_style").fetchSemanticsNode().boundsInRoot
        assertTrue(
            "Expected higher selected category button (${layoutCatBounds.height}) >= 80dp (${80f * density})",
            layoutCatBounds.height >= 80f * density
        )
        assertTrue(
            "Expected higher selected tab button (${shapeTabBounds.height}) >= 80dp (${80f * density})",
            shapeTabBounds.height >= 80f * density
        )
        assertTrue(
            "Expected chosen tab button height (${shapeTabBounds.height}) to be higher than unselected tab button (${styleTabBounds.height})",
            shapeTabBounds.height > styleTabBounds.height
        )
        assertTrue(
            "Expected Shape/Style/Inside icon rail (${tabRailBounds.left}) on the right side next to category rail (${catRailBounds.right}) inside right pane (${rightBounds.right})",
            tabRailBounds.left >= catRailBounds.right - 1f && tabRailBounds.right <= rightBounds.right + 1f
        )
        assertTrue(
            "Expected options drawer (${initialPanelBounds.right}) to sit left of the category rail (${catRailBounds.left})",
            initialPanelBounds.right <= catRailBounds.left + 1f
        )

        // Switching to Style and Inside tabs keeps Global QS options open on the right side
        composeTestRule.onNodeWithTag("global_tile_tab_style").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("global_tile_customize_options_panel").assertIsDisplayed()
        composeTestRule.onNodeWithTag("global_tile_customize_options_panel_body_global_preset").assertIsDisplayed()
        composeTestRule.onNodeWithText("Style").assertIsDisplayed()
        assertEquals(0, composeTestRule.onAllNodesWithText("Shape").fetchSemanticsNodes().size)

        composeTestRule.onNodeWithTag("global_tile_tab_inside").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("global_tile_customize_options_panel").assertIsDisplayed()
        composeTestRule.onNodeWithText("Inside").assertIsDisplayed()
        assertEquals(0, composeTestRule.onAllNodesWithText("Shape").fetchSemanticsNodes().size)
        composeTestRule.onNodeWithTag("global_inside_cat_labels").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("per_tile_labels_inside_toggle").performClick()
        composeTestRule.waitForIdle()
        assertTrue(PanelPreferences.qsLandscapeLayout.value.globalSettings.labelsInside)
        assertFalse(PanelPreferences.tileLabelsInside.value)

        // Clicking Tile Preview category in Global QS shows live preview inside right container without overlapping left container
        composeTestRule.onNodeWithTag("global_tile_cat_preview").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        val globalPreviewPanel = composeTestRule.onNodeWithTag("global_tile_customize_options_panel")
        globalPreviewPanel.assertIsDisplayed()
        composeTestRule.onNodeWithTag("global_tile_customize_options_panel_body_preview").assertIsDisplayed()
        assertTrue(
            "Expected expanded global preview (${globalPreviewPanel.fetchSemanticsNode().boundsInRoot.left}) inside right container",
            globalPreviewPanel.fetchSemanticsNode().boundsInRoot.left >= leftBounds.right - 1f
        )

        // Selecting a tile switches right container to per-tile customizer with right-side Shape/Style/Inside icons & auto-opened options
        composeTestRule.onNodeWithTag("tile_customize_button_wifi").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("unified_tile_customize_bottom_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithTag("unified_tile_customize_tabs").assertIsDisplayed()
        composeTestRule.onNodeWithTag("unified_tile_tab_shape").assertIsDisplayed()
        composeTestRule.onNodeWithTag("unified_tile_tab_style").assertIsDisplayed()
        composeTestRule.onNodeWithTag("unified_tile_tab_inside").assertIsDisplayed()
        composeTestRule.onNodeWithText("Shape").assertIsDisplayed()
        assertEquals(0, composeTestRule.onAllNodesWithText("Inside").fetchSemanticsNodes().size)
        composeTestRule.onNodeWithTag("unified_tile_customize_options_panel").assertIsDisplayed()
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
        composeTestRule.onNodeWithText("Inside").assertIsDisplayed()
        assertEquals(0, composeTestRule.onAllNodesWithText("Shape").fetchSemanticsNodes().size)
        composeTestRule.onNodeWithTag("unified_tile_cat_inside_labels").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("per_tile_hide_labels_toggle").performClick()
        composeTestRule.waitForIdle()
        assertTrue(PanelPreferences.qsLandscapeLayout.value.tileInsideStyles["wifi"]?.hideLabel == true)
        assertNull(PanelPreferences.tileInsideStyles.value["wifi"])

        // Tapping Global (QS) from '+' menu switches right container back to Global QS and opens its panel immediately
        composeTestRule.onNodeWithTag("edit_studio_plus_menu_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("edit_studio_menu_global_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("global_tile_inside_style_bottom_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithTag("global_tile_customize_options_panel").assertIsDisplayed()
        assertEquals(0, composeTestRule.onAllNodesWithTag("unified_tile_customize_bottom_sheet").fetchSemanticsNodes().size)

        // Collapsing options and re-tapping Global (QS) from '+' menu re-opens the Global QS options panel
        composeTestRule.onNodeWithTag("global_tile_customize_options_panel_collapse_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("landscape_customizer_empty_hint").assertIsDisplayed()
        composeTestRule.onNodeWithTag("edit_studio_plus_menu_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("edit_studio_menu_global_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("global_tile_customize_options_panel").assertIsDisplayed()
    }

    @Test
    fun unifiedQsPanelRendersTwoDistinctContainersInModernAndOreoLandscapeEditModes() {
        PanelPreferences.setQsLandscapeActiveTileIds(context, listOf("wifi", "bluetooth"))

        // Verify Modern style split uses two distinct containers and auto-opens Global QS
        PanelPreferences.setAndroidOreoStyle(context, false)
        composeTestRule.setContent {
            QuickPanelTheme(darkTheme = false) {
                Box(modifier = Modifier.fillMaxSize()) {
                    UnifiedQsPanel(
                        expansionStage = QsExpansionStage.FULL_QS,
                        isEditingTiles = true,
                        editScrollState = rememberScrollState(),
                        tiles = listOf(wifiTile, btTile, flashTile),
                        editActiveTiles = listOf(wifiTile, btTile),
                        editInactiveTiles = listOf(flashTile),
                        gridLayout = QsGridLayout.GRID_4X2,
                        brightness = 128,
                        onBrightnessChange = {},
                        onTileClick = {},
                        onTileLongClick = {},
                        onExpandFull = {},
                        onCollapseToQqs = {},
                        onClosePanel = {},
                        notifications = emptyList(),
                        isNotificationPermissionGranted = true,
                        onNotificationClick = {},
                        onNotificationDismiss = {},
                        onNotificationActionClick = {},
                        onDismissAllNotifications = {},
                        onRequestNotificationAccess = {}
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        val modernLeft = composeTestRule.onNodeWithTag("landscape_edit_left_container").fetchSemanticsNode().boundsInRoot
        val modernRight = composeTestRule.onNodeWithTag("landscape_edit_right_container").fetchSemanticsNode().boundsInRoot
        assertTrue(
            "Expected separate Modern QS left (${modernLeft.right}) and right (${modernRight.left}) containers",
            modernLeft.right <= modernRight.left - 8f
        )
        composeTestRule.onNodeWithTag("global_tile_inside_style_bottom_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithTag("global_tile_customize_options_panel").assertIsDisplayed()
        composeTestRule.onNodeWithTag("global_tile_customize_tabs").assertIsDisplayed()
    }

    @Test
    fun unifiedQsPanelOreoRendersTwoDistinctContainersAndGlobalQsInLandscapeEditMode() {
        PanelPreferences.setQsLandscapeActiveTileIds(context, listOf("wifi", "bluetooth"))
        PanelPreferences.setAndroidOreoStyle(context, true)
        PanelPreferences.setExperimentalAdvancedEditMode(context, true)

        composeTestRule.setContent {
            QuickPanelTheme(darkTheme = false) {
                Box(modifier = Modifier.fillMaxSize()) {
                    UnifiedQsPanel(
                        expansionStage = QsExpansionStage.FULL_QS,
                        isEditingTiles = true,
                        editScrollState = rememberScrollState(),
                        tiles = listOf(wifiTile, btTile, flashTile),
                        editActiveTiles = listOf(wifiTile, btTile),
                        editInactiveTiles = listOf(flashTile),
                        gridLayout = QsGridLayout.GRID_4X2,
                        brightness = 128,
                        onBrightnessChange = {},
                        onTileClick = {},
                        onTileLongClick = {},
                        onExpandFull = {},
                        onCollapseToQqs = {},
                        onClosePanel = {},
                        notifications = emptyList(),
                        isNotificationPermissionGranted = true,
                        onNotificationClick = {},
                        onNotificationDismiss = {},
                        onNotificationActionClick = {},
                        onDismissAllNotifications = {},
                        onRequestNotificationAccess = {}
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        val oreoLeft = composeTestRule.onNodeWithTag("landscape_edit_left_container").fetchSemanticsNode().boundsInRoot
        val oreoRight = composeTestRule.onNodeWithTag("landscape_edit_right_container").fetchSemanticsNode().boundsInRoot
        assertTrue(
            "Expected separate Oreo QS left (${oreoLeft.right}) and right (${oreoRight.left}) containers",
            oreoLeft.right <= oreoRight.left - 8f
        )
        composeTestRule.onNodeWithTag("global_tile_inside_style_bottom_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithTag("global_tile_customize_options_panel").assertIsDisplayed()
        composeTestRule.onNodeWithTag("global_tile_customize_tabs").assertIsDisplayed()
    }
}
