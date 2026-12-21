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
import com.example.model.ComplicationAccentFillStyle
import com.example.model.ComplicationIndicatorThickness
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
import com.example.service.AudioVisualizerFrame
import com.example.service.computeSpectrumBandsFromFft
import com.example.service.computeWaveformSamples
import com.example.service.sampleSpectrumBand
import com.example.service.sampleWaveformAmplitude
import com.example.service.smoothSpectrumBands
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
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
        assertNull(ComplicationLayoutStyle.fromId("wave_banner"))
        assertNull(ComplicationLayoutStyle.fromId("custom_layout"))
        val seenNonDefaultIds = mutableSetOf<String>()
        for (bucket in ComplicationSizeBucket.entries) {
            val styles = ComplicationLayoutStyle.stylesForBucket(bucket)
            assertEquals(ComplicationLayoutStyle.DEFAULT, styles.first())
            assertTrue("Bucket ${bucket.id} should have multiple dedicated styles", styles.size >= 4)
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
    fun visualizerComplicationUsesRealAudioSpectrumAndShowsCalmIdleWhenInactiveOrUnpermitted() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        PanelPreferences.init(context)

        // Size-aware bar count scales up with width and density
        val compactCount = computeVisualizerBarCount(72f, VisualizerDensityLevel.MINIMAL)
        val wideCount = computeVisualizerBarCount(280f, VisualizerDensityLevel.DENSE)
        assertTrue("Wide visualizer should have more bars than 1x1", wideCount > compactCount)

        // Silent FFT & waveform produce strictly zero output (no fake placeholder motion)
        val silentFft = ByteArray(128)
        val silentBands = computeSpectrumBandsFromFft(silentFft, 16)
        assertEquals(16, silentBands.size)
        assertTrue("Silent FFT must produce zero bands", silentBands.all { it == 0f })

        val silentPcm = ByteArray(128) { 128.toByte() }
        val silentWave = computeWaveformSamples(silentPcm, 24)
        assertEquals(24, silentWave.size)
        assertTrue("Silent PCM must produce zero waveform", silentWave.all { it == 0f })

        // Active FFT bass & mid energy produce distinct normalized spectrum bands
        val activeFft = ByteArray(128).apply {
            this[2] = 96.toByte()
            this[3] = 32.toByte()
            this[10] = 64.toByte()
            this[11] = (-48).toByte()
        }
        val activeBands = computeSpectrumBandsFromFft(activeFft, 16)
        assertTrue(activeBands.any { it > 0.25f })
        assertTrue(activeBands.all { it in 0f..1f })
        assertTrue(sampleSpectrumBand(activeBands, 0, 8, 1.0f) > 0f)

        val smoothedBack = smoothSpectrumBands(activeBands, List(16) { 0f })
        assertTrue(smoothedBack.maxOrNull()!! < activeBands.maxOrNull()!!)

        // Real PCM waveform buffer preserves positive/negative excursions
        val activePcm = ByteArray(64) { idx ->
            if (idx < 32) 220.toByte() else 36.toByte()
        }
        val waveSamples = computeWaveformSamples(activePcm, 16)
        assertTrue(waveSamples.first() > 0.4f)
        assertTrue(waveSamples.last() < -0.4f)
        assertTrue(sampleWaveformAmplitude(waveSamples, 0.1f, 1.0f) > 0.3f)

        val visualizerTile = QsTileModel(
            id = VISUALIZER_COMPLICATION_TILE_ID,
            label = "Visualizer",
            subtitle = "Idle",
            state = TileState.INACTIVE,
            category = TileCategory.COMPLICATION,
            iconVector = Icons.Default.GraphicEq,
            isVisible = true
        )

        val idleFrame = AudioVisualizerFrame(
            hasPermission = true,
            isPlaybackActive = false,
            isCapturing = false
        )
        val unpermittedPlayingFrame = AudioVisualizerFrame(
            hasPermission = false,
            isPlaybackActive = true,
            isCapturing = false
        )
        val liveSpectrumFrame = AudioVisualizerFrame(
            hasPermission = true,
            isPlaybackActive = true,
            isCapturing = true,
            bands = activeBands,
            waveform = waveSamples,
            peakEnergy = 0.72f
        )

        var frameState by mutableStateOf(idleFrame)
        var visStyle by mutableStateOf(VisualizerComplicationStyle.VERTICAL_BARS)
        var permRequests = 0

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
                    spectrumOverride = frameState,
                    trackTitleOverride = "Live Track",
                    onRequestAudioPermission = { permRequests++ }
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

        // Even when audio plays, missing RECORD_AUDIO permission stays calm (no fake animation) & tap requests permission
        composeTestRule.runOnUiThread { frameState = unpermittedPlayingFrame }
        composeTestRule.waitForIdle()
        composeTestRule
            .onNodeWithTag("visualizer_idle_state_comp_visualizer", useUnmergedTree = true)
            .assertIsDisplayed()
        composeTestRule
            .onNodeWithTag("visualizer_complication_card_comp_visualizer", useUnmergedTree = true)
            .performClick()
        assertEquals(1, permRequests)

        // When permission is granted and real spectrum data arrives, all 5 styles render dynamically
        composeTestRule.runOnUiThread { frameState = liveSpectrumFrame }
        composeTestRule.waitForIdle()
        for (style in VisualizerComplicationStyle.entries) {
            composeTestRule.runOnUiThread { visStyle = style }
            composeTestRule.waitForIdle()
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

        // Complication Style was moved into the Style tab; no standalone Comp Style tab exists
        composeTestRule.onNodeWithTag("unified_tile_tab_complication_style").assertDoesNotExist()
        composeTestRule.onNodeWithTag("unified_tile_tab_style").assertIsDisplayed()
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

        // Switching to the dynamic per-style button in Style tab opens Radial-specific controls
        composeTestRule.onNodeWithTag("unified_tile_cat_comp_style_specific")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("visualizer_style_specific_panel_radial_arc")
            .assertIsDisplayed()

        // Placeholder playback toggle must be removed; permission CTA is offered instead when unpermitted
        composeTestRule.onNodeWithTag("visualizer_preview_playback_toggle_btn").assertDoesNotExist()
        composeTestRule.onNodeWithTag("visualizer_enable_audio_btn").assertIsDisplayed()

        // Visualizer is excluded from 2x1 QQS Row eligibility
        assertFalse(isQqsRow2x1ComplicationStyleEligible(visualizerTile, 2, 1))
    }

    @Test
    fun perStyleCategoryButtonAdaptsToEachComplicationStyleAndOpensStyleControls() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        PanelPreferences.init(context)
        PanelPreferences.setGlobalTileStyle(context, null)

        val cpuTile = QsTileModel(
            id = "comp_cpu",
            label = "CPU",
            subtitle = "61%",
            state = TileState.ACTIVE,
            category = TileCategory.COMPLICATION,
            iconVector = Icons.Default.Memory,
            isVisible = true,
            complicationSpec = ComplicationTileModel(
                id = "comp_cpu",
                title = "CPU",
                subline = "61%",
                progress = 0.61f,
                icon = Icons.Default.Memory,
                isActive = true
            )
        )

        var latestStyle: LargeTileCustomStyle? = null

        composeTestRule.setContent {
            MaterialTheme {
                var styleState by remember { mutableStateOf<LargeTileCustomStyle?>(null) }
                UnifiedTileCustomizePopup(
                    tile = cpuTile,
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

        // Style tab hosts Comp Style + dynamic per-style button
        composeTestRule.onNodeWithTag("unified_tile_tab_complication_style").assertDoesNotExist()
        composeTestRule.onNodeWithTag("unified_tile_cat_complication_style")
            .assertIsDisplayed()
            .performClick()
        composeTestRule.waitForIdle()

        // Pick Metro Split style, then open the dynamic style-specific button
        composeTestRule.onNodeWithTag("comp_style_option_metro_split")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        composeTestRule.waitForIdle()
        assertEquals(
            ComplicationLayoutStyle.METRO_SPLIT.id,
            latestStyle?.complicationSizeStyles?.get(ComplicationSizeBucket.WIDE_2X1.id)
        )

        composeTestRule.onNodeWithTag("unified_tile_cat_comp_style_specific")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("comp_style_specific_panel_metro_split")
            .assertIsDisplayed()

        // Switch to Capsule Gauge style and verify the style-specific panel adapts to capsule_gauge
        composeTestRule.onNodeWithTag("unified_tile_cat_complication_style")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("comp_style_option_capsule_gauge")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("unified_tile_cat_comp_style_specific")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("comp_style_specific_panel_capsule_gauge")
            .assertIsDisplayed()
    }

    @Test
    fun complicationInsideButtonsToggleUnneededElementsOffAndPersist() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        PanelPreferences.init(context)
        PanelPreferences.setGlobalTileStyle(context, null)

        // 1. Persistence round-trip for inside element toggles & style options
        val persisted = LargeTileCustomStyle(
            complicationSizeStyles = mapOf(
                ComplicationSizeBucket.WIDE_2X1.id to ComplicationLayoutStyle.METRO_SPLIT.id
            ),
            compShowIcon = false,
            compShowTitle = false,
            compShowValue = true,
            compShowIndicator = false,
            compShowSecondaryMeta = false,
            compIndicatorThickness = ComplicationIndicatorThickness.BOLD.value,
            compFlipArrangement = true,
            compAccentFillStyle = ComplicationAccentFillStyle.VIVID.value,
            compInnerScale = 1.15f
        )
        PanelPreferences.setLargeTileCustomStyle(context, "comp_cpu", persisted)
        PanelPreferences.init(context)
        assertEquals(persisted, PanelPreferences.largeTileStyles.value["comp_cpu"])
        PanelPreferences.setLargeTileCustomStyle(context, "comp_cpu", null)

        val cpuTile = QsTileModel(
            id = "comp_cpu",
            label = "CPU",
            subtitle = "72%",
            state = TileState.ACTIVE,
            category = TileCategory.COMPLICATION,
            iconVector = Icons.Default.Memory,
            isVisible = true,
            complicationSpec = ComplicationTileModel(
                id = "comp_cpu",
                title = "CPU",
                subline = "72%",
                progress = 0.72f,
                icon = Icons.Default.Memory,
                isActive = true
            )
        )

        var latestStyle: LargeTileCustomStyle? = null

        composeTestRule.setContent {
            MaterialTheme {
                var styleState by remember {
                    mutableStateOf<LargeTileCustomStyle?>(
                        LargeTileCustomStyle(
                            complicationSizeStyles = mapOf(
                                ComplicationSizeBucket.WIDE_2X1.id to ComplicationLayoutStyle.METRO_SPLIT.id
                            )
                        )
                    )
                }
                UnifiedTileCustomizePopup(
                    tile = cpuTile,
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

        // Initially icon, title, value, and indicator are all visible in the live preview
        composeTestRule.onNodeWithTag("sized_comp_icon_comp_cpu", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("sized_comp_title_comp_cpu", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("sized_comp_value_comp_cpu", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("sized_comp_indicator_comp_cpu", useUnmergedTree = true).assertIsDisplayed()

        // Open Inside tab -> verify dedicated complication Inside buttons exist
        composeTestRule.onNodeWithTag("unified_tile_tab_inside")
            .assertIsDisplayed()
            .performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("unified_tile_cat_comp_inside_elements").assertIsDisplayed()
        composeTestRule.onNodeWithTag("unified_tile_cat_comp_inside_layout")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("unified_tile_cat_comp_inside_labels")
            .performScrollTo()
            .assertIsDisplayed()

        // Open Elements panel and toggle off Icon, Title, and Indicator
        composeTestRule.onNodeWithTag("unified_tile_cat_comp_inside_elements")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("comp_inside_elements_panel_comp_cpu").assertIsDisplayed()

        composeTestRule.onNodeWithTag("comp_inside_toggle_icon")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()
        assertEquals(false, latestStyle?.compShowIcon)
        composeTestRule.onNodeWithTag("sized_comp_icon_comp_cpu", useUnmergedTree = true).assertDoesNotExist()

        composeTestRule.onNodeWithTag("comp_inside_toggle_title")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()
        assertEquals(false, latestStyle?.compShowTitle)
        composeTestRule.onNodeWithTag("sized_comp_title_comp_cpu", useUnmergedTree = true).assertDoesNotExist()

        composeTestRule.onNodeWithTag("comp_inside_toggle_indicator")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()
        assertEquals(false, latestStyle?.compShowIndicator)
        composeTestRule.onNodeWithTag("sized_comp_indicator_comp_cpu", useUnmergedTree = true).assertDoesNotExist()

        // Value readout stays displayed
        composeTestRule.onNodeWithTag("sized_comp_value_comp_cpu", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun standardCustomSizedMediaAndSlidersShowInsideTabWhileDefaultTimerHidesIt() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        PanelPreferences.init(context)
        PanelPreferences.setGlobalTileStyle(context, null)

        data class CaseSpec(
            val tileId: String,
            val label: String,
            val colSpan: Int,
            val rowSpan: Int,
            val style: LargeTileCustomStyle? = null,
            val expectInsideTab: Boolean,
            val expectOutsideTextOnlyInInside: Boolean = false
        )

        val cases = listOf(
            CaseSpec("comp_brightness", "Brightness", 2, 1, null, expectInsideTab = true, expectOutsideTextOnlyInInside = true),
            CaseSpec("comp_brightness", "Brightness", 2, 2, null, expectInsideTab = true, expectOutsideTextOnlyInInside = true),
            CaseSpec("comp_volume", "Volume", 2, 1, null, expectInsideTab = true, expectOutsideTextOnlyInInside = true),
            CaseSpec("comp_volume", "Volume", 2, 2, null, expectInsideTab = true, expectOutsideTextOnlyInInside = true),
            CaseSpec("comp_timer", "Timer", 2, 1, null, expectInsideTab = false),
            CaseSpec("comp_timer", "Timer", 2, 2, null, expectInsideTab = false),
            CaseSpec("comp_media_progress", "Media", 4, 1, null, expectInsideTab = true, expectOutsideTextOnlyInInside = true),
            CaseSpec("comp_media_progress", "Media", 2, 2, null, expectInsideTab = true, expectOutsideTextOnlyInInside = true),
            CaseSpec("comp_media_progress", "Media", 4, 2, null, expectInsideTab = true, expectOutsideTextOnlyInInside = true),
            CaseSpec("comp_brightness", "Brightness", 1, 1, null, expectInsideTab = true),
            CaseSpec("comp_cpu", "CPU", 2, 1, null, expectInsideTab = true),
            CaseSpec(
                tileId = "comp_timer",
                label = "Timer",
                colSpan = 2,
                rowSpan = 1,
                style = LargeTileCustomStyle(
                    complicationSizeStyles = mapOf(
                        ComplicationSizeBucket.WIDE_2X1.id to ComplicationLayoutStyle.METRO_SPLIT.id
                    )
                ),
                expectInsideTab = true
            )
        )

        val currentCaseState = mutableStateOf(cases.first())

        composeTestRule.setContent {
            MaterialTheme {
                val activeCase = currentCaseState.value
                val tile = QsTileModel(
                    id = activeCase.tileId,
                    label = activeCase.label,
                    subtitle = "50%",
                    state = TileState.ACTIVE,
                    category = TileCategory.COMPLICATION,
                    iconVector = Icons.Default.Memory,
                    isVisible = true,
                    complicationSpec = ComplicationTileModel(
                        id = activeCase.tileId,
                        title = activeCase.label,
                        subline = "50%",
                        progress = 0.5f,
                        icon = Icons.Default.Memory,
                        isActive = true
                    )
                )
                UnifiedTileCustomizePopup(
                    tile = tile,
                    colSpan = activeCase.colSpan,
                    rowSpan = activeCase.rowSpan,
                    currentPerTileShapeId = null,
                    globalShapeId = "circle",
                    currentLargeStyle = activeCase.style,
                    currentCornerStyle = null,
                    currentInsideStyle = null,
                    currentBrightnessSliderStyle = BrightnessTileSliderStyle.MATERIAL_3,
                    globalReplaceXmlWithRounded = false,
                    globalActiveCornerDp = 24f,
                    globalInactiveCornerDp = 24f,
                    onSelectShape = {},
                    onLargeStyleChange = {},
                    onCornerStyleChange = {},
                    onInsideStyleChange = {},
                    onSelectBrightnessSliderStyle = {},
                    onDismiss = {}
                )
            }
        }

        cases.forEach { spec ->
            composeTestRule.runOnUiThread {
                currentCaseState.value = spec
            }
            composeTestRule.waitForIdle()
            if (spec.expectInsideTab) {
                composeTestRule.onNodeWithTag("unified_tile_tab_inside").assertIsDisplayed().performClick()
                composeTestRule.waitForIdle()
                if (spec.expectOutsideTextOnlyInInside) {
                    composeTestRule.onNodeWithTag("unified_tile_cat_comp_inside_labels").assertIsDisplayed()
                    composeTestRule.onNodeWithTag("unified_tile_cat_comp_inside_elements").assertDoesNotExist()
                    composeTestRule.onNodeWithTag("unified_tile_cat_comp_inside_layout").assertDoesNotExist()
                }
            } else {
                composeTestRule.onNodeWithTag("unified_tile_tab_inside").assertDoesNotExist()
            }
        }
    }
}
