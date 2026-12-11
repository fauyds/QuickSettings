package com.example.ui.overlay

import androidx.compose.ui.unit.dp
import com.example.model.QsTileModel
import com.example.model.TileCategory
import com.example.model.TileGridSpan
import com.example.model.TileState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
}
