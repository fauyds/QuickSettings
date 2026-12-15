package com.example.model

import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.abs

/**
 * Independent global tile styling settings for Quick Quick Settings (QQS),
 * separated from Expanded QS global settings inside the Edit Studio "+" Global popup.
 */
data class QqsGlobalTileSettings(
    // --- Shape ---
    val enabledTileShapeId: String = "circle",
    val disabledTileShapeId: String = "circle",
    val replaceCustomXmlWithRoundedShape: Boolean = false,
    val activeCornerDp: Float = 22.0f,
    val inactiveCornerDp: Float = 22.0f,
    val tileSpacingDp: Float = 6.0f,
    val tileHeightDp: Float = 0.0f,
    val separateRowHeight: Boolean = false,
    val allowOverlapEditing: Boolean = false,

    // --- Style ---
    val globalTileStyle: LargeTileCustomStyle = LargeTileCustomStyle(),
    val tileOutlineEnabled: Boolean = false,
    val tileOutlineThicknessDp: Float = 2.0f,
    val showTileGradient: Boolean = false,
    val enableTileTopRim: Boolean = false,
    val appWidgetRemoveBackground: Boolean = false,
    val hideWidgetSubtitles: Boolean = true,
    val appWidgetContentPaddingDp: Float = 0.0f,
    val appWidgetWidthScale: Float = 1.0f,
    val complicationWidthScale: Float = 1.0f,

    // --- Inside ---
    val iconPosition: TileInsideIconPosition = TileInsideIconPosition.CENTER,
    val iconBgEnabled: Boolean = false,
    val iconBgUseRounded: Boolean = true,
    val iconBgCornerDp: Float = 12.0f,
    val iconBgShapeId: String = "circle",
    val iconBgStyle: TileIconBgStyle = TileIconBgStyle.SOFT_TINTED,
    val hideLabels: Boolean = false,
    val labelsInside: Boolean = false,
    val hideSubtitles: Boolean = false,
    val subtitlesInside: Boolean = false,
    val labelPosition: TileInsideLabelPosition = TileInsideLabelPosition.BOTTOM_CENTER,
    val iconSizeDp: Float = TileInsideStyle.DEFAULT_ICON_SIZE_DP,
    val iconSizeCustomized: Boolean = false,
    val labelSizeSp: Float = TileInsideStyle.DEFAULT_LABEL_SIZE_SP,
    val iconOffsetPaddingDp: Float = TileInsideStyle.DEFAULT_OFFSET_PADDING_DP,
    val labelOffsetPaddingDp: Float = TileInsideStyle.DEFAULT_OFFSET_PADDING_DP
) {
    val hasCustomShape: Boolean
        get() = enabledTileShapeId != "circle" ||
            disabledTileShapeId != "circle" ||
            replaceCustomXmlWithRoundedShape ||
            abs(activeCornerDp - 22.0f) > 0.05f ||
            abs(inactiveCornerDp - 22.0f) > 0.05f ||
            abs(tileSpacingDp - 6.0f) > 0.05f ||
            tileHeightDp > 0.5f ||
            separateRowHeight ||
            allowOverlapEditing

    val hasCustomStyle: Boolean
        get() = !globalTileStyle.isDefault ||
            tileOutlineEnabled ||
            abs(tileOutlineThicknessDp - 2.0f) > 0.05f ||
            showTileGradient ||
            enableTileTopRim ||
            appWidgetRemoveBackground ||
            !hideWidgetSubtitles ||
            abs(appWidgetContentPaddingDp) > 0.05f ||
            abs(appWidgetWidthScale - 1.0f) > 0.005f ||
            abs(complicationWidthScale - 1.0f) > 0.005f

    val hasCustomInside: Boolean
        get() = iconPosition != TileInsideIconPosition.CENTER ||
            iconBgEnabled ||
            !iconBgUseRounded ||
            abs(iconBgCornerDp - 12.0f) > 0.05f ||
            iconBgShapeId != "circle" ||
            iconBgStyle != TileIconBgStyle.SOFT_TINTED ||
            hideLabels ||
            labelsInside ||
            hideSubtitles ||
            subtitlesInside ||
            labelPosition != TileInsideLabelPosition.BOTTOM_CENTER ||
            iconSizeCustomized ||
            abs(iconSizeDp - TileInsideStyle.DEFAULT_ICON_SIZE_DP) > 0.05f ||
            abs(labelSizeSp - TileInsideStyle.DEFAULT_LABEL_SIZE_SP) > 0.05f ||
            abs(iconOffsetPaddingDp - TileInsideStyle.DEFAULT_OFFSET_PADDING_DP) > 0.05f ||
            abs(labelOffsetPaddingDp - TileInsideStyle.DEFAULT_OFFSET_PADDING_DP) > 0.05f

    val isDefault: Boolean
        get() = !hasCustomShape && !hasCustomStyle && !hasCustomInside

    fun resetShape(): QqsGlobalTileSettings = copy(
        enabledTileShapeId = "circle",
        disabledTileShapeId = "circle",
        replaceCustomXmlWithRoundedShape = false,
        activeCornerDp = 22.0f,
        inactiveCornerDp = 22.0f,
        tileSpacingDp = 6.0f,
        tileHeightDp = 0.0f,
        separateRowHeight = false,
        allowOverlapEditing = false
    )

    fun resetStyle(): QqsGlobalTileSettings = copy(
        globalTileStyle = LargeTileCustomStyle(),
        tileOutlineEnabled = false,
        tileOutlineThicknessDp = 2.0f,
        showTileGradient = false,
        enableTileTopRim = false,
        appWidgetRemoveBackground = false,
        hideWidgetSubtitles = true,
        appWidgetContentPaddingDp = 0.0f,
        appWidgetWidthScale = 1.0f,
        complicationWidthScale = 1.0f
    )

    fun resetInside(): QqsGlobalTileSettings = copy(
        iconPosition = TileInsideIconPosition.CENTER,
        iconBgEnabled = false,
        iconBgUseRounded = true,
        iconBgCornerDp = 12.0f,
        iconBgShapeId = "circle",
        iconBgStyle = TileIconBgStyle.SOFT_TINTED,
        hideLabels = false,
        labelsInside = false,
        hideSubtitles = false,
        subtitlesInside = false,
        labelPosition = TileInsideLabelPosition.BOTTOM_CENTER,
        iconSizeDp = TileInsideStyle.DEFAULT_ICON_SIZE_DP,
        iconSizeCustomized = false,
        labelSizeSp = TileInsideStyle.DEFAULT_LABEL_SIZE_SP,
        iconOffsetPaddingDp = TileInsideStyle.DEFAULT_OFFSET_PADDING_DP,
        labelOffsetPaddingDp = TileInsideStyle.DEFAULT_OFFSET_PADDING_DP
    )

    fun toJsonObject(): JSONObject {
        val obj = JSONObject()
        obj.put("enabledTileShapeId", enabledTileShapeId)
        obj.put("disabledTileShapeId", disabledTileShapeId)
        obj.put("replaceCustomXmlWithRoundedShape", replaceCustomXmlWithRoundedShape)
        obj.put("activeCornerDp", activeCornerDp.toDouble())
        obj.put("inactiveCornerDp", inactiveCornerDp.toDouble())
        obj.put("tileSpacingDp", tileSpacingDp.toDouble())
        obj.put("tileHeightDp", tileHeightDp.toDouble())
        obj.put("separateRowHeight", separateRowHeight)
        obj.put("allowOverlapEditing", allowOverlapEditing)

        obj.put("globalTileStyle", serializeLargeTileStyleObject(globalTileStyle))
        obj.put("tileOutlineEnabled", tileOutlineEnabled)
        obj.put("tileOutlineThicknessDp", tileOutlineThicknessDp.toDouble())
        obj.put("showTileGradient", showTileGradient)
        obj.put("enableTileTopRim", enableTileTopRim)
        obj.put("appWidgetRemoveBackground", appWidgetRemoveBackground)
        obj.put("hideWidgetSubtitles", hideWidgetSubtitles)
        obj.put("appWidgetContentPaddingDp", appWidgetContentPaddingDp.toDouble())
        obj.put("appWidgetWidthScale", appWidgetWidthScale.toDouble())
        obj.put("complicationWidthScale", complicationWidthScale.toDouble())

        obj.put("iconPosition", iconPosition.id)
        obj.put("iconBgEnabled", iconBgEnabled)
        obj.put("iconBgUseRounded", iconBgUseRounded)
        obj.put("iconBgCornerDp", iconBgCornerDp.toDouble())
        obj.put("iconBgShapeId", iconBgShapeId)
        obj.put("iconBgStyle", iconBgStyle.id)
        obj.put("hideLabels", hideLabels)
        obj.put("labelsInside", labelsInside)
        obj.put("hideSubtitles", hideSubtitles)
        obj.put("subtitlesInside", subtitlesInside)
        obj.put("labelPosition", labelPosition.id)
        obj.put("iconSizeDp", iconSizeDp.toDouble())
        obj.put("iconSizeCustomized", iconSizeCustomized)
        obj.put("labelSizeSp", labelSizeSp.toDouble())
        obj.put("iconOffsetPaddingDp", iconOffsetPaddingDp.toDouble())
        obj.put("labelOffsetPaddingDp", labelOffsetPaddingDp.toDouble())
        return obj
    }

    fun toJsonString(): String = toJsonObject().toString()

    companion object {
        fun fromJsonString(raw: String?): QqsGlobalTileSettings {
            if (raw.isNullOrBlank()) return QqsGlobalTileSettings()
            return try {
                fromJsonObject(JSONObject(raw))
            } catch (_: Exception) {
                QqsGlobalTileSettings()
            }
        }

        fun fromJsonObject(obj: JSONObject?): QqsGlobalTileSettings {
            if (obj == null) return QqsGlobalTileSettings()
            val iconSizeVal = obj.optDouble("iconSizeDp", TileInsideStyle.DEFAULT_ICON_SIZE_DP.toDouble())
                .toFloat()
                .coerceIn(TileInsideStyle.MIN_ICON_SIZE_DP, TileInsideStyle.MAX_ICON_SIZE_DP)
            val iconSizeCustomized = obj.optBoolean(
                "iconSizeCustomized",
                abs(iconSizeVal - TileInsideStyle.DEFAULT_ICON_SIZE_DP) > 0.05f
            )
            return QqsGlobalTileSettings(
                enabledTileShapeId = obj.optString("enabledTileShapeId", "circle").ifBlank { "circle" },
                disabledTileShapeId = obj.optString("disabledTileShapeId", "circle").ifBlank { "circle" },
                replaceCustomXmlWithRoundedShape = obj.optBoolean("replaceCustomXmlWithRoundedShape", false),
                activeCornerDp = obj.optDouble("activeCornerDp", 22.0).toFloat().coerceIn(0f, 36f),
                inactiveCornerDp = obj.optDouble("inactiveCornerDp", 22.0).toFloat().coerceIn(0f, 36f),
                tileSpacingDp = obj.optDouble("tileSpacingDp", 6.0).toFloat().coerceIn(0f, 20f),
                tileHeightDp = obj.optDouble("tileHeightDp", 0.0).toFloat().coerceIn(0f, 160f),
                separateRowHeight = obj.optBoolean("separateRowHeight", false),
                allowOverlapEditing = obj.optBoolean("allowOverlapEditing", false),

                globalTileStyle = parseLargeTileStyleObject(obj.optJSONObject("globalTileStyle")),
                tileOutlineEnabled = obj.optBoolean("tileOutlineEnabled", false),
                tileOutlineThicknessDp = obj.optDouble("tileOutlineThicknessDp", 2.0).toFloat().coerceIn(1.0f, 6.0f),
                showTileGradient = obj.optBoolean("showTileGradient", false),
                enableTileTopRim = obj.optBoolean("enableTileTopRim", false),
                appWidgetRemoveBackground = obj.optBoolean("appWidgetRemoveBackground", false),
                hideWidgetSubtitles = obj.optBoolean("hideWidgetSubtitles", true),
                appWidgetContentPaddingDp = obj.optDouble("appWidgetContentPaddingDp", 0.0).toFloat().coerceIn(-24f, 24f),
                appWidgetWidthScale = obj.optDouble("appWidgetWidthScale", 1.0).toFloat().coerceIn(0.60f, 1.0f),
                complicationWidthScale = obj.optDouble("complicationWidthScale", 1.0).toFloat().coerceIn(0.60f, 1.0f),

                iconPosition = TileInsideIconPosition.fromId(obj.optString("iconPosition", TileInsideIconPosition.CENTER.id)),
                iconBgEnabled = obj.optBoolean("iconBgEnabled", false),
                iconBgUseRounded = obj.optBoolean("iconBgUseRounded", true),
                iconBgCornerDp = obj.optDouble("iconBgCornerDp", 12.0).toFloat().coerceIn(0f, 28f),
                iconBgShapeId = obj.optString("iconBgShapeId", "circle").ifBlank { "circle" },
                iconBgStyle = TileIconBgStyle.fromId(obj.optString("iconBgStyle", TileIconBgStyle.SOFT_TINTED.id)),
                hideLabels = obj.optBoolean("hideLabels", false),
                labelsInside = obj.optBoolean("labelsInside", false),
                hideSubtitles = obj.optBoolean("hideSubtitles", false),
                subtitlesInside = obj.optBoolean("subtitlesInside", false),
                labelPosition = TileInsideLabelPosition.fromId(obj.optString("labelPosition", TileInsideLabelPosition.BOTTOM_CENTER.id)),
                iconSizeDp = iconSizeVal,
                iconSizeCustomized = iconSizeCustomized,
                labelSizeSp = obj.optDouble("labelSizeSp", TileInsideStyle.DEFAULT_LABEL_SIZE_SP.toDouble())
                    .toFloat()
                    .coerceIn(TileInsideStyle.MIN_LABEL_SIZE_SP, TileInsideStyle.MAX_LABEL_SIZE_SP),
                iconOffsetPaddingDp = obj.optDouble("iconOffsetPaddingDp", TileInsideStyle.DEFAULT_OFFSET_PADDING_DP.toDouble())
                    .toFloat()
                    .coerceIn(TileInsideStyle.MIN_OFFSET_PADDING_DP, TileInsideStyle.MAX_OFFSET_PADDING_DP),
                labelOffsetPaddingDp = obj.optDouble("labelOffsetPaddingDp", TileInsideStyle.DEFAULT_OFFSET_PADDING_DP.toDouble())
                    .toFloat()
                    .coerceIn(TileInsideStyle.MIN_OFFSET_PADDING_DP, TileInsideStyle.MAX_OFFSET_PADDING_DP)
            )
        }

        private fun serializeLargeTileStyleObject(style: LargeTileCustomStyle): JSONObject {
            val obj = JSONObject()
            if (style.preset != LargeTileStylePreset.DEFAULT) obj.put("preset", style.preset.id)
            style.customAccentArgb?.let { obj.put("accent", it) }
            style.topRimOverride?.let { obj.put("topRim", it) }
            style.removeBackground?.let { obj.put("removeBg", it) }
            style.contentPaddingDp?.let { obj.put("pad", it.toDouble()) }
            style.widthScale?.let { obj.put("widthScale", it.toDouble()) }
            style.useQqsRow2x1Style?.let { obj.put("useQqsRow2x1", it) }
            style.qqsRow2x1HorizontalLine?.let { obj.put("qqsRow2x1HLine", it) }
            style.qqsRow2x1PerimeterProgress?.let { obj.put("qqsRow2x1Perim", it) }
            if (style.complicationSizeStyles.isNotEmpty()) {
                val mapObj = JSONObject()
                style.complicationSizeStyles.forEach { (k, v) -> mapObj.put(k, v) }
                obj.put("compSizeStyles", mapObj)
            }
            style.visualizerStyleId?.let { obj.put("visStyle", it) }
            style.visualizerDensity?.let { obj.put("visDensity", it) }
            style.visualizerEnergy?.let { obj.put("visEnergy", it) }
            style.visualizerRoundedCaps?.let { obj.put("visCaps", it) }
            style.visualizerShowTrackInfo?.let { obj.put("visTrack", it) }
            style.compShowIcon?.let { obj.put("cShowIcon", it) }
            style.compShowTitle?.let { obj.put("cShowTitle", it) }
            style.compShowValue?.let { obj.put("cShowValue", it) }
            style.compShowIndicator?.let { obj.put("cShowInd", it) }
            style.compShowSecondaryMeta?.let { obj.put("cShowMeta", it) }
            style.compIndicatorThickness?.let { obj.put("cIndThick", it) }
            style.compFlipArrangement?.let { obj.put("cFlip", it) }
            style.compAccentFillStyle?.let { obj.put("cAccentFill", it) }
            style.compInnerScale?.let { obj.put("cInnerScale", it.toDouble()) }
            return obj
        }

        private fun parseLargeTileStyleObject(obj: JSONObject?): LargeTileCustomStyle {
            if (obj == null) return LargeTileCustomStyle()
            val compSizeMap = buildMap<String, String> {
                val mapObj = obj.optJSONObject("compSizeStyles")
                if (mapObj != null) {
                    val keys = mapObj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        val v = mapObj.optString(k, "").trim()
                        if (k.isNotBlank() && v.isNotBlank()) put(k, v)
                    }
                }
            }
            return LargeTileCustomStyle(
                preset = LargeTileStylePreset.fromId(obj.optString("preset", LargeTileStylePreset.DEFAULT.id)),
                customAccentArgb = if (obj.has("accent") && !obj.isNull("accent")) obj.optInt("accent") else null,
                topRimOverride = if (obj.has("topRim") && !obj.isNull("topRim")) obj.optBoolean("topRim") else null,
                removeBackground = if (obj.has("removeBg") && !obj.isNull("removeBg")) obj.optBoolean("removeBg") else null,
                contentPaddingDp = if (obj.has("pad") && !obj.isNull("pad")) obj.optDouble("pad").toFloat() else null,
                widthScale = if (obj.has("widthScale") && !obj.isNull("widthScale")) obj.optDouble("widthScale").toFloat() else null,
                useQqsRow2x1Style = if (obj.has("useQqsRow2x1") && !obj.isNull("useQqsRow2x1")) obj.optBoolean("useQqsRow2x1") else null,
                qqsRow2x1HorizontalLine = if (obj.has("qqsRow2x1HLine") && !obj.isNull("qqsRow2x1HLine")) obj.optBoolean("qqsRow2x1HLine") else null,
                qqsRow2x1PerimeterProgress = if (obj.has("qqsRow2x1Perim") && !obj.isNull("qqsRow2x1Perim")) obj.optBoolean("qqsRow2x1Perim") else null,
                complicationSizeStyles = compSizeMap,
                visualizerStyleId = if (obj.has("visStyle") && !obj.isNull("visStyle")) obj.optString("visStyle").takeIf { it.isNotBlank() } else null,
                visualizerDensity = if (obj.has("visDensity") && !obj.isNull("visDensity")) obj.optInt("visDensity") else null,
                visualizerEnergy = if (obj.has("visEnergy") && !obj.isNull("visEnergy")) obj.optInt("visEnergy") else null,
                visualizerRoundedCaps = if (obj.has("visCaps") && !obj.isNull("visCaps")) obj.optBoolean("visCaps") else null,
                visualizerShowTrackInfo = if (obj.has("visTrack") && !obj.isNull("visTrack")) obj.optBoolean("visTrack") else null,
                compShowIcon = if (obj.has("cShowIcon") && !obj.isNull("cShowIcon")) obj.optBoolean("cShowIcon") else null,
                compShowTitle = if (obj.has("cShowTitle") && !obj.isNull("cShowTitle")) obj.optBoolean("cShowTitle") else null,
                compShowValue = if (obj.has("cShowValue") && !obj.isNull("cShowValue")) obj.optBoolean("cShowValue") else null,
                compShowIndicator = if (obj.has("cShowInd") && !obj.isNull("cShowInd")) obj.optBoolean("cShowInd") else null,
                compShowSecondaryMeta = if (obj.has("cShowMeta") && !obj.isNull("cShowMeta")) obj.optBoolean("cShowMeta") else null,
                compIndicatorThickness = if (obj.has("cIndThick") && !obj.isNull("cIndThick")) obj.optInt("cIndThick") else null,
                compFlipArrangement = if (obj.has("cFlip") && !obj.isNull("cFlip")) obj.optBoolean("cFlip") else null,
                compAccentFillStyle = if (obj.has("cAccentFill") && !obj.isNull("cAccentFill")) obj.optInt("cAccentFill") else null,
                compInnerScale = if (obj.has("cInnerScale") && !obj.isNull("cInnerScale")) obj.optDouble("cInnerScale").toFloat() else null
            )
        }
    }
}

/**
 * Independent QS tile layout configuration for Landscape orientation,
 * completely separated from Portrait QS tile layout and activated automatically in landscape mode.
 */
data class QsLandscapeLayoutConfig(
    val customLayoutEnabled: Boolean = false,
    val activeTileIds: List<String> = emptyList(),
    val tileCellSpans: Map<String, TileGridSpan> = emptyMap(),
    val advancedTilePositions: Map<String, TileGridPosition> = emptyMap(),
    val pageRowHeights: Map<String, Float> = emptyMap(),
    val additionalRows: Int = 0
) {
    val isDefault: Boolean
        get() = !customLayoutEnabled &&
            activeTileIds.isEmpty() &&
            tileCellSpans.isEmpty() &&
            advancedTilePositions.isEmpty() &&
            pageRowHeights.isEmpty() &&
            additionalRows == 0

    fun toJsonObject(): JSONObject {
        val obj = JSONObject()
        obj.put("customLayoutEnabled", customLayoutEnabled)
        obj.put("activeTileIds", JSONArray(activeTileIds))

        val spansObj = JSONObject()
        tileCellSpans.forEach { (id, span) ->
            if (span.colSpan > 1 || span.rowSpan > 1) {
                spansObj.put(id, JSONObject().put("c", span.colSpan).put("r", span.rowSpan))
            }
        }
        obj.put("tileCellSpans", spansObj)

        val posObj = JSONObject()
        advancedTilePositions.forEach { (id, pos) ->
            posObj.put(
                id,
                JSONObject()
                    .put("p", pos.pageIndex.coerceAtLeast(0))
                    .put("c", pos.col.coerceAtLeast(0))
                    .put("r", pos.row.coerceAtLeast(0))
            )
        }
        obj.put("advancedTilePositions", posObj)

        val heightsObj = JSONObject()
        pageRowHeights.forEach { (key, h) ->
            if (h > 0.5f) heightsObj.put(key, h.toDouble())
        }
        obj.put("pageRowHeights", heightsObj)

        obj.put("additionalRows", additionalRows.coerceIn(0, 4))
        return obj
    }

    fun toJsonString(): String = toJsonObject().toString()

    companion object {
        fun fromJsonString(raw: String?): QsLandscapeLayoutConfig {
            if (raw.isNullOrBlank()) return QsLandscapeLayoutConfig()
            return try {
                fromJsonObject(JSONObject(raw))
            } catch (_: Exception) {
                QsLandscapeLayoutConfig()
            }
        }

        fun fromJsonObject(obj: JSONObject?): QsLandscapeLayoutConfig {
            if (obj == null) return QsLandscapeLayoutConfig()
            val ids = buildList {
                val arr = obj.optJSONArray("activeTileIds")
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val id = arr.optString(i, "").trim()
                        if (id.isNotEmpty() && id !in this) add(id)
                    }
                }
            }
            val spans = buildMap<String, TileGridSpan> {
                val spansObj = obj.optJSONObject("tileCellSpans")
                if (spansObj != null) {
                    val keys = spansObj.keys()
                    while (keys.hasNext()) {
                        val id = keys.next()
                        val item = spansObj.optJSONObject(id) ?: continue
                        val c = item.optInt("c", 1).coerceAtLeast(1)
                        val r = item.optInt("r", 1).coerceAtLeast(1)
                        if (c > 1 || r > 1) put(id, TileGridSpan(c, r))
                    }
                }
            }
            val positions = buildMap<String, TileGridPosition> {
                val posObj = obj.optJSONObject("advancedTilePositions")
                if (posObj != null) {
                    val keys = posObj.keys()
                    while (keys.hasNext()) {
                        val id = keys.next()
                        val item = posObj.optJSONObject(id) ?: continue
                        put(
                            id,
                            TileGridPosition(
                                pageIndex = item.optInt("p", 0).coerceAtLeast(0),
                                col = item.optInt("c", 0).coerceAtLeast(0),
                                row = item.optInt("r", 0).coerceAtLeast(0)
                            )
                        )
                    }
                }
            }
            val heights = buildMap<String, Float> {
                val heightsObj = obj.optJSONObject("pageRowHeights")
                if (heightsObj != null) {
                    val keys = heightsObj.keys()
                    while (keys.hasNext()) {
                        val key = keys.next()
                        val h = heightsObj.optDouble(key, -1.0).toFloat()
                        if (h > 0.5f) put(key, h)
                    }
                }
            }
            val additionalRows = obj.optInt("additionalRows", 0).coerceIn(0, 4)
            val customEnabled = obj.optBoolean("customLayoutEnabled", false) ||
                ids.isNotEmpty() ||
                spans.isNotEmpty() ||
                positions.isNotEmpty() ||
                heights.isNotEmpty() ||
                additionalRows > 0

            return QsLandscapeLayoutConfig(
                customLayoutEnabled = customEnabled,
                activeTileIds = ids,
                tileCellSpans = spans,
                advancedTilePositions = positions,
                pageRowHeights = heights,
                additionalRows = additionalRows
            )
        }
    }
}

/**
 * Resolves the active and inactive tile lists for Landscape QS layout.
 * When [landscapeLayout] has not been customized yet (`!customLayoutEnabled && activeTileIds.isEmpty()`),
 * mirrors [portraitActiveTiles] and [portraitInactiveTiles] cleanly.
 */
fun resolveLandscapeQsActiveAndInactiveTiles(
    allKnownTiles: List<QsTileModel>,
    portraitActiveTiles: List<QsTileModel>,
    portraitInactiveTiles: List<QsTileModel>,
    landscapeLayout: QsLandscapeLayoutConfig
): Pair<List<QsTileModel>, List<QsTileModel>> {
    if (!landscapeLayout.customLayoutEnabled && landscapeLayout.activeTileIds.isEmpty()) {
        return portraitActiveTiles to portraitInactiveTiles
    }
    val allDistinct = (allKnownTiles + portraitActiveTiles + portraitInactiveTiles).distinctBy { it.id }
    val byId = allDistinct.associateBy { it.id }
    val activeOrdered = if (landscapeLayout.activeTileIds.isNotEmpty() || landscapeLayout.customLayoutEnabled) {
        landscapeLayout.activeTileIds.mapNotNull { id -> byId[id]?.copy(isVisible = true) }
    } else {
        portraitActiveTiles.map { it.copy(isVisible = true) }
    }
    val activeIdSet = activeOrdered.mapTo(HashSet()) { it.id }
    val inactiveRemaining = allDistinct
        .filter { it.id !in activeIdSet }
        .map { it.copy(isVisible = false) }
    return activeOrdered to inactiveRemaining
}

