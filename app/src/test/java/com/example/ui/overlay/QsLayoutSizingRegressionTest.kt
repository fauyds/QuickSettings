package com.example.ui.overlay

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import androidx.test.core.app.ApplicationProvider
import com.example.data.PanelPreferences
import com.example.model.QsTileModel
import com.example.model.TileCategory
import com.example.model.TileState
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.QuickPanelTheme
import org.junit.After
import org.junit.Assert.assertEquals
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
}
