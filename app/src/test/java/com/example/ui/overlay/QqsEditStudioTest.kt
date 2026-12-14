package com.example.ui.overlay

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import androidx.test.core.app.ApplicationProvider
import com.example.data.PanelPreferences
import com.example.model.QsGridLayout
import com.example.model.QsTileModel
import com.example.model.TileCategory
import com.example.model.TileGridPosition
import com.example.model.TileGridSpan
import com.example.model.TileState
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.QuickPanelTheme
import kotlin.math.abs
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
class QqsEditStudioTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context

    private val wifi = QsTileModel(
        id = "wifi",
        label = "Wi-Fi",
        subtitle = "Home",
        state = TileState.ACTIVE,
        category = TileCategory.CONNECTIVITY,
        iconVector = Icons.Default.Wifi,
        isVisible = true
    )
    private val bluetooth = QsTileModel(
        id = "bluetooth",
        label = "Bluetooth",
        subtitle = "Off",
        state = TileState.INACTIVE,
        category = TileCategory.CONNECTIVITY,
        iconVector = Icons.Default.Bluetooth,
        isVisible = true
    )
    private val flashlight = QsTileModel(
        id = "flashlight",
        label = "Flashlight",
        subtitle = "Off",
        state = TileState.INACTIVE,
        category = TileCategory.HARDWARE,
        iconVector = Icons.Default.FlashlightOn,
        isVisible = true
    )
    private val location = QsTileModel(
        id = "location",
        label = "Location",
        subtitle = "On",
        state = TileState.ACTIVE,
        category = TileCategory.SYSTEM,
        iconVector = Icons.Default.LocationOn,
        isVisible = true
    )
    private val hotspot = QsTileModel(
        id = "hotspot",
        label = "Hotspot",
        subtitle = "Off",
        state = TileState.INACTIVE,
        category = TileCategory.CONNECTIVITY,
        iconVector = Icons.Default.WifiTethering,
        isVisible = false
    )
    private val widgetTile = QsTileModel(
        id = "app_widget_10",
        label = "Weather Widget",
        subtitle = "Widget",
        state = TileState.INACTIVE,
        category = TileCategory.WIDGET,
        iconVector = Icons.Default.Widgets,
        isVisible = false
    )

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("panel_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        PanelPreferences.init(context, forceRefresh = true)
        PanelPreferences.setExperimentalAdvancedEditMode(context, true)
        PanelPreferences.setQqsTileCount(context, 4)
        PanelPreferences.setEnableQqsHorizontalScroll(context, false)
        PanelPreferences.resetQqsAdvancedLayout(context)
    }

    @After
    fun tearDown() {
        PanelPreferences.resetAdvancedTileLayout(context)
        PanelPreferences.resetQqsAdvancedLayout(context)
        PanelPreferences.setExperimentalAdvancedEditMode(context, false)
    }

    @Test
    fun resolveQqsDisplayAndGridTiles_handleAutoCustomWidgetsAndScroll() {
        val allTiles = listOf(widgetTile, wifi, bluetooth, flashlight, location, hotspot)
        val active = listOf(widgetTile, wifi, bluetooth, flashlight, location)

        val autoFixed = resolveQqsDisplayTiles(
            allKnownTiles = allTiles,
            activeTiles = active,
            customTileIds = emptyList(),
            qqsTileCount = 3,
            horizontalScroll = false
        )
        assertEquals(listOf("wifi", "bluetooth", "flashlight"), autoFixed.map { it.id })

        val customFixed = resolveQqsDisplayTiles(
            allKnownTiles = allTiles,
            activeTiles = active,
            customTileIds = listOf("hotspot", "wifi", "app_widget_10", "location"),
            qqsTileCount = 2,
            horizontalScroll = false,
            customLayoutEnabled = true
        )
        assertEquals(listOf("hotspot", "wifi"), customFixed.map { it.id })

        val customGrid = resolveQqsGridTiles(
            allKnownTiles = allTiles,
            activeTiles = active,
            customTileIds = listOf("hotspot", "app_widget_10", "wifi", "location"),
            customLayoutEnabled = true,
            qqsTileCount = 2,
            horizontalScroll = false
        )
        assertEquals(listOf("hotspot", "app_widget_10", "wifi", "location"), customGrid.map { it.id })
        assertTrue(customGrid.all { it.isVisible })

        val customScroll = resolveQqsDisplayTiles(
            allKnownTiles = allTiles,
            activeTiles = active,
            customTileIds = listOf("hotspot", "wifi", "location"),
            qqsTileCount = 2,
            horizontalScroll = true
        )
        assertEquals(listOf("hotspot", "wifi", "location"), customScroll.map { it.id })
    }

    @Test
    fun computeSinglePageQqsPlacements_packsAllTilesOnPageZeroWithNoPageOverflow() {
        val tiles = listOf(wifi, bluetooth, flashlight, location, hotspot, widgetTile)
        val (placed, displayRows) = computeSinglePageQqsPlacements(
            tiles = tiles,
            spans = mapOf("wifi" to TileGridSpan(2, 2)),
            explicitPositions = mapOf("hotspot" to TileGridPosition(pageIndex = 2, col = 1, row = 1)),
            allowOverlapMode = false,
            columns = 4,
            minRows = 1
        )
        assertEquals(tiles.size, placed.size)
        assertTrue(placed.all { it.pageIndex == 0 })
        assertTrue(displayRows >= 2)
    }

    @Test
    fun resolveComplicationCellShapeDimensions_preservesSquareAspectRatioWhenOutsideLabelShrinksHeight() {
        val (resolvedW, resolvedH) = resolveComplicationCellShapeDimensions(
            tileWidth = 176.dp,
            tileHeight = 170.dp,
            shapeWidth = 152.dp,
            shapeHeight = 152.dp,
            showOutsideLabel = true,
            labelReserveDp = 36.dp
        )
        assertEquals(134f, resolvedH.value, 0.5f)
        assertEquals(resolvedH.value, resolvedW.value, 0.5f)
    }

    @Test
    fun editModeTileStudio_switchesToClassicAdaptedQqsEditorWithWidgetsSpansRowsAndIndependentState() {
        val activeList = listOf(wifi, bluetooth, flashlight, location)
        val inactiveList = listOf(hotspot, widgetTile)
        var gridMutated = false

        composeRule.setContent {
            QuickPanelTheme {
                CompositionLocalProvider(LocalIsDarkTheme provides false) {
                    val scrollState = rememberScrollState()
                    Box(modifier = Modifier.verticalScroll(scrollState)) {
                        EditModeTileStudio(
                            activeTiles = activeList,
                            inactiveTiles = inactiveList,
                            gridLayout = QsGridLayout.GRID_4X3,
                            editScrollState = scrollState,
                            onTilesUpdated = { _, _ -> gridMutated = true },
                            onDone = {}
                        )
                    }
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("edit_studio_mode_qqs").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        // Combined compact card exposes Rows and Icons / Row steppers side by side
        composeRule.onNodeWithTag("edit_studio_qqs_controls_strip").assertIsDisplayed()
        composeRule.onNodeWithText("QQS TILES (4)").assertIsDisplayed()
        composeRule.onNodeWithTag("qqs_editor_count_dec").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertEquals(3, PanelPreferences.qqsTileCount.value)
        composeRule.onNodeWithTag("qqs_editor_count_inc").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("qqs_editor_count_inc").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("qqs_editor_count_inc").performClick()
        composeRule.waitForIdle()
        assertEquals(6, PanelPreferences.qqsTileCount.value)

        // Options and Sync QS buttons are removed from the QQS strip
        assertTrue(
            composeRule.onAllNodesWithTag("qqs_editor_options_toggle_btn")
                .fetchSemanticsNodes()
                .isEmpty()
        )
        assertTrue(
            composeRule.onAllNodesWithTag("qqs_editor_sync_auto_button")
                .fetchSemanticsNodes()
                .isEmpty()
        )

        composeRule.onNodeWithTag("available_add_app_widget_btn").performScrollTo().assertIsDisplayed()

        // Increment QQS grid rows to 2
        composeRule.onNodeWithTag("qqs_editor_rows_inc").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(2, PanelPreferences.qqsRowCount.value)
        assertTrue(PanelPreferences.qqsCustomLayoutEnabled.value)
        assertTrue(
            composeRule.onAllNodesWithTag("qqs_editor_sync_auto_button")
                .fetchSemanticsNodes()
                .isEmpty()
        )

        // Add hotspot & App Widget from Available Tiles into QQS without mutating Full QS
        composeRule.onNodeWithText("Hotspot").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Weather Widget").performScrollTo().performClick()
        composeRule.waitForIdle()

        val qqsIds = PanelPreferences.qqsCustomTileIds.value
        assertTrue(qqsIds.contains("hotspot"))
        assertTrue(qqsIds.contains("app_widget_10"))
        assertFalse(gridMutated)
        composeRule.onNodeWithText("QQS TILES (${qqsIds.size})").performScrollTo().assertIsDisplayed()

        // Active QQS tiles expose 2D resize handle & UnifiedTileCustomizePopup
        composeRule.onNodeWithTag("tile_resize_handle_hotspot").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("tile_customize_button_hotspot").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("unified_tile_tab_shape").assertIsDisplayed()
        composeRule.onNodeWithTag("unified_tile_customize_done_btn").performClick()
        composeRule.waitForIdle()

        // Switch back to QS Grid mode
        composeRule.onNodeWithTag("edit_studio_mode_qs_grid").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertTrue(
            composeRule.onAllNodesWithTag("edit_studio_qqs_controls_strip")
                .fetchSemanticsNodes()
                .isEmpty()
        )
    }

    @Test
    fun editModeTileStudio_qqsHasNoPageSupportAndRenders2x2TileStrictlySquare() {
        PanelPreferences.setQqsTileCount(context, 4)
        PanelPreferences.setQqsRowCount(context, 1)
        PanelPreferences.setAdvancedAllowOverlapEditing(context, true)
        PanelPreferences.setQqsTileCellSpan(context, "wifi", 2, 2)
        PanelPreferences.setQqsCustomTileIds(
            context = context,
            ids = listOf("wifi", "bluetooth", "flashlight", "location", "hotspot"),
            markCustomEnabled = true
        )

        composeRule.setContent {
            QuickPanelTheme {
                CompositionLocalProvider(LocalIsDarkTheme provides false) {
                    val scrollState = rememberScrollState()
                    Box(modifier = Modifier.verticalScroll(scrollState)) {
                        EditModeTileStudio(
                            activeTiles = listOf(wifi, bluetooth, flashlight, location),
                            inactiveTiles = listOf(hotspot, widgetTile),
                            gridLayout = QsGridLayout.GRID_4X3,
                            editScrollState = scrollState,
                            onTilesUpdated = { _, _ -> },
                            onDone = {}
                        )
                    }
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("edit_studio_mode_qqs").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        // No QQS page headers or Add Blank Page button even with overflow tiles & overlap mode
        assertTrue(composeRule.onAllNodesWithText("PAGE 1").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("PAGE 2").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithTag("edit_studio_add_overlap_page_button").fetchSemanticsNodes().isEmpty())

        // 2x2 tile in QQS editor must be strictly 1:1 square
        val wifiShapeBounds = composeRule.onNodeWithTag("tile_shape_wifi").getUnclippedBoundsInRoot()
        assertTrue("Expected positive 2x2 tile width", wifiShapeBounds.width > 48.dp)
        assertTrue(
            "Expected 2x2 QQS editor tile to be 1:1 square, got ${wifiShapeBounds.width} x ${wifiShapeBounds.height}",
            abs(wifiShapeBounds.width.value - wifiShapeBounds.height.value) <= 1.5f
        )
    }

    @Test
    fun unifiedQsPanel_collapsedQqsPreservesClassicSingleRowLayoutForStandard1RowCustomOrder() {
        PanelPreferences.setQqsTileCount(context, 4)
        PanelPreferences.setQqsRowCount(context, 1)
        PanelPreferences.setQqsCustomTileIds(
            context = context,
            ids = listOf("hotspot", "wifi", "bluetooth", "flashlight"),
            markCustomEnabled = true
        )

        composeRule.setContent {
            QuickPanelTheme {
                CompositionLocalProvider(LocalIsDarkTheme provides false) {
                    UnifiedQsPanel(
                        expansionStage = QsExpansionStage.QQS,
                        tiles = listOf(wifi, bluetooth, flashlight, location, hotspot),
                        gridLayout = QsGridLayout.GRID_4X3,
                        brightness = 128,
                        onBrightnessChange = {},
                        onTileClick = {},
                        onTileLongClick = {},
                        onExpandFull = {},
                        onCollapseToQqs = {},
                        onClosePanel = {},
                        notifications = emptyList(),
                        isNotificationPermissionGranted = false,
                        onNotificationClick = {},
                        onNotificationDismiss = {},
                        onNotificationActionClick = {},
                        onDismissAllNotifications = {},
                        onRequestNotificationAccess = {}
                    )
                }
            }
        }

        composeRule.waitForIdle()
        // Classic single-row QQS layout is used (NOT the 2D advanced grid)
        assertTrue(
            composeRule.onAllNodesWithTag("qqs_advanced_grid")
                .fetchSemanticsNodes()
                .isEmpty()
        )
        composeRule.onNodeWithTag("tile_hotspot").assertIsDisplayed()
        composeRule.onNodeWithTag("tile_wifi").assertIsDisplayed()
    }

    @Test
    fun unifiedQsPanel_collapsedQqsUsesSinglePageCompact2dGridAndRenders2x2TileStrictlySquare() {
        PanelPreferences.setQqsTileCount(context, 4)
        PanelPreferences.setQqsRowCount(context, 2)
        PanelPreferences.setQqsTileCellSpan(context, "wifi", 2, 2)
        PanelPreferences.setQqsCustomTileIds(
            context = context,
            ids = listOf("wifi", "app_widget_10", "bluetooth", "flashlight", "location"),
            markCustomEnabled = true
        )

        composeRule.setContent {
            QuickPanelTheme {
                CompositionLocalProvider(LocalIsDarkTheme provides false) {
                    UnifiedQsPanel(
                        expansionStage = QsExpansionStage.QQS,
                        tiles = listOf(wifi, bluetooth, flashlight, location, widgetTile),
                        gridLayout = QsGridLayout.GRID_4X3,
                        brightness = 128,
                        onBrightnessChange = {},
                        onTileClick = {},
                        onTileLongClick = {},
                        onExpandFull = {},
                        onCollapseToQqs = {},
                        onClosePanel = {},
                        notifications = emptyList(),
                        isNotificationPermissionGranted = false,
                        onNotificationClick = {},
                        onNotificationDismiss = {},
                        onNotificationActionClick = {},
                        onDismissAllNotifications = {},
                        onRequestNotificationAccess = {}
                    )
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("qqs_advanced_grid").assertIsDisplayed()
        assertTrue(
            composeRule.onAllNodesWithTag("qqs_advanced_grid_pager")
                .fetchSemanticsNodes()
                .isEmpty()
        )

        // 2x2 tile in collapsed QQS must be strictly 1:1 square
        val wifiShapeBounds = composeRule
            .onNodeWithTag("tile_shape_wifi", useUnmergedTree = true)
            .getUnclippedBoundsInRoot()
        assertTrue("Expected positive collapsed 2x2 tile width", wifiShapeBounds.width > 48.dp)
        assertTrue(
            "Expected 2x2 collapsed QQS tile to be 1:1 square, got ${wifiShapeBounds.width} x ${wifiShapeBounds.height}",
            abs(wifiShapeBounds.width.value - wifiShapeBounds.height.value) <= 1.5f
        )
    }
}
