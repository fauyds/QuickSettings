package com.example.ui.overlay

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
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
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.Timer
import com.example.model.COMP_APP_LAUNCHER_BASE_ID
import com.example.model.COMP_CHECKLIST_BASE_ID
import com.example.model.COMP_COUNTDOWN_BASE_ID
import com.example.model.COMP_GOAL_PROGRESS_BASE_ID
import com.example.model.COMP_GRID_BASE_ID
import com.example.model.COMP_HABIT_COUNTER_BASE_ID
import com.example.model.COMP_NOTIFICATION_RADAR_BASE_ID
import com.example.model.COMP_STOPWATCH_BASE_ID
import com.example.model.COMP_TILE_GRID_BASE_ID
import com.example.model.COMP_TIMER_BASE_ID
import com.example.model.ComplicationLayoutMode
import com.example.model.ComplicationLayoutStyle
import com.example.model.ComplicationSublinePlacement
import com.example.model.ComplicationTileModel
import com.example.model.TileInsideLabelPosition
import com.example.system.ComplicationSnapshot
import androidx.compose.material.icons.filled.Description
import com.example.model.AppLauncherShortcut
import com.example.model.TextNameComplicationConfig
import com.example.model.TileGridPosition
import com.example.model.TileGridSpan
import com.example.model.isComplicationInstanceId
import com.example.ui.shape.QsShapeManager
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.QuickPanelTheme
import com.example.ui.tile.ComplicationTileView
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
    fun expandableFolderRowLayout_rendersAllItemsInVerticalList() {
        val folderId = "comp_expandable_row__inst_row_layout"
        val itemIds = listOf("wifi", "bluetooth", "flashlight", "dnd", "airplane", "location")
        val cfg = ExpandableRowComplicationConfig(
            label = "Quick Row",
            itemTileIds = itemIds,
            layoutMode = ExpandableRowLayoutMode.ROW
        )
        assertEquals(1, resolveFolderGridColumns(cfg, itemIds.size))
        assertEquals(6, cfg.computeRowCount())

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
        val secondBounds = composeRule.onNodeWithTag("expandable_row_item_${folderId}_bluetooth")
            .getUnclippedBoundsInRoot()
        val lastBounds = composeRule.onNodeWithTag("expandable_row_item_${folderId}_location")
            .getUnclippedBoundsInRoot()

        assertTrue(
            "Expected items aligned in single vertical column (first.left=${firstBounds.left}, second.left=${secondBounds.left})",
            kotlin.math.abs((firstBounds.left - secondBounds.left).value) <= 2f
        )
        assertTrue(
            "Expected second item stacked below first item (first.top=${firstBounds.top}, second.top=${secondBounds.top})",
            secondBounds.top > firstBounds.top
        )
        assertTrue(
            "Expected last item stacked below second item (second.top=${secondBounds.top}, last.top=${lastBounds.top})",
            lastBounds.top > secondBounds.top
        )
    }

    @Test
    fun expandableFolderRowVsGrid_threeItems_rendersDistinctVerticalRowList() {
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
        val gridHeight = gridCardBounds.bottom - gridCardBounds.top

        // Switch the exact same 3-item folder to ROW layout (vertical list of rows)
        ComplicationDataHub.setExpandableRowLayoutMode(folderId, ExpandableRowLayoutMode.ROW)
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("expandable_folder_row_layout_$folderId").assertIsDisplayed()
        assertTrue(
            composeRule.onAllNodesWithTag("expandable_folder_grid_layout_$folderId")
                .fetchSemanticsNodes().isEmpty()
        )
        val rowCardBounds = composeRule.onNodeWithTag("expandable_folder_card_$folderId").getUnclippedBoundsInRoot()
        val rowHeight = rowCardBounds.bottom - rowCardBounds.top
        val item1 = composeRule.onNodeWithTag("expandable_row_item_${folderId}_wifi").getUnclippedBoundsInRoot()
        val item2 = composeRule.onNodeWithTag("expandable_row_item_${folderId}_bluetooth").getUnclippedBoundsInRoot()
        val item3 = composeRule.onNodeWithTag("expandable_row_item_${folderId}_flashlight").getUnclippedBoundsInRoot()

        assertTrue(
            "Expected 3 items stacked vertically (item1.top=${item1.top}, item2.top=${item2.top}, item3.top=${item3.top})",
            item2.top > item1.top && item3.top > item2.top
        )
        assertTrue(
            "Expected vertical ROW list height ($rowHeight) to be taller than 1-row 3-column GRID height ($gridHeight)",
            rowHeight > gridHeight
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

    @Test
    fun resolveInitialMultiComplicationDisplay_returnsNonBlankSublineForMultiComplications() {
        val snapshot = ComplicationSnapshot()
        val multiBaseIds = listOf(
            COMP_COUNTDOWN_BASE_ID,
            COMP_TILE_GRID_BASE_ID,
            COMP_GRID_BASE_ID,
            COMP_TIMER_BASE_ID,
            COMP_STOPWATCH_BASE_ID,
            COMP_NOTES_BASE_ID,
            COMP_CHECKLIST_BASE_ID,
            COMP_APP_LAUNCHER_BASE_ID,
            COMP_HABIT_COUNTER_BASE_ID,
            COMP_GOAL_PROGRESS_BASE_ID,
            COMP_EXPANDABLE_ROW_BASE_ID,
            COMP_RANDOMIZER_BASE_ID,
            COMP_NOTIFICATION_RADAR_BASE_ID,
            COMP_TILT_FLUID_BASE_ID
        )
        multiBaseIds.forEach { baseId ->
            val instanceId = "${baseId}__inst_test_1"
            val display = resolveInitialMultiComplicationDisplay(baseId, instanceId, snapshot)
            assertTrue(
                "Expected non-blank initial subline for $baseId, got '${display.subline}'",
                display.subline.isNotBlank()
            )
        }
    }

    @Test
    fun complicationTileView_1x1AdvancedEditMode_rendersInsideSublineWithAndWithoutBackdrop() {
        val qsModel = ComplicationTileModel(
            id = "comp_battery_qs_1x1",
            title = "Battery",
            subline = "82%",
            progress = 0.82f,
            icon = Icons.Default.BatteryFull,
            isActive = true,
            sublinePlacement = ComplicationSublinePlacement.INSIDE_RING,
            layoutMode = ComplicationLayoutMode.GRID_TILE
        )
        val qqsModel = ComplicationTileModel(
            id = "comp_timer_qqs_1x1",
            title = "Timer",
            subline = "5:00",
            progress = 0.5f,
            icon = Icons.Default.Timer,
            isActive = false,
            sublinePlacement = ComplicationSublinePlacement.INSIDE_RING,
            layoutMode = ComplicationLayoutMode.HEADER_ROW
        )

        var iconBackdropEnabled by mutableStateOf(false)

        composeRule.setContent {
            QuickPanelTheme {
                CompositionLocalProvider(LocalIsDarkTheme provides true) {
                    Column {
                        ComplicationTileView(
                            model = qsModel,
                            showGridCardContainer = false,
                            isInteractive = false,
                            showTitle = false,
                            showBelowSubline = false,
                            showInsideSubline = true,
                            customRingSize = 56.dp,
                            customBoxWidth = 56.dp,
                            customBoxHeight = 56.dp,
                            iconBgEnabled = iconBackdropEnabled
                        )
                        ComplicationTileView(
                            model = qqsModel,
                            showGridCardContainer = false,
                            isInteractive = false,
                            showTitle = false,
                            showBelowSubline = false,
                            showInsideSubline = true,
                            customRingSize = 44.dp,
                            customBoxWidth = 44.dp,
                            customBoxHeight = 44.dp,
                            iconBgEnabled = iconBackdropEnabled
                        )
                    }
                }
            }
        }

        // Without icon backdrop
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("complication_inside_subline_${qsModel.id}", useUnmergedTree = true)
            .assertIsDisplayed()
        composeRule.onNodeWithTag("complication_inside_subline_${qqsModel.id}", useUnmergedTree = true)
            .assertIsDisplayed()

        // With icon backdrop enabled (previously clipped out the subline inside the backdrop box)
        iconBackdropEnabled = true
        composeRule.waitForIdle()
        val qsSublineNode = composeRule.onNodeWithTag(
            "complication_inside_subline_${qsModel.id}",
            useUnmergedTree = true
        ).assertIsDisplayed()
        val qsBounds = qsSublineNode.getUnclippedBoundsInRoot()
        assertTrue("Expected positive height for QS subline", (qsBounds.bottom - qsBounds.top) > 0.dp)

        val qqsSublineNode = composeRule.onNodeWithTag(
            "complication_inside_subline_${qqsModel.id}",
            useUnmergedTree = true
        ).assertIsDisplayed()
        val qqsBounds = qqsSublineNode.getUnclippedBoundsInRoot()
        assertTrue("Expected positive height for QQS subline", (qqsBounds.bottom - qqsBounds.top) > 0.dp)
    }

    @Test
    fun complicationTile1x1_promotesBelowRingInQqsAndDisplaysInsideLabelWhenEnabled() {
        val belowRingTile = QsTileModel(
            id = "comp_below_ring_qqs",
            label = "Battery",
            subtitle = "76%",
            state = TileState.ACTIVE,
            category = TileCategory.COMPLICATION,
            complicationSpec = ComplicationTileModel(
                id = "comp_below_ring_qqs",
                title = "Battery",
                subline = "76%",
                progress = 0.76f,
                icon = Icons.Default.BatteryFull,
                isActive = true,
                sublinePlacement = ComplicationSublinePlacement.BELOW_RING,
                layoutMode = ComplicationLayoutMode.HEADER_ROW
            )
        )
        val insideLabelModel = ComplicationTileModel(
            id = "comp_inside_label_1x1",
            title = "Timer",
            subline = "5:00",
            progress = 0.4f,
            icon = Icons.Default.Timer,
            isActive = true,
            sublinePlacement = ComplicationSublinePlacement.INSIDE_RING,
            layoutMode = ComplicationLayoutMode.GRID_TILE
        )

        composeRule.setContent {
            QuickPanelTheme {
                CompositionLocalProvider(
                    LocalIsDarkTheme provides true,
                    LocalUseQqsTileStyling provides true
                ) {
                    Column {
                        CircularQsTile(
                            tile = belowRingTile,
                            morphProgress = 0f,
                            tileWidth = 52.dp,
                            isInteractive = false,
                            customShapeWidth = 52.dp,
                            customShapeHeight = 52.dp
                        )
                        ComplicationTileView(
                            model = insideLabelModel,
                            showGridCardContainer = false,
                            isInteractive = false,
                            showTitle = false,
                            showBelowSubline = false,
                            showInsideSubline = true,
                            customRingSize = 64.dp,
                            customBoxWidth = 64.dp,
                            customBoxHeight = 64.dp,
                            insideLabelText = "Timer",
                            insideLabelPosition = TileInsideLabelPosition.BOTTOM_CENTER
                        )
                    }
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("complication_inside_subline_${belowRingTile.id}", useUnmergedTree = true)
            .assertIsDisplayed()
        composeRule.onNodeWithTag("complication_inside_label_${insideLabelModel.id}", useUnmergedTree = true)
            .assertIsDisplayed()
    }

    @Test
    fun sizedComplication1x1_compactRingBadgeAndLiquidFill_displayValueAtCompactSize() {
        val ringTile = QsTileModel(
            id = "comp_compact_ring_1x1",
            label = "Battery",
            subtitle = "68%",
            state = TileState.ACTIVE,
            category = TileCategory.COMPLICATION,
            complicationSpec = ComplicationTileModel(
                id = "comp_compact_ring_1x1",
                title = "Battery",
                subline = "68%",
                progress = 0.68f,
                icon = Icons.Default.BatteryFull,
                isActive = true
            )
        )
        val liquidTile = QsTileModel(
            id = "comp_liquid_fill_1x1",
            label = "Timer",
            subtitle = "2:30",
            state = TileState.ACTIVE,
            category = TileCategory.COMPLICATION,
            complicationSpec = ComplicationTileModel(
                id = "comp_liquid_fill_1x1",
                title = "Timer",
                subline = "2:30",
                progress = 0.55f,
                icon = Icons.Default.Timer,
                isActive = true
            )
        )

        composeRule.setContent {
            QuickPanelTheme {
                CompositionLocalProvider(
                    LocalIsDarkTheme provides true,
                    LocalUseQqsTileStyling provides true
                ) {
                    Column {
                        SizedComplicationStyleGridCell(
                            tile = ringTile,
                            style = ComplicationLayoutStyle.COMPACT_RING_BADGE,
                            cornerDp = 16f,
                            accentColor = Color(0xFF4285F4),
                            inactiveTrackColor = Color(0xFF333333),
                            isInteractive = false,
                            largeTileStyle = null,
                            tileWidth = 42.dp,
                            tileHeight = 42.dp,
                            shapeWidth = 42.dp,
                            shapeHeight = 42.dp
                        )
                        SizedComplicationStyleGridCell(
                            tile = liquidTile,
                            style = ComplicationLayoutStyle.LIQUID_FILL,
                            cornerDp = 16f,
                            accentColor = Color(0xFF4285F4),
                            inactiveTrackColor = Color(0xFF333333),
                            isInteractive = false,
                            largeTileStyle = null,
                            tileWidth = 42.dp,
                            tileHeight = 42.dp,
                            shapeWidth = 42.dp,
                            shapeHeight = 42.dp
                        )
                    }
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("sized_comp_value_${ringTile.id}", useUnmergedTree = true)
            .assertIsDisplayed()
        composeRule.onNodeWithTag("sized_comp_value_${liquidTile.id}", useUnmergedTree = true)
            .assertIsDisplayed()
    }

    @Test
    fun resetMultiInstanceToFreshEmpty_clearsPreviouslyConfiguredDataForAllMultiTypes() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        ComplicationDataHub.init(ctx)

        val notesId = "comp_notes__inst_99"
        val folderId = "comp_expandable_row__inst_99"
        val tileGridId = "comp_tile_grid__inst_99"
        val compGridId = "comp_comp_grid__inst_99"
        val checklistId = "comp_checklist__inst_99"
        val appsId = "comp_app_launcher__inst_99"
        val habitId = "comp_habit_counter__inst_99"
        val goalId = "comp_goal_progress__inst_99"
        val photoId = "comp_photo__inst_99"
        val textId = "comp_text_name__inst_99"
        val countdownId = "comp_countdown__inst_99"

        ComplicationDataHub.updateNote(notesId, "Work", "Buy milk")
        ComplicationDataHub.setExpandableRowLabel(folderId, "My Folder")
        ComplicationDataHub.clearExpandableRowItems(folderId)
        ComplicationDataHub.addExpandableRowItem(folderId, "wifi")
        ComplicationDataHub.addExpandableRowItem(folderId, "bluetooth")
        ComplicationDataHub.setTileGridSlotTile(tileGridId, 0, "wifi")
        ComplicationDataHub.setComplicationGridSlotComplication(compGridId, 0, "comp_battery")
        ComplicationDataHub.addChecklistItem(checklistId, "Finish task")
        ComplicationDataHub.setAppLauncherApps(appsId, listOf(AppLauncherShortcut("com.pkg.a", "App A")))
        ComplicationDataHub.updateHabitCounterConfig(habitId, "Water", 2, "cups")
        ComplicationDataHub.incrementHabitCounter(habitId, 4)
        ComplicationDataHub.updateGoalProgressConfig(goalId, "Steps", 100, 10, "k", currentOverride = 40)
        ComplicationDataHub.setPhotoComplicationImage(photoId, "/tmp/non_managed_photo.png")
        ComplicationDataHub.setTextNameText(textId, "Maxim")
        ComplicationDataHub.updateEventCountdown("Launch", System.currentTimeMillis() + 5L * 86_400_000L, countdownId)

        listOf(
            notesId, folderId, tileGridId, compGridId, checklistId, appsId,
            habitId, goalId, photoId, textId, countdownId
        ).forEach { ComplicationDataHub.resetMultiInstanceToFreshEmpty(it) }

        assertFalse(ComplicationDataHub.getNotesConfig(notesId).hasContent)
        assertTrue(ComplicationDataHub.getExpandableRowConfig(folderId).itemTileIds.isEmpty())
        assertEquals(0, ComplicationDataHub.getTileGridConfig(tileGridId).assignedActiveCount)
        assertEquals(0, ComplicationDataHub.getComplicationGridConfig(compGridId).assignedActiveCount)
        assertTrue(ComplicationDataHub.getChecklistConfig(checklistId).items.isEmpty())
        assertTrue(ComplicationDataHub.getAppLauncherConfig(appsId).normalizedApps.isEmpty())
        assertEquals(0, ComplicationDataHub.getHabitCounterConfig(habitId).safeCount)
        assertEquals(0, ComplicationDataHub.getGoalProgressConfig(goalId).safeCurrent)
        assertFalse(ComplicationDataHub.getPhotoConfig(photoId).hasImage)
        assertEquals(TextNameComplicationConfig.DEFAULT_TEXT, ComplicationDataHub.getTextNameConfig(textId).resolvedText)
        val freshCountdown = ComplicationDataHub.snapshot.value.countdownFor(countdownId)
        assertEquals(0L, freshCountdown.targetEpochMs)
        assertEquals("Tap to set", freshCountdown.compactSubline)
    }

    @Test
    fun cloneMultiInstanceData_deepCopiesAndKeepsSourceAndTargetIndependent() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        ComplicationDataHub.init(ctx)

        val srcFolder = "comp_expandable_row__inst_51"
        val dstFolder = "comp_expandable_row__inst_52"
        ComplicationDataHub.setExpandableRowLabel(srcFolder, "QS Folder")
        ComplicationDataHub.clearExpandableRowItems(srcFolder)
        ComplicationDataHub.addExpandableRowItem(srcFolder, "wifi")
        ComplicationDataHub.addExpandableRowItem(srcFolder, "bluetooth")
        ComplicationDataHub.setExpandableRowLayoutMode(srcFolder, ExpandableRowLayoutMode.ROW)

        ComplicationDataHub.cloneMultiInstanceData(srcFolder, dstFolder)

        val cloned = ComplicationDataHub.getExpandableRowConfig(dstFolder)
        assertEquals("QS Folder", cloned.label)
        assertEquals(listOf("wifi", "bluetooth"), cloned.itemTileIds)
        assertEquals(ExpandableRowLayoutMode.ROW, cloned.layoutMode)

        // Mutating target must NOT affect source
        ComplicationDataHub.setExpandableRowLabel(dstFolder, "QQS Folder")
        ComplicationDataHub.clearExpandableRowItems(dstFolder)
        ComplicationDataHub.addExpandableRowItem(dstFolder, "flashlight")
        ComplicationDataHub.setExpandableRowLayoutMode(dstFolder, ExpandableRowLayoutMode.GRID)

        val sourceAfter = ComplicationDataHub.getExpandableRowConfig(srcFolder)
        assertEquals("QS Folder", sourceAfter.label)
        assertEquals(listOf("wifi", "bluetooth"), sourceAfter.itemTileIds)
        assertEquals(ExpandableRowLayoutMode.ROW, sourceAfter.layoutMode)
    }

    @Test
    fun detachSharedMultiInstanceComplicationIds_separatesQsAndQqsAndMigratesQqsStylesAndSpans() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        PanelPreferences.init(ctx)
        ComplicationDataHub.init(ctx)
        PanelPreferences.resetQqsAdvancedLayout(ctx)

        val sharedId = COMP_EXPANDABLE_ROW_BASE_ID
        ComplicationDataHub.setExpandableRowLabel(sharedId, "Shared Tools")
        ComplicationDataHub.clearExpandableRowItems(sharedId)
        ComplicationDataHub.addExpandableRowItem(sharedId, "wifi")
        ComplicationDataHub.addExpandableRowItem(sharedId, "bluetooth")

        PanelPreferences.setQqsCustomTileIds(ctx, listOf("wifi", sharedId), markCustomEnabled = true)
        PanelPreferences.setQqsTileCellSpan(ctx, sharedId, 2, 1)
        PanelPreferences.setQqsAdvancedTilePositions(
            ctx,
            mapOf(sharedId to TileGridPosition(pageIndex = 0, col = 1, row = 0))
        )
        PanelPreferences.setQqsTileCustomShapeId(ctx, sharedId, "squircle")

        val sharedTile = QsTileModel(
            id = sharedId,
            label = "Shared Tools",
            subtitle = "2 items",
            state = TileState.INACTIVE,
            category = TileCategory.COMPLICATION,
            iconVector = Icons.Default.MoreHoriz,
            complicationSpec = ComplicationTileModel(
                id = sharedId,
                title = "Shared Tools",
                subline = "2 items",
                progress = 0.2f,
                icon = Icons.Default.MoreHoriz,
                isActive = false
            )
        )
        val wifiTile = QsTileModel(
            id = "wifi",
            label = "Wi-Fi",
            subtitle = "On",
            state = TileState.ACTIVE,
            category = TileCategory.CONNECTIVITY,
            iconVector = Icons.Default.Wifi
        )

        val result = detachSharedMultiInstanceComplicationIds(
            targetModeTiles = listOf(wifiTile, sharedTile),
            otherModeIds = setOf("wifi", sharedId),
            allKnownIds = setOf("wifi", sharedId),
            onMigrateTileId = { oldId, newId ->
                PanelPreferences.migrateQqsTileIdReferences(ctx, oldId, newId)
            }
        )

        val newQqsFolderId = result.remappedIds[sharedId]
        assertTrue(newQqsFolderId != null && newQqsFolderId != sharedId)
        assertTrue(isComplicationInstanceId(newQqsFolderId))
        assertEquals(listOf("wifi", newQqsFolderId!!), result.updatedTargetTiles.map { it.id })
        assertEquals(listOf("wifi", newQqsFolderId), PanelPreferences.qqsCustomTileIds.value)
        assertEquals(TileGridSpan(2, 1), PanelPreferences.qqsTileCellSpans.value[newQqsFolderId])
        assertNull(PanelPreferences.qqsTileCellSpans.value[sharedId])
        assertEquals(TileGridPosition(0, 1, 0), PanelPreferences.qqsAdvancedTilePositions.value[newQqsFolderId])
        assertEquals("squircle", PanelPreferences.qqsTileCustomShapes.value[newQqsFolderId])

        // Edit the detached QQS folder and verify QS folder stays untouched
        ComplicationDataHub.clearExpandableRowItems(newQqsFolderId)
        ComplicationDataHub.addExpandableRowItem(newQqsFolderId, "flashlight")
        assertEquals(listOf("wifi", "bluetooth"), ComplicationDataHub.getExpandableRowConfig(sharedId).itemTileIds)
        assertEquals(listOf("flashlight"), ComplicationDataHub.getExpandableRowConfig(newQqsFolderId).itemTileIds)
    }

    @Test
    fun presetApply_retainsQqsOnlyAndLandscapeOnlySpawnedMultiInstanceComplicationsInInactive() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        PanelPreferences.init(ctx)
        ComplicationDataHub.init(ctx)

        val baseNotesTile = QsTileModel(
            id = COMP_NOTES_BASE_ID,
            label = "Notes",
            subtitle = "Empty",
            state = TileState.INACTIVE,
            category = TileCategory.COMPLICATION,
            iconVector = Icons.Default.Description,
            complicationSpec = ComplicationTileModel(
                id = COMP_NOTES_BASE_ID,
                title = "Notes",
                subline = "Empty",
                progress = 0f,
                icon = Icons.Default.Description,
                isActive = false
            )
        )
        val qsNotesId = "comp_notes__inst_1"
        val qqsNotesId = "comp_notes__inst_2"
        val landNotesId = "comp_notes__inst_3"

        ComplicationDataHub.updateNote(qsNotesId, "QS Note", "Only in QS")
        ComplicationDataHub.updateNote(qqsNotesId, "QQS Note", "Only in QQS")
        ComplicationDataHub.updateNote(landNotesId, "Landscape Note", "Only in Landscape")

        PanelPreferences.setQqsCustomTileIds(ctx, listOf(qqsNotesId), markCustomEnabled = true)
        PanelPreferences.setQsLandscapeActiveTileIds(ctx, listOf(landNotesId))

        val qsNotesTile = synthesizeComplicationInstanceTile(qsNotesId, baseNotesTile, isVisible = true)
        val preset = PanelPreferences.captureCustomLayoutPreset(
            context = ctx,
            name = "Cross-Mode Multi Instances",
            activeTiles = listOf(qsNotesTile),
            qqsActiveTiles = listOf(synthesizeComplicationInstanceTile(qqsNotesId, baseNotesTile, isVisible = true))
        )

        val applied = PanelPreferences.applyCustomLayoutPreset(
            context = ctx,
            preset = preset,
            currentActiveTiles = emptyList(),
            currentInactiveTiles = listOf(baseNotesTile)
        )

        assertTrue(applied.activeTiles.any { it.id == qsNotesId })
        assertTrue(
            "Expected QQS-only spawned instance to be retained in restoredInactive",
            applied.inactiveTiles.any { it.id == qqsNotesId && !it.isVisible }
        )
        assertTrue(
            "Expected Landscape-only spawned instance to be retained in restoredInactive",
            applied.inactiveTiles.any { it.id == landNotesId && !it.isVisible }
        )

        val resolvedQqs = resolveQqsGridTiles(
            allKnownTiles = applied.activeTiles + applied.inactiveTiles,
            activeTiles = applied.activeTiles,
            customTileIds = PanelPreferences.qqsCustomTileIds.value,
            customLayoutEnabled = PanelPreferences.qqsCustomLayoutEnabled.value,
            qqsTileCount = 4,
            horizontalScroll = false
        )
        assertEquals(listOf(qqsNotesId), resolvedQqs.map { it.id })
    }

    @Test
    fun appVersion_isUpdatedTo4Point0() {
        assertEquals("4.0", com.example.BuildConfig.VERSION_NAME)
        assertEquals(7, com.example.BuildConfig.VERSION_CODE)
    }

    @Test
    fun editModeTileStudio_withSubtitlesInsideAloneAndWithLabelsInside_doesNotCrash() {
        val activeTiles = listOf(
            QsTileModel(
                id = "wifi",
                label = "Wi-Fi",
                subtitle = "HomeNet",
                state = TileState.ACTIVE,
                category = TileCategory.CONNECTIVITY,
                iconVector = Icons.Default.Wifi
            ),
            QsTileModel(
                id = "comp_battery",
                label = "Battery",
                subtitle = "84%",
                state = TileState.ACTIVE,
                category = TileCategory.COMPLICATION,
                iconVector = Icons.Default.BatteryFull,
                complicationSpec = ComplicationTileModel(
                    id = "comp_battery",
                    title = "Battery",
                    subline = "84%",
                    progress = 0.84f,
                    icon = Icons.Default.BatteryFull,
                    isActive = true
                )
            ),
            QsTileModel(
                id = "comp_timer",
                label = "Timer",
                subtitle = "05:00",
                state = TileState.ACTIVE,
                category = TileCategory.COMPLICATION,
                iconVector = Icons.Default.Timer,
                complicationSpec = ComplicationTileModel(
                    id = "comp_timer",
                    title = "Timer",
                    subline = "05:00",
                    progress = 0.5f,
                    icon = Icons.Default.Timer,
                    isActive = true
                )
            )
        )
        val inactiveTiles = listOf(
            QsTileModel(
                id = "bluetooth",
                label = "Bluetooth",
                subtitle = "Off",
                state = TileState.INACTIVE,
                category = TileCategory.CONNECTIVITY,
                iconVector = Icons.Default.Bluetooth,
                isVisible = false
            ),
            QsTileModel(
                id = COMP_NOTES_BASE_ID,
                label = "Notes",
                subtitle = "Tap to edit",
                state = TileState.INACTIVE,
                category = TileCategory.COMPLICATION,
                iconVector = Icons.Default.Description,
                isVisible = false,
                complicationSpec = ComplicationTileModel(
                    id = COMP_NOTES_BASE_ID,
                    title = "Notes",
                    subline = "Tap to edit",
                    progress = 0f,
                    icon = Icons.Default.Description,
                    isActive = false
                )
            ),
            QsTileModel(
                id = COMP_STOPWATCH_BASE_ID,
                label = "Stopwatch",
                subtitle = "00:00",
                state = TileState.INACTIVE,
                category = TileCategory.COMPLICATION,
                iconVector = Icons.Default.Timer,
                isVisible = false,
                complicationSpec = ComplicationTileModel(
                    id = COMP_STOPWATCH_BASE_ID,
                    title = "Stopwatch",
                    subline = "00:00",
                    progress = 0.25f,
                    icon = Icons.Default.Timer,
                    isActive = false
                )
            )
        )

        PanelPreferences.setExperimentalAdvancedEditMode(context, true)
        PanelPreferences.setTileSubtitlesInside(context, true)
        PanelPreferences.setTileLabelsInside(context, true)
        PanelPreferences.setQqsGlobalTileSettings(
            context,
            PanelPreferences.qqsGlobalTileSettings.value.copy(
                labelsInside = true,
                subtitlesInside = true
            )
        )

        var labelsInsideState by mutableStateOf(true)
        var subtitlesInsideState by mutableStateOf(true)

        composeRule.setContent {
            QuickPanelTheme {
                CompositionLocalProvider(LocalIsDarkTheme provides true) {
                    val scrollState = rememberScrollState()
                    Box(modifier = Modifier.size(width = 360.dp, height = 740.dp)) {
                        // Reference state vars to trigger recomposition when toggling modes
                        if (labelsInsideState || subtitlesInsideState) {
                            EditModeTileStudio(
                                activeTiles = activeTiles,
                                inactiveTiles = inactiveTiles,
                                gridLayout = QsGridLayout.GRID_4X3,
                                editScrollState = scrollState,
                                onTilesUpdated = { _, _ -> },
                                onDone = {}
                            )
                        }
                    }
                }
            }
        }

        // Case 1: Both labels inside + subtitles inside enabled when entering tile editor
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("inline_done_button").assertIsDisplayed()

        // Case 2: Only subtitles inside enabled (labels inside off)
        composeRule.runOnIdle {
            PanelPreferences.setTileLabelsInside(context, false)
            PanelPreferences.setTileSubtitlesInside(context, true)
            labelsInsideState = false
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("inline_done_button").assertIsDisplayed()
    }

    @Test
    fun complicationTileView_compactSizesWithInsideLabelAndSubtitle_doesNotCrash() {
        val batteryModel = ComplicationTileModel(
            id = "comp_battery",
            title = "Battery",
            subline = "84%",
            progress = 0.84f,
            icon = Icons.Default.BatteryFull,
            isActive = true
        )

        composeRule.setContent {
            QuickPanelTheme {
                CompositionLocalProvider(LocalIsDarkTheme provides true) {
                    Column {
                        listOf(40.dp, 48.dp, 54.dp, 64.dp).forEach { boxSide ->
                            ComplicationTileView(
                                model = batteryModel,
                                showGridCardContainer = false,
                                isInteractive = false,
                                showTitle = false,
                                showBelowSubline = false,
                                showRingBackground = true,
                                showInsideSubline = true,
                                customRingSize = boxSide,
                                customBoxWidth = boxSide,
                                customBoxHeight = boxSide,
                                customIconSize = 10.dp,
                                iconBgEnabled = true,
                                insideLabelText = "Battery",
                                insideSubtitleText = "84%",
                                insideLabelPosition = TileInsideLabelPosition.BOTTOM_CENTER,
                                insideLabelFontSizeSp = 14f
                            )
                            ComplicationTileView(
                                model = batteryModel,
                                showGridCardContainer = false,
                                isInteractive = false,
                                showTitle = false,
                                showBelowSubline = false,
                                showRingBackground = true,
                                showInsideSubline = true,
                                customRingSize = boxSide,
                                customBoxWidth = boxSide,
                                customBoxHeight = boxSide,
                                iconBgEnabled = false,
                                insideLabelText = null,
                                insideSubtitleText = "84%",
                                insideLabelPosition = TileInsideLabelPosition.BOTTOM_CENTER,
                                insideLabelFontSizeSp = 12f
                            )
                        }
                    }
                }
            }
        }

        composeRule.waitForIdle()
        assertTrue(
            composeRule.onAllNodesWithTag("complication_inside_label_comp_battery", useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        )
        assertTrue(
            composeRule.onAllNodesWithTag("complication_inside_subtitle_comp_battery", useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        )
    }

    @Test
    fun advancedEditMode_availableTilesIgnoreGlobalStylingSettings() {
        val activeTiles = listOf(
            QsTileModel(
                id = "wifi",
                label = "Wi-Fi",
                subtitle = "HomeNet",
                state = TileState.ACTIVE,
                category = TileCategory.CONNECTIVITY,
                iconVector = Icons.Default.Wifi
            )
        )
        val inactiveTiles = listOf(
            QsTileModel(
                id = "bluetooth",
                label = "Bluetooth",
                subtitle = "Ready",
                state = TileState.INACTIVE,
                category = TileCategory.CONNECTIVITY,
                iconVector = Icons.Default.Bluetooth,
                isVisible = false
            ),
            QsTileModel(
                id = "comp_battery",
                label = "Battery",
                subtitle = "84%",
                state = TileState.INACTIVE,
                category = TileCategory.COMPLICATION,
                iconVector = Icons.Default.BatteryFull,
                isVisible = false,
                complicationSpec = ComplicationTileModel(
                    id = "comp_battery",
                    title = "Battery",
                    subline = "84%",
                    progress = 0.84f,
                    icon = Icons.Default.BatteryFull,
                    isActive = false
                )
            )
        )

        PanelPreferences.setExperimentalAdvancedEditMode(context, true)
        PanelPreferences.setDisableLabelsInExpanded(context, true)
        PanelPreferences.setTileLabelsInside(context, true)
        PanelPreferences.setTileSubtitlesInside(context, true)
        PanelPreferences.setHideTileSubtitles(context, true)
        PanelPreferences.setTileIconBgEnabled(context, true)
        PanelPreferences.setReplaceCustomXmlWithRoundedShape(context, true)
        PanelPreferences.setTileOutlineEnabled(context, true)

        composeRule.setContent {
            QuickPanelTheme {
                CompositionLocalProvider(LocalIsDarkTheme provides true) {
                    val scrollState = rememberScrollState()
                    Box(modifier = Modifier.size(width = 360.dp, height = 960.dp)) {
                        EditModeTileStudio(
                            activeTiles = activeTiles,
                            inactiveTiles = inactiveTiles,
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
        assertTrue(
            "Expected Available Tile 'Bluetooth' outside label to remain visible despite global hideLabels",
            composeRule.onAllNodesWithText("Bluetooth", useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        )
        assertTrue(
            "Expected Available Complication 'Battery' outside label to remain visible despite global hideLabels",
            composeRule.onAllNodesWithText("Battery", useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        )
        assertTrue(
            "Expected Available Complication not to render inside label from global tileLabelsInside",
            composeRule.onAllNodesWithTag("complication_inside_label_comp_battery", useUnmergedTree = true)
                .fetchSemanticsNodes().isEmpty()
        )
        assertTrue(
            "Expected Available Complication not to render inside subtitle from global tileSubtitlesInside",
            composeRule.onAllNodesWithTag("complication_inside_subtitle_comp_battery", useUnmergedTree = true)
                .fetchSemanticsNodes().isEmpty()
        )
    }

    @Test
    fun tileOrderPersistence_reconcilesRemovedRegularAndSpawnedComplicationTiles() = kotlinx.coroutines.runBlocking {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        PanelPreferences.init(ctx)
        ComplicationDataHub.init(ctx)
        PanelPreferences.setQqsCustomTileIds(ctx, emptyList(), markCustomEnabled = false)
        PanelPreferences.setQsLandscapeActiveTileIds(ctx, emptyList())

        val db = com.example.data.local.QuickPanelDatabase.getInstance(ctx)
        val dao = db.tileDao()
        dao.clearAllTiles()

        val spawnedNotesId = "comp_notes__inst_1"
        ComplicationDataHub.updateNote(spawnedNotesId, "Temp", "Should be removed")

        dao.insertAll(
            listOf(
                com.example.data.local.TileEntity(
                    tileId = "wifi",
                    label = "Wi-Fi",
                    subtitle = "On",
                    categoryName = TileCategory.CONNECTIVITY.name,
                    orderIndex = 0,
                    isVisible = true,
                    isQqsFavorite = true
                ),
                com.example.data.local.TileEntity(
                    tileId = "bluetooth",
                    label = "Bluetooth",
                    subtitle = "On",
                    categoryName = TileCategory.CONNECTIVITY.name,
                    orderIndex = 1,
                    isVisible = true,
                    isQqsFavorite = true
                ),
                com.example.data.local.TileEntity(
                    tileId = "flashlight",
                    label = "Flashlight",
                    subtitle = "Off",
                    categoryName = TileCategory.SYSTEM.name,
                    orderIndex = 2,
                    isVisible = true,
                    isQqsFavorite = false
                ),
                com.example.data.local.TileEntity(
                    tileId = spawnedNotesId,
                    label = "Notes 1",
                    subtitle = "Temp",
                    categoryName = TileCategory.COMPLICATION.name,
                    orderIndex = 3,
                    isVisible = true,
                    isQqsFavorite = false
                )
            )
        )

        val wifiTile = QsTileModel(
            id = "wifi",
            label = "Wi-Fi",
            subtitle = "On",
            state = TileState.ACTIVE,
            category = TileCategory.CONNECTIVITY,
            iconVector = Icons.Default.Wifi,
            isVisible = true
        )
        val bluetoothTile = QsTileModel(
            id = "bluetooth",
            label = "Bluetooth",
            subtitle = "On",
            state = TileState.INACTIVE,
            category = TileCategory.CONNECTIVITY,
            iconVector = Icons.Default.Bluetooth,
            isVisible = false
        )

        com.example.data.repository.TileOrderPersistence.persistNow(
            context = ctx,
            activeTiles = listOf(wifiTile),
            inactiveTiles = listOf(bluetoothTile)
        )

        val rowsById = dao.getAllTilesOnce().associateBy { it.tileId }
        assertEquals(true, rowsById["wifi"]?.isVisible)
        assertEquals(false, rowsById["bluetooth"]?.isVisible)
        assertEquals(false, rowsById["flashlight"]?.isVisible)
        assertNull(
            "Orphaned spawned multi-instance complication must be deleted from Room so it cannot reappear after Done",
            rowsById[spawnedNotesId]
        )
        assertEquals(listOf("wifi"), PanelPreferences.getSavedActiveTileIds(ctx))
    }

    @Test
    fun advancedEditMode_qqsRemovalInOverlapMode_persistsOnDoneAndDoesNotReappear() {
        val activeTiles = listOf(
            QsTileModel(
                id = "wifi",
                label = "Wi-Fi",
                subtitle = "On",
                state = TileState.ACTIVE,
                category = TileCategory.CONNECTIVITY,
                iconVector = Icons.Default.Wifi,
                isVisible = true
            ),
            QsTileModel(
                id = "bluetooth",
                label = "Bluetooth",
                subtitle = "Off",
                state = TileState.INACTIVE,
                category = TileCategory.CONNECTIVITY,
                iconVector = Icons.Default.Bluetooth,
                isVisible = true
            )
        )

        PanelPreferences.setExperimentalAdvancedEditMode(context, true)
        PanelPreferences.setQqsGlobalTileSettings(
            context,
            PanelPreferences.qqsGlobalTileSettings.value.copy(allowOverlapEditing = true)
        )
        PanelPreferences.setQqsCustomTileIds(context, emptyList(), markCustomEnabled = false)

        var doneCalled = false
        composeRule.setContent {
            QuickPanelTheme {
                CompositionLocalProvider(LocalIsDarkTheme provides true) {
                    val scrollState = rememberScrollState()
                    Box(modifier = Modifier.size(width = 360.dp, height = 800.dp)) {
                        EditModeTileStudio(
                            activeTiles = activeTiles,
                            inactiveTiles = emptyList(),
                            gridLayout = QsGridLayout.GRID_4X3,
                            editScrollState = scrollState,
                            onTilesUpdated = { _, _ -> },
                            onDone = { doneCalled = true }
                        )
                    }
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("edit_studio_mode_qqs").performClick()
        composeRule.waitForIdle()
        val removeButtons = composeRule.onAllNodes(
            androidx.compose.ui.test.hasContentDescription("Remove tile"),
            useUnmergedTree = true
        )
        assertTrue("Expected at least 2 remove buttons in QQS editor", removeButtons.fetchSemanticsNodes().size >= 2)
        removeButtons[1].performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("inline_done_button").performClick()
        composeRule.waitForIdle()

        assertTrue("Expected Done callback to fire", doneCalled)
        assertEquals(
            "Expected removed QQS tile in overlap mode to stay removed after tapping Done",
            listOf("wifi"),
            PanelPreferences.qqsCustomTileIds.value
        )
        assertTrue(PanelPreferences.qqsCustomLayoutEnabled.value)
    }

    @Test
    fun legacySystemAccent_supportedOnlyOnAndroid11AndLower() {
        assertTrue(com.example.ui.theme.LegacySystemAccentResolver.isLegacySystemAccentSupported(android.os.Build.VERSION_CODES.P))
        assertTrue(com.example.ui.theme.LegacySystemAccentResolver.isLegacySystemAccentSupported(android.os.Build.VERSION_CODES.Q))
        assertTrue(com.example.ui.theme.LegacySystemAccentResolver.isLegacySystemAccentSupported(android.os.Build.VERSION_CODES.R))
        assertFalse(com.example.ui.theme.LegacySystemAccentResolver.isLegacySystemAccentSupported(android.os.Build.VERSION_CODES.S))
        assertFalse(com.example.ui.theme.LegacySystemAccentResolver.isLegacySystemAccentSupported(android.os.Build.VERSION_CODES.TIRAMISU))
    }

    @Test
    fun legacySystemAccent_basicSettingsToggleShownOnAndroid11AndPersistsPreference() {
        PanelPreferences.setFollowLegacySystemAccent(context, false)

        composeRule.setContent {
            QuickPanelTheme {
                Box(modifier = Modifier.size(width = 360.dp, height = 800.dp)) {
                    com.example.ui.customizer.BasicSettingsSection(
                        sdkInt = android.os.Build.VERSION_CODES.R
                    )
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("legacy_system_accent_card").assertIsDisplayed()
        composeRule.onNodeWithTag("legacy_system_accent_switch").assertIsDisplayed()

        composeRule.onNodeWithTag("legacy_system_accent_switch").performClick()
        composeRule.waitForIdle()

        assertTrue(PanelPreferences.followLegacySystemAccent.value)
        PanelPreferences.init(context, forceRefresh = true)
        assertTrue(PanelPreferences.followLegacySystemAccent.value)
    }

    @Test
    fun legacySystemAccent_basicSettingsToggleHiddenOnAndroid12Plus() {
        PanelPreferences.setFollowLegacySystemAccent(context, false)

        composeRule.setContent {
            QuickPanelTheme {
                Box(modifier = Modifier.size(width = 360.dp, height = 800.dp)) {
                    com.example.ui.customizer.BasicSettingsSection(
                        sdkInt = android.os.Build.VERSION_CODES.S
                    )
                }
            }
        }

        composeRule.waitForIdle()
        assertEquals(
            0,
            composeRule.onAllNodesWithTag("legacy_system_accent_card").fetchSemanticsNodes().size
        )
    }

    @Test
    fun legacySystemAccent_elementColorsToggleShownOnAndroid10AndHiddenOnAndroid12() {
        var currentSdk by mutableStateOf(android.os.Build.VERSION_CODES.Q)

        composeRule.setContent {
            QuickPanelTheme {
                Box(modifier = Modifier.size(width = 360.dp, height = 800.dp)) {
                    com.example.ui.customizer.ElementColorsScreen(
                        onBackClick = {},
                        sdkInt = currentSdk
                    )
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("legacy_system_accent_card").assertIsDisplayed()

        composeRule.runOnUiThread {
            currentSdk = android.os.Build.VERSION_CODES.S
        }
        composeRule.waitForIdle()
        assertEquals(
            0,
            composeRule.onAllNodesWithTag("legacy_system_accent_card").fetchSemanticsNodes().size
        )
    }

    @Test
    fun legacySystemAccent_resolvesStylesAndWallpapersOverlayAndAppliesToThemeAndMonet() {
        val oceanJson = """{"android.theme.customization.accent_color":"com.android.theme.color.ocean"}"""
        val expectedDarkOcean = 0xFF28BDD7.toInt()
        val expectedLightOcean = 0xFF0C80A7.toInt()

        assertEquals(
            expectedDarkOcean,
            com.example.ui.theme.LegacySystemAccentResolver.resolveAccentFromOverlayJson(oceanJson, isDark = true)
        )
        assertEquals(
            expectedLightOcean,
            com.example.ui.theme.LegacySystemAccentResolver.resolveAccentFromOverlayJson(oceanJson, isDark = false)
        )
        assertEquals(
            0xFFFF5722.toInt(),
            com.example.ui.theme.LegacySystemAccentResolver.resolveAccentFromOverlayJson(
                """{"android.theme.customization.accent_color":"#FF5722"}""",
                isDark = true
            )
        )

        android.provider.Settings.Secure.putString(
            context.contentResolver,
            com.example.ui.theme.LegacySystemAccentResolver.SETTING_THEME_CUSTOMIZATION_OVERLAY_PACKAGES,
            oceanJson
        )

        PanelPreferences.setFollowLegacySystemAccent(context, false)
        val disabledScheme = com.example.ui.theme.getDynamicColorScheme(
            context = context,
            isDark = true,
            dynamicColor = true,
            followLegacySystemAccent = false,
            sdkInt = android.os.Build.VERSION_CODES.R
        )
        assertEquals(com.example.ui.theme.DarkMonetPrimary, disabledScheme.primary)

        PanelPreferences.setFollowLegacySystemAccent(context, true)
        val enabledDarkScheme = com.example.ui.theme.getDynamicColorScheme(
            context = context,
            isDark = true,
            dynamicColor = true,
            followLegacySystemAccent = true,
            sdkInt = android.os.Build.VERSION_CODES.R
        )
        val enabledLightScheme = com.example.ui.theme.getDynamicColorScheme(
            context = context,
            isDark = false,
            dynamicColor = true,
            followLegacySystemAccent = true,
            sdkInt = android.os.Build.VERSION_CODES.P
        )

        assertEquals(Color(expectedDarkOcean), enabledDarkScheme.primary)
        assertEquals(Color(expectedLightOcean), enabledLightScheme.primary)
        assertEquals(
            expectedDarkOcean,
            com.example.ui.notification.MonetThemeHelper.getPrimaryAccent(
                context = context,
                isDark = true,
                sdkInt = android.os.Build.VERSION_CODES.Q
            )
        )
    }

    @Test
    fun legacySystemAccent_followsSystemBackgroundAndUses8PercentGrayInactiveTiles() {
        val accentDark = Color(0xFF28BDD7)
        val darkScheme = com.example.ui.theme.LegacySystemAccentResolver.buildLegacyAccentColorScheme(
            accentColor = accentDark,
            isDark = true,
            systemBackgroundColor = Color.Black
        )
        assertEquals(Color.Black, darkScheme.background)
        assertEquals(Color.Black, darkScheme.surface)
        assertEquals(Color.Black, darkScheme.surfaceVariant)

        val lightScheme = com.example.ui.theme.LegacySystemAccentResolver.buildLegacyAccentColorScheme(
            accentColor = Color(0xFF0C80A7),
            isDark = false,
            systemBackgroundColor = Color.White
        )
        assertEquals(Color.White, lightScheme.background)
        assertEquals(Color.White, lightScheme.surface)
        assertEquals(Color.White, lightScheme.surfaceVariant)

        // Exact 8% gray on pure black (#141414) and pure white (#EBEBEB)
        val darkInactive = com.example.ui.theme.LegacySystemAccentResolver.resolveLegacyInactiveTileColor(
            isDark = true,
            systemBackgroundColor = Color.Black
        )
        val lightInactive = com.example.ui.theme.LegacySystemAccentResolver.resolveLegacyInactiveTileColor(
            isDark = false,
            systemBackgroundColor = Color.White
        )
        assertEquals(0xFF141414.toInt(), darkInactive.toArgb())
        assertEquals(0xFFEBEBEB.toInt(), lightInactive.toArgb())

        // Verify Compose getInactiveTilesElementColor uses 8% gray when Follow Styles & Wallpapers Accent is enabled on API <= 30
        PanelPreferences.setFollowLegacySystemAccent(context, true)
        PanelPreferences.setInactiveTilesUseCustom(context, isDark = true, useCustom = false)
        PanelPreferences.setInactiveTilesColorMode(context, isDark = true, mode = com.example.data.ComplicationArcMonetMode.DEFAULT)
        PanelPreferences.setInactiveTilesHsb(context, isDark = true, hue = 0f, sat = 1f, valFactor = 1f)

        var resolvedComposeInactive = Color.Unspecified
        composeRule.setContent {
            androidx.compose.material3.MaterialTheme(colorScheme = darkScheme) {
                resolvedComposeInactive = com.example.ui.theme.getInactiveTilesElementColor(
                    isDark = true,
                    sdkInt = android.os.Build.VERSION_CODES.R
                )
            }
        }
        composeRule.waitForIdle()
        assertEquals(0xFF141414.toInt(), resolvedComposeInactive.toArgb())

        // Verify MonetThemeHelper follows system background & 8% gray inactive tile color on API <= 30
        val resolvedSysBgDark = com.example.ui.theme.LegacySystemAccentResolver.resolveLegacySystemBackgroundArgb(context, isDark = true)
        assertEquals(
            resolvedSysBgDark,
            com.example.ui.notification.MonetThemeHelper.getSurfaceBackground(
                context = context,
                isDark = true,
                sdkInt = android.os.Build.VERSION_CODES.R
            )
        )
        val expectedMonetInactive = com.example.ui.theme.LegacySystemAccentResolver
            .resolveLegacyInactiveTileColor(isDark = true, systemBackgroundColor = Color(resolvedSysBgDark))
            .toArgb()
        assertEquals(
            expectedMonetInactive,
            com.example.ui.notification.MonetThemeHelper.getInactiveTilesColor(
                context = context,
                isDark = true,
                sdkInt = android.os.Build.VERSION_CODES.R
            )
        )
    }

    @Test
    fun legacyOverlayOverSystemBars_toggleShownOnlyOnAndroid11AndLowerAndPersists() {
        assertTrue(com.example.service.LegacyOverlayWindowHelper.isLegacyOverlayOverSystemBarsSupported(android.os.Build.VERSION_CODES.P))
        assertTrue(com.example.service.LegacyOverlayWindowHelper.isLegacyOverlayOverSystemBarsSupported(android.os.Build.VERSION_CODES.Q))
        assertTrue(com.example.service.LegacyOverlayWindowHelper.isLegacyOverlayOverSystemBarsSupported(android.os.Build.VERSION_CODES.R))
        assertFalse(com.example.service.LegacyOverlayWindowHelper.isLegacyOverlayOverSystemBarsSupported(android.os.Build.VERSION_CODES.S))

        PanelPreferences.setLegacyOverlayOverSystemBars(context, false)
        var currentSdk by mutableStateOf(android.os.Build.VERSION_CODES.R)

        composeRule.setContent {
            QuickPanelTheme {
                Box(modifier = Modifier.size(width = 360.dp, height = 900.dp).verticalScroll(rememberScrollState())) {
                    com.example.ui.customizer.BasicSettingsSection(sdkInt = currentSdk)
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("legacy_overlay_over_system_bars_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("legacy_overlay_over_system_bars_switch").performScrollTo().performClick()
        composeRule.waitForIdle()

        assertTrue(PanelPreferences.legacyOverlayOverSystemBars.value)
        PanelPreferences.init(context, forceRefresh = true)
        assertTrue(PanelPreferences.legacyOverlayOverSystemBars.value)

        composeRule.runOnUiThread {
            currentSdk = android.os.Build.VERSION_CODES.S
        }
        composeRule.waitForIdle()
        assertEquals(
            0,
            composeRule.onAllNodesWithTag("legacy_overlay_over_system_bars_card").fetchSemanticsNodes().size
        )
    }

    @Test
    fun legacyOverlayOverSystemBars_appliesFullscreenWindowAndViewFlagsOnlyOnLegacySdkWhenEnabled() {
        val params = android.view.WindowManager.LayoutParams(
            android.view.WindowManager.LayoutParams.MATCH_PARENT,
            android.view.WindowManager.LayoutParams.MATCH_PARENT
        )
        val view = android.view.View(context)

        // Disabled -> no-op
        com.example.service.LegacyOverlayWindowHelper.applyLegacyOverlayWindowParams(
            context = context,
            params = params,
            windowManager = null,
            enabled = false,
            sdkInt = android.os.Build.VERSION_CODES.R
        )
        assertEquals(android.view.WindowManager.LayoutParams.MATCH_PARENT, params.width)

        // Android 12+ -> no-op even when enabled
        com.example.service.LegacyOverlayWindowHelper.applyLegacyOverlayWindowParams(
            context = context,
            params = params,
            windowManager = null,
            enabled = true,
            sdkInt = android.os.Build.VERSION_CODES.S
        )
        assertEquals(android.view.WindowManager.LayoutParams.MATCH_PARENT, params.width)

        // Android 11 and enabled -> applies fullscreen flags, fitInsetsTypes=0, real display bounds, and view layout flags
        com.example.service.LegacyOverlayWindowHelper.applyLegacyOverlayWindowParams(
            context = context,
            params = params,
            windowManager = null,
            enabled = true,
            sdkInt = android.os.Build.VERSION_CODES.R
        )
        com.example.service.LegacyOverlayWindowHelper.applyLegacyOverlayViewFlags(
            view = view,
            enabled = true,
            sdkInt = android.os.Build.VERSION_CODES.R
        )

        assertTrue((params.flags and android.view.WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN) != 0)
        assertTrue((params.flags and android.view.WindowManager.LayoutParams.FLAG_LAYOUT_INSET_DECOR) != 0)
        assertTrue((params.flags and android.view.WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS) != 0)
        assertTrue((params.flags and android.view.WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS) != 0)
        @Suppress("DEPRECATION")
        assertTrue((params.flags and android.view.WindowManager.LayoutParams.FLAG_FULLSCREEN) != 0)
        assertEquals(0, params.fitInsetsTypes)
        assertEquals(0, params.fitInsetsSides)
        assertTrue(params.isFitInsetsIgnoringVisibility)
        assertTrue(params.width > 0)
        assertTrue(params.height > 0)
        assertFalse(view.fitsSystemWindows)
        @Suppress("DEPRECATION")
        val sysUi = view.systemUiVisibility
        @Suppress("DEPRECATION")
        assertTrue((sysUi and android.view.View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN) != 0)
        @Suppress("DEPRECATION")
        assertTrue((sysUi and android.view.View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION) != 0)
    }

    @Test
    fun material2SettingsDesign_toggleInBasicSettingsPersistsAndUpdatesAppSettingsTheme() {
        PanelPreferences.setMaterial2SettingsDesign(context, false)
        var observedMaterial2: Boolean? = null

        composeRule.setContent {
            com.example.ui.theme.AppSettingsTheme(darkTheme = false) {
                observedMaterial2 = com.example.ui.theme.LocalIsMaterial2Settings.current
                Box(modifier = Modifier.size(width = 360.dp, height = 800.dp)) {
                    com.example.ui.customizer.BasicSettingsSection()
                }
            }
        }

        composeRule.waitForIdle()
        assertEquals(false, observedMaterial2)
        composeRule.onNodeWithTag("material2_settings_design_card").assertIsDisplayed()
        composeRule.onNodeWithTag("material2_settings_design_switch").assertIsDisplayed()

        composeRule.onNodeWithTag("material2_settings_design_switch").performClick()
        composeRule.waitForIdle()

        assertTrue(PanelPreferences.material2SettingsDesign.value)
        assertEquals(true, observedMaterial2)
        PanelPreferences.init(context, forceRefresh = true)
        assertTrue(PanelPreferences.material2SettingsDesign.value)

        // Clean up back to default off
        PanelPreferences.setMaterial2SettingsDesign(context, false)
    }

    @Test
    fun material2SettingsDesign_appliesMaterial2PaletteAnd4dpShapesWhileKeepingQuickPanelThemeIsolated() {
        PanelPreferences.setMaterial2SettingsDesign(context, true)
        var settingsIsMaterial2 = false
        var quickPanelIsMaterial2 = true
        var lightPrimary: Color? = null
        var lightScreenBg: Color? = null
        var lightCardBg: Color? = null
        var lightIconBg: Color? = null
        var lightIconTint: Color? = null
        var darkPrimary: Color? = null
        var darkScreenBg: Color? = null
        var darkCardBg: Color? = null
        var darkIconBg: Color? = null
        var darkIconTint: Color? = null
        var segShape: androidx.compose.ui.graphics.Shape? = null

        val sampleM3IconBg = Color(0xFFE8F0FE)
        val sampleM3IconTint = Color(0xFF174EA6)

        var lightInputBg: Color? = null
        var darkInputBg: Color? = null
        var lightDialogSurface: Color? = null
        var darkDialogSurface: Color? = null
        var m2CardSpacing: androidx.compose.ui.unit.Dp? = null
        var m3CardSpacing: androidx.compose.ui.unit.Dp? = null
        var fourCornerM2Shape: androidx.compose.ui.graphics.Shape? = null

        var m3CardBg: Color? = null
        var m3IconBg: Color? = null
        var m3IconTint: Color? = null

        composeRule.setContent {
            com.example.ui.theme.AppSettingsTheme(darkTheme = false) {
                if (com.example.ui.theme.LocalIsMaterial2Settings.current) {
                    settingsIsMaterial2 = true
                    lightPrimary = androidx.compose.material3.MaterialTheme.colorScheme.primary
                    lightScreenBg = com.example.ui.theme.getSettingsScreenBackgroundColor(isDark = false)
                    lightCardBg = com.example.ui.theme.getSettingsCardBackgroundColor(isDark = false)
                    lightInputBg = com.example.ui.theme.getSettingsInputContainerColor(isDark = false)
                    lightDialogSurface = com.example.ui.theme.ExpressiveTheme.colors.cardSurface
                    m2CardSpacing = com.example.ui.theme.settingsCardSpacing()
                    lightIconBg = com.example.ui.theme.settingsOptionIconBackground(sampleM3IconBg)
                    lightIconTint = com.example.ui.theme.settingsOptionIconTint(sampleM3IconTint)
                    segShape = com.example.ui.theme.SegmentedButtonShapes.animateShape(
                        index = 0,
                        count = 3,
                        isSelected = true
                    )
                    fourCornerM2Shape = com.example.ui.theme.animateExpressiveFourCornerShape(
                        topStart = 24.dp,
                        topEnd = 8.dp,
                        bottomStart = 24.dp,
                        bottomEnd = 8.dp,
                        pressProgress = 0f
                    )
                    QuickPanelTheme(darkTheme = true) {
                        quickPanelIsMaterial2 = com.example.ui.theme.LocalIsMaterial2Settings.current
                    }
                } else {
                    m3CardBg = com.example.ui.theme.getSettingsCardBackgroundColor(isDark = false)
                    m3IconBg = com.example.ui.theme.settingsOptionIconBackground(sampleM3IconBg)
                    m3IconTint = com.example.ui.theme.settingsOptionIconTint(sampleM3IconTint)
                    m3CardSpacing = com.example.ui.theme.settingsCardSpacing()
                }
            }
            com.example.ui.theme.AppSettingsTheme(darkTheme = true) {
                if (com.example.ui.theme.LocalIsMaterial2Settings.current) {
                    darkPrimary = androidx.compose.material3.MaterialTheme.colorScheme.primary
                    darkScreenBg = com.example.ui.theme.getSettingsScreenBackgroundColor(isDark = true)
                    darkCardBg = com.example.ui.theme.getSettingsCardBackgroundColor(isDark = true)
                    darkInputBg = com.example.ui.theme.getSettingsInputContainerColor(isDark = true)
                    darkDialogSurface = com.example.ui.theme.ExpressiveTheme.colors.cardSurface
                    darkIconBg = com.example.ui.theme.settingsOptionIconBackground(sampleM3IconBg)
                    darkIconTint = com.example.ui.theme.settingsOptionIconTint(sampleM3IconTint)
                }
            }
        }

        composeRule.waitForIdle()
        assertTrue("AppSettingsTheme should enable LocalIsMaterial2Settings", settingsIsMaterial2)
        assertFalse("QuickPanelTheme must keep LocalIsMaterial2Settings disabled so QS panel is untouched", quickPanelIsMaterial2)
        assertEquals(Color(0xFF1A73E8), lightPrimary)
        assertEquals(Color.White, lightScreenBg)
        assertEquals(Color.Transparent, lightCardBg)
        org.junit.Assert.assertNotEquals(Color.Transparent, lightInputBg)
        org.junit.Assert.assertNotEquals(Color.Transparent, lightDialogSurface)
        assertEquals(0.dp, m2CardSpacing)
        assertEquals(Color.Transparent, lightIconBg)
        assertEquals(Color(0xFF1A73E8), lightIconTint)
        assertEquals(Color(0xFF8AB4F8), darkPrimary)
        assertEquals(Color(0xFF121212), darkScreenBg)
        assertEquals(Color.Transparent, darkCardBg)
        org.junit.Assert.assertNotEquals(Color.Transparent, darkInputBg)
        org.junit.Assert.assertNotEquals(Color.Transparent, darkDialogSurface)
        assertEquals(Color.Transparent, darkIconBg)
        assertEquals(Color(0xFF8AB4F8), darkIconTint)
        assertEquals(androidx.compose.foundation.shape.RoundedCornerShape(4.dp), segShape)
        assertEquals(androidx.compose.foundation.shape.RoundedCornerShape(4.dp), fourCornerM2Shape)

        // Verify Material 3 mode preserves card surface, spacing, and icon container backgrounds
        PanelPreferences.setMaterial2SettingsDesign(context, false)
        composeRule.waitForIdle()
        org.junit.Assert.assertNotEquals(Color.Transparent, m3CardBg)
        assertEquals(4.dp, m3CardSpacing)
        assertEquals(sampleM3IconBg, m3IconBg)
        assertEquals(sampleM3IconTint, m3IconTint)
    }

    @Test
    fun material2SettingsDesign_customizeHubAndSubPagesRenderWithoutCrashing() {
        PanelPreferences.setMaterial2SettingsDesign(context, true)
        com.example.ui.customizer.CustomizeNavigationState.reset()

        composeRule.setContent {
            com.example.ui.theme.AppSettingsTheme(darkTheme = false) {
                Box(modifier = Modifier.size(width = 360.dp, height = 800.dp)) {
                    com.example.ui.customizer.CustomizeScreen()
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("global_customize_search_input").assertIsDisplayed()
        composeRule.onNodeWithTag("category_btn_basic").assertIsDisplayed()

        composeRule.onNodeWithTag("category_btn_basic").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("back_to_categories_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("material2_settings_design_card").assertIsDisplayed()

        composeRule.onNodeWithTag("back_to_categories_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("category_btn_qs_design").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("qs_design_bento_grid").assertExists()
        composeRule.onNodeWithTag("design_sub_icons").assertIsDisplayed()

        com.example.ui.customizer.CustomizeNavigationState.reset()
        PanelPreferences.setMaterial2SettingsDesign(context, false)
    }

    @Test
    fun material2SettingsDesign_secondarySettingsScreensRenderWithoutCrashing() {
        PanelPreferences.setMaterial2SettingsDesign(context, true)

        composeRule.setContent {
            com.example.ui.theme.AppSettingsTheme(darkTheme = false) {
                androidx.compose.foundation.layout.Column(
                    modifier = Modifier.size(width = 360.dp, height = 1600.dp)
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        com.example.ui.customizer.HiddenNotificationManagerScreen()
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        com.example.ui.customizer.NotificationCategoriesScreen()
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        com.example.ui.customizer.AboutSection()
                    }
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("notif_hub_screen").assertExists()
        composeRule.onNodeWithTag("notification_categories_screen").assertExists()
        composeRule.onNodeWithTag("about_app_header_card").assertExists()

        PanelPreferences.setMaterial2SettingsDesign(context, false)
    }

    @Test
    fun material2SettingsDesign_controlsSwitchSliderAndChoosersFollowMaterial2StylingAndKeepMaterial3Untouched() {
        PanelPreferences.setMaterial2SettingsDesign(context, true)

        var switchChecked by mutableStateOf(false)
        var continuousSlider by mutableStateOf(0.4f)
        var steppedSlider by mutableStateOf(2f)

        var m2SelectedBorder: androidx.compose.foundation.BorderStroke? = null
        var m2UnselectedBorder: androidx.compose.foundation.BorderStroke? = null
        var m2SelectedBg: Color? = null
        var m2SelectedFg: Color? = null
        var m2TabBg: Color? = null
        var m2TabActiveFg: Color? = null
        var m2Primary: Color? = null

        var m3SelectedBorder: androidx.compose.foundation.BorderStroke? = androidx.compose.foundation.BorderStroke(1.dp, Color.Red)
        var m3SelectedBg: Color? = null
        var m3TabBg: Color? = null

        val sampleM3Selected = Color(0xFF6750A4)
        val sampleM3Unselected = Color(0xFFE6E6E6)

        composeRule.setContent {
            com.example.ui.theme.AppSettingsTheme(darkTheme = false) {
                val isM2 = com.example.ui.theme.LocalIsMaterial2Settings.current
                if (isM2) {
                    m2Primary = androidx.compose.material3.MaterialTheme.colorScheme.primary
                    m2SelectedBorder = com.example.ui.theme.settingsChooserBorder(isSelected = true)
                    m2UnselectedBorder = com.example.ui.theme.settingsChooserBorder(isSelected = false)
                    m2SelectedBg = com.example.ui.theme.settingsChooserContainerColor(
                        isSelected = true,
                        material3Selected = sampleM3Selected,
                        material3Unselected = sampleM3Unselected
                    )
                    m2SelectedFg = com.example.ui.theme.settingsChooserContentColor(isSelected = true)
                    m2TabBg = com.example.ui.theme.settingsChooserTabContainerColor(
                        isTabActive = true,
                        material3Selected = sampleM3Selected,
                        material3Unselected = sampleM3Unselected
                    )
                    m2TabActiveFg = com.example.ui.theme.settingsChooserTabContentColor(isTabActive = true)
                } else {
                    m3SelectedBorder = com.example.ui.theme.settingsChooserBorder(isSelected = true)
                    m3SelectedBg = com.example.ui.theme.settingsChooserContainerColor(
                        isSelected = true,
                        material3Selected = sampleM3Selected,
                        material3Unselected = sampleM3Unselected
                    )
                    m3TabBg = com.example.ui.theme.settingsChooserTabContainerColor(
                        isTabActive = true,
                        material3Selected = sampleM3Selected,
                        material3Unselected = sampleM3Unselected
                    )
                }

                androidx.compose.foundation.layout.Column(
                    modifier = Modifier.size(width = 320.dp, height = 400.dp)
                ) {
                    com.example.ui.theme.Switch(
                        checked = switchChecked,
                        onCheckedChange = { switchChecked = it },
                        modifier = Modifier.testTag("m2_test_switch")
                    )
                    com.example.ui.theme.Slider(
                        value = continuousSlider,
                        onValueChange = { continuousSlider = it },
                        modifier = Modifier.testTag("m2_test_slider_continuous")
                    )
                    com.example.ui.theme.Slider(
                        value = steppedSlider,
                        onValueChange = { steppedSlider = it },
                        valueRange = 0f..4f,
                        steps = 3,
                        modifier = Modifier.testTag("m2_test_slider_stepped")
                    )
                    com.example.ui.theme.HorizontalDivider(
                        modifier = Modifier.testTag("m2_test_option_divider")
                    )
                }
            }
        }

        composeRule.waitForIdle()
        // Verify Material 2 Switch toggle semantics and state update
        composeRule.onNodeWithTag("m2_test_switch").assertIsOff()
        composeRule.onNodeWithTag("m2_test_switch").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("m2_test_switch").assertIsOn()
        assertTrue(switchChecked)

        // Verify Material 2 Sliders render cleanly and option dividers are hidden
        composeRule.onNodeWithTag("m2_test_slider_continuous").assertIsDisplayed()
        composeRule.onNodeWithTag("m2_test_slider_stepped").assertIsDisplayed()
        composeRule.onNodeWithTag("m2_test_option_divider").assertDoesNotExist()

        // Verify Material 2 chooser tokens (outlined tint + primary text + flat transparent tabs)
        org.junit.Assert.assertNotNull(m2SelectedBorder)
        org.junit.Assert.assertNotNull(m2UnselectedBorder)
        assertEquals(1.5.dp, m2SelectedBorder?.width)
        assertEquals(1.dp, m2UnselectedBorder?.width)
        assertEquals(m2Primary?.copy(alpha = 0.12f), m2SelectedBg)
        assertEquals(m2Primary, m2SelectedFg)
        assertEquals(Color.Transparent, m2TabBg)
        assertEquals(m2Primary, m2TabActiveFg)

        // Switch back to Material 3 mode and verify M3 chooser/switch/slider/divider remain untouched
        PanelPreferences.setMaterial2SettingsDesign(context, false)
        composeRule.waitForIdle()
        org.junit.Assert.assertNull(m3SelectedBorder)
        assertEquals(sampleM3Selected, m3SelectedBg)
        assertEquals(sampleM3Selected, m3TabBg)
        composeRule.onNodeWithTag("m2_test_option_divider").assertExists()

        composeRule.onNodeWithTag("m2_test_switch").assertIsOn()
        composeRule.onNodeWithTag("m2_test_switch").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("m2_test_switch").assertIsOff()
        assertFalse(switchChecked)
    }

    @Test
    fun material2SettingsDesign_followsStylesAndWallpapersAccentOnAndroid11AndLower() {
        val oceanJson = """{"android.theme.customization.accent_color":"com.android.theme.color.ocean"}"""
        val orchidJson = """{"android.theme.customization.accent_color":"com.android.theme.color.orchid"}"""
        val expectedLightOcean = Color(0xFF0C80A7)
        val expectedDarkOcean = Color(0xFF28BDD7)
        val expectedLightOrchid = Color(0xFFC42CC9)

        android.provider.Settings.Secure.putString(
            context.contentResolver,
            com.example.ui.theme.LegacySystemAccentResolver.SETTING_THEME_CUSTOMIZATION_OVERLAY_PACKAGES,
            oceanJson
        )
        PanelPreferences.setFollowLegacySystemAccent(context, false)
        PanelPreferences.setMaterial2SettingsDesign(context, true)

        // Direct scheme resolver verification across Android 9/10/11 vs Android 12+
        val api28Light = com.example.ui.theme.getMaterial2SettingsColorScheme(
            context = context,
            isDark = false,
            sdkInt = android.os.Build.VERSION_CODES.P
        )
        val api29Light = com.example.ui.theme.getMaterial2SettingsColorScheme(
            context = context,
            isDark = false,
            sdkInt = android.os.Build.VERSION_CODES.Q
        )
        val api30Dark = com.example.ui.theme.getMaterial2SettingsColorScheme(
            context = context,
            isDark = true,
            sdkInt = android.os.Build.VERSION_CODES.R
        )
        val api31Light = com.example.ui.theme.getMaterial2SettingsColorScheme(
            context = context,
            isDark = false,
            sdkInt = android.os.Build.VERSION_CODES.S
        )
        val api31Dark = com.example.ui.theme.getMaterial2SettingsColorScheme(
            context = context,
            isDark = true,
            sdkInt = android.os.Build.VERSION_CODES.S
        )

        assertEquals(expectedLightOcean, api28Light.primary)
        assertEquals(expectedLightOcean, api29Light.primary)
        assertEquals(Color.White, api29Light.background)
        assertEquals(Color.White, api29Light.surface)
        assertEquals(expectedDarkOcean, api30Dark.primary)
        assertEquals(Color(0xFF121212), api30Dark.background)
        assertEquals(Color(0xFF121212), api30Dark.surface)

        // Android 12+ keeps classic static Material 2 blue accent
        assertEquals(Color(0xFF1A73E8), api31Light.primary)
        assertEquals(Color(0xFF8AB4F8), api31Dark.primary)

        // Compose verification: AppSettingsTheme updates live via SystemThemeObserver while QuickPanelTheme stays separate
        var legacyLightPrimary: Color? = null
        var legacyDarkPrimary: Color? = null
        var legacyLightBtnPrimary: Color? = null
        var legacyLightSelectorSelected: Color? = null
        var android12Primary: Color? = null
        var quickPanelPrimary: Color? = null

        composeRule.setContent {
            com.example.ui.theme.AppSettingsTheme(
                darkTheme = false,
                sdkInt = android.os.Build.VERSION_CODES.R
            ) {
                legacyLightPrimary = androidx.compose.material3.MaterialTheme.colorScheme.primary
                legacyLightBtnPrimary = com.example.ui.theme.ExpressiveTheme.colors.buttonPrimary
                legacyLightSelectorSelected = com.example.ui.theme.ExpressiveTheme.colors.selectorSelected
                QuickPanelTheme(darkTheme = false) {
                    quickPanelPrimary = androidx.compose.material3.MaterialTheme.colorScheme.primary
                }
            }
            com.example.ui.theme.AppSettingsTheme(
                darkTheme = true,
                sdkInt = android.os.Build.VERSION_CODES.R
            ) {
                legacyDarkPrimary = androidx.compose.material3.MaterialTheme.colorScheme.primary
            }
            com.example.ui.theme.AppSettingsTheme(
                darkTheme = false,
                sdkInt = android.os.Build.VERSION_CODES.S
            ) {
                android12Primary = androidx.compose.material3.MaterialTheme.colorScheme.primary
            }
        }

        composeRule.waitForIdle()
        assertEquals(expectedLightOcean, legacyLightPrimary)
        assertEquals(expectedLightOcean, legacyLightBtnPrimary)
        assertEquals(expectedLightOcean, legacyLightSelectorSelected)
        assertEquals(expectedDarkOcean, legacyDarkPrimary)
        assertEquals(Color(0xFF1A73E8), android12Primary)
        org.junit.Assert.assertNotEquals(expectedLightOcean, quickPanelPrimary)

        // Changing Styles & Wallpapers accent triggers live recomposition in Material 2 Settings
        android.provider.Settings.Secure.putString(
            context.contentResolver,
            com.example.ui.theme.LegacySystemAccentResolver.SETTING_THEME_CUSTOMIZATION_OVERLAY_PACKAGES,
            orchidJson
        )
        com.example.system.SystemThemeObserver.notifyLegacyAccentChanged()
        composeRule.waitForIdle()
        assertEquals(expectedLightOrchid, legacyLightPrimary)
        assertEquals(expectedLightOrchid, legacyLightBtnPrimary)
        assertEquals(Color(0xFF1A73E8), android12Primary)

        // Cleanup
        android.provider.Settings.Secure.putString(
            context.contentResolver,
            com.example.ui.theme.LegacySystemAccentResolver.SETTING_THEME_CUSTOMIZATION_OVERLAY_PACKAGES,
            null
        )
        PanelPreferences.setMaterial2SettingsDesign(context, false)
    }

    @Test
    fun panelSidePaddingPreference_clampsPersistsAndRendersInQsDesignSection() {
        PanelPreferences.setPanelStyle(context, com.example.data.QsPanelStyle.DEFAULT)
        PanelPreferences.setPanelSidePadding(context, -10f)
        assertEquals(0f, PanelPreferences.panelSidePadding.value, 0.01f)

        PanelPreferences.setPanelSidePadding(context, 48f)
        assertEquals(32f, PanelPreferences.panelSidePadding.value, 0.01f)

        PanelPreferences.setPanelSidePadding(context, 20f)
        assertEquals(20f, PanelPreferences.panelSidePadding.value, 0.01f)

        // Switching to Oreo (0dp default) and back to Default preserves Default's 20dp padding
        PanelPreferences.setPanelStyle(context, com.example.data.QsPanelStyle.ANDROID_OREO)
        assertEquals(0f, PanelPreferences.panelSidePadding.value, 0.01f)
        PanelPreferences.setPanelStyle(context, com.example.data.QsPanelStyle.DEFAULT)
        assertEquals(20f, PanelPreferences.panelSidePadding.value, 0.01f)

        composeRule.setContent {
            QuickPanelTheme {
                CompositionLocalProvider(LocalIsDarkTheme provides false) {
                    Box(modifier = Modifier.size(width = 400.dp, height = 800.dp).verticalScroll(rememberScrollState())) {
                        com.example.ui.customizer.QsDesignSection(
                            modifier = Modifier.fillMaxWidth(),
                            subPage = com.example.ui.customizer.QsDesignSubPage.OVERALL
                        )
                    }
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("panel_side_padding_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("panel_side_padding_slider").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("panel_side_padding_value", useUnmergedTree = true)
            .performScrollTo()
            .assertIsDisplayed()
            .assertTextEquals("20 dp")

        // Cleanup
        PanelPreferences.setPanelSidePadding(context, 12f)
    }

    @Test
    fun removeNotificationSpacing_joinsCardsAddsSeparatorsAndUnclipsShadows() {
        PanelPreferences.setPanelStyle(context, com.example.data.QsPanelStyle.DEFAULT)
        com.example.data.NotificationCategoryManager.init(context)
        com.example.data.NotificationCategoryManager.setSortingEnabled(context, false)
        PanelPreferences.setEnablePanelShadows(context, true)
        PanelPreferences.setPanelOuterCorner(context, 24f)
        PanelPreferences.setPanelInnerCorner(context, 8f)
        PanelPreferences.setPanelGlobalCornerEnabled(context, false)
        PanelPreferences.setRemoveNotificationSpacing(context, true)
        assertTrue(PanelPreferences.removeNotificationSpacing.value)

        val notifications = listOf(
            com.example.model.NotificationItem(
                key = "k1",
                id = 1,
                packageName = "com.example.one",
                appName = "One",
                title = "First",
                text = "Body 1",
                postTime = 1000L
            ),
            com.example.model.NotificationItem(
                key = "k2",
                id = 2,
                packageName = "com.example.two",
                appName = "Two",
                title = "Second",
                text = "Body 2",
                postTime = 2000L
            )
        )

        val listView = com.example.ui.notification.NotificationListView(context)
        val parentHost = android.widget.FrameLayout(context).apply {
            clipChildren = true
            clipToPadding = true
            addView(listView)
        }
        listView.disableAncestorShadowClipping()

        // Verify shadow unclipping across NotificationListView hierarchy and parent container
        assertFalse(listView.clipChildren)
        assertFalse(listView.clipToPadding)
        assertFalse(parentHost.clipChildren)
        assertFalse(parentHost.clipToPadding)
        val rv = listView.getRecyclerView()
        assertTrue(rv is com.example.ui.notification.ShadowBleedRecyclerView)
        assertFalse(rv.clipChildren)
        assertFalse(rv.clipToPadding)
        val rootContainer = listView.findViewById<android.view.ViewGroup>(com.example.R.id.fl_notif_root_container)
        val listContainer = listView.findViewById<android.view.ViewGroup>(com.example.R.id.ll_notif_list_container)
        assertFalse(rootContainer.clipChildren)
        assertFalse(rootContainer.clipToPadding)
        assertFalse(listContainer.clipChildren)
        assertFalse(listContainer.clipToPadding)

        // Verify NotificationAdapter joined cards: 0dp margins, 0f seam corners, divider on non-last only
        val adapter = com.example.ui.notification.NotificationAdapter(
            onNotificationClick = {},
            onNotificationDismiss = {},
            onActionClick = {}
        ).apply {
            isDark = true
            showFooter = false
        }
        adapter.submitNotifications(notifications, forceVisualRefresh = true)
        assertEquals(2, adapter.itemCount)

        val firstHolder = adapter.onCreateViewHolder(rv, adapter.getItemViewType(0))
        adapter.onBindViewHolder(firstHolder, 0)
        val secondHolder = adapter.onCreateViewHolder(rv, adapter.getItemViewType(1))
        adapter.onBindViewHolder(secondHolder, 1)

        val firstRoot = firstHolder.itemView.findViewById<android.widget.FrameLayout>(com.example.R.id.fl_notif_root)
        val secondRoot = secondHolder.itemView.findViewById<android.widget.FrameLayout>(com.example.R.id.fl_notif_root)

        val firstLp = firstRoot.layoutParams as android.view.ViewGroup.MarginLayoutParams
        val secondLp = secondRoot.layoutParams as android.view.ViewGroup.MarginLayoutParams
        assertEquals(0, firstLp.topMargin)
        assertEquals(0, firstLp.bottomMargin)
        assertEquals(0, secondLp.topMargin)
        assertEquals(0, secondLp.bottomMargin)

        val firstLayers = firstRoot.background as android.graphics.drawable.LayerDrawable
        val secondLayers = secondRoot.background as android.graphics.drawable.LayerDrawable
        val firstShadow = firstLayers.getDrawable(0) as com.example.ui.notification.ShadowOutlineDrawable
        val secondShadow = secondLayers.getDrawable(0) as com.example.ui.notification.ShadowOutlineDrawable

        val density = context.resources.displayMetrics.density
        val expectedOuterPx = 24f * density
        assertEquals(expectedOuterPx, firstShadow.radii!![0], 0.5f)
        assertEquals(0f, firstShadow.radii!![4], 0.01f)
        assertEquals(0f, secondShadow.radii!![0], 0.01f)
        assertEquals(expectedOuterPx, secondShadow.radii!![4], 0.5f)

        // First item includes bottom divider layer (1 more layer than last item)
        assertEquals(secondLayers.numberOfLayers + 1, firstLayers.numberOfLayers)

        // Verify toggle renders in QsDesignSection
        composeRule.setContent {
            QuickPanelTheme {
                CompositionLocalProvider(LocalIsDarkTheme provides false) {
                    Box(modifier = Modifier.size(width = 400.dp, height = 800.dp).verticalScroll(rememberScrollState())) {
                        com.example.ui.customizer.QsDesignSection(
                            modifier = Modifier.fillMaxWidth(),
                            subPage = com.example.ui.customizer.QsDesignSubPage.OVERALL
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("remove_notification_spacing_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("remove_notification_spacing_toggle").performScrollTo().assertIsOn()

        // Cleanup
        PanelPreferences.setRemoveNotificationSpacing(context, false)
        PanelPreferences.setEnablePanelShadows(context, false)
    }

    @Test
    fun android11IncomingNotification_headsUpAndStackUpdatesDoNotOpenQuickSettings() {
        val density = 2f
        val statusBarHeight = 56
        val screenWidth = 1080
        val screenHeight = 2200
        val now = 100_000L

        fun makeNode(
            viewId: String? = null,
            className: String = "android.widget.FrameLayout",
            text: String? = null,
            desc: String? = null,
            visible: Boolean = true,
            bounds: android.graphics.Rect = android.graphics.Rect(0, 0, screenWidth, screenHeight)
        ): android.view.accessibility.AccessibilityNodeInfo {
            @Suppress("DEPRECATION")
            return android.view.accessibility.AccessibilityNodeInfo.obtain().apply {
                this.viewIdResourceName = viewId
                this.className = className
                this.text = text
                this.contentDescription = desc
                this.isVisibleToUser = visible
                @Suppress("DEPRECATION")
                this.setBoundsInScreen(bounds)
            }
        }

        // 1. Android 11 system heads-up notification inside full-screen NotificationShadeWindowView
        // (QS frame is invisible; only notification_stack_scroller + ExpandableNotificationRow is visible)
        val hunRoot = makeNode(
            viewId = "com.android.systemui:id/notification_shade",
            className = "com.android.systemui.statusbar.phone.NotificationShadeWindowView",
            desc = "Notification shade."
        )
        val hiddenQsFrame = makeNode(
            viewId = "com.android.systemui:id/quick_qs_panel",
            className = "com.android.systemui.qs.QuickQSPanel",
            visible = false,
            bounds = android.graphics.Rect(0, statusBarHeight, screenWidth, statusBarHeight + 240)
        )
        val stackScroller = makeNode(
            viewId = "com.android.systemui:id/notification_stack_scroller",
            className = "com.android.systemui.statusbar.notification.stack.NotificationStackScrollLayout",
            visible = true,
            bounds = android.graphics.Rect(0, statusBarHeight, screenWidth, statusBarHeight + 240)
        )
        val hunRow = makeNode(
            viewId = "com.android.systemui:id/expandable_notification_row",
            className = "com.android.systemui.statusbar.notification.row.ExpandableNotificationRow",
            text = "Quick settings tip",
            desc = "Quick settings notification",
            visible = true,
            bounds = android.graphics.Rect(16, statusBarHeight + 8, screenWidth - 16, statusBarHeight + 210)
        )
        org.robolectric.Shadows.shadowOf(stackScroller).addChild(hunRow)
        org.robolectric.Shadows.shadowOf(hunRoot).addChild(hiddenQsFrame)
        org.robolectric.Shadows.shadowOf(hunRoot).addChild(stackScroller)

        val hunInspection = com.example.service.QuickPanelAccessibilityService.inspectShadeNodeTree(
            root = hunRoot,
            statusBarHeightPx = statusBarHeight,
            screenHeightPx = screenHeight,
            density = density
        )
        assertTrue(hunInspection.inspectedTree)
        assertFalse(hunInspection.hasVisibleQuickSettings)
        assertFalse(hunInspection.hasVisibleShadeControls)
        assertTrue(hunInspection.hasVisibleNotificationRow)

        // TYPE_WINDOW_STATE_CHANGED with "Notification shade." when system heads-up pops up on Android 11
        assertFalse(
            com.example.service.QuickPanelAccessibilityService.shouldInterceptShadeEvent(
                com.example.service.QuickPanelAccessibilityService.Companion.ShadeEventEvaluationInput(
                    eventType = android.view.accessibility.AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED,
                    sdkInt = android.os.Build.VERSION_CODES.R,
                    nowMs = now,
                    pkg = "com.android.systemui",
                    cls = "com.android.systemui.statusbar.phone.NotificationShadeWindowView",
                    text = "Notification shade.",
                    desc = "Notification shade.",
                    viewId = "",
                    eventBounds = android.graphics.Rect(0, 0, screenWidth, screenHeight),
                    screenWidthPx = screenWidth,
                    screenHeightPx = screenHeight,
                    statusBarHeightPx = statusBarHeight,
                    density = density,
                    strictShadeDetection = false,
                    hasRecentTopTouch = false,
                    lastNotificationPostedTimeMs = now - 120L,
                    isCustomHeadsUpVisible = true,
                    treeInspection = hunInspection
                )
            )
        )

        // TYPE_WINDOW_CONTENT_CHANGED on notification_stack_scroller when any notification arrives/updates
        assertFalse(
            com.example.service.QuickPanelAccessibilityService.shouldInterceptShadeEvent(
                com.example.service.QuickPanelAccessibilityService.Companion.ShadeEventEvaluationInput(
                    eventType = android.view.accessibility.AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED,
                    sdkInt = android.os.Build.VERSION_CODES.R,
                    nowMs = now,
                    pkg = "com.android.systemui",
                    cls = "com.android.systemui.statusbar.notification.stack.NotificationStackScrollLayout",
                    text = "",
                    desc = "",
                    viewId = "com.android.systemui:id/notification_stack_scroller",
                    eventBounds = android.graphics.Rect(0, statusBarHeight, screenWidth, statusBarHeight + 240),
                    screenWidthPx = screenWidth,
                    screenHeightPx = screenHeight,
                    statusBarHeightPx = statusBarHeight,
                    density = density,
                    strictShadeDetection = false,
                    hasRecentTopTouch = false,
                    lastNotificationPostedTimeMs = 0L,
                    isCustomHeadsUpVisible = false,
                    treeInspection = hunInspection
                )
            )
        )

        // Unreadable tree (event.source == null) on Android 11 when system heads-up fires "Notification shade."
        assertFalse(
            com.example.service.QuickPanelAccessibilityService.shouldInterceptShadeEvent(
                com.example.service.QuickPanelAccessibilityService.Companion.ShadeEventEvaluationInput(
                    eventType = android.view.accessibility.AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED,
                    sdkInt = android.os.Build.VERSION_CODES.R,
                    nowMs = now,
                    pkg = "com.android.systemui",
                    cls = "android.widget.FrameLayout",
                    text = "Notification shade.",
                    desc = "",
                    viewId = "",
                    eventBounds = android.graphics.Rect(),
                    screenWidthPx = screenWidth,
                    screenHeightPx = screenHeight,
                    statusBarHeightPx = statusBarHeight,
                    density = density,
                    strictShadeDetection = false,
                    hasRecentTopTouch = false,
                    lastNotificationPostedTimeMs = now - 200L,
                    isCustomHeadsUpVisible = false,
                    treeInspection = com.example.service.QuickPanelAccessibilityService.Companion.ShadeTreeInspection(
                        inspectedTree = false
                    )
                )
            )
        )

        // 2. Genuine Android 11 shade expansion (e.g., launcher swipe-down with hasRecentTopTouch == false)
        // Visible QuickQSPanel + Manage/Clear All controls below status bar MUST intercept.
        val expandedRoot = makeNode(
            viewId = "com.android.systemui:id/notification_shade",
            className = "com.android.systemui.statusbar.phone.NotificationShadeWindowView",
            desc = "Notification shade."
        )
        val visibleQqs = makeNode(
            viewId = "com.android.systemui:id/quick_qs_panel",
            className = "com.android.systemui.qs.QuickQSPanel",
            visible = true,
            bounds = android.graphics.Rect(0, statusBarHeight + 24, screenWidth, statusBarHeight + 260)
        )
        val visibleManage = makeNode(
            viewId = "com.android.systemui:id/manage_text",
            className = "android.widget.Button",
            text = "Manage",
            visible = true,
            bounds = android.graphics.Rect(32, statusBarHeight + 480, 220, statusBarHeight + 560)
        )
        org.robolectric.Shadows.shadowOf(expandedRoot).addChild(visibleQqs)
        org.robolectric.Shadows.shadowOf(expandedRoot).addChild(visibleManage)

        val expandedInspection = com.example.service.QuickPanelAccessibilityService.inspectShadeNodeTree(
            root = expandedRoot,
            statusBarHeightPx = statusBarHeight,
            screenHeightPx = screenHeight,
            density = density
        )
        assertTrue(expandedInspection.inspectedTree)
        assertTrue(expandedInspection.hasVisibleQuickSettings)
        assertTrue(expandedInspection.hasVisibleShadeControls)

        assertTrue(
            com.example.service.QuickPanelAccessibilityService.shouldInterceptShadeEvent(
                com.example.service.QuickPanelAccessibilityService.Companion.ShadeEventEvaluationInput(
                    eventType = android.view.accessibility.AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED,
                    sdkInt = android.os.Build.VERSION_CODES.R,
                    nowMs = now,
                    pkg = "com.android.systemui",
                    cls = "com.android.systemui.statusbar.phone.NotificationShadeWindowView",
                    text = "Notification shade.",
                    desc = "Notification shade.",
                    viewId = "",
                    eventBounds = android.graphics.Rect(0, 0, screenWidth, screenHeight),
                    screenWidthPx = screenWidth,
                    screenHeightPx = screenHeight,
                    statusBarHeightPx = statusBarHeight,
                    density = density,
                    strictShadeDetection = false,
                    hasRecentTopTouch = false,
                    lastNotificationPostedTimeMs = now - 300L,
                    isCustomHeadsUpVisible = false,
                    treeInspection = expandedInspection
                )
            )
        )

        @Suppress("DEPRECATION")
        hunRoot.recycle()
        @Suppress("DEPRECATION")
        expandedRoot.recycle()
    }
}


