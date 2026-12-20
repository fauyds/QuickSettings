package com.example.ui.overlay

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.FlashlightOn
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.longClick
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.model.COMP_EXPANDABLE_ROW_BASE_ID
import com.example.model.ExpandableRowComplicationConfig
import com.example.model.ExpandableRowHeaderIcon
import com.example.model.ExpandableRowLayoutMode
import com.example.model.FolderCollapsedStyle
import com.example.model.FolderSpanCategory
import com.example.model.MULTI_INSTANCE_COMPLICATION_BASE_IDS
import com.example.model.QsTileModel
import com.example.model.TileCategory
import com.example.model.TileState
import com.example.model.isExpandableRowComplicationId
import com.example.model.isMultiInstanceSupportedComplication
import com.example.model.nextComplicationInstanceId
import com.example.system.ComplicationDataHub
import com.example.system.ComplicationMicroWindowType
import com.example.ui.theme.QuickPanelTheme
import com.example.ui.tile.ExpandableRowMicroContent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class ExpandableRowComplicationTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun expandableRow_multiInstanceStorageNoInfiniteNestingClampingAndJsonRoundTrip() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        ComplicationDataHub.init(context)
        ComplicationDataHub.closeAllExpandedFolders()

        assertTrue(COMP_EXPANDABLE_ROW_BASE_ID in MULTI_INSTANCE_COMPLICATION_BASE_IDS)
        assertTrue(isMultiInstanceSupportedComplication(COMP_EXPANDABLE_ROW_BASE_ID))
        assertTrue(isExpandableRowComplicationId(COMP_EXPANDABLE_ROW_BASE_ID))
        assertTrue(isExpandableRowComplicationId("comp_expandable_row__inst_2"))

        val nextId = nextComplicationInstanceId(
            baseId = COMP_EXPANDABLE_ROW_BASE_ID,
            existingIds = setOf(COMP_EXPANDABLE_ROW_BASE_ID, "comp_expandable_row__inst_1")
        )
        assertEquals("comp_expandable_row__inst_2", nextId)

        val inst1 = "comp_expandable_row__inst_1"
        val inst2 = "comp_expandable_row__inst_2"
        ComplicationDataHub.ensureMultiInstanceInitialized(inst1)
        ComplicationDataHub.ensureMultiInstanceInitialized(inst2)

        ComplicationDataHub.updateExpandableRowConfig(inst1) {
            ExpandableRowComplicationConfig(
                label = "Extra Tools",
                itemTileIds = listOf("wifi", "bluetooth", "flashlight"),
                layoutMode = ExpandableRowLayoutMode.GRID,
                gridColumns = 3,
                autoCollapseOnClose = true,
                headerIconId = ExpandableRowHeaderIcon.TUNE.id
            )
        }
        ComplicationDataHub.updateExpandableRowConfig(inst2) {
            ExpandableRowComplicationConfig(
                label = "Quick Row",
                itemTileIds = listOf("dnd", "airplane"),
                layoutMode = ExpandableRowLayoutMode.ROW,
                autoCollapseOnClose = false,
                headerIconId = ExpandableRowHeaderIcon.FOLDER.id
            )
        }

        // Strict infinite-nesting prevention
        assertFalse(ComplicationDataHub.addExpandableRowItem(inst1, COMP_EXPANDABLE_ROW_BASE_ID))
        assertFalse(ComplicationDataHub.addExpandableRowItem(inst1, inst2))
        assertFalse(ComplicationDataHub.addExpandableRowItem(inst1, inst1))

        val dirtyConfig = ExpandableRowComplicationConfig(
            itemTileIds = listOf("wifi", COMP_EXPANDABLE_ROW_BASE_ID, "comp_expandable_row__inst_9", "bluetooth")
        )
        assertEquals(listOf("wifi", "bluetooth"), dirtyConfig.sanitizedItemIds)

        // Single-active floating folder toggle semantics
        assertTrue(ComplicationDataHub.toggleExpandableRow(inst1))
        assertEquals(inst1, ComplicationDataHub.activeExpandedFolderId.value)
        assertTrue(ComplicationDataHub.toggleExpandableRow(inst2))
        assertEquals(inst2, ComplicationDataHub.activeExpandedFolderId.value)
        assertEquals(setOf(inst2), ComplicationDataHub.expandedRowIds.value)

        // Closing panel closes all open folders cleanly
        ComplicationDataHub.closeAllExpandedFolders()
        assertNull(ComplicationDataHub.activeExpandedFolderId.value)
        assertTrue(ComplicationDataHub.expandedRowIds.value.isEmpty())

        // Verify clamping keeps floating folder card safely inside QS panel bounds for edge anchors
        val topLeftAnchor = Rect(left = 0f, top = 0f, right = 80f, bottom = 60f)
        val clampedTopLeft = computeClampedFolderCardPlacement(
            panelWidthPx = 400f,
            panelHeightPx = 700f,
            cardWidthPx = 300f,
            cardHeightPx = 280f,
            anchorLocalRect = topLeftAnchor,
            horizontalMarginPx = 16f,
            topMarginPx = 20f,
            bottomMarginPx = 24f
        )
        assertTrue(clampedTopLeft.offsetX >= 16)
        assertTrue(clampedTopLeft.offsetY >= 20)
        assertTrue(clampedTopLeft.offsetX + 300 <= 400 - 16)

        val bottomRightAnchor = Rect(left = 330f, top = 640f, right = 400f, bottom = 700f)
        val clampedBottomRight = computeClampedFolderCardPlacement(
            panelWidthPx = 400f,
            panelHeightPx = 700f,
            cardWidthPx = 300f,
            cardHeightPx = 280f,
            anchorLocalRect = bottomRightAnchor,
            horizontalMarginPx = 16f,
            topMarginPx = 20f,
            bottomMarginPx = 24f
        )
        assertTrue(clampedBottomRight.offsetX + 300 <= 400 - 16)
        assertTrue(clampedBottomRight.offsetY + 280 <= 700 - 24)

        // Portable JSON export & import round-trip preserves independent instances
        val portableJson = ComplicationDataHub.exportPortableLayoutJson(context)
        ComplicationDataHub.deleteComplicationInstanceData(inst1)
        ComplicationDataHub.deleteComplicationInstanceData(inst2)
        assertEquals(emptyList<String>(), ComplicationDataHub.snapshot.value.expandableRowFor(inst1).sanitizedItemIds)

        ComplicationDataHub.importPortableLayoutJson(context, portableJson)
        val restored = ComplicationDataHub.snapshot.value
        assertEquals("Extra Tools", restored.expandableRowFor(inst1).label)
        assertEquals(listOf("wifi", "bluetooth", "flashlight"), restored.expandableRowFor(inst1).sanitizedItemIds)
        assertEquals(ExpandableRowLayoutMode.GRID, restored.expandableRowFor(inst1).layoutMode)
        assertEquals(3, restored.expandableRowFor(inst1).safeGridColumns)

        assertEquals("Quick Row", restored.expandableRowFor(inst2).label)
        assertEquals(listOf("dnd", "airplane"), restored.expandableRowFor(inst2).sanitizedItemIds)
        assertEquals(ExpandableRowLayoutMode.ROW, restored.expandableRowFor(inst2).layoutMode)

        // Micro-window routing
        assertTrue(ComplicationDataHub.opensMicroWindowOnLongClick(inst1))
        assertTrue(ComplicationDataHub.openMicroWindowForTile(inst1))
        assertEquals(ComplicationMicroWindowType.EXPANDABLE_ROW, ComplicationDataHub.activeMicroWindow.value)
        assertEquals(inst1, ComplicationDataHub.activeMicroWindowTileId.value)
        ComplicationDataHub.closeMicroWindow()
    }

    @Test
    fun floatingFolderOverlay_opensOverGridWithCircularTilesBottomTitleAndScrimDismiss() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        ComplicationDataHub.init(context)
        ComplicationDataHub.closeAllExpandedFolders()

        val containerId = "comp_expandable_row__inst_ui"
        ComplicationDataHub.updateExpandableRowConfig(containerId) {
            ExpandableRowComplicationConfig(
                label = "More",
                itemTileIds = listOf("wifi", "bluetooth", "flashlight"),
                layoutMode = ExpandableRowLayoutMode.GRID,
                gridColumns = 3,
                autoCollapseOnClose = true
            )
        }

        val sampleTiles = listOf(
            QsTileModel(
                id = containerId,
                label = "More",
                subtitle = "3 items",
                state = TileState.INACTIVE,
                category = TileCategory.COMPLICATION,
                iconVector = Icons.Default.MoreHoriz
            ),
            QsTileModel(
                id = "wifi",
                label = "Wi-Fi",
                subtitle = "Home",
                state = TileState.ACTIVE,
                category = TileCategory.SYSTEM,
                iconVector = Icons.Default.Wifi
            ),
            QsTileModel(
                id = "bluetooth",
                label = "Bluetooth",
                subtitle = "Off",
                state = TileState.INACTIVE,
                category = TileCategory.SYSTEM,
                iconVector = Icons.Default.Bluetooth
            ),
            QsTileModel(
                id = "flashlight",
                label = "Flashlight",
                subtitle = "Off",
                state = TileState.INACTIVE,
                category = TileCategory.SYSTEM,
                iconVector = Icons.Default.FlashlightOn
            )
        )

        var clickedNestedId: String? = null
        var longClickedNestedId: String? = null

        composeRule.setContent {
            val activeFolderId by ComplicationDataHub.activeExpandedFolderId.collectAsState()
            val anchors = remember { mutableStateMapOf<String, Rect>() }
            QuickPanelTheme {
                CompositionLocalProvider(
                    LocalRegisterFolderAnchor provides { id, rect -> anchors[id] = rect }
                ) {
                    Box(modifier = Modifier.size(width = 380.dp, height = 560.dp)) {
                        Box(
                            modifier = Modifier.align(Alignment.TopCenter)
                        ) {
                            ExpandableRowHeaderCell(
                                tile = sampleTiles.first(),
                                isExpanded = activeFolderId == containerId,
                                cornerDp = 24f,
                                accentColor = Color(0xFF4285F4),
                                inactiveTrackColor = Color(0xFF333333),
                                isInteractive = true,
                                tileWidth = 172.dp,
                                tileHeight = 62.dp,
                                shapeWidth = 172.dp,
                                shapeHeight = 62.dp,
                                onToggleExpand = { ComplicationDataHub.toggleExpandableRow(containerId) }
                            )
                        }

                        ExpandableFolderFloatingOverlay(
                            activeFolderId = activeFolderId,
                            allTiles = sampleTiles,
                            anchorBoundsMap = anchors,
                            onDismiss = { ComplicationDataHub.closeAllExpandedFolders() },
                            onNestedTileClick = { clicked -> clickedNestedId = clicked.id },
                            onNestedTileLongClick = { longClicked -> longClickedNestedId = longClicked.id }
                        )
                    }
                }
            }
        }

        // Starts closed: origin pill visible, floating card & scrim hidden
        composeRule.onNodeWithTag("expandable_row_header_$containerId").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithTag("expandable_folder_card_$containerId").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithTag("expandable_folder_scrim").fetchSemanticsNodes().size)

        // Tap folder pill -> opens floating folder card with scrim, circular tiles, and bottom folder title
        composeRule.onNodeWithTag("expandable_row_header_$containerId").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("expandable_folder_scrim").assertIsDisplayed()
        composeRule.onNodeWithTag("expandable_folder_card_$containerId").assertIsDisplayed()
        composeRule.onNodeWithTag("expandable_folder_title_$containerId").assertIsDisplayed()
        composeRule.onNodeWithTag("expandable_row_item_${containerId}_wifi").assertIsDisplayed()
        composeRule.onNodeWithTag("expandable_row_item_${containerId}_bluetooth").assertIsDisplayed()
        composeRule.onNodeWithText("Wi-Fi").assertIsDisplayed()

        // Single tap & long press on nested circular tiles invoke standard tile actions
        composeRule.onNodeWithTag("expandable_row_item_${containerId}_wifi").performClick()
        composeRule.waitForIdle()
        assertEquals("wifi", clickedNestedId)

        composeRule.onNodeWithTag("expandable_row_item_${containerId}_bluetooth").performTouchInput { longClick() }
        composeRule.waitForIdle()
        assertEquals("bluetooth", longClickedNestedId)

        // Tap outside scrim (top-left corner, well outside centered floating folder card) -> immediately collapses
        composeRule.onNodeWithTag("expandable_folder_scrim").performTouchInput { click(Offset(8f, 8f)) }
        composeRule.waitForIdle()
        assertNull(ComplicationDataHub.activeExpandedFolderId.value)
        assertEquals(0, composeRule.onAllNodesWithTag("expandable_folder_card_$containerId").fetchSemanticsNodes().size)
    }

    @Test
    fun expandableRowMicroContent_editsSettingsIndependentlyAndExcludesExpandableRowsFromPicker() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        ComplicationDataHub.init(context)

        val instA = "comp_expandable_row__inst_a"
        val instB = "comp_expandable_row__inst_b"
        ComplicationDataHub.updateExpandableRowConfig(instA) {
            ExpandableRowComplicationConfig(
                label = "Drawer A",
                itemTileIds = emptyList(),
                layoutMode = ExpandableRowLayoutMode.GRID,
                gridColumns = 4,
                autoCollapseOnClose = true
            )
        }
        ComplicationDataHub.updateExpandableRowConfig(instB) {
            ExpandableRowComplicationConfig(
                label = "Drawer B",
                itemTileIds = listOf("bluetooth"),
                layoutMode = ExpandableRowLayoutMode.ROW,
                autoCollapseOnClose = true
            )
        }

        val allTiles = listOf(
            QsTileModel("wifi", "Wi-Fi", "On", TileState.ACTIVE, TileCategory.SYSTEM, Icons.Default.Wifi),
            QsTileModel("bluetooth", "Bluetooth", "Off", TileState.INACTIVE, TileCategory.SYSTEM, Icons.Default.Bluetooth),
            QsTileModel(COMP_EXPANDABLE_ROW_BASE_ID, "Expandable Row", "More", TileState.INACTIVE, TileCategory.COMPLICATION, Icons.Default.MoreHoriz),
            QsTileModel(instB, "Drawer B", "1 item", TileState.INACTIVE, TileCategory.COMPLICATION, Icons.Default.MoreHoriz)
        )

        composeRule.setContent {
            val snap by ComplicationDataHub.snapshot.collectAsState()
            QuickPanelTheme {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    ExpandableRowMicroContent(
                        instanceId = instA,
                        snapshot = snap,
                        allTiles = allTiles,
                        onDismiss = {}
                    )
                }
            }
        }

        composeRule.onNodeWithTag("expandable_row_label_input").performScrollTo().performTextReplacement("Hidden Folder")
        composeRule.onNodeWithTag("expandable_row_cols_3").performScrollTo().performClick()
        composeRule.onNodeWithTag("expandable_row_layout_${ExpandableRowLayoutMode.ROW.id}").performScrollTo().performClick()
        composeRule.onNodeWithTag("expandable_row_autocollapse_toggle").performScrollTo().performClick()
        composeRule.onNodeWithTag("expandable_row_pick_wifi").performScrollTo().performClick()
        composeRule.waitForIdle()

        assertEquals(0, composeRule.onAllNodesWithTag("expandable_row_pick_$COMP_EXPANDABLE_ROW_BASE_ID").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithTag("expandable_row_pick_$instB").fetchSemanticsNodes().size)

        val updatedA = ComplicationDataHub.snapshot.value.expandableRowFor(instA)
        val untouchedB = ComplicationDataHub.snapshot.value.expandableRowFor(instB)

        assertEquals("Hidden Folder", updatedA.label)
        assertEquals(3, updatedA.safeGridColumns)
        assertEquals(ExpandableRowLayoutMode.ROW, updatedA.layoutMode)
        assertFalse(updatedA.autoCollapseOnClose)
        assertEquals(listOf("wifi"), updatedA.sanitizedItemIds)

        assertEquals("Drawer B", untouchedB.label)
        assertEquals(listOf("bluetooth"), untouchedB.sanitizedItemIds)
        assertTrue(untouchedB.autoCollapseOnClose)
    }

    @Test
    fun folderCompStyle_previewOnlyLargeStylesNoSpanButtonsAndExternalLabelSubtitle() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        com.example.data.PanelPreferences.init(context)
        com.example.data.PanelPreferences.setDisableLabelsInExpanded(context, false)
        com.example.data.PanelPreferences.setTileLabelsInside(context, false)
        com.example.data.PanelPreferences.setHideTileSubtitles(context, false)
        com.example.data.PanelPreferences.setTileSubtitlesInside(context, false)
        ComplicationDataHub.init(context)

        val largeStyles = FolderCollapsedStyle.stylesForSpan(FolderSpanCategory.LARGE)
        assertTrue(largeStyles.size >= 6)
        assertEquals(FolderCollapsedStyle.LARGE_PREVIEW_ONLY, FolderCollapsedStyle.defaultForSpan(FolderSpanCategory.LARGE))
        assertTrue(largeStyles.none { it.id.contains("footer", ignoreCase = true) })
        assertTrue(largeStyles.none { it.hidesExternalLabel })
        assertEquals(
            FolderCollapsedStyle.LARGE_PREVIEW_ONLY,
            FolderCollapsedStyle.fromIdForSpan("large_grid_2x2_footer", FolderSpanCategory.LARGE)
        )
        assertEquals(
            FolderCollapsedStyle.LARGE_PREVIEW_3X3,
            FolderCollapsedStyle.fromIdForSpan("large_grid_3x3_footer", FolderSpanCategory.LARGE)
        )

        val folderId = "comp_expandable_row__inst_style_test"
        ComplicationDataHub.updateExpandableRowConfig(folderId) {
            ExpandableRowComplicationConfig(
                label = "Tools",
                itemTileIds = listOf("wifi", "bluetooth", "flashlight")
            )
        }

        var activeSpan by mutableStateOf(FolderSpanCategory.LARGE)

        composeRule.setContent {
            val snap by ComplicationDataHub.snapshot.collectAsState()
            val cfg = snap.expandableRowFor(folderId)
            QuickPanelTheme {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    FolderCompStyleControlsContent(
                        config = cfg,
                        selectedSpan = activeSpan,
                        onSelectStyle = { span, style ->
                            ComplicationDataHub.setExpandableRowStyleForSpan(folderId, span, style)
                        },
                        onToggleShowChevron = { show ->
                            ComplicationDataHub.setExpandableRowShowChevron(folderId, show)
                        },
                        onToggleShowItemCount = { show ->
                            ComplicationDataHub.setExpandableRowShowItemCount(folderId, show)
                        }
                    )
                    ExpandableRowHeaderCell(
                        tile = QsTileModel(
                            id = folderId,
                            label = "Tools",
                            subtitle = "3 items",
                            state = TileState.INACTIVE,
                            category = TileCategory.COMPLICATION,
                            iconVector = Icons.Default.MoreHoriz
                        ),
                        configOverride = cfg,
                        isExpanded = false,
                        cornerDp = 22f,
                        accentColor = Color(0xFF4285F4),
                        inactiveTrackColor = Color(0xFF333333),
                        isInteractive = false,
                        tileWidth = 176.dp,
                        tileHeight = 208.dp,
                        shapeWidth = 172.dp,
                        shapeHeight = 156.dp,
                        colSpan = 2,
                        rowSpan = 2
                    )
                }
            }
        }
        composeRule.waitForIdle()

        // Span switcher buttons are removed from Comp Style
        assertEquals(0, composeRule.onAllNodesWithTag("folder_comp_style_span_switcher").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithTag("folder_comp_style_span_${FolderSpanCategory.WIDE.id}").fetchSemanticsNodes().size)

        // Large styles contain new Preview-Only options and render external label + subtitle on >1x1
        composeRule.onNodeWithTag("folder_comp_style_option_${FolderCollapsedStyle.LARGE_PREVIEW_SPOTLIGHT.id}")
            .performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("folder_style_render_${FolderCollapsedStyle.LARGE_PREVIEW_SPOTLIGHT.id}")
            .performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Tools").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("3 items").performScrollTo().assertIsDisplayed()

        // Verify per-span selection works for Compact and Wide when resized
        activeSpan = FolderSpanCategory.COMPACT
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("folder_comp_style_option_${FolderCollapsedStyle.COMPACT_FOLDER_ICON.id}")
            .performScrollTo().performClick()

        activeSpan = FolderSpanCategory.WIDE
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("folder_comp_style_option_${FolderCollapsedStyle.WIDE_ICON_STRIP_ARROW.id}")
            .performScrollTo().performClick()

        activeSpan = FolderSpanCategory.LARGE
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("folder_comp_style_option_${FolderCollapsedStyle.LARGE_PREVIEW_PILL_STACK.id}")
            .performScrollTo().performClick()

        // Toggle chevron and item count subtitle off
        composeRule.onNodeWithTag("folder_comp_style_chevron_toggle").performScrollTo().performClick()
        composeRule.onNodeWithTag("folder_comp_style_count_toggle").performScrollTo().performClick()
        composeRule.waitForIdle()

        val saved = ComplicationDataHub.snapshot.value.expandableRowFor(folderId)
        assertEquals(FolderCollapsedStyle.COMPACT_FOLDER_ICON, saved.styleForGridSpan(1, 1))
        assertEquals(FolderCollapsedStyle.WIDE_ICON_STRIP_ARROW, saved.styleForGridSpan(2, 1))
        assertEquals(FolderCollapsedStyle.VERTICAL_STACKED_ICONS_ARROW, saved.styleForGridSpan(1, 2))
        assertEquals(FolderCollapsedStyle.LARGE_PREVIEW_PILL_STACK, saved.styleForGridSpan(2, 2))
        assertFalse(saved.showExpandChevron)
        assertFalse(saved.showItemCountSubtitle)

        // Portable JSON export & import preserves stylesBySpan and toggles
        val json = ComplicationDataHub.exportPortableLayoutJson(context)
        ComplicationDataHub.deleteComplicationInstanceData(folderId)
        assertEquals(
            FolderCollapsedStyle.COMPACT_MINI_GRID_2X2,
            ComplicationDataHub.snapshot.value.expandableRowFor(folderId).styleForGridSpan(1, 1)
        )

        ComplicationDataHub.importPortableLayoutJson(context, json)
        val restored = ComplicationDataHub.snapshot.value.expandableRowFor(folderId)
        assertEquals(FolderCollapsedStyle.COMPACT_FOLDER_ICON, restored.styleForGridSpan(1, 1))
        assertEquals(FolderCollapsedStyle.WIDE_ICON_STRIP_ARROW, restored.styleForGridSpan(2, 1))
        assertEquals(FolderCollapsedStyle.LARGE_PREVIEW_PILL_STACK, restored.styleForGridSpan(2, 2))
        assertFalse(restored.showExpandChevron)
        assertFalse(restored.showItemCountSubtitle)
    }
}
