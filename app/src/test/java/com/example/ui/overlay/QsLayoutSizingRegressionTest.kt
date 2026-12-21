package com.example.ui.overlay

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import androidx.test.core.app.ApplicationProvider
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.performClick
import com.example.data.PanelPreferences
import com.example.model.BrightnessTileSliderStyle
import com.example.model.ComplicationSublinePlacement
import com.example.model.LargeTileCustomStyle
import com.example.model.LargeTileStylePreset
import com.example.model.Media4x1Config
import com.example.model.QsGridLayout
import com.example.model.QsTileModel
import com.example.model.TileCategory
import com.example.model.TileCornerStyle
import com.example.model.TileGridPosition
import com.example.model.TileInsideStyle
import com.example.model.TileState
import com.example.model.Volume2x2Variant
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.QuickPanelTheme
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
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xxhdpi")
class QsLayoutSizingRegressionTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context

    private fun sampleTile(id: String): QsTileModel = QsTileModel(
        id = id,
        label = "Tile $id",
        subtitle = "Connected",
        state = TileState.ACTIVE,
        category = TileCategory.CONNECTIVITY,
        iconVector = Icons.Default.Wifi
    )

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("quick_panel_prefs", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
        PanelPreferences.init(context, forceRefresh = true)
    }

    @After
    fun tearDown() {
        context.getSharedPreferences("quick_panel_prefs", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
        PanelPreferences.init(context, forceRefresh = true)
    }

    // Bug 1: Non-advanced QS container must wrap content height tightly instead of leaving empty bottom space.
    @Test
    fun nonAdvancedPagerWrapsContentTightlyWhenUnderMaxViewport() {
        PanelPreferences.setExperimentalAdvancedEditMode(context, false)
        PanelPreferences.setDisableLabelsInExpanded(context, false)

        val tiles = (1..8).map { sampleTile("t$it") }
        val maxViewportDp = 500.dp

        composeRule.setContent {
            QuickPanelTheme {
                CompositionLocalProvider(LocalIsDarkTheme provides false) {
                    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 1 })
                    Box(
                        modifier = Modifier
                            .width(360.dp)
                            .testTag("non_adv_pager_container")
                    ) {
                        QsTileHorizontalPager(
                            pagerState = pagerState,
                            tilePages = listOf(tiles),
                            placedTilePages = emptyList(),
                            useAdvancedGrid = false,
                            advancedRowHeight = 100.dp,
                            columns = 4,
                            maxRows = 2,
                            pageRowHeightsList = listOf(listOf(100.dp, 100.dp)),
                            rowGap = 10.dp,
                            maxViewportHeightDp = maxViewportDp,
                            separateRowHeightEnabled = false,
                            pageRowHeightsMap = emptyMap(),
                            placeholderTile = sampleTile("placeholder"),
                            brightness = 50,
                            onBrightnessChange = {},
                            onTileClick = {},
                            onTileLongClick = {},
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = maxViewportDp)
                        )
                    }
                }
            }
        }

        val containerBounds = composeRule.onNodeWithTag("non_adv_pager_container").getUnclippedBoundsInRoot()
        val heightDp = containerBounds.height.value
        // 2 rows of standard circular tiles are ~180dp tall; must NOT stretch to 500dp max viewport
        assertTrue(
            "Expected non-advanced pager container to wrap content (< 240dp), but was ${heightDp}dp",
            heightDp < 240f && heightDp > 120f
        )
    }

    @Test
    fun nonAdvancedPagerClampsAtMaxViewportWhenContentOverflows() {
        PanelPreferences.setExperimentalAdvancedEditMode(context, false)
        PanelPreferences.setDisableLabelsInExpanded(context, false)

        val tiles = (1..20).map { sampleTile("overflow_$it") }
        val maxViewportDp = 220.dp

        composeRule.setContent {
            QuickPanelTheme {
                CompositionLocalProvider(LocalIsDarkTheme provides false) {
                    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 1 })
                    Box(
                        modifier = Modifier
                            .width(360.dp)
                            .testTag("non_adv_overflow_container")
                    ) {
                        QsTileHorizontalPager(
                            pagerState = pagerState,
                            tilePages = listOf(tiles),
                            placedTilePages = emptyList(),
                            useAdvancedGrid = false,
                            advancedRowHeight = 100.dp,
                            columns = 4,
                            maxRows = 5,
                            pageRowHeightsList = listOf(List(5) { 100.dp }),
                            rowGap = 10.dp,
                            maxViewportHeightDp = maxViewportDp,
                            separateRowHeightEnabled = false,
                            pageRowHeightsMap = emptyMap(),
                            placeholderTile = sampleTile("placeholder"),
                            brightness = 50,
                            onBrightnessChange = {},
                            onTileClick = {},
                            onTileLongClick = {},
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = maxViewportDp)
                        )
                    }
                }
            }
        }

        val containerBounds = composeRule.onNodeWithTag("non_adv_overflow_container").getUnclippedBoundsInRoot()
        assertTrue(
            "Overflowing non-advanced pager should clamp at ~220dp, got ${containerBounds.height.value}dp",
            abs(containerBounds.height.value - 220f) <= 2f
        )
    }

    // Bug 2: Restoring compact 86dp row height when subtitles are hidden or moved inside in Advanced Edit Mode.
    @Test
    fun disablingOrMovingSubtitlesInsideRestoresPrevious86dpRowHeight() {
        assertEquals(
            86.dp,
            resolveEffectiveAdvancedRowHeightDp(
                advancedModeEnabled = true,
                customTileHeightDp = 0f,
                disableLabels = false,
                labelsInside = false,
                defaultWithLabelsDp = 100.dp,
                hideSubtitles = true,
                subtitlesInside = false
            )
        )
        assertEquals(
            86.dp,
            resolveEffectiveAdvancedRowHeightDp(
                advancedModeEnabled = true,
                customTileHeightDp = 0f,
                disableLabels = false,
                labelsInside = false,
                defaultWithLabelsDp = 96.dp,
                hideSubtitles = false,
                subtitlesInside = true
            )
        )
        // With subtitles outside, keeps full subtitle row height (96dp / 100dp)
        assertEquals(
            100.dp,
            resolveEffectiveAdvancedRowHeightDp(
                advancedModeEnabled = true,
                customTileHeightDp = 0f,
                disableLabels = false,
                labelsInside = false,
                defaultWithLabelsDp = 100.dp,
                hideSubtitles = false,
                subtitlesInside = false
            )
        )
        // At 86dp row height without outside subtitle space, 1x1 shape remains 56x56dp
        val (shapeW, shapeH) = computeAdvancedShapeBoxSize(
            tileWidth = 84.dp,
            tileHeight = 86.dp,
            singleCellWidth = 84.dp,
            singleCellHeight = 86.dp,
            baseShapeSize = 56.dp,
            isSquareAspect = true,
            noOutsideLabel = false,
            hasCustomTileHeight = false,
            reserveSubtitleSpace = false
        )
        assertEquals(56.dp, shapeW)
        assertEquals(56.dp, shapeH)
    }

    // Bug 3: Disabled-label square tiles must remain strictly 1:1 in both Advanced Edit Mode and Non-Advanced mode.
    @Test
    fun disabledLabelSquareTilesStayOneToOneInAdvancedShapeSizing() {
        // 4 columns: cellW = 84dp, cellH = 76dp -> 1x1 must be 76x76dp, not 84x76dp
        val (w4, h4) = computeAdvancedShapeBoxSize(
            tileWidth = 84.dp,
            tileHeight = 76.dp,
            singleCellWidth = 84.dp,
            singleCellHeight = 76.dp,
            baseShapeSize = 84.dp,
            isSquareAspect = true,
            noOutsideLabel = true,
            hasCustomTileHeight = false
        )
        assertEquals(w4, h4)
        assertEquals(76.dp, w4)

        // 2 columns: cellW = 172dp, cellH = 76dp -> 1x1 must be 76x76dp, not 172x76dp
        val (w2, h2) = computeAdvancedShapeBoxSize(
            tileWidth = 172.dp,
            tileHeight = 76.dp,
            singleCellWidth = 172.dp,
            singleCellHeight = 76.dp,
            baseShapeSize = 172.dp,
            isSquareAspect = true,
            noOutsideLabel = true,
            hasCustomTileHeight = false
        )
        assertEquals(w2, h2)
        assertEquals(76.dp, w2)

        // 2x2 span: tileW = 176dp, tileH = 160dp -> 2x2 must be 160x160dp (1:1)
        val (w2x2, h2x2) = computeAdvancedShapeBoxSize(
            tileWidth = 176.dp,
            tileHeight = 160.dp,
            singleCellWidth = 84.dp,
            singleCellHeight = 76.dp,
            baseShapeSize = 84.dp,
            isSquareAspect = true,
            noOutsideLabel = true,
            hasCustomTileHeight = false
        )
        assertEquals(w2x2, h2x2)
        assertEquals(160.dp, w2x2)

        // 2x1 pill tile: isSquareAspect = false keeps full width (176 x 76)
        val (w2x1, h2x1) = computeAdvancedShapeBoxSize(
            tileWidth = 176.dp,
            tileHeight = 76.dp,
            singleCellWidth = 84.dp,
            singleCellHeight = 76.dp,
            baseShapeSize = 84.dp,
            isSquareAspect = false,
            noOutsideLabel = true,
            hasCustomTileHeight = false
        )
        assertEquals(176.dp, w2x1)
        assertEquals(76.dp, h2x1)
    }

    @Test
    fun circularQsTileShapeStaysOneToOneWhenLabelsDisabledAcrossColumnCounts() {
        PanelPreferences.setExperimentalAdvancedEditMode(context, false)
        PanelPreferences.setDisableLabelsInExpanded(context, true)

        val columnWidths = listOf(
            2 to 130.dp,
            3 to 106.dp,
            4 to 74.dp
        )

        composeRule.setContent {
            QuickPanelTheme {
                CompositionLocalProvider(LocalIsDarkTheme provides false) {
                    androidx.compose.foundation.layout.Column {
                        columnWidths.forEach { (cols, tileW) ->
                            CircularQsTile(
                                tile = sampleTile("sq_$cols"),
                                morphProgress = 1f,
                                tileWidth = tileW,
                                columns = cols
                            )
                        }
                    }
                }
            }
        }

        columnWidths.forEach { (cols, _) ->
            val bounds = composeRule.onNodeWithTag("tile_shape_sq_$cols", useUnmergedTree = true).getUnclippedBoundsInRoot()
            assertTrue(
                "Tile shape for $cols columns should have positive size, got ${bounds.width} x ${bounds.height}",
                bounds.width.value >= 56f
            )
            assertTrue(
                "Tile shape for $cols columns must be 1:1 when labels are disabled, got ${bounds.width} x ${bounds.height}",
                abs(bounds.width.value - bounds.height.value) <= 1f
            )
        }
    }

    @Test
    fun resetAdvancedTileLayout_clearsGridLayoutPrefsWhilePreservingStyling() {
        PanelPreferences.setExperimentalAdvancedEditMode(context, true)
        PanelPreferences.setTileCellSpan(context, "wifi", 2, 2)
        PanelPreferences.setAdvancedTilePositions(context, mapOf("wifi" to TileGridPosition(1, 2, 1)))
        PanelPreferences.setAdvancedSeparateRowHeight(context, true)
        PanelPreferences.setAdvancedRowHeightsDp(context, 0, listOf(0, 1), 124f)
        PanelPreferences.setAdvancedTileHeightDp(context, 118f)
        PanelPreferences.setAdvancedTileSpacingDp(context, 16f)
        PanelPreferences.setAdvancedAdditionalRows(context, 3)
        PanelPreferences.setAdvancedAllowOverlapEditing(context, true)
        // Styling should NOT be wiped when only resetting layout
        PanelPreferences.setTileCustomActiveShapeId(context, "wifi", "squircle")
        PanelPreferences.setLargeTileCustomStyle(
            context,
            "bluetooth",
            LargeTileCustomStyle(preset = LargeTileStylePreset.GRADIENT)
        )

        PanelPreferences.resetAdvancedTileLayout(context)

        assertTrue(PanelPreferences.tileCellSpans.value.isEmpty())
        assertTrue(PanelPreferences.advancedTilePositions.value.isEmpty())
        assertTrue(PanelPreferences.advancedPageRowHeights.value.isEmpty())
        assertFalse(PanelPreferences.advancedSeparateRowHeight.value)
        assertEquals(PanelPreferences.AUTO_ADVANCED_TILE_HEIGHT_DP, PanelPreferences.advancedTileHeightDp.value, 0.01f)
        assertEquals(PanelPreferences.DEFAULT_ADVANCED_TILE_SPACING_DP, PanelPreferences.advancedTileSpacingDp.value, 0.01f)
        assertEquals(PanelPreferences.DEFAULT_ADVANCED_ADDITIONAL_ROWS, PanelPreferences.advancedAdditionalRows.value)
        assertFalse(PanelPreferences.advancedAllowOverlapEditing.value)

        // Custom tile styles remain intact
        assertEquals("squircle", PanelPreferences.tileCustomShapes.value["wifi"])
        assertEquals(LargeTileStylePreset.GRADIENT, PanelPreferences.largeTileStyles.value["bluetooth"]?.preset)
    }

    @Test
    fun restoreDefaultTileOrderAndVisibility_restoresSystemDefaultsAndPreservesCustomTiles() {
        val currentActive = listOf(
            sampleTile("nfc").copy(isVisible = true),          // default inactive
            sampleTile("bluetooth").copy(isVisible = true),    // default active index 1
            sampleTile("wifi").copy(isVisible = true)          // default active index 0
        )
        val currentInactive = listOf(
            sampleTile("torch").copy(isVisible = false),       // default active index 2
            sampleTile("custom_app_tile").copy(isVisible = false) // non-default third-party tile
        )

        val (restoredActive, restoredInactive) = restoreDefaultTileOrderAndVisibility(
            activeTiles = currentActive,
            inactiveTiles = currentInactive
        )

        assertEquals(listOf("wifi", "bluetooth", "torch"), restoredActive.map { it.id })
        assertTrue(restoredActive.all { it.isVisible })
        assertTrue(restoredInactive.any { it.id == "nfc" && !it.isVisible })
        assertTrue(restoredInactive.any { it.id == "custom_app_tile" && !it.isVisible })
    }

    @Test
    fun editModeTileStudio_resetLayoutButtonResetsLayoutAndOptionallyRestoresOrder() {
        PanelPreferences.setExperimentalAdvancedEditMode(context, true)
        PanelPreferences.setTileCellSpan(context, "wifi", 2, 1)
        PanelPreferences.setAdvancedTileSpacingDp(context, 15f)
        PanelPreferences.setAdvancedAdditionalRows(context, 2)
        PanelPreferences.setAdvancedAllowOverlapEditing(context, true)
        PanelPreferences.setAdvancedTilePositions(context, mapOf("wifi" to TileGridPosition(0, 1, 1)))

        // Customize Portrait QS tile & complication settings
        PanelPreferences.setEnabledTileShapeId(context, "squircle")
        PanelPreferences.setDisabledTileShapeId(context, "pill")
        PanelPreferences.setTileCustomActiveShapeId(context, "wifi", "hexagon")
        PanelPreferences.setTileCornerStyle(context, "wifi", TileCornerStyle(activeCornerDp = 12f, inactiveCornerDp = 6f, replaceXmlWithRounded = true))
        PanelPreferences.setLargeTileCustomStyle(context, "bluetooth", LargeTileCustomStyle(preset = LargeTileStylePreset.GLASS))
        PanelPreferences.setTileInsideStyle(context, "wifi", TileInsideStyle(hideLabel = true, iconSizeDp = 28f))
        PanelPreferences.setTileOutlineEnabled(context, true)
        PanelPreferences.setShowQsTileGradient(context, true)
        PanelPreferences.setEnableTileTopRim(context, true)
        PanelPreferences.setComplicationTileShapeId(context, "clover")
        PanelPreferences.setInactiveComplicationTileShapeId(context, "diamond")
        PanelPreferences.setComplicationArcThicknessDp(context, 6.5f)
        PanelPreferences.setComplicationOutlineEnabled(context, true)
        PanelPreferences.setComplicationSublinePlacement(context, ComplicationSublinePlacement.BELOW_RING)
        PanelPreferences.setBrightnessTileSliderStyle(context, BrightnessTileSliderStyle.GRADIENT_PILL)
        PanelPreferences.setVolumeTileSliderStyle(context, BrightnessTileSliderStyle.WAVY)
        PanelPreferences.setVolume2x2Variant(context, Volume2x2Variant.SOUND_MODES)
        PanelPreferences.setMedia4x1Config(context, Media4x1Config(hideArtwork = true, showPrevButton = true, showPlayPauseButton = true, showNextButton = true))
        PanelPreferences.setBatteryComplicationCornerDp(context, 16f)

        // Seed distinct Portrait QQS & Landscape QQS settings to verify Reset Layout stays mode-isolated
        PanelPreferences.setQqsBrightnessTileSliderStyle(context, BrightnessTileSliderStyle.MINIMAL)
        PanelPreferences.setQsLandscapeBrightnessTileSliderStyle(context, BrightnessTileSliderStyle.PILL)

        val initialActive = listOf(
            sampleTile("bluetooth"),
            sampleTile("wifi"),
            sampleTile("nfc")
        )
        val initialInactive = listOf(sampleTile("torch").copy(isVisible = false))
        var updatedActive: List<QsTileModel>? = null
        var updatedInactive: List<QsTileModel>? = null

        composeRule.setContent {
            QuickPanelTheme {
                CompositionLocalProvider(LocalIsDarkTheme provides false) {
                    val scrollState = rememberScrollState()
                    EditModeTileStudio(
                        activeTiles = initialActive,
                        inactiveTiles = initialInactive,
                        gridLayout = QsGridLayout.GRID_4X3,
                        editScrollState = scrollState,
                        onTilesUpdated = { nextActive, nextInactive ->
                            updatedActive = nextActive
                            updatedInactive = nextInactive
                        },
                        onDone = {}
                    )
                }
            }
        }

        // Verify reset layout button is shown in Advanced Edit Mode header
        composeRule.onNodeWithTag("edit_studio_reset_layout_button").assertIsDisplayed()
        // Also verify menu item exists in '+' menu
        composeRule.onNodeWithTag("edit_studio_plus_menu_button").performClick()
        composeRule.onNodeWithTag("edit_studio_menu_reset_layout_button").assertIsDisplayed().performClick()

        composeRule.onNodeWithTag("edit_studio_reset_layout_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("edit_studio_reset_order_option_row").performClick()
        composeRule.onNodeWithTag("edit_studio_reset_layout_confirm_button").performClick()

        composeRule.waitForIdle()
        // Layout reset
        assertTrue(PanelPreferences.tileCellSpans.value.isEmpty())
        assertTrue(PanelPreferences.advancedTilePositions.value.isEmpty())
        assertEquals(PanelPreferences.DEFAULT_ADVANCED_TILE_SPACING_DP, PanelPreferences.advancedTileSpacingDp.value, 0.01f)
        assertEquals(PanelPreferences.DEFAULT_ADVANCED_ADDITIONAL_ROWS, PanelPreferences.advancedAdditionalRows.value)
        assertFalse(PanelPreferences.advancedAllowOverlapEditing.value)
        assertEquals(listOf("wifi", "bluetooth", "torch"), updatedActive?.map { it.id })
        assertEquals(listOf("nfc"), updatedInactive?.map { it.id })

        // Portrait QS tile settings reset
        assertEquals("circle", PanelPreferences.enabledTileShapeId.value)
        assertEquals("circle", PanelPreferences.disabledTileShapeId.value)
        assertTrue(PanelPreferences.tileCustomShapes.value.isEmpty())
        assertTrue(PanelPreferences.tileCornerStyles.value.isEmpty())
        assertTrue(PanelPreferences.largeTileStyles.value.isEmpty())
        assertTrue(PanelPreferences.tileInsideStyles.value.isEmpty())
        assertFalse(PanelPreferences.tileOutlineEnabled.value)
        assertFalse(PanelPreferences.showQsTileGradient.value)
        assertFalse(PanelPreferences.enableTileTopRim.value)

        // Portrait QS complication settings reset
        assertEquals("circle", PanelPreferences.complicationTileShapeId.value)
        assertEquals("circle", PanelPreferences.inactiveComplicationTileShapeId.value)
        assertEquals(4.0f, PanelPreferences.complicationArcThicknessDp.value, 0.01f)
        assertFalse(PanelPreferences.complicationOutlineEnabled.value)
        assertEquals(ComplicationSublinePlacement.INSIDE_RING, PanelPreferences.complicationSublinePlacement.value)
        assertEquals(BrightnessTileSliderStyle.MATERIAL_3, PanelPreferences.brightnessTileSliderStyle.value)
        assertEquals(BrightnessTileSliderStyle.MATERIAL_3, PanelPreferences.volumeTileSliderStyle.value)
        assertEquals(Volume2x2Variant.SLIDER_STEPPER, PanelPreferences.volume2x2Variant.value)
        assertEquals(Media4x1Config(), PanelPreferences.media4x1Config.value)
        assertEquals(PanelPreferences.DEFAULT_BATTERY_COMPLICATION_CORNER_DP, PanelPreferences.batteryComplicationCornerDp.value, 0.01f)

        // Portrait QQS & Landscape QQS settings stay isolated
        assertEquals(BrightnessTileSliderStyle.MINIMAL, PanelPreferences.qqsGlobalTileSettings.value.brightnessTileSliderStyle)
        assertEquals(BrightnessTileSliderStyle.PILL, PanelPreferences.qsLandscapeLayout.value.brightnessTileSliderStyle)
    }

    // Bug 4: Subtitles on custom-sized complications (1x2, 2x1, 2x2) must never be cut off; 1x1 stays untouched.
    @Test
    fun customSizedComplicationReservePreventsSubtitleClippingAcross1x2_2x1_2x2() {
        val scenarios = listOf(
            // (label, tileWidth, tileHeight, shapeWidth, shapeHeight, maxLines, fontScale)
            Triple("1x2_tall_wrapped", 84.dp to 202.dp, 84.dp to 190.dp),
            Triple("2x1_compact_row", 178.dp to 96.dp, 178.dp to 74.dp),
            Triple("2x2_square_card", 178.dp to 202.dp, 178.dp to 180.dp)
        )
        for ((name, tileSize, shapeSize) in scenarios) {
            val maxLines = if (tileSize.first < 115.dp && tileSize.second > tileSize.first * 1.25f) 2 else 1
            for (fontScale in listOf(1.0f, 1.3f)) {
                val reserve = computeComplicationOutsideLabelReserveDp(
                    labelFontSizeSp = 12f,
                    subtitleFontSizeSp = 10.5f,
                    showOutsideLabel = true,
                    showOutsideSubtitle = true,
                    fontScale = fontScale,
                    subtitleMaxLines = maxLines
                )
                val (resolvedW, resolvedH) = resolveComplicationCellShapeDimensions(
                    tileWidth = tileSize.first,
                    tileHeight = tileSize.second,
                    shapeWidth = shapeSize.first,
                    shapeHeight = shapeSize.second,
                    showOutsideLabel = true,
                    labelReserveDp = reserve
                )
                assertTrue(
                    "Resolved width should stay <= tileWidth for $name",
                    resolvedW <= tileSize.first
                )
                assertTrue(
                    "Resolved height ($resolvedH) + subtitle reserve ($reserve) must fit inside tileHeight (${tileSize.second}) for $name at fontScale=$fontScale",
                    resolvedH + reserve <= tileSize.second + 0.01.dp
                )
            }
        }
    }

    @Test
    fun isTileOutsideSubtitleShown_enablesReserveForCustomSizedNonMediaComplicationEvenWhenSubtitleBlank() {
        val blankCustomComp = sampleTile("comp_net_speed").copy(
            category = TileCategory.COMPLICATION,
            subtitle = ""
        )
        val blank1x1Tile = sampleTile("wifi").copy(
            subtitle = ""
        )

        // 1x1 behavior stays identical to isTileOutsideSubtitleVisible (false when subtitle is blank)
        assertFalse(
            isTileOutsideSubtitleShown(
                tile = blank1x1Tile,
                colSpan = 1,
                rowSpan = 1,
                advancedModeEnabled = true,
                globalDisableLabels = false,
                globalHideSubtitles = false,
                globalSubtitlesInside = false,
                perTileInsideStyles = emptyMap()
            )
        )

        // Custom-sized (1x2, 2x1, 2x2) complication enables outside subtitle reserve even before live subtitle fills
        for ((cSpan, rSpan) in listOf(1 to 2, 2 to 1, 2 to 2)) {
            assertTrue(
                "Expected outside subtitle shown for ${cSpan}x${rSpan} complication",
                isTileOutsideSubtitleShown(
                    tile = blankCustomComp,
                    colSpan = cSpan,
                    rowSpan = rSpan,
                    advancedModeEnabled = true,
                    globalDisableLabels = false,
                    globalHideSubtitles = false,
                    globalSubtitlesInside = false,
                    perTileInsideStyles = emptyMap()
                )
            )
        }
    }

    @Test
    fun customSizedComplicationCellsFitSubtitleWithinTileBoundsWithoutClipping() {
        PanelPreferences.setExperimentalAdvancedEditMode(context, true)
        PanelPreferences.setDisableLabelsInExpanded(context, false)
        PanelPreferences.setTileLabelsInside(context, false)
        PanelPreferences.setHideTileSubtitles(context, false)
        PanelPreferences.setTileSubtitlesInside(context, false)

        val storageSpec = com.example.model.ComplicationTileModel(
            id = "comp_storage",
            title = "Storage",
            subline = "128/256 GB",
            progress = 0.5f,
            sublinePlacement = com.example.model.ComplicationSublinePlacement.BELOW_RING
        )
        val storageTile = sampleTile("comp_storage").copy(
            label = "Storage",
            subtitle = "Half full",
            category = TileCategory.COMPLICATION,
            complicationSpec = storageSpec
        )
        val batteryTile = sampleTile("comp_battery_2x1").copy(
            label = "Battery",
            subtitle = "Saver On",
            category = TileCategory.COMPLICATION
        )

        composeRule.setContent {
            QuickPanelTheme {
                CompositionLocalProvider(LocalIsDarkTheme provides false) {
                    androidx.compose.foundation.layout.Column {
                        // 1x2 custom-sized generic complication (CircularQsTile with isCustomSizedTile = true)
                        Box(
                            modifier = Modifier
                                .width(84.dp)
                                .height(190.dp)
                                .testTag("custom_comp_1x2_host")
                        ) {
                            CircularQsTile(
                                tile = storageTile,
                                morphProgress = 1f,
                                tileWidth = 84.dp,
                                tileHeightOverride = 190.dp,
                                columns = 4,
                                customShapeWidth = 84.dp,
                                customShapeHeight = 160.dp,
                                isCustomSizedTile = true
                            )
                        }

                        // 2x1 custom-sized battery complication
                        Box(
                            modifier = Modifier
                                .width(178.dp)
                                .height(96.dp)
                                .testTag("custom_comp_2x1_host")
                        ) {
                            BatteryComplicationCell(
                                tile = batteryTile,
                                isVertical = false,
                                cornerDp = 22f,
                                accentColor = androidx.compose.material3.MaterialTheme.colorScheme.primary,
                                inactiveTrackColor = androidx.compose.material3.MaterialTheme.colorScheme.surfaceVariant,
                                isInteractive = false,
                                tileWidth = 178.dp,
                                tileHeight = 96.dp,
                                shapeWidth = 178.dp,
                                shapeHeight = 68.dp
                            )
                        }

                        // 1x1 control tile must stay completely unaffected (56x56 shape)
                        CircularQsTile(
                            tile = sampleTile("ctrl_1x1"),
                            morphProgress = 1f,
                            tileWidth = 84.dp,
                            columns = 4,
                            customShapeWidth = 56.dp,
                            customShapeHeight = 56.dp,
                            isCustomSizedTile = false
                        )
                    }
                }
            }
        }

        composeRule.waitForIdle()

        val host1x2Bounds = composeRule.onNodeWithTag("custom_comp_1x2_host").getUnclippedBoundsInRoot()
        val storageSubBounds = composeRule.onNodeWithText("Half full").getUnclippedBoundsInRoot()
        assertTrue(
            "1x2 complication subtitle bottom (${storageSubBounds.bottom}) must stay within tile bottom (${host1x2Bounds.bottom})",
            storageSubBounds.bottom <= host1x2Bounds.bottom + 0.5.dp
        )

        val host2x1Bounds = composeRule.onNodeWithTag("custom_comp_2x1_host").getUnclippedBoundsInRoot()
        val batterySubNodes = composeRule.onAllNodesWithText("%", substring = true, useUnmergedTree = true)
            .fetchSemanticsNodes()
        assertTrue(
            "Expected at least 1 battery percentage node in 2x1 battery complication",
            batterySubNodes.isNotEmpty()
        )
        batterySubNodes.forEach { node ->
            val bottomDp = with(composeRule.density) { node.boundsInRoot.bottom.toDp() }
            assertTrue(
                "2x1 battery complication text bottom ($bottomDp) must stay within tile bottom (${host2x1Bounds.bottom})",
                bottomDp <= host2x1Bounds.bottom + 0.5.dp
            )
        }

        val ctrl1x1Shape = composeRule.onNodeWithTag("tile_shape_ctrl_1x1", useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertTrue(
            "1x1 control tile shape must remain 56x56dp, got ${ctrl1x1Shape.width} x ${ctrl1x1Shape.height}",
            abs(ctrl1x1Shape.width.value - 56f) <= 1f && abs(ctrl1x1Shape.height.value - 56f) <= 1f
        )
    }
}
