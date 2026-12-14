package com.example.ui.overlay

import android.content.Context
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.data.PanelPreferences
import com.example.model.BrightnessTileSliderStyle
import com.example.model.LargeTileCustomStyle
import com.example.model.LargeTileStylePreset
import com.example.model.QsTileModel
import com.example.model.TileCategory
import com.example.model.TileState
import com.example.ui.theme.QuickPanelTheme
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
class ExpressiveCustomizeBottomSheetPopupTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("panel_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        PanelPreferences.init(context)
    }

    @Test
    fun unifiedTileCustomizePopup_opensDisplaysBottomSheetAndHandlesCategories() {
        var dismissed = false
        val tile = QsTileModel(
            id = "wifi",
            label = "Wi-Fi",
            subtitle = "Connected",
            state = TileState.ACTIVE,
            category = TileCategory.CONNECTIVITY,
            iconVector = Icons.Default.Wifi
        )

        composeRule.setContent {
            QuickPanelTheme {
                UnifiedTileCustomizePopup(
                    tile = tile,
                    colSpan = 2,
                    rowSpan = 1,
                    currentPerTileShapeId = null,
                    globalShapeId = "circle",
                    currentLargeStyle = LargeTileCustomStyle(preset = LargeTileStylePreset.GLASS),
                    currentCornerStyle = null,
                    currentInsideStyle = null,
                    currentBrightnessSliderStyle = BrightnessTileSliderStyle.MATERIAL_3,
                    globalReplaceXmlWithRounded = false,
                    globalActiveCornerDp = 22f,
                    globalInactiveCornerDp = 22f,
                    onSelectShape = {},
                    onLargeStyleChange = {},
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
        composeRule.onNodeWithTag("unified_tile_customize_category_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("unified_tile_cat_preset").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("unified_tile_customize_options_panel").assertIsDisplayed()

        val bounds = sheetNode.fetchSemanticsNode().boundsInRoot
        assertTrue("Bottom sheet top (${bounds.top}) should be below top of screen", bounds.top > 0f)
        assertTrue("Bottom sheet height (${bounds.height}) should be positive", bounds.height > 0f)

        composeRule.onNodeWithTag("unified_tile_customize_done_btn").assertIsDisplayed().performClick()
        assertTrue(dismissed)
    }

    @Test
    fun globalTileInsideStylePopup_opensAndDisplaysCategoryBar() {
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
        composeRule.onNodeWithTag("global_tile_inside_style_bottom_sheet").assertIsDisplayed()
        val barNode = composeRule.onNodeWithTag("global_tile_customize_category_bar").assertIsDisplayed()
        val middleCategoryNode = composeRule.onNodeWithTag("global_shape_cat_corners").assertIsDisplayed()
        val barBounds = barNode.fetchSemanticsNode().boundsInRoot
        val middleBounds = middleCategoryNode.fetchSemanticsNode().boundsInRoot
        val barCenterX = (barBounds.left + barBounds.right) / 2f
        val middleCenterX = (middleBounds.left + middleBounds.right) / 2f
        assertTrue(
            "Middle category icon center ($middleCenterX) should match bar center ($barCenterX)",
            kotlin.math.abs(barCenterX - middleCenterX) <= 2f
        )

        composeRule.onNodeWithTag("global_shape_cat_layout").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("global_tile_customize_options_panel").assertIsDisplayed()

        composeRule.onNodeWithTag("global_inside_style_done_btn").assertIsDisplayed().performClick()
        assertTrue(dismissed)
    }
}
