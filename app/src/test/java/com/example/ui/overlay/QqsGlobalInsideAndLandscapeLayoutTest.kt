package com.example.ui.overlay

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasParent
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.test.core.app.ApplicationProvider
import com.example.data.PanelPreferences
import com.example.model.LargeTileCustomStyle
import com.example.model.LargeTileStylePreset
import com.example.model.QsGridLayout
import com.example.model.QsTileModel
import com.example.model.TileCategory
import com.example.model.TileGridPosition
import com.example.model.TileGridSpan
import com.example.model.TileIconBgStyle
import com.example.model.TileInsideIconPosition
import com.example.model.TileInsideLabelPosition
import com.example.model.TileInsideStyle
import com.example.model.TileState
import com.example.model.resolveLandscapeQsActiveAndInactiveTiles
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h840dp-xxhdpi")
class QqsGlobalInsideAndLandscapeLayoutTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        PanelPreferences.init(context, forceRefresh = true)
        PanelPreferences.setExperimentalAdvancedEditMode(context, true)
        PanelPreferences.resetAllQqsGlobalSettings(context)
        PanelPreferences.resetQsLandscapeLayout(context)
        PanelPreferences.resetQqsAdvancedLayout(context)
        PanelPreferences.resetAdvancedTileLayout(context)
        PanelPreferences.resetAllTileInsideStyles(context)
        PanelPreferences.resetAllQqsTileInsideStyles(context)
        PanelPreferences.resetAllTileCustomShapes(context)
        PanelPreferences.resetAllQqsTileCustomShapes(context)
        PanelPreferences.resetAllLargeTileStyles(context)
        PanelPreferences.resetAllQqsLargeTileStyles(context)
        PanelPreferences.setTileLabelsInside(context, false)
        PanelPreferences.setTileSubtitlesInside(context, false)
        PanelPreferences.setTileIconBgEnabled(context, false)
        PanelPreferences.setTileInsideIconPosition(context, TileInsideIconPosition.CENTER)
        PanelPreferences.setTileInsideIconOffsetPaddingDp(context, TileInsideStyle.DEFAULT_OFFSET_PADDING_DP)
        PanelPreferences.setTileInsideLabelOffsetPaddingDp(context, TileInsideStyle.DEFAULT_OFFSET_PADDING_DP)
        PanelPreferences.setAdvancedTileSpacingDp(context, 10f)
        PanelPreferences.setGlobalTileStyle(context, LargeTileCustomStyle())
    }

    @Test
    fun qqsGlobalSettingsAreIndependentFromQsAndPersistAcrossReinit() {
        // Configure QS globals
        PanelPreferences.setGlobalTileStyle(context, LargeTileCustomStyle(preset = LargeTileStylePreset.GLASS))
        PanelPreferences.setTileLabelsInside(context, false)
        PanelPreferences.setTileIconBgEnabled(context, false)
        PanelPreferences.setTileInsideIconPosition(context, TileInsideIconPosition.TOP_START)

        // Configure QQS globals differently
        PanelPreferences.updateQqsGlobalTileSettings(context) { cur ->
            cur.copy(
                replaceCustomXmlWithRoundedShape = true,
                activeCornerDp = 12f,
                globalTileStyle = LargeTileCustomStyle(preset = LargeTileStylePreset.TONAL),
                tileOutlineEnabled = true,
                iconPosition = TileInsideIconPosition.BOTTOM_END,
                iconBgEnabled = true,
                iconBgStyle = TileIconBgStyle.FILLED,
                labelsInside = true,
                subtitlesInside = true,
                labelPosition = TileInsideLabelPosition.TOP_CENTER,
                iconSizeDp = 28f,
                iconSizeCustomized = true,
                labelSizeSp = 13f,
                iconOffsetPaddingDp = 8f,
                labelOffsetPaddingDp = 6f
            )
        }

        // Verify QS globals were NOT mutated
        assertEquals(LargeTileStylePreset.GLASS, PanelPreferences.globalTileStyle.value.preset)
        assertFalse(PanelPreferences.tileLabelsInside.value)
        assertFalse(PanelPreferences.tileIconBgEnabled.value)
        assertEquals(TileInsideIconPosition.TOP_START, PanelPreferences.tileInsideIconPosition.value)

        // Verify QQS globals persisted across full re-init
        PanelPreferences.init(context, forceRefresh = true)
        val restored = PanelPreferences.qqsGlobalTileSettings.value
        assertTrue(restored.replaceCustomXmlWithRoundedShape)
        assertEquals(12f, restored.activeCornerDp, 0.01f)
        assertEquals(LargeTileStylePreset.TONAL, restored.globalTileStyle.preset)
        assertTrue(restored.tileOutlineEnabled)
        assertEquals(TileInsideIconPosition.BOTTOM_END, restored.iconPosition)
        assertTrue(restored.iconBgEnabled)
        assertEquals(TileIconBgStyle.FILLED, restored.iconBgStyle)
        assertTrue(restored.labelsInside)
        assertTrue(restored.subtitlesInside)
        assertEquals(TileInsideLabelPosition.TOP_CENTER, restored.labelPosition)
        assertEquals(28f, restored.iconSizeDp, 0.01f)
        assertTrue(restored.iconSizeCustomized)
        assertEquals(13f, restored.labelSizeSp, 0.01f)
        assertEquals(8f, restored.iconOffsetPaddingDp, 0.01f)
        assertEquals(6f, restored.labelOffsetPaddingDp, 0.01f)

        // Resetting QQS global Inside does not reset QS globals or QQS Style
        PanelPreferences.resetQqsGlobalInsideSettings(context)
        assertFalse(PanelPreferences.qqsGlobalTileSettings.value.labelsInside)
        assertEquals(LargeTileStylePreset.TONAL, PanelPreferences.qqsGlobalTileSettings.value.globalTileStyle.preset)
        assertEquals(LargeTileStylePreset.GLASS, PanelPreferences.globalTileStyle.value.preset)
    }

    @Test
    fun globalTilePopupSeparatesQsAndQqsScopesInUi() {
        composeTestRule.setContent {
            MaterialTheme {
                GlobalTileInsideStylePopup(
                    activePageCount = 2,
                    initialIsQqs = true,
                    onDismiss = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("global_scope_selector").assertIsDisplayed()
        composeTestRule.onNodeWithTag("global_scope_qs").assertIsDisplayed()
        composeTestRule.onNodeWithTag("global_scope_qqs").assertIsDisplayed()

        // Switch to Inside tab while in QQS scope, open Labels category, and toggle Inside Labels -> only QQS changes
        composeTestRule.onNodeWithTag("global_tile_tab_inside").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("global_inside_cat_labels").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("per_tile_labels_inside_toggle").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        assertTrue(PanelPreferences.qqsGlobalTileSettings.value.labelsInside)
        assertFalse(PanelPreferences.tileLabelsInside.value)

        // Switch scope to QS and verify QS global is still false
        composeTestRule.onNodeWithTag("global_scope_qs").performClick()
        composeTestRule.waitForIdle()
        assertFalse(PanelPreferences.tileLabelsInside.value)
        assertTrue(PanelPreferences.qqsGlobalTileSettings.value.labelsInside)
    }

    @Test
    fun qqsTileRendersInsideLabelsAndSubtitlesFromQqsGlobalAndPerTileSettings() {
        val wifiTile = QsTileModel(
            id = "wifi",
            label = "Wi-Fi",
            subtitle = "Home5G",
            iconVector = Icons.Default.Wifi,
            state = TileState.ACTIVE,
            category = TileCategory.CONNECTIVITY,
            isVisible = true
        )

        // Enable QQS global inside labels & subtitles, keep QS defaults OFF
        PanelPreferences.updateQqsGlobalTileSettings(context) {
            it.copy(
                labelsInside = true,
                subtitlesInside = true,
                iconBgEnabled = true,
                iconPosition = TileInsideIconPosition.TOP_CENTER,
                labelPosition = TileInsideLabelPosition.BOTTOM_CENTER
            )
        }
        PanelPreferences.setTileLabelsInside(context, false)
        PanelPreferences.setTileSubtitlesInside(context, false)

        composeTestRule.setContent {
            MaterialTheme {
                CompositionLocalProvider(
                    LocalUseQqsTileStyling provides true,
                    LocalForceHideTileOutsideLabels provides true
                ) {
                    CircularQsTile(
                        tile = wifiTile,
                        morphProgress = 0f,
                        tileWidth = 96.dp,
                        tileHeightOverride = 72.dp,
                        customShapeWidth = 96.dp,
                        customShapeHeight = 72.dp,
                        isInteractive = false
                    )
                }
            }
        }

        // QQS tile renders inside label & subtitle even at morphProgress = 0f and LocalForceHideTileOutsideLabels = true
        composeTestRule.onNodeWithText("Wi-Fi").assertIsDisplayed()
        composeTestRule.onNodeWithText("Home5G").assertIsDisplayed()

        // Per-tile QQS Inside override can hide label on this QQS tile without changing QS
        PanelPreferences.setQqsTileInsideStyle(
            context = context,
            tileId = "wifi",
            style = TileInsideStyle(hideLabel = true)
        )
        composeTestRule.waitForIdle()
        assertEquals(0, composeTestRule.onAllNodesWithText("Wi-Fi").fetchSemanticsNodes().size)
        assertTrue(PanelPreferences.tileInsideStyles.value["wifi"] == null)
    }

    @Test
    fun landscapeQsLayoutIsIndependentFromPortraitAndPersists() {
        // Configure Portrait QS layout
        PanelPreferences.setTileCellSpan(context, "wifi", 2, 1)
        PanelPreferences.setAdvancedAdditionalRows(context, 1)
        PanelPreferences.setAdvancedTilePositions(
            context,
            mapOf("wifi" to TileGridPosition(pageIndex = 0, col = 0, row = 0))
        )
        PanelPreferences.setAdvancedRowHeightsDp(context, pageIndex = 0, rowIndices = listOf(0), heightDp = 110f)

        // Configure Landscape QS layout differently
        PanelPreferences.setQsLandscapeActiveTileIds(context, listOf("dnd", "airplane", "battery", "rotation"))
        PanelPreferences.setQsLandscapeTileCellSpan(context, "dnd", 2, 2)
        PanelPreferences.setQsLandscapeAdditionalRows(context, 2)
        PanelPreferences.setQsLandscapeAdvancedTilePositions(
            context,
            mapOf("dnd" to TileGridPosition(pageIndex = 0, col = 1, row = 0))
        )
        PanelPreferences.setQsLandscapeRowHeightsDp(context, pageIndex = 0, rowIndices = listOf(0), heightDp = 82f)

        // Verify Portrait QS was completely untouched
        assertEquals(TileGridSpan(2, 1), PanelPreferences.tileCellSpans.value["wifi"])
        assertTrue(PanelPreferences.tileCellSpans.value["dnd"] == null)
        assertEquals(1, PanelPreferences.advancedAdditionalRows.value)
        assertEquals(TileGridPosition(0, 0, 0), PanelPreferences.advancedTilePositions.value["wifi"])
        assertEquals(110f, PanelPreferences.advancedPageRowHeights.value[PanelPreferences.advancedRowHeightKey(0, 0)] ?: 0f, 0.01f)

        // Verify Landscape QS persisted across full re-init
        PanelPreferences.init(context, forceRefresh = true)
        val land = PanelPreferences.qsLandscapeLayout.value
        assertTrue(land.customLayoutEnabled)
        assertEquals(listOf("dnd", "airplane", "battery", "rotation"), land.activeTileIds)
        assertEquals(TileGridSpan(2, 2), land.tileCellSpans["dnd"])
        assertEquals(2, land.additionalRows)
        assertEquals(TileGridPosition(0, 1, 0), land.advancedTilePositions["dnd"])
        assertEquals(82f, land.pageRowHeights[PanelPreferences.advancedRowHeightKey(0, 0)] ?: 0f, 0.01f)

        // Verify helper resolves landscape active/inactive pools accurately
        val wifiTile = QsTileModel(id = "wifi", label = "Wi-Fi", subtitle = "", state = TileState.ACTIVE, category = TileCategory.CONNECTIVITY, isVisible = true)
        val dndTile = QsTileModel(id = "dnd", label = "DND", subtitle = "", state = TileState.INACTIVE, category = TileCategory.SYSTEM, isVisible = false)
        val airplaneTile = QsTileModel(id = "airplane", label = "Airplane", subtitle = "", state = TileState.INACTIVE, category = TileCategory.CONNECTIVITY, isVisible = false)
        val (resolvedActive, resolvedInactive) = resolveLandscapeQsActiveAndInactiveTiles(
            allKnownTiles = listOf(wifiTile, dndTile, airplaneTile),
            portraitActiveTiles = listOf(wifiTile),
            portraitInactiveTiles = listOf(dndTile, airplaneTile),
            landscapeLayout = land
        )
        assertEquals(listOf("dnd", "airplane"), resolvedActive.map { it.id })
        assertEquals(listOf("wifi"), resolvedInactive.map { it.id })
    }

    @Test
    fun qqsGridControlsStripHasNoOrientationToggleAndUpdatesUnifiedQqs() {
        PanelPreferences.setQqsTileSize(context, 50)
        PanelPreferences.setQqsTileCount(context, 4)
        PanelPreferences.setQqsRowCount(context, 1)

        composeTestRule.setContent {
            MaterialTheme {
                var rows by remember { mutableStateOf(PanelPreferences.qqsRowCount.value) }
                QqsGridControlsStrip(
                    qqsRowCount = rows,
                    onRowsChange = { next ->
                        rows = next
                        PanelPreferences.setQqsRowCount(context, next)
                    }
                )
            }
        }

        // Portrait/Landscape orientation toggle must NOT exist in QQS controls
        assertEquals(0, composeTestRule.onAllNodesWithTag("edit_studio_qqs_orient_selector").fetchSemanticsNodes().size)
        assertEquals(0, composeTestRule.onAllNodesWithTag("edit_studio_qqs_orient_portrait").fetchSemanticsNodes().size)
        assertEquals(0, composeTestRule.onAllNodesWithTag("edit_studio_qqs_orient_landscape").fetchSemanticsNodes().size)

        composeTestRule.onNode(hasParent(hasTestTag("qqs_editor_size_value")) and hasText("50")).assertExists()
        composeTestRule.onNode(hasParent(hasTestTag("qqs_editor_count_value")) and hasText("4")).assertExists()

        composeTestRule.onNodeWithTag("qqs_editor_size_inc").performClick()
        composeTestRule.onNodeWithTag("qqs_editor_count_inc").performClick()
        composeTestRule.waitForIdle()
        assertEquals(52, PanelPreferences.qqsTileSize.value)
        assertEquals(5, PanelPreferences.qqsTileCount.value)
    }

    @Test
    @Config(sdk = [34], qualifiers = "w840dp-h411dp-land-xxhdpi")
    fun landscapeEditStudioAutomaticallyEditsLandscapeQsWithoutSwitchingButtons() {
        val wifiTile = QsTileModel(
            id = "wifi",
            label = "Wi-Fi",
            subtitle = "",
            iconVector = Icons.Default.Wifi,
            state = TileState.ACTIVE,
            category = TileCategory.CONNECTIVITY,
            isVisible = true
        )
        val btTile = QsTileModel(
            id = "bluetooth",
            label = "Bluetooth",
            subtitle = "",
            iconVector = Icons.Default.Bluetooth,
            state = TileState.INACTIVE,
            category = TileCategory.CONNECTIVITY,
            isVisible = true
        )
        val flashTile = QsTileModel(
            id = "flashlight",
            label = "Flashlight",
            subtitle = "",
            iconVector = Icons.Default.FlashlightOn,
            state = TileState.INACTIVE,
            category = TileCategory.SYSTEM,
            isVisible = false
        )

        // Pre-configure Landscape QS to have only Bluetooth active (different from Portrait which has Wi-Fi + Bluetooth)
        PanelPreferences.setQsLandscapeActiveTileIds(context, listOf("bluetooth"))
        var portraitUpdatedCalls = 0

        composeTestRule.setContent {
            MaterialTheme {
                val scrollState = rememberScrollState()
                Column(modifier = Modifier.verticalScroll(scrollState)) {
                    EditModeTileStudio(
                        activeTiles = listOf(wifiTile, btTile),
                        inactiveTiles = listOf(flashTile),
                        gridLayout = QsGridLayout.GRID_4X2,
                        editScrollState = scrollState,
                        onTilesUpdated = { _, _ -> portraitUpdatedCalls++ },
                        onDone = {}
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        // No Portrait/Landscape switch button and no QS/QQS mode switcher in landscape mode
        assertEquals(0, composeTestRule.onAllNodesWithTag("edit_studio_mode_switcher").fetchSemanticsNodes().size)
        assertEquals(0, composeTestRule.onAllNodesWithTag("edit_studio_qqs_orient_selector").fetchSemanticsNodes().size)

        // Landscape active tile (Bluetooth) is in the active grid, while Portrait-only Wi-Fi is NOT in the active grid
        assertEquals(1, composeTestRule.onAllNodesWithTag("tile_resize_handle_bluetooth").fetchSemanticsNodes().size)
        assertEquals(0, composeTestRule.onAllNodesWithTag("tile_resize_handle_wifi").fetchSemanticsNodes().size)

        // Tap Flashlight in available tiles -> adds to Landscape QS ONLY without mutating Portrait QS
        composeTestRule.onNodeWithText("Flashlight").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        assertEquals(listOf("bluetooth", "flashlight"), PanelPreferences.qsLandscapeLayout.value.activeTileIds)
        assertEquals(0, portraitUpdatedCalls)
    }

    @Test
    fun qqsIconPaddingVisiblyInsetsIconAndUnclampedSpacingPersists() {
        var iconPaddingDp by mutableStateOf(0f)
        var iconPosition by mutableStateOf(TileInsideIconPosition.TOP_START)
        var measuredTopLeftX = 0f
        var measuredTopLeftY = 0f
        var measuredWidthDp = 0f

        composeTestRule.setContent {
            val density = LocalDensity.current
            MaterialTheme {
                Box(modifier = Modifier.size(48.dp)) {
                    TileInsideIconAndLabelLayout(
                        showInsideLabel = false,
                        iconPosition = iconPosition,
                        labelPosition = TileInsideLabelPosition.BOTTOM_CENTER,
                        iconPadding = iconPaddingDp.dp,
                        labelPadding = 6.dp,
                        labelText = "",
                        labelFontSize = 11.sp,
                        labelFontWeight = androidx.compose.ui.text.font.FontWeight.Medium,
                        labelColor = Color.White,
                        iconSlot = {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .onGloballyPositioned { coords ->
                                        val rect = coords.boundsInRoot()
                                        with(density) {
                                            measuredTopLeftX = rect.left.toDp().value
                                            measuredTopLeftY = rect.top.toDp().value
                                            measuredWidthDp = rect.width.toDp().value
                                        }
                                    }
                            )
                        }
                    )
                }
            }
        }

        composeTestRule.waitForIdle()
        val initialX = measuredTopLeftX
        val initialY = measuredTopLeftY

        iconPaddingDp = 12f
        composeTestRule.waitForIdle()
        assertTrue(
            "Expected iconPadding=12dp to shift TOP_START icon inset further right & down (was $initialX,$initialY, now $measuredTopLeftX,$measuredTopLeftY)",
            measuredTopLeftX > initialX + 6f && measuredTopLeftY > initialY + 6f
        )

        // Centered icon scales down proportionally when padding grows large inside compact 48dp QQS tile
        iconPosition = TileInsideIconPosition.CENTER
        iconPaddingDp = 6f
        composeTestRule.waitForIdle()
        val widthAtDefaultPad = measuredWidthDp

        iconPaddingDp = 16f
        composeTestRule.waitForIdle()
        assertTrue(
            "Expected centered icon to scale smaller when padding increases to 16dp (was $widthAtDefaultPad, now $measuredWidthDp)",
            measuredWidthDp < widthAtDefaultPad - 4f
        )

        // Verify QQS tileSpacingDp accepts full 0..20dp range without 4..8dp clamp across re-init
        PanelPreferences.updateQqsGlobalTileSettings(context) { it.copy(tileSpacingDp = 16f, iconOffsetPaddingDp = 14f) }
        PanelPreferences.init(context, forceRefresh = true)
        assertEquals(16f, PanelPreferences.qqsGlobalTileSettings.value.tileSpacingDp, 0.01f)
        assertEquals(14f, PanelPreferences.qqsGlobalTileSettings.value.iconOffsetPaddingDp, 0.01f)
    }

    @Test
    fun syncOnlyStylesCopiesQsStylesToQqsWithoutOverwritingQqsLayout() {
        // Configure QS visual styles
        PanelPreferences.setGlobalTileStyle(context, LargeTileCustomStyle(preset = LargeTileStylePreset.GLASS))
        PanelPreferences.setGlobalTileActiveCornerDp(context, 14f)
        PanelPreferences.setAdvancedTileSpacingDp(context, 15f)
        PanelPreferences.setTileLabelsInside(context, true)
        PanelPreferences.setTileInsideIconOffsetPaddingDp(context, 11f)
        PanelPreferences.setTileCustomShapeId(context, "wifi", "circle")
        PanelPreferences.setTileInsideStyle(context, "wifi", TileInsideStyle(hideLabel = true, iconSizeDp = 26f))
        PanelPreferences.setLargeTileCustomStyle(context, "wifi", LargeTileCustomStyle(preset = LargeTileStylePreset.TONAL))

        // Configure distinct QQS layout that MUST be preserved
        val qqsOrder = listOf("flashlight", "bluetooth", "dnd", "wifi")
        val qqsSpans = mapOf("flashlight" to TileGridSpan(2, 1))
        val qqsPositions = mapOf("flashlight" to TileGridPosition(0, 0, 0))
        PanelPreferences.setQqsTileSize(context, 56)
        PanelPreferences.setQqsTileCount(context, 5)
        PanelPreferences.setQqsRowCount(context, 2)
        PanelPreferences.setQqsCustomTileIds(context, qqsOrder, markCustomEnabled = true)
        PanelPreferences.setQqsTileCellSpansBatch(context, qqsSpans)
        PanelPreferences.setQqsAdvancedTilePositions(context, qqsPositions)

        composeTestRule.setContent {
            MaterialTheme {
                GlobalTileInsideStylePopup(
                    activePageCount = 2,
                    initialIsQqs = true,
                    onDismiss = {}
                )
            }
        }

        // Verify "Disable Separation" toggle and old "Sync Only Styles" label do not exist
        assertEquals(0, composeTestRule.onAllNodesWithTag("qqs_disable_global_separation_toggle").fetchSemanticsNodes().size)
        assertEquals(0, composeTestRule.onAllNodesWithText("Disable Separation").fetchSemanticsNodes().size)
        assertEquals(0, composeTestRule.onAllNodesWithText("Sync Only Styles").fetchSemanticsNodes().size)

        // Click "Sync Style" -> prompts user to choose QS to QQS or QQS to QS
        composeTestRule.onNodeWithTag("global_sync_style_btn").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("sync_style_direction_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("sync_style_qs_to_qqs_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("sync_style_qqs_to_qs_btn").assertIsDisplayed()

        // Choose QS to QQS
        composeTestRule.onNodeWithTag("sync_style_qs_to_qqs_btn").performClick()
        composeTestRule.waitForIdle()
        assertEquals(0, composeTestRule.onAllNodesWithTag("sync_style_direction_dialog").fetchSemanticsNodes().size)

        // Visual styles synced to QQS
        val syncedQqs = PanelPreferences.qqsGlobalTileSettings.value
        assertEquals(LargeTileStylePreset.GLASS, syncedQqs.globalTileStyle.preset)
        assertEquals(14f, syncedQqs.activeCornerDp, 0.01f)
        assertEquals(15f, syncedQqs.tileSpacingDp, 0.01f)
        assertTrue(syncedQqs.labelsInside)
        assertEquals(11f, syncedQqs.iconOffsetPaddingDp, 0.01f)
        assertEquals("circle", PanelPreferences.qqsTileCustomShapes.value["wifi"])
        assertEquals(26f, PanelPreferences.qqsTileInsideStyles.value["wifi"]?.iconSizeDp ?: 0f, 0.01f)
        assertTrue(PanelPreferences.qqsTileInsideStyles.value["wifi"]?.hideLabel == true)
        assertEquals(LargeTileStylePreset.TONAL, PanelPreferences.qqsLargeTileStyles.value["wifi"]?.preset)

        // QQS layout preserved untouched
        assertEquals(56, PanelPreferences.qqsTileSize.value)
        assertEquals(5, PanelPreferences.qqsTileCount.value)
        assertEquals(2, PanelPreferences.qqsRowCount.value)
        assertEquals(qqsOrder, PanelPreferences.qqsCustomTileIds.value)
        assertEquals(qqsSpans, PanelPreferences.qqsTileCellSpans.value)
        assertEquals(qqsPositions, PanelPreferences.qqsAdvancedTilePositions.value)
    }

    @Test
    fun syncStyleFromEditMenuPromptsAndCopiesQqsStylesToQsWithoutOverwritingQsLayout() {
        val wifiTile = QsTileModel(
            id = "wifi",
            label = "Wi-Fi",
            subtitle = "Home5G",
            iconVector = Icons.Default.Wifi,
            state = TileState.ACTIVE,
            category = TileCategory.CONNECTIVITY,
            isVisible = true
        )
        val btTile = QsTileModel(
            id = "bluetooth",
            label = "Bluetooth",
            subtitle = "",
            iconVector = Icons.Default.Bluetooth,
            state = TileState.INACTIVE,
            category = TileCategory.CONNECTIVITY,
            isVisible = true
        )

        // Distinct QS layout & styles that must be preserved / overwritten appropriately
        val qsSpans = mapOf("wifi" to TileGridSpan(2, 1))
        val qsPositions = mapOf("wifi" to TileGridPosition(0, 0, 0))
        PanelPreferences.setTileCellSpansBatch(context, qsSpans)
        PanelPreferences.setAdvancedTilePositions(context, qsPositions)
        PanelPreferences.setGlobalTileStyle(context, LargeTileCustomStyle(preset = LargeTileStylePreset.DEFAULT))
        PanelPreferences.setTileLabelsInside(context, false)

        // Distinct QQS visual styles to copy to QS
        PanelPreferences.updateQqsGlobalTileSettings(context) { cur ->
            cur.copy(
                globalTileStyle = LargeTileCustomStyle(preset = LargeTileStylePreset.TONAL),
                activeCornerDp = 10f,
                tileSpacingDp = 18f,
                labelsInside = true,
                iconOffsetPaddingDp = 13f
            )
        }
        PanelPreferences.setQqsTileInsideStyle(
            context,
            "wifi",
            TileInsideStyle(hideLabel = true, iconSizeDp = 24f)
        )
        PanelPreferences.setQqsLargeTileCustomStyle(
            context,
            "wifi",
            LargeTileCustomStyle(preset = LargeTileStylePreset.OUTLINE)
        )

        composeTestRule.setContent {
            MaterialTheme {
                val scrollState = rememberScrollState()
                Column(modifier = Modifier.verticalScroll(scrollState)) {
                    EditModeTileStudio(
                        activeTiles = listOf(wifiTile, btTile),
                        inactiveTiles = emptyList(),
                        gridLayout = QsGridLayout.GRID_4X2,
                        editScrollState = scrollState,
                        onTilesUpdated = { _, _ -> },
                        onDone = {}
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        // Open '+' menu in EditModeTileStudio and click "Sync Style"
        composeTestRule.onNodeWithTag("edit_studio_plus_menu_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals(0, composeTestRule.onAllNodesWithText("Sync Only Styles").fetchSemanticsNodes().size)
        composeTestRule.onNodeWithTag("edit_studio_menu_sync_styles_button").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()

        // Direction prompt appears -> choose QQS to QS
        composeTestRule.onNodeWithTag("sync_style_direction_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("sync_style_qqs_to_qs_btn").performClick()
        composeTestRule.waitForIdle()
        assertEquals(0, composeTestRule.onAllNodesWithTag("sync_style_direction_dialog").fetchSemanticsNodes().size)

        // Verify QQS styles were copied onto QS
        assertEquals(LargeTileStylePreset.TONAL, PanelPreferences.globalTileStyle.value.preset)
        assertEquals(10f, PanelPreferences.globalTileActiveCornerDp.value, 0.01f)
        assertEquals(18f, PanelPreferences.advancedTileSpacingDp.value, 0.01f)
        assertTrue(PanelPreferences.tileLabelsInside.value)
        assertEquals(13f, PanelPreferences.tileInsideIconOffsetPaddingDp.value, 0.01f)
        assertEquals(24f, PanelPreferences.tileInsideStyles.value["wifi"]?.iconSizeDp ?: 0f, 0.01f)
        assertTrue(PanelPreferences.tileInsideStyles.value["wifi"]?.hideLabel == true)
        assertEquals(LargeTileStylePreset.OUTLINE, PanelPreferences.largeTileStyles.value["wifi"]?.preset)

        // Verify QS layout untouched
        assertEquals(qsSpans, PanelPreferences.tileCellSpans.value)
        assertEquals(qsPositions, PanelPreferences.advancedTilePositions.value)
    }
}

