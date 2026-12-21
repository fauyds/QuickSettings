package com.example.data

import android.content.Context
import com.example.model.AppliedLayoutPresetResult
import com.example.model.QsTileModel
import com.example.model.SavedLayoutPreset
import com.example.model.TileGridPosition
import com.example.model.TileGridSpan
import com.example.system.ComplicationDataHub
import com.example.ui.shape.QsShapeManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.atomic.AtomicLong

/**
 * Validated, ready-to-apply payload parsed from a Quick Settings Layout JSON file.
 */
data class ParsedLayoutImport(
    val schemaVersion: Int,
    val layoutName: String,
    val exportedAt: String?,
    val preset: SavedLayoutPreset,
    val multiComplicationsJson: JSONObject?,
    val complicationActionsJson: JSONObject?,
    val tileCommandsJson: JSONObject? = null,
    val customShapesJson: JSONArray? = null,
    val activeTileCount: Int,
    val qqsTileCount: Int,
    val multiComplicationCount: Int,
    val missingLocalMediaCount: Int,
    val isNewerSchemaWarning: Boolean
)

/**
 * Result returned after overwriting the active layout from an imported JSON file.
 */
data class AppliedLayoutJsonImportResult(
    val presetResult: AppliedLayoutPresetResult,
    val missingLocalMediaCount: Int,
    val layoutName: String
)

/**
 * Serializes, validates, and restores standalone Quick Settings Layout JSON files
 * (including QS/QQS grid placement, spans, design/Monet accent settings, per-tile styling,
 * multi-complication instances, and complication actions) without embedding raw binary media.
 */
object LayoutJsonBackupManager {

    const val CURRENT_SCHEMA_VERSION = 3
    const val LAYOUT_FILE_TYPE = "quicksettings_layout"

    private val LEGACY_EXPANDABLE_STYLE_MIGRATIONS = mapOf(
        "compact_mini_grid_arrow" to "compact_mini_grid_2x2",
        "large_grid_2x2_footer" to "large_preview_only",
        "large_grid_3x3_footer" to "large_preview_3x3"
    )

    private val RECOGNIZED_LAYOUT_KEYS = setOf(
        "activeTileIds",
        "tilePositions",
        "tileSpans",
        "tilePageLayerOrders",
        "hiddenTileIds",
        "globalSettings",
        "tileStyling",
        "complicationStyling",
        "widgetPositions",
        "widgetSizes",
        "qqsSection",
        "landscapeQsLayout",
        "multiComplications",
        "complicationActions",
        "tileCommands",
        "customShapes"
    )

    fun defaultExportFileName(nowMs: Long = System.currentTimeMillis()): String {
        val dateStamp = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date(nowMs))
        return "quicksettings_layout_$dateStamp.json"
    }

    fun defaultExportFileNameForPreset(
        presetName: String,
        nowMs: Long = System.currentTimeMillis()
    ): String {
        val dateStamp = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date(nowMs))
        val slug = presetName.trim()
            .lowercase(Locale.US)
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .take(32)
        return if (slug.isEmpty()) {
            "quicksettings_layout_$dateStamp.json"
        } else {
            "quicksettings_${slug}_$dateStamp.json"
        }
    }

    /**
     * Serializes a specific saved [SavedLayoutPreset] along with portable multi-complication
     * instances and complication actions into a clean, pretty-printed JSON string.
     */
    fun exportSavedPresetJson(
        context: Context,
        preset: SavedLayoutPreset,
        nowMs: Long = System.currentTimeMillis()
    ): String {
        val appCtx = context.applicationContext
        val cleanName = preset.name.trim().ifEmpty { "Quick Settings Layout" }
        return buildExportJsonEnvelope(
            appCtx = appCtx,
            preset = preset,
            layoutName = cleanName,
            nowMs = nowMs
        )
    }

    /**
     * Captures the active Quick Settings & QQS configuration, multi-complication instances,
     * and relevant Monet/design settings into a clean, pretty-printed JSON string.
     */
    fun exportCurrentLayoutJson(
        context: Context,
        layoutName: String = "Quick Settings Layout",
        activeTiles: List<QsTileModel>? = null,
        tileSpansOverride: Map<String, TileGridSpan>? = null,
        tilePositionsOverride: Map<String, TileGridPosition>? = null,
        qqsActiveTiles: List<QsTileModel>? = null,
        qqsTileSpansOverride: Map<String, TileGridSpan>? = null,
        qqsTilePositionsOverride: Map<String, TileGridPosition>? = null,
        nowMs: Long = System.currentTimeMillis()
    ): String {
        val appCtx = context.applicationContext
        val cleanName = layoutName.trim().ifEmpty { "Quick Settings Layout" }
        val captured = PanelPreferences.captureCustomLayoutPreset(
            context = appCtx,
            name = cleanName,
            activeTiles = activeTiles,
            tileSpansOverride = tileSpansOverride,
            tilePositionsOverride = tilePositionsOverride,
            qqsActiveTiles = qqsActiveTiles,
            qqsTileSpansOverride = qqsTileSpansOverride,
            qqsTilePositionsOverride = qqsTilePositionsOverride
        )
        return buildExportJsonEnvelope(
            appCtx = appCtx,
            preset = captured,
            layoutName = cleanName,
            nowMs = nowMs
        )
    }

    private fun buildExportJsonEnvelope(
        appCtx: Context,
        preset: SavedLayoutPreset,
        layoutName: String,
        nowMs: Long
    ): String {
        val layoutObj = PanelPreferences.serializeLayoutPresetToJsonObject(preset).apply {
            // Keep exported JSON clean and portable by omitting internal local preset IDs
            // and lifting side-data snapshots to top-level envelope sections.
            remove("schemaVersion")
            remove("id")
            remove("createdAtMs")
            remove("updatedAtMs")
            remove("multiComplications")
            remove("complicationActions")
            remove("tileCommands")
            remove("customShapes")
        }

        // Export the preset's *stored* snapshots so mutating live state never corrupts preset export.
        // Fall back to live state only for legacy presets saved before embedded snapshots existed.
        val multiCompObj = preset.multiComplicationsJson?.takeIf { it.isNotBlank() }?.let { raw ->
            runCatching { JSONObject(raw) }.getOrNull()
        } ?: ComplicationDataHub.exportPortableLayoutJson(appCtx)

        val actionsObj = preset.complicationActionsJson?.takeIf { it.isNotBlank() }?.let { raw ->
            runCatching { JSONObject(raw) }.getOrNull()
        } ?: runCatching {
            ComplicationCommandRepository.exportBackupJson(appCtx)
        }.getOrElse { JSONObject() }

        val tileCommandsObj = preset.tileCommandsJson?.takeIf { it.isNotBlank() }?.let { raw ->
            runCatching { JSONObject(raw) }.getOrNull()
        } ?: runCatching {
            TileCommandRepository.exportBackupJson(appCtx)
        }.getOrElse { JSONObject() }

        val customShapesArr = preset.customShapesJson?.takeIf { it.isNotBlank() }?.let { raw ->
            runCatching { JSONArray(raw) }.getOrNull()
        } ?: runCatching {
            QsShapeManager.exportBackupJson(appCtx)
        }.getOrElse { JSONArray() }

        val isoUtc = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }.format(Date(nowMs))

        val root = JSONObject().apply {
            put("schemaVersion", CURRENT_SCHEMA_VERSION)
            put("type", LAYOUT_FILE_TYPE)
            put("exportedAt", isoUtc)
            put("exportedAtMs", nowMs)
            put("layoutName", layoutName)
            put("layout", layoutObj)
            put("multiComplications", multiCompObj)
            put("complicationActions", actionsObj)
            put("tileCommands", tileCommandsObj)
            put("customShapes", customShapesArr)
        }
        return root.toString(2)
    }

    /**
     * Migrates legacy multiComplications JSON payloads in-place safely without dropping
     * unrelated valid fields.
     */
    internal fun migrateMultiComplicationsInPlace(multiObj: JSONObject, sourceVersion: Int) {
        if (sourceVersion < 1) return
        multiObj.optJSONObject("expandableRows")?.let { rowsObj ->
            val rowKeys = rowsObj.keys()
            while (rowKeys.hasNext()) {
                val rowId = rowKeys.next()
                val stylesObj = rowsObj.optJSONObject(rowId)?.optJSONObject("stylesBySpan") ?: continue
                val styleKeys = buildList {
                    val iter = stylesObj.keys()
                    while (iter.hasNext()) add(iter.next())
                }
                styleKeys.forEach { sk ->
                    val rawStyle = stylesObj.optString(sk, "").trim()
                    val migrated = LEGACY_EXPANDABLE_STYLE_MIGRATIONS[rawStyle.lowercase(Locale.US)]
                    if (migrated != null) {
                        stylesObj.put(sk, migrated)
                    }
                }
            }
        }
    }

    private fun migrateLargeStylesMapInPlace(largeStylesObj: JSONObject?) {
        if (largeStylesObj == null) return
        val tileIds = buildList {
            val iter = largeStylesObj.keys()
            while (iter.hasNext()) add(iter.next())
        }
        tileIds.forEach { tid ->
            val entry = largeStylesObj.optJSONObject(tid) ?: return@forEach
            listOf("css", "compSizeStyles").forEach { cssKey ->
                val cssObj = entry.optJSONObject(cssKey) ?: return@forEach
                val bucketKeys = buildList {
                    val bIter = cssObj.keys()
                    while (bIter.hasNext()) add(bIter.next())
                }
                bucketKeys.forEach { bk ->
                    val rawStyle = cssObj.optString(bk, "").trim()
                    val migrated = LEGACY_EXPANDABLE_STYLE_MIGRATIONS[rawStyle.lowercase(Locale.US)]
                    if (migrated != null) {
                        cssObj.put(bk, migrated)
                    }
                }
            }
        }
    }

    /**
     * Migrates a preset/layout JSON object (both standalone exported files and local
     * SavedLayoutPreset storage) in-place safely without dropping valid fields or fabricating
     * absent modes (like Landscape QQS or Portrait QQS).
     */
    internal fun migratePresetObjectInPlace(layoutObj: JSONObject, sourceVersion: Int) {
        if (sourceVersion < 1) return
        migrateLargeStylesMapInPlace(layoutObj.optJSONObject("tileStyling")?.optJSONObject("largeStyles"))
        migrateLargeStylesMapInPlace(
            layoutObj.optJSONObject("complicationStyling")
                ?.optJSONObject("perTileStyling")
                ?.optJSONObject("largeStyles")
        )
        migrateLargeStylesMapInPlace(
            layoutObj.optJSONObject("widgetSizes")
                ?.optJSONObject("perWidgetStyling")
                ?.optJSONObject("largeStyles")
        )
        layoutObj.optJSONObject("qqsSection")?.let { qqsObj ->
            migrateLargeStylesMapInPlace(qqsObj.optJSONObject("iconStyling")?.optJSONObject("largeStyles"))
            migrateLargeStylesMapInPlace(qqsObj.optJSONObject("widgetStyling")?.optJSONObject("largeStyles"))
            migrateLargeStylesMapInPlace(qqsObj.optJSONObject("complicationStyling")?.optJSONObject("largeStyles"))
        }
        layoutObj.optJSONObject("landscapeQsLayout")?.let { lsObj ->
            migrateLargeStylesMapInPlace(lsObj.optJSONObject("largeTileStyles"))
        }
        layoutObj.optJSONObject("multiComplications")?.let { embeddedMulti ->
            migrateMultiComplicationsInPlace(embeddedMulti, sourceVersion)
        }
    }

    /**
     * Migrates legacy layout JSON envelopes (e.g., v1/v2 -> v3) in-place safely without dropping
     * unrelated valid fields or fabricating absent modes like Landscape QQS.
     */
    private fun migrateLayoutJsonIfNeeded(root: JSONObject, sourceVersion: Int) {
        root.optJSONObject("layout")?.let { layoutObj ->
            migratePresetObjectInPlace(layoutObj, sourceVersion)
        }
        root.optJSONObject("multiComplications")?.let { multiObj ->
            migrateMultiComplicationsInPlace(multiObj, sourceVersion)
        }
    }

    /**
     * Safely parses and validates a layout JSON string without mutating any app state.
     * Rejects malformed JSON or files missing required root fields (`schemaVersion` & `layout`).
     * Tolerates missing optional fields and unknown keys for forward/backward compatibility.
     */
    fun parseAndValidateLayoutJson(rawJson: String): Result<ParsedLayoutImport> {
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty()) {
            return Result.failure(IllegalArgumentException("The selected JSON file is empty."))
        }
        return try {
            val root = JSONObject(trimmed)

            if (!root.has("schemaVersion") || root.isNull("schemaVersion")) {
                return Result.failure(
                    IllegalArgumentException("Invalid layout file: missing required 'schemaVersion' field.")
                )
            }
            val rawVersion = root.opt("schemaVersion")
            val schemaVersion = when (rawVersion) {
                is Number -> rawVersion.toInt()
                else -> -1
            }
            if (schemaVersion < 1) {
                return Result.failure(
                    IllegalArgumentException("Invalid layout file: 'schemaVersion' must be a positive integer.")
                )
            }

            val fileType = root.optString("type", "").trim()
            if (fileType.isNotEmpty() && fileType != LAYOUT_FILE_TYPE) {
                return Result.failure(
                    IllegalArgumentException("Unsupported file type '$fileType'. Please select a Quick Settings layout JSON file.")
                )
            }

            val layoutObj = root.optJSONObject("layout")
                ?: return Result.failure(
                    IllegalArgumentException("Invalid layout file: missing required 'layout' object.")
                )

            val hasRecognizedLayoutField = RECOGNIZED_LAYOUT_KEYS.any { key ->
                layoutObj.has(key) && !layoutObj.isNull(key)
            }
            if (!hasRecognizedLayoutField) {
                return Result.failure(
                    IllegalArgumentException("Invalid layout file: 'layout' does not contain recognizable grid or styling settings.")
                )
            }

            val layoutName = root.optString("layoutName", "").trim()
                .ifEmpty { layoutObj.optString("name", "").trim() }
                .ifEmpty { "Imported Layout" }
            val exportedAt = root.optString("exportedAt", "").trim().ifEmpty { null }

            migrateLayoutJsonIfNeeded(root, schemaVersion)

            val parsedPreset = PanelPreferences.parseLayoutPresetFromJsonObject(
                obj = layoutObj,
                fallbackId = "json_import_${System.currentTimeMillis()}",
                fallbackName = layoutName
            ) ?: return Result.failure(
                IllegalArgumentException("Unable to read layout configuration from JSON file.")
            )

            val multiCompObj = root.optJSONObject("multiComplications")
                ?: layoutObj.optJSONObject("multiComplications")
            val actionsObj = root.optJSONObject("complicationActions")
                ?: layoutObj.optJSONObject("complicationActions")
            val tileCommandsObj = root.optJSONObject("tileCommands")
                ?: layoutObj.optJSONObject("tileCommands")
            val customShapesArr = root.optJSONArray("customShapes")
                ?: layoutObj.optJSONArray("customShapes")

            val multiCount = countMultiComplicationInstances(multiCompObj)
            val missingMedia = ComplicationDataHub.countMissingLocalMediaInPortableJson(multiCompObj)

            Result.success(
                ParsedLayoutImport(
                    schemaVersion = schemaVersion,
                    layoutName = layoutName,
                    exportedAt = exportedAt,
                    preset = parsedPreset,
                    multiComplicationsJson = multiCompObj,
                    complicationActionsJson = actionsObj,
                    tileCommandsJson = tileCommandsObj,
                    customShapesJson = customShapesArr,
                    activeTileCount = parsedPreset.activeTileIds.size,
                    qqsTileCount = if (parsedPreset.qqsSection.isPresent) parsedPreset.qqsSection.activeTileIds.size else 0,
                    multiComplicationCount = multiCount,
                    missingLocalMediaCount = missingMedia,
                    isNewerSchemaWarning = schemaVersion > CURRENT_SCHEMA_VERSION
                )
            )
        } catch (_: JSONException) {
            Result.failure(
                IllegalArgumentException("Corrupted or invalid JSON file. Current layout was not changed.")
            )
        } catch (t: Throwable) {
            Result.failure(
                IllegalArgumentException(t.message ?: "Unable to parse layout JSON file.")
            )
        }
    }

    /**
     * Overwrites the active Quick Settings & QQS layout, design settings, multi-complication
     * instances, and complication actions using a previously validated [ParsedLayoutImport].
     */
    fun applyImportedLayout(
        context: Context,
        parsed: ParsedLayoutImport,
        currentActiveTiles: List<QsTileModel> = emptyList(),
        currentInactiveTiles: List<QsTileModel> = emptyList()
    ): AppliedLayoutJsonImportResult {
        val appCtx = context.applicationContext

        parsed.customShapesJson?.let { shapesArr ->
            runCatching {
                QsShapeManager.importBackupJson(appCtx, shapesArr)
            }
        }

        val missingMediaCount = parsed.multiComplicationsJson?.let { multiObj ->
            ComplicationDataHub.importPortableLayoutJson(appCtx, multiObj)
        } ?: 0

        parsed.complicationActionsJson?.let { actionsObj ->
            runCatching {
                ComplicationCommandRepository.importBackupJson(appCtx, actionsObj)
            }
        }

        parsed.tileCommandsJson?.let { tileCmdsObj ->
            runCatching {
                TileCommandRepository.importBackupJson(appCtx, tileCmdsObj)
            }
        }

        val presetResult = PanelPreferences.applyCustomLayoutPreset(
            context = appCtx,
            preset = parsed.preset,
            currentActiveTiles = currentActiveTiles,
            currentInactiveTiles = currentInactiveTiles,
            restoreEmbeddedSideData = false
        )

        return AppliedLayoutJsonImportResult(
            presetResult = presetResult,
            missingLocalMediaCount = missingMediaCount,
            layoutName = parsed.layoutName
        )
    }

    private fun countMultiComplicationInstances(multiCompObj: JSONObject?): Int {
        if (multiCompObj == null) return 0
        var total = 0
        listOf(
            "tileGrids",
            "complicationGrids",
            "notes",
            "checklists",
            "appLaunchers",
            "habitCounters",
            "goalProgress",
            "photos",
            "textNames",
            "clipboardSnippets",
            "expandableRows",
            "randomizers",
            "notificationRadars",
            "tiltFluids"
        ).forEach { key ->
            total += multiCompObj.optJSONObject(key)?.length() ?: 0
        }
        total += multiCompObj.optJSONObject("eventCountdown")?.optJSONObject("instances")?.length() ?: 0
        total += multiCompObj.optJSONObject("timers")?.optJSONObject("instances")?.length() ?: 0
        total += multiCompObj.optJSONObject("stopwatches")?.optJSONObject("instances")?.length() ?: 0
        return total
    }
}

sealed interface LayoutJsonPickerEvent {
    val eventId: Long

    data class ExportSuccess(
        override val eventId: Long,
        val fileName: String,
        val presetName: String? = null
    ) : LayoutJsonPickerEvent
    data class ExportError(override val eventId: Long, val message: String) : LayoutJsonPickerEvent
    data class ImportLoaded(override val eventId: Long, val rawJson: String, val fileName: String?) : LayoutJsonPickerEvent
    data class ImportError(override val eventId: Long, val message: String) : LayoutJsonPickerEvent
}

/**
 * In-process bridge used when `LayoutJsonPickerActivity` handles SAF CreateDocument/OpenDocument
 * on behalf of the Quick Settings Overlay Service (where no ActivityResultRegistryOwner exists).
 */
object LayoutJsonTransferBridge {
    private val nextId = AtomicLong(1L)

    @Volatile
    var pendingExportJson: String? = null

    @Volatile
    var pendingExportFileName: String = LayoutJsonBackupManager.defaultExportFileName()

    @Volatile
    var pendingExportPresetName: String? = null

    @Volatile
    private var reopenEditModeForLayoutPresets: Boolean = false

    @Volatile
    private var reopenLayoutPresetsDialog: Boolean = false

    private val _events = MutableStateFlow<LayoutJsonPickerEvent?>(null)
    val events: StateFlow<LayoutJsonPickerEvent?> = _events.asStateFlow()

    fun requestReopenLayoutPresets() {
        reopenEditModeForLayoutPresets = true
        reopenLayoutPresetsDialog = true
    }

    fun clearReopenLayoutPresets() {
        reopenEditModeForLayoutPresets = false
        reopenLayoutPresetsDialog = false
    }

    fun consumeReopenEditModeForLayoutPresets(): Boolean {
        val pending = reopenEditModeForLayoutPresets
        reopenEditModeForLayoutPresets = false
        return pending
    }

    fun consumeReopenLayoutPresetsDialog(): Boolean {
        val pending = reopenLayoutPresetsDialog
        reopenLayoutPresetsDialog = false
        return pending
    }

    fun emitExportSuccess(fileName: String, presetName: String? = null) {
        _events.value = LayoutJsonPickerEvent.ExportSuccess(
            eventId = nextId.getAndIncrement(),
            fileName = fileName,
            presetName = presetName
        )
    }

    fun emitExportError(message: String) {
        _events.value = LayoutJsonPickerEvent.ExportError(nextId.getAndIncrement(), message)
    }

    fun emitImportLoaded(rawJson: String, fileName: String?) {
        _events.value = LayoutJsonPickerEvent.ImportLoaded(nextId.getAndIncrement(), rawJson, fileName)
    }

    fun emitImportError(message: String) {
        _events.value = LayoutJsonPickerEvent.ImportError(nextId.getAndIncrement(), message)
    }

    fun consumeEvent(eventId: Long) {
        if (_events.value?.eventId == eventId) {
            _events.value = null
        }
    }
}
