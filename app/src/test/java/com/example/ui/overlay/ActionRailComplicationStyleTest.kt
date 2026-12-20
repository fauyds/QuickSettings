package com.example.ui.overlay

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Timer
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.data.PanelPreferences
import com.example.model.ComplicationLayoutStyle
import com.example.model.ComplicationSizeBucket
import com.example.model.ComplicationTileModel
import com.example.model.LargeTileCustomStyle
import com.example.model.MediaLongComplicationStyle
import com.example.model.MediaState
import com.example.model.QsTileModel
import com.example.model.TileCategory
import com.example.model.TileState
import com.example.system.ComplicationDataHub
import com.example.ui.theme.QuickPanelTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h840dp-xxhdpi")
class ActionRailComplicationStyleTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun testTile(
        id: String,
        label: String = id,
        subline: String = "50%",
        progress: Float? = 0.5f,
        category: TileCategory = TileCategory.COMPLICATION
    ): QsTileModel = QsTileModel(
        id = id,
        label = label,
        subtitle = subline,
        state = TileState.ACTIVE,
        category = category,
        iconVector = Icons.Default.Memory,
        isVisible = true,
        complicationSpec = if (category == TileCategory.COMPLICATION) {
            ComplicationTileModel(
                id = id,
                title = label,
                subline = subline,
                progress = progress ?: 0f,
                icon = Icons.Default.Memory,
                isActive = true
            )
        } else {
            null
        }
    )

    @Test
    fun globalActionRailToggleInStyleTabPersistsAndResolvesAcrossBuckets() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        PanelPreferences.init(context)
        PanelPreferences.setGlobalTileStyle(context, null)

        var latestStyle: LargeTileCustomStyle? = null

        composeTestRule.setContent {
            QuickPanelTheme {
                var styleState by remember { mutableStateOf(LargeTileCustomStyle()) }
                GlobalComplicationStyleControlsContent(
                    globalTileStyle = styleState,
                    onGlobalTileStyleChange = { updated ->
                        val next = updated ?: LargeTileCustomStyle()
                        styleState = next
                        latestStyle = updated
                        PanelPreferences.setGlobalTileStyle(context, updated)
                    }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("global_comp_style_action_rail_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("global_comp_style_action_rail_switch").assertIsDisplayed()
        composeTestRule.onNodeWithTag("global_comp_style_action_rail_card").performClick()
        composeTestRule.waitForIdle()

        assertTrue(isGlobalActionRailEnabled(latestStyle))

        // Reload preferences to verify persistence
        PanelPreferences.init(context)
        val persisted = PanelPreferences.globalTileStyle.value
        assertTrue(isGlobalActionRailEnabled(persisted))

        val countdown = testTile("comp_countdown", "Trip")
        assertEquals(
            ComplicationLayoutStyle.DEFAULT,
            resolveEffectiveComplicationLayoutStyle(countdown, 1, 1, null, persisted)
        )
        assertEquals(
            ComplicationLayoutStyle.ACTION_RAIL_2X1,
            resolveEffectiveComplicationLayoutStyle(countdown, 2, 1, null, persisted)
        )
        assertEquals(
            ComplicationLayoutStyle.ACTION_RAIL_1X2,
            resolveEffectiveComplicationLayoutStyle(countdown, 1, 2, null, persisted)
        )
        assertEquals(
            ComplicationLayoutStyle.ACTION_RAIL_2X2,
            resolveEffectiveComplicationLayoutStyle(countdown, 2, 2, null, persisted)
        )
        assertEquals(
            ComplicationLayoutStyle.ACTION_RAIL_WIDE,
            resolveEffectiveComplicationLayoutStyle(countdown, 4, 1, null, persisted)
        )
        assertEquals(
            ComplicationLayoutStyle.ACTION_RAIL_LARGE,
            resolveEffectiveComplicationLayoutStyle(countdown, 3, 2, null, persisted)
        )

        // Toggle back off
        composeTestRule.onNodeWithTag("global_comp_style_action_rail_switch").performClick()
        composeTestRule.waitForIdle()
        assertFalse(isGlobalActionRailEnabled(latestStyle))
        PanelPreferences.setGlobalTileStyle(context, null)
    }

    @Test
    fun unsupportedComplicationsAnd1x1SafelyFallBackToDefaultUnderGlobalActionRail() {
        val globalActionRail = withGlobalActionRailEnabled(LargeTileCustomStyle(), true)
        assertTrue(isGlobalActionRailEnabled(globalActionRail))

        val unsupportedIds = listOf(
            "comp_photo",
            "comp_photo__inst_1",
            "comp_text_name",
            "comp_visualizer",
            "comp_tile_grid",
            "comp_comp_grid",
            "comp_app_launcher",
            "comp_expandable_row",
            "comp_clipboard_snippet",
            "comp_tilt_fluid",
            "comp_media_progress",
            "app_widget_12"
        )

        for (id in unsupportedIds) {
            val cat = if (id.startsWith("app_widget")) TileCategory.SYSTEM else TileCategory.COMPLICATION
            val tile = testTile(id, category = cat)
            assertEquals(
                "Tile $id at 2x2 must safely fall back to DEFAULT",
                ComplicationLayoutStyle.DEFAULT,
                resolveEffectiveComplicationLayoutStyle(tile, 2, 2, null, globalActionRail)
            )
            assertEquals(
                "Tile $id at 4x1 must safely fall back to DEFAULT",
                ComplicationLayoutStyle.DEFAULT,
                resolveEffectiveComplicationLayoutStyle(tile, 4, 1, null, globalActionRail)
            )
        }

        // Standard 1x1 always falls back to DEFAULT
        val cpu = testTile("comp_cpu", "CPU")
        assertEquals(
            ComplicationLayoutStyle.DEFAULT,
            resolveEffectiveComplicationLayoutStyle(cpu, 1, 1, null, globalActionRail)
        )
        // Supported multi-span complication resolves to Action Rail
        assertEquals(
            ComplicationLayoutStyle.ACTION_RAIL_2X2,
            resolveEffectiveComplicationLayoutStyle(cpu, 2, 2, null, globalActionRail)
        )
    }

    @Test
    fun countdownActionRailTriggersDayAdjustmentsWithoutClipping() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        PanelPreferences.init(context)
        ComplicationDataHub.init(context)

        val baseTarget = System.currentTimeMillis() + 5L * 86_400_000L
        ComplicationDataHub.updateEventCountdown("Launch Day", baseTarget, "comp_countdown")
        val initialTarget = ComplicationDataHub.snapshot.value.countdownFor("comp_countdown").targetEpochMs

        val tile = testTile("comp_countdown", "Launch Day", "5d", progress = 0.4f)

        composeTestRule.setContent {
            QuickPanelTheme {
                Box(modifier = Modifier.size(180.dp, 220.dp)) {
                    SizedComplicationStyleGridCell(
                        tile = tile,
                        style = ComplicationLayoutStyle.ACTION_RAIL_2X2,
                        cornerDp = 22f,
                        accentColor = Color(0xFF1F4E75),
                        inactiveTrackColor = Color(0xFFE5E7EB),
                        isInteractive = true,
                        largeTileStyle = null,
                        tileWidth = 180.dp,
                        tileHeight = 220.dp,
                        shapeWidth = 176.dp,
                        shapeHeight = 180.dp
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("action_rail_card_comp_countdown", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("action_rail_content_comp_countdown", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("action_rail_rail_comp_countdown", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("action_rail_action_comp_countdown_sub_day", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("action_rail_action_comp_countdown_add_day", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("action_rail_action_comp_countdown_edit", useUnmergedTree = true).assertIsDisplayed()

        // Click +1d and verify countdown shifts by +1 day
        composeTestRule.onNodeWithTag("action_rail_action_comp_countdown_add_day", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()
        val afterAdd = ComplicationDataHub.snapshot.value.countdownFor("comp_countdown").targetEpochMs
        assertEquals(initialTarget + 86_400_000L, afterAdd)

        // Click -1d and verify countdown shifts back
        composeTestRule.onNodeWithTag("action_rail_action_comp_countdown_sub_day", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()
        val afterSub = ComplicationDataHub.snapshot.value.countdownFor("comp_countdown").targetEpochMs
        assertEquals(initialTarget, afterSub)
    }

    @Test
    fun zeroActionTelemetryComplicationCollapsesRailAndExpandsContent() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        PanelPreferences.init(context)
        ComplicationDataHub.init(context)

        val tile = testTile("comp_cpu", "CPU", "44%", progress = 0.44f)

        composeTestRule.setContent {
            QuickPanelTheme {
                Box(modifier = Modifier.size(180.dp, 180.dp)) {
                    SizedComplicationStyleGridCell(
                        tile = tile,
                        style = ComplicationLayoutStyle.ACTION_RAIL_2X2,
                        cornerDp = 22f,
                        accentColor = Color(0xFF1F4E75),
                        inactiveTrackColor = Color(0xFFE5E7EB),
                        isInteractive = true,
                        largeTileStyle = null,
                        tileWidth = 180.dp,
                        tileHeight = 180.dp,
                        shapeWidth = 176.dp,
                        shapeHeight = 176.dp
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("action_rail_card_comp_cpu", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("action_rail_content_comp_cpu", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("action_rail_rail_comp_cpu", useUnmergedTree = true).assertDoesNotExist()

        val cardBounds = composeTestRule.onNodeWithTag("action_rail_card_comp_cpu", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val contentBounds = composeTestRule.onNodeWithTag("action_rail_content_comp_cpu", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val contentWidthRatio = (contentBounds.right - contentBounds.left) / (cardBounds.right - cardBounds.left)
        assertTrue(
            "Zero-action content column should expand across card (was $contentWidthRatio)",
            contentWidthRatio > 0.80f
        )
    }

    @Test
    fun tightHeightCompactsOverflowActionsWithoutOverlapOrClipping() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        PanelPreferences.init(context)
        ComplicationDataHub.init(context)

        val tile = testTile("comp_timer", "Timer", "05:00", progress = 0.6f)

        // 180dp x 160dp with shapeHeight = 120dp -> innerH = 100dp -> fits max 2 slots (Toggle + Overflow), compacting +1m, Reset & Edit
        composeTestRule.setContent {
            QuickPanelTheme {
                Box(modifier = Modifier.size(180.dp, 160.dp)) {
                    SizedComplicationStyleGridCell(
                        tile = tile,
                        style = ComplicationLayoutStyle.ACTION_RAIL_2X2,
                        cornerDp = 22f,
                        accentColor = Color(0xFF1F4E75),
                        inactiveTrackColor = Color(0xFFE5E7EB),
                        isInteractive = true,
                        largeTileStyle = null,
                        tileWidth = 180.dp,
                        tileHeight = 160.dp,
                        shapeWidth = 176.dp,
                        shapeHeight = 120.dp
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        val cardBounds = composeTestRule.onNodeWithTag("action_rail_card_comp_timer", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val railBounds = composeTestRule.onNodeWithTag("action_rail_rail_comp_timer", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val toggleBounds = composeTestRule.onNodeWithTag("action_rail_action_comp_timer_toggle", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val overflowBounds = composeTestRule.onNodeWithTag("action_rail_overflow_comp_timer", useUnmergedTree = true).getUnclippedBoundsInRoot()

        composeTestRule.onNodeWithTag("action_rail_action_comp_timer_toggle", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("action_rail_overflow_comp_timer", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("action_rail_action_comp_timer_reset", useUnmergedTree = true).assertDoesNotExist()
        composeTestRule.onNodeWithTag("action_rail_action_comp_timer_edit", useUnmergedTree = true).assertDoesNotExist()

        // No clipping outside card bounds & no vertical overlap between toggle and overflow
        assertTrue(railBounds.bottom <= cardBounds.bottom + 0.5.dp)
        assertTrue(overflowBounds.bottom <= cardBounds.bottom + 0.5.dp)
        assertTrue(toggleBounds.bottom <= overflowBounds.top + 0.5.dp)

        // Opening overflow exposes the compacted secondary actions
        composeTestRule.onNodeWithTag("action_rail_overflow_comp_timer", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Reset timer").assertIsDisplayed()
        composeTestRule.onNodeWithText("Edit timer").assertIsDisplayed()
    }

    @Test
    fun longNoteTextTruncatesWithoutPushingActionRailOffScreen() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        PanelPreferences.init(context)
        ComplicationDataHub.init(context)

        ComplicationDataHub.updateNote(
            instanceId = "comp_notes",
            title = "Extremely Long Project Reminder Title That Must Truncate Cleanly",
            body = "Remember to pick up groceries, finalize the architecture doc, call the dentist, and water all the plants before evening arrives today."
        )
        val tile = testTile("comp_notes", "Notes", "Long reminder", progress = null)

        composeTestRule.setContent {
            QuickPanelTheme {
                Box(modifier = Modifier.size(180.dp, 180.dp)) {
                    SizedComplicationStyleGridCell(
                        tile = tile,
                        style = ComplicationLayoutStyle.ACTION_RAIL_2X2,
                        cornerDp = 22f,
                        accentColor = Color(0xFF1F4E75),
                        inactiveTrackColor = Color(0xFFE5E7EB),
                        isInteractive = true,
                        largeTileStyle = null,
                        tileWidth = 180.dp,
                        tileHeight = 180.dp,
                        shapeWidth = 176.dp,
                        shapeHeight = 176.dp
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        val cardBounds = composeTestRule.onNodeWithTag("action_rail_card_comp_notes", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val contentBounds = composeTestRule.onNodeWithTag("action_rail_content_comp_notes", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val railBounds = composeTestRule.onNodeWithTag("action_rail_rail_comp_notes", useUnmergedTree = true).getUnclippedBoundsInRoot()

        composeTestRule.onNodeWithTag("action_rail_rail_comp_notes", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("action_rail_action_comp_notes_edit", useUnmergedTree = true).assertIsDisplayed()
        assertTrue("Rail must remain inside card right edge", railBounds.right <= cardBounds.right + 0.5.dp)
        assertTrue("Content column must not overlap trailing rail", contentBounds.right <= railBounds.left + 0.5.dp)
    }

    @Test
    fun mediaLongStylesRenderWithSystemDefaultFontWithoutDotMatrixAsset() {
        val sampleState = MediaState(
            isPlaying = true,
            title = "Good Bye Boogie Dance",
            artist = "Anri",
            packageName = "com.spotify.music",
            appName = "Spotify",
            currentPositionMs = 103_000L,
            totalDurationMs = 240_000L
        )

        composeTestRule.setContent {
            QuickPanelTheme {
                Box(modifier = Modifier.size(320.dp, 160.dp)) {
                    MediaSplitWaveformTile(
                        mediaState = sampleState,
                        cornerDp = 22f,
                        accentColor = Color(0xFF1F4E75),
                        inactiveTrackColor = Color(0xFFE5E7EB),
                        isInteractive = true
                    )
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("media_split_waveform_time", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun textNameEditScreenUsesTileStylerColorPickerWithTwoTabCustomPicker() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        PanelPreferences.init(context)
        ComplicationDataHub.init(context)
        ComplicationDataHub.setTextNameColorMode("comp_text_name", com.example.model.TextComplicationColorMode.CUSTOM)

        composeTestRule.setContent {
            val snap by ComplicationDataHub.snapshot.collectAsState()
            QuickPanelTheme {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    com.example.ui.tile.TextNameComplicationMicroContent(
                        instanceId = "comp_text_name",
                        snapshot = snap,
                        onDismiss = {}
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        // Tap Ocean preset swatch (idx 1) from Tile Styler row
        composeTestRule.onNodeWithTag("text_name_color_swatch_1").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(
            0xFF0EA5E9.toInt(),
            ComplicationDataHub.snapshot.value.textNameFor("comp_text_name").customColorArgb
        )

        // Open TwoTabColorPicker via rainbow palette button and confirm Apply
        composeTestRule.onNodeWithTag("text_name_custom_color_picker").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("text_name_two_tab_color_picker_card").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("text_name_color_picker_confirm_btn").performScrollTo().performClick()
        composeTestRule.waitForIdle()
    }

    @Test
    fun mediaComplicationsGreaterThan1x1ShowOutsideLabelAndSubtitle() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        PanelPreferences.init(context)
        PanelPreferences.setExperimentalAdvancedEditMode(context, true)
        PanelPreferences.setDisableLabelsInExpanded(context, false)
        PanelPreferences.setTileLabelsInside(context, false)
        PanelPreferences.setHideTileSubtitles(context, false)
        PanelPreferences.setTileSubtitlesInside(context, false)

        val mediaTile = testTile("comp_media_progress", label = "Midnight City", subline = "")
        assertTrue(
            isTileOutsideSubtitleShown(
                tile = mediaTile,
                colSpan = 2,
                rowSpan = 2,
                advancedModeEnabled = true,
                globalDisableLabels = false,
                globalHideSubtitles = false,
                globalSubtitlesInside = false,
                perTileInsideStyles = emptyMap()
            )
        )
        assertTrue(
            isTileOutsideSubtitleShown(
                tile = mediaTile,
                colSpan = 4,
                rowSpan = 1,
                advancedModeEnabled = true,
                globalDisableLabels = false,
                globalHideSubtitles = false,
                globalSubtitlesInside = false,
                perTileInsideStyles = emptyMap()
            )
        )

        val sampleState = MediaState(
            isPlaying = true,
            title = "Midnight City",
            artist = "M83",
            packageName = "com.spotify.music",
            appName = "Spotify"
        )
        composeTestRule.setContent {
            QuickPanelTheme {
                Media2x2ComplicationCell(
                    tile = mediaTile,
                    mediaState = sampleState,
                    cornerDp = 22f,
                    accentColor = Color(0xFF1F4E75),
                    inactiveTrackColor = Color(0xFFE5E7EB),
                    isInteractive = false,
                    tileWidth = 178.dp,
                    tileHeight = 198.dp,
                    shapeWidth = 174.dp,
                    shapeHeight = 160.dp,
                    onPlayPauseClick = {},
                    onPreviousClick = {},
                    onNextClick = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("media_outside_label").assertIsDisplayed()
        composeTestRule.onNodeWithTag("media_outside_subtitle").assertIsDisplayed()
    }
}
