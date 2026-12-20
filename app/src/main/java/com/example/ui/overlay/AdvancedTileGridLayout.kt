package com.example.ui.overlay

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.QsTileModel
import com.example.model.TileGridPosition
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
 * Resolves the effective number of tile rows when Advanced Edit Mode is active,
 * adding [additionalRows] (0..4) on top of [baseRows]. Landscape always uses 1 row.
 */
fun resolveEffectiveAdvancedRows(
    baseRows: Int,
    additionalRows: Int,
    advancedModeEnabled: Boolean,
    isLandscape: Boolean = false
): Int {
    if (isLandscape) return 1
    val safeBase = baseRows.coerceAtLeast(1)
    if (!advancedModeEnabled) return safeBase
    return (safeBase + additionalRows.coerceIn(0, 4)).coerceIn(1, 10)
}

/**
 * Resolves the height in dp of a specific tile row [rowIndex] on [pageIndex].
 * When [separateRowHeightEnabled] is true and a custom height is configured for
 * `"${pageIndex}_${rowIndex}"`, returns that clamped height (56..148 dp); otherwise
 * falls back to [defaultRowHeight].
 */
fun resolveRowHeightDp(
    pageIndex: Int,
    rowIndex: Int,
    defaultRowHeight: Dp,
    separateRowHeightEnabled: Boolean,
    pageRowHeights: Map<String, Float>,
    isLandscape: Boolean = false
): Dp {
    if (isLandscape || !separateRowHeightEnabled) return defaultRowHeight
    val custom = pageRowHeights["${pageIndex}_${rowIndex}"]
    return if (custom != null && custom > 0.5f) {
        custom.coerceIn(56f, 148f).dp
    } else {
        defaultRowHeight
    }
}

/**
 * Returns true if any row covered by `[startRow, startRow + rowSpan)` on [pageIndex]
 * has a separate per-row custom height override enabled.
 */
fun hasCustomRowHeightForSpan(
    pageIndex: Int,
    startRow: Int,
    rowSpan: Int,
    separateRowHeightEnabled: Boolean,
    pageRowHeights: Map<String, Float>
): Boolean {
    if (!separateRowHeightEnabled) return false
    val safeSpan = rowSpan.coerceAtLeast(1)
    for (r in startRow until (startRow + safeSpan)) {
        val custom = pageRowHeights["${pageIndex}_${r}"]
        if (custom != null && custom > 0.5f) return true
    }
    return false
}

/**
 * Resolves the ordered list of row heights (dp) for every row on [pageIndex].
 */
fun resolvePageRowHeightsDp(
    pageIndex: Int,
    rowCount: Int,
    defaultRowHeight: Dp,
    separateRowHeightEnabled: Boolean,
    pageRowHeights: Map<String, Float>,
    isLandscape: Boolean = false
): List<Dp> {
    val safeRows = rowCount.coerceAtLeast(1)
    return List(safeRows) { rowIdx ->
        resolveRowHeightDp(
            pageIndex = pageIndex,
            rowIndex = rowIdx,
            defaultRowHeight = defaultRowHeight,
            separateRowHeightEnabled = separateRowHeightEnabled,
            pageRowHeights = pageRowHeights,
            isLandscape = isLandscape
        )
    }
}

/**
 * Computes the total vertical height in dp required to display a page whose rows have
 * individual heights [rowHeights] separated by [rowGap].
 */
fun computeVariablePageGridHeightDp(
    rowHeights: List<Dp>,
    rowGap: Dp
): Dp {
    if (rowHeights.isEmpty()) return 0.dp
    var total = 0.dp
    for (i in rowHeights.indices) {
        total += rowHeights[i]
        if (i > 0) total += rowGap
    }
    return total
}

/**
 * Computes the top Y offset in dp for [rowIndex] within a grid of variable [rowHeights].
 */
fun computeRowTopOffsetDp(
    rowHeights: List<Dp>,
    rowIndex: Int,
    rowGap: Dp
): Dp {
    val limit = rowIndex.coerceIn(0, rowHeights.size)
    var y = 0.dp
    for (i in 0 until limit) {
        y += rowHeights[i] + rowGap
    }
    return y
}

/**
 * Computes the spanned height in dp for a tile starting at [startRow] and covering [rowSpan] rows
 * within a grid of variable [rowHeights].
 */
fun computeRowSpanHeightDp(
    rowHeights: List<Dp>,
    startRow: Int,
    rowSpan: Int,
    rowGap: Dp
): Dp {
    val safeSpan = rowSpan.coerceAtLeast(1)
    val fallback = rowHeights.lastOrNull() ?: 96.dp
    var total = 0.dp
    for (i in 0 until safeSpan) {
        total += rowHeights.getOrElse(startRow + i) { fallback }
        if (i > 0) total += rowGap
    }
    return total
}

/**
 * Resolves all row indices on a page that should resize together when adjusting [targetRow].
 * Whenever any tile spans multiple rows vertically (`rowSpan > 1`) and covers [targetRow]
 * (including transitively across overlapping/chained multi-row tiles), all rows occupied by
 * those multi-row tiles are returned together in sorted ascending order.
 */
fun resolveLinkedRowIndicesForResize(
    pagePlacedTiles: List<PlacedQsTile>,
    targetRow: Int,
    maxRows: Int
): List<Int> {
    val safeMaxRows = maxRows.coerceAtLeast(1)
    val clampedTarget = targetRow.coerceIn(0, safeMaxRows - 1)
    val affected = linkedSetOf(clampedTarget)
    val multiRowTiles = pagePlacedTiles.filter { it.rowSpan > 1 }
    if (multiRowTiles.isEmpty()) return listOf(clampedTarget)

    var changed = true
    while (changed) {
        changed = false
        for (placed in multiRowTiles) {
            val startR = placed.row.coerceIn(0, safeMaxRows - 1)
            val endExclusive = (placed.row + placed.rowSpan).coerceIn(startR + 1, safeMaxRows)
            val overlaps = (startR until endExclusive).any { it in affected }
            if (overlaps) {
                for (r in startR until endExclusive) {
                    if (affected.add(r)) {
                        changed = true
                    }
                }
            }
        }
    }
    return affected.sorted()
}

/**
 * Computes the live row height (dp) during a vertical drag of [draggedRowIndex] across a
 * set of [linkedRows], dividing the screen-space Y delta by the number of linked rows at or
 * above [draggedRowIndex] so the dragged bottom handle tracks the user's finger 1:1.
 */
fun computeLinkedRowResizeHeightDp(
    dragStartHeightDp: Float,
    totalDeltaDp: Float,
    draggedRowIndex: Int,
    linkedRows: List<Int>,
    minHeightDp: Float,
    maxHeightDp: Float
): Float {
    val rowsAboveAndIncluding = linkedRows.count { it <= draggedRowIndex }.coerceAtLeast(1)
    val perRowDeltaDp = totalDeltaDp / rowsAboveAndIncluding.toFloat()
    return (dragStartHeightDp + perRowDeltaDp).coerceIn(minHeightDp, maxHeightDp)
}

/**
 * Formats the pill label for a row height drag handle, showing a range (e.g. "R1–R4 • 110dp")
 * when multiple rows are linked together by a tall tile.
 */
fun formatRowHeightHandleLabel(
    rowIndex: Int,
    linkedRows: List<Int>,
    isCustomized: Boolean,
    heightDp: Int
): String {
    val heightPart = if (isCustomized) "${heightDp}dp" else "Auto"
    val rowPart = if (linkedRows.size <= 1) {
        "R${rowIndex + 1}"
    } else {
        val sorted = linkedRows.sorted()
        val isContiguous = sorted.last() - sorted.first() + 1 == sorted.size
        if (isContiguous) {
            "R${sorted.first() + 1}–R${sorted.last() + 1}"
        } else {
            "R${rowIndex + 1} (${sorted.size} rows)"
        }
    }
    return "$rowPart • $heightPart"
}

/**
 * Computed proportional preview layout dimensions so tile previews render at realistic
 * true-to-grid proportions without artificial 1x1 size caps, scaling down proportionally
 * only when the true tile dimensions exceed the available popup preview viewport.
 */
data class RealisticPreviewMetrics(
    val renderWidthDp: Dp,
    val renderHeightDp: Dp,
    val displayWidthDp: Dp,
    val displayHeightDp: Dp,
    val scale: Float
)

fun computeRealisticTilePreviewMetrics(
    realTileWidthDp: Dp,
    realTileHeightDp: Dp,
    availableWidthDp: Dp,
    maxViewportHeightDp: Dp
): RealisticPreviewMetrics {
    val safeRealW = realTileWidthDp.value.coerceAtLeast(40f)
    val safeRealH = realTileHeightDp.value.coerceAtLeast(40f)
    val safeAvailW = availableWidthDp.value.coerceAtLeast(60f)
    val safeMaxH = maxViewportHeightDp.value.coerceAtLeast(80f)
    val scale = minOf(1f, safeAvailW / safeRealW, safeMaxH / safeRealH).coerceIn(0.25f, 1f)
    return RealisticPreviewMetrics(
        renderWidthDp = safeRealW.dp,
        renderHeightDp = safeRealH.dp,
        displayWidthDp = (safeRealW * scale).dp,
        displayHeightDp = (safeRealH * scale).dp,
        scale = scale
    )
}

/**
 * Snaps a free-form vertical pixel drag height to the nearest integer row span when rows on the
 * page can have different individual heights.
 */
fun computeSnappedRowSpanForVariableRows(
    rawHeightPx: Float,
    startRow: Int,
    rowHeightsPx: List<Float>,
    vGapPx: Float,
    maxRowSpan: Int
): Int {
    val safeMax = maxRowSpan.coerceAtLeast(1)
    val fallback = rowHeightsPx.lastOrNull() ?: 100f
    var bestSpan = 1
    var bestDiff = Float.MAX_VALUE
    var cumulative = 0f
    for (span in 1..safeMax) {
        cumulative += rowHeightsPx.getOrElse(startRow + span - 1) { fallback }
        if (span > 1) cumulative += vGapPx
        val diff = kotlin.math.abs(rawHeightPx - cumulative)
        if (diff < bestDiff) {
            bestDiff = diff
            bestSpan = span
        }
    }
    return bestSpan
}

/**
 * Smoothly interpolates the QS ViewPager container height across adjacent pages as [scrollPosition]
 * moves between pages that may have different total row heights.
 */
fun computeInterpolatedQsPagerHeightDp(
    scrollPosition: Float,
    pageCount: Int,
    pageHeightProvider: (pageIndex: Int) -> Dp
): Dp {
    val safePageCount = pageCount.coerceAtLeast(1)
    val clampedPos = scrollPosition.coerceIn(0f, (safePageCount - 1).toFloat())
    val leftPage = kotlin.math.floor(clampedPos.toDouble()).toInt().coerceIn(0, safePageCount - 1)
    val rightPage = (leftPage + 1).coerceAtMost(safePageCount - 1)
    val fraction = (clampedPos - leftPage).coerceIn(0f, 1f)
    val leftHeight = pageHeightProvider(leftPage)
    if (leftPage == rightPage || fraction <= 0.0001f) return leftHeight
    val rightHeight = pageHeightProvider(rightPage)
    return leftHeight + (rightHeight - leftHeight) * fraction
}

/**
 * Computes the maximum viewport height for the QS tile pager before the container caps
 * its height and enables vertical scrolling inside each page.
 * Ensures the QS header, brightness slider, footer, and page indicators remain on screen
 * even when many rows or tall custom row heights are configured.
 */
fun computeMaxQsPagerViewportHeightDp(
    screenHeightDp: Int,
    isLandscape: Boolean
): Dp {
    val safeScreenH = screenHeightDp.coerceAtLeast(320)
    return if (isLandscape) {
        (safeScreenH - 190).coerceIn(130, 320).dp
    } else {
        minOf(
            (safeScreenH * 0.58f).roundToInt(),
            safeScreenH - 290
        ).coerceIn(220, 580).dp
    }
}

/**
 * Computes the available viewport height for the QS tile pager dynamically from [screenHeightDp]
 * minus the actually visible [reservedChromeHeightDp] (header, brightness bar, footer, media),
 * avoiding premature scrolling when additional or resized rows still fit comfortably on screen.
 */
fun computeAvailableQsPagerViewportHeightDp(
    screenHeightDp: Int,
    isLandscape: Boolean,
    reservedChromeHeightDp: Int
): Dp {
    val safeScreenH = screenHeightDp.coerceAtLeast(320)
    val minViewportDp = if (isLandscape) 130 else 220
    return (safeScreenH - reservedChromeHeightDp.coerceAtLeast(0))
        .coerceAtLeast(minViewportDp)
        .dp
}

/**
 * Packs active tiles with arbitrary (colSpan x rowSpan) sizes into pages of [columns] x pageRows
 * using first-fit 2D occupancy scanning. When [pageMaxRowsProvider] is provided, each page can
 * have its own independent row count (column height). Spans are clamped safely so tiles never
 * fail to place.
 */
fun computeAdvancedTilePlacements(
    tiles: List<QsTileModel>,
    spans: Map<String, TileGridSpan>,
    columns: Int,
    maxRows: Int,
    pageMaxRowsProvider: ((pageIndex: Int) -> Int)? = null
): List<List<PlacedQsTile>> {
    if (tiles.isEmpty()) return emptyList()
    val cols = columns.coerceAtLeast(1)
    val defaultRows = maxRows.coerceAtLeast(1)

    fun rowsForPage(pageIdx: Int): Int {
        return (pageMaxRowsProvider?.invoke(pageIdx) ?: defaultRows).coerceAtLeast(1)
    }

    val pages = mutableListOf<MutableList<PlacedQsTile>>()
    val occupancy = mutableListOf<Array<BooleanArray>>()

    fun ensurePage(pageIdx: Int) {
        while (pages.size <= pageIdx) {
            val nextPageIdx = pages.size
            val pageRows = rowsForPage(nextPageIdx)
            pages.add(mutableListOf())
            occupancy.add(Array(pageRows) { BooleanArray(cols) })
        }
    }

    fun canFit(grid: Array<BooleanArray>, startRow: Int, startCol: Int, rSpan: Int, cSpan: Int): Boolean {
        val pageRows = grid.size
        if (startRow + rSpan > pageRows || startCol + cSpan > cols) return false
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

    fun canLaterPageFitRowSpan(fromPageIdx: Int, desiredRowSpan: Int): Boolean {
        if (pageMaxRowsProvider == null) return false
        val lookaheadEnd = fromPageIdx + 8
        for (futureIdx in (fromPageIdx + 1)..lookaheadEnd) {
            if (rowsForPage(futureIdx) >= desiredRowSpan) return true
        }
        return false
    }

    for (tile in tiles) {
        val rawSpan = spans[tile.id] ?: TileGridSpan(1, 1)
        val cSpan = rawSpan.colSpan.coerceIn(1, cols)
        val desiredRSpan = rawSpan.rowSpan.coerceAtLeast(1)

        var placed = false
        var pageIdx = 0
        while (!placed) {
            ensurePage(pageIdx)
            val grid = occupancy[pageIdx]
            val pageRows = grid.size
            val rSpan = if (desiredRSpan > pageRows && canLaterPageFitRowSpan(pageIdx, desiredRSpan)) {
                // Skip this shorter page so the tall tile flows onto the taller page ahead.
                pageIdx++
                continue
            } else {
                desiredRSpan.coerceIn(1, pageRows)
            }

            outer@ for (r in 0..(pageRows - rSpan)) {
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
 * Places tiles strictly at their locked [explicitPositions] without auto-pushing or reflowing
 * neighboring tiles. Tiles may overlap the same (col, row) cells during editing; any tile
 * lacking an explicit coordinate is seeded into the first free cell without moving locked tiles.
 */
fun computeFreePlacementTileLayout(
    tiles: List<QsTileModel>,
    spans: Map<String, TileGridSpan>,
    explicitPositions: Map<String, TileGridPosition>,
    columns: Int,
    maxRows: Int,
    pageMaxRowsProvider: ((pageIndex: Int) -> Int)? = null
): List<List<PlacedQsTile>> {
    if (tiles.isEmpty()) return emptyList()
    val cols = columns.coerceAtLeast(1)
    val defaultRows = maxRows.coerceAtLeast(1)

    fun rowsForPage(pageIdx: Int): Int {
        return (pageMaxRowsProvider?.invoke(pageIdx) ?: defaultRows).coerceAtLeast(1)
    }

    val pages = mutableListOf<MutableList<PlacedQsTile>>()
    val occupancy = mutableListOf<Array<BooleanArray>>()

    fun ensurePage(pageIdx: Int) {
        while (pages.size <= pageIdx) {
            val nextPageIdx = pages.size
            val pageRows = rowsForPage(nextPageIdx)
            pages.add(mutableListOf())
            occupancy.add(Array(pageRows) { BooleanArray(cols) })
        }
    }

    fun canFit(grid: Array<BooleanArray>, startRow: Int, startCol: Int, rSpan: Int, cSpan: Int): Boolean {
        val pageRows = grid.size
        if (startRow + rSpan > pageRows || startCol + cSpan > cols) return false
        for (r in startRow until startRow + rSpan) {
            for (c in startCol until startCol + cSpan) {
                if (grid[r][c]) return false
            }
        }
        return true
    }

    fun occupy(grid: Array<BooleanArray>, startRow: Int, startCol: Int, rSpan: Int, cSpan: Int) {
        val pageRows = grid.size
        for (r in startRow until (startRow + rSpan).coerceAtMost(pageRows)) {
            for (c in startCol until (startCol + cSpan).coerceAtMost(cols)) {
                grid[r][c] = true
            }
        }
    }

    val unpositioned = mutableListOf<QsTileModel>()

    // Pass 1: Lock every tile with an explicit coordinate strictly in place (allowing overlaps).
    for (tile in tiles) {
        val explicit = explicitPositions[tile.id]
        if (explicit == null) {
            unpositioned.add(tile)
            continue
        }
        val pageIdx = explicit.pageIndex.coerceAtLeast(0)
        ensurePage(pageIdx)
        val pageRows = occupancy[pageIdx].size
        val rawSpan = spans[tile.id] ?: TileGridSpan(1, 1)
        val cSpan = rawSpan.colSpan.coerceIn(1, cols)
        val rSpan = rawSpan.rowSpan.coerceIn(1, pageRows)
        val clampedCol = explicit.col.coerceIn(0, (cols - cSpan).coerceAtLeast(0))
        val clampedRow = explicit.row.coerceIn(0, (pageRows - rSpan).coerceAtLeast(0))
        occupy(occupancy[pageIdx], clampedRow, clampedCol, rSpan, cSpan)
        pages[pageIdx].add(
            PlacedQsTile(
                tile = tile,
                pageIndex = pageIdx,
                col = clampedCol,
                row = clampedRow,
                colSpan = cSpan,
                rowSpan = rSpan
            )
        )
    }

    // Pass 2: Seed any tile without an explicit coordinate into the first free cell.
    for (tile in unpositioned) {
        val rawSpan = spans[tile.id] ?: TileGridSpan(1, 1)
        val cSpan = rawSpan.colSpan.coerceIn(1, cols)
        val desiredRSpan = rawSpan.rowSpan.coerceAtLeast(1)
        var placed = false
        var pageIdx = 0
        while (!placed) {
            ensurePage(pageIdx)
            val grid = occupancy[pageIdx]
            val pageRows = grid.size
            val rSpan = desiredRSpan.coerceIn(1, pageRows)
            outer@ for (r in 0..(pageRows - rSpan)) {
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

    // Keep ordering deterministic per page according to input tile list so z-order stays predictable.
    val tileOrder = tiles.withIndex().associate { it.value.id to it.index }
    pages.forEach { page ->
        page.sortBy { tileOrder[it.tile.id] ?: Int.MAX_VALUE }
    }

    // Trim trailing completely empty pages while retaining any earlier sparse page.
    while (pages.size > 1 && pages.last().isEmpty()) {
        pages.removeAt(pages.lastIndex)
    }

    return pages
}

/**
 * Unified placement dispatcher for Advanced Edit Mode:
 * - When [allowOverlapMode] is true, honors locked [explicitPositions] without auto-pushing neighbors.
 * - When [allowOverlapMode] is false, uses the standard first-fit auto-reflow packer.
 */
fun computeEffectiveAdvancedTilePlacements(
    tiles: List<QsTileModel>,
    spans: Map<String, TileGridSpan>,
    explicitPositions: Map<String, TileGridPosition>,
    allowOverlapMode: Boolean,
    columns: Int,
    maxRows: Int,
    pageMaxRowsProvider: ((pageIndex: Int) -> Int)? = null
): List<List<PlacedQsTile>> {
    return if (allowOverlapMode) {
        computeFreePlacementTileLayout(
            tiles = tiles,
            spans = spans,
            explicitPositions = explicitPositions,
            columns = columns,
            maxRows = maxRows,
            pageMaxRowsProvider = pageMaxRowsProvider
        )
    } else {
        computeAdvancedTilePlacements(
            tiles = tiles,
            spans = spans,
            columns = columns,
            maxRows = maxRows,
            pageMaxRowsProvider = pageMaxRowsProvider
        )
    }
}

/**
 * Extracts a map of locked [TileGridPosition] coordinates from an existing list of placed pages.
 */
fun extractPositionsFromPlacements(
    pages: List<List<PlacedQsTile>>
): Map<String, TileGridPosition> {
    val result = linkedMapOf<String, TileGridPosition>()
    pages.forEachIndexed { pageIdx, page ->
        page.forEach { placed ->
            result[placed.tile.id] = TileGridPosition(
                pageIndex = pageIdx,
                col = placed.col,
                row = placed.row
            )
        }
    }
    return result
}

/**
 * Inserts a blank page immediately underneath [afterPageIndex] (at `afterPageIndex + 1`).
 * - If occupied pages exist below [afterPageIndex], shifts their tiles down by +1 page index
 *   so `afterPageIndex + 1` becomes an empty blank page right below the edited page.
 * - Otherwise appends a trailing blank page via [currentExtraBlankPages] + 1.
 */
fun insertBlankPageAfter(
    positions: Map<String, TileGridPosition>,
    afterPageIndex: Int,
    currentOccupiedPageCount: Int,
    currentExtraBlankPages: Int
): Pair<Map<String, TileGridPosition>, Int> {
    val safeAfter = afterPageIndex.coerceAtLeast(0)
    val lastOccupiedIndex = (currentOccupiedPageCount - 1).coerceAtLeast(-1)
    return if (safeAfter < lastOccupiedIndex) {
        val shifted = positions.mapValues { (_, pos) ->
            if (pos.pageIndex > safeAfter) {
                pos.copy(pageIndex = pos.pageIndex + 1)
            } else {
                pos
            }
        }
        shifted to currentExtraBlankPages.coerceAtLeast(0)
    } else {
        positions to (currentExtraBlankPages.coerceAtLeast(0) + 1)
    }
}

/**
 * Removes an empty blank page at [removePageIndex], pulling any subsequent pages up by -1
 * or decrementing trailing [currentExtraBlankPages].
 */
fun removeEmptyPageAt(
    positions: Map<String, TileGridPosition>,
    removePageIndex: Int,
    currentOccupiedPageCount: Int,
    currentExtraBlankPages: Int
): Pair<Map<String, TileGridPosition>, Int> {
    val safeRemove = removePageIndex.coerceAtLeast(0)
    return if (safeRemove >= currentOccupiedPageCount) {
        positions to (currentExtraBlankPages - 1).coerceAtLeast(0)
    } else {
        val shifted = positions.mapValues { (_, pos) ->
            if (pos.pageIndex > safeRemove) {
                pos.copy(pageIndex = (pos.pageIndex - 1).coerceAtLeast(0))
            } else {
                pos
            }
        }
        shifted to currentExtraBlankPages.coerceAtLeast(0)
    }
}

/**
 * Returns the set of all tile IDs that collide/overlap with at least one other tile
 * (occupying one or more shared `(col, row)` cells on the same page).
 */
fun detectOverlappingTileIds(
    pages: List<List<PlacedQsTile>>
): Set<String> {
    val collidingIds = linkedSetOf<String>()
    pages.forEach { page ->
        if (page.size < 2) return@forEach
        val cellOccupants = HashMap<Long, MutableList<String>>()
        for (placed in page) {
            val endRow = placed.row + placed.rowSpan.coerceAtLeast(1)
            val endCol = placed.col + placed.colSpan.coerceAtLeast(1)
            for (r in placed.row until endRow) {
                for (c in placed.col until endCol) {
                    val cellKey = (r.toLong() shl 32) or (c.toLong() and 0xFFFFFFFFL)
                    val list = cellOccupants.getOrPut(cellKey) { mutableListOf() }
                    list.add(placed.tile.id)
                    if (list.size >= 2) {
                        collidingIds.addAll(list)
                    }
                }
            }
        }
    }
    return collidingIds
}

/**
 * Detects overlapping tile IDs while substituting a live in-progress drag or resize candidate
 * for [overrideTileId] (or inserting a candidate when dragging a new inactive tile over the grid).
 */
fun detectOverlappingTileIdsWithOverride(
    pages: List<List<PlacedQsTile>>,
    columns: Int,
    maxRows: Int,
    overrideTileId: String? = null,
    overridePageIndex: Int? = null,
    overrideCol: Int? = null,
    overrideRow: Int? = null,
    overrideColSpan: Int? = null,
    overrideRowSpan: Int? = null,
    pageMaxRowsProvider: ((pageIndex: Int) -> Int)? = null
): Set<String> {
    if (overrideTileId == null) return detectOverlappingTileIds(pages)
    val cols = columns.coerceAtLeast(1)
    val defaultRows = maxRows.coerceAtLeast(1)
    fun rowsForPage(pageIdx: Int): Int {
        return (pageMaxRowsProvider?.invoke(pageIdx) ?: defaultRows).coerceAtLeast(1)
    }

    data class RectEntry(
        val id: String,
        val pageIndex: Int,
        val col: Int,
        val row: Int,
        val colSpan: Int,
        val rowSpan: Int
    )

    val entriesByPage = linkedMapOf<Int, MutableList<RectEntry>>()
    var foundExisting = false

    pages.forEachIndexed { pageIdx, page ->
        page.forEach { placed ->
            if (placed.tile.id == overrideTileId) {
                foundExisting = true
                val targetPage = (overridePageIndex ?: pageIdx).coerceAtLeast(0)
                val pageRows = rowsForPage(targetPage)
                val cSpan = (overrideColSpan ?: placed.colSpan).coerceIn(1, cols)
                val rSpan = (overrideRowSpan ?: placed.rowSpan).coerceIn(1, pageRows)
                val col = (overrideCol ?: placed.col).coerceIn(0, (cols - cSpan).coerceAtLeast(0))
                val row = (overrideRow ?: placed.row).coerceIn(0, (pageRows - rSpan).coerceAtLeast(0))
                entriesByPage.getOrPut(targetPage) { mutableListOf() }.add(
                    RectEntry(placed.tile.id, targetPage, col, row, cSpan, rSpan)
                )
            } else {
                entriesByPage.getOrPut(pageIdx) { mutableListOf() }.add(
                    RectEntry(
                        id = placed.tile.id,
                        pageIndex = pageIdx,
                        col = placed.col,
                        row = placed.row,
                        colSpan = placed.colSpan,
                        rowSpan = placed.rowSpan
                    )
                )
            }
        }
    }

    if (!foundExisting && overridePageIndex != null && overrideCol != null && overrideRow != null) {
        val targetPage = overridePageIndex.coerceAtLeast(0)
        val pageRows = rowsForPage(targetPage)
        val cSpan = (overrideColSpan ?: 1).coerceIn(1, cols)
        val rSpan = (overrideRowSpan ?: 1).coerceIn(1, pageRows)
        val col = overrideCol.coerceIn(0, (cols - cSpan).coerceAtLeast(0))
        val row = overrideRow.coerceIn(0, (pageRows - rSpan).coerceAtLeast(0))
        entriesByPage.getOrPut(targetPage) { mutableListOf() }.add(
            RectEntry(overrideTileId, targetPage, col, row, cSpan, rSpan)
        )
    }

    val collidingIds = linkedSetOf<String>()
    entriesByPage.values.forEach { pageEntries ->
        if (pageEntries.size < 2) return@forEach
        val cellOccupants = HashMap<Long, MutableList<String>>()
        for (entry in pageEntries) {
            val endRow = entry.row + entry.rowSpan.coerceAtLeast(1)
            val endCol = entry.col + entry.colSpan.coerceAtLeast(1)
            for (r in entry.row until endRow) {
                for (c in entry.col until endCol) {
                    val cellKey = (r.toLong() shl 32) or (c.toLong() and 0xFFFFFFFFL)
                    val list = cellOccupants.getOrPut(cellKey) { mutableListOf() }
                    list.add(entry.id)
                    if (list.size >= 2) {
                        collidingIds.addAll(list)
                    }
                }
            }
        }
    }
    return collidingIds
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
 * Returns true when a tile renders without an outside label below it (either labels are hidden
 * or moved inside the tile), factoring in per-tile inside-style overrides in Advanced Edit Mode.
 */
fun isTileOutsideLabelHidden(
    tileId: String,
    advancedModeEnabled: Boolean,
    globalDisableLabels: Boolean,
    globalLabelsInside: Boolean,
    perTileInsideStyles: Map<String, com.example.model.TileInsideStyle>
): Boolean {
    val perTile = if (advancedModeEnabled) {
        perTileInsideStyles[tileId]?.takeIf { !it.isDefault }
    } else {
        null
    }
    val effectiveHide = perTile?.hideLabel ?: globalDisableLabels
    val effectiveInside = perTile?.labelsInside ?: globalLabelsInside
    return effectiveHide || effectiveInside
}

/**
 * Returns true when a tile displays an outside subtitle below its shape surface,
 * respecting global and per-tile Hide Labels, Hide Subtitle, and Subtitle Inside Tile settings.
 */
fun isTileOutsideSubtitleVisible(
    tileId: String,
    advancedModeEnabled: Boolean,
    globalDisableLabels: Boolean,
    globalHideSubtitles: Boolean,
    globalSubtitlesInside: Boolean,
    perTileInsideStyles: Map<String, com.example.model.TileInsideStyle>,
    globalHideWidgetSubtitles: Boolean = true
): Boolean {
    val perTile = if (advancedModeEnabled) {
        perTileInsideStyles[tileId]?.takeIf { !it.isDefault }
    } else {
        null
    }
    val effectiveHideLabels = perTile?.hideLabel ?: globalDisableLabels
    if (effectiveHideLabels) return false
    if (isAppWidgetTileId(tileId)) {
        val widgetHidden = perTile?.hideSubtitle ?: (globalHideWidgetSubtitles || globalHideSubtitles)
        if (widgetHidden) return false
    } else {
        val effectiveHideSubtitle = perTile?.hideSubtitle ?: globalHideSubtitles
        if (effectiveHideSubtitle) return false
    }
    val effectiveSubtitlesInside = if (advancedModeEnabled) {
        perTile?.subtitlesInside ?: globalSubtitlesInside
    } else {
        false
    }
    return !effectiveSubtitlesInside
}

/**
 * Returns true when a tile renders an outside subtitle below its card/shape, including
 * custom-sized (>1x1) complication widgets whose subtitle is generated dynamically even when
 * [QsTileModel.subtitle] is initially blank. Standard 1x1 tiles are unaffected.
 */
fun isTileOutsideSubtitleShown(
    tile: QsTileModel,
    colSpan: Int,
    rowSpan: Int,
    advancedModeEnabled: Boolean,
    globalDisableLabels: Boolean,
    globalHideSubtitles: Boolean,
    globalSubtitlesInside: Boolean,
    perTileInsideStyles: Map<String, com.example.model.TileInsideStyle>,
    globalHideWidgetSubtitles: Boolean = true
): Boolean {
    if (!isTileOutsideSubtitleVisible(
            tileId = tile.id,
            advancedModeEnabled = advancedModeEnabled,
            globalDisableLabels = globalDisableLabels,
            globalHideSubtitles = globalHideSubtitles,
            globalSubtitlesInside = globalSubtitlesInside,
            perTileInsideStyles = perTileInsideStyles,
            globalHideWidgetSubtitles = globalHideWidgetSubtitles
        )
    ) return false
    if (tile.subtitle.isNotBlank()) return true
    val isCustomSized = colSpan.coerceAtLeast(1) > 1 || rowSpan.coerceAtLeast(1) > 1
    return isCustomSized && (tile.isComplicationTile || tile.complicationSpec != null)
}

/**
 * Computes a strictly 1:1 square shape side for tiles inside the Available Tiles section
 * when Advanced Edit Mode is active.
 */
fun computeAvailablePoolSquareSideDp(
    targetTileWidth: Dp,
    hideOutsideLabels: Boolean
): Dp {
    return if (hideOutsideLabels) {
        (targetTileWidth * 0.82f).coerceIn(52.dp, 68.dp).coerceAtMost(targetTileWidth)
    } else {
        minOf(56.dp, targetTileWidth)
    }
}

/**
 * Resolves the effective XML shape ID for a 1:1 tile based on its active/inactive state,
 * supporting separate per-tile ON and OFF custom shapes with fallback to global state shapes.
 */
fun resolvePerTileCustomShapeIdForState(
    isActive: Boolean,
    perTileActiveShapeId: String?,
    perTileInactiveShapeId: String?,
    globalActiveShapeId: String,
    globalInactiveShapeId: String
): String {
    val overrideId = if (isActive) perTileActiveShapeId else perTileInactiveShapeId
    return overrideId?.takeIf { it.isNotBlank() }
        ?: if (isActive) globalActiveShapeId else globalInactiveShapeId
}

/**
 * Resolves the effective single-row cell height in dp for Advanced Edit Mode and live QS grids.
 * When [advancedModeEnabled] is true and [customTileHeightDp] > 0, uses the user-configured height;
 * otherwise falls back to the automatic height based on label visibility.
 */
fun resolveEffectiveAdvancedRowHeightDp(
    advancedModeEnabled: Boolean,
    customTileHeightDp: Float,
    disableLabels: Boolean,
    labelsInside: Boolean,
    defaultWithLabelsDp: Dp = 96.dp,
    hideSubtitles: Boolean = false,
    subtitlesInside: Boolean = false
): Dp {
    if (advancedModeEnabled && customTileHeightDp > 0.5f) {
        return customTileHeightDp.coerceIn(56f, 148f).dp
    }
    return when {
        disableLabels -> 76.dp
        labelsInside -> 84.dp
        advancedModeEnabled && (hideSubtitles || subtitlesInside) -> minOf(defaultWithLabelsDp, 86.dp)
        else -> defaultWithLabelsDp
    }
}

/**
 * Resolves the physical shape surface dimensions inside a resized tile cell while keeping
 * custom 1:1 shapes strictly square and expanding non-1:1 rounded rectangles seamlessly.
 * When [noOutsideLabel] is true (hidden or inside labels), the tile fills its cell width
 * completely without horizontal side gaps, even when surrounded by tiles that have outside labels.
 * When [hasCustomTileHeight] is true, the shape height responds directly to the user's Tile Height slider.
 */
fun computeAdvancedShapeBoxSize(
    tileWidth: Dp,
    tileHeight: Dp,
    singleCellWidth: Dp,
    singleCellHeight: Dp,
    baseShapeSize: Dp,
    isSquareAspect: Boolean,
    noOutsideLabel: Boolean = false,
    hasCustomTileHeight: Boolean = false,
    reserveSubtitleSpace: Boolean = false
): Pair<Dp, Dp> {
    if (noOutsideLabel) {
        if (hasCustomTileHeight) {
            return tileWidth to tileHeight
        }
        val singleRowVisualH = minOf(singleCellWidth, singleCellHeight)
        val verticalInset = (singleCellHeight - singleRowVisualH).coerceAtLeast(0.dp)
        val availH = (tileHeight - verticalInset).coerceAtLeast(singleRowVisualH)
        return if (isSquareAspect) {
            val side = minOf(tileWidth, availH)
            side to side
        } else {
            tileWidth to availH
        }
    }
    if (hasCustomTileHeight) {
        val labelReserve = if (reserveSubtitleSpace) 38.dp else 30.dp
        val availH = (tileHeight - labelReserve).coerceAtLeast(36.dp)
        val insetX = (singleCellWidth - baseShapeSize).coerceAtLeast(4.dp)
        val availW = (tileWidth - insetX).coerceAtLeast(baseShapeSize.coerceAtMost(tileWidth))
        return if (isSquareAspect && availH <= availW) {
            availH to availH
        } else {
            availW to availH
        }
    }
    val insetX = (singleCellWidth - baseShapeSize).coerceAtLeast(4.dp)
    val minInsetY = if (reserveSubtitleSpace) 38.dp else 30.dp
    val insetY = maxOf(singleCellHeight - baseShapeSize, minInsetY).coerceAtMost((tileHeight - 40.dp).coerceAtLeast(4.dp))
    val availW = (tileWidth - insetX).coerceAtLeast(baseShapeSize)
    val availH = (tileHeight - insetY).coerceAtLeast(baseShapeSize.coerceAtMost(tileHeight))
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
        cellWidth
    } else {
        minOf(56.dp, cellWidth)
    }
}

/**
 * Large tile custom styles apply only when Advanced Edit Mode is ON and the tile spans more than
 * 1x1 (e.g., 2x1, 1x2, 2x2). Standard 1x1 tiles always keep standard 1x1 styling.
 */
fun resolveEffectiveLargeTileStyle(
    advancedModeEnabled: Boolean,
    colSpan: Int,
    rowSpan: Int,
    storedStyle: com.example.model.LargeTileCustomStyle?,
    globalStyle: com.example.model.LargeTileCustomStyle? = null,
    allow1x1TileStyle: Boolean = false
): com.example.model.LargeTileCustomStyle? {
    val effectiveGlobal = globalStyle?.takeIf { !it.isDefault }
    if (!advancedModeEnabled) return effectiveGlobal
    val isLarge = colSpan.coerceAtLeast(1) > 1 || rowSpan.coerceAtLeast(1) > 1
    val perTile = if (isLarge || allow1x1TileStyle) storedStyle?.takeIf { !it.isDefault } else null
    if (perTile == null) return effectiveGlobal
    if (effectiveGlobal == null) return perTile
    return com.example.model.LargeTileCustomStyle(
        preset = if (perTile.preset != com.example.model.LargeTileStylePreset.DEFAULT) perTile.preset else effectiveGlobal.preset,
        customAccentArgb = perTile.customAccentArgb ?: effectiveGlobal.customAccentArgb,
        topRimOverride = perTile.topRimOverride ?: effectiveGlobal.topRimOverride,
        removeBackground = perTile.removeBackground ?: effectiveGlobal.removeBackground,
        contentPaddingDp = perTile.contentPaddingDp ?: effectiveGlobal.contentPaddingDp,
        widthScale = perTile.widthScale ?: effectiveGlobal.widthScale,
        useQqsRow2x1Style = perTile.useQqsRow2x1Style ?: effectiveGlobal.useQqsRow2x1Style,
        qqsRow2x1HorizontalLine = perTile.qqsRow2x1HorizontalLine ?: effectiveGlobal.qqsRow2x1HorizontalLine,
        qqsRow2x1PerimeterProgress = perTile.qqsRow2x1PerimeterProgress ?: effectiveGlobal.qqsRow2x1PerimeterProgress,
        complicationSizeStyles = effectiveGlobal.complicationSizeStyles + perTile.complicationSizeStyles,
        visualizerStyleId = perTile.visualizerStyleId ?: effectiveGlobal.visualizerStyleId,
        visualizerDensity = perTile.visualizerDensity ?: effectiveGlobal.visualizerDensity,
        visualizerEnergy = perTile.visualizerEnergy ?: effectiveGlobal.visualizerEnergy,
        visualizerRoundedCaps = perTile.visualizerRoundedCaps ?: effectiveGlobal.visualizerRoundedCaps,
        visualizerShowTrackInfo = perTile.visualizerShowTrackInfo ?: effectiveGlobal.visualizerShowTrackInfo,
        compShowIcon = perTile.compShowIcon ?: effectiveGlobal.compShowIcon,
        compShowTitle = perTile.compShowTitle ?: effectiveGlobal.compShowTitle,
        compShowValue = perTile.compShowValue ?: effectiveGlobal.compShowValue,
        compShowIndicator = perTile.compShowIndicator ?: effectiveGlobal.compShowIndicator,
        compShowSecondaryMeta = perTile.compShowSecondaryMeta ?: effectiveGlobal.compShowSecondaryMeta,
        compIndicatorThickness = perTile.compIndicatorThickness ?: effectiveGlobal.compIndicatorThickness,
        compFlipArrangement = perTile.compFlipArrangement ?: effectiveGlobal.compFlipArrangement,
        compAccentFillStyle = perTile.compAccentFillStyle ?: effectiveGlobal.compAccentFillStyle,
        compInnerScale = perTile.compInnerScale ?: effectiveGlobal.compInnerScale,
        batteryGaugeStyleId = perTile.batteryGaugeStyleId ?: effectiveGlobal.batteryGaugeStyleId,
        batteryInsideHeightScale = perTile.batteryInsideHeightScale ?: effectiveGlobal.batteryInsideHeightScale,
        mediaLongStyleId = perTile.mediaLongStyleId ?: effectiveGlobal.mediaLongStyleId
    )
}

/**
 * Returns true when a tile is allowed to render a custom 1:1 XML vector shape.
 * Non-1:1 spans and rows with a custom height configured always switch to rounded shapes
 * so tiles scale cleanly without distorting 1:1 XML paths.
 */
fun isTileXmlShapeAllowed(
    colSpan: Int,
    rowSpan: Int,
    hasCustomRowHeight: Boolean
): Boolean {
    if (hasCustomRowHeight) return false
    return isTileShapeCustomAllowed(colSpan, rowSpan)
}

/**
 * Resolves the effective custom XML shape ID for a tile:
 * - When Advanced Edit Mode is OFF: always uses [globalShapeId].
 * - When ON and aspect ratio is non-1:1 or the tile's row uses a custom height: returns null
 *   (callers render a rounded shape instead of an XML vector shape).
 * - When ON and aspect ratio is 1:1 on an auto-height row: returns [perTileShapeId] if configured, else [globalShapeId].
 */
fun resolveEffectiveCustomShapeId(
    advancedModeEnabled: Boolean,
    colSpan: Int,
    rowSpan: Int,
    perTileShapeId: String?,
    globalShapeId: String,
    hasCustomRowHeight: Boolean = false
): String? {
    if (!advancedModeEnabled) return globalShapeId
    if (!isTileXmlShapeAllowed(colSpan, rowSpan, hasCustomRowHeight)) return null
    return perTileShapeId?.takeIf { it.isNotBlank() } ?: globalShapeId
}

/**
 * Determines whether a tile should render using a RoundedCornerShape instead of a custom XML path:
 * - Global [globalReplaceXmlWithRounded] replaces custom XML shapes across tiles when ON.
 * - In Advanced Edit Mode, non-1:1 spans and tiles on custom-height rows always use a rounded shape.
 * - For 1:1 tiles on auto-height rows, a per-tile [perTileReplaceXmlWithRounded] override can also force rounded shape.
 */
fun resolveTileUsesRoundedShape(
    allowCustomShapeByAspect: Boolean,
    globalReplaceXmlWithRounded: Boolean,
    perTileReplaceXmlWithRounded: Boolean?,
    hasCustomRowHeight: Boolean = false
): Boolean {
    if (!allowCustomShapeByAspect || hasCustomRowHeight) return true
    return perTileReplaceXmlWithRounded ?: globalReplaceXmlWithRounded
}

/**
 * Resolves the corner radius in dp for an individual tile based on its active/inactive state,
 * falling back from the tile's individual corner setting to the global corner setting.
 */
fun resolveEffectiveTileCornerDp(
    isActive: Boolean,
    perTileCornerStyle: com.example.model.TileCornerStyle?,
    globalActiveCornerDp: Float,
    globalInactiveCornerDp: Float
): Float {
    val raw = if (isActive) {
        perTileCornerStyle?.activeCornerDp ?: globalActiveCornerDp
    } else {
        perTileCornerStyle?.inactiveCornerDp ?: globalInactiveCornerDp
    }
    return raw.coerceIn(0f, com.example.data.PanelPreferences.MAX_TILE_CORNER_DP)
}

const val BRIGHTNESS_COMPLICATION_TILE_ID = "comp_brightness"
const val BRIGHTNESS_COMPLICATION_ALT_TILE_ID = "complication_brightness"
const val VOLUME_COMPLICATION_TILE_ID = "comp_volume"
const val VOLUME_COMPLICATION_ALT_TILE_ID = "complication_volume"

/**
 * Returns true when a tile span is a 1-row horizontal strip (2x1, 3x1, 4x1, ...) or a
 * 1-column vertical strip (1x2, 1x3, 1x4, ...) suitable for a complication slider.
 */
fun isSliderComplicationSpan(
    colSpan: Int,
    rowSpan: Int
): Boolean = (colSpan >= 2 && rowSpan == 1) || (colSpan == 1 && rowSpan >= 2)

/**
 * Returns true when the Brightness complication tile is resized to a 1-row horizontal strip
 * (2x1, 3x1, 4x1, ...) or a 1-column vertical strip (1x2, 1x3, 1x4, ...), enabling its interactive
 * brightness slider transformation.
 */
fun isBrightnessSliderTile(
    tileId: String?,
    colSpan: Int,
    rowSpan: Int
): Boolean {
    if (tileId != BRIGHTNESS_COMPLICATION_TILE_ID && tileId != BRIGHTNESS_COMPLICATION_ALT_TILE_ID) {
        return false
    }
    return isSliderComplicationSpan(colSpan, rowSpan)
}

/**
 * Returns true when the Volume complication tile is resized to a 1-row horizontal strip
 * (2x1, 3x1, 4x1, ...) or a 1-column vertical strip (1x2, 1x3, 1x4, ...), enabling its interactive
 * volume slider transformation.
 */
fun isVolumeSliderTile(
    tileId: String?,
    colSpan: Int,
    rowSpan: Int
): Boolean {
    if (tileId != VOLUME_COMPLICATION_TILE_ID && tileId != VOLUME_COMPLICATION_ALT_TILE_ID) {
        return false
    }
    return isSliderComplicationSpan(colSpan, rowSpan)
}

/**
 * Returns true when the Brightness complication tile is resized to 2x2, enabling its
 * dedicated split widget layout (vertical brightness slider on the left, + top-right, - bottom-right).
 */
fun isBrightness2x2Tile(
    tileId: String?,
    colSpan: Int,
    rowSpan: Int
): Boolean {
    if (tileId != BRIGHTNESS_COMPLICATION_TILE_ID && tileId != BRIGHTNESS_COMPLICATION_ALT_TILE_ID) {
        return false
    }
    return colSpan == 2 && rowSpan == 2
}

/**
 * Returns true when the Volume complication tile is resized to 2x2, enabling its
 * dedicated 2x2 widget layouts (Variant 1: vertical volume slider on left + / - on right;
 * Variant 2: Sound ON on top, Vibrate bottom-left, Silent bottom-right).
 */
fun isVolume2x2Tile(
    tileId: String?,
    colSpan: Int,
    rowSpan: Int
): Boolean {
    if (tileId != VOLUME_COMPLICATION_TILE_ID && tileId != VOLUME_COMPLICATION_ALT_TILE_ID) {
        return false
    }
    return colSpan == 2 && rowSpan == 2
}

/**
 * Returns true when the tile is either a Brightness or Volume complication slider at its current span
 * (including the 2x2 Brightness and 2x2 Volume layouts).
 */
fun isComplicationSliderTile(
    tileId: String?,
    colSpan: Int,
    rowSpan: Int
): Boolean = isBrightnessSliderTile(tileId, colSpan, rowSpan) ||
    isBrightness2x2Tile(tileId, colSpan, rowSpan) ||
    isVolumeSliderTile(tileId, colSpan, rowSpan) ||
    isVolume2x2Tile(tileId, colSpan, rowSpan)

/**
 * Returns true when a complication slider tile span is vertically oriented (1x2, 1x3, 1x4, ...).
 */
fun isVerticalComplicationSliderTile(
    colSpan: Int,
    rowSpan: Int
): Boolean = colSpan == 1 && rowSpan >= 2

/**
 * Alias for vertical orientation check on brightness complication slider tiles.
 */
fun isVerticalBrightnessSliderTile(
    colSpan: Int,
    rowSpan: Int
): Boolean = isVerticalComplicationSliderTile(colSpan, rowSpan)

const val MEDIA_COMPLICATION_TILE_ID = "comp_media_progress"
const val MEDIA_COMPLICATION_ALT_TILE_ID = "complication_media_progress"
const val MEDIA_COMPLICATION_SHORT_TILE_ID = "comp_media"

fun isMediaComplicationId(tileId: String?): Boolean {
    return tileId == MEDIA_COMPLICATION_TILE_ID ||
        tileId == MEDIA_COMPLICATION_ALT_TILE_ID ||
        tileId == MEDIA_COMPLICATION_SHORT_TILE_ID
}

/**
 * Returns true when a tile span represents a horizontal/long layout (at least 2 columns wide and
 * wider than tall, e.g. 2x1, 3x1, 4x1, 3x2, 4x2, 4x3).
 */
fun isMediaLongComplicationSpan(
    colSpan: Int,
    rowSpan: Int
): Boolean = colSpan.coerceAtLeast(1) >= 2 && colSpan.coerceAtLeast(1) > rowSpan.coerceAtLeast(1)

/**
 * Returns true when a Media complication occupies a long/wide footprint (2x1, 3x1, 4x1, 3x2, 4x2, etc.)
 * that supports Media Player long complication styles.
 */
fun isMediaLongComplicationTile(
    tileId: String?,
    colSpan: Int,
    rowSpan: Int
): Boolean = isMediaComplicationId(tileId) && isMediaLongComplicationSpan(colSpan, rowSpan)

fun resolveMediaLongComplicationStyle(
    perTileLargeStyle: com.example.model.LargeTileCustomStyle?,
    globalLargeStyle: com.example.model.LargeTileCustomStyle? = null
): com.example.model.MediaLongComplicationStyle {
    val rawId = perTileLargeStyle?.mediaLongStyleId?.takeIf { it.isNotBlank() }
        ?: globalLargeStyle?.mediaLongStyleId?.takeIf { it.isNotBlank() }
    return com.example.model.MediaLongComplicationStyle.fromId(rawId)
}

/**
 * Returns true when the Media complication tile is resized to 4x1 (horizontal media strip).
 */
fun isMedia4x1Tile(
    tileId: String?,
    colSpan: Int,
    rowSpan: Int
): Boolean = isMediaComplicationId(tileId) && colSpan == 4 && rowSpan == 1

/**
 * Returns true when the Media complication tile is resized to 4x2 (full usual media player design).
 */
fun isMedia4x2Tile(
    tileId: String?,
    colSpan: Int,
    rowSpan: Int
): Boolean = isMediaComplicationId(tileId) && colSpan == 4 && rowSpan == 2

/**
 * Returns true when the Media complication tile is resized to 2x2 (artwork + title/artist + prev/play/next).
 */
fun isMedia2x2Tile(
    tileId: String?,
    colSpan: Int,
    rowSpan: Int
): Boolean = isMediaComplicationId(tileId) && colSpan == 2 && rowSpan == 2

/**
 * Returns true when the Media complication tile uses any of its dedicated resized widget layouts (4x1, 4x2, 2x2).
 */
fun isMediaWidgetTile(
    tileId: String?,
    colSpan: Int,
    rowSpan: Int
): Boolean = isMedia4x1Tile(tileId, colSpan, rowSpan) ||
    isMedia4x2Tile(tileId, colSpan, rowSpan) ||
    isMedia2x2Tile(tileId, colSpan, rowSpan)

const val BATTERY_COMPLICATION_TILE_ID = "comp_battery"
const val BATTERY_COMPLICATION_ALT_TILE_ID = "complication_battery"

fun isBatteryComplicationId(tileId: String?): Boolean {
    return tileId == BATTERY_COMPLICATION_TILE_ID ||
        tileId == BATTERY_COMPLICATION_ALT_TILE_ID
}

/**
 * Returns true when the Battery complication tile is resized to 2x1 (horizontal Android 16 battery).
 */
fun isBattery2x1Tile(
    tileId: String?,
    colSpan: Int,
    rowSpan: Int
): Boolean = isBatteryComplicationId(tileId) && colSpan >= 2 && rowSpan == 1

/**
 * Returns true when the Battery complication tile is vertically oriented (e.g. 1x2, 1x3, 1x4, 2x3).
 */
fun isBattery1x2Tile(
    tileId: String?,
    colSpan: Int,
    rowSpan: Int
): Boolean = isBatteryComplicationId(tileId) && rowSpan.coerceAtLeast(1) > colSpan.coerceAtLeast(1)

/**
 * Returns true when the Battery complication tile uses its dedicated custom-size battery widget
 * layout (any footprint larger than 1x1, such as 2x1, 1x2, 2x2, 3x1, 4x2, etc.).
 */
fun isBatteryWidgetTile(
    tileId: String?,
    colSpan: Int,
    rowSpan: Int
): Boolean = isBatteryComplicationId(tileId) &&
    (colSpan.coerceAtLeast(1) > 1 || rowSpan.coerceAtLeast(1) > 1)

enum class RichComplicationWidgetKind {
    BT_BATTERY,
    CPU,
    RAM,
    NET_SPEED,
    TIMER,
    TARGET_EVENT,
    DOWNLOAD,
    STOPWATCH,
    SIGNAL,
    NOTES,
    CHECKLIST,
    APP_LAUNCHER,
    HABIT_COUNTER,
    GOAL_PROGRESS,
    PHOTO,
    TEXT_NAME,
    CLIPBOARD_SNIPPET,
    RANDOMIZER,
    NOTIFICATION_RADAR,
    TILT_FLUID
}

fun resolveRichComplicationWidgetKind(
    tileId: String?,
    colSpan: Int,
    rowSpan: Int
): RichComplicationWidgetKind? {
    val baseId = tileId?.let { com.example.model.complicationBaseId(it) }
    when (baseId) {
        "comp_photo" -> return RichComplicationWidgetKind.PHOTO
        "comp_text_name" -> return RichComplicationWidgetKind.TEXT_NAME
        "comp_clipboard_snippet" -> return RichComplicationWidgetKind.CLIPBOARD_SNIPPET
        "comp_randomizer" -> return RichComplicationWidgetKind.RANDOMIZER
        "comp_notification_radar" -> return RichComplicationWidgetKind.NOTIFICATION_RADAR
        "comp_tilt_fluid" -> return RichComplicationWidgetKind.TILT_FLUID
    }
    if (colSpan.coerceAtLeast(1) <= 1 && rowSpan.coerceAtLeast(1) <= 1) return null
    return when (baseId) {
        "comp_bt_battery" -> RichComplicationWidgetKind.BT_BATTERY
        "comp_cpu" -> RichComplicationWidgetKind.CPU
        "comp_ram" -> RichComplicationWidgetKind.RAM
        "comp_net_speed" -> RichComplicationWidgetKind.NET_SPEED
        "comp_timer" -> RichComplicationWidgetKind.TIMER
        "comp_countdown" -> RichComplicationWidgetKind.TARGET_EVENT
        "comp_download" -> RichComplicationWidgetKind.DOWNLOAD
        "comp_stopwatch" -> RichComplicationWidgetKind.STOPWATCH
        "comp_signal" -> RichComplicationWidgetKind.SIGNAL
        "comp_notes" -> RichComplicationWidgetKind.NOTES
        "comp_checklist" -> RichComplicationWidgetKind.CHECKLIST
        "comp_app_launcher" -> RichComplicationWidgetKind.APP_LAUNCHER
        "comp_habit_counter" -> RichComplicationWidgetKind.HABIT_COUNTER
        "comp_goal_progress" -> RichComplicationWidgetKind.GOAL_PROGRESS
        else -> null
    }
}

fun isRichComplicationWidgetTile(
    tileId: String?,
    colSpan: Int,
    rowSpan: Int
): Boolean = resolveRichComplicationWidgetKind(tileId, colSpan, rowSpan) != null

const val APP_WIDGET_TILE_PREFIX = "app_widget_"

fun isAppWidgetTileId(tileId: String?): Boolean =
    tileId?.startsWith(APP_WIDGET_TILE_PREFIX) == true &&
        tileId.removePrefix(APP_WIDGET_TILE_PREFIX).toIntOrNull() != null

fun extractAppWidgetId(tileId: String?): Int? =
    tileId?.takeIf { it.startsWith(APP_WIDGET_TILE_PREFIX) }
        ?.removePrefix(APP_WIDGET_TILE_PREFIX)
        ?.toIntOrNull()

const val VISUALIZER_COMPLICATION_TILE_ID = "comp_visualizer"
const val VISUALIZER_COMPLICATION_ALT_TILE_ID = "complication_visualizer"

fun isVisualizerComplicationId(tileId: String?): Boolean =
    tileId == VISUALIZER_COMPLICATION_TILE_ID || tileId == VISUALIZER_COMPLICATION_ALT_TILE_ID

fun isComplicationTileId(tileId: String?): Boolean {
    if (tileId.isNullOrBlank()) return false
    return tileId.startsWith("comp_") ||
        tileId.startsWith("complication_") ||
        tileId == "battery"
}

fun isComplicationAnyTile(tile: QsTileModel): Boolean =
    tile.isComplicationTile || tile.complicationSpec != null || isComplicationTileId(tile.id)

fun isComplication2x1Span(colSpan: Int, rowSpan: Int): Boolean =
    colSpan == 2 && rowSpan == 1

fun isQqsRow2x1ComplicationStyleEligible(
    tile: QsTileModel,
    colSpan: Int,
    rowSpan: Int
): Boolean =
    isComplication2x1Span(colSpan, rowSpan) &&
        !isAppWidgetTileId(tile.id) &&
        !isVisualizerComplicationId(tile.id) &&
        !com.example.model.isTileGrid4SlotComplicationId(tile.id) &&
        !com.example.model.isComplicationGridComplicationId(tile.id) &&
        !com.example.model.isPhotoComplicationId(tile.id) &&
        !com.example.model.isTextNameComplicationId(tile.id) &&
        !com.example.model.isClipboardSnippetComplicationId(tile.id) &&
        !com.example.model.isExpandableRowComplicationId(tile.id) &&
        !com.example.model.isRandomizerComplicationId(tile.id) &&
        !com.example.model.isNotificationRadarComplicationId(tile.id) &&
        !com.example.model.isTiltFluidComplicationId(tile.id) &&
        isComplicationAnyTile(tile)

data class ResolvedQqsRow2x1ComplicationConfig(
    val enabled: Boolean = false,
    val useHorizontalLine: Boolean = false,
    val usePerimeterProgress: Boolean = false
)

/**
 * Resolves the active size-specific [com.example.model.ComplicationLayoutStyle] for any complication tile
 * at `(colSpan, rowSpan)`, falling back from per-tile override -> global override -> DEFAULT.
 * Guarantees that only styles belonging to the tile's current [com.example.model.ComplicationSizeBucket]
 * are returned.
 */
fun isActionRailComplicationSupported(
    tile: QsTileModel,
    colSpan: Int,
    rowSpan: Int
): Boolean {
    if (colSpan.coerceAtLeast(1) <= 1 && rowSpan.coerceAtLeast(1) <= 1) return false
    if (isAppWidgetTileId(tile.id) ||
        isVisualizerComplicationId(tile.id) ||
        isMediaComplicationId(tile.id) ||
        com.example.model.isTileGrid4SlotComplicationId(tile.id) ||
        com.example.model.isComplicationGridComplicationId(tile.id) ||
        com.example.model.isPhotoComplicationId(tile.id) ||
        com.example.model.isTextNameComplicationId(tile.id) ||
        com.example.model.isClipboardSnippetComplicationId(tile.id) ||
        com.example.model.isExpandableRowComplicationId(tile.id) ||
        com.example.model.isAppLauncherComplicationId(tile.id) ||
        com.example.model.isTiltFluidComplicationId(tile.id) ||
        !isComplicationAnyTile(tile)
    ) {
        return false
    }
    return true
}

fun isGlobalActionRailEnabled(style: com.example.model.LargeTileCustomStyle?): Boolean {
    if (style == null) return false
    return com.example.model.ComplicationLayoutStyle.ACTION_RAIL_BUCKETS.all { bucket ->
        val resolved = resolveComplicationStyleForBucket(bucket, style, null)
        com.example.model.ComplicationLayoutStyle.actionRailStyleForBucket(bucket) == resolved
    }
}

fun withGlobalActionRailEnabled(
    current: com.example.model.LargeTileCustomStyle,
    enabled: Boolean
): com.example.model.LargeTileCustomStyle {
    val nextMap = current.complicationSizeStyles.toMutableMap()
    if (enabled) {
        for (bucket in com.example.model.ComplicationLayoutStyle.ACTION_RAIL_BUCKETS) {
            val railStyle = com.example.model.ComplicationLayoutStyle.actionRailStyleForBucket(bucket)
            if (railStyle != null) {
                nextMap[bucket.id] = railStyle.id
            }
        }
        return current.copy(
            complicationSizeStyles = nextMap,
            useQqsRow2x1Style = null
        )
    } else {
        for (bucket in com.example.model.ComplicationLayoutStyle.ACTION_RAIL_BUCKETS) {
            val existing = com.example.model.ComplicationLayoutStyle.fromId(nextMap[bucket.id])
            if (existing?.name?.startsWith("ACTION_RAIL_") == true) {
                nextMap.remove(bucket.id)
            }
        }
        return current.copy(complicationSizeStyles = nextMap)
    }
}

fun resolveEffectiveComplicationLayoutStyle(
    tile: QsTileModel,
    colSpan: Int,
    rowSpan: Int,
    perTileLargeStyle: com.example.model.LargeTileCustomStyle?,
    globalLargeStyle: com.example.model.LargeTileCustomStyle? = null
): com.example.model.ComplicationLayoutStyle {
    if (isAppWidgetTileId(tile.id) ||
        isVisualizerComplicationId(tile.id) ||
        isMediaLongComplicationTile(tile.id, colSpan, rowSpan) ||
        com.example.model.isTileGrid4SlotComplicationId(tile.id) ||
        com.example.model.isComplicationGridComplicationId(tile.id) ||
        com.example.model.isPhotoComplicationId(tile.id) ||
        com.example.model.isTextNameComplicationId(tile.id) ||
        com.example.model.isClipboardSnippetComplicationId(tile.id) ||
        com.example.model.isExpandableRowComplicationId(tile.id) ||
        com.example.model.isTiltFluidComplicationId(tile.id) ||
        !isComplicationAnyTile(tile)
    ) {
        return com.example.model.ComplicationLayoutStyle.DEFAULT
    }
    val bucket = com.example.model.ComplicationSizeBucket.fromSpan(colSpan, rowSpan)
    val resolved = resolveComplicationStyleForBucket(
        bucket = bucket,
        perTileLargeStyle = perTileLargeStyle,
        globalLargeStyle = globalLargeStyle
    )
    if (resolved.name.startsWith("ACTION_RAIL_") &&
        !isActionRailComplicationSupported(tile, colSpan, rowSpan)
    ) {
        return com.example.model.ComplicationLayoutStyle.DEFAULT
    }
    return resolved
}

fun resolveComplicationStyleForBucket(
    bucket: com.example.model.ComplicationSizeBucket,
    perTileLargeStyle: com.example.model.LargeTileCustomStyle?,
    globalLargeStyle: com.example.model.LargeTileCustomStyle? = null
): com.example.model.ComplicationLayoutStyle {
    fun lookupIn(style: com.example.model.LargeTileCustomStyle?): com.example.model.ComplicationLayoutStyle? {
        if (style == null) return null
        val explicitId = style.complicationSizeStyles[bucket.id]
        if (explicitId != null) {
            val parsed = com.example.model.ComplicationLayoutStyle.fromId(explicitId)
            if (parsed != null && (parsed.bucket == null || parsed.bucket == bucket)) {
                return parsed
            }
        }
        if (bucket == com.example.model.ComplicationSizeBucket.WIDE_2X1 && style.useQqsRow2x1Style != null) {
            return if (style.useQqsRow2x1Style) {
                com.example.model.ComplicationLayoutStyle.QQS_ROW_2X1
            } else {
                com.example.model.ComplicationLayoutStyle.DEFAULT
            }
        }
        return null
    }
    return lookupIn(perTileLargeStyle)
        ?: lookupIn(globalLargeStyle)
        ?: com.example.model.ComplicationLayoutStyle.DEFAULT
}

/**
 * Produces an updated [com.example.model.LargeTileCustomStyle] with [selectedStyle] applied for [bucket],
 * keeping [com.example.model.LargeTileCustomStyle.useQqsRow2x1Style] synchronized for `2x1` tiles and
 * omitting redundant overrides that already match [globalStyle].
 */
fun updateComplicationStyleForBucket(
    current: com.example.model.LargeTileCustomStyle,
    bucket: com.example.model.ComplicationSizeBucket,
    selectedStyle: com.example.model.ComplicationLayoutStyle,
    globalStyle: com.example.model.LargeTileCustomStyle? = null
): com.example.model.LargeTileCustomStyle {
    val globalForBucket = resolveComplicationStyleForBucket(bucket, globalStyle, null)
    val nextMap = current.complicationSizeStyles.toMutableMap()
    if (globalStyle != null && selectedStyle == globalForBucket) {
        nextMap.remove(bucket.id)
    } else if (globalStyle == null && selectedStyle == com.example.model.ComplicationLayoutStyle.DEFAULT) {
        nextMap.remove(bucket.id)
    } else {
        nextMap[bucket.id] = selectedStyle.id
    }
    val nextQqsFlag = if (bucket == com.example.model.ComplicationSizeBucket.WIDE_2X1) {
        val isQqsRow = selectedStyle == com.example.model.ComplicationLayoutStyle.QQS_ROW_2X1
        if (globalStyle != null) {
            val globalIsQqsRow = globalForBucket == com.example.model.ComplicationLayoutStyle.QQS_ROW_2X1
            if (isQqsRow == globalIsQqsRow) null else isQqsRow
        } else {
            if (isQqsRow) true else null
        }
    } else {
        current.useQqsRow2x1Style
    }
    return current.copy(
        complicationSizeStyles = nextMap,
        useQqsRow2x1Style = nextQqsFlag
    )
}

fun resolveQqsRow2x1ComplicationConfig(
    tile: QsTileModel,
    colSpan: Int,
    rowSpan: Int,
    perTileLargeStyle: com.example.model.LargeTileCustomStyle?,
    globalLargeStyle: com.example.model.LargeTileCustomStyle? = null
): ResolvedQqsRow2x1ComplicationConfig {
    if (!isQqsRow2x1ComplicationStyleEligible(tile, colSpan, rowSpan)) {
        return ResolvedQqsRow2x1ComplicationConfig()
    }
    val effectiveStyle = resolveEffectiveComplicationLayoutStyle(
        tile = tile,
        colSpan = colSpan,
        rowSpan = rowSpan,
        perTileLargeStyle = perTileLargeStyle,
        globalLargeStyle = globalLargeStyle
    )
    val enabled = effectiveStyle == com.example.model.ComplicationLayoutStyle.QQS_ROW_2X1
    val horizontalLine = perTileLargeStyle?.qqsRow2x1HorizontalLine
        ?: globalLargeStyle?.qqsRow2x1HorizontalLine
        ?: false
    val perimeterProgress = perTileLargeStyle?.qqsRow2x1PerimeterProgress
        ?: globalLargeStyle?.qqsRow2x1PerimeterProgress
        ?: false
    return ResolvedQqsRow2x1ComplicationConfig(
        enabled = enabled,
        useHorizontalLine = horizontalLine,
        usePerimeterProgress = perimeterProgress
    )
}

fun resolveVisualizerConfig(
    perTileLargeStyle: com.example.model.LargeTileCustomStyle?,
    globalLargeStyle: com.example.model.LargeTileCustomStyle? = null
): com.example.model.ResolvedVisualizerConfig {
    val styleId = perTileLargeStyle?.visualizerStyleId ?: globalLargeStyle?.visualizerStyleId
    val densityVal = perTileLargeStyle?.visualizerDensity ?: globalLargeStyle?.visualizerDensity
    val energyVal = perTileLargeStyle?.visualizerEnergy ?: globalLargeStyle?.visualizerEnergy
    val rounded = perTileLargeStyle?.visualizerRoundedCaps ?: globalLargeStyle?.visualizerRoundedCaps ?: true
    val showTrack = perTileLargeStyle?.visualizerShowTrackInfo ?: globalLargeStyle?.visualizerShowTrackInfo ?: false
    return com.example.model.ResolvedVisualizerConfig(
        style = com.example.model.VisualizerComplicationStyle.fromId(styleId),
        density = com.example.model.VisualizerDensityLevel.fromValue(densityVal),
        energy = com.example.model.VisualizerEnergyLevel.fromValue(energyVal),
        roundedCaps = rounded,
        showTrackInfo = showTrack
    )
}

fun resolveComplicationElementsConfig(
    perTileLargeStyle: com.example.model.LargeTileCustomStyle?,
    globalLargeStyle: com.example.model.LargeTileCustomStyle? = null
): com.example.model.ResolvedComplicationElementsConfig {
    val showIcon = perTileLargeStyle?.compShowIcon ?: globalLargeStyle?.compShowIcon ?: true
    val showTitle = perTileLargeStyle?.compShowTitle ?: globalLargeStyle?.compShowTitle ?: true
    val showValue = perTileLargeStyle?.compShowValue ?: globalLargeStyle?.compShowValue ?: true
    val showIndicator = perTileLargeStyle?.compShowIndicator ?: globalLargeStyle?.compShowIndicator ?: true
    val showSecondary = perTileLargeStyle?.compShowSecondaryMeta ?: globalLargeStyle?.compShowSecondaryMeta ?: true
    val thickness = com.example.model.ComplicationIndicatorThickness.fromValue(
        perTileLargeStyle?.compIndicatorThickness ?: globalLargeStyle?.compIndicatorThickness
    )
    val flip = perTileLargeStyle?.compFlipArrangement ?: globalLargeStyle?.compFlipArrangement ?: false
    val accentFill = com.example.model.ComplicationAccentFillStyle.fromValue(
        perTileLargeStyle?.compAccentFillStyle ?: globalLargeStyle?.compAccentFillStyle
    )
    val scale = (perTileLargeStyle?.compInnerScale ?: globalLargeStyle?.compInnerScale ?: 1.0f).coerceIn(
        com.example.model.ResolvedComplicationElementsConfig.MIN_INNER_SCALE,
        com.example.model.ResolvedComplicationElementsConfig.MAX_INNER_SCALE
    )
    return com.example.model.ResolvedComplicationElementsConfig(
        showIcon = showIcon,
        showTitle = showTitle,
        showValue = showValue,
        showIndicator = showIndicator,
        showSecondaryMeta = showSecondary,
        indicatorThickness = thickness,
        flipArrangement = flip,
        accentFillStyle = accentFill,
        innerScale = scale
    )
}

fun resolveEffectiveTileWidthScale(
    tile: QsTileModel,
    perTileLargeStyle: com.example.model.LargeTileCustomStyle?,
    globalWidgetWidthScale: Float,
    globalComplicationWidthScale: Float
): Float {
    val isWidget = isAppWidgetTileId(tile.id)
    val isComplication = !isWidget && isComplicationAnyTile(tile)
    if (!isWidget && !isComplication) return 1.0f
    val raw = perTileLargeStyle?.widthScale
        ?: if (isWidget) globalWidgetWidthScale else globalComplicationWidthScale
    val maxScale = if (isComplication) {
        com.example.data.PanelPreferences.MAX_COMPLICATION_WIDTH_SCALE
    } else {
        com.example.data.PanelPreferences.MAX_TILE_WIDTH_SCALE
    }
    return raw.coerceIn(
        com.example.data.PanelPreferences.MIN_TILE_WIDTH_SCALE,
        maxScale
    )
}

fun applyWidthScaleToShapeWidth(
    baseShapeWidth: Dp,
    widthScale: Float
): Dp {
    val clamped = widthScale.coerceIn(
        com.example.data.PanelPreferences.MIN_TILE_WIDTH_SCALE,
        com.example.data.PanelPreferences.MAX_COMPLICATION_WIDTH_SCALE
    )
    return if (kotlin.math.abs(clamped - 1.0f) < 0.005f) {
        baseShapeWidth
    } else {
        (baseShapeWidth * clamped).coerceAtLeast(32.dp)
    }
}

/**
 * Restores active and inactive tile lists to the default system order and visibility
 * defined in [com.example.system.TileRegistry.defaultSystemTiles] without dropping any
 * installed third-party or widget tiles.
 */
fun restoreDefaultTileOrderAndVisibility(
    activeTiles: List<QsTileModel>,
    inactiveTiles: List<QsTileModel>
): Pair<List<QsTileModel>, List<QsTileModel>> {
    val defaultsById = com.example.system.TileRegistry.defaultSystemTiles.associateBy { it.tileId }
    val allUnique = (activeTiles + inactiveTiles).distinctBy { it.id }
    val defaultActive = allUnique
        .filter { defaultsById[it.id]?.isVisible == true }
        .sortedBy { defaultsById[it.id]?.orderIndex ?: Int.MAX_VALUE }
        .map { it.copy(isVisible = true) }
    val defaultActiveIds = defaultActive.mapTo(HashSet()) { it.id }
    val defaultInactive = allUnique
        .filter { it.id !in defaultActiveIds }
        .sortedWith(
            compareBy<QsTileModel>(
                { defaultsById[it.id]?.orderIndex ?: Int.MAX_VALUE },
                { it.label.lowercase() }
            )
        )
        .map { it.copy(isVisible = false) }
    return defaultActive to defaultInactive
}

/**
 * Computes the default visual back-to-front tile ID order for a page matching the editor's
 * baseline z-index tiers (normal tiles -> out-of-bounds widgets -> overlapping tiles),
 * preserving list order within each tier.
 */
fun buildDefaultBackToFrontOrder(
    pagePlacedTiles: List<PlacedQsTile>,
    overlappingTileIds: Set<String>,
    outOfBoundsWidgetIds: Set<String>
): List<String> {
    if (pagePlacedTiles.isEmpty()) return emptyList()
    return pagePlacedTiles
        .withIndex()
        .sortedWith(
            compareBy<IndexedValue<PlacedQsTile>>(
                { indexed ->
                    val id = indexed.value.tile.id
                    when {
                        id in overlappingTileIds -> 2
                        id in outOfBoundsWidgetIds -> 1
                        else -> 0
                    }
                },
                { it.index }
            )
        )
        .map { it.value.tile.id }
}

/**
 * Normalizes an explicit back-to-front layer order against the current page's [defaultBackToFrontIds]:
 * drops tiles no longer on the page and appends newly added tiles at the front.
 */
fun resolveEffectiveBackToFrontOrder(
    explicitLayerOrder: List<String>,
    defaultBackToFrontIds: List<String>
): List<String> {
    if (defaultBackToFrontIds.isEmpty()) return emptyList()
    if (explicitLayerOrder.isEmpty()) return defaultBackToFrontIds
    val presentIds = defaultBackToFrontIds.toSet()
    val kept = explicitLayerOrder.filter { it in presentIds }.distinct()
    val keptSet = kept.toSet()
    val appended = defaultBackToFrontIds.filter { it !in keptSet }
    return kept + appended
}

/**
 * Moves [targetTileId] to index 0 (the very back) of the page's back-to-front layer order so any
 * tiles underneath it immediately become visually in front and reachable for touch/drag/tap.
 */
fun sendTileToBackInLayerOrder(
    explicitLayerOrder: List<String>,
    defaultBackToFrontIds: List<String>,
    targetTileId: String
): List<String> {
    val normalized = resolveEffectiveBackToFrontOrder(explicitLayerOrder, defaultBackToFrontIds)
    if (targetTileId !in normalized) return normalized
    return buildList(normalized.size) {
        add(targetTileId)
        for (id in normalized) {
            if (id != targetTileId) add(id)
        }
    }
}

/**
 * Resolves the Compose `Modifier.zIndex` for a tile in the QS/QQS grid editor.
 * Always keeps an actively resizing tile on top (50f), and keeps all non-resizing tiles
 * strictly below editor chrome layers (40f resize outline, 45f drop preview, 60f row handles).
 */
fun resolveTileLayerZIndex(
    tileId: String,
    effectiveBackToFrontIds: List<String>,
    isResizing: Boolean,
    isOverlapping: Boolean,
    isOutOfBoundsAppWidget: Boolean,
    hasCustomLayerOrder: Boolean
): Float {
    if (isResizing) return 50f
    val rank = effectiveBackToFrontIds.indexOf(tileId).coerceAtLeast(0)
    return if (hasCustomLayerOrder) {
        (1f + rank * 0.05f).coerceAtMost(35f)
    } else {
        val base = when {
            isOverlapping -> 12f
            isOutOfBoundsAppWidget -> 6f
            else -> 1f
        }
        (base + rank * 0.01f).coerceAtMost(35f)
    }
}






