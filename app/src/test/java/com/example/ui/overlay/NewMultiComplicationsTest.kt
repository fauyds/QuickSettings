package com.example.ui.overlay

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.model.COMP_NOTIFICATION_RADAR_BASE_ID
import com.example.model.COMP_RANDOMIZER_BASE_ID
import com.example.model.COMP_TILT_FLUID_BASE_ID
import com.example.model.MULTI_INSTANCE_COMPLICATION_BASE_IDS
import com.example.model.NotificationItem
import com.example.model.NotificationRadarComplicationConfig
import com.example.model.NotificationRadarFilterMode
import com.example.model.NotificationRadarMode
import com.example.model.NotificationRadarTapAction
import com.example.model.QsTileModel
import com.example.model.RandomizerMode
import com.example.model.TileCategory
import com.example.model.TileState
import com.example.model.TiltFluidColorMode
import com.example.model.TiltFluidComplicationConfig
import com.example.model.TiltFluidFillMode
import com.example.model.isMultiInstanceSupportedComplication
import com.example.service.ComplicationMediaPickerBridge
import com.example.system.ComplicationDataHub
import com.example.system.ComplicationMicroWindowType
import com.example.system.TiltSensorBus
import com.example.ui.theme.QuickPanelTheme
import com.example.ui.tile.PhotoComplicationMicroContent
import com.example.ui.tile.TiltFluidMicroContent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar
import kotlin.math.abs
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class NewMultiComplicationsTest {

    @get:Rule
    val composeRule = createComposeRule()

    // =========================================================================
    // 1. Randomizer / RNG Multi-Complication
    // =========================================================================

    @Test
    fun randomizer_modesBoundsCustomListIsolationAndJsonRoundTrip() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        ComplicationDataHub.init(context)

        assertFalse(COMP_RANDOMIZER_BASE_ID in MULTI_INSTANCE_COMPLICATION_BASE_IDS)
        assertFalse(isMultiInstanceSupportedComplication(COMP_RANDOMIZER_BASE_ID))

        val coinInst = "comp_randomizer__inst_coin"
        val diceInst = "comp_randomizer__inst_dice"
        val listInst = "comp_randomizer__inst_list"

        // Coin Flip mode
        ComplicationDataHub.setRandomizerTitle(context, coinInst, "Coin")
        ComplicationDataHub.setRandomizerMode(context, coinInst, RandomizerMode.COIN_FLIP)
        val coinRoll = ComplicationDataHub.rollRandomizer(context, coinInst, Random(42))
        assertTrue(coinRoll == "Heads" || coinRoll == "Tails")
        assertEquals(coinRoll, ComplicationDataHub.getRandomizerConfig(coinInst).lastResult)

        // Random Number / Dice mode with bounds
        ComplicationDataHub.setRandomizerTitle(context, diceInst, "D20")
        ComplicationDataHub.setRandomizerMode(context, diceInst, RandomizerMode.RANDOM_NUMBER)
        ComplicationDataHub.setRandomizerBounds(context, diceInst, 1, 20)
        repeat(15) { i ->
            val rolled = ComplicationDataHub.rollRandomizer(context, diceInst, Random(i + 100)).toInt()
            assertTrue("Expected $rolled in 1..20", rolled in 1..20)
        }

        // Custom List Picker (mixed newline and comma separated)
        ComplicationDataHub.setRandomizerTitle(context, listInst, "Lunch")
        ComplicationDataHub.setRandomizerMode(context, listInst, RandomizerMode.CUSTOM_LIST)
        ComplicationDataHub.setRandomizerCustomItems(context, listInst, "Ramen, Tacos\nSushi\nPizza")
        ComplicationDataHub.setRandomizerHaptic(context, listInst, false)
        val parsed = ComplicationDataHub.getRandomizerConfig(listInst).parsedCustomItems
        assertEquals(listOf("Ramen", "Tacos", "Sushi", "Pizza"), parsed)
        val picked = ComplicationDataHub.rollRandomizer(context, listInst, Random(7))
        assertTrue(picked in parsed)

        // Micro-window routing
        assertTrue(ComplicationDataHub.opensMicroWindowOnLongClick(diceInst))
        assertTrue(ComplicationDataHub.openMicroWindowForTile(diceInst))
        assertEquals(ComplicationMicroWindowType.RANDOMIZER, ComplicationDataHub.activeMicroWindow.value)
        ComplicationDataHub.closeMicroWindow()

        // Portable JSON export & import round-trip preserves independent instances
        val json = ComplicationDataHub.exportPortableLayoutJson(context)
        ComplicationDataHub.deleteComplicationInstanceData(coinInst)
        ComplicationDataHub.deleteComplicationInstanceData(diceInst)
        ComplicationDataHub.deleteComplicationInstanceData(listInst)

        ComplicationDataHub.importPortableLayoutJson(context, json)
        assertEquals(RandomizerMode.COIN_FLIP, ComplicationDataHub.getRandomizerConfig(coinInst).mode)
        assertEquals(coinRoll, ComplicationDataHub.getRandomizerConfig(coinInst).lastResult)
        assertEquals(1, ComplicationDataHub.getRandomizerConfig(diceInst).safeMin)
        assertEquals(20, ComplicationDataHub.getRandomizerConfig(diceInst).safeMax)
        assertEquals(RandomizerMode.CUSTOM_LIST, ComplicationDataHub.getRandomizerConfig(listInst).mode)
        assertFalse(ComplicationDataHub.getRandomizerConfig(listInst).hapticsEnabled)
        assertEquals(picked, ComplicationDataHub.getRandomizerConfig(listInst).lastResult)
    }

    @Test
    fun randomizerCard_tapTriggersRollAndDisplaysResult() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        ComplicationDataHub.init(context)

        val tileId = "comp_randomizer__inst_ui"
        ComplicationDataHub.setRandomizerMode(context, tileId, RandomizerMode.COIN_FLIP)
        ComplicationDataHub.setRandomizerTitle(context, tileId, "Decision")

        var rollCalls = 0
        composeRule.setContent {
            QuickPanelTheme {
                RandomizerComplicationCard(
                    tile = QsTileModel(
                        id = tileId,
                        label = "Decision",
                        subtitle = "",
                        state = TileState.ACTIVE,
                        category = TileCategory.COMPLICATION
                    ),
                    colSpan = 2,
                    rowSpan = 1,
                    cornerDp = 22f,
                    accentColor = Color(0xFF4285F4),
                    inactiveTrackColor = Color(0xFF333333),
                    isInteractive = true,
                    tileWidth = 200.dp,
                    tileHeight = 74.dp,
                    shapeWidth = 200.dp,
                    shapeHeight = 74.dp,
                    onRoll = {
                        rollCalls += 1
                        ComplicationDataHub.rollRandomizer(context, tileId, Random(99))
                    }
                )
            }
        }

        composeRule.onNodeWithTag("randomizer_card_$tileId").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertEquals(1, rollCalls)
        val result = ComplicationDataHub.getRandomizerConfig(tileId).lastResult
        assertTrue(result == "Heads" || result == "Tails")
    }

    // =========================================================================
    // 2. Notification Radar / Counter Multi-Complication
    // =========================================================================

    @Test
    fun notificationRadar_dailyCounterMidnightRolloverFilteringAndJsonRoundTrip() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        ComplicationDataHub.init(context)

        assertFalse(COMP_NOTIFICATION_RADAR_BASE_ID in MULTI_INSTANCE_COMPLICATION_BASE_IDS)
        assertFalse(isMultiInstanceSupportedComplication(COMP_NOTIFICATION_RADAR_BASE_ID))

        val day1Ms = Calendar.getInstance().apply {
            set(2026, Calendar.JUNE, 10, 14, 30, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val day2Ms = Calendar.getInstance().apply {
            set(2026, Calendar.JUNE, 11, 0, 5, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        ComplicationDataHub.resetDailyNotificationCount(context, nowMs = day1Ms)
        assertEquals(0, ComplicationDataHub.dailyNotificationCount.value)

        // Count normal notifications, deduplicate same key+postTime, skip ongoing & group summary
        assertTrue(ComplicationDataHub.recordNotificationPosted(context, "k1", "com.chat.app", postTimeMs = 1000L, nowMs = day1Ms))
        assertFalse(ComplicationDataHub.recordNotificationPosted(context, "k1", "com.chat.app", postTimeMs = 1000L, nowMs = day1Ms))
        assertFalse(ComplicationDataHub.recordNotificationPosted(context, "k2", "com.sys.ongoing", postTimeMs = 1001L, isOngoing = true, nowMs = day1Ms))
        assertFalse(ComplicationDataHub.recordNotificationPosted(context, "k3", "com.chat.app", postTimeMs = 1002L, isGroupSummary = true, nowMs = day1Ms))
        assertTrue(ComplicationDataHub.recordNotificationPosted(context, "k4", "com.mail.app", postTimeMs = 1003L, nowMs = day1Ms))
        assertEquals(2, ComplicationDataHub.dailyNotificationCount.value)

        // Midnight date rollover resets previous day's total before counting the new day's notification
        assertTrue(ComplicationDataHub.recordNotificationPosted(context, "k5", "com.chat.app", postTimeMs = 2000L, nowMs = day2Ms))
        assertEquals(1, ComplicationDataHub.dailyNotificationCount.value)

        // Filtering & top-apps breakdown stats
        val sampleNotifs = listOf(
            NotificationItem("n1", 1, "com.chat.app", "Chat", "Hi", "Msg 1"),
            NotificationItem("n2", 2, "com.chat.app", "Chat", "Hi", "Msg 2"),
            NotificationItem("n3", 3, "com.mail.app", "Mail", "Inbox", "Update"),
            NotificationItem("n4", 4, "com.music.app", "Music", "Playing", "Song", isOngoing = true)
        )

        val defaultCfg = NotificationRadarComplicationConfig(ignoreOngoingAndSilent = true)
        val (activeAll, topAll) = computeNotificationRadarStats(sampleNotifs, defaultCfg)
        assertEquals(3, activeAll)
        assertEquals("com.chat.app", topAll.first().packageName)
        assertEquals(2, topAll.first().count)

        val allowCfg = NotificationRadarComplicationConfig(
            ignoreOngoingAndSilent = true,
            filterMode = NotificationRadarFilterMode.ALLOWLIST,
            filterPackages = listOf("com.mail.app")
        )
        val (activeAllow, topAllow) = computeNotificationRadarStats(sampleNotifs, allowCfg)
        assertEquals(1, activeAllow)
        assertEquals(listOf("com.mail.app"), topAllow.map { it.packageName })

        val blockCfg = NotificationRadarComplicationConfig(
            ignoreOngoingAndSilent = true,
            filterMode = NotificationRadarFilterMode.BLOCKLIST,
            filterPackages = listOf("com.chat.app")
        )
        val (activeBlock, _) = computeNotificationRadarStats(sampleNotifs, blockCfg)
        assertEquals(1, activeBlock)

        // Multi-instance config + JSON round-trip
        val instRadar = "comp_notification_radar__inst_work"
        ComplicationDataHub.setNotificationRadarTitle(context, instRadar, "Work Inbox")
        ComplicationDataHub.setNotificationRadarMode(context, instRadar, NotificationRadarMode.TOP_APPS)
        ComplicationDataHub.setNotificationRadarFilterMode(context, instRadar, NotificationRadarFilterMode.ALLOWLIST)
        ComplicationDataHub.setNotificationRadarFilteredPackages(context, instRadar, setOf("com.mail.app", "com.slack"))
        ComplicationDataHub.setNotificationRadarTapAction(context, instRadar, NotificationRadarTapAction.CLEAR_NOTIFICATIONS)

        val json = ComplicationDataHub.exportPortableLayoutJson(context)
        ComplicationDataHub.deleteComplicationInstanceData(instRadar)
        ComplicationDataHub.importPortableLayoutJson(context, json)

        val restored = ComplicationDataHub.getNotificationRadarConfig(instRadar)
        assertEquals("Work Inbox", restored.title)
        assertEquals(NotificationRadarMode.TOP_APPS, restored.mode)
        assertEquals(NotificationRadarFilterMode.ALLOWLIST, restored.filterMode)
        assertEquals(setOf("com.mail.app", "com.slack"), restored.normalizedFilterPackages)
        assertEquals(NotificationRadarTapAction.CLEAR_NOTIFICATIONS, restored.tapAction)
    }

    @Test
    fun notificationRadarCard_showsPermissionFallbackAndCombinedCounts() {
        val tileId = "comp_notification_radar__inst_ui"
        var granted by mutableStateOf(false)
        val cfg = NotificationRadarComplicationConfig(
            title = "Radar",
            mode = NotificationRadarMode.COMBINED
        )
        val items = listOf(
            NotificationItem("a", 1, "com.chat.app", "Chat", "A", "Hello"),
            NotificationItem("b", 2, "com.chat.app", "Chat", "B", "World"),
            NotificationItem("c", 3, "com.mail.app", "Mail", "C", "Inbox")
        )

        composeRule.setContent {
            QuickPanelTheme {
                NotificationRadarComplicationCard(
                    tile = QsTileModel(
                        id = tileId,
                        label = "Radar",
                        subtitle = "",
                        state = TileState.ACTIVE,
                        category = TileCategory.COMPLICATION
                    ),
                    configOverride = cfg,
                    notificationsOverride = items,
                    dailyCountOverride = 42,
                    permissionGrantedOverride = granted,
                    colSpan = 2,
                    rowSpan = 1,
                    cornerDp = 22f,
                    accentColor = Color(0xFF4285F4),
                    inactiveTrackColor = Color(0xFF333333),
                    isInteractive = true,
                    tileWidth = 220.dp,
                    tileHeight = 76.dp,
                    shapeWidth = 220.dp,
                    shapeHeight = 76.dp
                )
            }
        }

        // Permission missing -> fallback prompt displayed (inside card + external bottom subtitle)
        composeRule.onAllNodesWithText("Enable Access", substring = true).onFirst().assertIsDisplayed()

        // Permission granted -> combined active + daily count displayed (inside card + external bottom subtitle)
        granted = true
        composeRule.waitForIdle()
        composeRule.onAllNodesWithText("3 active • 42 today", substring = true)
            .assertCountEquals(2)
            .onFirst()
            .assertIsDisplayed()
    }

    // =========================================================================
    // 3. Tilt Fluid Pill Multi-Complication
    // =========================================================================

    @Test
    fun tiltFluid_fillStateSensorBusLifecycleIsolationAndJsonRoundTrip() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        ComplicationDataHub.init(context)
        TiltSensorBus.resetForTest()

        assertFalse(COMP_TILT_FLUID_BASE_ID in MULTI_INSTANCE_COMPLICATION_BASE_IDS)
        assertFalse(isMultiInstanceSupportedComplication(COMP_TILT_FLUID_BASE_ID))

        // Fill level & overlay label helper tests
        val batteryCfg = TiltFluidComplicationConfig(fillMode = TiltFluidFillMode.BATTERY)
        val (batFrac, batLabel) = resolveTiltFluidFillState(batteryCfg, batteryPercent = 64, isCharging = true)
        assertEquals(0.64f, batFrac, 0.001f)
        assertEquals("64% ⚡", batLabel)

        val fixedCfg = TiltFluidComplicationConfig(
            fillMode = TiltFluidFillMode.CUSTOM,
            customFillPercent = 45,
            customLabel = "Hydrate"
        )
        val (fixFrac, fixLabel) = resolveTiltFluidFillState(fixedCfg, batteryPercent = 90, isCharging = false)
        assertEquals(0.45f, fixFrac, 0.001f)
        assertEquals("Hydrate", fixLabel)

        // Ref-counted TiltSensorBus lease lifecycle
        assertEquals(0, TiltSensorBus.activeLeaseCount)
        TiltSensorBus.acquire(context)
        assertEquals(1, TiltSensorBus.activeLeaseCount)
        TiltSensorBus.acquire(context)
        assertEquals(2, TiltSensorBus.activeLeaseCount)
        TiltSensorBus.setSyntheticTiltForTest(0.55f)
        assertEquals(0.55f, TiltSensorBus.tiltX.value, 0.001f)
        TiltSensorBus.release()
        assertEquals(1, TiltSensorBus.activeLeaseCount)
        TiltSensorBus.release()
        assertEquals(0, TiltSensorBus.activeLeaseCount)

        // Per-instance persistence + portable JSON export/import
        val instFluid = "comp_tilt_fluid__inst_wave"
        ComplicationDataHub.setTiltFluidFillMode(context, instFluid, TiltFluidFillMode.CUSTOM)
        ComplicationDataHub.setTiltFluidCustomPercent(context, instFluid, 72)
        ComplicationDataHub.setTiltFluidColorMode(context, instFluid, TiltFluidColorMode.GRADIENT)
        ComplicationDataHub.setTiltFluidGradientColors(context, instFluid, 0xFF00BCD4.toInt(), 0xFF1E3A8A.toInt())
        ComplicationDataHub.setTiltFluidSloshiness(context, instFluid, 0.85f)
        ComplicationDataHub.setTiltFluidParticleSize(context, instFluid, 0.22f)
        ComplicationDataHub.setTiltFluidShowOverlayLabel(context, instFluid, false)
        ComplicationDataHub.setTiltFluidCustomLabel(context, instFluid, "Ocean")

        val json = ComplicationDataHub.exportPortableLayoutJson(context)
        ComplicationDataHub.deleteComplicationInstanceData(instFluid)
        ComplicationDataHub.importPortableLayoutJson(context, json)

        val restored = ComplicationDataHub.getTiltFluidConfig(instFluid)
        assertEquals(TiltFluidFillMode.CUSTOM, restored.fillMode)
        assertEquals(72, restored.safeCustomFillPercent)
        assertEquals(TiltFluidColorMode.GRADIENT, restored.colorMode)
        assertEquals(0xFF00BCD4.toInt(), restored.gradientTopArgb)
        assertEquals(0xFF1E3A8A.toInt(), restored.gradientBottomArgb)
        assertEquals(0.85f, restored.safeSloshiness, 0.01f)
        assertEquals(0.22f, restored.safeParticleSize, 0.01f)
        assertEquals("Fine", restored.particleSizeLabel)
        assertFalse(restored.showLabel)
        assertEquals("Ocean", restored.customLabel)
    }

    @Test
    fun tiltFluidCard_acquiresAndReleasesSensorLeaseWithVisibility() {
        TiltSensorBus.resetForTest()
        composeRule.mainClock.autoAdvance = false
        val tileId = "comp_tilt_fluid__inst_ui"
        var visible by mutableStateOf(true)

        composeRule.setContent {
            QuickPanelTheme {
                if (visible) {
                    TiltFluidComplicationCard(
                        tile = QsTileModel(
                            id = tileId,
                            label = "Tilt Fluid",
                            subtitle = "",
                            state = TileState.ACTIVE,
                            category = TileCategory.COMPLICATION
                        ),
                        configOverride = TiltFluidComplicationConfig(
                            fillMode = TiltFluidFillMode.BATTERY,
                            showLabel = true
                        ),
                        batteryPercentOverride = 82,
                        isChargingOverride = true,
                        colSpan = 2,
                        rowSpan = 1,
                        cornerDp = 24f,
                        accentColor = Color(0xFF2196F3),
                        inactiveTrackColor = Color(0xFF333333),
                        isInteractive = true,
                        tileWidth = 210.dp,
                        tileHeight = 76.dp,
                        shapeWidth = 210.dp,
                        shapeHeight = 76.dp
                    )
                }
            }
        }

        composeRule.mainClock.advanceTimeByFrame()
        composeRule.mainClock.advanceTimeBy(32L)
        composeRule.onNodeWithTag("tilt_fluid_card_$tileId").assertIsDisplayed()
        composeRule.onAllNodesWithText("82% ⚡").assertCountEquals(2).onFirst().assertIsDisplayed()
        assertEquals(1, TiltSensorBus.activeLeaseCount)

        // Closing/hiding tile immediately unregisters the accelerometer/gravity lease
        visible = false
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.mainClock.advanceTimeBy(32L)
        assertEquals(0, TiltSensorBus.activeLeaseCount)
    }

    @Test
    fun notificationRadarAndTiltFluid_showBottomLabelAndSubtitleWhenLargerThan1x1() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        ComplicationDataHub.init(context)
        TiltSensorBus.resetForTest()
        composeRule.mainClock.autoAdvance = false

        val radarId = "comp_notification_radar__inst_wide_lbl"
        val fluidId = "comp_tilt_fluid__inst_wide_lbl"

        val sampleNotifs = listOf(
            NotificationItem("n1", 1, "com.chat.app", "Chat", "Hi", "Msg 1"),
            NotificationItem("n2", 2, "com.chat.app", "Chat", "Hi", "Msg 2")
        )

        val randomizerId = "comp_randomizer__inst_wide_lbl"
        ComplicationDataHub.setRandomizerTitle(context, randomizerId, "Dice Wide")
        ComplicationDataHub.setRandomizerMode(context, randomizerId, RandomizerMode.COIN_FLIP)
        val rolledCoin = ComplicationDataHub.rollRandomizer(context, randomizerId, Random(42))

        composeRule.setContent {
            QuickPanelTheme {
                androidx.compose.foundation.layout.Column {
                    NotificationRadarComplicationCard(
                        tile = QsTileModel(
                            id = radarId,
                            label = "Alerts Wide",
                            subtitle = "",
                            state = TileState.ACTIVE,
                            category = TileCategory.COMPLICATION
                        ),
                        configOverride = NotificationRadarComplicationConfig(
                            title = "Alerts Wide",
                            mode = NotificationRadarMode.ACTIVE_UNREAD
                        ),
                        notificationsOverride = sampleNotifs,
                        dailyCountOverride = 0,
                        permissionGrantedOverride = true,
                        colSpan = 2,
                        rowSpan = 1,
                        cornerDp = 22f,
                        accentColor = Color(0xFF4285F4),
                        inactiveTrackColor = Color(0xFF333333),
                        isInteractive = true,
                        tileWidth = 220.dp,
                        tileHeight = 104.dp,
                        shapeWidth = 220.dp,
                        shapeHeight = 64.dp
                    )
                    TiltFluidComplicationCard(
                        tile = QsTileModel(
                            id = fluidId,
                            label = "Water Wide",
                            subtitle = "",
                            state = TileState.ACTIVE,
                            category = TileCategory.COMPLICATION
                        ),
                        configOverride = TiltFluidComplicationConfig(
                            fillMode = TiltFluidFillMode.BATTERY,
                            showLabel = true
                        ),
                        batteryPercentOverride = 75,
                        isChargingOverride = false,
                        colSpan = 2,
                        rowSpan = 1,
                        cornerDp = 24f,
                        accentColor = Color(0xFF2196F3),
                        inactiveTrackColor = Color(0xFF333333),
                        isInteractive = true,
                        tileWidth = 220.dp,
                        tileHeight = 104.dp,
                        shapeWidth = 220.dp,
                        shapeHeight = 64.dp
                    )
                    RandomizerComplicationCard(
                        tile = QsTileModel(
                            id = randomizerId,
                            label = "Dice Wide",
                            subtitle = "",
                            state = TileState.ACTIVE,
                            category = TileCategory.COMPLICATION
                        ),
                        colSpan = 2,
                        rowSpan = 1,
                        cornerDp = 22f,
                        accentColor = Color(0xFF8B5CF6),
                        inactiveTrackColor = Color(0xFF333333),
                        isInteractive = true,
                        tileWidth = 220.dp,
                        tileHeight = 104.dp,
                        shapeWidth = 220.dp,
                        shapeHeight = 64.dp
                    )
                }
            }
        }

        composeRule.mainClock.advanceTimeByFrame()
        composeRule.mainClock.advanceTimeBy(32L)
        composeRule.onAllNodesWithText("Alerts Wide").assertCountEquals(2).onLast().assertIsDisplayed()
        composeRule.onNodeWithText("2 active").assertIsDisplayed()
        composeRule.onNodeWithText("Water Wide").assertIsDisplayed()
        composeRule.onAllNodesWithText("75%").assertCountEquals(2).onLast().assertIsDisplayed()
        composeRule.onNodeWithText("Dice Wide").assertIsDisplayed()
        composeRule.onAllNodesWithText(rolledCoin).assertCountEquals(2).onLast().assertIsDisplayed()
    }

    @Test
    fun tiltFluidWaterSim_real2DPhysicsPoursIn360DegreesSplashesAndHasAgslMetaballShader() {
        val sim = TiltFluidWaterSim()
        val aspect = 2.2f
        val corner = 0.34f
        val fill = 0.45f
        sim.resetParticles(aspect = aspect, cornerNorm = corner, fill = fill, particleSize = 0f)

        // 1. Flat AGSL metaball shader source defines all optimized uniforms and avoids 3D caustics / SkSL pitfalls
        assertEquals(64, sim.particleCount)
        val fineRadius = sim.metaballRadius
        assertTrue("Expected smaller metaball radius for fine droplets, got $fineRadius", fineRadius < 0.19f)
        assertTrue(TILT_FLUID_AGSL_SHADER.contains("uniform float2 uResolution"))
        assertTrue(TILT_FLUID_AGSL_SHADER.contains("uniform float uCornerRadiusPx"))
        assertTrue(TILT_FLUID_AGSL_SHADER.contains("uniform float uRadius"))
        assertTrue(TILT_FLUID_AGSL_SHADER.contains("uniform float uInvRadius"))
        assertTrue(TILT_FLUID_AGSL_SHADER.contains("uniform float uActivePairs"))
        assertTrue(TILT_FLUID_AGSL_SHADER.contains("uniform float4 uFluidBounds"))
        assertTrue(TILT_FLUID_AGSL_SHADER.contains("uniform float2 uGravityDir"))
        assertTrue(TILT_FLUID_AGSL_SHADER.contains("layout(color) uniform half4 uColorTop"))
        assertTrue(TILT_FLUID_AGSL_SHADER.contains("layout(color) uniform half4 uColorBottom"))
        assertTrue(TILT_FLUID_AGSL_SHADER.contains("uniform float4 uParticles[32]"))
        assertTrue(TILT_FLUID_AGSL_SHADER.contains("float sdCapsule("))
        assertFalse("Flat water design should not render 3D caustic waves", TILT_FLUID_AGSL_SHADER.contains("causticField"))
        assertFalse("AGSL must not use int min/max overloads", TILT_FLUID_AGSL_SHADER.contains("int i0"))
        assertFalse("AGSL must not use smoothstep (use sstep helper)", TILT_FLUID_AGSL_SHADER.contains("smoothstep("))
        assertFalse("AGSL must not use pow()", TILT_FLUID_AGSL_SHADER.contains("pow("))
        assertFalse("AGSL must not use mod()", TILT_FLUID_AGSL_SHADER.contains("mod("))
        assertFalse("Optimized AGSL should avoid exp()", TILT_FLUID_AGSL_SHADER.contains("exp("))

        // 1b. Dynamic particleSize slider smoothly scales active particle count & droplet radius
        sim.step(dtSec = 0.016f, gravityX = 0f, gravityY = 1f, aspectRatio = aspect, cornerRadiusNorm = corner, fillFraction = fill, particleSize = 1f)
        assertEquals(24, sim.particleCount)
        assertTrue("Large particleSize should enlarge metaballRadius (${sim.metaballRadius} vs $fineRadius)", sim.metaballRadius > fineRadius * 1.6f)
        sim.step(dtSec = 0.016f, gravityX = 0f, gravityY = 1f, aspectRatio = aspect, cornerRadiusNorm = corner, fillFraction = fill, particleSize = 0f)
        assertEquals(64, sim.particleCount)

        // 2. Upright gravity (0, +1): water settles near the bottom of the pill
        repeat(45) {
            sim.step(dtSec = 0.016f, gravityX = 0f, gravityY = 1f, sloshiness = 0.55f, aspectRatio = aspect, cornerRadiusNorm = corner, fillFraction = fill, particleSize = 0.25f)
        }
        assertTrue("Upright water should settle at bottom, got y=${sim.centerOfMassY()}", sim.centerOfMassY() > 0.58f)

        // 3. Upside-down gravity (0, -1): water genuinely pours onto the top ceiling!
        repeat(80) {
            sim.step(dtSec = 0.016f, gravityX = 0f, gravityY = -1f, sloshiness = 0.65f, aspectRatio = aspect, cornerRadiusNorm = corner, fillFraction = fill, particleSize = 0.25f)
        }
        assertTrue("Upside-down water should pool at the top ceiling, got y=${sim.centerOfMassY()}", sim.centerOfMassY() < 0.42f)

        // 4. Sideways right gravity (+1, 0): water pours into the right side of the pill
        repeat(90) {
            sim.step(dtSec = 0.016f, gravityX = 1f, gravityY = 0f, sloshiness = 0.65f, aspectRatio = aspect, cornerRadiusNorm = corner, fillFraction = fill, particleSize = 0.25f)
        }
        assertTrue("Right-tilted water should pool on the right wall, got x=${sim.centerOfMassX()}", sim.centerOfMassX() > aspect * 0.58f)

        // 5. Sideways left gravity (-1, 0): water pours across to the left side
        repeat(100) {
            sim.step(dtSec = 0.016f, gravityX = -1f, gravityY = 0f, sloshiness = 0.65f, aspectRatio = aspect, cornerRadiusNorm = corner, fillFraction = fill, particleSize = 0.25f)
        }
        assertTrue("Left-tilted water should pool on the left wall, got x=${sim.centerOfMassX()}", sim.centerOfMassX() < aspect * 0.42f)

        // 6. Extreme shake jolts + directional 2D tap splash stay numerically stable & strictly inside walls
        sim.splashAt(normalizedX = 0.35f, normalizedY = 0.72f, strength = 1.4f)
        repeat(30) {
            sim.step(
                dtSec = 0.016f,
                gravityX = 0.2f,
                gravityY = 0.98f,
                joltX = 2.4f,
                joltY = -2.1f,
                sloshiness = 0.9f,
                aspectRatio = aspect,
                cornerRadiusNorm = corner,
                fillFraction = fill,
                particleSize = 0.25f
            )
        }
        assertTrue("Expected energetic slosh after splash + shake, got ${sim.sloshEnergy}", sim.sloshEnergy > 0.15f)
        val invR = sim.invMetaballRadius
        for (i in 0 until sim.particleCount) {
            val x = sim.px[i]
            val y = sim.py[i]
            assertFalse("Particle $i x is NaN", x.isNaN())
            assertFalse("Particle $i y is NaN", y.isNaN())
            assertTrue("Particle $i x=$x escaped [0, $aspect]", x in 0f..aspect)
            assertTrue("Particle $i y=$y escaped [0, 1]", y in 0f..1f)
            assertTrue("Particle $i x=$x outside fluidBounds", x in sim.fluidBounds[0]..sim.fluidBounds[2])
            assertTrue("Particle $i y=$y outside fluidBounds", y in sim.fluidBounds[1]..sim.fluidBounds[3])
            assertEquals(x * invR, sim.packedParticles[i * 2], 1e-4f)
            assertEquals(y * invR, sim.packedParticles[i * 2 + 1], 1e-4f)
        }

        // 7. TiltSensorBus 2D gravity + jolt synthetic injection
        TiltSensorBus.resetForTest()
        TiltSensorBus.setSyntheticGravityForTest(gx = -0.35f, gy = -0.94f, joltX = 1.2f, joltY = -0.8f)
        assertEquals(-0.35f, TiltSensorBus.gravityX.value, 0.001f)
        assertEquals(-0.94f, TiltSensorBus.gravityY.value, 0.001f)
        assertEquals(1.2f, TiltSensorBus.joltX.value, 0.001f)
        assertEquals(-0.8f, TiltSensorBus.joltY.value, 0.001f)
        TiltSensorBus.resetForTest()
    }

    @Test
    fun tiltFluidWaterSim_verticalTilesNeverExplodeAcrossAllSizesAndFills() {
        val verticalAspects = listOf(0.48f, 0.30f, 0.24f) // 1x2, 1x3, 1x4 vertical tiles
        val particleSizes = listOf(0f, 0.5f, 1f)
        val fills = listOf(0.20f, 0.55f, 0.90f)

        for (aspect in verticalAspects) {
            val corner = (aspect * 0.35f).coerceAtMost(0.16f)
            for (pSize in particleSizes) {
                for (fill in fills) {
                    val sim = TiltFluidWaterSim()
                    var peakSlosh = 0f
                    repeat(50) {
                        sim.step(
                            dtSec = 0.016f,
                            gravityX = 0f,
                            gravityY = 1f,
                            sloshiness = 0.75f,
                            aspectRatio = aspect,
                            cornerRadiusNorm = corner,
                            fillFraction = fill,
                            particleSize = pSize
                        )
                        if (sim.sloshEnergy > peakSlosh) peakSlosh = sim.sloshEnergy
                    }

                    var maxSpeed = 0f
                    for (i in 0 until sim.particleCount) {
                        val x = sim.px[i]
                        val y = sim.py[i]
                        val speed = kotlin.math.sqrt(sim.vx[i] * sim.vx[i] + sim.vy[i] * sim.vy[i])
                        if (speed > maxSpeed) maxSpeed = speed
                        assertFalse("NaN x for aspect=$aspect pSize=$pSize fill=$fill", x.isNaN())
                        assertFalse("NaN y for aspect=$aspect pSize=$pSize fill=$fill", y.isNaN())
                        assertTrue("x=$x out of [0,$aspect]", x in 0f..aspect)
                        assertTrue("y=$y out of [0,1]", y in 0f..1f)
                    }
                    assertTrue(
                        "Vertical tile exploded (peakSlosh=$peakSlosh) for aspect=$aspect pSize=$pSize fill=$fill",
                        peakSlosh < 0.65f
                    )
                    assertTrue(
                        "Vertical tile failed to settle calmly (maxSpeed=$maxSpeed) for aspect=$aspect pSize=$pSize fill=$fill",
                        maxSpeed < 1.35f
                    )
                }
            }
        }

        // Sudden resize from wide horizontal (2.2) to narrow vertical (0.30) must cleanly re-layout without exploding
        val resizeSim = TiltFluidWaterSim()
        repeat(15) {
            resizeSim.step(dtSec = 0.016f, gravityX = 0f, gravityY = 1f, aspectRatio = 2.2f, cornerRadiusNorm = 0.30f, fillFraction = 0.70f, particleSize = 0.4f)
        }
        var postResizePeak = 0f
        repeat(40) {
            resizeSim.step(dtSec = 0.016f, gravityX = 0f, gravityY = 1f, aspectRatio = 0.30f, cornerRadiusNorm = 0.11f, fillFraction = 0.70f, particleSize = 0.4f)
            if (resizeSim.sloshEnergy > postResizePeak) postResizePeak = resizeSim.sloshEnergy
        }
        assertTrue("Horizontal->vertical resize exploded (peakSlosh=$postResizePeak)", postResizePeak < 0.65f)
    }

    @Test
    fun tiltFluidMicroContent_displaysWaterParticleSizeSlider() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        ComplicationDataHub.init(context)
        composeRule.mainClock.autoAdvance = false
        val instId = "comp_tilt_fluid__inst_slider_ui"
        ComplicationDataHub.setTiltFluidParticleSize(context, instId, 0.80f)

        composeRule.setContent {
            QuickPanelTheme {
                androidx.compose.foundation.layout.Column(
                    modifier = androidx.compose.ui.Modifier.verticalScroll(
                        androidx.compose.foundation.rememberScrollState(initial = 5000)
                    )
                ) {
                    TiltFluidMicroContent(
                        instanceId = instId,
                        snapshot = ComplicationDataHub.snapshot.value,
                        onDismiss = {},
                        embeddedInCustomizer = true
                    )
                }
            }
        }

        composeRule.mainClock.advanceTimeByFrame()
        composeRule.mainClock.advanceTimeBy(32L)
        composeRule.onNodeWithTag("tilt_fluid_particle_size_slider").assertExists()
        composeRule.onNodeWithText("Water Particle Size").assertExists()
        composeRule.onNodeWithText("Large").assertExists()
    }

    @Test
    fun photoComplicationSettings_omitsCornerShapeChooser() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        ComplicationDataHub.init(context)
        val instId = "comp_photo__inst_no_shape"

        composeRule.setContent {
            QuickPanelTheme {
                PhotoComplicationMicroContent(
                    instanceId = instId,
                    snapshot = ComplicationDataHub.snapshot.value,
                    onDismiss = {},
                    embeddedInCustomizer = true
                )
            }
        }

        composeRule.onNodeWithTag("photo_pick_image_button").assertIsDisplayed()
        composeRule.onNodeWithText("Scale Type").assertIsDisplayed()
        composeRule.onNodeWithTag("photo_scale_seg_0").assertIsDisplayed()
        composeRule.onNodeWithText("Corner Shape").assertDoesNotExist()
        composeRule.onNodeWithTag("photo_shape_seg_0").assertDoesNotExist()
    }

    @Test
    fun complicationMediaPickerBridge_capturesAndRestoresExactPanelState() {
        ComplicationMediaPickerBridge.resetForTest()

        // Case 1: Edit Mode (QQS editor + active customizer + Text/Name micro window)
        ComplicationMediaPickerBridge.updatePanelEditMode(isEditingTiles = true)
        ComplicationMediaPickerBridge.updateEditStudioState(
            isQqsEditorMode = true,
            customizeTileId = "comp_text_name__inst_2"
        )
        val capturedEdit = ComplicationMediaPickerBridge.captureAndRequestReopen(
            microWindowType = ComplicationMicroWindowType.TEXT_NAME,
            microWindowTileId = "comp_text_name__inst_2"
        )
        assertTrue(capturedEdit.reopenEditMode)
        assertTrue(capturedEdit.reopenQqsEditorMode)
        assertEquals("comp_text_name__inst_2", capturedEdit.reopenCustomizeTileId)
        assertEquals(ComplicationMicroWindowType.TEXT_NAME, capturedEdit.reopenMicroWindowType)
        assertEquals("comp_text_name__inst_2", capturedEdit.reopenMicroWindowTileId)

        val panelRestore = ComplicationMediaPickerBridge.consumePendingPanelRestore()
        assertNotNull(panelRestore)
        assertTrue(panelRestore!!.reopenEditMode)
        assertEquals(ComplicationMicroWindowType.TEXT_NAME, panelRestore.reopenMicroWindowType)
        assertNull(ComplicationMediaPickerBridge.consumePendingPanelRestore())

        val studioRestore = ComplicationMediaPickerBridge.consumePendingEditStudioRestore()
        assertNotNull(studioRestore)
        assertTrue(studioRestore!!.reopenQqsEditorMode)
        assertEquals("comp_text_name__inst_2", studioRestore.reopenCustomizeTileId)
        assertNull(ComplicationMediaPickerBridge.consumePendingEditStudioRestore())

        // Case 2: Normal QS mode (non-Edit Mode) opening Photo micro window
        ComplicationMediaPickerBridge.updatePanelEditMode(isEditingTiles = false)
        ComplicationMediaPickerBridge.captureAndRequestReopen(
            microWindowType = ComplicationMicroWindowType.PHOTO,
            microWindowTileId = "comp_photo__inst_1"
        )
        val normalPanelRestore = ComplicationMediaPickerBridge.consumePendingPanelRestore()
        assertNotNull(normalPanelRestore)
        assertFalse(normalPanelRestore!!.reopenEditMode)
        assertFalse(normalPanelRestore.reopenQqsEditorMode)
        assertNull(normalPanelRestore.reopenCustomizeTileId)
        assertEquals(ComplicationMicroWindowType.PHOTO, normalPanelRestore.reopenMicroWindowType)
        assertEquals("comp_photo__inst_1", normalPanelRestore.reopenMicroWindowTileId)
        assertNull(ComplicationMediaPickerBridge.consumePendingEditStudioRestore())
    }

    @Test
    fun tiltFluidColors_followMonetAndPreserveHueWhenCharging() {
        val monetRose = androidx.compose.ui.graphics.Color(0xFFE91E63)
        val monetSecondary = androidx.compose.ui.graphics.Color(0xFF7C4DFF)
        val monetTertiary = androidx.compose.ui.graphics.Color(0xFFFFB74D)
        val scheme = androidx.compose.material3.darkColorScheme(
            primary = monetRose,
            secondary = monetSecondary,
            tertiary = monetTertiary
        )
        val monetCfg = TiltFluidComplicationConfig(
            fillMode = TiltFluidFillMode.BATTERY,
            colorMode = TiltFluidColorMode.MONET
        )

        // 1. Default MONET follows active Monet accentColor without turning green when charging
        val (dischargingTop, dischargingBottom) = resolveTiltFluidColors(
            config = monetCfg,
            accentColor = monetRose,
            colorScheme = scheme,
            largeTileStyle = null,
            isDark = true,
            isCharging = false
        )
        assertEquals(monetRose, dischargingBottom)
        assertTrue(dischargingTop.red > dischargingTop.green * 2f)

        val (chargingTop, chargingBottom) = resolveTiltFluidColors(
            config = monetCfg,
            accentColor = monetRose,
            colorScheme = scheme,
            largeTileStyle = null,
            isDark = true,
            isCharging = true
        )
        assertTrue(
            "Charging Monet rose liquid must stay rose/red-dominant, got top=$chargingTop bottom=$chargingBottom",
            chargingTop.red > chargingTop.green * 2f && chargingBottom.red > chargingBottom.green * 2f
        )

        // 2. Per-tile Secondary / Tertiary / Gradient presets resolve to corresponding Monet scheme tokens
        val (_, secondaryBottom) = resolveTiltFluidColors(
            config = monetCfg,
            accentColor = monetRose,
            colorScheme = scheme,
            largeTileStyle = com.example.model.LargeTileCustomStyle(
                preset = com.example.model.LargeTileStylePreset.SECONDARY
            ),
            isDark = true,
            isCharging = false
        )
        assertEquals(monetSecondary, secondaryBottom)

        val (gradTop, gradBottom) = resolveTiltFluidColors(
            config = monetCfg,
            accentColor = monetRose,
            colorScheme = scheme,
            largeTileStyle = com.example.model.LargeTileCustomStyle(
                preset = com.example.model.LargeTileStylePreset.GRADIENT
            ),
            isDark = true,
            isCharging = false
        )
        assertEquals(monetRose, gradTop)
        assertEquals(monetTertiary, gradBottom)

        // 3. AGSL shader declares color-managed layout(color) uniforms for Monet/sRGB parity
        assertTrue(TILT_FLUID_AGSL_SHADER.contains("layout(color) uniform half4 uColorTop;"))
        assertTrue(TILT_FLUID_AGSL_SHADER.contains("layout(color) uniform half4 uColorBottom;"))
    }
}
