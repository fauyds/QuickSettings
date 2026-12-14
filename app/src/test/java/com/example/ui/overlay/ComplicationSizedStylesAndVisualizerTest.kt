package com.example.ui.overlay

import android.content.Context
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.data.PanelPreferences
import com.example.model.BrightnessTileSliderStyle
import com.example.model.ComplicationLayoutStyle
import com.example.model.ComplicationSizeBucket
import com.example.model.ComplicationTileModel
import com.example.model.LargeTileCustomStyle
import com.example.model.QsTileModel
import com.example.model.ResolvedVisualizerConfig
import com.example.model.TileCategory
import com.example.model.TileState
import com.example.model.VisualizerComplicationStyle
import com.example.model.VisualizerDensityLevel
import com.example.model.VisualizerEnergyLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h840dp-xxhdpi")
class ComplicationSizedStylesAndVisualizerTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun eachSizeBucketHasDedicatedDistinctStylesAndPersistsAcrossReinit() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        PanelPreferences.init(context)

        // Verify distinct non-overlapping custom styles per size bucket
        val seenNonDefaultIds = mutableSetOf<String>()
        for (bucket in ComplicationSizeBucket.entries) {
            val styles = ComplicationLayoutStyle.stylesForBucket(bucket)
            assertEquals(ComplicationLayoutStyle.DEFAULT, styles.first())
            assertTrue("Bucket ${bucket.id} should have multiple dedicated styles", styles.size >= 5)
            styles.drop(1).forEach { style ->
                assertEquals(bucket, style.bucket)
                assertTrue("Duplicate style id ${style.id}", seenNonDefaultIds.add(style.id))
            }
        }

        // Verify span -> bucket mapping
        assertEquals(ComplicationSizeBucket.SQUARE_1X1, ComplicationSizeBucket.fromSpan(1, 1))
        assertEquals(ComplicationSizeBucket.WIDE_2X1, ComplicationSizeBucket.fromSpan(2, 1))
        assertEquals(ComplicationSizeBucket.TALL_1X2, ComplicationSizeBucket.fromSpan(1, 2))
        assertEquals(ComplicationSizeBucket.SQUARE_2X2, ComplicationSizeBucket.fromSpan(2, 2))
        assertEquals(ComplicationSizeBucket.BANNER_WIDE, ComplicationSizeBucket.fromSpan(3, 1))
        assertEquals(ComplicationSizeBucket.BANNER_WIDE, ComplicationSizeBucket.fromSpan(4, 1))
        assertEquals(ComplicationSizeBucket.CUSTOM_LARGE, ComplicationSizeBucket.fromSpan(3, 2))
        assertEquals(ComplicationSizeBucket.CUSTOM_LARGE, ComplicationSizeBucket.fromSpan(4, 2))

        // Verify persistence round-trip for QS, QQS, and global styles including visualizer options
        val savedStyle = LargeTileCustomStyle(
            complicationSizeStyles = mapOf(
                ComplicationSizeBucket.SQUARE_1X1.id to ComplicationLayoutStyle.COMPACT_RING_BADGE.id,
                ComplicationSizeBucket.WIDE_2X1.id to ComplicationLayoutStyle.METRO_SPLIT.id,
                ComplicationSizeBucket.SQUARE_2X2.id to ComplicationLayoutStyle.EDITORIAL_HERO.id,
                ComplicationSizeBucket.CUSTOM_LARGE.id to ComplicationLayoutStyle.COMMAND_DECK.id
            ),
            visualizerStyleId = VisualizerComplicationStyle.SMOOTH_WAVEFORM.id,
            visualizerDensity = VisualizerDensityLevel.DENSE.value,
            visualizerEnergy = VisualizerEnergyLevel.ENERGETIC.value,
            visualizerRoundedCaps = false,
            visualizerShowTrackInfo = true
        )
        PanelPreferences.setLargeTileCustomStyle(context, "comp_cpu", savedStyle)
        PanelPreferences.setQqsLargeTileCustomStyle(context, "comp_visualizer", savedStyle)
        PanelPreferences.init(context)

        assertEquals(savedStyle, PanelPreferences.largeTileStyles.value["comp_cpu"])
        assertEquals(savedStyle, PanelPreferences.qqsLargeTileStyles.value["comp_visualizer"])

        // Verify bucket-scoped resolution does not leak across mismatched sizes
        val cpuTile = QsTileModel(
            id = "comp_cpu",
            label = "CPU",
            subtitle = "42%",
            state = TileState.ACTIVE,
            category = TileCategory.COMPLICATION,
            isVisible = true
        )
        assertEquals(
            ComplicationLayoutStyle.COMPACT_RING_BADGE,
            resolveEffectiveComplicationLayoutStyle(cpuTile, 1, 1, savedStyle, null)
        )
        assertEquals(
            ComplicationLayoutStyle.METRO_SPLIT,
            resolveEffectiveComplicationLayoutStyle(cpuTile, 2, 1, savedStyle, null)
        )
        assertEquals(
            ComplicationLayoutStyle.DEFAULT,
            resolveEffectiveComplicationLayoutStyle(cpuTile, 1, 2, savedStyle, null)
        )
        assertEquals(
            ComplicationLayoutStyle.COMMAND_DECK,
            resolveEffectiveComplicationLayoutStyle(cpuTile, 3, 2, savedStyle, null)
        )

        // Cleanup
        PanelPreferences.setLargeTileCustomStyle(context, "comp_cpu", null)
        PanelPreferences.setQqsLargeTileCustomStyle(context, "comp_visualizer", null)
    }

    @Test
    fun sizedComplicationStyleCellRendersCleanlyAcrossAllSizeBuckets() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        PanelPreferences.init(context)

        val tile = QsTileModel(
            id = "comp_cpu",
            label = "CPU",
            subtitle = "58%",
            state = TileState.ACTIVE,
            category = TileCategory.COMPLICATION,
            iconVector = Icons.Default.Memory,
            isVisible = true,
            complicationSpec = ComplicationTileModel(
                id = "comp_cpu",
                title = "CPU",
                subline = "58%",
                progress = 0.58f,
                icon = Icons.Default.Memory,
                isActive = true
            )
        )

        var activeStyle by mutableStateOf(ComplicationLayoutStyle.COMPACT_RING_BADGE)
        var boxW by mutableStateOf(76.dp)
        var boxH by mutableStateOf(76.dp)

        composeTestRule.setContent {
            MaterialTheme {
                SizedComplicationStyleGridCell(
                    tile = tile,
                    style = activeStyle,
                    cornerDp = 20f,
                    accentColor = Color(0xFF1F4E75),
                    inactiveTrackColor = Color(0xFFE5E7EB),
                    isInteractive = true,
                    largeTileStyle = null,
                    tileWidth = boxW,
                    tileHeight = boxH,
                    shapeWidth = boxW - 4.dp,
                    shapeHeight = boxH - 4.dp
                )
            }
        }
        composeTestRule.waitForIdle()

        val testCases = listOf(
            Triple(ComplicationLayoutStyle.COMPACT_RING_BADGE, 76.dp, 76.dp),
            Triple(ComplicationLayoutStyle.METRO_SPLIT, 176.dp, 76.dp),
            Triple(ComplicationLayoutStyle.VERTICAL_TOWER, 84.dp, 168.dp),
            Triple(ComplicationLayoutStyle.EDITORIAL_HERO, 176.dp, 168.dp),
            Triple(ComplicationLayoutStyle.HORIZON_DASH, 320.dp, 76.dp),
            Triple(ComplicationLayoutStyle.COMMAND_DECK, 280.dp, 168.dp),
            Triple(ComplicationLayoutStyle.SPLIT_CANVAS, 320.dp, 172.dp)
        )

        for ((style, w, h) in testCases) {
            composeTestRule.runOnUiThread {
                activeStyle = style
                boxW = w
                boxH = h
            }
            composeTestRule.waitForIdle()
            composeTestRule
                .onNodeWithTag("sized_complication_${style.id}_comp_cpu")
                .assertIsDisplayed()
        }
    }

    @Test
    fun visualizerComplicationShowsCalmIdleIconByDefaultAndAnimatesAllStylesWhenPlaying() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        PanelPreferences.init(context)

        // Size-aware bar count scales up with width and density
        val compactCount = computeVisualizerBarCount(72f, VisualizerDensityLevel.MINIMAL)
        val wideCount = computeVisualizerBarCount(280f, VisualizerDensityLevel.DENSE)
        assertTrue("Wide visualizer should have more bars than 1x1", wideCount > compactCount)

        // Harmonic amplitude stays within valid normalized bounds and varies over time
        val t0 = sampleVisualizerHarmonic(0, 8, 0.2f, 1.0f)
        val t1 = sampleVisualizerHarmonic(0, 8, 1.4f, 1.0f)
        assertTrue(t0 in 0.1f..1f)
        assertTrue(t1 in 0.1f..1f)
        assertNotEquals(t0, t1, 0.0001f)

        val visualizerTile = QsTileModel(
            id = VISUALIZER_COMPLICATION_TILE_ID,
            label = "Visualizer",
            subtitle = "Idle",
            state = TileState.INACTIVE,
            category = TileCategory.COMPLICATION,
            iconVector = Icons.Default.GraphicEq,
            isVisible = true
        )

        var playing by mutableStateOf(false)
        var visStyle by mutableStateOf(VisualizerComplicationStyle.VERTICAL_BARS)

        composeTestRule.setContent {
            MaterialTheme {
                VisualizerComplicationGridCell(
                    tile = visualizerTile,
                    config = ResolvedVisualizerConfig(
                        style = visStyle,
                        density = VisualizerDensityLevel.BALANCED,
                        energy = VisualizerEnergyLevel.DYNAMIC,
                        roundedCaps = true,
                        showTrackInfo = true
                    ),
                    cornerDp = 22f,
                    accentColor = Color(0xFF1F4E75),
                    inactiveTrackColor = Color(0xFFE5E7EB),
                    isInteractive = true,
                    largeTileStyle = null,
                    tileWidth = 180.dp,
                    tileHeight = 84.dp,
                    shapeWidth = 176.dp,
                    shapeHeight = 76.dp,
                    isPlayingOverride = playing,
                    trackTitleOverride = if (playing) "Midnight Echoes" else ""
                )
            }
        }
        composeTestRule.waitForIdle()

        // Default idle state displays calm centered visualizer icon
        composeTestRule
            .onNodeWithTag("visualizer_idle_state_comp_visualizer", useUnmergedTree = true)
            .assertIsDisplayed()
        composeTestRule
            .onNodeWithTag("visualizer_idle_icon_comp_visualizer", useUnmergedTree = true)
            .assertIsDisplayed()

        // Active playback state renders each distinct visualizer style without blocking test clock
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.runOnUiThread {
            playing = true
            androidx.compose.runtime.snapshots.Snapshot.sendApplyNotifications()
        }
        composeTestRule.mainClock.advanceTimeBy(320L)
        for (style in VisualizerComplicationStyle.entries) {
            composeTestRule.runOnUiThread {
                visStyle = style
                androidx.compose.runtime.snapshots.Snapshot.sendApplyNotifications()
            }
            composeTestRule.mainClock.advanceTimeBy(64L)
            composeTestRule
                .onNodeWithTag("visualizer_active_state_${style.id}_comp_visualizer", useUnmergedTree = true)
                .assertIsDisplayed()
            composeTestRule
                .onNodeWithTag("visualizer_canvas_${style.id}_comp_visualizer", useUnmergedTree = true)
                .assertIsDisplayed()
        }
    }

    @Test
    fun unifiedCustomizePopupShowsComplicationStyleCategoryForCustomSizesAndVisualizer() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        PanelPreferences.init(context)
        PanelPreferences.setGlobalTileStyle(context, null)

        val visualizerTile = QsTileModel(
            id = VISUALIZER_COMPLICATION_TILE_ID,
            label = "Visualizer",
            subtitle = "Idle",
            state = TileState.INACTIVE,
            category = TileCategory.COMPLICATION,
            iconVector = Icons.Default.GraphicEq,
            isVisible = true
        )

        var latestStyle: LargeTileCustomStyle? = null

        composeTestRule.setContent {
            MaterialTheme {
                var styleState by remember { mutableStateOf<LargeTileCustomStyle?>(null) }
                UnifiedTileCustomizePopup(
                    tile = visualizerTile,
                    colSpan = 2,
                    rowSpan = 1,
                    currentPerTileShapeId = null,
                    globalShapeId = "circle",
                    currentLargeStyle = styleState,
                    currentCornerStyle = null,
                    currentInsideStyle = null,
                    currentBrightnessSliderStyle = BrightnessTileSliderStyle.MATERIAL_3,
                    globalReplaceXmlWithRounded = false,
                    globalActiveCornerDp = 24f,
                    globalInactiveCornerDp = 24f,
                    onSelectShape = {},
                    onLargeStyleChange = {
                        styleState = it
                        latestStyle = it
                    },
                    onCornerStyleChange = {},
                    onInsideStyleChange = {},
                    onSelectBrightnessSliderStyle = {},
                    onDismiss = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        // Default preview for Visualizer starts in calm idle state
        composeTestRule
            .onNodeWithTag("visualizer_idle_icon_comp_visualizer", useUnmergedTree = true)
            .assertIsDisplayed()

        // Complication Style tab is displayed and selected first; tap category to open panel
        composeTestRule.onNodeWithTag("unified_tile_tab_complication_style").assertIsDisplayed()
        composeTestRule.onNodeWithTag("unified_tile_cat_complication_style")
            .assertIsDisplayed()
            .performClick()
        composeTestRule.waitForIdle()

        // Selecting a visualizer style updates LargeTileCustomStyle
        composeTestRule.onNodeWithTag("visualizer_style_option_radial_arc")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        composeTestRule.waitForIdle()
        assertEquals(VisualizerComplicationStyle.RADIAL_ARC.id, latestStyle?.visualizerStyleId)

        // Toggling preview playback switches preview from Idle to active animated visualizer
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.onNodeWithTag("visualizer_preview_playback_toggle_btn")
            .assertIsDisplayed()
            .performClick()
        composeTestRule.mainClock.advanceTimeBy(300L)
        composeTestRule
            .onNodeWithTag("visualizer_canvas_radial_arc_comp_visualizer", useUnmergedTree = true)
            .assertIsDisplayed()

        // Visualizer is excluded from 2x1 QQS Row eligibility
        assertFalse(isQqsRow2x1ComplicationStyleEligible(visualizerTile, 2, 1))
    }
}
