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
 * Resolves the effective single-row cell height in dp for Advanced Edit Mode and live QS grids.
 * When [advancedModeEnabled] is true and [customTileHeightDp] > 0, uses the user-configured height;
 * otherwise falls back to the automatic height based on label visibility.
 */
fun resolveEffectiveAdvancedRowHeightDp(
    advancedModeEnabled: Boolean,
    customTileHeightDp: Float,
    disableLabels: Boolean,
    labelsInside: Boolean,
    defaultWithLabelsDp: Dp = 96.dp
): Dp {
    if (advancedModeEnabled && customTileHeightDp > 0.5f) {
        return customTileHeightDp.coerceIn(56f, 148f).dp
    }
    return when {
        disableLabels -> 76.dp
        labelsInside -> 84.dp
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
    hasCustomTileHeight: Boolean = false
): Pair<Dp, Dp> {
    if (noOutsideLabel) {
        if (hasCustomTileHeight) {
            return tileWidth to tileHeight
        }
        val singleRowVisualH = minOf(singleCellWidth, singleCellHeight)
        val verticalInset = (singleCellHeight - singleRowVisualH).coerceAtLeast(0.dp)
        val availH = (tileHeight - verticalInset).coerceAtLeast(singleRowVisualH)
        val h = if (isSquareAspect) {
            minOf(tileWidth, availH)
        } else {
            availH
        }
        return tileWidth to h
    }
    if (hasCustomTileHeight) {
        val labelReserve = 30.dp
        val availH = (tileHeight - labelReserve).coerceAtLeast(36.dp)
        val availW = (tileWidth - 4.dp).coerceAtLeast(baseShapeSize.coerceAtMost(tileWidth))
        return if (isSquareAspect && availH <= availW) {
            availH to availH
        } else {
            availW to availH
        }
    }
    val insetX = (singleCellWidth - baseShapeSize).coerceAtLeast(4.dp)
    val insetY = maxOf(singleCellHeight - baseShapeSize, 34.dp).coerceAtMost((tileHeight - 44.dp).coerceAtLeast(4.dp))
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
        56.dp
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
    globalStyle: com.example.model.LargeTileCustomStyle? = null
): com.example.model.LargeTileCustomStyle? {
    val effectiveGlobal = globalStyle?.takeIf { !it.isDefault }
    if (!advancedModeEnabled) return effectiveGlobal
    val isLarge = colSpan.coerceAtLeast(1) > 1 || rowSpan.coerceAtLeast(1) > 1
    val perTile = if (isLarge) storedStyle?.takeIf { !it.isDefault } else null
    return perTile ?: effectiveGlobal
}

/**
 * Resolves the effective custom XML shape ID for a tile:
 * - When Advanced Edit Mode is OFF: always uses [globalShapeId].
 * - When ON and aspect ratio is non-1:1: returns null (callers render [AdvancedNonSquareTileShape]).
 * - When ON and aspect ratio is 1:1: returns [perTileShapeId] if configured, else [globalShapeId].
 */
fun resolveEffectiveCustomShapeId(
    advancedModeEnabled: Boolean,
    colSpan: Int,
    rowSpan: Int,
    perTileShapeId: String?,
    globalShapeId: String
): String? {
    if (!advancedModeEnabled) return globalShapeId
    if (!isTileShapeCustomAllowed(colSpan, rowSpan)) return null
    return perTileShapeId?.takeIf { it.isNotBlank() } ?: globalShapeId
}

/**
 * Determines whether a tile should render using a RoundedCornerShape instead of a custom XML path:
 * - Global [globalReplaceXmlWithRounded] replaces custom XML shapes across tiles when ON.
 * - In Advanced Edit Mode, non-1:1 spans always fall back to a rounded rectangle.
 * - For 1:1 tiles, a per-tile [perTileReplaceXmlWithRounded] override can also force rounded shape.
 */
fun resolveTileUsesRoundedShape(
    allowCustomShapeByAspect: Boolean,
    globalReplaceXmlWithRounded: Boolean,
    perTileReplaceXmlWithRounded: Boolean?
): Boolean {
    if (!allowCustomShapeByAspect) return true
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
    return raw.coerceIn(0f, 48f)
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
 * Returns true when the Battery complication tile is vertically oriented (1x2, 1x3, 1x4).
 */
fun isBattery1x2Tile(
    tileId: String?,
    colSpan: Int,
    rowSpan: Int
): Boolean = isBatteryComplicationId(tileId) && colSpan == 1 && rowSpan >= 2

/**
 * Returns true when the Battery complication tile uses its dedicated Android 16 battery widget layout (2x1 or 1x2).
 */
fun isBatteryWidgetTile(
    tileId: String?,
    colSpan: Int,
    rowSpan: Int
): Boolean = isBattery2x1Tile(tileId, colSpan, rowSpan) ||
    isBattery1x2Tile(tileId, colSpan, rowSpan)

enum class RichComplicationWidgetKind {
    BT_BATTERY,
    CPU,
    RAM,
    NET_SPEED,
    TIMER,
    TARGET_EVENT,
    DOWNLOAD,
    STOPWATCH,
    SIGNAL
}

fun resolveRichComplicationWidgetKind(
    tileId: String?,
    colSpan: Int,
    rowSpan: Int
): RichComplicationWidgetKind? {
    if (colSpan.coerceAtLeast(1) <= 1 && rowSpan.coerceAtLeast(1) <= 1) return null
    return when (tileId) {
        "comp_bt_battery" -> RichComplicationWidgetKind.BT_BATTERY
        "comp_cpu" -> RichComplicationWidgetKind.CPU
        "comp_ram" -> RichComplicationWidgetKind.RAM
        "comp_net_speed" -> RichComplicationWidgetKind.NET_SPEED
        "comp_timer" -> RichComplicationWidgetKind.TIMER
        "comp_countdown" -> RichComplicationWidgetKind.TARGET_EVENT
        "comp_download" -> RichComplicationWidgetKind.DOWNLOAD
        "comp_stopwatch" -> RichComplicationWidgetKind.STOPWATCH
        "comp_signal" -> RichComplicationWidgetKind.SIGNAL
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






