package com.example.ui.overlay

import android.content.Context
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.data.PanelPreferences
import com.example.model.LargeTileCustomStyle
import com.example.model.LargeTileStylePreset
import com.example.model.QsTileModel
import com.example.model.TileCornerStyle
import com.example.model.TileIconBgStyle
import com.example.model.TileInsideIconPosition
import com.example.model.TileInsideLabelPosition
import com.example.model.TileInsideStyle
import com.example.model.TileState
import com.example.ui.theme.QuickPanelTheme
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
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xxhdpi")
class TileEditorEnhancementsTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context

    private fun testTile(id: String, label: String = id): QsTileModel = QsTileModel(
        id = id,
        label = label,
        subtitle = "Connected",
        state = TileState.ACTIVE,
        category = com.example.model.TileCategory.CONNECTIVITY,
        iconVector = Icons.Default.Wifi
    )

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("panel_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        PanelPreferences.init(context, forceRefresh = true)
    }

    @After
    fun tearDown() {
        context.getSharedPreferences("panel_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        PanelPreferences.init(context, forceRefresh = true)
    }

    // -------------------------------------------------------------------------
    // Feature 1: Batch Style Copy / Paste & Parameter Selection Dialog
    // -------------------------------------------------------------------------

    @Test
    fun batchCopyPaste_appliesSingleParameterWithoutTouchingOtherTargetOverrides() {
        // Configure rich source style on "wifi"
        PanelPreferences.setTileCustomActiveShapeId(context, "wifi", "squircle")
        PanelPreferences.setTileCustomInactiveShapeId(context, "wifi", "circle")
        PanelPreferences.setTileCornerStyle(
            context,
            "wifi",
            TileCornerStyle(replaceXmlWithRounded = true, activeCornerDp = 12f, inactiveCornerDp = 28f)
        )
        PanelPreferences.setLargeTileCustomStyle(
            context,
            "wifi",
            LargeTileCustomStyle(preset = LargeTileStylePreset.GLASS, topRimOverride = true)
        )
        PanelPreferences.setTileInsideStyle(
            context,
            "wifi",
            TileInsideStyle(
                iconPosition = TileInsideIconPosition.TOP_START,
                iconBgEnabled = true,
                iconBgStyle = TileIconBgStyle.GRADIENT,
                labelsInside = true,
                labelPosition = TileInsideLabelPosition.BOTTOM_START,
                hideSubtitle = true
            )
        )

        // Pre-configure distinct overrides on target "bt"
        PanelPreferences.setTileCustomActiveShapeId(context, "bt", "hexagon")
        PanelPreferences.setTileCornerStyle(
            context,
            "bt",
            TileCornerStyle(activeCornerDp = 4f, inactiveCornerDp = 4f)
        )
        PanelPreferences.setLargeTileCustomStyle(
            context,
            "bt",
            LargeTileCustomStyle(preset = LargeTileStylePreset.CONTRAST)
        )
        PanelPreferences.setTileInsideStyle(
            context,
            "bt",
            TileInsideStyle(
                iconPosition = TileInsideIconPosition.BOTTOM_END,
                labelsInside = false,
                hideLabel = true
            )
        )

        val snapshot = captureTileStyleSnapshot("wifi", "Wi-Fi")

        // Apply ONLY SHAPE (single parameter)
        applyCopiedTileStyleToTargets(
            context = context,
            snapshot = snapshot,
            targetTileIds = listOf("bt", "flashlight"),
            selectedParameters = setOf(TileStyleCopyParameter.SHAPE)
        )

        // Shapes copied to both targets
        assertEquals("squircle", PanelPreferences.tileCustomShapes.value["bt"])
        assertEquals("circle", PanelPreferences.tileCustomInactiveShapes.value["bt"])
        assertEquals("squircle", PanelPreferences.tileCustomShapes.value["flashlight"])
        assertEquals("circle", PanelPreferences.tileCustomInactiveShapes.value["flashlight"])

        // Unselected overrides on "bt" remain completely intact
        assertEquals(4f, PanelPreferences.tileCornerStyles.value["bt"]?.activeCornerDp)
        assertEquals(LargeTileStylePreset.CONTRAST, PanelPreferences.largeTileStyles.value["bt"]?.preset)
        assertEquals(TileInsideIconPosition.BOTTOM_END, PanelPreferences.tileInsideStyles.value["bt"]?.iconPosition)
        assertEquals(true, PanelPreferences.tileInsideStyles.value["bt"]?.hideLabel)
    }

    @Test
    fun batchCopyPaste_appliesCombinationOfTwoParametersAndMergesInsideSubgroups() {
        PanelPreferences.setTileCustomActiveShapeId(context, "wifi", "squircle")
        PanelPreferences.setTileCornerStyle(
            context,
            "wifi",
            TileCornerStyle(replaceXmlWithRounded = true, activeCornerDp = 16f, inactiveCornerDp = 24f)
        )
        PanelPreferences.setTileInsideStyle(
            context,
            "wifi",
            TileInsideStyle(
                iconPosition = TileInsideIconPosition.TOP_START,
                iconSizeDp = 28f,
                labelsInside = true,
                labelPosition = TileInsideLabelPosition.BOTTOM_END,
                hideSubtitle = true
            )
        )

        // Existing target has its own shape, icon position, and appearance
        PanelPreferences.setTileCustomActiveShapeId(context, "nfc", "diamond")
        PanelPreferences.setLargeTileCustomStyle(
            context,
            "nfc",
            LargeTileCustomStyle(preset = LargeTileStylePreset.OUTLINE)
        )
        PanelPreferences.setTileInsideStyle(
            context,
            "nfc",
            TileInsideStyle(
                iconPosition = TileInsideIconPosition.BOTTOM_CENTER,
                iconBgEnabled = true,
                labelsInside = false,
                hideSubtitle = false
            )
        )

        val snapshot = captureTileStyleSnapshot("wifi", "Wi-Fi")

        // Apply combination of TWO parameters: CORNERS + INSIDE_LABELS
        applyCopiedTileStyleToTargets(
            context = context,
            snapshot = snapshot,
            targetTileIds = setOf("nfc"),
            selectedParameters = setOf(
                TileStyleCopyParameter.CORNERS,
                TileStyleCopyParameter.INSIDE_LABELS
            )
        )

        // CORNERS applied
        assertEquals(16f, PanelPreferences.tileCornerStyles.value["nfc"]?.activeCornerDp)
        assertEquals(24f, PanelPreferences.tileCornerStyles.value["nfc"]?.inactiveCornerDp)
        assertEquals(true, PanelPreferences.tileCornerStyles.value["nfc"]?.replaceXmlWithRounded)

        // INSIDE_LABELS applied while preserving INSIDE_ICON fields!
        val mergedInside = PanelPreferences.tileInsideStyles.value["nfc"]
        assertNotNull(mergedInside)
        assertEquals(true, mergedInside?.labelsInside)
        assertEquals(TileInsideLabelPosition.BOTTOM_END, mergedInside?.labelPosition)
        assertEquals(true, mergedInside?.hideSubtitle)
        // Icon fields preserved from target
        assertEquals(TileInsideIconPosition.BOTTOM_CENTER, mergedInside?.iconPosition)
        assertEquals(true, mergedInside?.iconBgEnabled)
        assertNull(mergedInside?.iconSizeDp)

        // SHAPE and APPEARANCE untouched
        assertEquals("diamond", PanelPreferences.tileCustomShapes.value["nfc"])
        assertEquals(LargeTileStylePreset.OUTLINE, PanelPreferences.largeTileStyles.value["nfc"]?.preset)
    }

    @Test
    fun batchCopyPaste_appliesAllParametersAtOnce() {
        PanelPreferences.setTileCustomActiveShapeId(context, "wifi", "flower")
        PanelPreferences.setTileCustomInactiveShapeId(context, "wifi", "hexagon")
        PanelPreferences.setTileCornerStyle(context, "wifi", TileCornerStyle(activeCornerDp = 10f))
        PanelPreferences.setLargeTileCustomStyle(
            context,
            "wifi",
            LargeTileCustomStyle(preset = LargeTileStylePreset.TONAL)
        )
        PanelPreferences.setTileInsideStyle(
            context,
            "wifi",
            TileInsideStyle(iconPosition = TileInsideIconPosition.TOP_CENTER, labelsInside = true)
        )

        val snapshot = captureTileStyleSnapshot("wifi", "Wi-Fi")

        applyCopiedTileStyleToTargets(
            context = context,
            snapshot = snapshot,
            targetTileIds = listOf("bt", "dnd"),
            selectedParameters = TileStyleCopyParameter.entries.toSet()
        )

        for (target in listOf("bt", "dnd")) {
            assertEquals("flower", PanelPreferences.tileCustomShapes.value[target])
            assertEquals("hexagon", PanelPreferences.tileCustomInactiveShapes.value[target])
            assertEquals(10f, PanelPreferences.tileCornerStyles.value[target]?.activeCornerDp)
            assertEquals(LargeTileStylePreset.TONAL, PanelPreferences.largeTileStyles.value[target]?.preset)
            assertEquals(TileInsideIconPosition.TOP_CENTER, PanelPreferences.tileInsideStyles.value[target]?.iconPosition)
            assertEquals(true, PanelPreferences.tileInsideStyles.value[target]?.labelsInside)
        }
    }

    @Test
    fun batchPasteParametersDialog_allowsChoosingTwoParametersAndApplying() {
        val snapshot = CopiedTileStyleSnapshot(
            sourceTileId = "wifi",
            sourceLabel = "Wi-Fi",
            activeShapeId = "squircle",
            inactiveShapeId = "circle",
            cornerStyle = TileCornerStyle(activeCornerDp = 14f),
            largeStyle = LargeTileCustomStyle(preset = LargeTileStylePreset.GLASS),
            insideStyle = TileInsideStyle(iconPosition = TileInsideIconPosition.TOP_START, labelsInside = true)
        )
        var appliedParams: Set<TileStyleCopyParameter>? = null

        composeRule.setContent {
            QuickPanelTheme {
                BatchStylePasteParametersDialog(
                    snapshot = snapshot,
                    targetCount = 3,
                    onApply = { appliedParams = it },
                    onDismiss = {}
                )
            }
        }

        // Clear all -> Apply button disabled
        composeRule.onNodeWithTag("batch_paste_clear_all_button").performClick()
        composeRule.onNodeWithTag("batch_paste_apply_button").assertIsNotEnabled()

        // Pick a combination of 2 parameters: SHAPE + INSIDE_LABELS
        composeRule.onNodeWithTag("batch_paste_param_shape").performScrollTo().performClick()
        composeRule.onNodeWithTag("batch_paste_param_inside_labels").performScrollTo().performClick()
        composeRule.onNodeWithTag("batch_paste_apply_button").assertIsEnabled()
        composeRule.onNodeWithTag("batch_paste_apply_button").performClick()

        assertEquals(
            setOf(TileStyleCopyParameter.SHAPE, TileStyleCopyParameter.INSIDE_LABELS),
            appliedParams
        )
    }

    // -------------------------------------------------------------------------
    // Feature 2: Realistic Sticky Collapsible Tile Preview
    // -------------------------------------------------------------------------

    @Test
    fun realisticTilePreviewMetrics_preservesTrueSizeWithoutSmallCapsAndScalesProportionallyWhenOversized() {
        // Standard 1x1 tile (76 x 96 dp) renders at 1:1 realistic size (no 56dp cap!)
        val singleMetrics = computeRealisticTilePreviewMetrics(
            realTileWidthDp = 76.dp,
            realTileHeightDp = 96.dp,
            availableWidthDp = 320.dp,
            maxViewportHeightDp = 210.dp
        )
        assertEquals(1f, singleMetrics.scale, 0.001f)
        assertEquals(76f, singleMetrics.displayWidthDp.value, 0.1f)
        assertEquals(96f, singleMetrics.displayHeightDp.value, 0.1f)

        // Realistic 2x2 tile (164 x 204 dp) still fits at 1:1 realistic size (no 98x66dp cap!)
        val mediumMetrics = computeRealisticTilePreviewMetrics(
            realTileWidthDp = 164.dp,
            realTileHeightDp = 204.dp,
            availableWidthDp = 320.dp,
            maxViewportHeightDp = 210.dp
        )
        assertEquals(1f, mediumMetrics.scale, 0.001f)
        assertEquals(164f, mediumMetrics.displayWidthDp.value, 0.1f)
        assertEquals(204f, mediumMetrics.displayHeightDp.value, 0.1f)

        // Huge 4x4 tile (340 x 420 dp) preserves exact aspect ratio while fitting viewport
        val hugeMetrics = computeRealisticTilePreviewMetrics(
            realTileWidthDp = 340.dp,
            realTileHeightDp = 420.dp,
            availableWidthDp = 320.dp,
            maxViewportHeightDp = 210.dp
        )
        assertEquals(0.5f, hugeMetrics.scale, 0.001f)
        assertEquals(340f, hugeMetrics.renderWidthDp.value, 0.1f)
        assertEquals(420f, hugeMetrics.renderHeightDp.value, 0.1f)
        assertEquals(170f, hugeMetrics.displayWidthDp.value, 0.1f)
        assertEquals(210f, hugeMetrics.displayHeightDp.value, 0.1f)
    }

    @Test
    fun unifiedTileCustomizePopup_stickyPreviewCanCollapseExpandAndToggleState() {
        var copyTriggered = false
        composeRule.setContent {
            QuickPanelTheme {
                UnifiedTileCustomizePopup(
                    tile = testTile("wifi", "Wi-Fi"),
                    colSpan = 2,
                    rowSpan = 2,
                    currentPerTileShapeId = null,
                    globalShapeId = "circle",
                    currentLargeStyle = null,
                    currentCornerStyle = null,
                    currentInsideStyle = null,
                    currentBrightnessSliderStyle = com.example.model.BrightnessTileSliderStyle.MATERIAL_3,
                    globalReplaceXmlWithRounded = false,
                    globalActiveCornerDp = 22f,
                    globalInactiveCornerDp = 22f,
                    previewSingleCellWidthDp = 76.dp,
                    previewTileWidthDp = 164.dp,
                    previewTileHeightDp = 204.dp,
                    previewShapeWidthDp = 164.dp,
                    previewShapeHeightDp = 176.dp,
                    previewColumns = 4,
                    onCopyTileStyle = { copyTriggered = true },
                    onSelectShape = {},
                    onLargeStyleChange = {},
                    onCornerStyleChange = {},
                    onInsideStyleChange = {},
                    onSelectBrightnessSliderStyle = {},
                    onDismiss = {}
                )
            }
        }

        // Sticky preview card and expanded body are displayed initially
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tile_preview_sticky_card", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("tile_preview_expanded_body", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("tile_preview_state_toggle_btn").assertIsDisplayed()

        // Collapse preview
        composeRule.onNodeWithTag("tile_preview_collapse_toggle_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tile_preview_expanded_body", useUnmergedTree = true).assertDoesNotExist()

        // Expand preview again
        composeRule.onNodeWithTag("tile_preview_collapse_toggle_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tile_preview_expanded_body", useUnmergedTree = true).assertIsDisplayed()

        // Copy button inside customize popup triggers batch copy mode
        composeRule.onNodeWithTag("unified_tile_customize_copy_btn").performClick()
        assertTrue(copyTriggered)
    }

    @Test
    fun unifiedTileCustomizePopup_rendersAsBottomSheetWithDragHandleEditedBadgeAndResetAction() {
        var dismissed = false
        var largeStyleCleared = false
        composeRule.setContent {
            QuickPanelTheme {
                UnifiedTileCustomizePopup(
                    tile = testTile("wifi", "Wi-Fi"),
                    colSpan = 2,
                    rowSpan = 1,
                    currentPerTileShapeId = null,
                    globalShapeId = "circle",
                    currentLargeStyle = LargeTileCustomStyle(preset = LargeTileStylePreset.GLASS),
                    currentCornerStyle = null,
                    currentInsideStyle = null,
                    currentBrightnessSliderStyle = com.example.model.BrightnessTileSliderStyle.MATERIAL_3,
                    globalReplaceXmlWithRounded = false,
                    globalActiveCornerDp = 22f,
                    globalInactiveCornerDp = 22f,
                    onSelectShape = {},
                    onLargeStyleChange = { if (it == null) largeStyleCleared = true },
                    onCornerStyleChange = {},
                    onInsideStyleChange = {},
                    onSelectBrightnessSliderStyle = {},
                    onDismiss = { dismissed = true }
                )
            }
        }

        composeRule.waitForIdle()
        val sheetNode = composeRule.onNodeWithTag("unified_tile_customize_bottom_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("unified_tile_customize_drag_handle").assertIsDisplayed()
        composeRule.onNodeWithTag("unified_tile_customize_edited_badge").assertIsDisplayed()
        composeRule.onNodeWithTag("unified_tile_customize_tabs").assertIsDisplayed()
        composeRule.onNodeWithTag("unified_tile_customize_category_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("unified_tile_customize_options_panel").assertDoesNotExist()

        // Tap a category icon -> opens expandable options panel; tap same icon -> collapses it
        composeRule.onNodeWithTag("unified_tile_cat_preset").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("unified_tile_customize_options_panel").assertIsDisplayed()

        // Switch directly to a different category (single-open behavior)
        composeRule.onNodeWithTag("unified_tile_cat_accent").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("unified_tile_customize_options_panel").assertIsDisplayed()

        // Tapping active category again collapses the options panel
        composeRule.onNodeWithTag("unified_tile_cat_accent").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("unified_tile_customize_options_panel").assertDoesNotExist()

        // Verify bottom-sheet positioning (anchored below the top scrim)
        val sheetBounds = sheetNode.fetchSemanticsNode().boundsInRoot
        assertTrue("Expected bottom sheet top (${sheetBounds.top}) to leave scrim space above", sheetBounds.top > 0f)

        // Reset clears overrides
        composeRule.onNodeWithTag("unified_tile_customize_reset_btn").assertIsDisplayed().performClick()
        assertTrue(largeStyleCleared)

        // Done dismisses bottom sheet
        composeRule.onNodeWithTag("unified_tile_customize_done_btn").assertIsDisplayed().performClick()
        assertTrue(dismissed)
    }

    @Test
    fun globalTileLivePreviewBanner_canCollapseAndExpand() {
        composeRule.setContent {
            QuickPanelTheme {
                GlobalTileLivePreviewBanner(
                    columns = 4,
                    globalTileStyle = LargeTileCustomStyle(),
                    hideLabels = false,
                    labelsInside = false,
                    summaryTitle = "Global Shape",
                    summarySubtitle = "Circle • Gap 12dp"
                )
            }
        }

        composeRule.onNodeWithTag("global_preview_sticky_card").assertIsDisplayed()
        composeRule.onNodeWithTag("global_preview_expanded_body").assertIsDisplayed()

        composeRule.onNodeWithTag("global_preview_collapse_toggle_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("global_preview_expanded_body").assertDoesNotExist()

        composeRule.onNodeWithTag("global_preview_collapse_toggle_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("global_preview_expanded_body").assertIsDisplayed()
    }

    @Test
    fun globalTileInsideStylePopup_rendersAsBottomSheetWithDragHandleTabsResetAndDone() {
        PanelPreferences.setReplaceCustomXmlWithRoundedShape(context, true)
        var dismissed = false

        composeRule.setContent {
            QuickPanelTheme {
                GlobalTileInsideStylePopup(
                    activePageCount = 2,
                    onDismiss = { dismissed = true }
                )
            }
        }

        composeRule.waitForIdle()
        val sheetNode = composeRule.onNodeWithTag("global_tile_inside_style_bottom_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("global_tile_customize_drag_handle").assertIsDisplayed()
        composeRule.onNodeWithTag("global_tile_customize_edited_badge").assertIsDisplayed()
        composeRule.onNodeWithTag("global_tile_customize_tabs").assertIsDisplayed()
        composeRule.onNodeWithTag("global_tile_tab_shape").assertIsDisplayed()
        composeRule.onNodeWithTag("global_tile_tab_style").assertIsDisplayed()
        composeRule.onNodeWithTag("global_tile_tab_inside").assertIsDisplayed()
        composeRule.onNodeWithTag("global_tile_customize_category_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("global_tile_customize_options_panel").assertDoesNotExist()
        composeRule.onNodeWithTag("global_preview_sticky_card", useUnmergedTree = true).assertIsDisplayed()

        // Expand Layout category, switch to Corners, then collapse
        composeRule.onNodeWithTag("global_shape_cat_layout").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("global_tile_customize_options_panel").assertIsDisplayed()
        composeRule.onNodeWithTag("global_shape_cat_corners").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("global_tile_customize_options_panel").assertIsDisplayed()
        composeRule.onNodeWithTag("global_shape_cat_corners").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("global_tile_customize_options_panel").assertDoesNotExist()

        val sheetBounds = sheetNode.fetchSemanticsNode().boundsInRoot
        assertTrue("Expected global bottom sheet top (${sheetBounds.top}) to leave scrim space above", sheetBounds.top > 0f)

        // Reset clears active shape overrides
        composeRule.onNodeWithTag("global_inside_style_reset_btn").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertFalse(PanelPreferences.replaceCustomXmlWithRoundedShape.value)

        // Switch tabs and dismiss via Done
        composeRule.onNodeWithTag("global_tile_tab_style").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("global_tile_tab_inside").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("global_inside_style_done_btn").assertIsDisplayed().performClick()
        assertTrue(dismissed)
    }

    @Test
    fun categoryIconButton_morphsBetweenFullCircleAnd12dpRoundedSquare_andEnforcesSingleOpenToggle() {
        // Collapsed = full circle (buttonSize / 2 = 26.dp); Expanded = 12.dp rounded square
        assertEquals(26.dp, resolveCategoryButtonCornerRadiusDp(isExpanded = false, buttonSizeDp = 52.dp))
        assertEquals(12.dp, resolveCategoryButtonCornerRadiusDp(isExpanded = true, buttonSizeDp = 52.dp))

        // Single-open toggle state transitions
        assertEquals("preset", nextExpandedCategoryId(currentExpandedId = null, tappedCategoryId = "preset"))
        assertEquals("accent", nextExpandedCategoryId(currentExpandedId = "preset", tappedCategoryId = "accent"))
        assertNull(nextExpandedCategoryId(currentExpandedId = "accent", tappedCategoryId = "accent"))
    }

    @Test
    fun categoryIconBar_rendersWithNavigationBarBottomPadding() {
        val categories = listOf(
            ExpressiveCategoryItem(
                id = "pos",
                label = "Position",
                icon = Icons.Default.Wifi,
                testTag = "test_cat_pos"
            ) {},
            ExpressiveCategoryItem(
                id = "bg",
                label = "Backdrop",
                icon = Icons.Default.Wifi,
                testTag = "test_cat_bg"
            ) {}
        )

        composeRule.setContent {
            QuickPanelTheme {
                ExpressiveBottomCategoryIconBar(
                    categories = categories,
                    expandedCategoryId = null,
                    onCategoryClick = {},
                    barTestTag = "test_category_bar",
                    safeBottomPadding = 32.dp
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("test_category_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("test_cat_pos").assertIsDisplayed()
        composeRule.onNodeWithTag("test_cat_bg").assertIsDisplayed()
    }

    // -------------------------------------------------------------------------
    // Feature 3: Automatic Multi-Row Height Linking for Tall / Multi-Row Tiles
    // -------------------------------------------------------------------------

    @Test
    fun resolveLinkedRowIndicesForResize_linksAllRowsOf4x4AndAnyMultiRowTileByDefault() {
        val tile4x4 = PlacedQsTile(
            tile = testTile("big_widget"),
            pageIndex = 0,
            col = 0,
            row = 0,
            colSpan = 4,
            rowSpan = 4
        )
        val singleRow5 = PlacedQsTile(
            tile = testTile("wifi"),
            pageIndex = 0,
            col = 0,
            row = 4,
            colSpan = 1,
            rowSpan = 1
        )
        val page = listOf(tile4x4, singleRow5)

        // Dragging ANY row occupied by the 4x4 tile links all 4 rows [0, 1, 2, 3]
        for (row in 0..3) {
            assertEquals(
                listOf(0, 1, 2, 3),
                resolveLinkedRowIndicesForResize(page, targetRow = row, maxRows = 5)
            )
        }

        // Unrelated single-row tile on row 4 stays independent [4]
        assertEquals(
            listOf(4),
            resolveLinkedRowIndicesForResize(page, targetRow = 4, maxRows = 5)
        )
    }

    @Test
    fun resolveLinkedRowIndicesForResize_linksTransitivelyAcrossOverlappingMultiRowTiles() {
        val tallLeft = PlacedQsTile(
            tile = testTile("left_1x2"),
            pageIndex = 0,
            col = 0,
            row = 0,
            colSpan = 1,
            rowSpan = 2
        )
        val tallRight = PlacedQsTile(
            tile = testTile("right_2x2"),
            pageIndex = 0,
            col = 1,
            row = 1,
            colSpan = 2,
            rowSpan = 2
        )
        val page = listOf(tallLeft, tallRight)

        // Row 0 links row 1 via tallLeft, which links row 2 via tallRight -> [0, 1, 2]
        assertEquals(listOf(0, 1, 2), resolveLinkedRowIndicesForResize(page, targetRow = 0, maxRows = 4))
        assertEquals(listOf(0, 1, 2), resolveLinkedRowIndicesForResize(page, targetRow = 1, maxRows = 4))
        assertEquals(listOf(0, 1, 2), resolveLinkedRowIndicesForResize(page, targetRow = 2, maxRows = 4))
        assertEquals(listOf(3), resolveLinkedRowIndicesForResize(page, targetRow = 3, maxRows = 4))
    }

    @Test
    fun computeLinkedRowResizeHeightDp_tracksFinger1To1AcrossLinkedRows() {
        val linked = listOf(0, 1, 2, 3)

        // Dragging the bottom of row 3 (4 rows above/including) by +80dp grows each row by +20dp
        val nextH = computeLinkedRowResizeHeightDp(
            dragStartHeightDp = 96f,
            totalDeltaDp = 80f,
            draggedRowIndex = 3,
            linkedRows = linked,
            minHeightDp = PanelPreferences.MIN_ADVANCED_TILE_HEIGHT_DP,
            maxHeightDp = PanelPreferences.MAX_ADVANCED_TILE_HEIGHT_DP
        )
        assertEquals(116f, nextH, 0.01f)

        // Dragging the bottom of row 0 (1 row above/including) by +20dp grows each row by +20dp
        val nextFromTop = computeLinkedRowResizeHeightDp(
            dragStartHeightDp = 96f,
            totalDeltaDp = 20f,
            draggedRowIndex = 0,
            linkedRows = linked,
            minHeightDp = PanelPreferences.MIN_ADVANCED_TILE_HEIGHT_DP,
            maxHeightDp = PanelPreferences.MAX_ADVANCED_TILE_HEIGHT_DP
        )
        assertEquals(116f, nextFromTop, 0.01f)
    }

    @Test
    fun setAdvancedRowHeightsDp_persistsAndResetsLinkedRowsAtomically() {
        PanelPreferences.setAdvancedSeparateRowHeight(context, true)
        PanelPreferences.setAdvancedRowHeightsDp(context, pageIndex = 0, rowIndices = listOf(0, 1, 2, 3), heightDp = 124f)

        for (r in 0..3) {
            assertEquals(124f, PanelPreferences.advancedPageRowHeights.value["0_$r"])
        }
        assertNull(PanelPreferences.advancedPageRowHeights.value["0_4"])
        assertEquals("R1–R4 • 124dp", formatRowHeightHandleLabel(3, listOf(0, 1, 2, 3), isCustomized = true, heightDp = 124))

        // Reset all linked rows back to Auto
        PanelPreferences.setAdvancedRowHeightsDp(
            context,
            pageIndex = 0,
            rowIndices = listOf(0, 1, 2, 3),
            heightDp = PanelPreferences.AUTO_ADVANCED_TILE_HEIGHT_DP
        )
        for (r in 0..3) {
            assertFalse(PanelPreferences.advancedPageRowHeights.value.containsKey("0_$r"))
        }
        assertEquals("R1–R4 • Auto", formatRowHeightHandleLabel(3, listOf(0, 1, 2, 3), isCustomized = false, heightDp = 96))
    }

    // -------------------------------------------------------------------------
    // Feature 1b: Copy Style Exclusively Inside Customize Tile
    // -------------------------------------------------------------------------

    @Test
    fun editModeTileStudio_copyStyleLivesOnlyInCustomizeTile_applyButtonsAppearAfterSelectingTargets() {
        val prefs = context.getSharedPreferences("quick_panel_prefs", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
        PanelPreferences.init(context, forceRefresh = true)
        PanelPreferences.setExperimentalAdvancedEditMode(context, true)
        PanelPreferences.setTileCustomActiveShapeId(context, "wifi", "squircle")
        PanelPreferences.setTileCustomInactiveShapeId(context, "wifi", "circle")

        val activeTiles = listOf(
            testTile("wifi", "Wi-Fi"),
            testTile("bluetooth", "Bluetooth"),
            testTile("nfc", "NFC")
        )

        composeRule.setContent {
            QuickPanelTheme {
                androidx.compose.runtime.CompositionLocalProvider(
                    com.example.ui.theme.LocalIsDarkTheme provides false
                ) {
                    val scrollState = androidx.compose.foundation.rememberScrollState()
                    EditModeTileStudio(
                        activeTiles = activeTiles,
                        inactiveTiles = emptyList(),
                        gridLayout = com.example.model.QsGridLayout.GRID_4X3,
                        editScrollState = scrollState,
                        onTilesUpdated = { _, _ -> },
                        onDone = {}
                    )
                }
            }
        }

        // 1. Verify '+' menu no longer exposes a Copy Style entry
        composeRule.onNodeWithTag("edit_studio_plus_menu_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("edit_studio_menu_global_button").assertIsDisplayed()
        composeRule.onNodeWithTag("edit_studio_menu_copy_style_button").assertDoesNotExist()
        // Close menu
        composeRule.onNodeWithTag("edit_studio_plus_menu_button").performClick()
        composeRule.waitForIdle()

        // 2. Open "Customize Tile" for Wi-Fi -> "Apply to others" button appears
        composeRule.onNodeWithTag("tile_customize_button_wifi").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("unified_tile_customize_copy_btn").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        // 3. Copy bar appears; Apply buttons do NOT appear while 0 targets are selected
        composeRule.onNodeWithTag("edit_studio_copy_paste_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("edit_studio_copy_paste_apply_row").assertDoesNotExist()
        composeRule.onNodeWithTag("edit_studio_done_copy_paste_button").assertDoesNotExist()
        composeRule.onNodeWithTag("edit_studio_apply_all_copy_paste_button").assertDoesNotExist()

        // 4. Select target tiles on the grid -> Apply Custom & Apply All buttons appear
        composeRule.onNodeWithTag("tile_copy_select_overlay_bluetooth").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("edit_studio_copy_paste_apply_row").assertIsDisplayed()
        composeRule.onNodeWithTag("edit_studio_done_copy_paste_button").assertIsDisplayed()
        composeRule.onNodeWithTag("edit_studio_apply_all_copy_paste_button").assertIsDisplayed()

        // Select a second target and tap Apply All (2)
        composeRule.onNodeWithTag("tile_copy_select_overlay_nfc").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("edit_studio_apply_all_copy_paste_button").performClick()
        composeRule.waitForIdle()

        assertEquals("squircle", PanelPreferences.tileCustomShapes.value["bluetooth"])
        assertEquals("circle", PanelPreferences.tileCustomInactiveShapes.value["bluetooth"])
        assertEquals("squircle", PanelPreferences.tileCustomShapes.value["nfc"])
        assertEquals("circle", PanelPreferences.tileCustomInactiveShapes.value["nfc"])
        composeRule.onNodeWithTag("edit_studio_copy_paste_bar").assertDoesNotExist()

        prefs.edit().clear().commit()
        PanelPreferences.init(context, forceRefresh = true)
    }
}
