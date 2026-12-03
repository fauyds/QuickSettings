package com.example.data

import android.content.Context
import com.example.AppRuntimeInitializer
import com.example.data.local.AppPreferenceEntity
import com.example.data.local.QuickPanelDatabase
import com.example.data.local.TileEntity
import com.example.service.QuickPanelAccessibilityService
import com.example.system.ComplicationDataHub
import com.example.ui.shape.QsShapeManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

object ConfigBackupManager {
    private const val BACKUP_FORMAT_ID = "quickpanel_full_backup"
    private const val BACKUP_VERSION = 2

    suspend fun exportFullBackupJson(context: Context): String = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        AppRuntimeInitializer.ensureInitialized(appCtx)

        val root = JSONObject()
        root.put("backup_format", BACKUP_FORMAT_ID)
        root.put("backup_version", BACKUP_VERSION)
        root.put("exported_at_ms", System.currentTimeMillis())

        // 1. All QuickPanel SharedPreferences settings (QS Design, QS Tweaks, Style-scoped keys,
        //    Element Monet colors, Sliders, Complications, Header/Footer, Glass/Blur/Refraction,
        //    Triggers/Detectors, Whitelist/Blacklist, Volume Panel, Heads-Up, Screen Record,
        //    Pinned/Hidden Features, Hidden/Saved Tiles, Privilege Mode, Overlay Enabled)
        root.put("panel_prefs", PanelPreferences.exportAllPrefsToJson(appCtx))

        // 2. Notification Categories (enabled, definitions, packages, keywords, expanded states)
        root.put("notification_categories", NotificationCategoryManager.exportBackupJson(appCtx))

        // 3. Notification Blacklist (hidden packages & hidden channels)
        root.put("notification_blacklist", NotificationBlacklistManager.exportBackupJson(appCtx))

        // 4. Custom Tile Commands & Overrides
        root.put("tile_commands", TileCommandRepository.exportBackupJson(appCtx))

        // 5. Complication Commands (tap & long-press overrides)
        root.put("complication_commands", ComplicationCommandRepository.exportBackupJson(appCtx))

        // 6. Complication Hub Preferences (countdown, timer duration, net scale, lux scale)
        root.put("complications_hub", ComplicationDataHub.exportBackupJson(appCtx))

        // 7. Saved Themes & Active Theme ID
        root.put("saved_themes", ThemeManager.exportBackupJson(appCtx))

        // 8. Imported Custom Vector Shapes
        root.put("custom_shapes", QsShapeManager.exportBackupJson(appCtx))

        // 9. Room Database: QS Tiles (order, visibility, QQS favorites, custom & 3rd-party tiles) & App Preferences
        val dao = QuickPanelDatabase.getInstance(appCtx).tileDao()
        val tiles = dao.getAllTilesOnce()
        val tilesArray = JSONArray()
        tiles.forEach { tile ->
            tilesArray.put(
                JSONObject().apply {
                    put("tileId", tile.tileId)
                    put("label", tile.label)
                    put("subtitle", tile.subtitle)
                    put("categoryName", tile.categoryName)
                    put("orderIndex", tile.orderIndex)
                    put("isVisible", tile.isVisible)
                    put("isQqsFavorite", tile.isQqsFavorite)
                    put("isExternal", tile.isExternal)
                    put("packageName", tile.packageName ?: JSONObject.NULL)
                    put("serviceClassName", tile.serviceClassName ?: JSONObject.NULL)
                    put("settingsAction", tile.settingsAction ?: JSONObject.NULL)
                }
            )
        }
        root.put("qs_tiles", tilesArray)

        val appPrefs = dao.getAllPreferencesOnce()
        val appPrefsObj = JSONObject()
        appPrefs.forEach { pref ->
            appPrefsObj.put(pref.key, pref.value)
        }
        root.put("app_preferences", appPrefsObj)

        root.toString(2)
    }

    suspend fun importFullBackupJson(context: Context, jsonString: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val appCtx = context.applicationContext
            AppRuntimeInitializer.ensureInitialized(appCtx)

            val trimmed = jsonString.trim()
            if (trimmed.isEmpty()) return@withContext false

            val root = JSONObject(trimmed)
            if (root.length() == 0) return@withContext false

            val isV2Backup = root.optString("backup_format") == BACKUP_FORMAT_ID || root.has("panel_prefs")

            if (isV2Backup) {
                val panelPrefsObj = root.optJSONObject("panel_prefs")
                val hasAnyKnownSection = panelPrefsObj != null ||
                    root.has("notification_categories") ||
                    root.has("notification_blacklist") ||
                    root.has("qs_tiles") ||
                    root.has("tile_commands") ||
                    root.has("complication_commands") ||
                    root.has("complications_hub") ||
                    root.has("saved_themes") ||
                    root.has("custom_shapes")

                if (!hasAnyKnownSection) return@withContext false

                // Restore custom shapes first so PanelPreferences resolves custom tile/FAB shapes accurately
                root.optJSONArray("custom_shapes")?.let { shapesArr ->
                    QsShapeManager.importBackupJson(appCtx, shapesArr)
                }

                // Restore saved themes
                root.optJSONObject("saved_themes")?.let { themesObj ->
                    ThemeManager.importBackupJson(appCtx, themesObj)
                }

                // Restore notification categories & sorting states
                root.optJSONObject("notification_categories")?.let { catsObj ->
                    NotificationCategoryManager.importBackupJson(appCtx, catsObj)
                }

                // Restore notification blacklist
                root.optJSONObject("notification_blacklist")?.let { blacklistObj ->
                    NotificationBlacklistManager.importBackupJson(appCtx, blacklistObj)
                }

                // Restore tile commands & overrides
                root.optJSONObject("tile_commands")?.let { tileCmdsObj ->
                    TileCommandRepository.importBackupJson(appCtx, tileCmdsObj)
                }

                // Restore complication commands
                root.optJSONObject("complication_commands")?.let { compCmdsObj ->
                    ComplicationCommandRepository.importBackupJson(appCtx, compCmdsObj)
                }

                // Restore complication hub user config
                root.optJSONObject("complications_hub")?.let { compHubObj ->
                    ComplicationDataHub.importBackupJson(appCtx, compHubObj)
                }

                // Restore Room DB qs_tiles and app_preferences atomically
                val tilesToRestore: List<TileEntity>? = root.optJSONArray("qs_tiles")?.let { arr ->
                    val parsed = mutableListOf<TileEntity>()
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val tileId = obj.optString("tileId", "").ifBlank { continue }
                        val label = obj.optString("label", "").ifBlank { tileId }
                        parsed.add(
                            TileEntity(
                                tileId = tileId,
                                label = label,
                                subtitle = obj.optString("subtitle", ""),
                                categoryName = obj.optString("categoryName", "SYSTEM"),
                                orderIndex = obj.optInt("orderIndex", i),
                                isVisible = obj.optBoolean("isVisible", true),
                                isQqsFavorite = obj.optBoolean("isQqsFavorite", false),
                                isExternal = obj.optBoolean("isExternal", false),
                                packageName = if (obj.isNull("packageName")) null else obj.optString("packageName", "").ifBlank { null },
                                serviceClassName = if (obj.isNull("serviceClassName")) null else obj.optString("serviceClassName", "").ifBlank { null },
                                settingsAction = if (obj.isNull("settingsAction")) null else obj.optString("settingsAction", "").ifBlank { null }
                            )
                        )
                    }
                    parsed.takeIf { it.isNotEmpty() }
                }

                val appPrefsToRestore: List<AppPreferenceEntity>? = root.optJSONObject("app_preferences")?.let { obj ->
                    val parsed = mutableListOf<AppPreferenceEntity>()
                    val keys = obj.keys()
                    while (keys.hasNext()) {
                        val key = keys.next()
                        if (!obj.isNull(key)) {
                            parsed.add(AppPreferenceEntity(key = key, value = obj.optString(key, "")))
                        }
                    }
                    parsed
                }

                if (tilesToRestore != null || appPrefsToRestore != null) {
                    QuickPanelDatabase.getInstance(appCtx).tileDao().replaceAllBackupData(
                        tiles = tilesToRestore,
                        preferences = appPrefsToRestore
                    )
                }

                // Restore all PanelPreferences & notify live observers
                if (panelPrefsObj != null) {
                    val ok = PanelPreferences.importPrefsFromJsonObject(
                        context = appCtx,
                        json = panelPrefsObj,
                        clearExisting = true
                    )
                    if (!ok) return@withContext false
                } else {
                    PanelPreferences.init(appCtx, forceRefresh = true)
                    PanelPreferences.notifyBackupImported()
                }
            } else if (root.has("settings") && root.optJSONObject("settings") != null && !root.has("theme_mode") && !root.has("qs_panel_style")) {
                // Single-theme JSON compatibility
                val settingsObj = root.getJSONObject("settings")
                if (settingsObj.length() == 0) return@withContext false
                val ok = PanelPreferences.importPrefsFromJsonObject(
                    context = appCtx,
                    json = settingsObj,
                    clearExisting = false
                )
                if (!ok) return@withContext false
            } else {
                // Legacy v1 flat quickpanel_prefs JSON compatibility
                val ok = PanelPreferences.importPrefsFromJsonObject(
                    context = appCtx,
                    json = root,
                    clearExisting = true
                )
                if (!ok) return@withContext false
            }

            if (QuickPanelAccessibilityService.isRunning) {
                val overlayEnabled = appCtx
                    .getSharedPreferences(PanelPreferences.PREFS_NAME, Context.MODE_PRIVATE)
                    .getBoolean("overlay_enabled", true)
                QuickPanelAccessibilityService.setInterceptionEnabled(overlayEnabled)
                if (!overlayEnabled) {
                    QuickPanelAccessibilityService.hideCustomPanel()
                }
            }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }
}
