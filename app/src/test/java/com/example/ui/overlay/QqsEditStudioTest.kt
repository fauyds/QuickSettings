package com.example.ui.overlay

import android.content.Context
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import kotlinx.coroutines.runBlocking
import androidx.test.core.app.ApplicationProvider
import com.example.data.PanelPreferences
import com.example.model.ComplicationSublinePlacement
import com.example.model.ComplicationTileModel
import com.example.model.LargeTileCustomStyle
import com.example.model.LargeTileStylePreset
import com.example.model.QsGridLayout
import com.example.model.QsTileModel
import com.example.model.TileCategory
import com.example.model.TileCornerStyle
import com.example.model.TileGridPosition
import com.example.model.TileGridSpan
import com.example.model.TileInsideStyle
import com.example.model.TileState
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.QuickPanelTheme
import com.example.ui.tile.resolveComplicationInsideMetrics
import kotlin.math.abs
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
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
    private val compBattery = QsTileModel(
        id = "comp_battery",
        label = "Battery",
        subtitle = "88%",
        state = TileState.ACTIVE,
        category = TileCategory.COMPLICATION,
        complicationSpec = ComplicationTileModel(
            id = "comp_battery",
            title = "Battery",
            subline = "88%",
            progress = 0.88f,
            sublinePlacement = ComplicationSublinePlacement.INSIDE_RING
        ),
        isVisible = true
    )

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("panel_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences("quickpanel_prefs", Context.MODE_PRIVATE).edit().clear().commit()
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

        // Combined compact card exposes Rows, Icon Size (center), and Icons / Row steppers
        composeRule.onNodeWithTag("edit_studio_qqs_controls_strip").assertIsDisplayed()
        composeRule.onNodeWithText("QQS TILES (4)").assertIsDisplayed()
        val initialSize = PanelPreferences.qqsTileSize.value
        composeRule.onNodeWithTag("qqs_editor_size_inc").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertEquals(initialSize + 2, PanelPreferences.qqsTileSize.value)
        composeRule.onNodeWithTag("qqs_editor_size_dec").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertEquals(initialSize, PanelPreferences.qqsTileSize.value)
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

        assertTrue(
            composeRule.onAllNodesWithTag("available_add_app_widget_btn")
                .fetchSemanticsNodes()
                .isEmpty()
        )
        assertTrue(
            composeRule.onAllNodesWithText("Add unlimited")
                .fetchSemanticsNodes()
                .isEmpty()
        )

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

    @Test
    fun qqsStylingIsCompletelySeparatedFromQsForTilesWidgetsComplicationsAndCopyPaste() {
        // Configure Full QS styles for a regular tile, widget, and complication
        val qsTileStyle = LargeTileCustomStyle(preset = LargeTileStylePreset.OUTLINE, customAccentArgb = 0xFF1E88E5.toInt())
        val qsWidgetStyle = LargeTileCustomStyle(contentPaddingDp = 10f, widthScale = 0.85f)
        val qsCompStyle = LargeTileCustomStyle(preset = LargeTileStylePreset.GLASS, widthScale = 1.2f)

        PanelPreferences.setTileCustomActiveShapeId(context, "wifi", "circle")
        PanelPreferences.setTileCustomInactiveShapeId(context, "wifi", "squircle")
        PanelPreferences.setTileCornerStyle(context, "wifi", TileCornerStyle(replaceXmlWithRounded = true, activeCornerDp = 12f))
        PanelPreferences.setLargeTileCustomStyle(context, "wifi", qsTileStyle)
        PanelPreferences.setTileInsideStyle(context, "wifi", TileInsideStyle(iconSizeDp = 22f, hideLabel = false))

        PanelPreferences.setLargeTileCustomStyle(context, "app_widget_10", qsWidgetStyle)
        PanelPreferences.setTileCornerStyle(context, "app_widget_10", TileCornerStyle(activeCornerDp = 18f))

        PanelPreferences.setLargeTileCustomStyle(context, "comp_battery", qsCompStyle)
        PanelPreferences.setTileInsideStyle(context, "comp_battery", TileInsideStyle(iconSizeDp = 24f))

        // Configure distinct QQS styles for the exact same IDs
        val qqsTileStyle = LargeTileCustomStyle(preset = LargeTileStylePreset.TONAL, customAccentArgb = 0xFFE53935.toInt())
        val qqsWidgetStyle = LargeTileCustomStyle(contentPaddingDp = 2f, widthScale = 0.65f, removeBackground = true)
        val qqsCompStyle = LargeTileCustomStyle(preset = LargeTileStylePreset.CONTRAST, widthScale = 1.4f)

        PanelPreferences.setQqsTileCustomActiveShapeId(context, "wifi", "clover")
        PanelPreferences.setQqsTileCustomInactiveShapeId(context, "wifi", "hexagon")
        PanelPreferences.setQqsTileCornerStyle(context, "wifi", TileCornerStyle(replaceXmlWithRounded = true, activeCornerDp = 26f))
        PanelPreferences.setQqsLargeTileCustomStyle(context, "wifi", qqsTileStyle)
        PanelPreferences.setQqsTileInsideStyle(context, "wifi", TileInsideStyle(iconSizeDp = 30f, hideLabel = true))

        PanelPreferences.setQqsLargeTileCustomStyle(context, "app_widget_10", qqsWidgetStyle)
        PanelPreferences.setQqsTileCornerStyle(context, "app_widget_10", TileCornerStyle(activeCornerDp = 8f))

        PanelPreferences.setQqsLargeTileCustomStyle(context, "comp_battery", qqsCompStyle)
        PanelPreferences.setQqsTileInsideStyle(context, "comp_battery", TileInsideStyle(iconSizeDp = 28f, hideSubtitle = true))

        // Reload from SharedPreferences to verify both sets persist independently
        PanelPreferences.init(context, forceRefresh = true)

        assertEquals("circle", PanelPreferences.tileCustomShapes.value["wifi"])
        assertEquals("clover", PanelPreferences.qqsTileCustomShapes.value["wifi"])
        assertEquals("squircle", PanelPreferences.tileCustomInactiveShapes.value["wifi"])
        assertEquals("hexagon", PanelPreferences.qqsTileCustomInactiveShapes.value["wifi"])
        assertEquals(12f, PanelPreferences.tileCornerStyles.value["wifi"]?.activeCornerDp ?: 0f, 0.01f)
        assertEquals(26f, PanelPreferences.qqsTileCornerStyles.value["wifi"]?.activeCornerDp ?: 0f, 0.01f)
        assertEquals(LargeTileStylePreset.OUTLINE, PanelPreferences.largeTileStyles.value["wifi"]?.preset)
        assertEquals(LargeTileStylePreset.TONAL, PanelPreferences.qqsLargeTileStyles.value["wifi"]?.preset)
        assertEquals(22f, PanelPreferences.tileInsideStyles.value["wifi"]?.iconSizeDp ?: 0f, 0.01f)
        assertEquals(30f, PanelPreferences.qqsTileInsideStyles.value["wifi"]?.iconSizeDp ?: 0f, 0.01f)

        assertEquals(0.85f, PanelPreferences.largeTileStyles.value["app_widget_10"]?.widthScale ?: 0f, 0.01f)
        assertEquals(0.65f, PanelPreferences.qqsLargeTileStyles.value["app_widget_10"]?.widthScale ?: 0f, 0.01f)
        assertEquals(18f, PanelPreferences.tileCornerStyles.value["app_widget_10"]?.activeCornerDp ?: 0f, 0.01f)
        assertEquals(8f, PanelPreferences.qqsTileCornerStyles.value["app_widget_10"]?.activeCornerDp ?: 0f, 0.01f)

        assertEquals(LargeTileStylePreset.GLASS, PanelPreferences.largeTileStyles.value["comp_battery"]?.preset)
        assertEquals(LargeTileStylePreset.CONTRAST, PanelPreferences.qqsLargeTileStyles.value["comp_battery"]?.preset)
        assertEquals(24f, PanelPreferences.tileInsideStyles.value["comp_battery"]?.iconSizeDp ?: 0f, 0.01f)
        assertEquals(28f, PanelPreferences.qqsTileInsideStyles.value["comp_battery"]?.iconSizeDp ?: 0f, 0.01f)

        // Batch copy/paste in QQS mode must only read and mutate QQS style maps
        val qqsSnapshot = captureTileStyleSnapshot("wifi", "Wi-Fi", isQqs = true)
        assertEquals("clover", qqsSnapshot.activeShapeId)
        assertEquals(LargeTileStylePreset.TONAL, qqsSnapshot.largeStyle?.preset)

        applyCopiedTileStyleToTargets(
            context = context,
            snapshot = qqsSnapshot,
            targetTileIds = listOf("bluetooth"),
            selectedParameters = TileStyleCopyParameter.entries.toSet(),
            isQqs = true
        )
        assertEquals("clover", PanelPreferences.qqsTileCustomShapes.value["bluetooth"])
        assertEquals(LargeTileStylePreset.TONAL, PanelPreferences.qqsLargeTileStyles.value["bluetooth"]?.preset)
        assertNull(PanelPreferences.tileCustomShapes.value["bluetooth"])
        assertNull(PanelPreferences.largeTileStyles.value["bluetooth"])

        // Resetting single tile and all QQS styles must never alter Full QS styles
        PanelPreferences.resetQqsTileStylingOptions(context, "wifi")
        assertNull(PanelPreferences.qqsTileCustomShapes.value["wifi"])
        assertEquals("circle", PanelPreferences.tileCustomShapes.value["wifi"])

        PanelPreferences.resetAllQqsTileStyles(context)
        assertTrue(PanelPreferences.qqsLargeTileStyles.value.isEmpty())
        assertTrue(PanelPreferences.qqsTileInsideStyles.value.isEmpty())
        assertEquals(LargeTileStylePreset.OUTLINE, PanelPreferences.largeTileStyles.value["wifi"]?.preset)
        assertEquals(0.85f, PanelPreferences.largeTileStyles.value["app_widget_10"]?.widthScale ?: 0f, 0.01f)
        assertEquals(LargeTileStylePreset.GLASS, PanelPreferences.largeTileStyles.value["comp_battery"]?.preset)
    }

    @Test
    fun layoutPresetSavesAndRestoresAllSevenQqsItemsAlongsideFullQs() {
        // Full QS configuration
        val qsActive = listOf(wifi, bluetooth, compBattery, widgetTile)
        val qsSpans = mapOf("wifi" to TileGridSpan(2, 1), "app_widget_10" to TileGridSpan(2, 2))
        val qsPositions = mapOf("wifi" to TileGridPosition(0, 0, 0), "app_widget_10" to TileGridPosition(0, 2, 0))
        PanelPreferences.setTileCellSpansBatch(context, qsSpans)
        PanelPreferences.setAdvancedTilePositions(context, qsPositions)
        PanelPreferences.setLargeTileCustomStyle(context, "wifi", LargeTileCustomStyle(preset = LargeTileStylePreset.OUTLINE))

        // All 7 QQS items to save:
        // 1. QQS layout (custom enabled, tile IDs, spans, positions, row heights)
        val qqsActive = listOf(hotspot, compBattery, widgetTile, wifi)
        val qqsSpans = mapOf(
            "hotspot" to TileGridSpan(2, 1),
            "app_widget_10" to TileGridSpan(2, 2),
            "comp_battery" to TileGridSpan(1, 1)
        )
        val qqsPositions = mapOf(
            "hotspot" to TileGridPosition(0, 0, 0),
            "app_widget_10" to TileGridPosition(0, 2, 0),
            "comp_battery" to TileGridPosition(0, 0, 1)
        )
        PanelPreferences.setQqsCustomTileIds(context, qqsActive.map { it.id }, markCustomEnabled = true)
        PanelPreferences.setQqsTileCellSpansBatch(context, qqsSpans)
        PanelPreferences.setQqsAdvancedTilePositions(context, qqsPositions)
        PanelPreferences.setQqsPageRowHeightsBatch(context, mapOf("0_0" to 92f, "0_1" to 108f))

        // 2. QQS icon styling
        PanelPreferences.setQqsTileCustomActiveShapeId(context, "wifi", "clover")
        PanelPreferences.setQqsTileCornerStyle(context, "hotspot", TileCornerStyle(replaceXmlWithRounded = true, activeCornerDp = 20f))
        PanelPreferences.setQqsLargeTileCustomStyle(context, "hotspot", LargeTileCustomStyle(preset = LargeTileStylePreset.TONAL))
        PanelPreferences.setQqsTileInsideStyle(context, "hotspot", TileInsideStyle(iconSizeDp = 29f, hideLabel = true))

        // 3. QQS widget styling
        PanelPreferences.setQqsLargeTileCustomStyle(context, "app_widget_10", LargeTileCustomStyle(contentPaddingDp = 4f, widthScale = 0.75f, removeBackground = true))
        PanelPreferences.setQqsTileCornerStyle(context, "app_widget_10", TileCornerStyle(activeCornerDp = 14f))

        // 4. QQS complication styling
        PanelPreferences.setQqsLargeTileCustomStyle(context, "comp_battery", LargeTileCustomStyle(preset = LargeTileStylePreset.CONTRAST, widthScale = 1.15f))
        PanelPreferences.setQqsTileInsideStyle(context, "comp_battery", TileInsideStyle(iconSizeDp = 27f))

        // 5. QQS rows, 6. QQS tile size, 7. QQS icons/row
        PanelPreferences.setQqsRowCount(context, 3)
        PanelPreferences.setQqsTileSize(context, 58)
        PanelPreferences.setQqsTileCount(context, 5)

        // Save preset
        val saved = PanelPreferences.saveCustomLayoutPreset(
            context = context,
            name = "Full QQS + QS Setup",
            activeTiles = qsActive,
            tileSpansOverride = qsSpans,
            tilePositionsOverride = qsPositions,
            qqsActiveTiles = qqsActive,
            qqsTileSpansOverride = qqsSpans,
            qqsTilePositionsOverride = qqsPositions
        )
        assertTrue(saved.qqsSection.isPresent)
        assertEquals(3, saved.qqsSection.rowCount)
        assertEquals(58, saved.qqsSection.tileSizeDp)
        assertEquals(5, saved.qqsSection.iconsPerRow)

        // Mutate and wipe all QS & QQS state to totally different values, and reload presets from disk
        PanelPreferences.resetAdvancedTileLayout(context)
        PanelPreferences.resetQqsAdvancedLayout(context)
        PanelPreferences.setLargeTileCustomStyle(context, "wifi", null)
        PanelPreferences.setQqsRowCount(context, 1)
        PanelPreferences.setQqsTileSize(context, 44)
        PanelPreferences.setQqsTileCount(context, 4)
        PanelPreferences.init(context, forceRefresh = true)

        val reloadedPreset = PanelPreferences.savedLayoutPresets.value.firstOrNull { it.id == saved.id }
        assertNotNull("Expected saved layout preset to persist across reload", reloadedPreset)

        val result = PanelPreferences.applyCustomLayoutPreset(
            context = context,
            preset = reloadedPreset!!,
            currentActiveTiles = listOf(wifi, bluetooth),
            currentInactiveTiles = listOf(flashlight, location, hotspot, compBattery, widgetTile)
        )

        // Verify Full QS restored alongside QQS
        assertEquals(listOf("wifi", "bluetooth", "comp_battery", "app_widget_10"), result.activeTiles.map { it.id })
        assertEquals(TileGridSpan(2, 1), PanelPreferences.tileCellSpans.value["wifi"])
        assertEquals(LargeTileStylePreset.OUTLINE, PanelPreferences.largeTileStyles.value["wifi"]?.preset)

        // 1. QQS layout restored (both state flows & result)
        assertTrue(PanelPreferences.qqsCustomLayoutEnabled.value)
        assertEquals(listOf("hotspot", "comp_battery", "app_widget_10", "wifi"), PanelPreferences.qqsCustomTileIds.value)
        assertEquals(listOf("hotspot", "comp_battery", "app_widget_10", "wifi"), result.qqsActiveTiles.map { it.id })
        assertEquals(TileGridSpan(2, 1), PanelPreferences.qqsTileCellSpans.value["hotspot"])
        assertEquals(TileGridSpan(2, 2), PanelPreferences.qqsTileCellSpans.value["app_widget_10"])
        assertEquals(TileGridPosition(0, 2, 0), PanelPreferences.qqsAdvancedTilePositions.value["app_widget_10"])
        assertEquals(TileGridPosition(0, 0, 1), result.qqsTilePositions["comp_battery"])
        assertEquals(92f, PanelPreferences.qqsPageRowHeights.value["0_0"] ?: 0f, 0.01f)
        assertEquals(108f, PanelPreferences.qqsPageRowHeights.value["0_1"] ?: 0f, 0.01f)

        // 2. QQS icon styling restored
        assertEquals("clover", PanelPreferences.qqsTileCustomShapes.value["wifi"])
        assertEquals(20f, PanelPreferences.qqsTileCornerStyles.value["hotspot"]?.activeCornerDp ?: 0f, 0.01f)
        assertEquals(LargeTileStylePreset.TONAL, PanelPreferences.qqsLargeTileStyles.value["hotspot"]?.preset)
        assertEquals(29f, PanelPreferences.qqsTileInsideStyles.value["hotspot"]?.iconSizeDp ?: 0f, 0.01f)

        // 3. QQS widget styling restored
        assertEquals(0.75f, PanelPreferences.qqsLargeTileStyles.value["app_widget_10"]?.widthScale ?: 0f, 0.01f)
        assertEquals(true, PanelPreferences.qqsLargeTileStyles.value["app_widget_10"]?.removeBackground)
        assertEquals(14f, PanelPreferences.qqsTileCornerStyles.value["app_widget_10"]?.activeCornerDp ?: 0f, 0.01f)

        // 4. QQS complication styling restored
        assertEquals(LargeTileStylePreset.CONTRAST, PanelPreferences.qqsLargeTileStyles.value["comp_battery"]?.preset)
        assertEquals(1.15f, PanelPreferences.qqsLargeTileStyles.value["comp_battery"]?.widthScale ?: 0f, 0.01f)
        assertEquals(27f, PanelPreferences.qqsTileInsideStyles.value["comp_battery"]?.iconSizeDp ?: 0f, 0.01f)

        // 5. QQS rows, 6. QQS tile size, 7. QQS icons/row restored
        assertEquals(3, PanelPreferences.qqsRowCount.value)
        assertEquals(58, PanelPreferences.qqsTileSize.value)
        assertEquals(5, PanelPreferences.qqsTileCount.value)
    }

    @Test
    fun complication1x1InsideIconMetricsAreGenerouslyProportionedAndFitWithinArc() {
        val standard56 = resolveComplicationInsideMetrics(
            boxWidthDp = 56f,
            boxHeightDp = 56f,
            strokeWidthDp = 3f,
            showProgressArc = true,
            sublineText = "88%",
            isCompactHeader = false
        )
        val safeHeight56 = 56f - (3f + 2.5f) * 2f
        assertTrue("Expected 56dp 1x1 complication inside icon >= 22dp, got ${standard56.iconSizeDp}", standard56.iconSizeDp >= 22f)
        assertTrue(
            "Expected 56dp inside content to stay within arc safe height",
            standard56.iconSizeDp + standard56.sublineFontSizeSp * 1.25f + standard56.verticalGapDp <= safeHeight56 + 0.01f
        )

        val large64 = resolveComplicationInsideMetrics(
            boxWidthDp = 64f,
            boxHeightDp = 64f,
            strokeWidthDp = 3f,
            showProgressArc = true,
            sublineText = "88%",
            isCompactHeader = false
        )
        val safeHeight64 = 64f - (3f + 2.5f) * 2f
        assertTrue("Expected 64dp 1x1 complication inside icon >= 26dp, got ${large64.iconSizeDp}", large64.iconSizeDp >= 26f)
        assertTrue(
            "Expected 64dp inside content to stay within arc safe height",
            large64.iconSizeDp + large64.sublineFontSizeSp * 1.25f + large64.verticalGapDp <= safeHeight64 + 0.01f
        )

        val compact46 = resolveComplicationInsideMetrics(
            boxWidthDp = 46f,
            boxHeightDp = 46f,
            strokeWidthDp = 2.6f,
            showProgressArc = true,
            sublineText = "88%",
            isCompactHeader = true
        )
        val safeHeight46 = 46f - (2.6f + 2.5f) * 2f
        assertTrue(
            "Expected 46dp compact 1x1 complication inside icon >= 19dp, got ${compact46.iconSizeDp}",
            compact46.iconSizeDp >= 19f
        )
        assertTrue(
            "Expected 46dp inside content to stay within arc safe height",
            compact46.iconSizeDp + compact46.sublineFontSizeSp * 1.25f + compact46.verticalGapDp <= safeHeight46 + 0.01f
        )
    }

    @Test
    fun editModeTileStudio_scrolledDragOverlayStaysAlignedWithPointerWithoutTeleportingUp() {
        val activeList = listOf(wifi, bluetooth, flashlight, location, compBattery)
        val inactiveList = listOf(hotspot, widgetTile)
        lateinit var scrollStateRef: ScrollState

        composeRule.setContent {
            QuickPanelTheme {
                CompositionLocalProvider(LocalIsDarkTheme provides false) {
                    val scrollState = rememberScrollState()
                    scrollStateRef = scrollState
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(520.dp)
                            .verticalScroll(scrollState)
                    ) {
                        EditModeTileStudio(
                            activeTiles = activeList,
                            inactiveTiles = inactiveList,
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
        // Scroll EditModeTileStudio upward past the viewport top so boundsInRoot() would be clipped
        val targetScrollPx = 220.coerceAtMost(scrollStateRef.maxValue)
        assertTrue("Expected scrollable editor content, maxValue=${scrollStateRef.maxValue}", targetScrollPx >= 120)
        composeRule.runOnIdle {
            runBlocking { scrollStateRef.scrollTo(targetScrollPx) }
        }
        composeRule.waitForIdle()
        assertEquals(targetScrollPx, scrollStateRef.value)

        // Start a long-press drag on the battery complication while scrolled and move downward by 48dp
        val compNode = composeRule.onNodeWithTag("adv_edit_tile_comp_battery", useUnmergedTree = true)
        val beforeBounds = compNode.getUnclippedBoundsInRoot()
        val beforeCenterYDp = (beforeBounds.top.value + beforeBounds.bottom.value) * 0.5f
        val dragDeltaYDp = 48f
        val dragDeltaYPx = with(composeRule.density) { dragDeltaYDp.dp.toPx() }

        compNode.performTouchInput {
            down(center)
            advanceEventTime(viewConfiguration.longPressTimeoutMillis + 80L)
            moveBy(Offset(0f, dragDeltaYPx))
        }
        composeRule.waitForIdle()

        val overlayBounds = composeRule
            .onNodeWithTag("edit_studio_floating_drag_overlay", useUnmergedTree = true)
            .getUnclippedBoundsInRoot()
        val overlayCenterYDp = (overlayBounds.top.value + overlayBounds.bottom.value) * 0.5f
        val expectedCenterYDp = beforeCenterYDp + dragDeltaYDp

        // Previously, boundsInRoot().topLeft clipped to the viewport top and teleported the overlay
        // upward by the entire scroll distance (~73dp+). With positionInRoot(), it stays aligned.
        assertTrue(
            "Expected floating drag overlay centerY (~$expectedCenterYDp dp) to match dragged pointer " +
                "without teleporting up (actual=$overlayCenterYDp dp, scrollPx=$targetScrollPx)",
            abs(overlayCenterYDp - expectedCenterYDp) <= 10f
        )

        // Release drag cleanly
        compNode.performTouchInput { up() }
        composeRule.waitForIdle()
        assertTrue(
            composeRule.onAllNodesWithTag("edit_studio_floating_drag_overlay", useUnmergedTree = true)
                .fetchSemanticsNodes()
                .isEmpty()
        )
    }
}

