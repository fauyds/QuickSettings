package com.example.ui.overlay

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.LargeTileCustomStyle
import com.example.model.LargeTileStylePreset
import com.example.model.QsTileModel
import com.example.model.TileCategory
import com.example.model.TileCornerStyle
import com.example.model.TileGridPosition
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

        // Out-of-range values clamp safely within 0dp..100dp
        val outOfRange = TileCornerStyle(activeCornerDp = 150f, inactiveCornerDp = -5f)
        assertEquals(100f, resolveEffectiveTileCornerDp(true, outOfRange, 22f, 22f))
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
            isSquareAspect = false,
            noOutsideLabel = false,
            hasCustomTileHeight = true
        )
        // Keeps the 1:1 horizontal bounds (56.dp) while growing vertically to 106.dp
        assertEquals(56.dp, tallW)
        assertEquals(106.dp, tallH)

        // 2x1 tile on a taller row keeps aligned horizontal bounds (160 - 20 = 140.dp)
        val (wideTallW, wideTallH) = computeAdvancedShapeBoxSize(
            tileWidth = 160.dp,
            tileHeight = 136.dp,
            singleCellWidth = 76.dp,
            singleCellHeight = 136.dp,
            baseShapeSize = 56.dp,
            isSquareAspect = false,
            noOutsideLabel = false,
            hasCustomTileHeight = true
        )
        assertEquals(140.dp, wideTallW)
        assertEquals(106.dp, wideTallH)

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

    @Test
    fun effectiveAdditionalRowsExpandGridOnlyInAdvancedMode() {
        assertEquals(3, resolveEffectiveAdvancedRows(baseRows = 3, additionalRows = 2, advancedModeEnabled = false))
        assertEquals(3, resolveEffectiveAdvancedRows(baseRows = 3, additionalRows = 0, advancedModeEnabled = true))
        assertEquals(5, resolveEffectiveAdvancedRows(baseRows = 3, additionalRows = 2, advancedModeEnabled = true))
        assertEquals(7, resolveEffectiveAdvancedRows(baseRows = 3, additionalRows = 4, advancedModeEnabled = true))
        // Clamps above max additional rows (4)
        assertEquals(7, resolveEffectiveAdvancedRows(baseRows = 3, additionalRows = 9, advancedModeEnabled = true))
        // Landscape always stays at 1 row
        assertEquals(1, resolveEffectiveAdvancedRows(baseRows = 3, additionalRows = 3, advancedModeEnabled = true, isLandscape = true))
    }

    @Test
    fun variableRowHeightsComputeOffsetsSpansAndSnappingAccurately() {
        val customHeights = mapOf(
            "0_0" to 140f,
            "0_2" to 64f,
            "1_1" to 200f // clamps to 148f
        )
        val page0Heights = resolvePageRowHeightsDp(
            pageIndex = 0,
            rowCount = 3,
            defaultRowHeight = 96.dp,
            separateRowHeightEnabled = true,
            pageRowHeights = customHeights
        )
        assertEquals(listOf(140.dp, 96.dp, 64.dp), page0Heights)

        val page1Heights = resolvePageRowHeightsDp(
            pageIndex = 1,
            rowCount = 3,
            defaultRowHeight = 96.dp,
            separateRowHeightEnabled = true,
            pageRowHeights = customHeights
        )
        assertEquals(listOf(96.dp, 148.dp, 96.dp), page1Heights)

        // Disabled mode ignores overrides
        val disabledHeights = resolvePageRowHeightsDp(
            pageIndex = 0,
            rowCount = 3,
            defaultRowHeight = 96.dp,
            separateRowHeightEnabled = false,
            pageRowHeights = customHeights
        )
        assertEquals(listOf(96.dp, 96.dp, 96.dp), disabledHeights)

        // Total height, row offsets, and multi-row span heights
        val gap = 12.dp
        // 140 + 12 + 96 + 12 + 64 = 324dp
        assertEquals(324.dp, computeVariablePageGridHeightDp(page0Heights, gap))
        assertEquals(0.dp, computeRowTopOffsetDp(page0Heights, rowIndex = 0, rowGap = gap))
        assertEquals(152.dp, computeRowTopOffsetDp(page0Heights, rowIndex = 1, rowGap = gap))
        assertEquals(260.dp, computeRowTopOffsetDp(page0Heights, rowIndex = 2, rowGap = gap))
        // 2-row tile starting at row 0: 140 + 12 + 96 = 248dp
        assertEquals(248.dp, computeRowSpanHeightDp(page0Heights, startRow = 0, rowSpan = 2, rowGap = gap))
        // 2-row tile starting at row 1: 96 + 12 + 64 = 172dp
        assertEquals(172.dp, computeRowSpanHeightDp(page0Heights, startRow = 1, rowSpan = 2, rowGap = gap))

        // Custom height detection for spans
        assertEquals(true, hasCustomRowHeightForSpan(0, startRow = 0, rowSpan = 1, separateRowHeightEnabled = true, pageRowHeights = customHeights))
        assertEquals(false, hasCustomRowHeightForSpan(0, startRow = 1, rowSpan = 1, separateRowHeightEnabled = true, pageRowHeights = customHeights))
        assertEquals(true, hasCustomRowHeightForSpan(0, startRow = 1, rowSpan = 2, separateRowHeightEnabled = true, pageRowHeights = customHeights))

        // Variable row snapping during drag-resize (px = [140, 96, 64], gap = 12)
        // Span 1 = 140, Span 2 = 248, Span 3 = 324
        val px = listOf(140f, 96f, 64f)
        assertEquals(1, computeSnappedRowSpanForVariableRows(rawHeightPx = 160f, startRow = 0, rowHeightsPx = px, vGapPx = 12f, maxRowSpan = 3))
        assertEquals(2, computeSnappedRowSpanForVariableRows(rawHeightPx = 230f, startRow = 0, rowHeightsPx = px, vGapPx = 12f, maxRowSpan = 3))
        assertEquals(3, computeSnappedRowSpanForVariableRows(rawHeightPx = 310f, startRow = 0, rowHeightsPx = px, vGapPx = 12f, maxRowSpan = 3))
    }

    @Test
    fun interpolatedQsPagerHeightMorphsSmoothlyBetweenPagesWithTallerRows() {
        val pageRowHeights = mapOf(
            "1_0" to 140f,
            "1_1" to 130f
        )
        val gap = 12.dp
        val pageHeightFor: (Int) -> Dp = { idx ->
            val heights = resolvePageRowHeightsDp(
                pageIndex = idx,
                rowCount = 3,
                defaultRowHeight = 96.dp,
                separateRowHeightEnabled = true,
                pageRowHeights = pageRowHeights
            )
            computeVariablePageGridHeightDp(heights, gap)
        }
        // Page 0: 96 + 96 + 96 + 24 = 312dp
        // Page 1: 140 + 130 + 96 + 24 = 390dp
        // Midpoint (0.5f): 351dp
        assertEquals(312.dp, computeInterpolatedQsPagerHeightDp(0f, 2, pageHeightFor))
        assertEquals(351.dp, computeInterpolatedQsPagerHeightDp(0.5f, 2, pageHeightFor))
        assertEquals(390.dp, computeInterpolatedQsPagerHeightDp(1f, 2, pageHeightFor))
        // Clamps safely outside [0, pageCount - 1]
        assertEquals(312.dp, computeInterpolatedQsPagerHeightDp(-0.2f, 2, pageHeightFor))
        assertEquals(390.dp, computeInterpolatedQsPagerHeightDp(2.5f, 2, pageHeightFor))
    }

    @Test
    fun customRowHeightForcesRoundedShapeInsteadOfXmlShape() {
        // 1x1 tile on default/auto row keeps custom XML shape allowed
        assertTrue(isTileXmlShapeAllowed(colSpan = 1, rowSpan = 1, hasCustomRowHeight = false))
        assertEquals(
            "teardrop",
            resolveEffectiveCustomShapeId(
                advancedModeEnabled = true,
                colSpan = 1,
                rowSpan = 1,
                perTileShapeId = "teardrop",
                globalShapeId = "circle",
                hasCustomRowHeight = false
            )
        )
        assertFalse(
            resolveTileUsesRoundedShape(
                allowCustomShapeByAspect = true,
                globalReplaceXmlWithRounded = false,
                perTileReplaceXmlWithRounded = null,
                hasCustomRowHeight = false
            )
        )

        // 1x1 tile on a custom-height row switches to rounded shape instead of XML shape
        assertFalse(isTileXmlShapeAllowed(colSpan = 1, rowSpan = 1, hasCustomRowHeight = true))
        assertFalse(isTileXmlShapeAllowed(colSpan = 2, rowSpan = 2, hasCustomRowHeight = true))
        assertNull(
            resolveEffectiveCustomShapeId(
                advancedModeEnabled = true,
                colSpan = 1,
                rowSpan = 1,
                perTileShapeId = "teardrop",
                globalShapeId = "circle",
                hasCustomRowHeight = true
            )
        )
        assertTrue(
            resolveTileUsesRoundedShape(
                allowCustomShapeByAspect = true,
                globalReplaceXmlWithRounded = false,
                perTileReplaceXmlWithRounded = false,
                hasCustomRowHeight = true
            )
        )
    }

    @Test
    fun maxQsPagerViewportCapsTallRowsForVerticalScrolling() {
        // Standard 800dp phone portrait: 58% = 464dp (< 800 - 290 = 510dp)
        assertEquals(464.dp, computeMaxQsPagerViewportHeightDp(screenHeightDp = 800, isLandscape = false))
        // Compact 640dp phone portrait: 640 - 290 = 350dp (< 58% = 371dp)
        assertEquals(350.dp, computeMaxQsPagerViewportHeightDp(screenHeightDp = 640, isLandscape = false))
        // Large tablet portrait caps at 580dp
        assertEquals(580.dp, computeMaxQsPagerViewportHeightDp(screenHeightDp = 1280, isLandscape = false))
        // Landscape phone (400dp height): 400 - 190 = 210dp
        assertEquals(210.dp, computeMaxQsPagerViewportHeightDp(screenHeightDp = 400, isLandscape = true))

        // Page 0 has 3 rows (312dp, fits without scroll); Page 1 has 7 rows (744dp, caps at 464dp and scrolls)
        val maxViewport = computeMaxQsPagerViewportHeightDp(screenHeightDp = 800, isLandscape = false)
        val pageHeightFor: (Int) -> Dp = { idx ->
            val raw = if (idx == 0) 312.dp else 744.dp
            raw.coerceAtMost(maxViewport)
        }
        assertEquals(312.dp, computeInterpolatedQsPagerHeightDp(0f, 2, pageHeightFor))
        assertEquals(388.dp, computeInterpolatedQsPagerHeightDp(0.5f, 2, pageHeightFor))
        assertEquals(464.dp, computeInterpolatedQsPagerHeightDp(1f, 2, pageHeightFor))
    }

    @Test
    fun freePlacementLocksNeighborsWithoutAutoPushAndDetectsOverlaps() {
        val tiles = listOf(fakeTile("wifi"), fakeTile("bt"), fakeTile("torch"), fakeTile("dnd"))
        val initialPositions = mapOf(
            "wifi" to TileGridPosition(pageIndex = 0, col = 0, row = 0),
            "bt" to TileGridPosition(pageIndex = 0, col = 1, row = 0),
            "torch" to TileGridPosition(pageIndex = 0, col = 0, row = 1),
            "dnd" to TileGridPosition(pageIndex = 0, col = 3, row = 2)
        )

        // Initially zero overlaps, and sparse coordinate (3, 2) stays locked without reflowing
        val initialPages = computeFreePlacementTileLayout(
            tiles = tiles,
            spans = emptyMap(),
            explicitPositions = initialPositions,
            columns = 4,
            maxRows = 3
        )
        assertEquals(1, initialPages.size)
        assertEquals(3, initialPages[0].first { it.tile.id == "dnd" }.col)
        assertEquals(2, initialPages[0].first { it.tile.id == "dnd" }.row)
        assertTrue(detectOverlappingTileIds(initialPages).isEmpty())

        // Dragging "wifi" directly onto "bt" at (1, 0): "bt", "torch", and "dnd" stay strictly locked
        val draggedPositions = initialPositions + ("wifi" to TileGridPosition(pageIndex = 0, col = 1, row = 0))
        val draggedPages = computeFreePlacementTileLayout(
            tiles = tiles,
            spans = emptyMap(),
            explicitPositions = draggedPositions,
            columns = 4,
            maxRows = 3
        )
        assertEquals(1, draggedPages[0].first { it.tile.id == "wifi" }.col)
        assertEquals(0, draggedPages[0].first { it.tile.id == "wifi" }.row)
        assertEquals(1, draggedPages[0].first { it.tile.id == "bt" }.col)
        assertEquals(0, draggedPages[0].first { it.tile.id == "bt" }.row)
        assertEquals(0, draggedPages[0].first { it.tile.id == "torch" }.col)
        assertEquals(1, draggedPages[0].first { it.tile.id == "torch" }.row)
        assertEquals(setOf("wifi", "bt"), detectOverlappingTileIds(draggedPages))

        // Resizing "wifi" at (0, 0) to 2x2 intersects both "bt" (1, 0) and "torch" (0, 1) without pushing them
        val resizedPages = computeFreePlacementTileLayout(
            tiles = tiles,
            spans = mapOf("wifi" to TileGridSpan(colSpan = 2, rowSpan = 2)),
            explicitPositions = initialPositions,
            columns = 4,
            maxRows = 3
        )
        assertEquals(1, resizedPages[0].first { it.tile.id == "bt" }.col)
        assertEquals(0, resizedPages[0].first { it.tile.id == "bt" }.row)
        assertEquals(0, resizedPages[0].first { it.tile.id == "torch" }.col)
        assertEquals(1, resizedPages[0].first { it.tile.id == "torch" }.row)
        assertEquals(setOf("wifi", "bt", "torch"), detectOverlappingTileIds(resizedPages))

        // Moving "bt" and "torch" clear immediately resolves overlaps
        val resolvedPositions = initialPositions +
            ("bt" to TileGridPosition(pageIndex = 0, col = 2, row = 0)) +
            ("torch" to TileGridPosition(pageIndex = 0, col = 2, row = 1))
        val resolvedPages = computeFreePlacementTileLayout(
            tiles = tiles,
            spans = mapOf("wifi" to TileGridSpan(colSpan = 2, rowSpan = 2)),
            explicitPositions = resolvedPositions,
            columns = 4,
            maxRows = 3
        )
        assertTrue(detectOverlappingTileIds(resolvedPages).isEmpty())
    }

    @Test
    fun overlapDetectionIgnoresDifferentPagesAndSupportsLiveDragResizeOverrides() {
        val tiles = listOf(fakeTile("a"), fakeTile("b"), fakeTile("c"))
        val positions = mapOf(
            "a" to TileGridPosition(pageIndex = 0, col = 0, row = 0),
            "b" to TileGridPosition(pageIndex = 1, col = 0, row = 0),
            "c" to TileGridPosition(pageIndex = 0, col = 1, row = 0)
        )
        val pages = computeFreePlacementTileLayout(
            tiles = tiles,
            spans = emptyMap(),
            explicitPositions = positions,
            columns = 4,
            maxRows = 3
        )
        // Same (0, 0) on different pages does NOT collide
        assertTrue(detectOverlappingTileIds(pages).isEmpty())

        // Live resize override of "a" from 1x1 to 2x1 collides with "c" at (1, 0)
        assertEquals(
            setOf("a", "c"),
            detectOverlappingTileIdsWithOverride(
                pages = pages,
                columns = 4,
                maxRows = 3,
                overrideTileId = "a",
                overrideColSpan = 2,
                overrideRowSpan = 1
            )
        )

        // Live drag override of brand-new inactive tile "d" over (0, 0) on page 1 collides with "b"
        assertEquals(
            setOf("b", "d"),
            detectOverlappingTileIdsWithOverride(
                pages = pages,
                columns = 4,
                maxRows = 3,
                overrideTileId = "d",
                overridePageIndex = 1,
                overrideCol = 0,
                overrideRow = 0,
                overrideColSpan = 1,
                overrideRowSpan = 1
            )
        )

        // Effective dispatcher uses auto-push reflow when allowOverlapMode = false
        val autoReflowPages = computeEffectiveAdvancedTilePlacements(
            tiles = tiles,
            spans = mapOf("a" to TileGridSpan(colSpan = 2, rowSpan = 1)),
            explicitPositions = positions,
            allowOverlapMode = false,
            columns = 4,
            maxRows = 3
        )
        assertEquals(1, autoReflowPages.size)
        assertEquals(2, autoReflowPages[0].first { it.tile.id == "b" }.col)
        assertEquals(3, autoReflowPages[0].first { it.tile.id == "c" }.col)
        assertTrue(detectOverlappingTileIds(autoReflowPages).isEmpty())
    }

    @Test
    fun insertBlankPageAfterAndRemoveEmptyPageAtWorkUnderAnyEditedPage() {
        val tiles = listOf(fakeTile("p0_tile"), fakeTile("p1_tile"))
        val initialPositions = mapOf(
            "p0_tile" to TileGridPosition(pageIndex = 0, col = 0, row = 0),
            "p1_tile" to TileGridPosition(pageIndex = 1, col = 0, row = 0)
        )

        // Inserting a blank page right under Page 0 shifts Page 1 -> Page 2 and creates an empty Page 1
        val (afterInsertMiddle, extraMiddle) = insertBlankPageAfter(
            positions = initialPositions,
            afterPageIndex = 0,
            currentOccupiedPageCount = 2,
            currentExtraBlankPages = 0
        )
        assertEquals(0, extraMiddle)
        assertEquals(0, afterInsertMiddle["p0_tile"]?.pageIndex)
        assertEquals(2, afterInsertMiddle["p1_tile"]?.pageIndex)

        val pagesWithMiddleBlank = computeFreePlacementTileLayout(
            tiles = tiles,
            spans = emptyMap(),
            explicitPositions = afterInsertMiddle,
            columns = 4,
            maxRows = 3
        )
        assertEquals(3, pagesWithMiddleBlank.size)
        assertEquals(1, pagesWithMiddleBlank[0].size)
        assertTrue(pagesWithMiddleBlank[1].isEmpty())
        assertEquals(1, pagesWithMiddleBlank[2].size)

        // Removing the empty middle blank page pulls Page 2 back up to Page 1
        val (afterRemoveMiddle, extraAfterRemove) = removeEmptyPageAt(
            positions = afterInsertMiddle,
            removePageIndex = 1,
            currentOccupiedPageCount = pagesWithMiddleBlank.size,
            currentExtraBlankPages = extraMiddle
        )
        assertEquals(0, extraAfterRemove)
        assertEquals(0, afterRemoveMiddle["p0_tile"]?.pageIndex)
        assertEquals(1, afterRemoveMiddle["p1_tile"]?.pageIndex)

        // Inserting under the last page appends a trailing blank page
        val (afterInsertLast, extraLast) = insertBlankPageAfter(
            positions = initialPositions,
            afterPageIndex = 1,
            currentOccupiedPageCount = 2,
            currentExtraBlankPages = 0
        )
        assertEquals(initialPositions, afterInsertLast)
        assertEquals(1, extraLast)

        // Removing that trailing blank page decrements extraBlankPages back to 0
        val (_, extraRemovedLast) = removeEmptyPageAt(
            positions = afterInsertLast,
            removePageIndex = 2,
            currentOccupiedPageCount = 2,
            currentExtraBlankPages = extraLast
        )
        assertEquals(0, extraRemovedLast)
    }
}


