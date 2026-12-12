package com.example.ui.overlay

import androidx.compose.ui.unit.dp
import com.example.model.LargeTileCustomStyle
import com.example.model.LargeTileStylePreset
import com.example.model.QsTileModel
import com.example.model.TileCategory
import com.example.model.TileCornerStyle
import com.example.model.TileGridSpan
import com.example.model.TileState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AdvancedTileGridLayoutTest {

    private fun fakeTile(id: String): QsTileModel {
        return QsTileModel(
            id = id,
            label = id,
            subtitle = "On",
            state = TileState.ACTIVE,
            category = TileCategory.CONNECTIVITY
        )
    }

    @Test
    fun placementsPackSequentiallyForDefaultSpans() {
        val tiles = (1..10).map { fakeTile("tile_$it") }
        val pages = computeAdvancedTilePlacements(
            tiles = tiles,
            spans = emptyMap(),
            columns = 4,
            maxRows = 2
        )

        assertEquals(2, pages.size)
        assertEquals(8, pages[0].size)
        assertEquals(2, pages[1].size)
        assertEquals(PlacedQsTile(tiles[0], pageIndex = 0, col = 0, row = 0, colSpan = 1, rowSpan = 1), pages[0][0])
        assertEquals(PlacedQsTile(tiles[7], pageIndex = 0, col = 3, row = 1, colSpan = 1, rowSpan = 1), pages[0][7])
        assertEquals(PlacedQsTile(tiles[8], pageIndex = 1, col = 0, row = 0, colSpan = 1, rowSpan = 1), pages[1][0])
    }

    @Test
    fun placementsSupportArbitraryLargeSpansUpToGridBoundsWithoutOverlap() {
        val tiles = listOf(
            fakeTile("hero"),
            fakeTile("tall"),
            fakeTile("wide"),
            fakeTile("full_grid")
        )
        val spans = mapOf(
            "hero" to TileGridSpan(colSpan = 2, rowSpan = 2),
            "tall" to TileGridSpan(colSpan = 1, rowSpan = 3),
            "wide" to TileGridSpan(colSpan = 3, rowSpan = 1),
            "full_grid" to TileGridSpan(colSpan = 4, rowSpan = 3)
        )

        val pages = computeAdvancedTilePlacements(
            tiles = tiles,
            spans = spans,
            columns = 4,
            maxRows = 3
        )

        // Page 0: hero (2x2 at 0,0), tall (1x3 at 2,0), wide cannot fit in 4x3 remainder so moves to page 1,
        // and full_grid (4x3) moves cleanly to page 2 without any artificial span cap.
        assertEquals(3, pages.size)
        assertEquals(2, pages[0].size)
        assertEquals(0, pages[0][0].col)
        assertEquals(0, pages[0][0].row)
        assertEquals(2, pages[0][0].colSpan)
        assertEquals(2, pages[0][0].rowSpan)
        assertEquals(2, pages[0][1].col)
        assertEquals(0, pages[0][1].row)
        assertEquals(1, pages[0][1].colSpan)
        assertEquals(3, pages[0][1].rowSpan)

        assertEquals(1, pages[1].size)
        assertEquals(3, pages[1][0].colSpan)
        assertEquals(1, pages[1][0].rowSpan)

        assertEquals(1, pages[2].size)
        assertEquals(4, pages[2][0].colSpan)
        assertEquals(3, pages[2][0].rowSpan)
    }

    @Test
    fun placementsClampOutOfBoundsSpansToAvailableGridBounds() {
        val tile = fakeTile("oversized")
        val pages = computeAdvancedTilePlacements(
            tiles = listOf(tile),
            spans = mapOf("oversized" to TileGridSpan(colSpan = 10, rowSpan = 8)),
            columns = 3,
            maxRows = 2
        )

        assertEquals(1, pages.size)
        assertEquals(1, pages[0].size)
        assertEquals(3, pages[0][0].colSpan)
        assertEquals(2, pages[0][0].rowSpan)
    }

    @Test
    fun snappedGridSpanRoundsToNearestCellsWithinBounds() {
        // cellW=100, hGap=10 -> stepW=110. Width for 2 cols = 210, 3 cols = 320.
        val snap2x1 = computeSnappedGridSpan(
            rawWidthPx = 225f,
            rawHeightPx = 115f,
            cellWidthPx = 100f,
            cellHeightPx = 120f,
            hGapPx = 10f,
            vGapPx = 10f,
            maxColSpan = 4,
            maxRowSpan = 3
        )
        assertEquals(TileGridSpan(colSpan = 2, rowSpan = 1), snap2x1)

        val snapClamped = computeSnappedGridSpan(
            rawWidthPx = 999f,
            rawHeightPx = 999f,
            cellWidthPx = 100f,
            cellHeightPx = 120f,
            hGapPx = 10f,
            vGapPx = 10f,
            maxColSpan = 4,
            maxRowSpan = 3
        )
        assertEquals(TileGridSpan(colSpan = 4, rowSpan = 3), snapClamped)
    }

    @Test
    fun customShapesAllowedOnlyForOneToOneProportionsAndRestoredOnResizeBack() {
        // 1:1 square proportions allow custom XML shapes
        assertTrue(isTileShapeCustomAllowed(colSpan = 1, rowSpan = 1))
        assertTrue(isTileShapeCustomAllowed(colSpan = 2, rowSpan = 2))
        assertTrue(isTileShapeCustomAllowed(colSpan = 3, rowSpan = 3))

        // Non-1:1 proportions temporarily disable custom XML shapes
        assertFalse(isTileShapeCustomAllowed(colSpan = 2, rowSpan = 1))
        assertFalse(isTileShapeCustomAllowed(colSpan = 1, rowSpan = 2))
        assertFalse(isTileShapeCustomAllowed(colSpan = 3, rowSpan = 2))
        assertFalse(isTileShapeCustomAllowed(colSpan = 4, rowSpan = 1))

        // During drag, stretched 1:1 tile disables custom shape once aspect deviates,
        // and re-enables once dragged back to 1:1
        assertFalse(
            isTileShapeCustomAllowedDuringDrag(
                snappedColSpan = 2,
                snappedRowSpan = 1,
                liveWidthPx = 210f,
                liveHeightPx = 120f,
                cellWidthPx = 100f,
                cellHeightPx = 120f
            )
        )
        assertTrue(
            isTileShapeCustomAllowedDuringDrag(
                snappedColSpan = 1,
                snappedRowSpan = 1,
                liveWidthPx = 102f,
                liveHeightPx = 120f,
                cellWidthPx = 100f,
                cellHeightPx = 120f
            )
        )
    }

    @Test
    fun shapeBoxSizingKeepsSquareAspectForCustomShapesAndExpandsNonSquare() {
        val (sqW, sqH) = computeAdvancedShapeBoxSize(
            tileWidth = 156.dp,
            tileHeight = 210.dp,
            singleCellWidth = 74.dp,
            singleCellHeight = 100.dp,
            baseShapeSize = 56.dp,
            isSquareAspect = true
        )
        assertEquals(sqW, sqH)

        val (rectW, rectH) = computeAdvancedShapeBoxSize(
            tileWidth = 156.dp,
            tileHeight = 100.dp,
            singleCellWidth = 74.dp,
            singleCellHeight = 100.dp,
            baseShapeSize = 56.dp,
            isSquareAspect = false
        )
        assertTrue(rectW > rectH)
    }

    @Test
    fun largeTileStylesApplyOnlyToTilesLargerThanOneByOneInAdvancedMode() {
        val customStyle = LargeTileCustomStyle(
            preset = LargeTileStylePreset.GRADIENT,
            customAccentArgb = 0xFF0EA5E9.toInt(),
            topRimOverride = true
        )

        // Toggle OFF -> never applies
        assertNull(resolveEffectiveLargeTileStyle(false, colSpan = 2, rowSpan = 1, storedStyle = customStyle))
        assertNull(resolveEffectiveLargeTileStyle(false, colSpan = 2, rowSpan = 2, storedStyle = customStyle))

        // Standard 1x1 tile -> never uses large-tile custom style
        assertNull(resolveEffectiveLargeTileStyle(true, colSpan = 1, rowSpan = 1, storedStyle = customStyle))

        // Default style -> treated as unset
        assertNull(resolveEffectiveLargeTileStyle(true, colSpan = 2, rowSpan = 1, storedStyle = LargeTileCustomStyle()))

        // Large tiles (>1x1) preserve their independent custom styles
        assertEquals(customStyle, resolveEffectiveLargeTileStyle(true, colSpan = 2, rowSpan = 1, storedStyle = customStyle))
        assertEquals(customStyle, resolveEffectiveLargeTileStyle(true, colSpan = 1, rowSpan = 2, storedStyle = customStyle))
        assertEquals(customStyle, resolveEffectiveLargeTileStyle(true, colSpan = 2, rowSpan = 2, storedStyle = customStyle))
        assertEquals(customStyle, resolveEffectiveLargeTileStyle(true, colSpan = 4, rowSpan = 3, storedStyle = customStyle))
    }

    @Test
    fun perTileCustomShapeSavedForSquareTilesFallsBackToRoundedRectAndRestoresOnResizeBack() {
        val savedTileShape = "clover"
        val globalShape = "circle"

        // Toggle OFF -> ignores per-tile override and keeps global shape
        assertEquals(
            globalShape,
            resolveEffectiveCustomShapeId(false, colSpan = 1, rowSpan = 1, perTileShapeId = savedTileShape, globalShapeId = globalShape)
        )

        // 1x1 square tile uses its saved custom XML shape
        assertEquals(
            savedTileShape,
            resolveEffectiveCustomShapeId(true, colSpan = 1, rowSpan = 1, perTileShapeId = savedTileShape, globalShapeId = globalShape)
        )

        // Resized to non-1:1 (2x1, 1x2, 3x2) -> returns null so UI uses rounded rectangle fallback
        assertNull(resolveEffectiveCustomShapeId(true, colSpan = 2, rowSpan = 1, perTileShapeId = savedTileShape, globalShapeId = globalShape))
        assertNull(resolveEffectiveCustomShapeId(true, colSpan = 1, rowSpan = 2, perTileShapeId = savedTileShape, globalShapeId = globalShape))
        assertNull(resolveEffectiveCustomShapeId(true, colSpan = 3, rowSpan = 2, perTileShapeId = savedTileShape, globalShapeId = globalShape))

        // Resized back to 1:1 (2x2 or 1x1) -> automatically restores the saved per-tile XML shape
        assertEquals(
            savedTileShape,
            resolveEffectiveCustomShapeId(true, colSpan = 2, rowSpan = 2, perTileShapeId = savedTileShape, globalShapeId = globalShape)
        )
        assertEquals(
            savedTileShape,
            resolveEffectiveCustomShapeId(true, colSpan = 1, rowSpan = 1, perTileShapeId = savedTileShape, globalShapeId = globalShape)
        )

        // Without per-tile override, 1:1 falls back to global shape while non-1:1 still returns null
        assertEquals(
            globalShape,
            resolveEffectiveCustomShapeId(true, colSpan = 2, rowSpan = 2, perTileShapeId = null, globalShapeId = globalShape)
        )
        assertNull(resolveEffectiveCustomShapeId(true, colSpan = 2, rowSpan = 1, perTileShapeId = null, globalShapeId = globalShape))
    }

    @Test
    fun tileRoundedShapeToggleOverridesCustomXmlAndRespectsAspectRules() {
        // Non-1:1 aspect ratios always use rounded rectangles regardless of toggles
        assertTrue(
            resolveTileUsesRoundedShape(
                allowCustomShapeByAspect = false,
                globalReplaceXmlWithRounded = false,
                perTileReplaceXmlWithRounded = false
            )
        )

        // 1:1 tiles follow global toggle when per-tile override is unset
        assertFalse(
            resolveTileUsesRoundedShape(
                allowCustomShapeByAspect = true,
                globalReplaceXmlWithRounded = false,
                perTileReplaceXmlWithRounded = null
            )
        )
        assertTrue(
            resolveTileUsesRoundedShape(
                allowCustomShapeByAspect = true,
                globalReplaceXmlWithRounded = true,
                perTileReplaceXmlWithRounded = null
            )
        )

        // Per-tile override takes precedence over global toggle on 1:1 tiles
        assertTrue(
            resolveTileUsesRoundedShape(
                allowCustomShapeByAspect = true,
                globalReplaceXmlWithRounded = false,
                perTileReplaceXmlWithRounded = true
            )
        )
        assertFalse(
            resolveTileUsesRoundedShape(
                allowCustomShapeByAspect = true,
                globalReplaceXmlWithRounded = true,
                perTileReplaceXmlWithRounded = false
            )
        )
    }

    @Test
    fun effectiveTileCornerRadiusResolvesPerTileAndGlobalValuesWithClamping() {
        // Null per-tile style falls back to global active / inactive corner radii
        assertEquals(
            18f,
            resolveEffectiveTileCornerDp(
                isActive = true,
                perTileCornerStyle = null,
                globalActiveCornerDp = 18f,
                globalInactiveCornerDp = 10f
            )
        )
        assertEquals(
            10f,
            resolveEffectiveTileCornerDp(
                isActive = false,
                perTileCornerStyle = null,
                globalActiveCornerDp = 18f,
                globalInactiveCornerDp = 10f
            )
        )

        // Per-tile corner style overrides global radii independently for active and inactive states
        val perTile = TileCornerStyle(
            activeCornerDp = 36f,
            inactiveCornerDp = 6f,
            replaceXmlWithRounded = true
        )
        assertEquals(
            36f,
            resolveEffectiveTileCornerDp(
                isActive = true,
                perTileCornerStyle = perTile,
                globalActiveCornerDp = 18f,
                globalInactiveCornerDp = 10f
            )
        )
        assertEquals(
            6f,
            resolveEffectiveTileCornerDp(
                isActive = false,
                perTileCornerStyle = perTile,
                globalActiveCornerDp = 18f,
                globalInactiveCornerDp = 10f
            )
        )

        // Out-of-range values clamp safely within 0dp..48dp
        val outOfRange = TileCornerStyle(activeCornerDp = 99f, inactiveCornerDp = -5f)
        assertEquals(48f, resolveEffectiveTileCornerDp(true, outOfRange, 22f, 22f))
        assertEquals(0f, resolveEffectiveTileCornerDp(false, outOfRange, 22f, 22f))
    }

    @Test
    fun effectiveAdvancedRowHeightResolvesAutoAndCustomHeightsWithClamping() {
        // Auto height (0f) selects standard defaults based on label mode
        assertEquals(
            76.dp,
            resolveEffectiveAdvancedRowHeightDp(
                advancedModeEnabled = true,
                customTileHeightDp = 0f,
                disableLabels = true,
                labelsInside = false
            )
        )
        assertEquals(
            84.dp,
            resolveEffectiveAdvancedRowHeightDp(
                advancedModeEnabled = true,
                customTileHeightDp = 0f,
                disableLabels = false,
                labelsInside = true
            )
        )
        assertEquals(
            100.dp,
            resolveEffectiveAdvancedRowHeightDp(
                advancedModeEnabled = true,
                customTileHeightDp = 0f,
                disableLabels = false,
                labelsInside = false,
                defaultWithLabelsDp = 100.dp
            )
        )

        // Custom height applies only when Advanced Edit Mode is enabled and clamps to 56..148 dp
        assertEquals(
            120.dp,
            resolveEffectiveAdvancedRowHeightDp(
                advancedModeEnabled = true,
                customTileHeightDp = 120f,
                disableLabels = false,
                labelsInside = false
            )
        )
        assertEquals(
            56.dp,
            resolveEffectiveAdvancedRowHeightDp(
                advancedModeEnabled = true,
                customTileHeightDp = 24f,
                disableLabels = false,
                labelsInside = false
            )
        )
        assertEquals(
            148.dp,
            resolveEffectiveAdvancedRowHeightDp(
                advancedModeEnabled = true,
                customTileHeightDp = 220f,
                disableLabels = false,
                labelsInside = false
            )
        )
        assertEquals(
            96.dp,
            resolveEffectiveAdvancedRowHeightDp(
                advancedModeEnabled = false,
                customTileHeightDp = 132f,
                disableLabels = false,
                labelsInside = false
            )
        )
    }

    @Test
    fun customTileHeightAllowsShapeBoxToGrowAndShrinkDirectly() {
        val (noLabelW, noLabelH) = computeAdvancedShapeBoxSize(
            tileWidth = 76.dp,
            tileHeight = 128.dp,
            singleCellWidth = 76.dp,
            singleCellHeight = 128.dp,
            baseShapeSize = 76.dp,
            isSquareAspect = true,
            noOutsideLabel = true,
            hasCustomTileHeight = true
        )
        assertEquals(76.dp, noLabelW)
        assertEquals(128.dp, noLabelH)

        val (tallW, tallH) = computeAdvancedShapeBoxSize(
            tileWidth = 76.dp,
            tileHeight = 136.dp,
            singleCellWidth = 76.dp,
            singleCellHeight = 136.dp,
            baseShapeSize = 56.dp,
            isSquareAspect = true,
            noOutsideLabel = false,
            hasCustomTileHeight = true
        )
        assertEquals(72.dp, tallW)
        assertEquals(106.dp, tallH)

        val (compactW, compactH) = computeAdvancedShapeBoxSize(
            tileWidth = 76.dp,
            tileHeight = 68.dp,
            singleCellWidth = 76.dp,
            singleCellHeight = 68.dp,
            baseShapeSize = 56.dp,
            isSquareAspect = true,
            noOutsideLabel = false,
            hasCustomTileHeight = true
        )
        assertEquals(38.dp, compactW)
        assertEquals(38.dp, compactH)
    }
}

