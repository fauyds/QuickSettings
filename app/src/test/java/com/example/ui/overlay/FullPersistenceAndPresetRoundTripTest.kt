package com.example.ui.overlay

import android.content.Context
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.Wifi
import androidx.test.core.app.ApplicationProvider
import com.example.data.ComplicationCommandRepository
import com.example.data.ConfigBackupManager
import com.example.data.LayoutJsonBackupManager
import com.example.data.PanelPreferences
import com.example.data.TileCommandRepository
import com.example.model.AppLauncherShortcut
import com.example.model.BrightnessTileSliderStyle
import com.example.model.BundledComplicationFont
import com.example.model.COMP_APP_LAUNCHER_BASE_ID
import com.example.model.COMP_CHECKLIST_BASE_ID
import com.example.model.COMP_CLIPBOARD_SNIPPET_BASE_ID
import com.example.model.COMP_COUNTDOWN_BASE_ID
import com.example.model.COMP_EXPANDABLE_ROW_BASE_ID
import com.example.model.COMP_GOAL_PROGRESS_BASE_ID
import com.example.model.COMP_GRID_BASE_ID
import com.example.model.COMP_HABIT_COUNTER_BASE_ID
import com.example.model.COMP_NOTES_BASE_ID
import com.example.model.COMP_NOTIFICATION_RADAR_BASE_ID
import com.example.model.COMP_PHOTO_BASE_ID
import com.example.model.COMP_RANDOMIZER_BASE_ID
import com.example.model.COMP_TEXT_NAME_BASE_ID
import com.example.model.COMP_TILE_GRID_BASE_ID
import com.example.model.COMP_TILT_FLUID_BASE_ID
import com.example.model.COMP_TIMER_BASE_ID
import com.example.model.ComplicationGridLayoutMode
import com.example.model.ExpandableRowLayoutMode
import com.example.model.FolderCollapsedStyle
import com.example.model.FolderSpanCategory
import com.example.model.LargeTileCustomStyle
import com.example.model.LargeTileStylePreset
import com.example.model.Media4x1Config
import com.example.model.NotificationRadarFilterMode
import com.example.model.NotificationRadarMode
import com.example.model.NotificationRadarTapAction
import com.example.model.PhotoComplicationScaleType
import com.example.model.PhotoComplicationShape
import com.example.model.QqsGlobalTileSettings
import com.example.model.QsLandscapeLayoutConfig
import com.example.model.QsTileModel
import com.example.model.RandomizerMode
import com.example.model.TextComplicationAlignment
import com.example.model.TextComplicationBackgroundMode
import com.example.model.TextComplicationColorMode
import com.example.model.TextComplicationWeight
import com.example.model.TileCategory
import com.example.model.TileCornerStyle
import com.example.model.TileGridComplicationStyle
import com.example.model.TileGridPosition
import com.example.model.TileGridSpan
import com.example.model.TileInsideStyle
import com.example.model.TileState
import com.example.model.TiltFluidColorMode
import com.example.model.TiltFluidFillMode
import com.example.model.Volume2x2Variant
import com.example.system.ComplicationDataHub
import com.example.ui.shape.QsShapeManager
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class FullPersistenceAndPresetRoundTripTest {

    private lateinit var context: Context

    private val wifiTile = QsTileModel(
        id = "wifi",
        label = "Wi-Fi",
        subtitle = "Home",
        iconVector = Icons.Default.Wifi,
        state = TileState.ACTIVE,
        category = TileCategory.CONNECTIVITY
    )
    private val btTile = QsTileModel(
        id = "bluetooth",
        label = "Bluetooth",
        subtitle = "Ready",
        iconVector = Icons.Default.Bluetooth,
        state = TileState.INACTIVE,
        category = TileCategory.CONNECTIVITY
    )
    private val torchTile = QsTileModel(
        id = "flashlight",
        label = "Flashlight",
        subtitle = "Off",
        iconVector = Icons.Default.FlashlightOn,
        state = TileState.INACTIVE,
        category = TileCategory.SYSTEM
    )
    private val allTiles = listOf(wifiTile, btTile, torchTile)

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences(PanelPreferences.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences("quickpanel_complications_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        PanelPreferences.init(context, forceRefresh = true)
        ComplicationDataHub.init(context)
        QsShapeManager.init(context)
        ComplicationCommandRepository.init(context, forceRefresh = true)
        TileCommandRepository.init(context, forceRefresh = true)
    }

    @Test
    fun qqsGlobalTileSettings_roundTripsBatteryGaugeStyleAndInsideHeightScale() {
        val original = QqsGlobalTileSettings(
            enabledTileShapeId = "squircle",
            disabledTileShapeId = "pill",
            activeCornerDp = 18f,
            inactiveCornerDp = 12f,
            globalTileStyle = LargeTileCustomStyle(
                preset = LargeTileStylePreset.GLASS,
                customAccentArgb = 0xFF33AA55.toInt(),
                batteryGaugeStyleId = "capsule_segments",
                batteryInsideHeightScale = 1.45f,
                mediaLongStyleId = "split_containers",
                complicationSizeStyles = mapOf("wide" to "action_rail")
            )
        )

        val parsed = QqsGlobalTileSettings.fromJsonObject(original.toJsonObject())

        assertEquals("capsule_segments", parsed.globalTileStyle.batteryGaugeStyleId)
        assertEquals(1.45f, parsed.globalTileStyle.batteryInsideHeightScale ?: 0f, 0.001f)
        assertEquals("split_containers", parsed.globalTileStyle.mediaLongStyleId)
        assertEquals("action_rail", parsed.globalTileStyle.complicationSizeStyles["wide"])
    }

    @Test
    fun threeModes_positionsSpansAndZOrder_persistIndependentlyWithoutCrossModeOverwrite() {
        // Portrait QS
        PanelPreferences.setAdvancedTilePositions(context, mapOf("wifi" to TileGridPosition(0, 1, 2)))
        PanelPreferences.setTileCellSpan(context, "wifi", 2, 1)
        PanelPreferences.setAdvancedPageLayerOrders(context, mapOf(0 to listOf("flashlight", "wifi")))
        PanelPreferences.setAllTilesHidden(context, setOf("nfc"))

        // Portrait QQS
        PanelPreferences.setQqsCustomTileIds(context, listOf("bluetooth", "wifi"), markCustomEnabled = true)
        PanelPreferences.setQqsAdvancedTilePositions(context, mapOf("bluetooth" to TileGridPosition(0, 0, 0)))
        PanelPreferences.setQqsTileCellSpan(context, "bluetooth", 2, 1)
        PanelPreferences.setQqsPageLayerOrders(context, mapOf(0 to listOf("wifi", "bluetooth")))

        // Landscape QQS (historically stored in qsLandscapeLayout)
        PanelPreferences.setQsLandscapeLayout(
            context,
            QsLandscapeLayoutConfig(
                customLayoutEnabled = true,
                activeTileIds = listOf("flashlight", "bluetooth"),
                advancedTilePositions = mapOf("flashlight" to TileGridPosition(0, 3, 1)),
                tileCellSpans = mapOf("flashlight" to TileGridSpan(1, 2)),
                pageRowHeights = mapOf("0_0" to 84f),
                pageLayerOrders = mapOf(0 to listOf("bluetooth", "flashlight")),
                globalSettings = QqsGlobalTileSettings(
                    globalTileStyle = LargeTileCustomStyle(
                        batteryGaugeStyleId = "wave_fill",
                        batteryInsideHeightScale = 1.25f
                    )
                )
            )
        )

        // Resetting Portrait QS must NOT wipe Portrait QQS or Landscape QQS
        PanelPreferences.resetAdvancedTileLayout(context)
        assertTrue(PanelPreferences.advancedTilePositions.value.isEmpty())
        assertTrue(PanelPreferences.advancedPageLayerOrders.value.isEmpty())
        assertEquals(TileGridPosition(0, 0, 0), PanelPreferences.qqsAdvancedTilePositions.value["bluetooth"])
        assertEquals(listOf("wifi", "bluetooth"), PanelPreferences.qqsPageLayerOrders.value[0])
        assertEquals(listOf("bluetooth", "flashlight"), PanelPreferences.qsLandscapeLayout.value.pageLayerOrders[0])

        // Re-init from disk and verify Landscape QQS + Portrait QQS survived intact
        PanelPreferences.init(context, forceRefresh = true)
        assertEquals(listOf("wifi", "bluetooth"), PanelPreferences.qqsPageLayerOrders.value[0])
        assertEquals(listOf("bluetooth", "flashlight"), PanelPreferences.qsLandscapeLayout.value.pageLayerOrders[0])
        assertEquals("wave_fill", PanelPreferences.qsLandscapeLayout.value.globalSettings.globalTileStyle.batteryGaugeStyleId)
        assertEquals(1.25f, PanelPreferences.qsLandscapeLayout.value.globalSettings.globalTileStyle.batteryInsideHeightScale ?: 0f, 0.001f)
    }

    @Test
    fun fullStatePresetAndExportImport_roundTripAllModesAndAllComplicationTypes() {
        // 1. Configure all 3 modes distinctly
        PanelPreferences.setAdvancedTilePositions(context, mapOf("wifi" to TileGridPosition(0, 0, 1)))
        PanelPreferences.setTileCellSpan(context, "wifi", 2, 2)
        PanelPreferences.setAdvancedPageLayerOrders(context, mapOf(0 to listOf("wifi", "bluetooth", "flashlight")))
        PanelPreferences.setAllTilesHidden(context, setOf("location"))
        PanelPreferences.setBrightnessTileSliderStyle(context, BrightnessTileSliderStyle.GRADIENT_PILL)
        PanelPreferences.setVolumeTileSliderStyle(context, BrightnessTileSliderStyle.MINIMAL)
        PanelPreferences.setVolume2x2Variant(context, Volume2x2Variant.SOUND_MODES)
        PanelPreferences.setMedia4x1Config(context, Media4x1Config(hideArtwork = true, showPrevButton = true, showPlayPauseButton = true, showNextButton = false))
        PanelPreferences.setLargeTileCustomStyle(
            context,
            "comp_media_player",
            LargeTileCustomStyle(
                preset = LargeTileStylePreset.OUTLINE,
                mediaLongStyleId = "split_containers",
                complicationSizeStyles = mapOf("wide" to "action_rail"),
                batteryGaugeStyleId = "minimal_bar",
                batteryInsideHeightScale = 0.85f
            )
        )
        PanelPreferences.setTileCornerStyle(context, "wifi", TileCornerStyle(activeCornerDp = 14f, inactiveCornerDp = 8f, replaceXmlWithRounded = true))
        PanelPreferences.setTileInsideStyle(context, "wifi", TileInsideStyle(hideLabel = true, iconSizeDp = 28f))

        PanelPreferences.setQqsCustomTileIds(context, listOf("bluetooth", "flashlight"), markCustomEnabled = true)
        PanelPreferences.setQqsAdvancedTilePositions(context, mapOf("bluetooth" to TileGridPosition(0, 1, 0)))
        PanelPreferences.setQqsPageLayerOrders(context, mapOf(0 to listOf("flashlight", "bluetooth")))
        PanelPreferences.setQqsRowCount(context, 2)

        PanelPreferences.setQsLandscapeLayout(
            context,
            QsLandscapeLayoutConfig(
                customLayoutEnabled = true,
                activeTileIds = listOf("wifi", "flashlight"),
                advancedTilePositions = mapOf("wifi" to TileGridPosition(0, 2, 0)),
                tileCellSpans = mapOf("wifi" to TileGridSpan(2, 1)),
                pageRowHeights = mapOf("0_0" to 76f),
                pageLayerOrders = mapOf(0 to listOf("wifi", "flashlight")),
                brightnessTileSliderStyle = BrightnessTileSliderStyle.PILL,
                volumeTileSliderStyle = BrightnessTileSliderStyle.WAVY,
                media4x1Config = Media4x1Config(hideArtwork = false, showPrevButton = true, showPlayPauseButton = true, showNextButton = true)
            )
        )

        // 2. Configure EVERY complication type + side data
        ComplicationDataHub.setTileGridSlotCount(COMP_TILE_GRID_BASE_ID, 4)
        ComplicationDataHub.setTileGridSlotTile(COMP_TILE_GRID_BASE_ID, 0, "wifi")
        ComplicationDataHub.setTileGridStyle(COMP_TILE_GRID_BASE_ID, TileGridComplicationStyle.SQUARED_SLOTS_CIRCLE)

        ComplicationDataHub.setComplicationGridSlotComplication(COMP_GRID_BASE_ID, 0, COMP_NOTES_BASE_ID)
        ComplicationDataHub.setComplicationGridLayoutMode(COMP_GRID_BASE_ID, ComplicationGridLayoutMode.LIST)
        ComplicationDataHub.setComplicationGridSpacingDp(COMP_GRID_BASE_ID, 8)
        ComplicationDataHub.setComplicationGridShowBackgroundCard(COMP_GRID_BASE_ID, false)
        ComplicationDataHub.setComplicationGridShowListDividers(COMP_GRID_BASE_ID, true)

        ComplicationDataHub.updateEventCountdown("Launch", 1_900_000_000_000L, COMP_COUNTDOWN_BASE_ID)
        ComplicationDataHub.setTimerDuration(420_000L, COMP_TIMER_BASE_ID)
        ComplicationDataHub.updateNote(COMP_NOTES_BASE_ID, "Groceries", "Coffee & oat milk")
        ComplicationDataHub.updateChecklistTitle(COMP_CHECKLIST_BASE_ID, "Packing")
        ComplicationDataHub.addChecklistItem(COMP_CHECKLIST_BASE_ID, "Charger")
        ComplicationDataHub.setAppLauncherApps(
            COMP_APP_LAUNCHER_BASE_ID,
            listOf(AppLauncherShortcut(packageName = "com.example.demo", label = "Demo"))
        )
        ComplicationDataHub.updateHabitCounterConfig(COMP_HABIT_COUNTER_BASE_ID, "Water", 250, "ml")
        ComplicationDataHub.updateGoalProgressConfig(COMP_GOAL_PROGRESS_BASE_ID, "Steps", 10000, 500, "steps")
        ComplicationDataHub.setPhotoComplicationScaleType(COMP_PHOTO_BASE_ID, PhotoComplicationScaleType.FIT)
        ComplicationDataHub.setPhotoComplicationShape(COMP_PHOTO_BASE_ID, PhotoComplicationShape.PILL_CIRCLE)
        ComplicationDataHub.setPhotoComplicationTintAlpha(COMP_PHOTO_BASE_ID, 0.35f)
        ComplicationDataHub.setPhotoComplicationBorderOverlay(COMP_PHOTO_BASE_ID, true)

        ComplicationDataHub.setTextNameText(COMP_TEXT_NAME_BASE_ID, "Studio")
        ComplicationDataHub.setTextNameBundledFont(COMP_TEXT_NAME_BASE_ID, BundledComplicationFont.SPACE_GROTESK)
        ComplicationDataHub.setTextNameFontWeight(COMP_TEXT_NAME_BASE_ID, TextComplicationWeight.BOLD)
        ComplicationDataHub.setTextNameFontSizeSp(COMP_TEXT_NAME_BASE_ID, 22)
        ComplicationDataHub.setTextNameAlignment(COMP_TEXT_NAME_BASE_ID, TextComplicationAlignment.START)
        ComplicationDataHub.setTextNameColorMode(COMP_TEXT_NAME_BASE_ID, TextComplicationColorMode.CUSTOM)
        ComplicationDataHub.setTextNameCustomColor(COMP_TEXT_NAME_BASE_ID, 0xFFFF5500.toInt())
        ComplicationDataHub.setTextNameBackgroundMode(COMP_TEXT_NAME_BASE_ID, TextComplicationBackgroundMode.TRANSPARENT)

        ComplicationDataHub.updateClipboardSnippetConfig(COMP_CLIPBOARD_SNIPPET_BASE_ID) { cfg ->
            cfg.copy(
                title = "API Note",
                snippetText = "hello-world",
                maskPreview = true,
                iconId = "key",
                customAccentColorArgb = null,
                showToastOnCopy = false
            )
        }
        ComplicationDataHub.setExpandableRowLabel(COMP_EXPANDABLE_ROW_BASE_ID, "Controls")
        ComplicationDataHub.setExpandableRowLayoutMode(COMP_EXPANDABLE_ROW_BASE_ID, ExpandableRowLayoutMode.GRID)
        ComplicationDataHub.setExpandableRowGridColumns(COMP_EXPANDABLE_ROW_BASE_ID, 3)
        ComplicationDataHub.setExpandableRowAutoCollapseOnClose(COMP_EXPANDABLE_ROW_BASE_ID, false)
        ComplicationDataHub.setExpandableRowShowChevron(COMP_EXPANDABLE_ROW_BASE_ID, false)
        ComplicationDataHub.setExpandableRowShowItemCount(COMP_EXPANDABLE_ROW_BASE_ID, false)
        ComplicationDataHub.addExpandableRowItem(COMP_EXPANDABLE_ROW_BASE_ID, "wifi")
        ComplicationDataHub.addExpandableRowItem(COMP_EXPANDABLE_ROW_BASE_ID, "bluetooth")
        ComplicationDataHub.setExpandableRowStyleForSpan(
            COMP_EXPANDABLE_ROW_BASE_ID,
            FolderSpanCategory.LARGE,
            FolderCollapsedStyle.LARGE_PREVIEW_3X3
        )

        ComplicationDataHub.setRandomizerTitle(context, COMP_RANDOMIZER_BASE_ID, "Dice")
        ComplicationDataHub.setRandomizerMode(context, COMP_RANDOMIZER_BASE_ID, RandomizerMode.RANDOM_NUMBER)
        ComplicationDataHub.setRandomizerBounds(context, COMP_RANDOMIZER_BASE_ID, 1, 20)
        ComplicationDataHub.setRandomizerHaptic(context, COMP_RANDOMIZER_BASE_ID, false)

        ComplicationDataHub.setNotificationRadarTitle(context, COMP_NOTIFICATION_RADAR_BASE_ID, "Inbox")
        ComplicationDataHub.setNotificationRadarMode(context, COMP_NOTIFICATION_RADAR_BASE_ID, NotificationRadarMode.COMBINED)
        ComplicationDataHub.setNotificationRadarFilterMode(context, COMP_NOTIFICATION_RADAR_BASE_ID, NotificationRadarFilterMode.ALLOWLIST)
        ComplicationDataHub.setNotificationRadarFilteredPackages(context, COMP_NOTIFICATION_RADAR_BASE_ID, listOf("com.example.mail"))
        ComplicationDataHub.setNotificationRadarTapAction(context, COMP_NOTIFICATION_RADAR_BASE_ID, NotificationRadarTapAction.OPEN_SHADE)

        ComplicationDataHub.setTiltFluidFillMode(context, COMP_TILT_FLUID_BASE_ID, TiltFluidFillMode.CUSTOM)
        ComplicationDataHub.setTiltFluidCustomPercent(context, COMP_TILT_FLUID_BASE_ID, 67)
        ComplicationDataHub.setTiltFluidColorMode(context, COMP_TILT_FLUID_BASE_ID, TiltFluidColorMode.GRADIENT)
        ComplicationDataHub.setTiltFluidGradientColors(context, COMP_TILT_FLUID_BASE_ID, 0xFF00AAFF.toInt(), 0xFF003388.toInt())
        ComplicationDataHub.setTiltFluidSloshiness(context, COMP_TILT_FLUID_BASE_ID, 0.72f)
        ComplicationDataHub.setTiltFluidParticleSize(context, COMP_TILT_FLUID_BASE_ID, 0.44f)
        ComplicationDataHub.setTiltFluidShowOverlayLabel(context, COMP_TILT_FLUID_BASE_ID, false)
        ComplicationDataHub.setTiltFluidCustomLabel(context, COMP_TILT_FLUID_BASE_ID, "Wave")

        ComplicationDataHub.setNetworkScaleMbps(250)
        ComplicationDataHub.setLuxMaxScale(45_000f)
        context.getSharedPreferences("quickpanel_complications_prefs", Context.MODE_PRIVATE).edit()
            .putString("daily_notif_date_key", ComplicationDataHub.currentLocalDateKey())
            .putInt("daily_notif_count", 42)
            .commit()

        // 3. Save a FULL local preset
        val savedPreset = PanelPreferences.saveCustomLayoutPreset(
            context = context,
            name = "Full Snapshot",
            activeTiles = allTiles
        )

        // 4. Mutate LIVE state aggressively AFTER saving the preset
        PanelPreferences.setAdvancedPageLayerOrders(context, mapOf(0 to listOf("mutated")))
        PanelPreferences.setAllTilesHidden(context, emptySet())
        PanelPreferences.setBrightnessTileSliderStyle(context, BrightnessTileSliderStyle.MATERIAL_3)
        PanelPreferences.setQqsPageLayerOrders(context, emptyMap())
        PanelPreferences.resetQsLandscapeLayout(context)
        ComplicationDataHub.updateNote(COMP_NOTES_BASE_ID, "Mutated", "Overwritten")
        ComplicationDataHub.setTextNameText(COMP_TEXT_NAME_BASE_ID, "Changed")
        ComplicationDataHub.setRandomizerBounds(context, COMP_RANDOMIZER_BASE_ID, 1, 2)

        // 5. Verify exportSavedPresetJson exports the PRESET'S stored snapshot, NOT mutated live state!
        val exportedPresetJson = LayoutJsonBackupManager.exportSavedPresetJson(context, savedPreset)
        val parsedExport = LayoutJsonBackupManager.parseAndValidateLayoutJson(exportedPresetJson).getOrThrow()
        assertEquals(LayoutJsonBackupManager.CURRENT_SCHEMA_VERSION, parsedExport.schemaVersion)
        assertEquals(
            "Groceries",
            parsedExport.multiComplicationsJson?.optJSONObject("notes")?.optJSONObject(COMP_NOTES_BASE_ID)?.optString("title")
        )
        assertEquals(
            "Studio",
            parsedExport.multiComplicationsJson?.optJSONObject("textNames")?.optJSONObject(COMP_TEXT_NAME_BASE_ID)?.optString("text")
        )
        assertEquals(
            42,
            parsedExport.multiComplicationsJson?.optJSONObject("dailyNotificationCounter")?.optInt("count")
        )

        // 6. Wipe prefs and apply imported JSON -> verify full exact restoration
        context.getSharedPreferences(PanelPreferences.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences("quickpanel_complications_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        PanelPreferences.init(context, forceRefresh = true)

        LayoutJsonBackupManager.applyImportedLayout(
            context = context,
            parsed = parsedExport,
            currentActiveTiles = allTiles,
            currentInactiveTiles = emptyList()
        )

        // Verify all 3 modes & z-order
        assertEquals(listOf("wifi", "bluetooth", "flashlight"), PanelPreferences.advancedPageLayerOrders.value[0])
        assertEquals(setOf("location"), PanelPreferences.hiddenTileIds.value)
        assertEquals(BrightnessTileSliderStyle.GRADIENT_PILL, PanelPreferences.brightnessTileSliderStyle.value)
        assertEquals(BrightnessTileSliderStyle.MINIMAL, PanelPreferences.volumeTileSliderStyle.value)
        assertEquals(Volume2x2Variant.SOUND_MODES, PanelPreferences.volume2x2Variant.value)
        assertEquals("split_containers", PanelPreferences.largeTileStyles.value["comp_media_player"]?.mediaLongStyleId)
        assertEquals("action_rail", PanelPreferences.largeTileStyles.value["comp_media_player"]?.complicationSizeStyles?.get("wide"))
        assertEquals(listOf("flashlight", "bluetooth"), PanelPreferences.qqsPageLayerOrders.value[0])
        assertEquals(listOf("wifi", "flashlight"), PanelPreferences.qsLandscapeLayout.value.pageLayerOrders[0])
        assertEquals(BrightnessTileSliderStyle.PILL, PanelPreferences.qsLandscapeLayout.value.brightnessTileSliderStyle)

        // Verify complications
        val restoredNote = ComplicationDataHub.getNotesConfig(COMP_NOTES_BASE_ID)
        assertEquals("Groceries", restoredNote.title)
        assertEquals("Coffee & oat milk", restoredNote.body)
        val restoredText = ComplicationDataHub.getTextNameConfig(COMP_TEXT_NAME_BASE_ID)
        assertEquals("Studio", restoredText.text)
        assertEquals(TextComplicationColorMode.CUSTOM, restoredText.colorMode)
        assertEquals(0xFFFF5500.toInt(), restoredText.customColorArgb)
        val restoredFolder = ComplicationDataHub.getExpandableRowConfig(COMP_EXPANDABLE_ROW_BASE_ID)
        assertEquals("Controls", restoredFolder.label)
        assertEquals(ExpandableRowLayoutMode.GRID, restoredFolder.layoutMode)
        assertEquals(FolderCollapsedStyle.LARGE_PREVIEW_3X3, restoredFolder.styleForSpan(FolderSpanCategory.LARGE))
        val restoredRandomizer = ComplicationDataHub.getRandomizerConfig(COMP_RANDOMIZER_BASE_ID)
        assertEquals("Dice", restoredRandomizer.title)
        assertEquals(20, restoredRandomizer.maxValue)
        val restoredRadar = ComplicationDataHub.getNotificationRadarConfig(COMP_NOTIFICATION_RADAR_BASE_ID)
        assertEquals("Inbox", restoredRadar.title)
        assertEquals(listOf("com.example.mail"), restoredRadar.filterPackages)
        val restoredFluid = ComplicationDataHub.getTiltFluidConfig(COMP_TILT_FLUID_BASE_ID)
        assertEquals(67, restoredFluid.customFillPercent)
        assertEquals("Wave", restoredFluid.customLabel)
        assertEquals(
            42,
            context.getSharedPreferences("quickpanel_complications_prefs", Context.MODE_PRIVATE).getInt("daily_notif_count", 0)
        )
    }

    @Test
    fun legacyV1Json_migratesRemovedStyles_preservesOmittedModes_andNeverFabricatesLandscape() {
        // Seed existing QQS & Landscape QQS so we can prove legacy preset does NOT wipe them
        PanelPreferences.setQqsCustomTileIds(context, listOf("wifi"), markCustomEnabled = true)
        PanelPreferences.setQqsPageLayerOrders(context, mapOf(0 to listOf("wifi")))
        val existingLandscape = QsLandscapeLayoutConfig(
            customLayoutEnabled = true,
            activeTileIds = listOf("flashlight"),
            pageLayerOrders = mapOf(0 to listOf("flashlight"))
        )
        PanelPreferences.setQsLandscapeLayout(context, existingLandscape)

        val legacyV1 = JSONObject().apply {
            put("schemaVersion", 1)
            put("type", LayoutJsonBackupManager.LAYOUT_FILE_TYPE)
            put("layoutName", "Old V1 Backup")
            put("futureUnknownTopLevelField", "safe-to-ignore")
            put("layout", JSONObject().apply {
                put("activeTileIds", JSONArray(listOf("wifi", "bluetooth")))
                put("globalSettings", JSONObject().apply {
                    put("removed_legacy_toggle_xyz", true)
                    put("advanced_tile_spacing_dp", 12.0)
                })
                put("complicationStyling", JSONObject().apply {
                    put("brightnessTileSliderStyleId", BrightnessTileSliderStyle.PILL.id)
                })
                put("unknownNestedFutureField", 123)
            })
            put("multiComplications", JSONObject().apply {
                put("expandableRows", JSONObject().apply {
                    put(COMP_EXPANDABLE_ROW_BASE_ID, JSONObject().apply {
                        put("label", "Legacy Folder")
                        put("itemTileIds", JSONArray(listOf("wifi")))
                        put("stylesBySpan", JSONObject().apply {
                            put("compact", "compact_mini_grid_arrow")
                            put("large", "large_grid_2x2_footer")
                        })
                    })
                })
                put("clipboardSnippets", JSONObject().apply {
                    put(COMP_CLIPBOARD_SNIPPET_BASE_ID, JSONObject().apply {
                        put("title", "Quick Copy")
                        put("snippetText", "")
                    })
                })
            })
        }

        val parsed = LayoutJsonBackupManager.parseAndValidateLayoutJson(legacyV1.toString()).getOrThrow()
        assertFalse(parsed.isNewerSchemaWarning)
        // Must NOT fabricate landscapeQsLayout when absent
        assertNull(parsed.preset.landscapeQsLayout)

        val folderStyles = parsed.multiComplicationsJson!!
            .getJSONObject("expandableRows")
            .getJSONObject(COMP_EXPANDABLE_ROW_BASE_ID)
            .getJSONObject("stylesBySpan")
        assertEquals("compact_mini_grid_2x2", folderStyles.getString("compact"))
        assertEquals("large_preview_only", folderStyles.getString("large"))

        LayoutJsonBackupManager.applyImportedLayout(
            context = context,
            parsed = parsed,
            currentActiveTiles = allTiles,
            currentInactiveTiles = emptyList()
        )

        // Valid unrelated fields applied
        assertEquals(BrightnessTileSliderStyle.PILL, PanelPreferences.brightnessTileSliderStyle.value)
        // Omitted modes preserved instead of wiped
        assertEquals(listOf("wifi"), PanelPreferences.qqsPageLayerOrders.value[0])
        assertEquals(existingLandscape.pageLayerOrders, PanelPreferences.qsLandscapeLayout.value.pageLayerOrders)
        // Legacy empty clipboard title migrated
        assertEquals("Clipboard", ComplicationDataHub.getClipboardSnippetConfig(COMP_CLIPBOARD_SNIPPET_BASE_ID).title)
        // Migrated folder style loaded cleanly
        val loadedFolder = ComplicationDataHub.getExpandableRowConfig(COMP_EXPANDABLE_ROW_BASE_ID)
        assertEquals(FolderCollapsedStyle.COMPACT_MINI_GRID_2X2, loadedFolder.styleForSpan(FolderSpanCategory.COMPACT))
        assertEquals(FolderCollapsedStyle.LARGE_PREVIEW_ONLY, loadedFolder.styleForSpan(FolderSpanCategory.LARGE))
    }

    @Test
    fun configBackupManagerV3_fullRoundTripRestoresZOrderAndAllPrefs() = runBlocking {
        PanelPreferences.setAdvancedPageLayerOrders(context, mapOf(0 to listOf("flashlight", "wifi")))
        PanelPreferences.setQqsPageLayerOrders(context, mapOf(0 to listOf("bluetooth", "wifi")))
        PanelPreferences.setQsLandscapePageLayerOrders(context, mapOf(0 to listOf("wifi", "flashlight")))
        context.getSharedPreferences("quickpanel_complications_prefs", Context.MODE_PRIVATE).edit()
            .putString("daily_notif_date_key", ComplicationDataHub.currentLocalDateKey())
            .putInt("daily_notif_count", 19)
            .commit()

        val backupJson = ConfigBackupManager.exportFullBackupJson(context)
        val root = JSONObject(backupJson)
        assertEquals(3, root.getInt("backup_version"))

        // Wipe everything
        context.getSharedPreferences(PanelPreferences.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences("quickpanel_complications_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        PanelPreferences.init(context, forceRefresh = true)

        val imported = ConfigBackupManager.importFullBackupJson(context, backupJson)
        assertTrue(imported)
        assertNotNull(PanelPreferences.advancedPageLayerOrders.value[0])
        assertEquals(listOf("flashlight", "wifi"), PanelPreferences.advancedPageLayerOrders.value[0])
        assertEquals(listOf("bluetooth", "wifi"), PanelPreferences.qqsPageLayerOrders.value[0])
        assertEquals(listOf("wifi", "flashlight"), PanelPreferences.qsLandscapeLayout.value.pageLayerOrders[0])
        assertEquals(
            19,
            context.getSharedPreferences("quickpanel_complications_prefs", Context.MODE_PRIVATE).getInt("daily_notif_count", 0)
        )
    }

    @Test
    fun qqsComplicationSettings_independentFromPortraitQsAndLandscape_roundTrip() {
        // Portrait QS complication settings
        PanelPreferences.setBrightnessTileSliderStyle(context, BrightnessTileSliderStyle.GRADIENT_PILL)
        PanelPreferences.setVolumeTileSliderStyle(context, BrightnessTileSliderStyle.WAVY)
        PanelPreferences.setVolume2x2Variant(context, Volume2x2Variant.SOUND_MODES)
        PanelPreferences.setMedia4x1Config(
            context,
            Media4x1Config(hideArtwork = true, showPrevButton = false, showPlayPauseButton = true, showNextButton = true)
        )
        PanelPreferences.setBatteryComplicationCornerDp(context, 14f)
        PanelPreferences.setComplicationTileShapeId(context, "squircle")
        PanelPreferences.setInactiveComplicationTileShapeId(context, "hexagon")
        PanelPreferences.setComplicationOutlineEnabled(context, true)
        PanelPreferences.setComplicationArcThicknessDp(context, 6f)

        // Portrait QQS complication settings — completely different values
        PanelPreferences.setQqsBrightnessTileSliderStyle(context, BrightnessTileSliderStyle.MINIMAL)
        PanelPreferences.setQqsVolumeTileSliderStyle(context, BrightnessTileSliderStyle.PILL)
        PanelPreferences.setQqsVolume2x2Variant(context, Volume2x2Variant.SLIDER_STEPPER)
        PanelPreferences.setQqsMedia4x1Config(
            context,
            Media4x1Config(hideArtwork = false, showPrevButton = true, showPlayPauseButton = true, showNextButton = false)
        )
        PanelPreferences.setQqsBatteryComplicationCornerDp(context, 18f)
        PanelPreferences.setQqsComplicationTileShapeId(context, "clover")
        PanelPreferences.setQqsInactiveComplicationTileShapeId(context, "pill")
        PanelPreferences.setQqsComplicationOutlineEnabled(context, false)
        PanelPreferences.setQqsComplicationArcThicknessDp(context, 3f)

        // Landscape QQS complication settings — third distinct set
        PanelPreferences.setQsLandscapeBrightnessTileSliderStyle(context, BrightnessTileSliderStyle.PILL)
        PanelPreferences.setQsLandscapeVolumeTileSliderStyle(context, BrightnessTileSliderStyle.MATERIAL_3)
        PanelPreferences.setQsLandscapeVolume2x2Variant(context, Volume2x2Variant.SOUND_MODES)
        PanelPreferences.setQsLandscapeBatteryComplicationCornerDp(context, 20f)
        PanelPreferences.setQsLandscapeComplicationTileShapeId(context, "diamond")
        PanelPreferences.setQsLandscapeComplicationOutlineEnabled(context, true)

        // Verify Portrait QS was NOT overwritten by QQS or Landscape
        assertEquals(BrightnessTileSliderStyle.GRADIENT_PILL, PanelPreferences.brightnessTileSliderStyle.value)
        assertEquals(BrightnessTileSliderStyle.WAVY, PanelPreferences.volumeTileSliderStyle.value)
        assertEquals(Volume2x2Variant.SOUND_MODES, PanelPreferences.volume2x2Variant.value)
        assertTrue(PanelPreferences.media4x1Config.value.hideArtwork)
        assertEquals(14f, PanelPreferences.batteryComplicationCornerDp.value, 0.01f)
        assertEquals("squircle", PanelPreferences.complicationTileShapeId.value)
        assertEquals("hexagon", PanelPreferences.inactiveComplicationTileShapeId.value)
        assertTrue(PanelPreferences.complicationOutlineEnabled.value)
        assertEquals(6f, PanelPreferences.complicationArcThicknessDp.value, 0.01f)

        // Verify Portrait QQS kept its own values
        val qqs = PanelPreferences.qqsGlobalTileSettings.value
        assertEquals(BrightnessTileSliderStyle.MINIMAL, qqs.brightnessTileSliderStyle)
        assertEquals(BrightnessTileSliderStyle.PILL, qqs.volumeTileSliderStyle)
        assertEquals(Volume2x2Variant.SLIDER_STEPPER, qqs.volume2x2Variant)
        assertFalse(qqs.media4x1Config.hideArtwork)
        assertFalse(qqs.media4x1Config.showNextButton)
        assertEquals(18f, qqs.batteryComplicationCornerDp, 0.01f)
        assertEquals("clover", qqs.complicationTileShapeId)
        assertEquals("pill", qqs.inactiveComplicationTileShapeId)
        assertFalse(qqs.complicationOutlineEnabled)
        assertEquals(3f, qqs.complicationArcThicknessDp, 0.01f)

        // Verify Landscape QQS kept its own values
        val land = PanelPreferences.qsLandscapeLayout.value
        assertEquals(BrightnessTileSliderStyle.PILL, land.brightnessTileSliderStyle)
        assertEquals(BrightnessTileSliderStyle.MATERIAL_3, land.volumeTileSliderStyle)
        assertEquals(20f, land.batteryComplicationCornerDp, 0.01f)
        assertEquals("diamond", land.complicationTileShapeId)
        assertTrue(land.complicationOutlineEnabled)

        // Reload from SharedPreferences and re-verify
        PanelPreferences.init(context, forceRefresh = true)
        assertEquals(BrightnessTileSliderStyle.GRADIENT_PILL, PanelPreferences.brightnessTileSliderStyle.value)
        assertEquals(BrightnessTileSliderStyle.MINIMAL, PanelPreferences.qqsGlobalTileSettings.value.brightnessTileSliderStyle)
        assertEquals(BrightnessTileSliderStyle.PILL, PanelPreferences.qsLandscapeLayout.value.brightnessTileSliderStyle)
        assertEquals(18f, PanelPreferences.qqsGlobalTileSettings.value.batteryComplicationCornerDp, 0.01f)
        assertEquals("clover", PanelPreferences.qqsGlobalTileSettings.value.complicationTileShapeId)
        assertEquals(3f, PanelPreferences.qqsGlobalTileSettings.value.complicationArcThicknessDp, 0.01f)

        // Export JSON -> wipe -> import JSON -> verify all 3 modes restored cleanly
        val savedPreset = PanelPreferences.saveCustomLayoutPreset(context, "Decoupled Comps", allTiles)
        val exported = LayoutJsonBackupManager.exportSavedPresetJson(context, savedPreset)
        val parsed = LayoutJsonBackupManager.parseAndValidateLayoutJson(exported).getOrThrow()

        context.getSharedPreferences(PanelPreferences.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
        PanelPreferences.init(context, forceRefresh = true)

        LayoutJsonBackupManager.applyImportedLayout(
            context = context,
            parsed = parsed,
            currentActiveTiles = allTiles,
            currentInactiveTiles = emptyList()
        )

        assertEquals(BrightnessTileSliderStyle.GRADIENT_PILL, PanelPreferences.brightnessTileSliderStyle.value)
        assertEquals(BrightnessTileSliderStyle.MINIMAL, PanelPreferences.qqsGlobalTileSettings.value.brightnessTileSliderStyle)
        assertEquals(BrightnessTileSliderStyle.PILL, PanelPreferences.qqsGlobalTileSettings.value.volumeTileSliderStyle)
        assertEquals(18f, PanelPreferences.qqsGlobalTileSettings.value.batteryComplicationCornerDp, 0.01f)
        assertEquals("clover", PanelPreferences.qqsGlobalTileSettings.value.complicationTileShapeId)
        assertEquals("pill", PanelPreferences.qqsGlobalTileSettings.value.inactiveComplicationTileShapeId)
        assertFalse(PanelPreferences.qqsGlobalTileSettings.value.complicationOutlineEnabled)
        assertEquals(3f, PanelPreferences.qqsGlobalTileSettings.value.complicationArcThicknessDp, 0.01f)
        assertEquals(BrightnessTileSliderStyle.PILL, PanelPreferences.qsLandscapeLayout.value.brightnessTileSliderStyle)
    }
}
