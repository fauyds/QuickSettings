package com.example.ui.overlay

import android.content.Context
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.data.BatteryIndicatorCategory
import com.example.data.BatteryIndicatorStyle
import com.example.model.AppLauncherComplicationConfig
import com.example.model.AppLauncherShortcut
import com.example.model.COMP_APP_LAUNCHER_BASE_ID
import com.example.model.COMP_CHECKLIST_BASE_ID
import com.example.model.COMP_COUNTDOWN_BASE_ID
import com.example.model.COMP_GOAL_PROGRESS_BASE_ID
import com.example.model.COMP_HABIT_COUNTER_BASE_ID
import com.example.model.COMP_NOTES_BASE_ID
import com.example.model.COMP_TILE_GRID_BASE_ID
import com.example.model.ComplicationLayoutStyle
import com.example.model.ComplicationSizeBucket
import com.example.model.GoalProgressComplicationConfig
import com.example.model.HabitCounterComplicationConfig
import com.example.model.LargeTileCustomStyle
import com.example.model.MULTI_INSTANCE_COMPLICATION_BASE_IDS
import com.example.model.QsTileModel
import com.example.model.ResolvedVisualizerConfig
import com.example.model.TileCategory
import com.example.model.TileGridComplicationConfig
import com.example.model.TileGridComplicationStyle
import com.example.model.TileState
import com.example.model.complicationBaseId
import com.example.model.complicationInstanceNumber
import com.example.model.isComplicationInstanceId
import com.example.model.isMultiInstanceSupportedComplication
import com.example.model.isTileGrid4SlotComplicationId
import com.example.model.nextComplicationInstanceId
import com.example.model.resolveBatteryComplicationIndicatorStyle
import com.example.ui.customizer.TabbedBatteryStyleChooser
import com.example.system.ComplicationDataHub
import com.example.system.ComplicationMicroWindowType
import com.example.system.EventCountdownState
import com.example.system.StopwatchComplicationState
import com.example.system.TimerComplicationState
import com.example.ui.theme.QuickPanelTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MultiInstanceComplicationsAndTileGridTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun multiInstanceIdHelpers_generateUniqueIdsAndResolveBase() {
        assertEquals(COMP_COUNTDOWN_BASE_ID, complicationBaseId("comp_countdown__inst_3"))
        assertEquals(COMP_TILE_GRID_BASE_ID, complicationBaseId("comp_tile_grid__inst_1"))
        assertTrue(isComplicationInstanceId("comp_countdown__inst_2"))
        assertFalse(isComplicationInstanceId("comp_countdown"))
        assertEquals(2, complicationInstanceNumber("comp_countdown__inst_2"))
        assertNull(complicationInstanceNumber("comp_countdown"))
        assertTrue(isMultiInstanceSupportedComplication("comp_countdown"))
        assertTrue(isMultiInstanceSupportedComplication("comp_countdown__inst_5"))
        assertTrue(isTileGrid4SlotComplicationId("comp_tile_grid"))
        assertTrue(isTileGrid4SlotComplicationId("comp_tile_grid__inst_2"))

        val first = nextComplicationInstanceId(COMP_COUNTDOWN_BASE_ID, setOf("comp_countdown"))
        assertEquals("comp_countdown__inst_1", first)
        val second = nextComplicationInstanceId(
            COMP_COUNTDOWN_BASE_ID,
            setOf("comp_countdown", "comp_countdown__inst_1")
        )
        assertEquals("comp_countdown__inst_2", second)
    }

    @Test
    fun dayCounterMultiInstances_persistIndependentlyWithoutCollision() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        ComplicationDataHub.init(context)

        val now = System.currentTimeMillis()
        val targetBase = now + 5L * 86_400_000L
        val targetInst1 = now + 20L * 86_400_000L
        val targetInst2 = now + 45L * 86_400_000L

        ComplicationDataHub.updateEventCountdown("Launch Day", targetBase, "comp_countdown")
        ComplicationDataHub.updateEventCountdown("Vacation", targetInst1, "comp_countdown__inst_1")
        ComplicationDataHub.updateEventCountdown("Marathon", targetInst2, "comp_countdown__inst_2")

        val snap = ComplicationDataHub.snapshot.value
        assertEquals("Launch Day", snap.countdownFor("comp_countdown").eventName)
        assertEquals("Vacation", snap.countdownFor("comp_countdown__inst_1").eventName)
        assertEquals("Marathon", snap.countdownFor("comp_countdown__inst_2").eventName)
        assertEquals(targetBase, snap.countdownFor("comp_countdown").targetEpochMs)
        assertEquals(targetInst1, snap.countdownFor("comp_countdown__inst_1").targetEpochMs)
        assertEquals(targetInst2, snap.countdownFor("comp_countdown__inst_2").targetEpochMs)

        // Delete instance 1 and ensure base + instance 2 remain untouched
        ComplicationDataHub.deleteComplicationInstanceData("comp_countdown__inst_1")
        val afterDelete = ComplicationDataHub.snapshot.value
        assertEquals("Launch Day", afterDelete.countdownFor("comp_countdown").eventName)
        assertEquals("Marathon", afterDelete.countdownFor("comp_countdown__inst_2").eventName)
        assertFalse(afterDelete.countdownInstances.containsKey("comp_countdown__inst_1"))
    }

    @Test
    fun tileGrid4SlotInstances_persistSlotsAndCountsIndependently() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        ComplicationDataHub.init(context)

        ComplicationDataHub.setTileGridSlotCount("comp_tile_grid", 3)
        ComplicationDataHub.setTileGridSlotTile("comp_tile_grid", 0, "wifi")
        ComplicationDataHub.setTileGridSlotTile("comp_tile_grid", 1, "bluetooth")

        ComplicationDataHub.setTileGridSlotCount("comp_tile_grid__inst_1", 2)
        ComplicationDataHub.setTileGridSlotTile("comp_tile_grid__inst_1", 0, "torch")
        ComplicationDataHub.setTileGridSlotTile("comp_tile_grid__inst_1", 1, "dnd")

        val snap = ComplicationDataHub.snapshot.value
        val cfg0 = snap.tileGridConfigFor("comp_tile_grid")
        val cfg1 = snap.tileGridConfigFor("comp_tile_grid__inst_1")

        assertEquals(3, cfg0.normalizedSlotCount)
        assertEquals("wifi", cfg0.slotTileIdAt(0))
        assertEquals("bluetooth", cfg0.slotTileIdAt(1))
        assertNull(cfg0.slotTileIdAt(2))
        assertEquals(2, cfg0.assignedActiveCount)

        assertEquals(2, cfg1.normalizedSlotCount)
        assertEquals("torch", cfg1.slotTileIdAt(0))
        assertEquals("dnd", cfg1.slotTileIdAt(1))
        assertEquals(2, cfg1.assignedActiveCount)

        // Backup & restore round-trip
        val backup = ComplicationDataHub.exportBackupJson(context)
        ComplicationDataHub.deleteComplicationInstanceData("comp_tile_grid__inst_1")
        ComplicationDataHub.importBackupJson(context, backup)
        val restored = ComplicationDataHub.snapshot.value.tileGridConfigFor("comp_tile_grid__inst_1")
        assertEquals(2, restored.normalizedSlotCount)
        assertEquals("torch", restored.slotTileIdAt(0))
        assertEquals("dnd", restored.slotTileIdAt(1))
    }

    @Test
    fun tileGrid4SlotCell_rendersActiveEmptyAndInactiveSlotsAndDispatchesClicks() {
        val wifiTile = QsTileModel(
            id = "wifi",
            label = "Wi-Fi",
            subtitle = "Home",
            state = TileState.ACTIVE,
            category = TileCategory.CONNECTIVITY,
            iconVector = Icons.Default.Wifi
        )
        val btTile = QsTileModel(
            id = "bluetooth",
            label = "Bluetooth",
            subtitle = "Off",
            state = TileState.INACTIVE,
            category = TileCategory.CONNECTIVITY,
            iconVector = Icons.Default.Bluetooth
        )
        val gridTile = QsTileModel(
            id = "comp_tile_grid__inst_1",
            label = "4-Slot Grid 1",
            subtitle = "2/3 slots",
            state = TileState.ACTIVE,
            category = TileCategory.COMPLICATION,
            iconVector = Icons.Default.GridView
        )
        val config = TileGridComplicationConfig(
            activeSlotCount = 3,
            slotTileIds = listOf("wifi", "bluetooth", null, null)
        )

        var clickedSlotTileId: String? = null
        var configureClicked = false

        composeRule.setContent {
            QuickPanelTheme {
                TileGrid4SlotComplicationCell(
                    tile = gridTile,
                    allTiles = listOf(wifiTile, btTile, gridTile),
                    cornerDp = 20f,
                    accentColor = Color(0xFF4285F4),
                    inactiveTrackColor = Color(0xFF333333),
                    isInteractive = true,
                    tileWidth = 180.dp,
                    tileHeight = 180.dp,
                    shapeWidth = 180.dp,
                    shapeHeight = 180.dp,
                    configOverride = config,
                    onSlotTileClick = { clickedSlotTileId = it.id },
                    onConfigureSlots = { configureClicked = true }
                )
            }
        }

        composeRule.onNodeWithTag("tile_grid_4_slot_cell_comp_tile_grid__inst_1").assertIsDisplayed()
        composeRule.onNodeWithTag("tile_grid_slot_comp_tile_grid__inst_1_0").assertIsDisplayed().performClick()
        assertEquals("wifi", clickedSlotTileId)

        composeRule.onNodeWithTag("tile_grid_slot_comp_tile_grid__inst_1_1").assertIsDisplayed().performClick()
        assertEquals("bluetooth", clickedSlotTileId)

        // Live QS has NO one-tap settings action on empty slots; disabled slot 3 is omitted by dynamic layout
        composeRule.onNodeWithTag("tile_grid_empty_slot_comp_tile_grid__inst_1_2").assertIsDisplayed().performClick()
        assertFalse(configureClicked)

        composeRule.onNodeWithTag("tile_grid_inactive_slot_comp_tile_grid__inst_1_3").assertDoesNotExist()
        composeRule.onNodeWithTag("tile_grid_slot_comp_tile_grid__inst_1_3").assertDoesNotExist()
        composeRule.onNodeWithTag("tile_grid_empty_slot_comp_tile_grid__inst_1_3").assertDoesNotExist()
    }

    @Test
    fun tileGrid4Slot_addTileEngine_fillsEmptySlotsExpandsCountAndSkipsOther4SlotGrids() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        ComplicationDataHub.init(context)

        ComplicationDataHub.setTileGridSlotCount("comp_tile_grid__addtest", 2)
        ComplicationDataHub.setTileGridSlotTile("comp_tile_grid__addtest", 0, "wifi")
        ComplicationDataHub.setTileGridSlotTile("comp_tile_grid__addtest", 1, null)

        // Cannot add a 4-slot grid complication inside another 4-slot grid
        assertEquals(-1, ComplicationDataHub.addTileToTileGrid4Slot("comp_tile_grid__addtest", "comp_tile_grid__inst_1"))

        // Fills first empty active slot (index 1)
        assertEquals(1, ComplicationDataHub.addTileToTileGrid4Slot("comp_tile_grid__addtest", "bluetooth"))
        // Adding duplicate tile returns existing index without modifying activeSlotCount
        assertEquals(0, ComplicationDataHub.addTileToTileGrid4Slot("comp_tile_grid__addtest", "wifi"))

        // When active slots are full and count < 4, expands slot count and places into index 2
        assertEquals(2, ComplicationDataHub.addTileToTileGrid4Slot("comp_tile_grid__addtest", "torch"))
        val afterExpand = ComplicationDataHub.snapshot.value.tileGridConfigFor("comp_tile_grid__addtest")
        assertEquals(3, afterExpand.normalizedSlotCount)
        assertEquals("torch", afterExpand.slotTileIdAt(2))
    }

    @Test
    fun newMultiInstanceTypes_areRegisteredAndGenerateIndependentIds() {
        val expectedNewBaseIds = listOf(
            COMP_NOTES_BASE_ID,
            COMP_CHECKLIST_BASE_ID,
            COMP_APP_LAUNCHER_BASE_ID,
            COMP_HABIT_COUNTER_BASE_ID,
            COMP_GOAL_PROGRESS_BASE_ID
        )
        expectedNewBaseIds.forEach { baseId ->
            assertTrue("$baseId should be multi-instance", baseId in MULTI_INSTANCE_COMPLICATION_BASE_IDS)
            assertTrue(isMultiInstanceSupportedComplication(baseId))
            val inst1 = nextComplicationInstanceId(baseId, setOf(baseId))
            assertEquals("${baseId}__inst_1", inst1)
            assertEquals(baseId, complicationBaseId(inst1))
            assertTrue(isMultiInstanceSupportedComplication(inst1))
        }
    }

    @Test
    fun fiveNewMultiInstanceTypes_persistAndBackupIndependently() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        ComplicationDataHub.init(context)

        // Notes
        ComplicationDataHub.updateNote("comp_notes", "Groceries", "Milk, Eggs")
        ComplicationDataHub.updateNote("comp_notes__inst_1", "Work", "Ship release")
        assertEquals("Groceries", ComplicationDataHub.snapshot.value.notesFor("comp_notes").resolvedTitle)
        assertEquals("Ship release", ComplicationDataHub.snapshot.value.notesFor("comp_notes__inst_1").body)

        // Checklist
        ComplicationDataHub.updateChecklistTitle("comp_checklist", "Morning")
        ComplicationDataHub.addChecklistItem("comp_checklist", "Stretch")
        ComplicationDataHub.addChecklistItem("comp_checklist", "Hydrate")
        val firstTaskId = ComplicationDataHub.snapshot.value.checklistFor("comp_checklist").items.first().id
        ComplicationDataHub.toggleChecklistItem("comp_checklist", firstTaskId)

        ComplicationDataHub.updateChecklistTitle("comp_checklist__inst_1", "Evening")
        ComplicationDataHub.addChecklistItem("comp_checklist__inst_1", "Read")
        assertEquals(1, ComplicationDataHub.snapshot.value.checklistFor("comp_checklist").completedCount)
        assertEquals(0, ComplicationDataHub.snapshot.value.checklistFor("comp_checklist__inst_1").completedCount)

        // App Launcher
        ComplicationDataHub.updateAppLauncherTitle("comp_app_launcher", "Social")
        ComplicationDataHub.addAppLauncherShortcut("comp_app_launcher", AppLauncherShortcut("com.chat.app", "Chat"))
        ComplicationDataHub.updateAppLauncherTitle("comp_app_launcher__inst_1", "Tools")
        ComplicationDataHub.addAppLauncherShortcut("comp_app_launcher__inst_1", AppLauncherShortcut("com.calc.app", "Calc"))
        assertEquals(1, ComplicationDataHub.snapshot.value.appLauncherFor("comp_app_launcher").normalizedApps.size)
        assertEquals("com.calc.app", ComplicationDataHub.snapshot.value.appLauncherFor("comp_app_launcher__inst_1").normalizedApps.first().packageName)

        // Habit Counter
        ComplicationDataHub.updateHabitCounterConfig("comp_habit_counter", "Pushups", 10, "reps")
        ComplicationDataHub.incrementHabitCounter("comp_habit_counter")
        ComplicationDataHub.incrementHabitCounter("comp_habit_counter")
        ComplicationDataHub.updateHabitCounterConfig("comp_habit_counter__inst_1", "Water", 1, "cups")
        ComplicationDataHub.incrementHabitCounter("comp_habit_counter__inst_1")
        assertEquals(20, ComplicationDataHub.snapshot.value.habitCounterFor("comp_habit_counter").safeCount)
        assertEquals(1, ComplicationDataHub.snapshot.value.habitCounterFor("comp_habit_counter__inst_1").safeCount)
        ComplicationDataHub.resetHabitCounter("comp_habit_counter")
        assertEquals(0, ComplicationDataHub.snapshot.value.habitCounterFor("comp_habit_counter").safeCount)
        assertEquals(1, ComplicationDataHub.snapshot.value.habitCounterFor("comp_habit_counter__inst_1").safeCount)

        // Goal Progress
        ComplicationDataHub.updateGoalProgressConfig("comp_goal_progress", "Steps", 1000, 250, "steps", currentOverride = 0)
        ComplicationDataHub.incrementGoalProgress("comp_goal_progress")
        ComplicationDataHub.incrementGoalProgress("comp_goal_progress")
        ComplicationDataHub.decrementGoalProgress("comp_goal_progress")
        ComplicationDataHub.updateGoalProgressConfig("comp_goal_progress__inst_1", "Pages", 20, 5, "pg", currentOverride = 10)
        assertEquals(250, ComplicationDataHub.snapshot.value.goalProgressFor("comp_goal_progress").safeCurrent)
        assertEquals(10, ComplicationDataHub.snapshot.value.goalProgressFor("comp_goal_progress__inst_1").safeCurrent)
        assertEquals(50, ComplicationDataHub.snapshot.value.goalProgressFor("comp_goal_progress__inst_1").percent)

        // Backup & restore round-trip for all 5
        val backup = ComplicationDataHub.exportBackupJson(context)
        ComplicationDataHub.deleteComplicationInstanceData("comp_notes__inst_1")
        ComplicationDataHub.deleteComplicationInstanceData("comp_checklist__inst_1")
        ComplicationDataHub.deleteComplicationInstanceData("comp_app_launcher__inst_1")
        ComplicationDataHub.deleteComplicationInstanceData("comp_habit_counter__inst_1")
        ComplicationDataHub.deleteComplicationInstanceData("comp_goal_progress__inst_1")

        ComplicationDataHub.importBackupJson(context, backup)
        val restored = ComplicationDataHub.snapshot.value
        assertEquals("Ship release", restored.notesFor("comp_notes__inst_1").body)
        assertEquals("Evening", restored.checklistFor("comp_checklist__inst_1").resolvedTitle)
        assertEquals("com.calc.app", restored.appLauncherFor("comp_app_launcher__inst_1").normalizedApps.first().packageName)
        assertEquals(1, restored.habitCounterFor("comp_habit_counter__inst_1").safeCount)
        assertEquals(10, restored.goalProgressFor("comp_goal_progress__inst_1").safeCurrent)
    }

    @Test
    fun goalProgressAndHabitCards_dispatchPlusMinusAndResetClicks() {
        var goalInc = 0
        var goalDec = 0
        var habitInc = 0
        var habitReset = 0

        composeRule.setContent {
            QuickPanelTheme {
                androidx.compose.foundation.layout.Column {
                    GoalProgressComplicationCard(
                        tileId = "comp_goal_progress__inst_1",
                        config = GoalProgressComplicationConfig(title = "Water", current = 3, target = 8, step = 1, unit = "cups"),
                        layoutMode = ComplicationWidgetLayoutMode.HORIZONTAL,
                        cornerDp = 20f,
                        accentColor = Color(0xFF4285F4),
                        inactiveTrackColor = Color(0xFF333333),
                        isInteractive = true,
                        onIncrement = { goalInc++ },
                        onDecrement = { goalDec++ },
                        modifier = androidx.compose.ui.Modifier.size(width = 220.dp, height = 84.dp)
                    )
                    HabitCounterComplicationCard(
                        tileId = "comp_habit_counter__inst_1",
                        config = HabitCounterComplicationConfig(title = "Reps", count = 5, step = 1, unit = "reps"),
                        layoutMode = ComplicationWidgetLayoutMode.HORIZONTAL,
                        cornerDp = 20f,
                        accentColor = Color(0xFF4285F4),
                        inactiveTrackColor = Color(0xFF333333),
                        isInteractive = true,
                        onIncrement = { habitInc++ },
                        onReset = { habitReset++ },
                        modifier = androidx.compose.ui.Modifier.size(width = 220.dp, height = 84.dp)
                    )
                }
            }
        }

        composeRule.onNodeWithTag("goal_inc_comp_goal_progress__inst_1").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("goal_dec_comp_goal_progress__inst_1").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("habit_inc_comp_habit_counter__inst_1").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("habit_reset_comp_habit_counter__inst_1").assertIsDisplayed().performClick()

        assertEquals(1, goalInc)
        assertEquals(1, goalDec)
        assertEquals(1, habitInc)
        assertEquals(1, habitReset)
    }

    @Test
    fun tileGrid4Slot_squaredSlotsCircleStyle_persistsAndRendersCirclesWithBottomLabels() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        ComplicationDataHub.init(context)

        ComplicationDataHub.setTileGridStyle("comp_tile_grid", TileGridComplicationStyle.SPLIT_QUADRANTS)
        ComplicationDataHub.setTileGridStyle("comp_tile_grid__inst_2", TileGridComplicationStyle.SQUARED_SLOTS_CIRCLE)

        assertEquals(
            TileGridComplicationStyle.SPLIT_QUADRANTS,
            ComplicationDataHub.snapshot.value.tileGridConfigFor("comp_tile_grid").style
        )
        assertEquals(
            TileGridComplicationStyle.SQUARED_SLOTS_CIRCLE,
            ComplicationDataHub.snapshot.value.tileGridConfigFor("comp_tile_grid__inst_2").style
        )

        val backup = ComplicationDataHub.exportBackupJson(context)
        ComplicationDataHub.deleteComplicationInstanceData("comp_tile_grid__inst_2")
        ComplicationDataHub.importBackupJson(context, backup)
        assertEquals(
            TileGridComplicationStyle.SQUARED_SLOTS_CIRCLE,
            ComplicationDataHub.snapshot.value.tileGridConfigFor("comp_tile_grid__inst_2").style
        )

        val wifiTile = QsTileModel(
            id = "wifi",
            label = "Wi-Fi",
            subtitle = "Home",
            state = TileState.ACTIVE,
            category = TileCategory.CONNECTIVITY,
            iconVector = Icons.Default.Wifi
        )
        val btTile = QsTileModel(
            id = "bluetooth",
            label = "Bluetooth",
            subtitle = "Off",
            state = TileState.INACTIVE,
            category = TileCategory.CONNECTIVITY,
            iconVector = Icons.Default.Bluetooth
        )
        val gridTile = QsTileModel(
            id = "comp_tile_grid__inst_2",
            label = "4-Slot Grid 2",
            subtitle = "2/3 slots",
            state = TileState.ACTIVE,
            category = TileCategory.COMPLICATION,
            iconVector = Icons.Default.GridView
        )
        val config = TileGridComplicationConfig(
            activeSlotCount = 3,
            slotTileIds = listOf("wifi", "bluetooth", null, null),
            style = TileGridComplicationStyle.SQUARED_SLOTS_CIRCLE
        )

        var clickedTileId: String? = null
        var configureTapped = false

        composeRule.setContent {
            QuickPanelTheme {
                TileGrid4SlotComplicationCell(
                    tile = gridTile,
                    allTiles = listOf(wifiTile, btTile, gridTile),
                    cornerDp = 20f,
                    accentColor = Color(0xFF4285F4),
                    inactiveTrackColor = Color(0xFF333333),
                    isInteractive = true,
                    tileWidth = 180.dp,
                    tileHeight = 180.dp,
                    shapeWidth = 180.dp,
                    shapeHeight = 180.dp,
                    configOverride = config,
                    onSlotTileClick = { clickedTileId = it.id },
                    onConfigureSlots = { configureTapped = true }
                )
            }
        }

        composeRule.onNodeWithTag("tile_grid_4_slot_cell_comp_tile_grid__inst_2").assertIsDisplayed()
        composeRule.onNodeWithTag("tile_grid_circle_tile_comp_tile_grid__inst_2_0", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("tile_grid_slot_label_comp_tile_grid__inst_2_0", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("tile_grid_slot_comp_tile_grid__inst_2_0").performClick()
        assertEquals("wifi", clickedTileId)

        composeRule.onNodeWithTag("tile_grid_circle_tile_comp_tile_grid__inst_2_1", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("tile_grid_slot_label_comp_tile_grid__inst_2_1", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("tile_grid_slot_comp_tile_grid__inst_2_1").performClick()
        assertEquals("bluetooth", clickedTileId)

        composeRule.onNodeWithTag("tile_grid_empty_slot_comp_tile_grid__inst_2_2").assertIsDisplayed().performClick()
        assertFalse(configureTapped)
        composeRule.onNodeWithTag("tile_grid_inactive_slot_comp_tile_grid__inst_2_3").assertDoesNotExist()
        composeRule.onNodeWithTag("tile_grid_circle_tile_comp_tile_grid__inst_2_3", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun appLauncher_4SlotGridAndSquaredCircleStyles_persistAndRenderCorrectly() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        ComplicationDataHub.init(context)

        ComplicationDataHub.setAppLauncherStyle("comp_app_launcher", TileGridComplicationStyle.SPLIT_QUADRANTS)
        ComplicationDataHub.setAppLauncherStyle("comp_app_launcher__inst_2", TileGridComplicationStyle.SQUARED_SLOTS_CIRCLE)

        assertEquals(
            TileGridComplicationStyle.SPLIT_QUADRANTS,
            ComplicationDataHub.snapshot.value.appLauncherFor("comp_app_launcher").style
        )
        assertEquals(
            TileGridComplicationStyle.SQUARED_SLOTS_CIRCLE,
            ComplicationDataHub.snapshot.value.appLauncherFor("comp_app_launcher__inst_2").style
        )

        val backup = ComplicationDataHub.exportBackupJson(context)
        ComplicationDataHub.deleteComplicationInstanceData("comp_app_launcher__inst_2")
        ComplicationDataHub.importBackupJson(context, backup)
        assertEquals(
            TileGridComplicationStyle.SQUARED_SLOTS_CIRCLE,
            ComplicationDataHub.snapshot.value.appLauncherFor("comp_app_launcher__inst_2").style
        )

        var launchedPkg: String? = null
        var configureClicked = false
        val cfg = AppLauncherComplicationConfig(
            title = "Favorites",
            apps = listOf(
                AppLauncherShortcut("com.example.mail", "Mail"),
                AppLauncherShortcut("com.example.maps", "Maps")
            ),
            style = TileGridComplicationStyle.SQUARED_SLOTS_CIRCLE
        )

        composeRule.setContent {
            QuickPanelTheme {
                AppLauncherComplicationCard(
                    tileId = "comp_app_launcher__inst_2",
                    config = cfg,
                    layoutMode = ComplicationWidgetLayoutMode.EXPANDED,
                    cornerDp = 20f,
                    accentColor = Color(0xFF4285F4),
                    inactiveTrackColor = Color(0xFF333333),
                    isInteractive = true,
                    onLaunchApp = { launchedPkg = it.packageName },
                    onCardClick = { configureClicked = true },
                    modifier = androidx.compose.ui.Modifier.size(180.dp)
                )
            }
        }

        composeRule.onNodeWithTag("app_launcher_circle_tile_comp_app_launcher__inst_2_0", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("app_launcher_slot_label_comp_app_launcher__inst_2_0", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("app_launcher_slot_comp_app_launcher__inst_2_0").performClick()
        assertEquals("com.example.mail", launchedPkg)

        composeRule.onNodeWithTag("app_launcher_empty_slot_comp_app_launcher__inst_2_2").assertIsDisplayed().performClick()
        assertTrue(configureClicked)
    }

    @Test
    fun styleCategories_omitStandardCategoryForDefaultComplicationStyle() {
        val defaultCategories = buildPerTileComplicationStyleCategories(
            isVisualizerComplication = false,
            bucket = ComplicationSizeBucket.SQUARE_2X2,
            resolved = LargeTileCustomStyle(),
            effectiveStyle = ComplicationLayoutStyle.DEFAULT,
            effectiveQqs2x1Config = ResolvedQqsRow2x1ComplicationConfig(),
            effectiveVisualizerConfig = ResolvedVisualizerConfig(),
            globalStyle = null,
            onStyleChange = {}
        )
        assertTrue(defaultCategories.none { it.label == "Standard" })
        assertTrue(defaultCategories.none { it.id == "comp_style_specific_default" })

        val ringCategories = buildPerTileComplicationStyleCategories(
            isVisualizerComplication = false,
            bucket = ComplicationSizeBucket.SQUARE_2X2,
            resolved = LargeTileCustomStyle(
                complicationSizeStyles = mapOf(
                    ComplicationSizeBucket.SQUARE_2X2.id to ComplicationLayoutStyle.RING_DASHBOARD.id
                )
            ),
            effectiveStyle = ComplicationLayoutStyle.RING_DASHBOARD,
            effectiveQqs2x1Config = ResolvedQqsRow2x1ComplicationConfig(),
            effectiveVisualizerConfig = ResolvedVisualizerConfig(),
            globalStyle = null,
            onStyleChange = {}
        )
        assertTrue(ringCategories.any { it.id == "comp_style_specific_${ComplicationLayoutStyle.RING_DASHBOARD.id}" })
    }

    @Test
    fun standardComplications_applyInsideTabElementOverrides() {
        val hiddenStyle = LargeTileCustomStyle(
            compShowTitle = false,
            compShowValue = false,
            compShowSecondaryMeta = false
        )

        composeRule.setContent {
            QuickPanelTheme {
                HabitCounterComplicationCard(
                    tileId = "comp_habit_counter__hidden",
                    config = HabitCounterComplicationConfig(title = "HiddenTitle", count = 42, step = 1, unit = "reps"),
                    layoutMode = ComplicationWidgetLayoutMode.EXPANDED,
                    cornerDp = 20f,
                    accentColor = Color(0xFF4285F4),
                    inactiveTrackColor = Color(0xFF333333),
                    isInteractive = true,
                    largeTileStyle = hiddenStyle,
                    modifier = androidx.compose.ui.Modifier.size(180.dp)
                )
            }
        }

        composeRule.onNodeWithText("HiddenTitle").assertDoesNotExist()
        composeRule.onNodeWithText("42").assertDoesNotExist()
    }

    @Test
    fun extraLargeComplications_renderAndDispatchExtraActionButtons() {
        var timerSub1m = 0
        var timerPlus5m = 0
        var timerPresetMs = 0L
        var swLap = 0
        var swReset = 0
        var countdownDelta = 0

        composeRule.setContent {
            QuickPanelTheme {
                androidx.compose.foundation.layout.Column(
                    modifier = androidx.compose.ui.Modifier.verticalScroll(rememberScrollState())
                ) {
                    TimerComplicationCard(
                        timer = TimerComplicationState(
                            totalDurationMs = 300_000L,
                            remainingMs = 180_000L,
                            isRunning = false,
                            isFinished = false
                        ),
                        layoutMode = ComplicationWidgetLayoutMode.EXPANDED,
                        cornerDp = 20f,
                        accentColor = Color(0xFF4285F4),
                        inactiveTrackColor = Color(0xFF333333),
                        isInteractive = true,
                        tileId = "comp_timer__xl",
                        isExtraLarge = true,
                        onSubOneMin = { timerSub1m++ },
                        onAddFiveMin = { timerPlus5m++ },
                        onSetDuration = { timerPresetMs = it },
                        modifier = androidx.compose.ui.Modifier.size(width = 260.dp, height = 220.dp)
                    )
                    StopwatchComplicationCard(
                        sw = StopwatchComplicationState(
                            elapsedMs = 12_300L,
                            isRunning = true,
                            laps = listOf(5_000L)
                        ),
                        layoutMode = ComplicationWidgetLayoutMode.EXPANDED,
                        cornerDp = 20f,
                        accentColor = Color(0xFF4285F4),
                        inactiveTrackColor = Color(0xFF333333),
                        isInteractive = true,
                        tileId = "comp_stopwatch__xl",
                        isExtraLarge = true,
                        onLap = { swLap++ },
                        onReset = { swReset++ },
                        modifier = androidx.compose.ui.Modifier.size(width = 260.dp, height = 220.dp)
                    )
                    TargetEventComplicationCard(
                        cd = EventCountdownState(
                            eventName = "Launch",
                            targetEpochMs = System.currentTimeMillis() + 5L * 86_400_000L,
                            daysLeft = 5,
                            hoursLeft = 4,
                            minutesLeft = 20,
                            isPast = false
                        ),
                        layoutMode = ComplicationWidgetLayoutMode.EXPANDED,
                        cornerDp = 20f,
                        accentColor = Color(0xFF4285F4),
                        inactiveTrackColor = Color(0xFF333333),
                        isInteractive = true,
                        tileId = "comp_countdown__xl",
                        isExtraLarge = true,
                        onAdjustDays = { countdownDelta += it },
                        modifier = androidx.compose.ui.Modifier.size(width = 260.dp, height = 220.dp)
                    )
                }
            }
        }

        composeRule.onNodeWithTag("timer_minus1m_comp_timer__xl").performScrollTo().assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("timer_plus5m_comp_timer__xl").performScrollTo().assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("timer_preset_5m_comp_timer__xl").performScrollTo().assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("stopwatch_lap_comp_stopwatch__xl").performScrollTo().assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("stopwatch_reset_comp_stopwatch__xl").performScrollTo().assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("countdown_minus1d_comp_countdown__xl").performScrollTo().assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("countdown_plus1d_comp_countdown__xl").performScrollTo().assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("countdown_plus1d_comp_countdown__xl").performClick()

        assertEquals(1, timerSub1m)
        assertEquals(1, timerPlus5m)
        assertEquals(300_000L, timerPresetMs)
        assertEquals(1, swLap)
        assertEquals(1, swReset)
        assertEquals(1, countdownDelta)
    }

    @Test
    fun batteryComplication_customSizes_renderBatteryHeaderChooserStyles() {
        // Classic Android 16 Battery pill style is restored for null and "android_16_pill"
        assertEquals(
            com.example.model.BatteryComplicationStyleSelection.ClassicAndroid16Pill,
            com.example.model.resolveBatteryComplicationStyle(null, null)
        )
        assertEquals(
            com.example.model.BatteryComplicationStyleSelection.ClassicAndroid16Pill,
            com.example.model.resolveBatteryComplicationStyle(
                LargeTileCustomStyle(batteryGaugeStyleId = com.example.model.BATTERY_COMPLICATION_CLASSIC_PILL_ID),
                null
            )
        )
        // All 44 Battery Header Chooser styles also resolve cleanly via resolveBatteryComplicationStyle
        BatteryIndicatorStyle.entries.forEach { indicatorStyle ->
            val style = LargeTileCustomStyle(batteryGaugeStyleId = indicatorStyle.id)
            assertEquals(
                com.example.model.BatteryComplicationStyleSelection.HeaderIndicator(indicatorStyle),
                com.example.model.resolveBatteryComplicationStyle(style, null)
            )
        }
        // Unknown style IDs gracefully fall back to ClassicAndroid16Pill
        assertEquals(
            com.example.model.BatteryComplicationStyleSelection.ClassicAndroid16Pill,
            com.example.model.resolveBatteryComplicationStyle(LargeTileCustomStyle(batteryGaugeStyleId = "unknown_legacy"), null)
        )

        // Custom-size detection covers 2x1, 1x2, 2x2, 3x2, and excludes 1x1; vertical covers rowSpan > colSpan
        assertFalse(isBatteryWidgetTile("comp_battery", 1, 1))
        assertTrue(isBatteryWidgetTile("comp_battery", 2, 1))
        assertTrue(isBatteryWidgetTile("comp_battery", 1, 2))
        assertTrue(isBatteryWidgetTile("comp_battery", 2, 2))
        assertTrue(isBatteryWidgetTile("comp_battery", 3, 2))
        assertTrue(isBattery1x2Tile("comp_battery", 1, 2))
        assertTrue(isBattery1x2Tile("comp_battery", 2, 3))
        assertFalse(isBattery1x2Tile("comp_battery", 2, 1))
        assertFalse(isBattery1x2Tile("comp_battery", 2, 2))

        val representativeStyles = listOf(
            BatteryIndicatorStyle.DEFAULT,
            BatteryIndicatorStyle.IOS_PILL,
            BatteryIndicatorStyle.HORIZONTAL_CELL,
            BatteryIndicatorStyle.SOLID_PILL,
            BatteryIndicatorStyle.ARC_RING,
            BatteryIndicatorStyle.SEGMENTED_BAR,
            BatteryIndicatorStyle.WAVE_BAR
        )
        assertEquals(
            BatteryIndicatorCategory.entries.toSet(),
            representativeStyles.map { it.category }.toSet()
        )

        var chosenInChooser: BatteryIndicatorStyle? = null
        composeRule.setContent {
            QuickPanelTheme {
                androidx.compose.foundation.layout.Column(
                    modifier = androidx.compose.ui.Modifier.verticalScroll(rememberScrollState())
                ) {
                    TabbedBatteryStyleChooser(
                        selectedStyle = null,
                        onSelectStyle = { chosenInChooser = it },
                        previewPercentage = 76,
                        tabTagPrefix = "battery_comp_style_tab",
                        pagerTag = "battery_comp_style_pager",
                        itemTagPrefix = "battery_comp_style_item"
                    )
                    // Classic restored Android 16 Battery style (horizontal, vertical, 2x2)
                    androidx.compose.foundation.layout.Row {
                        Android16BatteryComplicationTile(
                            batteryPct = 76,
                            isCharging = true,
                            isBatterySaver = false,
                            isVertical = false,
                            cornerDp = 18f,
                            accentColor = Color(0xFF4285F4),
                            inactiveTrackColor = Color(0xFF333333),
                            isInteractive = true,
                            largeTileStyle = null,
                            modifier = androidx.compose.ui.Modifier.size(width = 120.dp, height = 64.dp)
                        )
                        Android16BatteryComplicationTile(
                            batteryPct = 76,
                            isCharging = false,
                            isBatterySaver = false,
                            isVertical = true,
                            cornerDp = 18f,
                            accentColor = Color(0xFF4285F4),
                            inactiveTrackColor = Color(0xFF333333),
                            isInteractive = true,
                            largeTileStyle = LargeTileCustomStyle(batteryGaugeStyleId = com.example.model.BATTERY_COMPLICATION_CLASSIC_PILL_ID),
                            modifier = androidx.compose.ui.Modifier.size(width = 64.dp, height = 132.dp)
                        )
                    }
                    // Header chooser styles across horizontal, vertical (uses VerticalBatteryIndicatorDisplay), and 2x2
                    representativeStyles.forEach { indicatorStyle ->
                        val style = LargeTileCustomStyle(batteryGaugeStyleId = indicatorStyle.id)
                        androidx.compose.foundation.layout.Row {
                            Android16BatteryComplicationTile(
                                batteryPct = 76,
                                isCharging = true,
                                isBatterySaver = false,
                                isVertical = false,
                                cornerDp = 18f,
                                accentColor = Color(0xFF4285F4),
                                inactiveTrackColor = Color(0xFF333333),
                                isInteractive = true,
                                largeTileStyle = style,
                                modifier = androidx.compose.ui.Modifier.size(width = 120.dp, height = 64.dp)
                            )
                            Android16BatteryComplicationTile(
                                batteryPct = 76,
                                isCharging = false,
                                isBatterySaver = false,
                                isVertical = true,
                                cornerDp = 18f,
                                accentColor = Color(0xFF4285F4),
                                inactiveTrackColor = Color(0xFF333333),
                                isInteractive = true,
                                largeTileStyle = style,
                                modifier = androidx.compose.ui.Modifier.size(width = 64.dp, height = 132.dp)
                            )
                            Android16BatteryComplicationTile(
                                batteryPct = 76,
                                isCharging = false,
                                isBatterySaver = true,
                                isVertical = false,
                                cornerDp = 18f,
                                accentColor = Color(0xFF4285F4),
                                inactiveTrackColor = Color(0xFF333333),
                                isInteractive = true,
                                largeTileStyle = style,
                                modifier = androidx.compose.ui.Modifier.size(width = 112.dp, height = 112.dp)
                            )
                        }
                    }
                }
            }
        }

        // Verify Classic Android 16 Battery complication rendered in both horizontal & vertical
        assertEquals(
            2,
            composeRule.onAllNodesWithTag(
                "battery_gauge_layout_${com.example.model.BATTERY_COMPLICATION_CLASSIC_PILL_ID}",
                useUnmergedTree = true
            ).fetchSemanticsNodes().size
        )

        // Verify all representative header styles render in 3 sizes AND vertical uses vertical renderer
        representativeStyles.forEach { indicatorStyle ->
            assertEquals(
                3,
                composeRule.onAllNodesWithTag(
                    "battery_gauge_layout_${indicatorStyle.id}",
                    useUnmergedTree = true
                ).fetchSemanticsNodes().size
            )
            assertEquals(
                1,
                composeRule.onAllNodesWithTag(
                    "battery_vertical_indicator_${indicatorStyle.id}",
                    useUnmergedTree = true
                ).fetchSemanticsNodes().size
            )
        }

        composeRule.onNodeWithTag("battery_comp_style_item_${BatteryIndicatorStyle.IOS_PILL.id}")
            .performClick()
        composeRule.waitForIdle()
        assertEquals(BatteryIndicatorStyle.IOS_PILL, chosenInChooser)
    }

    @Test
    fun tileGrid4Slot_horizontalAndVerticalVariants_renderCleanlyAndDispatchClicks() {
        val wifiTile = QsTileModel(
            id = "wifi",
            label = "Wi-Fi",
            subtitle = "On",
            state = TileState.ACTIVE,
            category = TileCategory.CONNECTIVITY,
            iconVector = Icons.Default.Wifi
        )
        val btTile = QsTileModel(
            id = "bluetooth",
            label = "Bluetooth",
            subtitle = "Off",
            state = TileState.INACTIVE,
            category = TileCategory.CONNECTIVITY,
            iconVector = Icons.Default.Bluetooth
        )
        val horizTile = QsTileModel(
            id = "comp_tile_grid__horiz",
            label = "4-Slot Horizontal",
            subtitle = "2/3 slots",
            state = TileState.ACTIVE,
            category = TileCategory.COMPLICATION,
            iconVector = Icons.Default.GridView
        )
        val vertTile = QsTileModel(
            id = "comp_tile_grid__vert",
            label = "4-Slot Vertical",
            subtitle = "2/3 slots",
            state = TileState.ACTIVE,
            category = TileCategory.COMPLICATION,
            iconVector = Icons.Default.GridView
        )
        val config = TileGridComplicationConfig(
            activeSlotCount = 3,
            slotTileIds = listOf("wifi", "bluetooth", null, null),
            style = TileGridComplicationStyle.SPLIT_QUADRANTS
        )
        val clickedIds = mutableListOf<String>()

        composeRule.setContent {
            QuickPanelTheme(darkTheme = true) {
                androidx.compose.foundation.layout.Column {
                    TileGrid4SlotComplicationCell(
                        tile = horizTile,
                        allTiles = listOf(wifiTile, btTile, horizTile),
                        cornerDp = 20f,
                        accentColor = Color(0xFF4285F4),
                        inactiveTrackColor = Color(0xFF333333),
                        isInteractive = true,
                        largeTileStyle = LargeTileCustomStyle(preset = com.example.model.LargeTileStylePreset.OUTLINE),
                        tileWidth = 240.dp,
                        tileHeight = 76.dp,
                        shapeWidth = 240.dp,
                        shapeHeight = 76.dp,
                        colSpan = 3,
                        rowSpan = 1,
                        configOverride = config,
                        onSlotTileClick = { clickedIds.add("h_${it.id}") }
                    )
                    TileGrid4SlotComplicationCell(
                        tile = vertTile,
                        allTiles = listOf(wifiTile, btTile, vertTile),
                        cornerDp = 20f,
                        accentColor = Color(0xFF4285F4),
                        inactiveTrackColor = Color(0xFF333333),
                        isInteractive = true,
                        largeTileStyle = LargeTileCustomStyle(preset = com.example.model.LargeTileStylePreset.GRADIENT),
                        tileWidth = 84.dp,
                        tileHeight = 240.dp,
                        shapeWidth = 84.dp,
                        shapeHeight = 240.dp,
                        colSpan = 1,
                        rowSpan = 3,
                        configOverride = config,
                        onSlotTileClick = { clickedIds.add("v_${it.id}") }
                    )
                }
            }
        }

        composeRule.onNodeWithTag("tile_grid_mode_comp_tile_grid__horiz_horizontal", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("tile_grid_mode_comp_tile_grid__vert_vertical", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("tile_grid_slot_comp_tile_grid__horiz_0").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("tile_grid_slot_comp_tile_grid__vert_1").assertIsDisplayed().performClick()
        assertEquals(listOf("h_wifi", "v_bluetooth"), clickedIds)
    }

    @Test
    fun splitQuadrantSlotStyle_matchesTilePresetsForOutlineGradientGlassAndTonal() {
        var outlineActive: SplitQuadrantSlotStyle? = null
        var outlineInactive: SplitQuadrantSlotStyle? = null
        var emptyInactive: SplitQuadrantSlotStyle? = null
        var regularInactive: SplitQuadrantSlotStyle? = null
        var gradientActive: SplitQuadrantSlotStyle? = null
        var gradientInactive: SplitQuadrantSlotStyle? = null
        var glassInactive: SplitQuadrantSlotStyle? = null
        var tonalActive: SplitQuadrantSlotStyle? = null

        composeRule.setContent {
            QuickPanelTheme(darkTheme = true) {
                outlineActive = rememberSplitQuadrantSlotStyle(
                    state = TileState.ACTIVE,
                    accentColor = Color(0xFF4285F4),
                    inactiveTrackColor = Color(0xFF333333),
                    largeTileStyle = LargeTileCustomStyle(
                        preset = com.example.model.LargeTileStylePreset.OUTLINE,
                        topRimOverride = true
                    ),
                    isDark = true
                )
                outlineInactive = rememberSplitQuadrantSlotStyle(
                    state = TileState.INACTIVE,
                    accentColor = Color(0xFF4285F4),
                    inactiveTrackColor = Color(0xFF333333),
                    largeTileStyle = LargeTileCustomStyle(preset = com.example.model.LargeTileStylePreset.OUTLINE),
                    isDark = true
                )
                regularInactive = rememberSplitQuadrantSlotStyle(
                    state = TileState.INACTIVE,
                    accentColor = Color(0xFF4285F4),
                    inactiveTrackColor = Color(0xFF333333),
                    largeTileStyle = null,
                    isDark = true
                )
                emptyInactive = rememberSplitQuadrantSlotStyle(
                    state = TileState.INACTIVE,
                    accentColor = Color(0xFF4285F4),
                    inactiveTrackColor = Color(0xFF333333),
                    largeTileStyle = null,
                    isDark = true,
                    isEmptySlot = true
                )
                gradientActive = rememberSplitQuadrantSlotStyle(
                    state = TileState.ACTIVE,
                    accentColor = Color(0xFF4285F4),
                    inactiveTrackColor = Color(0xFF333333),
                    largeTileStyle = LargeTileCustomStyle(preset = com.example.model.LargeTileStylePreset.GRADIENT),
                    isDark = true
                )
                gradientInactive = rememberSplitQuadrantSlotStyle(
                    state = TileState.INACTIVE,
                    accentColor = Color(0xFF4285F4),
                    inactiveTrackColor = Color(0xFF333333),
                    largeTileStyle = LargeTileCustomStyle(preset = com.example.model.LargeTileStylePreset.GRADIENT),
                    isDark = true
                )
                glassInactive = rememberSplitQuadrantSlotStyle(
                    state = TileState.INACTIVE,
                    accentColor = Color(0xFF4285F4),
                    inactiveTrackColor = Color(0xFF333333),
                    largeTileStyle = LargeTileCustomStyle(preset = com.example.model.LargeTileStylePreset.GLASS),
                    isDark = true
                )
                tonalActive = rememberSplitQuadrantSlotStyle(
                    state = TileState.ACTIVE,
                    accentColor = Color(0xFF4285F4),
                    inactiveTrackColor = Color(0xFF333333),
                    largeTileStyle = LargeTileCustomStyle(preset = com.example.model.LargeTileStylePreset.TONAL),
                    isDark = true
                )
            }
        }

        // Outline active tile: transparent fill + outline color + accent foreground + top rim preserved
        assertEquals(Color.Transparent, outlineActive!!.backgroundColor)
        assertTrue(outlineActive!!.outlineColor != null || outlineActive!!.outlineBrush != null)
        assertEquals(Color(0xFF4285F4), outlineActive!!.contentColor)
        assertEquals(com.example.data.PanelPreferences.tileOutlineThicknessDp.value.dp, outlineActive!!.outlineWidth)
        assertTrue(outlineActive!!.topRimEnabled)
        assertEquals(Color.Transparent, outlineActive!!.rimBaseColor)

        // Outline inactive tile matches CircularQsTile: uses exact inactiveTrackColor for border
        assertEquals(Color.Transparent, outlineInactive!!.backgroundColor)
        assertEquals(Color(0xFF333333), outlineInactive!!.outlineColor)
        assertEquals(com.example.data.PanelPreferences.tileOutlineThicknessDp.value.dp, outlineInactive!!.outlineWidth)

        // Empty slot surface matches regular inactive tile surface 1:1 (only inner hint text is softened)
        assertEquals(regularInactive!!.backgroundColor, emptyInactive!!.backgroundColor)
        assertEquals(regularInactive!!.outlineColor, emptyInactive!!.outlineColor)
        assertTrue(emptyInactive!!.contentColor.alpha < regularInactive!!.contentColor.alpha)

        // Gradient active tile: gradient brush fill; inactive regular tile keeps solid inactive fill
        assertTrue(gradientActive!!.backgroundBrush != null)
        assertNull(gradientInactive!!.backgroundBrush)
        assertEquals(Color(0xFF333333), gradientInactive!!.backgroundColor)

        // Glass & Tonal preserve subtle translucent fill + 1dp outline stroke
        assertTrue(glassInactive!!.outlineColor != null)
        assertEquals(1.dp, glassInactive!!.outlineWidth)
        assertTrue(tonalActive!!.outlineColor != null)
        assertEquals(1.dp, tonalActive!!.outlineWidth)
    }

    @Test
    fun appLauncherMicroContent_removesGridStyleAndUsesReadableDarkThemeLabels() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        ComplicationDataHub.init(context)
        val instanceId = "comp_app_launcher__microtest"
        ComplicationDataHub.updateAppLauncherTitle(instanceId, "Quick Apps")
        ComplicationDataHub.addAppLauncherShortcut(
            instanceId,
            AppLauncherShortcut("com.example.camera", "Camera")
        )
        val snap = ComplicationDataHub.snapshot.value

        composeRule.setContent {
            QuickPanelTheme(darkTheme = true) {
                com.example.ui.tile.AppLauncherMicroContent(
                    instanceId = instanceId,
                    snapshot = snap,
                    onDismiss = {}
                )
            }
        }

        // Grid Style moved to Tile Style Editor UI
        composeRule.onNodeWithTag("app_launcher_style_split_quadrants").assertDoesNotExist()
        composeRule.onNodeWithTag("app_launcher_style_squared_slots_circle").assertDoesNotExist()
        composeRule.onNodeWithText("Grid Style").assertDoesNotExist()

        // Assigned shortcut label is displayed cleanly
        composeRule.onNodeWithTag("app_launcher_assigned_label_com.example.camera", useUnmergedTree = true)
            .assertIsDisplayed()
    }

    @Test
    fun buildAvailableMultiComplicationTemplate_stripsLiveStateAndUsesNeutralDefaults() {
        val activeSource = QsTileModel(
            id = "comp_goal_progress__inst_7",
            label = "Read 30 Books",
            subtitle = "22/30",
            iconVector = Icons.Default.GridView,
            state = TileState.ACTIVE,
            isVisible = true,
            category = TileCategory.COMPLICATION,
            complicationSpec = com.example.model.ComplicationTileModel(
                id = "comp_goal_progress__inst_7",
                title = "Read 30 Books",
                subline = "22/30",
                progress = 0.73f,
                icon = Icons.Default.GridView,
                accentColor = Color(0xFF00C853),
                trackColor = Color(0xFF263238),
                isActive = true,
                contentDescription = "Read 30 Books 22/30"
            )
        )

        val template = buildAvailableMultiComplicationTemplate(
            baseId = com.example.model.COMP_GOAL_PROGRESS_BASE_ID,
            source = activeSource
        )

        assertEquals(com.example.model.COMP_GOAL_PROGRESS_BASE_ID, template.id)
        assertEquals("Goal Progress", template.label)
        assertEquals("0 added", template.subtitle)
        assertEquals(TileState.INACTIVE, template.state)
        assertEquals(false, template.isVisible)

        val spec = template.complicationSpec!!
        assertEquals(com.example.model.COMP_GOAL_PROGRESS_BASE_ID, spec.id)
        assertEquals("Goal Progress", spec.title)
        assertEquals("", spec.subline)
        assertEquals(0f, spec.progress)
        assertNull(spec.accentColor)
        assertNull(spec.trackColor)
        assertEquals(false, spec.isActive)
        assertEquals("Goal Progress", spec.contentDescription)

        // Verify added-count subtitle formatting for multi-complication templates
        assertEquals("0 added", formatMultiComplicationAddedSubtitle(0))
        assertEquals("3 added", formatMultiComplicationAddedSubtitle(3))
        val templateWithCount = buildAvailableMultiComplicationTemplate(
            baseId = com.example.model.COMP_GOAL_PROGRESS_BASE_ID,
            source = activeSource,
            addedCount = 2
        )
        assertEquals("2 added", templateWithCount.subtitle)
        assertEquals("", templateWithCount.complicationSpec?.subline)

        // Verify moved complications are excluded from MULTI_INSTANCE_COMPLICATION_BASE_IDS
        listOf(
            com.example.model.COMP_TILT_FLUID_BASE_ID,
            com.example.model.COMP_NOTIFICATION_RADAR_BASE_ID,
            com.example.model.COMP_RANDOMIZER_BASE_ID,
            com.example.model.COMP_CLIPBOARD_SNIPPET_BASE_ID
        ).forEach { basicId ->
            assertFalse("$basicId should be a basic complication", basicId in MULTI_INSTANCE_COMPLICATION_BASE_IDS)
            assertFalse(com.example.model.isMultiInstanceSupportedComplication(basicId))
        }

        // Verify canonical neutral templates for all remaining multi-instance complication types
        val expectedLabels = mapOf(
            com.example.model.COMP_COUNTDOWN_BASE_ID to "Countdown",
            com.example.model.COMP_TILE_GRID_BASE_ID to "4-Slot Grid",
            com.example.model.COMP_GRID_BASE_ID to "Complication Grid",
            com.example.model.COMP_TIMER_BASE_ID to "Timer",
            com.example.model.COMP_STOPWATCH_BASE_ID to "Stopwatch",
            com.example.model.COMP_NOTES_BASE_ID to "Notes",
            com.example.model.COMP_CHECKLIST_BASE_ID to "Checklist",
            com.example.model.COMP_APP_LAUNCHER_BASE_ID to "App Launcher",
            com.example.model.COMP_HABIT_COUNTER_BASE_ID to "Habit Counter",
            com.example.model.COMP_GOAL_PROGRESS_BASE_ID to "Goal Progress",
            com.example.model.COMP_PHOTO_BASE_ID to "Photo",
            com.example.model.COMP_TEXT_NAME_BASE_ID to "Text / Name",
            com.example.model.COMP_EXPANDABLE_ROW_BASE_ID to "Expandable Row"
        )
        assertEquals(expectedLabels.keys, MULTI_INSTANCE_COMPLICATION_BASE_IDS)
        expectedLabels.forEach { (baseId, expectedLabel) ->
            val t = buildAvailableMultiComplicationTemplate(baseId, activeSource, addedCount = 1)
            assertEquals(baseId, t.id)
            assertEquals(expectedLabel, t.label)
            assertEquals(TileState.INACTIVE, t.state)
            assertEquals("1 added", t.subtitle)
            assertEquals(false, t.isVisible)
            assertEquals(false, t.complicationSpec?.isActive)
            assertEquals(0f, t.complicationSpec?.progress)
            assertEquals("", t.complicationSpec?.subline)
        }
    }

    @Test
    fun batteryComplication_insideHeightSlider_persistsAndScalesBatteryHeight() {
        // 1. Resolver defaults, clamping, and fallback to global
        assertEquals(
            LargeTileCustomStyle.DEFAULT_BATTERY_INSIDE_HEIGHT_SCALE,
            com.example.model.resolveBatteryInsideHeightScale(null, null),
            0.001f
        )
        assertEquals(
            LargeTileCustomStyle.MIN_BATTERY_INSIDE_HEIGHT_SCALE,
            com.example.model.resolveBatteryInsideHeightScale(
                LargeTileCustomStyle(batteryInsideHeightScale = 0.05f),
                null
            ),
            0.001f
        )
        assertEquals(
            LargeTileCustomStyle.MAX_BATTERY_INSIDE_HEIGHT_SCALE,
            com.example.model.resolveBatteryInsideHeightScale(
                LargeTileCustomStyle(batteryInsideHeightScale = 4.5f),
                null
            ),
            0.001f
        )
        assertEquals(
            1.42f,
            com.example.model.resolveBatteryInsideHeightScale(
                LargeTileCustomStyle(),
                LargeTileCustomStyle(batteryInsideHeightScale = 1.42f)
            ),
            0.001f
        )
        assertFalse(LargeTileCustomStyle(batteryInsideHeightScale = 0.65f).isDefault)

        // 2. PanelPreferences JSON round-trip persistence for large tile custom styles
        val ctx = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        com.example.data.PanelPreferences.init(ctx)
        com.example.data.PanelPreferences.setLargeTileCustomStyle(
            ctx,
            "comp_battery",
            LargeTileCustomStyle(
                batteryGaugeStyleId = BatteryIndicatorStyle.IOS_PILL.id,
                batteryInsideHeightScale = 1.46f
            )
        )
        com.example.data.PanelPreferences.init(ctx)
        val stored = com.example.data.PanelPreferences.largeTileStyles.value["comp_battery"]
        assertEquals(BatteryIndicatorStyle.IOS_PILL.id, stored?.batteryGaugeStyleId)
        assertEquals(1.46f, stored?.batteryInsideHeightScale ?: -1f, 0.01f)

        // 3. Render slider card + classic & header indicator battery tiles at 100% vs 50% vs 150%
        composeRule.setContent {
            QuickPanelTheme {
                androidx.compose.foundation.layout.Column {
                    BatteryInsideHeightSliderCard(
                        heightScale = 1.40f,
                        globalHeightScale = 1.0f,
                        hasGlobal = false,
                        isClassicPillSelected = false,
                        sliderTestTag = "battery_inside_height_slider",
                        onHeightScaleChange = {}
                    )
                    // Full-height Classic Android 16 Battery (100%)
                    Android16BatteryComplicationTile(
                        batteryPct = 78,
                        isCharging = false,
                        isBatterySaver = false,
                        isVertical = false,
                        cornerDp = 18f,
                        accentColor = Color(0xFF4285F4),
                        inactiveTrackColor = Color(0xFF333333),
                        isInteractive = true,
                        largeTileStyle = LargeTileCustomStyle(
                            batteryGaugeStyleId = com.example.model.BATTERY_COMPLICATION_CLASSIC_PILL_ID,
                            batteryInsideHeightScale = 1.0f
                        ),
                        modifier = androidx.compose.ui.Modifier.size(width = 160.dp, height = 80.dp)
                    )
                    // Slimmer Classic Android 16 Battery (50%)
                    Android16BatteryComplicationTile(
                        batteryPct = 78,
                        isCharging = false,
                        isBatterySaver = false,
                        isVertical = false,
                        cornerDp = 18f,
                        accentColor = Color(0xFF4285F4),
                        inactiveTrackColor = Color(0xFF333333),
                        isInteractive = true,
                        largeTileStyle = LargeTileCustomStyle(
                            batteryGaugeStyleId = com.example.model.BATTERY_COMPLICATION_CLASSIC_PILL_ID,
                            batteryInsideHeightScale = 0.50f
                        ),
                        modifier = androidx.compose.ui.Modifier.size(width = 160.dp, height = 80.dp)
                    )
                    // Header indicator style (horizontal & vertical) with custom height scale
                    Android16BatteryComplicationTile(
                        batteryPct = 78,
                        isCharging = true,
                        isBatterySaver = false,
                        isVertical = false,
                        cornerDp = 18f,
                        accentColor = Color(0xFF4285F4),
                        inactiveTrackColor = Color(0xFF333333),
                        isInteractive = true,
                        largeTileStyle = LargeTileCustomStyle(
                            batteryGaugeStyleId = BatteryIndicatorStyle.IOS_PILL.id,
                            batteryInsideHeightScale = 1.50f
                        ),
                        modifier = androidx.compose.ui.Modifier.size(width = 160.dp, height = 80.dp)
                    )
                    Android16BatteryComplicationTile(
                        batteryPct = 78,
                        isCharging = false,
                        isBatterySaver = false,
                        isVertical = true,
                        cornerDp = 18f,
                        accentColor = Color(0xFF4285F4),
                        inactiveTrackColor = Color(0xFF333333),
                        isInteractive = true,
                        largeTileStyle = LargeTileCustomStyle(
                            batteryGaugeStyleId = BatteryIndicatorStyle.HORIZONTAL_CELL.id,
                            batteryInsideHeightScale = 0.60f
                        ),
                        modifier = androidx.compose.ui.Modifier.size(width = 76.dp, height = 160.dp)
                    )
                }
            }
        }

        // Verify slider control and percentage readout render
        composeRule.onNodeWithTag("battery_inside_height_slider").assertExists()
        composeRule.onNodeWithText("Inside Battery Height").assertExists()
        composeRule.onNodeWithText("140%").assertExists()

        // Verify Classic Android 16 Battery measured height shrinks proportionally (100% vs 50%)
        val classicNodes = composeRule.onAllNodesWithTag(
            "battery_gauge_layout_${com.example.model.BATTERY_COMPLICATION_CLASSIC_PILL_ID}",
            useUnmergedTree = true
        ).fetchSemanticsNodes()
        assertEquals(2, classicNodes.size)
        val fullHeightPx = classicNodes[0].boundsInRoot.height
        val slimHeightPx = classicNodes[1].boundsInRoot.height
        assertTrue(
            "Expected 50% battery height ($slimHeightPx px) to be visibly shorter than 100% ($fullHeightPx px)",
            slimHeightPx < fullHeightPx * 0.65f
        )

        // Verify horizontal & vertical header styles rendered cleanly with custom heightScale
        composeRule.onNodeWithTag("battery_gauge_layout_${BatteryIndicatorStyle.IOS_PILL.id}", useUnmergedTree = true)
            .assertExists()
        composeRule.onNodeWithTag("battery_vertical_indicator_${BatteryIndicatorStyle.HORIZONTAL_CELL.id}", useUnmergedTree = true)
            .assertExists()
    }

    @Test
    fun complicationGrid_multiInstancePersistence_reflow_andInfiniteNestingPrevention() {
        val ctx = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        ComplicationDataHub.init(ctx)

        assertTrue(com.example.model.COMP_GRID_BASE_ID in com.example.model.MULTI_INSTANCE_COMPLICATION_BASE_IDS)
        assertTrue(com.example.model.isComplicationGridComplicationId("comp_comp_grid"))
        assertTrue(com.example.model.isComplicationGridComplicationId("comp_comp_grid__inst_3"))
        assertFalse(com.example.model.isComplicationGridComplicationId("comp_battery"))

        val instA = "comp_comp_grid__inst_10"
        val instB = "comp_comp_grid__inst_11"
        ComplicationDataHub.ensureMultiInstanceInitialized(instA)
        ComplicationDataHub.ensureMultiInstanceInitialized(instB)

        // Prevent infinite nesting: Complication Grid inside Complication Grid must be rejected
        assertFalse(ComplicationDataHub.setComplicationGridSlotComplication(instA, 0, "comp_comp_grid"))
        assertFalse(ComplicationDataHub.setComplicationGridSlotComplication(instA, 0, instB))
        assertEquals(-1, ComplicationDataHub.addComplicationToComplicationGrid(instA, "comp_comp_grid"))
        assertEquals(-1, ComplicationDataHub.addComplicationToComplicationGrid(instA, instB))
        assertEquals(-1, ComplicationDataHub.addTileToTileGrid4Slot("comp_tile_grid", instA))

        // Add 4 complications via drag-and-hold API and verify independent instances
        assertEquals(0, ComplicationDataHub.addComplicationToComplicationGrid(instA, "comp_battery"))
        assertEquals(1, ComplicationDataHub.addComplicationToComplicationGrid(instA, "comp_cpu"))
        assertEquals(2, ComplicationDataHub.addComplicationToComplicationGrid(instA, "comp_ram"))
        assertEquals(3, ComplicationDataHub.addComplicationToComplicationGrid(instA, "comp_storage"))
        // Deduplication returns existing index
        assertEquals(1, ComplicationDataHub.addComplicationToComplicationGrid(instA, "comp_cpu"))

        ComplicationDataHub.setComplicationGridLayoutMode(instA, com.example.model.ComplicationGridLayoutMode.LIST)
        ComplicationDataHub.setComplicationGridSpacingDp(instA, 8)
        ComplicationDataHub.setComplicationGridShowBackgroundCard(instA, false)
        ComplicationDataHub.setComplicationGridShowListDividers(instA, false)

        // Instance B stays completely independent
        ComplicationDataHub.addComplicationToComplicationGrid(instB, "comp_timer")
        val cfgA = ComplicationDataHub.getComplicationGridConfig(instA)
        val cfgB = ComplicationDataHub.getComplicationGridConfig(instB)
        assertEquals(4, cfgA.assignedActiveCount)
        assertEquals(com.example.model.ComplicationGridLayoutMode.LIST, cfgA.layoutMode)
        assertEquals(8, cfgA.normalizedSpacingDp)
        assertFalse(cfgA.showBackgroundCard)
        assertFalse(cfgA.showListDividers)
        assertEquals(1, cfgB.assignedActiveCount)
        assertEquals(com.example.model.ComplicationGridLayoutMode.GRID, cfgB.layoutMode)
        assertTrue(cfgB.showBackgroundCard)

        // Dynamic reflow when a middle slot is disabled or removed
        ComplicationDataHub.setComplicationGridSlotEnabled(instA, 1, false)
        val afterDisable = ComplicationDataHub.getComplicationGridConfig(instA)
        assertEquals(3, afterDisable.assignedActiveCount)
        assertEquals(listOf("comp_battery", "comp_ram", "comp_storage"), afterDisable.reflowedActiveSlots.map { it.complicationId })

        ComplicationDataHub.setComplicationGridSlotComplication(instA, 2, null)
        val afterRemove = ComplicationDataHub.getComplicationGridConfig(instA)
        assertEquals(2, afterRemove.assignedActiveCount)
        assertEquals(listOf("comp_battery", "comp_storage"), afterRemove.reflowedActiveSlots.map { it.complicationId })

        // Verify Grid aspect-ratio row builder
        assertEquals(listOf(listOf(0, 1), listOf(2, 3)), computeComplicationGridRows(4, 160f, 160f))
        assertEquals(listOf(listOf(0, 1), listOf(2)), computeComplicationGridRows(3, 160f, 160f))
        assertEquals(listOf(listOf(0, 1, 2)), computeComplicationGridRows(3, 240f, 80f))
        assertEquals(listOf(listOf(0, 1)), computeComplicationGridRows(2, 160f, 160f))
        assertEquals(listOf(listOf(0), listOf(1)), computeComplicationGridRows(2, 80f, 180f))

        // Verify backup export/import round-trip preserves Complication Grid state
        val exported = ComplicationDataHub.exportBackupJson(ctx)
        ComplicationDataHub.deleteComplicationInstanceData(instA)
        assertEquals(0, ComplicationDataHub.getComplicationGridConfig(instA).assignedActiveCount)
        ComplicationDataHub.importBackupJson(ctx, exported)
        val restored = ComplicationDataHub.getComplicationGridConfig(instA)
        assertEquals(2, restored.assignedActiveCount)
        assertEquals(com.example.model.ComplicationGridLayoutMode.LIST, restored.layoutMode)
        assertEquals(8, restored.normalizedSpacingDp)
        assertFalse(restored.showBackgroundCard)

        // Split Quadrants layout mode persists per instance
        ComplicationDataHub.setComplicationGridLayoutMode(
            instB,
            com.example.model.ComplicationGridLayoutMode.SPLIT_QUADRANTS
        )
        assertEquals(
            com.example.model.ComplicationGridLayoutMode.SPLIT_QUADRANTS,
            ComplicationDataHub.getComplicationGridConfig(instB).layoutMode
        )
        assertEquals(
            com.example.model.ComplicationGridLayoutMode.LIST,
            ComplicationDataHub.getComplicationGridConfig(instA).layoutMode
        )
    }

    @Test
    fun complicationGrid_composeRender_reflow_listMode_andNestedClickRouting() {
        val batteryTile = QsTileModel(
            id = "comp_battery",
            label = "Battery",
            subtitle = "84%",
            iconVector = Icons.Default.BatteryFull,
            state = TileState.ACTIVE,
            isVisible = true,
            category = TileCategory.COMPLICATION,
            complicationSpec = com.example.model.ComplicationTileModel(
                id = "comp_battery",
                title = "Battery",
                subline = "84%",
                progress = 0.84f,
                icon = Icons.Default.BatteryFull,
                isActive = true
            )
        )
        val cpuTile = QsTileModel(
            id = "comp_cpu",
            label = "CPU",
            subtitle = "32%",
            iconVector = Icons.Default.Memory,
            state = TileState.INACTIVE,
            isVisible = true,
            category = TileCategory.COMPLICATION,
            complicationSpec = com.example.model.ComplicationTileModel(
                id = "comp_cpu",
                title = "CPU",
                subline = "32%",
                progress = 0.32f,
                icon = Icons.Default.Memory,
                isActive = false
            )
        )
        val ramTile = QsTileModel(
            id = "comp_ram",
            label = "RAM",
            subtitle = "61%",
            iconVector = Icons.Default.Storage,
            state = TileState.INACTIVE,
            isVisible = true,
            category = TileCategory.COMPLICATION,
            complicationSpec = com.example.model.ComplicationTileModel(
                id = "comp_ram",
                title = "RAM",
                subline = "61%",
                progress = 0.61f,
                icon = Icons.Default.Storage,
                isActive = false
            )
        )
        val tilesMap = mapOf(
            batteryTile.id to batteryTile,
            cpuTile.id to cpuTile,
            ramTile.id to ramTile
        )
        val clickedIds = mutableListOf<String>()

        // Slot 1 (CPU) is disabled -> dynamically reflows to 2 active slots (Slot 0 Battery & Slot 2 RAM)
        val gridCfg = com.example.model.ComplicationGridConfig(
            slotComplicationIds = listOf("comp_battery", "comp_cpu", "comp_ram", null),
            slotEnabled = listOf(true, false, true, true),
            layoutMode = com.example.model.ComplicationGridLayoutMode.GRID,
            spacingDp = 4,
            showBackgroundCard = true
        )
        val splitCfg = gridCfg.withLayoutMode(com.example.model.ComplicationGridLayoutMode.SPLIT_QUADRANTS)
        val listCfg = gridCfg.withLayoutMode(com.example.model.ComplicationGridLayoutMode.LIST)
        val emptyCfg = com.example.model.ComplicationGridConfig()

        composeRule.setContent {
            com.example.ui.theme.QuickPanelTheme(darkTheme = true) {
                androidx.compose.foundation.layout.Column {
                    ComplicationGridCard(
                        tileId = "cg_grid",
                        config = gridCfg,
                        tilesById = tilesMap,
                        cornerDp = 16f,
                        accentColor = Color(0xFF4285F4),
                        inactiveTrackColor = Color(0xFF333333),
                        isInteractive = true,
                        onSlotComplicationClick = { clickedIds.add(it.id) },
                        modifier = androidx.compose.ui.Modifier.size(width = 180.dp, height = 140.dp)
                    )
                    ComplicationGridCard(
                        tileId = "cg_split",
                        config = splitCfg,
                        tilesById = tilesMap,
                        cornerDp = 16f,
                        accentColor = Color(0xFF4285F4),
                        inactiveTrackColor = Color(0xFF333333),
                        isInteractive = true,
                        onSlotComplicationClick = { clickedIds.add(it.id) },
                        modifier = androidx.compose.ui.Modifier.size(width = 180.dp, height = 140.dp)
                    )
                    ComplicationGridCard(
                        tileId = "cg_list",
                        config = listCfg,
                        tilesById = tilesMap,
                        cornerDp = 16f,
                        accentColor = Color(0xFF4285F4),
                        inactiveTrackColor = Color(0xFF333333),
                        isInteractive = true,
                        onSlotComplicationClick = { clickedIds.add(it.id) },
                        modifier = androidx.compose.ui.Modifier.size(width = 180.dp, height = 140.dp)
                    )
                    ComplicationGridCard(
                        tileId = "cg_empty",
                        config = emptyCfg,
                        tilesById = tilesMap,
                        cornerDp = 16f,
                        accentColor = Color(0xFF4285F4),
                        inactiveTrackColor = Color(0xFF333333),
                        isInteractive = true,
                        onSlotComplicationClick = { clickedIds.add(it.id) },
                        modifier = androidx.compose.ui.Modifier.size(width = 160.dp, height = 120.dp)
                    )
                }
            }
        }

        // Grid mode renders reflowed count = 2 (slots 0 & 2 only; disabled slot 1 omitted!)
        composeRule.onNodeWithTag("comp_grid_mode_cg_grid_grid").assertExists()
        composeRule.onNodeWithTag("comp_grid_active_count_cg_grid_2").assertExists()
        composeRule.onNodeWithTag("comp_grid_slot_cg_grid_0").assertExists()
        composeRule.onNodeWithTag("comp_grid_slot_cg_grid_1").assertDoesNotExist()
        composeRule.onNodeWithTag("comp_grid_slot_cg_grid_2").assertExists()

        // Split Quadrants mode renders reflowed count = 2 with exact tile-themed quadrant slots
        composeRule.onNodeWithTag("comp_grid_mode_cg_split_split_quadrants").assertExists()
        composeRule.onNodeWithTag("comp_grid_active_count_cg_split_2").assertExists()
        composeRule.onNodeWithTag("comp_grid_slot_cg_split_0").assertExists()
        composeRule.onNodeWithTag("comp_grid_slot_cg_split_1").assertDoesNotExist()
        composeRule.onNodeWithTag("comp_grid_slot_cg_split_2").assertExists()

        // List mode renders cleanly with reflowed count = 2
        composeRule.onNodeWithTag("comp_grid_mode_cg_list_list").assertExists()
        composeRule.onNodeWithTag("comp_grid_active_count_cg_list_2").assertExists()
        composeRule.onNodeWithTag("comp_grid_slot_cg_list_0").assertExists()
        composeRule.onNodeWithTag("comp_grid_slot_cg_list_2").assertExists()

        // Empty state renders without triggering any click action
        composeRule.onNodeWithTag("comp_grid_empty_state_cg_empty").assertExists()

        // Clicking a nested complication dispatches directly to that complication
        composeRule.onNodeWithTag("comp_grid_slot_cg_grid_0").performClick()
        composeRule.onNodeWithTag("comp_grid_slot_cg_split_0").performClick()
        composeRule.onNodeWithTag("comp_grid_slot_cg_list_2").performClick()
        assertEquals(listOf("comp_battery", "comp_battery", "comp_ram"), clickedIds)
    }

    @Test
    fun photoComplication_multiInstancePersistenceAndCleanupOnlyOnDelete() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        ComplicationDataHub.init(context)

        val id1 = "comp_photo__inst_1"
        val id2 = "comp_photo__inst_2"
        assertTrue(com.example.model.isPhotoComplicationId(id1))
        assertTrue(com.example.model.isMultiInstanceSupportedComplication(id1))
        assertEquals(RichComplicationWidgetKind.PHOTO, resolveRichComplicationWidgetKind(id1, 1, 1))
        assertEquals(RichComplicationWidgetKind.PHOTO, resolveRichComplicationWidgetKind(id1, 2, 2))

        val file1 = java.io.File(context.filesDir, "comp_img_comp_photo__inst_1.png").apply {
            writeBytes(byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47))
        }
        val file2 = java.io.File(context.filesDir, "comp_img_comp_photo__inst_2.png").apply {
            writeBytes(byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47))
        }

        ComplicationDataHub.setPhotoComplicationImage(id1, file1.absolutePath)
        ComplicationDataHub.setPhotoComplicationScaleType(id1, com.example.model.PhotoComplicationScaleType.FIT)
        ComplicationDataHub.setPhotoComplicationShape(id1, com.example.model.PhotoComplicationShape.PILL_CIRCLE)
        ComplicationDataHub.setPhotoComplicationTintAlpha(id1, 0.25f)
        ComplicationDataHub.setPhotoComplicationBorderOverlay(id1, true)

        ComplicationDataHub.setPhotoComplicationImage(id2, file2.absolutePath)
        ComplicationDataHub.setPhotoComplicationScaleType(id2, com.example.model.PhotoComplicationScaleType.CROP)
        ComplicationDataHub.setPhotoComplicationShape(id2, com.example.model.PhotoComplicationShape.SHARP)

        val snap = ComplicationDataHub.snapshot.value
        val cfg1 = snap.photoFor(id1)
        val cfg2 = snap.photoFor(id2)
        assertEquals(file1.absolutePath, cfg1.imagePath)
        assertEquals(com.example.model.PhotoComplicationScaleType.FIT, cfg1.scaleType)
        assertEquals(com.example.model.PhotoComplicationShape.PILL_CIRCLE, cfg1.shape)
        assertEquals(0.25f, cfg1.safeTintAlpha, 0.001f)
        assertTrue(cfg1.showBorderOverlay)

        assertEquals(file2.absolutePath, cfg2.imagePath)
        assertEquals(com.example.model.PhotoComplicationScaleType.CROP, cfg2.scaleType)
        assertEquals(com.example.model.PhotoComplicationShape.SHARP, cfg2.shape)
        assertFalse(cfg2.showBorderOverlay)

        // Deleting instance 1 deletes ONLY file1 and leaves file2 untouched
        ComplicationDataHub.deleteComplicationInstanceData(id1)
        assertFalse(file1.exists())
        assertTrue(file2.exists())
        assertEquals(file2.absolutePath, ComplicationDataHub.snapshot.value.photoFor(id2).imagePath)

        // Clean up instance 2
        ComplicationDataHub.deleteComplicationInstanceData(id2)
        assertFalse(file2.exists())
    }

    @Test
    fun textNameComplication_bundledFontsCustomValidationAndCombinedBadge() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        ComplicationDataHub.init(context)

        // Verify Default + all 10 clean bundled Google Fonts (total 11 entries) resolve cleanly
        assertEquals(11, com.example.model.BundledComplicationFont.entries.size)
        com.example.model.BundledComplicationFont.entries.forEach { font ->
            val resolved = com.example.system.DecorativeComplicationStorage.resolveBundledFontFamily(
                font = font,
                weight = com.example.model.TextComplicationWeight.MEDIUM
            )
            if (font == com.example.model.BundledComplicationFont.DEFAULT) {
                assertEquals(androidx.compose.ui.text.font.FontFamily.Default, resolved)
            } else {
                assertFalse("Font ${font.label} should not fall back to Default", resolved == androidx.compose.ui.text.font.FontFamily.Default)
            }
        }

        // Corrupt font file must fail validation
        val fontsDir = java.io.File(context.filesDir, "fonts").apply { mkdirs() }
        val corruptFont = java.io.File(fontsDir, "corrupt_test.ttf").apply {
            writeText("NOT_A_VALID_TTF_OR_OTF_FILE")
        }
        assertFalse(com.example.system.DecorativeComplicationStorage.validateFontFile(corruptFont))
        corruptFont.delete()

        val id1 = "comp_text_name__inst_1"
        val id2 = "comp_text_name__inst_2"
        assertTrue(com.example.model.isTextNameComplicationId(id1))
        assertEquals(RichComplicationWidgetKind.TEXT_NAME, resolveRichComplicationWidgetKind(id1, 1, 1))

        val badgeFile1 = java.io.File(context.filesDir, "comp_badge_img_comp_text_name__inst_1.png").apply {
            writeBytes(byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47))
        }
        val fakeCustomFont = java.io.File(fontsDir, "font_inst1_123_custom.ttf").apply {
            writeBytes(byteArrayOf(0x00, 0x01, 0x00, 0x00, 0x00, 0x01, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00))
        }

        ComplicationDataHub.setTextNameText(id1, "Alex Rivera")
        ComplicationDataHub.setTextNameBundledFont(id1, com.example.model.BundledComplicationFont.JETBRAINS_MONO)
        ComplicationDataHub.setTextNameFontWeight(id1, com.example.model.TextComplicationWeight.MEDIUM)
        ComplicationDataHub.setTextNameFontSizeSp(id1, 22)
        ComplicationDataHub.setTextNameAlignment(id1, com.example.model.TextComplicationAlignment.START)
        ComplicationDataHub.setTextNameColorMode(id1, com.example.model.TextComplicationColorMode.MONET_ACCENT)
        ComplicationDataHub.setTextNameBackgroundMode(id1, com.example.model.TextComplicationBackgroundMode.TRANSLUCENT)
        ComplicationDataHub.setTextNameBadgeModeEnabled(id1, true)
        ComplicationDataHub.setTextNameBadgeImage(id1, badgeFile1.absolutePath)

        ComplicationDataHub.setTextNameText(id2, "Focus Mode")
        ComplicationDataHub.setTextNameCustomFont(id2, fakeCustomFont.absolutePath, "MySans.ttf")
        ComplicationDataHub.setTextNameBackgroundMode(id2, com.example.model.TextComplicationBackgroundMode.TRANSPARENT)

        val snap = ComplicationDataHub.snapshot.value
        val c1 = snap.textNameFor(id1)
        val c2 = snap.textNameFor(id2)
        assertEquals("Alex Rivera", c1.resolvedText)
        assertEquals(com.example.model.BundledComplicationFont.JETBRAINS_MONO.id, c1.fontId)
        assertEquals(com.example.model.TextComplicationWeight.MEDIUM, c1.fontWeight)
        assertEquals(22, c1.safeFontSizeSp)
        assertEquals(com.example.model.TextComplicationAlignment.START, c1.alignment)
        assertEquals(com.example.model.TextComplicationColorMode.MONET_ACCENT, c1.colorMode)
        assertEquals(com.example.model.TextComplicationBackgroundMode.TRANSLUCENT, c1.backgroundMode)
        assertTrue(c1.badgeModeEnabled)
        assertEquals(badgeFile1.absolutePath, c1.badgeImagePath)

        assertEquals("Focus Mode", c2.resolvedText)
        assertTrue(c2.usingCustomFont)
        assertEquals("MySans.ttf", c2.activeFontDisplayName)
        assertEquals(com.example.model.TextComplicationBackgroundMode.TRANSPARENT, c2.backgroundMode)

        // Removing custom font resets to default and deletes the unused font file
        ComplicationDataHub.clearTextNameCustomFont(id2)
        assertFalse(ComplicationDataHub.snapshot.value.textNameFor(id2).usingCustomFont)
        assertFalse(fakeCustomFont.exists())

        // Deleting instance 1 cleans up its badge avatar file
        ComplicationDataHub.deleteComplicationInstanceData(id1)
        assertFalse(badgeFile1.exists())
        ComplicationDataHub.deleteComplicationInstanceData(id2)
    }

    @Test
    fun decorativeComplications_renderPhotoTextAndCombinedBadgeLayouts() {
        var photoClicked = 0
        var textClicked = 0

        composeRule.setContent {
            QuickPanelTheme(darkTheme = true) {
                androidx.compose.foundation.layout.Column {
                    PhotoComplicationCard(
                        tileId = "photo_card_1",
                        config = com.example.model.PhotoComplicationConfig(
                            shape = com.example.model.PhotoComplicationShape.PILL_CIRCLE,
                            showBorderOverlay = true
                        ),
                        cornerDp = 18f,
                        accentColor = Color(0xFF4285F4),
                        inactiveTrackColor = Color(0xFF333333),
                        isInteractive = true,
                        onCardClick = { photoClicked++ },
                        modifier = androidx.compose.ui.Modifier.size(width = 140.dp, height = 84.dp)
                    )
                    TextNameComplicationCard(
                        tileId = "text_plain_1",
                        config = com.example.model.TextNameComplicationConfig(
                            text = "Studio Pro",
                            fontId = com.example.model.BundledComplicationFont.INTER.id,
                            fontWeight = com.example.model.TextComplicationWeight.BOLD,
                            fontSizeSp = 20,
                            backgroundMode = com.example.model.TextComplicationBackgroundMode.SOLID
                        ),
                        cornerDp = 18f,
                        accentColor = Color(0xFF4285F4),
                        inactiveTrackColor = Color(0xFF333333),
                        isInteractive = true,
                        onCardClick = { textClicked++ },
                        modifier = androidx.compose.ui.Modifier.size(width = 160.dp, height = 64.dp)
                    )
                    TextNameComplicationCard(
                        tileId = "badge_wide_1",
                        config = com.example.model.TextNameComplicationConfig(
                            text = "Jordan",
                            fontId = com.example.model.BundledComplicationFont.OUTFIT.id,
                            badgeModeEnabled = true
                        ),
                        cornerDp = 18f,
                        accentColor = Color(0xFF4285F4),
                        inactiveTrackColor = Color(0xFF333333),
                        isInteractive = true,
                        modifier = androidx.compose.ui.Modifier.size(width = 180.dp, height = 68.dp)
                    )
                    TextNameComplicationCard(
                        tileId = "badge_tall_1",
                        config = com.example.model.TextNameComplicationConfig(
                            text = "Taylor",
                            fontId = com.example.model.BundledComplicationFont.SPACE_GROTESK.id,
                            badgeModeEnabled = true
                        ),
                        cornerDp = 18f,
                        accentColor = Color(0xFF4285F4),
                        inactiveTrackColor = Color(0xFF333333),
                        isInteractive = true,
                        modifier = androidx.compose.ui.Modifier.size(width = 96.dp, height = 128.dp)
                    )
                }
            }
        }

        composeRule.onNodeWithTag("photo_complication_photo_card_1").assertExists().performClick()
        composeRule.onNodeWithTag("text_name_complication_text_plain_1").assertExists().performClick()
        composeRule.onNodeWithText("Studio Pro").assertIsDisplayed()
        composeRule.onNodeWithTag("text_name_badge_row_badge_wide_1", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithTag("text_name_badge_col_badge_tall_1", useUnmergedTree = true).assertExists()
        assertEquals(1, photoClicked)
        assertEquals(1, textClicked)
    }

    @Test
    @Config(qualifiers = "w411dp-h840dp-xxhdpi")
    fun tileCustomizer_1x1Complication_excludesEmbeddedComplicationScreenAndActions() {
        val luxTile = QsTileModel(
            id = "comp_lux",
            label = "Lux Meter",
            subtitle = "120 lx",
            state = TileState.ACTIVE,
            category = TileCategory.COMPLICATION,
            iconVector = Icons.Default.GridView
        )

        composeRule.setContent {
            QuickPanelTheme(darkTheme = true) {
                UnifiedTileCustomizePopup(
                    tile = luxTile,
                    colSpan = 1,
                    rowSpan = 1,
                    currentPerTileShapeId = null,
                    globalShapeId = "circle",
                    currentLargeStyle = null,
                    currentCornerStyle = null,
                    currentBrightnessSliderStyle = com.example.model.BrightnessTileSliderStyle.MATERIAL_3,
                    globalReplaceXmlWithRounded = false,
                    globalActiveCornerDp = 20f,
                    globalInactiveCornerDp = 20f,
                    onSelectShape = {},
                    onLargeStyleChange = {},
                    onCornerStyleChange = {},
                    onSelectBrightnessSliderStyle = {},
                    onDismiss = {}
                )
            }
        }
        composeRule.waitForIdle()

        // Settings/Options tab and embedded long-tap complication screen are both removed
        assertEquals(
            0,
            composeRule.onAllNodesWithTag("unified_tile_tab_options").fetchSemanticsNodes().size
        )

        composeRule.onNodeWithTag("unified_tile_tab_inside").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        assertEquals(
            0,
            composeRule.onAllNodesWithTag("unified_tile_cat_comp_options_main").fetchSemanticsNodes().size
        )
        assertEquals(
            0,
            composeRule.onAllNodesWithTag("unified_tile_cat_comp_options_actions").fetchSemanticsNodes().size
        )
        composeRule.onNodeWithTag("unified_tile_cat_comp_inside_elements").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w411dp-h840dp-xxhdpi")
    fun tileCustomizer_compGridContainerLivesInInsideTabWithoutEmbeddedComplicationScreen() {
        val compGridTile = QsTileModel(
            id = "comp_comp_grid__inst_1",
            label = "Complication Grid",
            subtitle = "Grid",
            state = TileState.ACTIVE,
            category = TileCategory.COMPLICATION,
            iconVector = Icons.Default.GridView
        )
        composeRule.setContent {
            QuickPanelTheme(darkTheme = true) {
                UnifiedTileCustomizePopup(
                    tile = compGridTile,
                    colSpan = 2,
                    rowSpan = 2,
                    currentPerTileShapeId = null,
                    globalShapeId = "circle",
                    currentLargeStyle = null,
                    currentCornerStyle = null,
                    currentBrightnessSliderStyle = com.example.model.BrightnessTileSliderStyle.MATERIAL_3,
                    globalReplaceXmlWithRounded = false,
                    globalActiveCornerDp = 20f,
                    globalInactiveCornerDp = 20f,
                    onSelectShape = {},
                    onLargeStyleChange = {},
                    onCornerStyleChange = {},
                    onSelectBrightnessSliderStyle = {},
                    onDismiss = {}
                )
            }
        }
        composeRule.waitForIdle()

        assertEquals(
            0,
            composeRule.onAllNodesWithTag("unified_tile_tab_options").fetchSemanticsNodes().size
        )

        composeRule.onNodeWithTag("unified_tile_tab_inside").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("unified_tile_cat_comp_grid_layout").assertIsDisplayed()
        assertEquals(
            0,
            composeRule.onAllNodesWithTag("unified_tile_cat_comp_options_main").fetchSemanticsNodes().size
        )
    }

    @Test
    @Config(qualifiers = "w411dp-h840dp-xxhdpi")
    fun tileCustomizer_richComplicationQuickConfigure_opensStandaloneMicroWindow() {
        ComplicationDataHub.closeMicroWindow()
        var dismissed = false
        val textTile = QsTileModel(
            id = "comp_text_name__inst_1",
            label = "Text / Name",
            subtitle = "Default",
            state = TileState.ACTIVE,
            category = TileCategory.COMPLICATION,
            iconVector = Icons.Default.GridView
        )

        composeRule.setContent {
            QuickPanelTheme(darkTheme = true) {
                UnifiedTileCustomizePopup(
                    tile = textTile,
                    colSpan = 2,
                    rowSpan = 1,
                    currentPerTileShapeId = null,
                    globalShapeId = "circle",
                    currentLargeStyle = null,
                    currentCornerStyle = null,
                    currentBrightnessSliderStyle = com.example.model.BrightnessTileSliderStyle.MATERIAL_3,
                    globalReplaceXmlWithRounded = false,
                    globalActiveCornerDp = 20f,
                    globalInactiveCornerDp = 20f,
                    onSelectShape = {},
                    onLargeStyleChange = {},
                    onCornerStyleChange = {},
                    onSelectBrightnessSliderStyle = {},
                    onDismiss = { dismissed = true }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("rich_comp_open_config_btn").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        assertTrue("Quick configure should dismiss tile style editor and open standalone micro-window", dismissed)
        assertEquals(ComplicationMicroWindowType.TEXT_NAME, ComplicationDataHub.activeMicroWindow.value)
        assertEquals("comp_text_name__inst_1", ComplicationDataHub.activeMicroWindowTileId.value)
        ComplicationDataHub.closeMicroWindow()
    }

    @Test
    @Config(qualifiers = "w411dp-h840dp-xxhdpi")
    fun tileCustomizer_regularQsTile_doesNotShowComplicationOptionsTab() {
        val wifiTile = QsTileModel(
            id = "wifi",
            label = "Wi-Fi",
            subtitle = "On",
            state = TileState.ACTIVE,
            category = TileCategory.CONNECTIVITY,
            iconVector = Icons.Default.Wifi
        )

        composeRule.setContent {
            QuickPanelTheme(darkTheme = true) {
                UnifiedTileCustomizePopup(
                    tile = wifiTile,
                    colSpan = 1,
                    rowSpan = 1,
                    currentPerTileShapeId = null,
                    globalShapeId = "circle",
                    currentLargeStyle = null,
                    currentCornerStyle = null,
                    currentBrightnessSliderStyle = com.example.model.BrightnessTileSliderStyle.MATERIAL_3,
                    globalReplaceXmlWithRounded = false,
                    globalActiveCornerDp = 20f,
                    globalInactiveCornerDp = 20f,
                    onSelectShape = {},
                    onLargeStyleChange = {},
                    onCornerStyleChange = {},
                    onSelectBrightnessSliderStyle = {},
                    onDismiss = {}
                )
            }
        }

        assertEquals(
            0,
            composeRule.onAllNodesWithTag("unified_tile_tab_options").fetchSemanticsNodes().size
        )
    }
}





