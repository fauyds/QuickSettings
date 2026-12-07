package com.example

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.data.PanelPreferences
import com.example.data.QsPanelStyle
import com.example.ui.customizer.CustomizeCategory
import com.example.ui.customizer.CustomizeScreen
import com.example.ui.customizer.FavoriteFeature
import com.example.ui.customizer.QsDesignBentoHub
import com.example.ui.customizer.QsDesignSection
import com.example.ui.customizer.QsDesignSubPage
import com.example.ui.customizer.QsTweaksBentoHub
import com.example.ui.customizer.QsTweaksSection
import com.example.ui.customizer.QsTweaksSubPage
import com.example.ui.theme.QuickPanelTheme
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp")
class QsSectionOrganizationTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        PanelPreferences.setPanelStyle(context, QsPanelStyle.DEFAULT)
        PanelPreferences.setShowCarrier(context, true)
        PanelPreferences.setCollapseExpandSubheaders(context, false)
    }

    @Test
    fun `moved options appear in Quick Settings Tweaks and are absent from Quick Settings Design`() {
        composeTestRule.setContent {
            QuickPanelTheme(darkTheme = false) {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    QsTweaksSection()
                }
            }
        }
        composeTestRule.waitForIdle()

        // 1. Horizontal Scroll QS Tiles
        composeTestRule.onAllNodesWithTag("enable_qqs_horizontal_scroll_card", useUnmergedTree = true)
            .assertCountEquals(1)
        // 2. Disable Clear All Label
        composeTestRule.onAllNodesWithTag("disable_clear_all_label_card", useUnmergedTree = true)
            .assertCountEquals(1)
        // 3. Show SIM Card Carrier
        composeTestRule.onAllNodesWithTag("show_carrier_toggle", useUnmergedTree = true)
            .assertCountEquals(1)
        // 4. Divider Between Carrier & QQS Tiles
        composeTestRule.onAllNodesWithTag("show_carrier_divider_toggle", useUnmergedTree = true)
            .assertCountEquals(1)
        // 5. Replace Carrier Divider With Line
        composeTestRule.onAllNodesWithTag("carrier_divider_as_line_toggle", useUnmergedTree = true)
            .assertCountEquals(1)
        // 6. Hide Carrier in Expanded QS
        composeTestRule.onAllNodesWithTag("hide_carrier_in_expanded_card", useUnmergedTree = true)
            .assertCountEquals(1)

        // Items moved to Quick Settings Design must NOT exist in Quick Settings Tweaks
        composeTestRule.onAllNodesWithTag("footer_icon_background_card", useUnmergedTree = true)
            .assertCountEquals(0)
        composeTestRule.onAllNodesWithTag("footer_outer_spacing_toggle", useUnmergedTree = true)
            .assertCountEquals(0)
        composeTestRule.onAllNodesWithTag("qs_page_indicator_style_card", useUnmergedTree = true)
            .assertCountEquals(0)
        composeTestRule.onAllNodesWithTag("header_status_background_card", useUnmergedTree = true)
            .assertCountEquals(0)
        composeTestRule.onAllNodesWithTag("show_brightness_controls_background_card", useUnmergedTree = true)
            .assertCountEquals(0)
    }

    @Test
    fun `moved options appear in Quick Settings Design and are absent from Quick Settings Tweaks`() {
        composeTestRule.setContent {
            QuickPanelTheme(darkTheme = false) {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    QsDesignSection()
                }
            }
        }
        composeTestRule.waitForIdle()

        // 1. Footer Icon Backgrounds
        composeTestRule.onAllNodesWithTag("footer_icon_background_card", useUnmergedTree = true)
            .assertCountEquals(1)
        // 2. Outer 3dp Spacing Between Buttons
        composeTestRule.onAllNodesWithTag("footer_outer_spacing_toggle", useUnmergedTree = true)
            .assertCountEquals(1)
        // 3. QS Page Indicator Style
        composeTestRule.onAllNodesWithTag("qs_page_indicator_style_card", useUnmergedTree = true)
            .assertCountEquals(1)
        // 4. Header & Status Backgrounds
        composeTestRule.onAllNodesWithTag("header_status_background_card", useUnmergedTree = true)
            .assertCountEquals(1)
        // 5. Brightness Control Background
        composeTestRule.onAllNodesWithTag("show_brightness_controls_background_card", useUnmergedTree = true)
            .assertCountEquals(1)
        composeTestRule.onAllNodesWithText("Brightness Controls Background", useUnmergedTree = true)
            .assertCountEquals(1)

        // Items moved to Quick Settings Tweaks must NOT exist in Quick Settings Design
        composeTestRule.onAllNodesWithTag("enable_qqs_horizontal_scroll_card", useUnmergedTree = true)
            .assertCountEquals(0)
        composeTestRule.onAllNodesWithTag("disable_clear_all_label_card", useUnmergedTree = true)
            .assertCountEquals(0)
        composeTestRule.onAllNodesWithTag("show_carrier_toggle", useUnmergedTree = true)
            .assertCountEquals(0)
        composeTestRule.onAllNodesWithTag("carrier_divider_card", useUnmergedTree = true)
            .assertCountEquals(0)
        composeTestRule.onAllNodesWithTag("hide_carrier_in_expanded_card", useUnmergedTree = true)
            .assertCountEquals(0)
    }

    @Test
    fun `FavoriteFeatures categories match moved carrier options`() {
        assertEquals(CustomizeCategory.QS_TWEAKS, FavoriteFeature.DESIGN_SIM_CARRIER.category)
        assertEquals(CustomizeCategory.QS_TWEAKS, FavoriteFeature.DESIGN_CARRIER_DIVIDER.category)
    }

    @Test
    fun `Quick Settings Design Bento Hub routes cleanly across all 5 scoped sub-pages`() {
        composeTestRule.setContent {
            QuickPanelTheme(darkTheme = false) {
                CustomizeScreen()
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("category_btn_qs_design")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("qs_design_bento_grid").assertIsDisplayed()
        QsDesignSubPage.entries.forEach { page ->
            composeTestRule.onNodeWithTag(page.id).assertIsDisplayed()
        }

        // 1. QS/QQS Icons (6 items, basic tile shapes & outline only)
        composeTestRule.onNodeWithTag(QsDesignSubPage.QS_QQS_ICONS.id).performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodesWithText("QQS Icon Size", useUnmergedTree = true).assertCountEquals(1)
        composeTestRule.onAllNodesWithText("QQS Icon Quantity", useUnmergedTree = true).assertCountEquals(1)
        composeTestRule.onAllNodesWithTag("legacy_tile_shapes_support_card", useUnmergedTree = true).assertCountEquals(1)
        composeTestRule.onAllNodesWithTag("tile_shape_selection_card", useUnmergedTree = true).assertCountEquals(1)
        composeTestRule.onAllNodesWithTag("tile_outline_card", useUnmergedTree = true).assertCountEquals(1)
        composeTestRule.onAllNodesWithTag("qs_tile_gradient_card", useUnmergedTree = true).assertCountEquals(1)
        composeTestRule.onAllNodesWithTag("complication_tile_shape_selection_card", useUnmergedTree = true).assertCountEquals(0)
        composeTestRule.onAllNodesWithTag("complication_outline_card", useUnmergedTree = true).assertCountEquals(0)
        composeTestRule.onAllNodesWithTag("panel_top_rim_card", useUnmergedTree = true).assertCountEquals(0)

        composeTestRule.onNodeWithTag("back_to_categories_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("qs_design_bento_grid").assertIsDisplayed()

        // 2. QS/QQS Complications (4 items, complication shapes & outline only)
        composeTestRule.onNodeWithTag(QsDesignSubPage.QS_QQS_COMPLICATIONS.id).performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodesWithTag("qqs_complications_row_card", useUnmergedTree = true).assertCountEquals(1)
        composeTestRule.onAllNodesWithTag("complication_tile_shape_selection_card", useUnmergedTree = true).assertCountEquals(1)
        composeTestRule.onAllNodesWithTag("complication_arc_thickness_card", useUnmergedTree = true).assertCountEquals(1)
        composeTestRule.onAllNodesWithTag("complication_outline_card", useUnmergedTree = true).assertCountEquals(1)
        composeTestRule.onAllNodesWithTag("tile_shape_selection_card", useUnmergedTree = true).assertCountEquals(0)
        composeTestRule.onAllNodesWithTag("tile_outline_card", useUnmergedTree = true).assertCountEquals(0)

        composeTestRule.onNodeWithTag("back_to_categories_btn").performClick()
        composeTestRule.waitForIdle()

        // 3. QS (3 items)
        composeTestRule.onNodeWithTag(QsDesignSubPage.QS.id).performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodesWithTag("qs_page_indicator_style_card", useUnmergedTree = true).assertCountEquals(1)
        composeTestRule.onAllNodesWithTag("show_media_in_notif_container_card", useUnmergedTree = true).assertCountEquals(1)
        composeTestRule.onAllNodesWithText("Quick Settings Style", useUnmergedTree = true).assertCountEquals(1)
        composeTestRule.onAllNodesWithTag("clear_all_fab_card", useUnmergedTree = true).assertCountEquals(0)

        composeTestRule.onNodeWithTag("back_to_categories_btn").performClick()
        composeTestRule.waitForIdle()

        // 4. QQS (9 items, includes extracted Solid Monet Surface)
        composeTestRule.onNodeWithTag(QsDesignSubPage.QQS.id).performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodesWithTag("clear_all_fab_card", useUnmergedTree = true).assertCountEquals(1)
        composeTestRule.onAllNodesWithTag("custom_header_image_card", useUnmergedTree = true).assertCountEquals(1)
        composeTestRule.onAllNodesWithTag("header_monet_gradient_card", useUnmergedTree = true).assertCountEquals(1)
        composeTestRule.onAllNodesWithTag("solid_monet_surface_card", useUnmergedTree = true).assertCountEquals(1)
        composeTestRule.onAllNodesWithTag("header_status_background_card", useUnmergedTree = true).assertCountEquals(1)
        composeTestRule.onAllNodesWithTag("header_clock_design_card", useUnmergedTree = true).assertCountEquals(1)
        composeTestRule.onAllNodesWithTag("header_date_design_card", useUnmergedTree = true).assertCountEquals(1)
        composeTestRule.onAllNodesWithTag("footer_icon_background_card", useUnmergedTree = true).assertCountEquals(1)
        composeTestRule.onAllNodesWithTag("brightness_in_qqs_toggle", useUnmergedTree = true).assertCountEquals(1)
        composeTestRule.onAllNodesWithTag("element_colors_preference_card", useUnmergedTree = true).assertCountEquals(0)

        composeTestRule.onNodeWithTag("back_to_categories_btn").performClick()
        composeTestRule.waitForIdle()

        // 5. Overall (9 items)
        composeTestRule.onNodeWithTag(QsDesignSubPage.OVERALL.id)
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodesWithTag("element_colors_preference_card", useUnmergedTree = true).assertCountEquals(1)
        composeTestRule.onAllNodesWithTag("frosted_glass_panel_card", useUnmergedTree = true).assertCountEquals(1)
        composeTestRule.onAllNodesWithText("Progress Bar & Slider Style", useUnmergedTree = true).assertCountEquals(1)
        composeTestRule.onAllNodesWithTag("brightness_at_bottom_toggle", useUnmergedTree = true).assertCountEquals(1)
        composeTestRule.onAllNodesWithTag("brightness_gradient_toggle", useUnmergedTree = true).assertCountEquals(1)
        composeTestRule.onAllNodesWithTag("show_brightness_controls_background_card", useUnmergedTree = true).assertCountEquals(1)
        composeTestRule.onAllNodesWithTag("panel_global_corner_toggle", useUnmergedTree = true).assertCountEquals(1)
        composeTestRule.onAllNodesWithTag("panel_top_rim_card", useUnmergedTree = true).assertCountEquals(1)
        composeTestRule.onAllNodesWithTag("tile_top_rim_card", useUnmergedTree = true).assertCountEquals(1)
        composeTestRule.onAllNodesWithTag("solid_monet_surface_card", useUnmergedTree = true).assertCountEquals(0)

        // Back once -> Bento Hub; Back again -> Main Category Hub
        composeTestRule.onNodeWithTag("back_to_categories_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("qs_design_bento_grid").assertIsDisplayed()

        composeTestRule.onNodeWithTag("back_to_categories_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("category_btn_qs_design").assertIsDisplayed()
    }

    @Test
    fun `Quick Settings Tweaks Bento Hub routes cleanly across QQS, QS, and Overall sub-pages`() {
        composeTestRule.setContent {
            QuickPanelTheme(darkTheme = true) {
                CustomizeScreen()
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("category_btn_qs_tweaks")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("qs_tweaks_bento_grid").assertIsDisplayed()
        QsTweaksSubPage.entries.forEach { page ->
            composeTestRule.onNodeWithTag(page.id).assertIsDisplayed()
        }

        // 1. QQS (7 cards + folded minor toggles inside Drag Handle Length & Disable Clear All Background)
        composeTestRule.onNodeWithTag(QsTweaksSubPage.QQS.id).performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodesWithTag("qs_drag_handle_length_card", useUnmergedTree = true).assertCountEquals(1)
        composeTestRule.onAllNodesWithTag("hide_qqs_drag_handle_toggle", useUnmergedTree = true).assertCountEquals(1)
        composeTestRule.onAllNodesWithTag("move_collapse_to_qqs_footer_card", useUnmergedTree = true).assertCountEquals(1)
        composeTestRule.onAllNodesWithTag("disable_clear_all_bg_card", useUnmergedTree = true).assertCountEquals(1)
        composeTestRule.onAllNodesWithTag("disable_clear_all_label_card", useUnmergedTree = true).assertCountEquals(1)
        composeTestRule.onAllNodesWithTag("clear_all_fab_offset_card", useUnmergedTree = true).assertCountEquals(1)
        composeTestRule.onAllNodesWithText("Clear All FAB Button & Size", useUnmergedTree = true).assertCountEquals(1)
        composeTestRule.onAllNodesWithTag("show_carrier_card", useUnmergedTree = true).assertCountEquals(1)
        composeTestRule.onAllNodesWithTag("carrier_divider_card", useUnmergedTree = true).assertCountEquals(1)
        composeTestRule.onAllNodesWithTag("hide_qqs_empty_notif_labels_card", useUnmergedTree = true).assertCountEquals(1)
        composeTestRule.onAllNodesWithTag("qs_grid_density_card", useUnmergedTree = true).assertCountEquals(0)
        composeTestRule.onAllNodesWithTag("qs_tile_font_size_card", useUnmergedTree = true).assertCountEquals(0)

        composeTestRule.onNodeWithTag("back_to_categories_btn").performClick()
        composeTestRule.waitForIdle()

        // 2. QS (3 cards)
        composeTestRule.onNodeWithTag(QsTweaksSubPage.QS.id).performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodesWithTag("enable_qqs_horizontal_scroll_card", useUnmergedTree = true).assertCountEquals(1)
        composeTestRule.onAllNodesWithTag("hide_carrier_in_expanded_card", useUnmergedTree = true).assertCountEquals(1)
        composeTestRule.onAllNodesWithTag("qs_grid_density_card", useUnmergedTree = true).assertCountEquals(1)
        composeTestRule.onAllNodesWithTag("qs_drag_handle_length_card", useUnmergedTree = true).assertCountEquals(0)
        composeTestRule.onAllNodesWithTag("enable_panel_shadows_card", useUnmergedTree = true).assertCountEquals(0)

        composeTestRule.onNodeWithTag("back_to_categories_btn").performClick()
        composeTestRule.waitForIdle()

        // 3. Overall (9 cards + folded expanded QS toggles inside Tile Font Size & Date Position)
        composeTestRule.onNodeWithTag(QsTweaksSubPage.OVERALL.id).performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodesWithTag("qs_tile_font_size_card", useUnmergedTree = true).assertCountEquals(1)
        composeTestRule.onAllNodesWithTag("disable_labels_in_expanded_toggle", useUnmergedTree = true).assertCountEquals(1)
        composeTestRule.onAllNodesWithTag("date_position_card", useUnmergedTree = true).assertCountEquals(1)
        composeTestRule.onAllNodesWithTag("hide_date_in_expanded_toggle", useUnmergedTree = true).assertCountEquals(1)
        composeTestRule.onAllNodesWithTag("battery_percentage_location_card", useUnmergedTree = true).assertCountEquals(1)
        composeTestRule.onAllNodesWithTag("settings_icon_location_card", useUnmergedTree = true).assertCountEquals(1)
        composeTestRule.onAllNodesWithTag("edit_pencil_location_card", useUnmergedTree = true).assertCountEquals(1)
        composeTestRule.onAllNodesWithTag("enable_panel_shadows_card", useUnmergedTree = true).assertCountEquals(1)
        composeTestRule.onAllNodesWithTag("hide_brightness_percentage_card", useUnmergedTree = true).assertCountEquals(1)
        composeTestRule.onAllNodesWithTag("hide_brightness_icon_card", useUnmergedTree = true).assertCountEquals(1)
        composeTestRule.onAllNodesWithTag("show_brightness_plus_minus_card", useUnmergedTree = true).assertCountEquals(1)
        composeTestRule.onAllNodesWithTag("hide_carrier_in_expanded_card", useUnmergedTree = true).assertCountEquals(0)
    }

    @Test
    fun `Bento Hubs collapse cleanly into single column on narrow widths`() {
        composeTestRule.setContent {
            QuickPanelTheme(darkTheme = false) {
                Box(modifier = Modifier.width(260.dp).verticalScroll(rememberScrollState())) {
                    Column {
                        QsDesignBentoHub(onSelectSubPage = {})
                        QsTweaksBentoHub(onSelectSubPage = {})
                    }
                }
            }
        }
        composeTestRule.waitForIdle()

        QsDesignSubPage.entries.forEach { page ->
            composeTestRule.onAllNodesWithTag(page.id, useUnmergedTree = true).assertCountEquals(1)
        }
        QsTweaksSubPage.entries.forEach { page ->
            composeTestRule.onAllNodesWithTag(page.id, useUnmergedTree = true).assertCountEquals(1)
        }
    }
}
