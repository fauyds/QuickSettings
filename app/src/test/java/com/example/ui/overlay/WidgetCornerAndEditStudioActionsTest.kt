package com.example.ui.overlay

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.data.PanelPreferences
import com.example.model.BrightnessTileSliderStyle
import com.example.model.LargeTileCustomStyle
import com.example.model.LargeTileStylePreset
import com.example.model.QsGridLayout
import com.example.model.QsTileModel
import com.example.model.TileCategory
import com.example.model.TileCornerStyle
import com.example.model.TileState
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.QuickPanelTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
class WidgetCornerAndEditStudioActionsTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("panel_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        PanelPreferences.init(context)
        PanelPreferences.setExperimentalAdvancedEditMode(context, true)
    }

    @After
    fun tearDown() {
        PanelPreferences.resetAdvancedTileLayout(context)
        PanelPreferences.resetAllTileCornerStyles(context)
        PanelPreferences.setGlobalTileActiveCornerDp(context, 22.0f)
        PanelPreferences.setExperimentalAdvancedEditMode(context, false)
    }

    @Test
    fun widgetCornerRadius_supportsLargerMaxUpTo100dp() {
        assertTrue(PanelPreferences.MAX_TILE_CORNER_DP >= 100f)

        val widgetTile = QsTileModel(
            id = "appwidget_7",
            label = "Weather Widget",
            subtitle = "Weather",
            state = TileState.INACTIVE,
            category = TileCategory.WIDGET,
            iconVector = Icons.Default.Widgets
        )

        PanelPreferences.setGlobalTileActiveCornerDp(context, 84f)
        assertEquals(84f, PanelPreferences.globalTileActiveCornerDp.value, 0.01f)

        val largeCornerStyle = TileCornerStyle(
            activeCornerDp = 88f,
            inactiveCornerDp = 72f,
            replaceXmlWithRounded = true
        )
        PanelPreferences.setTileCornerStyle(context, widgetTile.id, largeCornerStyle)
        assertEquals(88f, PanelPreferences.tileCornerStyles.value[widgetTile.id]?.activeCornerDp ?: 0f, 0.01f)
        assertEquals(
            88f,
            resolveEffectiveTileCornerDp(
                isActive = true,
                perTileCornerStyle = largeCornerStyle,
                globalActiveCornerDp = 22f,
                globalInactiveCornerDp = 22f
            ),
            0.01f
        )

        composeRule.setContent {
            QuickPanelTheme {
                CompositionLocalProvider(LocalIsDarkTheme provides false) {
                    UnifiedTileCustomizePopup(
                        tile = widgetTile,
                        colSpan = 4,
                        rowSpan = 2,
                        currentPerTileShapeId = null,
                        globalShapeId = "circle",
                        currentLargeStyle = null,
                        currentCornerStyle = largeCornerStyle,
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
                        onDismiss = {}
                    )
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("unified_tile_cat_style_corners").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertTrue(composeRule.onAllNodesWithText("88 dp").fetchSemanticsNodes().size >= 2)
        composeRule.onNodeWithTag("large_tile_corner_active_corner_slider").assertIsDisplayed()
    }

    @Test
    fun editModeTileStudio_deletesAppWidgetFromAvailableSection() {
        val activeTile = QsTileModel(
            id = "wifi",
            label = "Wi-Fi",
            subtitle = "Home",
            state = TileState.ACTIVE,
            category = TileCategory.CONNECTIVITY
        )
        val widgetTile = QsTileModel(
            id = "appwidget_42",
            label = "Clock Widget",
            subtitle = "Clock",
            state = TileState.INACTIVE,
            category = TileCategory.WIDGET,
            isVisible = false,
            iconVector = Icons.Default.Widgets
        )
        var latestActive: List<QsTileModel>? = null
        var latestInactive: List<QsTileModel>? = null

        composeRule.setContent {
            QuickPanelTheme {
                CompositionLocalProvider(LocalIsDarkTheme provides false) {
                    val scrollState = rememberScrollState()
                    Box(modifier = Modifier.verticalScroll(scrollState)) {
                        EditModeTileStudio(
                            activeTiles = listOf(activeTile),
                            inactiveTiles = listOf(widgetTile),
                            gridLayout = QsGridLayout.GRID_4X3,
                            editScrollState = scrollState,
                            onTilesUpdated = { nextActive, nextInactive ->
                                latestActive = nextActive
                                latestInactive = nextInactive
                            },
                            onDone = {}
                        )
                    }
                }
            }
        }

        composeRule.waitForIdle()
        val deleteBtn = composeRule.onNodeWithTag("available_delete_widget_appwidget_42")
        deleteBtn.performScrollTo()
        deleteBtn.assertIsDisplayed().performClick()

        composeRule.waitForIdle()
        assertFalse(latestInactive?.any { it.id == "appwidget_42" } ?: true)
        assertFalse(latestActive?.any { it.id == "appwidget_42" } ?: true)
        assertTrue(
            composeRule.onAllNodesWithTag("available_delete_widget_appwidget_42")
                .fetchSemanticsNodes()
                .isEmpty()
        )
    }

    @Test
    fun editModeTileStudio_headerResetPlusAndDoneButtonsAreCloselySpaced() {
        val activeTile = QsTileModel(
            id = "wifi",
            label = "Wi-Fi",
            subtitle = "Home",
            state = TileState.ACTIVE,
            category = TileCategory.CONNECTIVITY
        )

        composeRule.setContent {
            QuickPanelTheme {
                CompositionLocalProvider(LocalIsDarkTheme provides false) {
                    val scrollState = rememberScrollState()
                    EditModeTileStudio(
                        activeTiles = listOf(activeTile),
                        inactiveTiles = emptyList(),
                        gridLayout = QsGridLayout.GRID_4X3,
                        editScrollState = scrollState,
                        onTilesUpdated = { _, _ -> },
                        onDone = {}
                    )
                }
            }
        }

        composeRule.waitForIdle()
        val resetBounds = composeRule.onNodeWithTag("edit_studio_reset_layout_button")
            .assertIsDisplayed()
            .getUnclippedBoundsInRoot()
        val plusBounds = composeRule.onNodeWithTag("edit_studio_plus_menu_button")
            .assertIsDisplayed()
            .getUnclippedBoundsInRoot()
        val doneBounds = composeRule.onNodeWithTag("inline_done_button")
            .assertIsDisplayed()
            .getUnclippedBoundsInRoot()

        val resetToPlusGap = plusBounds.left - resetBounds.right
        val plusToDoneGap = doneBounds.left - plusBounds.right
        assertTrue("Expected reset-to-plus visual gap <= 8.dp, was $resetToPlusGap", resetToPlusGap in 2.dp..8.dp)
        assertTrue("Expected plus-to-done visual gap <= 8.dp, was $plusToDoneGap", plusToDoneGap in 2.dp..8.dp)
    }

    @Test
    fun unifiedTileCustomizePopup_oneByOneTileExposesPresetsCategoryAndAppliesReset() {
        val wifiTile = QsTileModel(
            id = "wifi",
            label = "Wi-Fi",
            subtitle = "Home",
            state = TileState.ACTIVE,
            category = TileCategory.CONNECTIVITY
        )
        var latestStyle: LargeTileCustomStyle? = null

        composeRule.setContent {
            QuickPanelTheme {
                CompositionLocalProvider(LocalIsDarkTheme provides false) {
                    var styleState by remember { mutableStateOf<LargeTileCustomStyle?>(null) }
                    UnifiedTileCustomizePopup(
                        tile = wifiTile,
                        colSpan = 1,
                        rowSpan = 1,
                        currentPerTileShapeId = null,
                        globalShapeId = "circle",
                        currentLargeStyle = styleState,
                        currentCornerStyle = null,
                        currentInsideStyle = null,
                        currentBrightnessSliderStyle = BrightnessTileSliderStyle.MATERIAL_3,
                        globalReplaceXmlWithRounded = false,
                        globalActiveCornerDp = 22f,
                        globalInactiveCornerDp = 22f,
                        onSelectShape = {},
                        onLargeStyleChange = { next ->
                            styleState = next
                            latestStyle = next
                        },
                        onCornerStyleChange = {},
                        onInsideStyleChange = {},
                        onSelectBrightnessSliderStyle = {},
                        onDismiss = {}
                    )
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("unified_tile_tab_shape").assertIsDisplayed()
        composeRule.onNodeWithTag("unified_tile_tab_style").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("unified_tile_cat_preset").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("large_tile_preset_glass").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        assertEquals(LargeTileStylePreset.GLASS, latestStyle?.preset)
        composeRule.onNodeWithTag("unified_tile_customize_edited_badge").assertIsDisplayed()

        composeRule.onNodeWithTag("unified_tile_customize_reset_btn").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertNull(latestStyle)
        assertTrue(
            composeRule.onAllNodesWithTag("unified_tile_customize_edited_badge")
                .fetchSemanticsNodes()
                .isEmpty()
        )
    }
}
