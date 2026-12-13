package com.example.ui.overlay

import android.content.Context
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.data.PanelPreferences
import com.example.model.TileInsideStyle
import com.example.system.NativeTileManager
import com.example.ui.tile.resolveComplicationInsideMetrics
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class QsAdvancedBugsRegressionTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("quick_panel_prefs", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
        PanelPreferences.init(context, forceRefresh = true)
        NativeTileManager.resetInternalVolumeSuppressionForTest()
    }

    @After
    fun tearDown() {
        context.getSharedPreferences("quick_panel_prefs", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
        PanelPreferences.init(context, forceRefresh = true)
        NativeTileManager.resetInternalVolumeSuppressionForTest()
    }

    // Bug 1: Volume slider complication should NOT trigger QS collapse via external volume broadcasts.
    @Test
    fun internalVolumeAdjustmentSuppressesExternalDismissWithinWindow() {
        assertFalse(NativeTileManager.shouldSuppressExternalVolumeDismiss(nowUptimeMs = 5_000L))

        NativeTileManager.markInternalVolumeAdjustment(nowUptimeMs = 10_000L)
        assertTrue(NativeTileManager.shouldSuppressExternalVolumeDismiss(nowUptimeMs = 10_000L))
        assertTrue(NativeTileManager.shouldSuppressExternalVolumeDismiss(nowUptimeMs = 11_199L))
        assertTrue(NativeTileManager.shouldSuppressExternalVolumeDismiss(nowUptimeMs = 11_200L))
        assertFalse(NativeTileManager.shouldSuppressExternalVolumeDismiss(nowUptimeMs = 11_201L))
    }

    @Test
    fun activeVolumeSliderInteractionSuppressesDismissUntilReleaseAndWindowExpires() {
        NativeTileManager.setInternalVolumeInteractionActive(active = true, nowUptimeMs = 1_000L)
        assertTrue(NativeTileManager.shouldSuppressExternalVolumeDismiss(nowUptimeMs = 99_000L))

        NativeTileManager.setInternalVolumeInteractionActive(active = false, nowUptimeMs = 100_000L)
        // Still suppressed inside post-release grace window
        assertTrue(NativeTileManager.shouldSuppressExternalVolumeDismiss(nowUptimeMs = 100_800L))
        // Expires after grace window so physical hardware volume buttons still dismiss QS
        assertFalse(NativeTileManager.shouldSuppressExternalVolumeDismiss(nowUptimeMs = 101_500L))
    }

    // Bug 2: 1x1 subtitles in Advanced Edit Mode + Hide Subtitle & Subtitle Inside Tile toggles.
    @Test
    fun tileSubtitleVisibilityAndPersistenceRespectGlobalAndPerTileOverrides() {
        assertFalse(PanelPreferences.hideTileSubtitles.value)
        assertFalse(PanelPreferences.tileSubtitlesInside.value)

        // Default: outside subtitle visible in Advanced Mode
        assertTrue(
            isTileOutsideSubtitleVisible(
                tileId = "wifi",
                advancedModeEnabled = true,
                globalDisableLabels = false,
                globalHideSubtitles = false,
                globalSubtitlesInside = false,
                perTileInsideStyles = emptyMap()
            )
        )

        // Global hide subtitle hides outside subtitle
        PanelPreferences.setHideTileSubtitles(context, true)
        assertTrue(PanelPreferences.hideTileSubtitles.value)
        assertFalse(
            isTileOutsideSubtitleVisible(
                tileId = "wifi",
                advancedModeEnabled = true,
                globalDisableLabels = false,
                globalHideSubtitles = PanelPreferences.hideTileSubtitles.value,
                globalSubtitlesInside = false,
                perTileInsideStyles = emptyMap()
            )
        )

        // Per-tile override can explicitly re-show subtitle even when globally hidden
        val perTileShow = TileInsideStyle(hideSubtitle = false, subtitlesInside = false)
        assertFalse(perTileShow.isDefault)
        PanelPreferences.setTileInsideStyle(context, "wifi", perTileShow)
        PanelPreferences.init(context, forceRefresh = true)
        val reloaded = PanelPreferences.tileInsideStyles.value["wifi"]
        assertEquals(false, reloaded?.hideSubtitle)
        assertEquals(false, reloaded?.subtitlesInside)
        assertTrue(
            isTileOutsideSubtitleVisible(
                tileId = "wifi",
                advancedModeEnabled = true,
                globalDisableLabels = false,
                globalHideSubtitles = true,
                globalSubtitlesInside = false,
                perTileInsideStyles = PanelPreferences.tileInsideStyles.value
            )
        )

        // Moving subtitle inside tile hides the outside subtitle
        PanelPreferences.setHideTileSubtitles(context, false)
        PanelPreferences.setTileSubtitlesInside(context, true)
        assertTrue(PanelPreferences.tileSubtitlesInside.value)
        assertFalse(
            isTileOutsideSubtitleVisible(
                tileId = "bt",
                advancedModeEnabled = true,
                globalDisableLabels = false,
                globalHideSubtitles = false,
                globalSubtitlesInside = PanelPreferences.tileSubtitlesInside.value,
                perTileInsideStyles = PanelPreferences.tileInsideStyles.value
            )
        )
    }

    @Test
    fun advancedShapeBoxReservesExtraSubtitleHeightWhenRequested() {
        val (wWithout, hWithout) = computeAdvancedShapeBoxSize(
            tileWidth = 84.dp,
            tileHeight = 96.dp,
            singleCellWidth = 84.dp,
            singleCellHeight = 96.dp,
            baseShapeSize = 56.dp,
            isSquareAspect = true,
            noOutsideLabel = false,
            hasCustomTileHeight = true,
            reserveSubtitleSpace = false
        )
        val (wWith, hWith) = computeAdvancedShapeBoxSize(
            tileWidth = 84.dp,
            tileHeight = 96.dp,
            singleCellWidth = 84.dp,
            singleCellHeight = 96.dp,
            baseShapeSize = 56.dp,
            isSquareAspect = true,
            noOutsideLabel = false,
            hasCustomTileHeight = true,
            reserveSubtitleSpace = true
        )

        assertEquals(56.dp, wWithout)
        assertEquals(66.dp, hWithout)
        assertEquals(56.dp, wWith)
        assertEquals(58.dp, hWith)
        assertTrue("Subtitle space should leave >= 38dp below shape", (96.dp - hWith) >= 38.dp)

        // When row height is 90dp, 90 - 38 = 52dp <= availW (56dp), keeping 1:1 square
        val (wCompact, hCompact) = computeAdvancedShapeBoxSize(
            tileWidth = 84.dp,
            tileHeight = 90.dp,
            singleCellWidth = 84.dp,
            singleCellHeight = 90.dp,
            baseShapeSize = 56.dp,
            isSquareAspect = true,
            noOutsideLabel = false,
            hasCustomTileHeight = true,
            reserveSubtitleSpace = true
        )
        assertEquals(52.dp, wCompact)
        assertEquals(52.dp, hCompact)
    }

    // Bug 3: Non-advanced mode complication labels stay unclipped inside circular/shaped tiles.
    @Test
    fun complicationInsideMetricsKeepShortAndLongSublinesWithinTileBounds() {
        val samples = listOf("85%", "100%", "4.2 GB", "25 KB/s", "999 KB/s")
        for (sample in samples) {
            val standard = resolveComplicationInsideMetrics(
                boxWidthDp = 56f,
                boxHeightDp = 56f,
                strokeWidthDp = 3f,
                showProgressArc = true,
                sublineText = sample,
                isCompactHeader = false
            )
            val arcInset = 3f + 2.5f
            val safeHeight = 56f - arcInset * 2f
            assertTrue("Horizontal inset should exceed arc inset for '$sample'", standard.horizontalInsetDp > arcInset)
            assertTrue(
                "Icon + subline height must fit inside 56dp tile for '$sample'",
                standard.iconSizeDp + standard.sublineFontSizeSp * 1.25f + standard.verticalGapDp <= safeHeight + 0.01f
            )

            val compact = resolveComplicationInsideMetrics(
                boxWidthDp = 46f,
                boxHeightDp = 46f,
                strokeWidthDp = 2.6f,
                showProgressArc = true,
                sublineText = sample,
                isCompactHeader = true
            )
            val compactArcInset = 2.6f + 2.5f
            val compactSafeHeight = 46f - compactArcInset * 2f
            assertTrue(
                "Icon + subline height must fit inside 46dp compact tile for '$sample'",
                compact.iconSizeDp + compact.sublineFontSizeSp * 1.25f + compact.verticalGapDp <= compactSafeHeight + 0.01f
            )
        }

        val shortMetrics = resolveComplicationInsideMetrics(56f, 56f, 3f, true, "85%", false)
        val longMetrics = resolveComplicationInsideMetrics(56f, 56f, 3f, true, "999 KB/s", false)
        assertTrue(
            "Long subline should scale down font size vs short subline",
            longMetrics.sublineFontSizeSp < shortMetrics.sublineFontSizeSp
        )
    }

    // Bug 4: Available Tiles section tiles are strictly 1:1 in Advanced Edit Mode.
    @Test
    fun availablePoolSquareSideProducesBoundedSquareDimension() {
        val withLabels = computeAvailablePoolSquareSideDp(targetTileWidth = 84.dp, hideOutsideLabels = false)
        assertEquals(56.dp, withLabels)

        val narrowWithLabels = computeAvailablePoolSquareSideDp(targetTileWidth = 48.dp, hideOutsideLabels = false)
        assertEquals(48.dp, narrowWithLabels)

        val withoutLabels = computeAvailablePoolSquareSideDp(targetTileWidth = 84.dp, hideOutsideLabels = true)
        assertTrue(withoutLabels >= 52.dp && withoutLabels <= 68.dp)
        assertTrue(withoutLabels <= 84.dp)
    }

    // Bug 5: Per-tile custom ON/OFF shapes for 1:1 tiles in Advanced Edit Mode.
    @Test
    fun perTileCustomActiveAndInactiveShapesPersistIndependentlyAndResolveByState() {
        PanelPreferences.setTileCustomActiveShapeId(context, "wifi", "shape_squircle")
        PanelPreferences.setTileCustomInactiveShapeId(context, "wifi", "shape_circle")

        assertEquals("shape_squircle", PanelPreferences.tileCustomShapes.value["wifi"])
        assertEquals("shape_circle", PanelPreferences.tileCustomInactiveShapes.value["wifi"])

        // Reload from SharedPreferences to verify persistence
        PanelPreferences.init(context, forceRefresh = true)
        assertEquals("shape_squircle", PanelPreferences.tileCustomShapes.value["wifi"])
        assertEquals("shape_circle", PanelPreferences.tileCustomInactiveShapes.value["wifi"])

        val activeResolved = resolvePerTileCustomShapeIdForState(
            isActive = true,
            perTileActiveShapeId = PanelPreferences.tileCustomShapes.value["wifi"],
            perTileInactiveShapeId = PanelPreferences.tileCustomInactiveShapes.value["wifi"],
            globalActiveShapeId = "default_on",
            globalInactiveShapeId = "default_off"
        )
        val inactiveResolved = resolvePerTileCustomShapeIdForState(
            isActive = false,
            perTileActiveShapeId = PanelPreferences.tileCustomShapes.value["wifi"],
            perTileInactiveShapeId = PanelPreferences.tileCustomInactiveShapes.value["wifi"],
            globalActiveShapeId = "default_on",
            globalInactiveShapeId = "default_off"
        )
        assertEquals("shape_squircle", activeResolved)
        assertEquals("shape_circle", inactiveResolved)

        // Fallback when only ON override is set
        PanelPreferences.setTileCustomInactiveShapeId(context, "wifi", null)
        assertNull(PanelPreferences.tileCustomInactiveShapes.value["wifi"])
        assertEquals("shape_squircle", PanelPreferences.tileCustomShapes.value["wifi"])
        assertEquals(
            "default_off",
            resolvePerTileCustomShapeIdForState(
                isActive = false,
                perTileActiveShapeId = PanelPreferences.tileCustomShapes.value["wifi"],
                perTileInactiveShapeId = PanelPreferences.tileCustomInactiveShapes.value["wifi"],
                globalActiveShapeId = "default_on",
                globalInactiveShapeId = "default_off"
            )
        )

        // Clearing via unified setter clears both maps
        PanelPreferences.setTileCustomShapeId(context, "wifi", "shape_clover")
        assertEquals("shape_clover", PanelPreferences.tileCustomShapes.value["wifi"])
        assertEquals("shape_clover", PanelPreferences.tileCustomInactiveShapes.value["wifi"])

        PanelPreferences.setTileCustomShapeId(context, "wifi", null)
        assertNull(PanelPreferences.tileCustomShapes.value["wifi"])
        assertNull(PanelPreferences.tileCustomInactiveShapes.value["wifi"])
    }
}
