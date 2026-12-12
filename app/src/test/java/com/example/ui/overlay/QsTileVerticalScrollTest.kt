package com.example.ui.overlay

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.test.core.app.ApplicationProvider
import com.example.data.PanelPreferences
import com.example.data.QsPanelStyle
import com.example.model.QsGridLayout
import com.example.model.QsTileModel
import com.example.model.TileCategory
import com.example.model.TileState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h800dp-xxhdpi")
class QsTileVerticalScrollTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun sampleTiles(count: Int): List<QsTileModel> {
        return List(count) { idx ->
            QsTileModel(
                id = "tile_$idx",
                label = "Tile $idx",
                subtitle = "Sub $idx",
                state = if (idx % 2 == 0) TileState.ACTIVE else TileState.INACTIVE,
                category = TileCategory.CONNECTIVITY,
                isVisible = true
            )
        }
    }

    @Test
    fun verticalSwipeScrollsOverflowingRowsWithoutCollapsingShade() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        PanelPreferences.init(context)
        PanelPreferences.setPanelStyle(context, QsPanelStyle.DEFAULT)
        PanelPreferences.setExperimentalAdvancedEditMode(context, true)
        PanelPreferences.setGridLayout(context, QsGridLayout.GRID_4X4)
        PanelPreferences.setAdvancedAdditionalRows(context, 4) // 8 rows total -> overflows viewport
        PanelPreferences.setDisablePanelAnimations(context, true)

        var currentStage by mutableStateOf(QsExpansionStage.FULL_QS)
        val tiles = sampleTiles(32)

        composeTestRule.setContent {
            MaterialTheme {
                QuickSettingsPanel(
                    expansionStage = currentStage,
                    onStageChange = { currentStage = it },
                    tiles = tiles,
                    onTileClick = {},
                    onTileLongClick = {},
                    brightness = 128,
                    onBrightnessChange = {},
                    gridLayout = QsGridLayout.GRID_4X4
                )
            }
        }
        composeTestRule.waitForIdle()

        val initialTop = composeTestRule
            .onNodeWithText("Tile 0", useUnmergedTree = true)
            .getUnclippedBoundsInRoot().top

        composeTestRule
            .onNodeWithTag("qs_tile_page_scroll_0")
            .performTouchInput {
                swipeUp(
                    startY = centerY + 120f,
                    endY = centerY - 220f,
                    durationMillis = 250L
                )
            }
        composeTestRule.waitForIdle()

        val afterTop = composeTestRule
            .onNodeWithText("Tile 0", useUnmergedTree = true)
            .getUnclippedBoundsInRoot().top

        // Vertical swipe must scroll the tile grid upward instead of collapsing the shade
        assertEquals(QsExpansionStage.FULL_QS, currentStage)
        assertTrue(
            "Expected tile grid to scroll upward (initialTop=$initialTop, afterTop=$afterTop)",
            afterTop < initialTop
        )
    }

    @Test
    fun verticalSwipeScrollsOverflowingRowsInOreoStyle() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        PanelPreferences.init(context)
        PanelPreferences.setPanelStyle(context, QsPanelStyle.ANDROID_OREO)
        PanelPreferences.setExperimentalAdvancedEditMode(context, true)
        PanelPreferences.setGridLayout(context, QsGridLayout.GRID_4X4)
        PanelPreferences.setAdvancedAdditionalRows(context, 4)
        PanelPreferences.setDisablePanelAnimations(context, true)

        var currentStage by mutableStateOf(QsExpansionStage.FULL_QS)
        val tiles = sampleTiles(32)

        composeTestRule.setContent {
            MaterialTheme {
                QuickSettingsPanel(
                    expansionStage = currentStage,
                    onStageChange = { currentStage = it },
                    tiles = tiles,
                    onTileClick = {},
                    onTileLongClick = {},
                    brightness = 128,
                    onBrightnessChange = {},
                    gridLayout = QsGridLayout.GRID_4X4
                )
            }
        }
        composeTestRule.waitForIdle()

        val initialTop = composeTestRule
            .onNodeWithText("Tile 0", useUnmergedTree = true)
            .getUnclippedBoundsInRoot().top

        composeTestRule
            .onNodeWithTag("qs_tile_page_scroll_0")
            .performTouchInput {
                swipeUp(
                    startY = centerY + 120f,
                    endY = centerY - 220f,
                    durationMillis = 250L
                )
            }
        composeTestRule.waitForIdle()

        val afterTop = composeTestRule
            .onNodeWithText("Tile 0", useUnmergedTree = true)
            .getUnclippedBoundsInRoot().top

        assertEquals(QsExpansionStage.FULL_QS, currentStage)
        assertTrue(
            "Expected Oreo tile grid to scroll upward (initialTop=$initialTop, afterTop=$afterTop)",
            afterTop < initialTop
        )
    }

    @Test
    fun addBlankPageButtonPositionedStrictlyBelowTilesInEditStudio() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        PanelPreferences.init(context)
        PanelPreferences.setPanelStyle(context, QsPanelStyle.DEFAULT)
        PanelPreferences.setExperimentalAdvancedEditMode(context, true)
        PanelPreferences.setAdvancedAllowOverlapEditing(context, true)
        PanelPreferences.setGridLayout(context, QsGridLayout.GRID_4X3)
        PanelPreferences.setAdvancedAdditionalRows(context, 0)
        PanelPreferences.setDisablePanelAnimations(context, true)

        val tiles = sampleTiles(12)

        composeTestRule.setContent {
            MaterialTheme {
                val scrollState = rememberScrollState()
                Box(
                    modifier = Modifier.verticalScroll(scrollState)
                ) {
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

        val firstTileBounds = composeTestRule
            .onNodeWithText("Tile 0", useUnmergedTree = true)
            .getUnclippedBoundsInRoot()
        val lastTileBounds = composeTestRule
            .onNodeWithText("Tile 11", useUnmergedTree = true)
            .getUnclippedBoundsInRoot()
        val addBlankPageBounds = composeTestRule
            .onNodeWithTag("edit_studio_add_overlap_page_button", useUnmergedTree = true)
            .getUnclippedBoundsInRoot()

        assertTrue(
            "Add Blank Page button (top=${addBlankPageBounds.top}) must be strictly below the first tile (bottom=${firstTileBounds.bottom})",
            addBlankPageBounds.top >= firstTileBounds.bottom
        )
        assertTrue(
            "Add Blank Page button (top=${addBlankPageBounds.top}) must be strictly below the last tile (bottom=${lastTileBounds.bottom})",
            addBlankPageBounds.top >= lastTileBounds.bottom
        )
    }
}
