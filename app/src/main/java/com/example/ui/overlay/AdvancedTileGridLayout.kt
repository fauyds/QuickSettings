package com.example.ui.overlay

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.QsTileModel
import com.example.model.TileGridSpan
import kotlin.math.roundToInt

/**
 * Placement result for a Quick Settings tile inside a multi-span page grid.
 */
data class PlacedQsTile(
    val tile: QsTileModel,
    val pageIndex: Int,
    val col: Int,
    val row: Int,
    val colSpan: Int,
    val rowSpan: Int
) {
    val isSquareAspect: Boolean get() = colSpan == rowSpan
}

/**
 * Standard rounded rectangle fallback shape used whenever a tile has non-1:1 proportions
 * in Experimental Advanced Edit Mode.
 */
val AdvancedNonSquareTileShape: Shape = RoundedCornerShape(22.dp)

val AdvancedNonSquareCornerDp: Dp = 22.dp

/**
 * Packs active tiles with arbitrary (colSpan x rowSpan) sizes into pages of [columns] x [maxRows]
 * using first-fit 2D occupancy scanning. Spans are clamped only to the available grid bounds.
 */
fun computeAdvancedTilePlacements(
    tiles: List<QsTileModel>,
    spans: Map<String, TileGridSpan>,
    columns: Int,
    maxRows: Int
): List<List<PlacedQsTile>> {
    if (tiles.isEmpty()) return emptyList()
    val cols = columns.coerceAtLeast(1)
    val rows = maxRows.coerceAtLeast(1)

    val pages = mutableListOf<MutableList<PlacedQsTile>>()
    val occupancy = mutableListOf<Array<BooleanArray>>()

    fun ensurePage(pageIdx: Int) {
        while (pages.size <= pageIdx) {
            pages.add(mutableListOf())
            occupancy.add(Array(rows) { BooleanArray(cols) })
        }
    }

    fun canFit(grid: Array<BooleanArray>, startRow: Int, startCol: Int, rSpan: Int, cSpan: Int): Boolean {
        if (startRow + rSpan > rows || startCol + cSpan > cols) return false
        for (r in startRow until startRow + rSpan) {
            for (c in startCol until startCol + cSpan) {
                if (grid[r][c]) return false
            }
        }
        return true
    }

    fun occupy(grid: Array<BooleanArray>, startRow: Int, startCol: Int, rSpan: Int, cSpan: Int) {
        for (r in startRow until startRow + rSpan) {
            for (c in startCol until startCol + cSpan) {
                grid[r][c] = true
            }
        }
    }

    for (tile in tiles) {
        val rawSpan = spans[tile.id] ?: TileGridSpan(1, 1)
        val cSpan = rawSpan.colSpan.coerceIn(1, cols)
        val rSpan = rawSpan.rowSpan.coerceIn(1, rows)

        var placed = false
        var pageIdx = 0
        while (!placed) {
            ensurePage(pageIdx)
            val grid = occupancy[pageIdx]
            outer@ for (r in 0..(rows - rSpan)) {
                for (c in 0..(cols - cSpan)) {
                    if (canFit(grid, r, c, rSpan, cSpan)) {
                        occupy(grid, r, c, rSpan, cSpan)
                        pages[pageIdx].add(
                            PlacedQsTile(
                                tile = tile,
                                pageIndex = pageIdx,
                                col = c,
                                row = r,
                                colSpan = cSpan,
                                rowSpan = rSpan
                            )
                        )
                        placed = true
                        break@outer
                    }
                }
            }
            if (!placed) {
                pageIdx++
            }
        }
    }

    return pages
}

/**
 * Snaps free-form pixel drag dimensions to integer grid cell spans bounded by available grid capacity.
 */
fun computeSnappedGridSpan(
    rawWidthPx: Float,
    rawHeightPx: Float,
    cellWidthPx: Float,
    cellHeightPx: Float,
    hGapPx: Float,
    vGapPx: Float,
    maxColSpan: Int,
    maxRowSpan: Int
): TileGridSpan {
    val stepW = (cellWidthPx + hGapPx).coerceAtLeast(1f)
    val stepH = (cellHeightPx + vGapPx).coerceAtLeast(1f)
    val snappedCols = ((rawWidthPx + hGapPx) / stepW)
        .roundToInt()
        .coerceIn(1, maxColSpan.coerceAtLeast(1))
    val snappedRows = ((rawHeightPx + vGapPx) / stepH)
        .roundToInt()
        .coerceIn(1, maxRowSpan.coerceAtLeast(1))
    return TileGridSpan(colSpan = snappedCols, rowSpan = snappedRows)
}

/**
 * Custom XML tile shapes are permitted only when the tile has a 1:1 grid aspect ratio
 * (equal column span and row span). Non-1:1 proportions fall back to a rounded rectangle.
 */
fun isTileShapeCustomAllowed(colSpan: Int, rowSpan: Int): Boolean {
    return colSpan.coerceAtLeast(1) == rowSpan.coerceAtLeast(1)
}

/**
 * During active free-form drag, blocks custom XML shapes whenever the dragged bounds deviate
 * meaningfully from a 1:1 cell ratio or snap to non-equal spans.
 */
fun isTileShapeCustomAllowedDuringDrag(
    snappedColSpan: Int,
    snappedRowSpan: Int,
    liveWidthPx: Float,
    liveHeightPx: Float,
    cellWidthPx: Float,
    cellHeightPx: Float
): Boolean {
    if (snappedColSpan != snappedRowSpan) return false
    if (cellWidthPx <= 0f || cellHeightPx <= 0f || liveHeightPx <= 0f) return true
    val normW = liveWidthPx / cellWidthPx
    val normH = liveHeightPx / cellHeightPx
    if (normH <= 0f) return true
    val ratio = normW / normH
    return ratio in 0.85f..1.18f
}

/**
 * Resolves the physical shape surface dimensions inside a resized tile cell while keeping
 * custom 1:1 shapes strictly square and expanding non-1:1 rounded rectangles seamlessly.
 */
fun computeAdvancedShapeBoxSize(
    tileWidth: Dp,
    tileHeight: Dp,
    singleCellWidth: Dp,
    singleCellHeight: Dp,
    baseShapeSize: Dp,
    isSquareAspect: Boolean
): Pair<Dp, Dp> {
    val insetX = (singleCellWidth - baseShapeSize).coerceAtLeast(4.dp)
    val insetY = (singleCellHeight - baseShapeSize).coerceAtLeast(4.dp)
    val availW = (tileWidth - insetX).coerceAtLeast(baseShapeSize)
    val availH = (tileHeight - insetY).coerceAtLeast(baseShapeSize)
    return if (isSquareAspect) {
        val side = minOf(availW, availH)
        side to side
    } else {
        availW to availH
    }
}

/**
 * Matches the baseline 1x1 CircularQsTile shape diameter so resized tiles preserve static
 * icon/label proportions while scaling only their container geometry.
 */
fun computeAdvancedBaseShapeSize(
    columns: Int,
    cellWidth: Dp,
    hideLabels: Boolean
): Dp {
    return if (hideLabels) {
        when (columns) {
            4 -> (cellWidth * 0.94f).coerceIn(62.dp, 72.dp)
            3 -> (cellWidth * 0.78f).coerceIn(56.dp, 76.dp)
            else -> (cellWidth * 0.72f).coerceIn(56.dp, 84.dp)
        }
    } else {
        56.dp
    }
}
