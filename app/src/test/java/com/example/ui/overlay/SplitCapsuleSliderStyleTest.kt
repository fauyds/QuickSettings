package com.example.ui.overlay

import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.data.PanelPreferences
import com.example.model.BrightnessTileSliderStyle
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
class SplitCapsuleSliderStyleTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun splitCapsuleStylePersistsAndResolvesFromId() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        PanelPreferences.init(context)

        assertEquals(
            BrightnessTileSliderStyle.SPLIT_CAPSULE,
            BrightnessTileSliderStyle.fromId("split_capsule")
        )
        PanelPreferences.setBrightnessTileSliderStyle(context, BrightnessTileSliderStyle.SPLIT_CAPSULE)
        PanelPreferences.setVolumeTileSliderStyle(context, BrightnessTileSliderStyle.SPLIT_CAPSULE)

        assertEquals(BrightnessTileSliderStyle.SPLIT_CAPSULE, PanelPreferences.brightnessTileSliderStyle.value)
        assertEquals(BrightnessTileSliderStyle.SPLIT_CAPSULE, PanelPreferences.volumeTileSliderStyle.value)
    }

    @Test
    fun vertical1x2SplitCapsulePositionsIconAlongsideDragHandle() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        PanelPreferences.init(context)

        val volumeTile = QsTileModel(
            id = VOLUME_COMPLICATION_TILE_ID,
            label = "Volume",
            subtitle = "",
            state = TileState.ACTIVE,
            category = TileCategory.SYSTEM,
            isVisible = true
        )
        val brightnessTile = QsTileModel(
            id = BRIGHTNESS_COMPLICATION_TILE_ID,
            label = "Brightness",
            subtitle = "",
            state = TileState.ACTIVE,
            category = TileCategory.SYSTEM,
            isVisible = true
        )

        composeTestRule.setContent {
            MaterialTheme {
                Row {
                    // 15% volume -> handle near bottom; icon flips just above handle in lower half
                    VolumeComplicationSliderCell(
                        tile = volumeTile,
                        volume = 0.15f,
                        isVertical = true,
                        style = BrightnessTileSliderStyle.SPLIT_CAPSULE,
                        cornerDp = 28f,
                        accentColor = Color(0xFF1F4E75),
                        inactiveTrackColor = Color(0xFFF5F6F8),
                        isInteractive = true,
                        tileWidth = 84.dp,
                        tileHeight = 180.dp,
                        shapeWidth = 74.dp,
                        shapeHeight = 144.dp,
                        onVolumeChange = {}
                    )
                    // 90% brightness -> handle near top; icon stays right below handle in upper half
                    BrightnessComplicationSliderCell(
                        tile = brightnessTile,
                        brightness = 900,
                        minBrightness = 1,
                        maxBrightness = 1000,
                        isVertical = true,
                        style = BrightnessTileSliderStyle.SPLIT_CAPSULE,
                        cornerDp = 28f,
                        accentColor = Color(0xFF1F4E75),
                        inactiveTrackColor = Color(0xFFF5F6F8),
                        isInteractive = true,
                        tileWidth = 84.dp,
                        tileHeight = 180.dp,
                        shapeWidth = 74.dp,
                        shapeHeight = 144.dp,
                        onBrightnessChange = {}
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        val volSliderBounds = composeTestRule
            .onNodeWithTag("volume_complication_slider_tile")
            .getUnclippedBoundsInRoot()
        val volIconBounds = composeTestRule
            .onNodeWithContentDescription("Volume 15 percent", useUnmergedTree = true)
            .getUnclippedBoundsInRoot()

        val brightSliderBounds = composeTestRule
            .onNodeWithTag("brightness_complication_slider_tile")
            .getUnclippedBoundsInRoot()
        val brightIconBounds = composeTestRule
            .onNodeWithContentDescription("Brightness 90 percent", useUnmergedTree = true)
            .getUnclippedBoundsInRoot()

        val volSliderMidY = (volSliderBounds.top + volSliderBounds.bottom) / 2f
        val volIconMidY = (volIconBounds.top + volIconBounds.bottom) / 2f
        assertTrue(
            "At 15%, volume icon ($volIconMidY) should sit alongside the low handle below midpoint ($volSliderMidY)",
            volIconMidY > volSliderMidY
        )

        val brightSliderMidY = (brightSliderBounds.top + brightSliderBounds.bottom) / 2f
        val brightIconMidY = (brightIconBounds.top + brightIconBounds.bottom) / 2f
        assertTrue(
            "At 90%, brightness icon ($brightIconMidY) should sit alongside the high handle above midpoint ($brightSliderMidY)",
            brightIconMidY < brightSliderMidY
        )
    }

    @Test
    fun horizontal2x1SplitCapsulePositionsIconAlongsideDragHandle() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        PanelPreferences.init(context)

        val volumeTile = QsTileModel(
            id = VOLUME_COMPLICATION_TILE_ID,
            label = "Volume",
            subtitle = "",
            state = TileState.ACTIVE,
            category = TileCategory.SYSTEM,
            isVisible = true
        )
        val brightnessTile = QsTileModel(
            id = BRIGHTNESS_COMPLICATION_TILE_ID,
            label = "Brightness",
            subtitle = "",
            state = TileState.ACTIVE,
            category = TileCategory.SYSTEM,
            isVisible = true
        )

        composeTestRule.setContent {
            MaterialTheme {
                Column {
                    // 10% horizontal volume -> handle near left; icon flips just to the right of handle in left half
                    VolumeComplicationSliderCell(
                        tile = volumeTile,
                        volume = 0.10f,
                        isVertical = false,
                        style = BrightnessTileSliderStyle.SPLIT_CAPSULE,
                        cornerDp = 28f,
                        accentColor = Color(0xFF1F4E75),
                        inactiveTrackColor = Color(0xFFF5F6F8),
                        isInteractive = true,
                        tileWidth = 200.dp,
                        tileHeight = 96.dp,
                        shapeWidth = 192.dp,
                        shapeHeight = 62.dp,
                        onVolumeChange = {}
                    )
                    // 90% horizontal brightness -> handle near right; icon stays right beside handle in right half
                    BrightnessComplicationSliderCell(
                        tile = brightnessTile,
                        brightness = 900,
                        minBrightness = 1,
                        maxBrightness = 1000,
                        isVertical = false,
                        style = BrightnessTileSliderStyle.SPLIT_CAPSULE,
                        cornerDp = 28f,
                        accentColor = Color(0xFF1F4E75),
                        inactiveTrackColor = Color(0xFFF5F6F8),
                        isInteractive = true,
                        tileWidth = 200.dp,
                        tileHeight = 96.dp,
                        shapeWidth = 192.dp,
                        shapeHeight = 62.dp,
                        onBrightnessChange = {}
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        val volSliderBounds = composeTestRule
            .onNodeWithTag("volume_complication_slider_tile")
            .getUnclippedBoundsInRoot()
        val volIconBounds = composeTestRule
            .onNodeWithContentDescription("Volume 10 percent", useUnmergedTree = true)
            .getUnclippedBoundsInRoot()

        val brightSliderBounds = composeTestRule
            .onNodeWithTag("brightness_complication_slider_tile")
            .getUnclippedBoundsInRoot()
        val brightIconBounds = composeTestRule
            .onNodeWithContentDescription("Brightness 90 percent", useUnmergedTree = true)
            .getUnclippedBoundsInRoot()

        val volSliderMidX = (volSliderBounds.left + volSliderBounds.right) / 2f
        val volIconMidX = (volIconBounds.left + volIconBounds.right) / 2f
        assertTrue(
            "At 10%, horizontal volume icon ($volIconMidX) should sit alongside the left handle before midpoint ($volSliderMidX)",
            volIconMidX < volSliderMidX
        )

        val brightSliderMidX = (brightSliderBounds.left + brightSliderBounds.right) / 2f
        val brightIconMidX = (brightIconBounds.left + brightIconBounds.right) / 2f
        assertTrue(
            "At 90%, horizontal brightness icon ($brightIconMidX) should sit alongside the right handle past midpoint ($brightSliderMidX)",
            brightIconMidX > brightSliderMidX
        )
    }

    @Test
    fun splitCapsuleStyleSelectableInTileCustomizationDialog() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        PanelPreferences.init(context)

        var selected: BrightnessTileSliderStyle? = null
        val brightnessTile = QsTileModel(
            id = BRIGHTNESS_COMPLICATION_TILE_ID,
            label = "Brightness",
            subtitle = "",
            state = TileState.ACTIVE,
            category = TileCategory.SYSTEM,
            isVisible = true
        )

        composeTestRule.setContent {
            MaterialTheme {
                UnifiedTileCustomizePopup(
                    tile = brightnessTile,
                    colSpan = 1,
                    rowSpan = 2,
                    currentPerTileShapeId = null,
                    globalShapeId = "circle",
                    currentLargeStyle = null,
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
                    onSelectBrightnessSliderStyle = { selected = it },
                    onDismiss = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        // Slider tab is merged into Style tab for custom-sized Brightness/Volume sliders
        composeTestRule.onNodeWithTag("unified_tile_tab_slider").assertDoesNotExist()
        composeTestRule
            .onNodeWithTag("unified_tile_cat_slider_style")
            .assertIsDisplayed()
            .performClick()
        composeTestRule.waitForIdle()

        composeTestRule
            .onNodeWithTag("brightness_slider_style_item_split_capsule")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        composeTestRule.waitForIdle()

        assertEquals(BrightnessTileSliderStyle.SPLIT_CAPSULE, selected)
    }
}
