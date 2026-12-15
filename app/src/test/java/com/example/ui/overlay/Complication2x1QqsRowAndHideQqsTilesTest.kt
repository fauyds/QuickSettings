package com.example.ui.overlay

import android.content.Context
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.data.PanelPreferences
import com.example.model.BrightnessTileSliderStyle
import com.example.model.ComplicationTileModel
import com.example.model.LargeTileCustomStyle
import com.example.model.LargeTileStylePreset
import com.example.model.QsTileModel
import com.example.model.TileCategory
import com.example.model.TileState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h840dp-xxhdpi")
class Complication2x1QqsRowAndHideQqsTilesTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun splitCapsuleCornerRadiusStartsAtZeroAndScalesLinearly() {
        assertEquals(
            0f,
            resolveBrightnessSliderEffectiveCornerDp(BrightnessTileSliderStyle.SPLIT_CAPSULE, 0f),
            0.001f
        )
        assertEquals(
            4f,
            resolveBrightnessSliderEffectiveCornerDp(BrightnessTileSliderStyle.SPLIT_CAPSULE, 4f),
            0.001f
        )
        assertEquals(
            12f,
            resolveBrightnessSliderEffectiveCornerDp(BrightnessTileSliderStyle.SPLIT_CAPSULE, 12f),
            0.001f
        )
        assertEquals(
            28f,
            resolveBrightnessSliderEffectiveCornerDp(BrightnessTileSliderStyle.SPLIT_CAPSULE, 28f),
            0.001f
        )
        assertEquals(0f, resolveSplitCapsuleInnerCornerDp(0f, hasOutsideLabel = false), 0.001f)
        assertEquals(0f, resolveSplitCapsuleInnerCornerDp(0f, hasOutsideLabel = true), 0.001f)
        assertEquals(2f, resolveSplitCapsuleInnerCornerDp(2f, hasOutsideLabel = false), 0.001f)
        assertEquals(4f, resolveSplitCapsuleInnerCornerDp(16f, hasOutsideLabel = false), 0.001f)
        assertEquals(4.5f, resolveSplitCapsuleInnerCornerDp(16f, hasOutsideLabel = true), 0.001f)
        assertTrue(
            resolveSplitCapsuleInnerCornerDp(4f, hasOutsideLabel = false) >
                resolveSplitCapsuleInnerCornerDp(1.5f, hasOutsideLabel = false)
        )
    }

    @Test
    fun hideQqsTilesPreferencePersistsAcrossReinit() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        PanelPreferences.init(context)

        PanelPreferences.setHideQqsTiles(context, false)
        assertFalse(PanelPreferences.hideQqsTiles.value)

        PanelPreferences.setHideQqsTiles(context, true)
        assertTrue(PanelPreferences.hideQqsTiles.value)

        PanelPreferences.init(context)
        assertTrue(PanelPreferences.hideQqsTiles.value)

        PanelPreferences.setHideQqsTiles(context, false)
        assertFalse(PanelPreferences.hideQqsTiles.value)
    }

    @Test
    fun allComplicationsAreEligibleFor2x1QqsRowStyleAndPersistSeparatelyForQsAndQqs() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        PanelPreferences.init(context)

        val allComplicationIds = listOf(
            "comp_battery",
            "comp_storage",
            "comp_brightness",
            "comp_volume",
            "comp_bt_battery",
            "comp_cpu",
            "comp_ram",
            "comp_net_speed",
            "comp_timer",
            "comp_stopwatch",
            "comp_media_progress",
            "comp_countdown",
            "comp_signal",
            "comp_download",
            "comp_lux"
        )

        for (id in allComplicationIds) {
            val tile = QsTileModel(
                id = id,
                label = id,
                subtitle = "50%",
                state = TileState.ACTIVE,
                category = TileCategory.COMPLICATION,
                isVisible = true
            )
            assertTrue("Expected $id to be eligible at 2x1", isQqsRow2x1ComplicationStyleEligible(tile, 2, 1))
            assertFalse("Expected $id NOT to be eligible at 1x1", isQqsRow2x1ComplicationStyleEligible(tile, 1, 1))
            assertFalse("Expected $id NOT to be eligible at 2x2", isQqsRow2x1ComplicationStyleEligible(tile, 2, 2))
            assertFalse("Expected $id NOT to be eligible at 1x2", isQqsRow2x1ComplicationStyleEligible(tile, 1, 2))
        }

        val regularWifi = QsTileModel(
            id = "wifi",
            label = "Wi-Fi",
            subtitle = "Connected",
            state = TileState.ACTIVE,
            category = TileCategory.CONNECTIVITY,
            isVisible = true
        )
        assertFalse(isQqsRow2x1ComplicationStyleEligible(regularWifi, 2, 1))

        val qsStyle = LargeTileCustomStyle(
            preset = LargeTileStylePreset.TONAL,
            useQqsRow2x1Style = true,
            qqsRow2x1HorizontalLine = true,
            qqsRow2x1PerimeterProgress = false
        )
        val qqsStyle = LargeTileCustomStyle(
            useQqsRow2x1Style = true,
            qqsRow2x1HorizontalLine = false,
            qqsRow2x1PerimeterProgress = true
        )
        val globalStyle = LargeTileCustomStyle(
            useQqsRow2x1Style = true,
            qqsRow2x1HorizontalLine = true,
            qqsRow2x1PerimeterProgress = true
        )

        PanelPreferences.setLargeTileCustomStyle(context, "comp_cpu", qsStyle)
        PanelPreferences.setQqsLargeTileCustomStyle(context, "comp_cpu", qqsStyle)
        PanelPreferences.setGlobalTileStyle(context, globalStyle)

        PanelPreferences.init(context)

        val restoredQs = PanelPreferences.largeTileStyles.value["comp_cpu"]
        val restoredQqs = PanelPreferences.qqsLargeTileStyles.value["comp_cpu"]
        val restoredGlobal = PanelPreferences.globalTileStyle.value

        assertEquals(qsStyle, restoredQs)
        assertEquals(qqsStyle, restoredQqs)
        assertEquals(globalStyle, restoredGlobal)

        // Verify inheritance when per-tile only overrides custom accent
        val cpuTile = QsTileModel(
            id = "comp_cpu",
            label = "CPU",
            subtitle = "42%",
            state = TileState.ACTIVE,
            category = TileCategory.COMPLICATION,
            isVisible = true
        )
        val inherited = resolveQqsRow2x1ComplicationConfig(
            tile = cpuTile,
            colSpan = 2,
            rowSpan = 1,
            perTileLargeStyle = LargeTileCustomStyle(customAccentArgb = 0xFF336699.toInt()),
            globalLargeStyle = restoredGlobal
        )
        assertTrue(inherited.enabled)
        assertTrue(inherited.useHorizontalLine)
        assertTrue(inherited.usePerimeterProgress)

        // Cleanup
        PanelPreferences.setLargeTileCustomStyle(context, "comp_cpu", null)
        PanelPreferences.setQqsLargeTileCustomStyle(context, "comp_cpu", null)
        PanelPreferences.setGlobalTileStyle(context, null)
    }

    @Test
    fun qqsRow2x1ComplicationCellRendersHorizontalLineAndPerimeterModes() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        PanelPreferences.init(context)

        val storageTile = QsTileModel(
            id = "comp_storage",
            label = "Storage",
            subtitle = "64%",
            state = TileState.ACTIVE,
            category = TileCategory.COMPLICATION,
            isVisible = true,
            complicationSpec = ComplicationTileModel(
                id = "comp_storage",
                title = "Storage",
                subline = "64%",
                progress = 0.64f,
                isActive = true
            )
        )

        var perimeterMode by mutableStateOf(false)

        composeTestRule.setContent {
            MaterialTheme {
                QqsRow2x1ComplicationGridCell(
                    tile = storageTile,
                    config = ResolvedQqsRow2x1ComplicationConfig(
                        enabled = true,
                        useHorizontalLine = !perimeterMode,
                        usePerimeterProgress = perimeterMode
                    ),
                    cornerDp = 22f,
                    accentColor = Color(0xFF1F4E75),
                    inactiveTrackColor = Color(0xFFE5E7EB),
                    isInteractive = true,
                    largeTileStyle = null,
                    tileWidth = 180.dp,
                    tileHeight = 76.dp,
                    shapeWidth = 176.dp,
                    shapeHeight = 64.dp
                )
            }
        }
        composeTestRule.waitForIdle()

        // 1. Horizontal Progress Line mode
        composeTestRule
            .onNodeWithTag("complication_2x1_qqs_row_comp_storage")
            .assertIsDisplayed()
            .assert(
                SemanticsMatcher.expectValue(
                    SemanticsProperties.StateDescription,
                    "qqs_row_horizontal_line"
                )
            )
        composeTestRule
            .onNodeWithTag("complication_2x1_qqs_row_horizontal_line_comp_storage", useUnmergedTree = true)
            .assertIsDisplayed()

        // 2. Progress Bar Around 2x1 Tiles mode
        composeTestRule.runOnUiThread { perimeterMode = true }
        composeTestRule.waitForIdle()
        composeTestRule
            .onNodeWithTag("complication_2x1_qqs_row_comp_storage")
            .assertIsDisplayed()
            .assert(
                SemanticsMatcher.expectValue(
                    SemanticsProperties.StateDescription,
                    "qqs_row_perimeter"
                )
            )
    }

    @Test
    fun unifiedCustomizePopupEnablesQqsRowStyleAndSubSettingsFor2x1Complication() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        PanelPreferences.init(context)
        PanelPreferences.setGlobalTileStyle(context, null)

        val cpuTile = QsTileModel(
            id = "comp_cpu",
            label = "CPU",
            subtitle = "38%",
            state = TileState.ACTIVE,
            category = TileCategory.COMPLICATION,
            isVisible = true,
            complicationSpec = ComplicationTileModel(
                id = "comp_cpu",
                title = "CPU",
                subline = "38%",
                progress = 0.38f,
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

        // Comp Style was moved into the Style tab; separate Comp Style tab no longer exists
        composeTestRule.onNodeWithTag("unified_tile_tab_complication_style")
            .assertDoesNotExist()
        composeTestRule.onNodeWithTag("unified_tile_tab_style")
            .assertIsDisplayed()
            .performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("unified_tile_cat_complication_style")
            .assertIsDisplayed()
            .performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("comp_style_option_qqs_row_2x1")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        composeTestRule.waitForIdle()
        assertEquals(true, latestStyle?.useQqsRow2x1Style)
        composeTestRule.onNodeWithTag("complication_2x1_qqs_row_comp_cpu").assertIsDisplayed()

        composeTestRule.onNodeWithTag("comp_2x1_qqs_row_horizontal_line_switch")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        composeTestRule.waitForIdle()
        assertEquals(true, latestStyle?.qqsRow2x1HorizontalLine)
        composeTestRule.onNodeWithTag("complication_2x1_qqs_row_horizontal_line_comp_cpu", useUnmergedTree = true).assertIsDisplayed()

        composeTestRule.onNodeWithTag("comp_2x1_qqs_row_perimeter_progress_switch")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        composeTestRule.waitForIdle()
        assertEquals(true, latestStyle?.qqsRow2x1PerimeterProgress)
    }
}
