package com.example.ui.overlay

import android.content.Context
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.geometry.Offset
import androidx.test.core.app.ApplicationProvider
import com.example.data.PanelPreferences
import com.example.model.QsGridLayout
import com.example.model.QsTileModel
import com.example.model.TileCategory
import com.example.model.TileGridPosition
import com.example.model.TileState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h840dp-xxhdpi")
class TileSendToBackEditModeTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context

    private val wifiTile = QsTileModel(
        id = "wifi",
        label = "Wi-Fi",
        subtitle = "",
        iconVector = Icons.Default.Wifi,
        state = TileState.ACTIVE,
        category = TileCategory.CONNECTIVITY,
        isVisible = true
    )

    private val bluetoothTile = QsTileModel(
        id = "bluetooth",
        label = "Bluetooth",
        subtitle = "",
        iconVector = Icons.Default.Bluetooth,
        state = TileState.ACTIVE,
        category = TileCategory.CONNECTIVITY,
        isVisible = true
    )

    private val flashlightTile = QsTileModel(
        id = "flashlight",
        label = "Flashlight",
        subtitle = "",
        iconVector = Icons.Default.FlashlightOn,
        state = TileState.INACTIVE,
        category = TileCategory.CONNECTIVITY,
        isVisible = true
    )

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        PanelPreferences.init(context, forceRefresh = true)
        PanelPreferences.setExperimentalAdvancedEditMode(context, true)
        PanelPreferences.setAdvancedAllowOverlapEditing(context, true)
        PanelPreferences.resetAllQqsGlobalSettings(context)
        PanelPreferences.resetQqsAdvancedLayout(context)
        PanelPreferences.resetQsLandscapeLayout(context)
        PanelPreferences.resetAdvancedTileLayout(context)
    }

    @Test
    fun sendTileToBackCyclesStackedTilesAndOverridesOutOfBoundsWidgets() {
        val placed = listOf(
            PlacedQsTile(wifiTile, pageIndex = 0, col = 0, row = 0, colSpan = 1, rowSpan = 1),
            PlacedQsTile(bluetoothTile, pageIndex = 0, col = 0, row = 0, colSpan = 1, rowSpan = 1),
            PlacedQsTile(flashlightTile, pageIndex = 0, col = 0, row = 0, colSpan = 1, rowSpan = 1)
        )
        val overlapIds = setOf("wifi", "bluetooth", "flashlight")

        // Default back-to-front order: wifi (back) -> bluetooth -> flashlight (front)
        val defaultOrder = buildDefaultBackToFrontOrder(placed, overlapIds, emptySet())
        assertEquals(listOf("wifi", "bluetooth", "flashlight"), defaultOrder)

        // Hold front tile (flashlight) -> moves to index 0 (back), exposing bluetooth in front
        val afterFirst = sendTileToBackInLayerOrder(emptyList(), defaultOrder, "flashlight")
        assertEquals(listOf("flashlight", "wifi", "bluetooth"), afterFirst)

        val zFlashlight = resolveTileLayerZIndex("flashlight", afterFirst, false, true, false, true)
        val zWifi = resolveTileLayerZIndex("wifi", afterFirst, false, true, false, true)
        val zBluetooth = resolveTileLayerZIndex("bluetooth", afterFirst, false, true, false, true)
        assertTrue(zFlashlight < zWifi && zWifi < zBluetooth)

        // Hold new front tile (bluetooth) -> moves to back, exposing wifi in front
        val afterSecond = sendTileToBackInLayerOrder(afterFirst, defaultOrder, "bluetooth")
        assertEquals(listOf("bluetooth", "flashlight", "wifi"), afterSecond)

        // Out-of-bounds App Widget sitting visually in front of a normal tile goes strictly behind on first hold
        val widgetTile = wifiTile.copy(id = "appwidget_101", label = "Clock Widget", category = TileCategory.WIDGET)
        val normalAndWidget = listOf(
            PlacedQsTile(widgetTile, pageIndex = 0, col = 0, row = 0, colSpan = 2, rowSpan = 1),
            PlacedQsTile(bluetoothTile, pageIndex = 0, col = 1, row = 0, colSpan = 1, rowSpan = 1)
        )
        val widgetDefault = buildDefaultBackToFrontOrder(
            pagePlacedTiles = normalAndWidget,
            overlappingTileIds = emptySet(),
            outOfBoundsWidgetIds = setOf("appwidget_101")
        )
        // Widget was visually in front of bluetooth by default
        assertEquals(listOf("bluetooth", "appwidget_101"), widgetDefault)

        // Holding the widget sends it behind bluetooth
        val widgetSentBack = sendTileToBackInLayerOrder(emptyList(), widgetDefault, "appwidget_101")
        assertEquals(listOf("appwidget_101", "bluetooth"), widgetSentBack)
        val zWidget = resolveTileLayerZIndex("appwidget_101", widgetSentBack, false, false, true, true)
        val zBt = resolveTileLayerZIndex("bluetooth", widgetSentBack, false, false, false, true)
        assertTrue(zWidget < zBt)

        // Actively resizing tile always stays on top
        assertEquals(50f, resolveTileLayerZIndex("appwidget_101", widgetSentBack, true, false, true, true), 0.001f)
    }

    @Test
    fun holdingFrontOverlappingTileInQsEditorPutsItAtBackAndExposesTileUnderneath() {
        // Place wifi and bluetooth at the exact same cell (0, 0) in QS Free Placement mode
        PanelPreferences.setAdvancedAllowOverlapEditing(context, true)
        PanelPreferences.setAdvancedTilePositions(
            context,
            mapOf(
                "wifi" to TileGridPosition(pageIndex = 0, col = 0, row = 0),
                "bluetooth" to TileGridPosition(pageIndex = 0, col = 0, row = 0),
                "flashlight" to TileGridPosition(pageIndex = 0, col = 1, row = 0)
            )
        )

        composeTestRule.setContent {
            MaterialTheme {
                EditModeTileStudio(
                    activeTiles = listOf(wifiTile, bluetoothTile, flashlightTile),
                    inactiveTiles = emptyList(),
                    gridLayout = QsGridLayout.GRID_4X2,
                    editScrollState = rememberScrollState(),
                    onTilesUpdated = { _, _ -> },
                    onDone = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        // Overlap warning banner with hold hint is visible
        composeTestRule.onNodeWithTag("edit_studio_overlap_warning_banner").assertIsDisplayed()
        composeTestRule.onNodeWithText("Hold any tile to put it at back").assertIsDisplayed()

        // Capture exact root coordinates of the overlapping (0, 0) tile center
        val overlapBounds = composeTestRule.onNodeWithTag("adv_edit_tile_bluetooth").getUnclippedBoundsInRoot()
        val overlapCenterPx = with(composeTestRule.density) {
            Offset(
                x = ((overlapBounds.left + overlapBounds.right) / 2f).toPx(),
                y = ((overlapBounds.top + overlapBounds.bottom) / 2f).toPx()
            )
        }

        // Before holding: tapping the overlapping cell hits Bluetooth (in front)
        composeTestRule.onRoot().performTouchInput { click(overlapCenterPx) }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("unified_tile_customize_bottom_sheet").assertIsDisplayed()
        assertTrue(
            composeTestRule.onAllNodes(
                hasAnyAncestor(hasTestTag("unified_tile_customize_bottom_sheet")) and hasText("Bluetooth")
            ).fetchSemanticsNodes().isNotEmpty()
        )
        assertTrue(
            composeTestRule.onAllNodes(
                hasAnyAncestor(hasTestTag("unified_tile_customize_bottom_sheet")) and hasText("Wi-Fi")
            ).fetchSemanticsNodes().isEmpty()
        )
        composeTestRule.onNodeWithTag("unified_tile_customize_done_btn").performClick()
        composeTestRule.waitForIdle()

        // Hold on the overlapping cell without dragging -> puts front tile (Bluetooth) at back
        composeTestRule.onRoot().performTouchInput {
            down(overlapCenterPx)
            advanceEventTime(600L)
            up()
        }
        composeTestRule.waitForIdle()

        // Confirmation pill shows Bluetooth was put at back
        composeTestRule.onNodeWithTag("edit_studio_sent_to_back_banner").assertIsDisplayed()
        composeTestRule.onNodeWithText("Put Bluetooth at back").assertIsDisplayed()

        // After holding: tapping the EXACT SAME coordinates now hits Wi-Fi (previously underneath!)
        composeTestRule.onRoot().performTouchInput { click(overlapCenterPx) }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("unified_tile_customize_bottom_sheet").assertIsDisplayed()
        assertTrue(
            composeTestRule.onAllNodes(
                hasAnyAncestor(hasTestTag("unified_tile_customize_bottom_sheet")) and hasText("Wi-Fi")
            ).fetchSemanticsNodes().isNotEmpty()
        )
        assertTrue(
            composeTestRule.onAllNodes(
                hasAnyAncestor(hasTestTag("unified_tile_customize_bottom_sheet")) and hasText("Bluetooth")
            ).fetchSemanticsNodes().isEmpty()
        )
    }

    @Test
    fun holdingFrontOverlappingTileInQqsEditorPutsItAtBack() {
        PanelPreferences.updateQqsGlobalTileSettings(context) {
            it.copy(allowOverlapEditing = true)
        }
        PanelPreferences.setQqsCustomTileIds(context, listOf("wifi", "bluetooth", "flashlight"), markCustomEnabled = true)
        PanelPreferences.setQqsAdvancedTilePositions(
            context,
            mapOf(
                "wifi" to TileGridPosition(pageIndex = 0, col = 0, row = 0),
                "bluetooth" to TileGridPosition(pageIndex = 0, col = 0, row = 0),
                "flashlight" to TileGridPosition(pageIndex = 0, col = 1, row = 0)
            )
        )

        composeTestRule.setContent {
            MaterialTheme {
                EditModeTileStudio(
                    activeTiles = listOf(wifiTile, bluetoothTile, flashlightTile),
                    inactiveTiles = emptyList(),
                    gridLayout = QsGridLayout.GRID_4X2,
                    editScrollState = rememberScrollState(),
                    onTilesUpdated = { _, _ -> },
                    onDone = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        // Switch editor to QQS mode
        composeTestRule.onNodeWithTag("edit_studio_mode_qqs").performClick()
        composeTestRule.waitForIdle()

        // Hold front overlapping QQS tile (Bluetooth) without moving to put it at back
        composeTestRule.onNodeWithTag("adv_edit_tile_bluetooth").performTouchInput {
            down(center)
            advanceEventTime(600L)
            up()
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("edit_studio_sent_to_back_banner").assertIsDisplayed()
        composeTestRule.onNodeWithText("Put Bluetooth at back").assertIsDisplayed()
    }
}
