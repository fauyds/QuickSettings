package com.example.ui.overlay

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AirplanemodeActive
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.DoNotDisturbOn
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.data.PanelPreferences
import com.example.model.BrightnessTileSliderStyle
import com.example.model.COMP_CLIPBOARD_SNIPPET_BASE_ID
import com.example.model.COMP_EXPANDABLE_ROW_BASE_ID
import com.example.model.COMP_NOTES_BASE_ID
import com.example.model.COMP_PHOTO_BASE_ID
import com.example.model.COMP_RANDOMIZER_BASE_ID
import com.example.model.COMP_TEXT_NAME_BASE_ID
import com.example.model.COMP_TILT_FLUID_BASE_ID
import com.example.model.ExpandableRowComplicationConfig
import com.example.model.ExpandableRowLayoutMode
import com.example.model.FolderCollapsedStyle
import com.example.model.FolderSpanCategory
import com.example.model.QsGridLayout
import com.example.model.QsTileModel
import com.example.model.TileCategory
import com.example.model.TileCornerStyle
import com.example.model.TileState
import com.example.system.ComplicationDataHub
import com.example.ui.shape.QsShapeManager
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.QuickPanelTheme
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
@Config(sdk = [33])
class SessionBugFixesAndRemovalsTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        PanelPreferences.init(context)
        PanelPreferences.setExperimentalAdvancedEditMode(context, true)
        ComplicationDataHub.init(context)
        ComplicationDataHub.closeAllExpandedFolders()
    }

    @Test
    fun rowHeightMode_hidesPlusAndResetButtonsAndMatchesDoneButtonHeight() {
        val activeTile = QsTileModel(
            id = "wifi",
            label = "Wi-Fi",
            subtitle = "Home",
            state = TileState.ACTIVE,
            category = TileCategory.CONNECTIVITY
        )

        composeRule.setContent {
            QuickPanelTheme {
                CompositionLocalProvider(LocalIsDarkTheme provides false) {
                    val scrollState = rememberScrollState()
                    EditModeTileStudio(
                        activeTiles = listOf(activeTile),
                        inactiveTiles = emptyList(),
                        gridLayout = QsGridLayout.GRID_4X3,
                        editScrollState = scrollState,
                        onTilesUpdated = { _, _ -> },
                        onDone = {}
                    )
                }
            }
        }

        composeRule.waitForIdle()
        // Before entering Row Height mode: Reset and + are visible
        composeRule.onNodeWithTag("edit_studio_reset_layout_button").assertIsDisplayed()
        composeRule.onNodeWithTag("edit_studio_plus_menu_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        // Enter Row Height mode
        composeRule.onNodeWithTag("edit_studio_menu_row_height_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        // Reset and + are hidden, Rows button is visible and matches Done height (40.dp)
        assertTrue(
            composeRule.onAllNodesWithTag("edit_studio_reset_layout_button")
                .fetchSemanticsNodes().isEmpty()
        )
        assertTrue(
            composeRule.onAllNodesWithTag("edit_studio_plus_menu_button")
                .fetchSemanticsNodes().isEmpty()
        )
        val rowsBounds = composeRule.onNodeWithTag("edit_studio_exit_row_height_mode_button")
            .assertIsDisplayed()
            .getUnclippedBoundsInRoot()
        val doneBounds = composeRule.onNodeWithTag("inline_done_button")
            .assertIsDisplayed()
            .getUnclippedBoundsInRoot()

        val rowsHeight = rowsBounds.bottom - rowsBounds.top
        val doneHeight = doneBounds.bottom - doneBounds.top
        assertTrue(
            "Expected Rows height ($rowsHeight) to match Done height ($doneHeight)",
            kotlin.math.abs((rowsHeight - doneHeight).value) <= 1f
        )

        // Exiting Row Height mode restores Reset and +
        composeRule.onNodeWithTag("edit_studio_exit_row_height_mode_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("edit_studio_reset_layout_button").assertIsDisplayed()
        composeRule.onNodeWithTag("edit_studio_plus_menu_button").assertIsDisplayed()
    }

    @Test
    fun expandableFolderRowLayout_rendersAllItemsInSingleHorizontalRow() {
        val folderId = "comp_expandable_row__inst_row_layout"
        val itemIds = listOf("wifi", "bluetooth", "flashlight", "dnd", "airplane", "location")
        val cfg = ExpandableRowComplicationConfig(
            label = "Quick Row",
            itemTileIds = itemIds,
            layoutMode = ExpandableRowLayoutMode.ROW
        )
        assertEquals(6, resolveFolderGridColumns(cfg, itemIds.size))

        ComplicationDataHub.updateExpandableRowConfig(folderId) { cfg }

        val sampleTiles = listOf(
            QsTileModel(folderId, "Quick Row", "6 items", TileState.INACTIVE, TileCategory.COMPLICATION, Icons.Default.MoreHoriz),
            QsTileModel("wifi", "Wi-Fi", "On", TileState.ACTIVE, TileCategory.SYSTEM, Icons.Default.Wifi),
            QsTileModel("bluetooth", "Bluetooth", "Off", TileState.INACTIVE, TileCategory.SYSTEM, Icons.Default.Bluetooth),
            QsTileModel("flashlight", "Flashlight", "Off", TileState.INACTIVE, TileCategory.SYSTEM, Icons.Default.FlashlightOn),
            QsTileModel("dnd", "DND", "Off", TileState.INACTIVE, TileCategory.SYSTEM, Icons.Default.DoNotDisturbOn),
            QsTileModel("airplane", "Airplane", "Off", TileState.INACTIVE, TileCategory.SYSTEM, Icons.Default.AirplanemodeActive),
            QsTileModel("location", "Location", "On", TileState.ACTIVE, TileCategory.SYSTEM, Icons.Default.LocationOn)
        )

        composeRule.setContent {
            val activeFolderId by ComplicationDataHub.activeExpandedFolderId.collectAsState()
            val anchors = remember { mutableStateMapOf<String, Rect>() }
            QuickPanelTheme {
                Box(modifier = Modifier.size(width = 380.dp, height = 560.dp)) {
                    ExpandableFolderFloatingOverlay(
                        activeFolderId = activeFolderId,
                        allTiles = sampleTiles,
                        anchorBoundsMap = anchors,
                        onDismiss = { ComplicationDataHub.closeAllExpandedFolders() },
                        onNestedTileClick = {},
                        onNestedTileLongClick = {}
                    )
                }
            }
        }

        ComplicationDataHub.toggleExpandableRow(folderId)
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("expandable_folder_row_layout_$folderId").assertIsDisplayed()
        assertTrue(
            composeRule.onAllNodesWithTag("expandable_folder_grid_layout_$folderId")
                .fetchSemanticsNodes().isEmpty()
        )

        val firstBounds = composeRule.onNodeWithTag("expandable_row_item_${folderId}_wifi")
            .getUnclippedBoundsInRoot()
        val lastBounds = composeRule.onNodeWithTag("expandable_row_item_${folderId}_location")
            .getUnclippedBoundsInRoot()

        assertTrue(
            "Expected items on same horizontal row (first.top=${firstBounds.top}, last.top=${lastBounds.top})",
            kotlin.math.abs((firstBounds.top - lastBounds.top).value) <= 2f
        )
        assertTrue(
            "Expected last item to be placed right of first item (first.left=${firstBounds.left}, last.left=${lastBounds.left})",
            lastBounds.left > firstBounds.left
        )
    }

    @Test
    fun expandableFolderRowVsGrid_threeItems_rendersDistinctCompactHorizontalStrip() {
        val folderId = "comp_expandable_row__inst_row_vs_grid_3"
        val itemIds = listOf("wifi", "bluetooth", "flashlight")
        ComplicationDataHub.updateExpandableRowConfig(folderId) {
            ExpandableRowComplicationConfig(
                label = "More",
                itemTileIds = itemIds,
                layoutMode = ExpandableRowLayoutMode.GRID,
                gridColumns = 3
            )
        }

        val sampleTiles = listOf(
            QsTileModel(folderId, "More", "3 items", TileState.INACTIVE, TileCategory.COMPLICATION, Icons.Default.MoreHoriz),
            QsTileModel("wifi", "Dark theme", "On", TileState.ACTIVE, TileCategory.SYSTEM, Icons.Default.Wifi),
            QsTileModel("bluetooth", "Bluetooth", "On", TileState.ACTIVE, TileCategory.SYSTEM, Icons.Default.Bluetooth),
            QsTileModel("flashlight", "Battery Saver", "Off", TileState.INACTIVE, TileCategory.SYSTEM, Icons.Default.FlashlightOn)
        )

        composeRule.setContent {
            val activeFolderId by ComplicationDataHub.activeExpandedFolderId.collectAsState()
            val anchors = remember { mutableStateMapOf<String, Rect>() }
            QuickPanelTheme {
                Box(modifier = Modifier.size(width = 380.dp, height = 560.dp)) {
                    ExpandableFolderFloatingOverlay(
                        activeFolderId = activeFolderId,
                        allTiles = sampleTiles,
                        anchorBoundsMap = anchors,
                        onDismiss = { ComplicationDataHub.closeAllExpandedFolders() },
                        onNestedTileClick = {},
                        onNestedTileLongClick = {}
                    )
                }
            }
        }

        ComplicationDataHub.toggleExpandableRow(folderId)
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("expandable_folder_grid_layout_$folderId").assertIsDisplayed()
        val gridCardBounds = composeRule.onNodeWithTag("expandable_folder_card_$folderId").getUnclippedBoundsInRoot()
        val gridWidth = gridCardBounds.right - gridCardBounds.left
        val gridHeight = gridCardBounds.bottom - gridCardBounds.top

        // Switch the exact same 3-item folder to ROW layout
        ComplicationDataHub.setExpandableRowLayoutMode(folderId, ExpandableRowLayoutMode.ROW)
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("expandable_folder_row_layout_$folderId").assertIsDisplayed()
        assertTrue(
            composeRule.onAllNodesWithTag("expandable_folder_grid_layout_$folderId")
                .fetchSemanticsNodes().isEmpty()
        )
        val rowCardBounds = composeRule.onNodeWithTag("expandable_folder_card_$folderId").getUnclippedBoundsInRoot()
        val rowWidth = rowCardBounds.right - rowCardBounds.left
        val rowHeight = rowCardBounds.bottom - rowCardBounds.top

        assertTrue(
            "Expected ROW strip width ($rowWidth) to be wider than GRID card width ($gridWidth)",
            rowWidth > gridWidth
        )
        assertTrue(
            "Expected ROW strip height ($rowHeight) to be more compact than GRID card height ($gridHeight)",
            rowHeight < gridHeight
        )
    }

    @Test
    fun folderCollapsedStyle_compactMiniGridArrowRemovedAndMigrated() {
        val compactStyles = FolderCollapsedStyle.stylesForSpan(FolderSpanCategory.COMPACT)
        assertFalse(compactStyles.any { it.id == "compact_mini_grid_arrow" })
        assertEquals(
            FolderCollapsedStyle.COMPACT_MINI_GRID_2X2,
            FolderCollapsedStyle.fromIdForSpan("compact_mini_grid_arrow", FolderSpanCategory.COMPACT)
        )
    }

    @Test
    fun unifiedTileCustomizePopup_removedCategoriesPerComplicationType() {
        var tileState by mutableStateOf(
            QsTileModel(
                id = COMP_PHOTO_BASE_ID,
                label = "Photo",
                subtitle = "",
                state = TileState.INACTIVE,
                category = TileCategory.COMPLICATION
            )
        )
        var colSpanState by mutableStateOf(2)
        var rowSpanState by mutableStateOf(2)

        composeRule.setContent {
            QuickPanelTheme {
                CompositionLocalProvider(LocalIsDarkTheme provides false) {
                    UnifiedTileCustomizePopup(
                        tile = tileState,
                        colSpan = colSpanState,
                        rowSpan = rowSpanState,
                        currentPerTileShapeId = null,
                        globalShapeId = "circle",
                        currentLargeStyle = null,
                        currentCornerStyle = null,
                        currentInsideStyle = null,
                        currentBrightnessSliderStyle = BrightnessTileSliderStyle.MATERIAL_3,
                        globalReplaceXmlWithRounded = false,
                        globalActiveCornerDp = 22f,
                        globalInactiveCornerDp = 22f,
                        onSelectShape = {},
                        onLargeStyleChange = {},
                        onCornerStyleChange = {},
                        onInsideStyleChange = {},
                        onSelectBrightnessSliderStyle = {},
                        onDismiss = {}
                    )
                }
            }
        }

        fun assertAbsent(tag: String, contextLabel: String) {
            assertTrue(
                "Expected $tag to be absent for $contextLabel",
                composeRule.onAllNodesWithTag(tag).fetchSemanticsNodes().isEmpty()
            )
        }

        // Photo: no Comp Style, no Top Rim, no Preset; inside has no Elements, no Layout
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("unified_tile_tab_style").performClick()
        composeRule.waitForIdle()
        assertAbsent("unified_tile_cat_complication_style", "Photo")
        assertAbsent("unified_tile_cat_top_rim", "Photo")
        assertAbsent("unified_tile_cat_preset", "Photo")
        composeRule.onNodeWithTag("unified_tile_tab_inside").performClick()
        composeRule.waitForIdle()
        assertAbsent("unified_tile_cat_comp_inside_elements", "Photo")
        assertAbsent("unified_tile_cat_comp_inside_layout", "Photo")

        // Clipboard, Note, Tilt Fluid Pill: no Comp Style, no Elements, no Layout
        listOf(
            COMP_CLIPBOARD_SNIPPET_BASE_ID to "Clipboard",
            COMP_NOTES_BASE_ID to "Note",
            COMP_TILT_FLUID_BASE_ID to "Tilt Fluid"
        ).forEach { (id, label) ->
            val useManualClock = id == COMP_TILT_FLUID_BASE_ID
            if (useManualClock) composeRule.mainClock.autoAdvance = false
            try {
                fun settle() {
                    if (useManualClock) {
                        repeat(4) { composeRule.mainClock.advanceTimeByFrame() }
                    } else {
                        composeRule.waitForIdle()
                    }
                }
                tileState = QsTileModel(id, label, "", TileState.INACTIVE, TileCategory.COMPLICATION)
                colSpanState = 2
                rowSpanState = 1
                settle()
                composeRule.onNodeWithTag("unified_tile_tab_style").performClick()
                settle()
                assertAbsent("unified_tile_cat_complication_style", label)
                composeRule.onNodeWithTag("unified_tile_tab_inside").performClick()
                settle()
                assertAbsent("unified_tile_cat_comp_inside_elements", label)
                assertAbsent("unified_tile_cat_comp_inside_layout", label)
            } finally {
                if (useManualClock) composeRule.mainClock.autoAdvance = true
            }
        }

        // Title/Name and Randomizer: no Comp Style
        listOf(
            COMP_TEXT_NAME_BASE_ID to "Title/Name",
            COMP_RANDOMIZER_BASE_ID to "Randomizer"
        ).forEach { (id, label) ->
            tileState = QsTileModel(id, label, "", TileState.INACTIVE, TileCategory.COMPLICATION)
            colSpanState = 2
            rowSpanState = 1
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("unified_tile_tab_style").performClick()
            composeRule.waitForIdle()
            assertAbsent("unified_tile_cat_complication_style", label)
        }

        // Battery: no Elements in Inside tab
        tileState = QsTileModel(BATTERY_COMPLICATION_TILE_ID, "Battery", "80%", TileState.ACTIVE, TileCategory.COMPLICATION)
        colSpanState = 2
        rowSpanState = 1
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("unified_tile_tab_inside").performClick()
        composeRule.waitForIdle()
        assertAbsent("unified_tile_cat_comp_inside_elements", "Battery")

        // Expandable Tile: no Elements, Icon Pos, Backdrop, or Layout in Inside tab
        tileState = QsTileModel(COMP_EXPANDABLE_ROW_BASE_ID, "More", "3 items", TileState.INACTIVE, TileCategory.COMPLICATION)
        colSpanState = 1
        rowSpanState = 1
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("unified_tile_tab_inside").performClick()
        composeRule.waitForIdle()
        assertAbsent("unified_tile_cat_comp_inside_elements", "Expandable Tile")
        assertAbsent("unified_tile_cat_comp_inside_layout", "Expandable Tile")
        assertAbsent("unified_tile_cat_inside_icon_pos", "Expandable Tile")
        assertAbsent("unified_tile_cat_inside_icon_bg", "Expandable Tile")
    }

    @Test
    fun longBrightnessSlider_hidesPercentageForPillGradientPillAndMinimalWhileVolumeShowsIt() {
        var style by mutableStateOf(BrightnessTileSliderStyle.PILL)
        var kind by mutableStateOf(ComplicationSliderKind.BRIGHTNESS)

        composeRule.setContent {
            QuickPanelTheme {
                CompositionLocalProvider(LocalIsDarkTheme provides false) {
                    BrightnessComplicationSliderTile(
                        brightness = 64,
                        minBrightness = 0,
                        maxBrightness = 100,
                        isVertical = false,
                        style = style,
                        cornerDp = 24f,
                        accentColor = Color(0xFF4285F4),
                        inactiveTrackColor = Color(0xFF333333),
                        isInteractive = true,
                        sliderKind = kind,
                        onBrightnessChange = {},
                        modifier = Modifier.size(width = 220.dp, height = 64.dp)
                    )
                }
            }
        }

        listOf(
            BrightnessTileSliderStyle.PILL,
            BrightnessTileSliderStyle.GRADIENT_PILL,
            BrightnessTileSliderStyle.MINIMAL
        ).forEach { targetStyle ->
            kind = ComplicationSliderKind.BRIGHTNESS
            style = targetStyle
            composeRule.waitForIdle()
            assertTrue(
                "Expected 64% hidden for Brightness $targetStyle",
                composeRule.onAllNodesWithText("64%").fetchSemanticsNodes().isEmpty()
            )

            kind = ComplicationSliderKind.VOLUME
            composeRule.waitForIdle()
            composeRule.onNodeWithText("64%").assertIsDisplayed()
        }
    }

    @Test
    fun expandableRowHeaderCell_displaysDragHoldOverlayWhenProgressActive() {
        val folderId = "comp_expandable_row__inst_drag_hold"
        var holdProgress by mutableStateOf(0f)

        composeRule.setContent {
            QuickPanelTheme {
                ExpandableRowHeaderCell(
                    tile = QsTileModel(
                        id = folderId,
                        label = "More",
                        subtitle = "0 items",
                        state = TileState.INACTIVE,
                        category = TileCategory.COMPLICATION,
                        iconVector = Icons.Default.MoreHoriz
                    ),
                    isExpanded = false,
                    cornerDp = 22f,
                    accentColor = Color(0xFF4285F4),
                    inactiveTrackColor = Color(0xFF333333),
                    isInteractive = false,
                    tileWidth = 84.dp,
                    tileHeight = 84.dp,
                    shapeWidth = 84.dp,
                    shapeHeight = 84.dp,
                    dragHoldProgress = holdProgress,
                    dragHoldTileLabel = "Wi-Fi"
                )
            }
        }

        composeRule.waitForIdle()
        assertTrue(
            composeRule.onAllNodesWithTag("expandable_row_drag_hold_overlay_$folderId")
                .fetchSemanticsNodes().isEmpty()
        )

        holdProgress = 0.55f
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("expandable_row_drag_hold_overlay_$folderId").assertIsDisplayed()
    }

    @Test
    fun resolvedQsTileShapesState_resolvesGlobalPerTileAndRoundedOverrides() {
        val shapes = QsShapeManager.allShapes.value
        val state = ResolvedQsTileShapesState(
            enabledTileShapeId = "squircle",
            disabledTileShapeId = "circle",
            tileCustomShapes = mapOf("wifi" to "clover"),
            tileCustomInactiveShapes = mapOf("bluetooth" to "hexagon"),
            replaceCustomXmlWithRoundedShape = false,
            globalActiveCornerDp = 20f,
            globalInactiveCornerDp = 28f,
            tileCornerStyles = mapOf("flashlight" to TileCornerStyle(replaceXmlWithRounded = true, activeCornerDp = 12f, inactiveCornerDp = 10f)),
            allShapes = shapes
        )

        assertEquals("squircle", state.resolveShapeId("folder_1", isActive = true))
        assertEquals("circle", state.resolveShapeId("folder_1", isActive = false))
        assertEquals("clover", state.resolveShapeId("wifi", isActive = true))
        assertEquals("hexagon", state.resolveShapeId("bluetooth", isActive = false))
        assertEquals("diamond", state.resolveShapeId("folder_1", isActive = true, perTileActiveShapeOverride = "diamond"))
        assertEquals("teardrop", state.resolveShapeId("folder_1", isActive = false, perTileInactiveShapeOverride = "teardrop"))

        val roundedOverride = state.resolveShapeForTile(
            tileId = "flashlight",
            isActive = true,
            allowCustomXmlShape = true
        )
        assertEquals(RoundedCornerShape(12.dp), roundedOverride)

        val nonSquareFallback = state.resolveShapeForTile(
            tileId = "folder_2x1",
            isActive = false,
            allowCustomXmlShape = false,
            fallbackCornerDp = 18f
        )
        assertEquals(RoundedCornerShape(18.dp), nonSquareFallback)
    }
}
