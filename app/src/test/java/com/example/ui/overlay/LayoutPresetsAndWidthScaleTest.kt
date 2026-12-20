package com.example.ui.overlay

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.onAllNodesWithTag
import com.example.data.LayoutJsonBackupManager
import com.example.data.LayoutJsonTransferBridge
import com.example.data.PanelPreferences
import com.example.model.BrightnessTileSliderStyle
import com.example.model.ComplicationSublinePlacement
import com.example.model.ComplicationTileModel
import com.example.ui.theme.LocalIsDarkTheme
import com.example.model.LargeTileCustomStyle
import com.example.model.LargeTileStylePreset
import com.example.model.Media4x1Config
import com.example.model.QsGridLayout
import com.example.model.QsTileModel
import com.example.model.TileCategory
import com.example.model.TileCornerStyle
import com.example.model.TileGridPosition
import com.example.model.TileGridSpan
import com.example.model.TileInsideStyle
import com.example.model.TileState
import com.example.model.Volume2x2Variant
import com.example.ui.theme.QuickPanelTheme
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
@Config(sdk = [34], qualifiers = "w412dp-h915dp")
class LayoutPresetsAndWidthScaleTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("quickpanel_prefs", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
        PanelPreferences.init(context, forceRefresh = true)
        com.example.ui.shape.QsShapeManager.init(context)
    }

    private fun sampleTiles(): List<QsTileModel> = listOf(
        QsTileModel(
            id = "wifi",
            label = "Internet",
            subtitle = "Home Wi-Fi",
            state = TileState.ACTIVE,
            category = TileCategory.CONNECTIVITY
        ),
        QsTileModel(
            id = "bluetooth",
            label = "Bluetooth",
            subtitle = "Off",
            state = TileState.INACTIVE,
            category = TileCategory.CONNECTIVITY
        ),
        QsTileModel(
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
            )
        ),
        QsTileModel(
            id = "app_widget_42",
            label = "Clock Widget",
            subtitle = "Clock",
            state = TileState.INACTIVE,
            category = TileCategory.WIDGET
        )
    )

    @Test
    fun `widget subtitles are hidden by default and respect global toggle and per-widget override`() {
        assertTrue(PanelPreferences.hideWidgetSubtitles.value)

        val widgetTile = QsTileModel(
            id = "app_widget_15",
            label = "Weather",
            subtitle = "Weather App",
            state = TileState.INACTIVE,
            category = TileCategory.WIDGET
        )

        // Hidden by default both when Advanced Mode is OFF and ON
        assertFalse(
            isTileOutsideSubtitleVisible(
                tileId = widgetTile.id,
                advancedModeEnabled = false,
                globalDisableLabels = false,
                globalHideSubtitles = false,
                globalSubtitlesInside = false,
                perTileInsideStyles = emptyMap(),
                globalHideWidgetSubtitles = PanelPreferences.hideWidgetSubtitles.value
            )
        )
        assertFalse(
            isTileOutsideSubtitleShown(
                tile = widgetTile,
                colSpan = 2,
                rowSpan = 1,
                advancedModeEnabled = true,
                globalDisableLabels = false,
                globalHideSubtitles = false,
                globalSubtitlesInside = false,
                perTileInsideStyles = emptyMap(),
                globalHideWidgetSubtitles = PanelPreferences.hideWidgetSubtitles.value
            )
        )

        // Regular tile subtitles remain visible
        assertTrue(
            isTileOutsideSubtitleVisible(
                tileId = "wifi",
                advancedModeEnabled = false,
                globalDisableLabels = false,
                globalHideSubtitles = false,
                globalSubtitlesInside = false,
                perTileInsideStyles = emptyMap(),
                globalHideWidgetSubtitles = PanelPreferences.hideWidgetSubtitles.value
            )
        )

        // Per-widget override can re-enable widget subtitles while global toggle stays ON
        val overrideStyles = mapOf("app_widget_15" to TileInsideStyle(hideSubtitle = false))
        assertTrue(
            isTileOutsideSubtitleVisible(
                tileId = widgetTile.id,
                advancedModeEnabled = true,
                globalDisableLabels = false,
                globalHideSubtitles = false,
                globalSubtitlesInside = false,
                perTileInsideStyles = overrideStyles,
                globalHideWidgetSubtitles = true
            )
        )

        // Turning global hideWidgetSubtitles OFF shows widget subtitles again
        PanelPreferences.setHideWidgetSubtitles(context, false)
        assertFalse(PanelPreferences.hideWidgetSubtitles.value)
        assertTrue(
            isTileOutsideSubtitleShown(
                tile = widgetTile,
                colSpan = 2,
                rowSpan = 2,
                advancedModeEnabled = true,
                globalDisableLabels = false,
                globalHideSubtitles = false,
                globalSubtitlesInside = false,
                perTileInsideStyles = emptyMap(),
                globalHideWidgetSubtitles = PanelPreferences.hideWidgetSubtitles.value
            )
        )
    }

    @Test
    fun `widget width and complication width resolve per-tile override then global scale`() {
        val widgetTile = QsTileModel(
            id = "app_widget_99",
            label = "Widget",
            subtitle = "Widget",
            state = TileState.INACTIVE,
            category = TileCategory.WIDGET
        )
        val compTile = QsTileModel(
            id = "comp_battery",
            label = "Battery",
            subtitle = "88%",
            state = TileState.ACTIVE,
            category = TileCategory.COMPLICATION
        )
        val normalTile = QsTileModel(
            id = "wifi",
            label = "Internet",
            subtitle = "Home Wi-Fi",
            state = TileState.ACTIVE,
            category = TileCategory.CONNECTIVITY
        )

        PanelPreferences.setAppWidgetWidthScale(context, 0.70f)
        PanelPreferences.setComplicationWidthScale(context, 0.80f)
        assertEquals(0.70f, PanelPreferences.appWidgetWidthScale.value, 0.001f)
        assertEquals(0.80f, PanelPreferences.complicationWidthScale.value, 0.001f)

        // Global fallback applies per tile category
        assertEquals(0.70f, resolveEffectiveTileWidthScale(widgetTile, null, 0.70f, 0.80f), 0.001f)
        assertEquals(0.80f, resolveEffectiveTileWidthScale(compTile, null, 0.70f, 0.80f), 0.001f)
        assertEquals(1.0f, resolveEffectiveTileWidthScale(normalTile, null, 0.70f, 0.80f), 0.001f)

        // Per-tile override takes precedence over global
        val widgetCustom = LargeTileCustomStyle(widthScale = 0.55f)
        val compCustom = LargeTileCustomStyle(widthScale = 0.95f)
        assertEquals(0.55f, resolveEffectiveTileWidthScale(widgetTile, widgetCustom, 0.70f, 0.80f), 0.001f)
        assertEquals(0.95f, resolveEffectiveTileWidthScale(compTile, compCustom, 0.70f, 0.80f), 0.001f)

        // Geometry helper scales shape width proportionally with 32.dp floor and up to 200% for wide complications
        assertEquals(100.dp, applyWidthScaleToShapeWidth(200.dp, 0.50f))
        assertEquals(32.dp, applyWidthScaleToShapeWidth(40.dp, 0.50f))
        assertEquals(200.dp, applyWidthScaleToShapeWidth(200.dp, 1.0f))
        assertEquals(300.dp, applyWidthScaleToShapeWidth(200.dp, 1.50f))
        assertEquals(400.dp, applyWidthScaleToShapeWidth(200.dp, PanelPreferences.MAX_COMPLICATION_WIDTH_SCALE))

        // Global and per-tile complication width support values wider than 100% (up to 200%)
        PanelPreferences.setComplicationWidthScale(context, 1.65f)
        assertEquals(1.65f, PanelPreferences.complicationWidthScale.value, 0.001f)
        PanelPreferences.setComplicationWidthScale(context, 3.0f)
        assertEquals(PanelPreferences.MAX_COMPLICATION_WIDTH_SCALE, PanelPreferences.complicationWidthScale.value, 0.001f)
        val wideCompCustom = LargeTileCustomStyle(widthScale = 1.75f)
        assertEquals(1.75f, resolveEffectiveTileWidthScale(compTile, wideCompCustom, 0.70f, 1.0f), 0.001f)

        // Persistence round-trip of LargeTileCustomStyle.widthScale (including wide complication override)
        PanelPreferences.setLargeTileCustomStyle(context, "app_widget_99", widgetCustom)
        PanelPreferences.setLargeTileCustomStyle(context, "comp_battery", wideCompCustom)
        PanelPreferences.init(context, forceRefresh = true)
        assertEquals(0.55f, PanelPreferences.largeTileStyles.value["app_widget_99"]?.widthScale ?: 0f, 0.001f)
        assertEquals(1.75f, PanelPreferences.largeTileStyles.value["comp_battery"]?.widthScale ?: 0f, 0.001f)
    }

    @Test
    fun `saving and applying layout preset restores all six requested buckets`() {
        val allTiles = sampleTiles()

        // 0. Global settings
        PanelPreferences.setExperimentalAdvancedEditMode(context, true)
        PanelPreferences.setGridLayout(context, QsGridLayout.GRID_4X4)
        PanelPreferences.setAdvancedTileSpacingDp(context, 14f)
        PanelPreferences.setGlobalTileActiveCornerDp(context, 18f)

        // 1. Tile positions and sizes (non-widget tiles)
        val savedSpans = mapOf(
            "wifi" to TileGridSpan(2, 1),
            "comp_battery" to TileGridSpan(2, 1),
            "app_widget_42" to TileGridSpan(4, 2)
        )
        val savedPositions = mapOf(
            "wifi" to TileGridPosition(pageIndex = 0, col = 0, row = 0),
            "comp_battery" to TileGridPosition(pageIndex = 0, col = 2, row = 0),
            "bluetooth" to TileGridPosition(pageIndex = 1, col = 0, row = 0),
            "app_widget_42" to TileGridPosition(pageIndex = 0, col = 0, row = 1)
        )
        PanelPreferences.setTileCellSpansBatch(context, savedSpans)
        PanelPreferences.setAdvancedTilePositions(context, savedPositions)

        // 2. Tile styling settings (standard tiles)
        PanelPreferences.setTileCustomActiveShapeId(context, "wifi", "squircle")
        PanelPreferences.setTileCustomInactiveShapeId(context, "wifi", "pill")
        PanelPreferences.setTileCornerStyle(context, "bluetooth", TileCornerStyle(activeCornerDp = 12f, inactiveCornerDp = 8f))
        PanelPreferences.setLargeTileCustomStyle(
            context,
            "wifi",
            LargeTileCustomStyle(preset = LargeTileStylePreset.GLASS, topRimOverride = true)
        )
        PanelPreferences.setTileInsideStyle(context, "wifi", TileInsideStyle(labelsInside = true))

        // 3. Complication styling settings (global + per-complication)
        PanelPreferences.setComplicationTileShapeId(context, "diamond")
        PanelPreferences.setInactiveComplicationTileShapeId(context, "squircle")
        PanelPreferences.setComplicationArcThicknessDp(context, 6.5f)
        PanelPreferences.setComplicationOutlineEnabled(context, true)
        PanelPreferences.setComplicationSublinePlacement(context, ComplicationSublinePlacement.BELOW_RING)
        PanelPreferences.setBrightnessTileSliderStyle(context, BrightnessTileSliderStyle.PILL)
        PanelPreferences.setVolumeTileSliderStyle(context, BrightnessTileSliderStyle.SPLIT_CAPSULE)
        PanelPreferences.setVolume2x2Variant(context, Volume2x2Variant.SOUND_MODES)
        PanelPreferences.setMedia4x1Config(
            context,
            Media4x1Config(hideArtwork = true, showPrevButton = true, showPlayPauseButton = true, showNextButton = false)
        )
        PanelPreferences.setBatteryComplicationCornerDp(context, 14f)
        PanelPreferences.setComplicationWidthScale(context, 0.75f)
        PanelPreferences.setLargeTileCustomStyle(context, "comp_battery", LargeTileCustomStyle(widthScale = 0.65f))

        // 4 & 5. Widget positions + widget sizes
        PanelPreferences.setAppWidgetRemoveBackground(context, true)
        PanelPreferences.setAppWidgetContentPaddingDp(context, -4f)
        PanelPreferences.setAppWidgetWidthScale(context, 0.85f)
        PanelPreferences.setHideWidgetSubtitles(context, false)
        PanelPreferences.setLargeTileCustomStyle(
            context,
            "app_widget_42",
            LargeTileCustomStyle(removeBackground = true, widthScale = 0.80f)
        )

        // Save Preset
        val saved = PanelPreferences.saveCustomLayoutPreset(
            context = context,
            name = "My Custom Setup",
            activeTiles = allTiles,
            tileSpansOverride = savedSpans,
            tilePositionsOverride = savedPositions
        )
        assertEquals("My Custom Setup", saved.name)
        assertEquals(TileGridSpan(2, 1), saved.tileSpans["wifi"])
        assertEquals(TileGridPosition(0, 0, 1), saved.widgetPositions.positions["app_widget_42"])
        assertEquals(3, saved.widgetPositions.activeOrderIndices["app_widget_42"])
        assertEquals(TileGridSpan(4, 2), saved.widgetSizes.spans["app_widget_42"])
        assertEquals(0.75f, saved.complicationStyling.widthScale, 0.001f)
        assertEquals(0.85f, saved.widgetSizes.widthScale, 0.001f)
        assertFalse(saved.widgetSizes.hideSubtitles)

        // Mutate everything away to completely different defaults/values
        PanelPreferences.setGridLayout(context, QsGridLayout.GRID_3X3)
        PanelPreferences.setAdvancedTileSpacingDp(context, 6f)
        PanelPreferences.setGlobalTileActiveCornerDp(context, 28f)
        PanelPreferences.resetAllTileCustomShapes(context)
        PanelPreferences.resetAllTileCornerStyles(context)
        PanelPreferences.resetAllLargeTileStyles(context)
        PanelPreferences.resetAllTileInsideStyles(context)
        PanelPreferences.setComplicationTileShapeId(context, "circle")
        PanelPreferences.setComplicationWidthScale(context, 1.0f)
        PanelPreferences.setBrightnessTileSliderStyle(context, BrightnessTileSliderStyle.MATERIAL_3)
        PanelPreferences.setAppWidgetRemoveBackground(context, false)
        PanelPreferences.setAppWidgetContentPaddingDp(context, 0f)
        PanelPreferences.setAppWidgetWidthScale(context, 1.0f)
        PanelPreferences.setHideWidgetSubtitles(context, true)
        PanelPreferences.setAdvancedTilePositions(context, emptyMap())
        PanelPreferences.setTileCellSpansBatch(context, emptyMap())

        // Reload presets from disk to verify JSON persistence across restarts
        PanelPreferences.init(context, forceRefresh = true)
        val reloaded = PanelPreferences.savedLayoutPresets.value.firstOrNull { it.id == saved.id }
        assertNotNull(reloaded)

        // Apply saved preset with reversed/different current tiles
        val reversedTiles = listOf(allTiles[1], allTiles[0])
        val result = PanelPreferences.applyCustomLayoutPreset(
            context = context,
            preset = reloaded!!,
            currentActiveTiles = reversedTiles,
            currentInactiveTiles = listOf(allTiles[2], allTiles[3])
        )

        // Verify bucket 0: Global settings
        assertEquals(QsGridLayout.GRID_4X4, PanelPreferences.gridLayout.value)
        assertEquals(14f, PanelPreferences.advancedTileSpacingDp.value, 0.01f)
        assertEquals(18f, PanelPreferences.globalTileActiveCornerDp.value, 0.01f)

        // Verify bucket 1: Tile positions & sizes + active order
        assertEquals(TileGridSpan(2, 1), PanelPreferences.tileCellSpans.value["wifi"])
        assertEquals(TileGridPosition(1, 0, 0), PanelPreferences.advancedTilePositions.value["bluetooth"])
        assertEquals(listOf("wifi", "bluetooth", "comp_battery", "app_widget_42"), result.activeTiles.map { it.id })

        // Verify bucket 2: Tile styling settings
        assertEquals("squircle", PanelPreferences.tileCustomShapes.value["wifi"])
        assertEquals("pill", PanelPreferences.tileCustomInactiveShapes.value["wifi"])
        assertEquals(12f, PanelPreferences.tileCornerStyles.value["bluetooth"]?.activeCornerDp ?: 0f, 0.01f)
        assertEquals(LargeTileStylePreset.GLASS, PanelPreferences.largeTileStyles.value["wifi"]?.preset)
        assertEquals(true, PanelPreferences.tileInsideStyles.value["wifi"]?.labelsInside)

        // Verify bucket 3: Complication styling settings
        assertEquals("diamond", PanelPreferences.complicationTileShapeId.value)
        assertEquals("squircle", PanelPreferences.inactiveComplicationTileShapeId.value)
        assertEquals(6.5f, PanelPreferences.complicationArcThicknessDp.value, 0.01f)
        assertTrue(PanelPreferences.complicationOutlineEnabled.value)
        assertEquals(ComplicationSublinePlacement.BELOW_RING, PanelPreferences.complicationSublinePlacement.value)
        assertEquals(BrightnessTileSliderStyle.PILL, PanelPreferences.brightnessTileSliderStyle.value)
        assertEquals(BrightnessTileSliderStyle.SPLIT_CAPSULE, PanelPreferences.volumeTileSliderStyle.value)
        assertEquals(Volume2x2Variant.SOUND_MODES, PanelPreferences.volume2x2Variant.value)
        assertTrue(PanelPreferences.media4x1Config.value.hideArtwork)
        assertEquals(14f, PanelPreferences.batteryComplicationCornerDp.value, 0.01f)
        assertEquals(0.75f, PanelPreferences.complicationWidthScale.value, 0.001f)
        assertEquals(0.65f, PanelPreferences.largeTileStyles.value["comp_battery"]?.widthScale ?: 0f, 0.001f)

        // Verify bucket 4 & 5: Widget positions & widget sizes
        assertEquals(TileGridPosition(0, 0, 1), PanelPreferences.advancedTilePositions.value["app_widget_42"])
        assertEquals(TileGridSpan(4, 2), PanelPreferences.tileCellSpans.value["app_widget_42"])
        assertTrue(PanelPreferences.appWidgetRemoveBackground.value)
        assertEquals(-4f, PanelPreferences.appWidgetContentPaddingDp.value, 0.01f)
        assertEquals(0.85f, PanelPreferences.appWidgetWidthScale.value, 0.001f)
        assertFalse(PanelPreferences.hideWidgetSubtitles.value)
        assertEquals(0.80f, PanelPreferences.largeTileStyles.value["app_widget_42"]?.widthScale ?: 0f, 0.001f)

        // Rename, overwrite, and delete preset operations
        PanelPreferences.renameCustomLayoutPreset(context, saved.id, "Renamed Preset")
        assertEquals("Renamed Preset", PanelPreferences.savedLayoutPresets.value.first().name)

        PanelPreferences.setComplicationWidthScale(context, 0.60f)
        PanelPreferences.overwriteCustomLayoutPreset(context, saved.id)
        assertEquals(0.60f, PanelPreferences.savedLayoutPresets.value.first().complicationStyling.widthScale, 0.001f)

        PanelPreferences.deleteCustomLayoutPreset(context, saved.id)
        assertNull(PanelPreferences.savedLayoutPresets.value.firstOrNull { it.id == saved.id })
    }

    @Test
    fun `layout presets dialog saves applies renames and deletes preset via compose ui`() {
        val tiles = sampleTiles()
        var appliedResultCount = 0

        composeTestRule.setContent {
            QuickPanelTheme(darkTheme = false) {
                LayoutPresetsDialog(
                    currentActiveTiles = tiles,
                    currentInactiveTiles = emptyList(),
                    currentTileSpans = mapOf("app_widget_42" to TileGridSpan(2, 2)),
                    currentTilePositions = mapOf("app_widget_42" to TileGridPosition(0, 0, 0)),
                    onPresetApplied = { appliedResultCount++ },
                    onDismiss = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("layout_presets_empty_state").assertIsDisplayed()
        // Import button stays in place in the JSON card; standalone top export button is removed
        composeTestRule.onNodeWithTag("layout_presets_import_json_btn").assertIsDisplayed()
        assertTrue(
            composeTestRule.onAllNodesWithTag("layout_presets_export_json_btn")
                .fetchSemanticsNodes().isEmpty()
        )

        composeTestRule.onNodeWithTag("layout_presets_name_input")
            .performTextInput("Daily Desk")
        composeTestRule.onNodeWithTag("layout_presets_save_btn")
            .performClick()
        composeTestRule.waitForIdle()

        val createdPreset = PanelPreferences.savedLayoutPresets.value.firstOrNull()
        assertNotNull(createdPreset)
        assertEquals("Daily Desk", createdPreset!!.name)
        composeTestRule.onNodeWithTag("layout_preset_card_${createdPreset.id}").assertIsDisplayed()
        composeTestRule.onNodeWithTag("layout_preset_export_btn_${createdPreset.id}")
            .performScrollTo()
            .assertIsDisplayed()

        // Apply
        composeTestRule.onNodeWithTag("layout_preset_apply_btn_${createdPreset.id}")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()
        assertEquals(1, appliedResultCount)

        // Rename
        composeTestRule.onNodeWithTag("layout_preset_rename_btn_${createdPreset.id}").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("layout_preset_rename_input_${createdPreset.id}")
            .performTextReplacement("Night Mode Setup")
        composeTestRule.onNodeWithTag("layout_preset_rename_confirm_btn_${createdPreset.id}")
            .performClick()
        composeTestRule.waitForIdle()
        assertEquals("Night Mode Setup", PanelPreferences.savedLayoutPresets.value.first().name)

        // Delete
        composeTestRule.onNodeWithTag("layout_preset_delete_btn_${createdPreset.id}").performClick()
        composeTestRule.waitForIdle()
        assertTrue(PanelPreferences.savedLayoutPresets.value.isEmpty())
    }

    @Test
    fun `exportSavedPresetJson serializes the chosen saved preset and reopen bridge restores layout presets`() {
        val tiles = sampleTiles()
        PanelPreferences.setGridLayout(context, QsGridLayout.GRID_4X4)
        PanelPreferences.setComplicationWidthScale(context, 0.72f)
        val savedPreset = PanelPreferences.saveCustomLayoutPreset(
            context = context,
            name = "Morning Focus!",
            activeTiles = tiles,
            tileSpansOverride = mapOf("wifi" to TileGridSpan(2, 1)),
            tilePositionsOverride = mapOf("wifi" to TileGridPosition(0, 0, 0))
        )

        // Mutate live state away from savedPreset to verify export uses the saved preset, not live state
        PanelPreferences.setGridLayout(context, QsGridLayout.GRID_3X3)
        PanelPreferences.setComplicationWidthScale(context, 1.0f)

        val exportedJson = LayoutJsonBackupManager.exportSavedPresetJson(
            context = context,
            preset = savedPreset,
            nowMs = 1_766_188_800_000L
        )
        val parsed = LayoutJsonBackupManager.parseAndValidateLayoutJson(exportedJson).getOrThrow()
        assertEquals("Morning Focus!", parsed.layoutName)
        assertEquals(TileGridSpan(2, 1), parsed.preset.tileSpans["wifi"])
        assertEquals(0.72f, parsed.preset.complicationStyling.widthScale, 0.001f)

        val suggestedFile = LayoutJsonBackupManager.defaultExportFileNameForPreset(
            presetName = "Morning Focus!",
            nowMs = 1_766_188_800_000L
        )
        assertTrue(suggestedFile.startsWith("quicksettings_morning_focus_"))
        assertTrue(suggestedFile.endsWith(".json"))

        // Verify bridge reopen flags consume cleanly once for Edit Mode + Layout Presets dialog
        LayoutJsonTransferBridge.clearReopenLayoutPresets()
        assertFalse(LayoutJsonTransferBridge.consumeReopenEditModeForLayoutPresets())
        assertFalse(LayoutJsonTransferBridge.consumeReopenLayoutPresetsDialog())

        LayoutJsonTransferBridge.requestReopenLayoutPresets()
        assertTrue(LayoutJsonTransferBridge.consumeReopenEditModeForLayoutPresets())
        assertFalse(LayoutJsonTransferBridge.consumeReopenEditModeForLayoutPresets())
        assertTrue(LayoutJsonTransferBridge.consumeReopenLayoutPresetsDialog())
        assertFalse(LayoutJsonTransferBridge.consumeReopenLayoutPresetsDialog())
    }

    @Test
    fun `edit studio plus menu opens layout presets dialog`() {
        PanelPreferences.setExperimentalAdvancedEditMode(context, true)
        val tiles = sampleTiles()

        composeTestRule.setContent {
            QuickPanelTheme(darkTheme = false) {
                CompositionLocalProvider(LocalIsDarkTheme provides false) {
                    val scrollState = rememberScrollState()
                    EditModeTileStudio(
                        activeTiles = tiles,
                        inactiveTiles = emptyList(),
                        gridLayout = QsGridLayout.GRID_4X3,
                        editScrollState = scrollState,
                        onTilesUpdated = { _, _ -> },
                        onDone = {}
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("edit_studio_plus_menu_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("edit_studio_menu_layout_presets_button").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("layout_presets_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithText("Save Current Layout").assertIsDisplayed()
    }

    @Test
    fun `global style popup and tile customizer display widget subtitle and width sliders`() {
        PanelPreferences.setExperimentalAdvancedEditMode(context, true)

        // 1. Verify GlobalTileInsideStylePopup Style tab has Hide Widget Subtitles, Widget Width & Complication Width
        composeTestRule.setContent {
            QuickPanelTheme(darkTheme = false) {
                GlobalTileInsideStylePopup(onDismiss = {})
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("global_tile_tab_style").performClick()
        composeTestRule.waitForIdle()

        // Tap Widgets category icon in the fixed bottom bar to reveal its expandable options panel
        composeTestRule.onNodeWithTag("global_style_cat_widgets")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("global_style_app_widget_hide_subtitles_toggle")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("global_style_app_widget_width_slider")
            .performScrollTo()
            .assertIsDisplayed()

        // Tap Complications category icon in the fixed bottom bar (automatically switches active panel)
        composeTestRule.onNodeWithTag("global_style_cat_complications")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("global_style_complication_width_slider")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun `unified tile customize popup exposes width sliders for widgets and complications`() {
        val compTile = QsTileModel(
            id = "comp_battery",
            label = "Battery",
            subtitle = "88%",
            state = TileState.ACTIVE,
            category = TileCategory.COMPLICATION,
            complicationSpec = ComplicationTileModel(
                id = "comp_battery",
                title = "Battery",
                subline = "88%",
                progress = 0.88f
            )
        )

        composeTestRule.setContent {
            QuickPanelTheme(darkTheme = false) {
                UnifiedTileCustomizePopup(
                    tile = compTile,
                    colSpan = 1,
                    rowSpan = 1,
                    currentPerTileShapeId = null,
                    globalShapeId = "circle",
                    currentLargeStyle = null,
                    currentCornerStyle = null,
                    currentInsideStyle = null,
                    currentBrightnessSliderStyle = BrightnessTileSliderStyle.MATERIAL_3,
                    globalReplaceXmlWithRounded = false,
                    globalActiveCornerDp = 22f,
                    globalInactiveCornerDp = 22f,
                    hasCustomRowHeight = false,
                    onSelectShape = {},
                    onLargeStyleChange = {},
                    onCornerStyleChange = {},
                    onInsideStyleChange = {},
                    onSelectBrightnessSliderStyle = {},
                    onDismiss = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        // 1x1 complication exposes STYLE tab with Complication Width category button in the fixed bottom bar
        composeTestRule.onNodeWithTag("unified_tile_tab_style").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("unified_tile_cat_complication_width")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("complication_width_slider")
            .performScrollTo()
            .assertIsDisplayed()
    }
}
