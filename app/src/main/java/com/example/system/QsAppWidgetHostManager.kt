package com.example.system

import android.app.Activity
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import com.example.data.PanelPreferences
import com.example.data.local.QuickPanelDatabase
import com.example.data.local.TileEntity
import com.example.model.TileCategory
import com.example.model.TileGridSpan
import com.example.ui.overlay.APP_WIDGET_TILE_PREFIX
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.ceil

data class BoundAppWidgetMeta(
    val appWidgetId: Int,
    val providerPackage: String,
    val providerClass: String,
    val label: String,
    val appName: String,
    val defaultColSpan: Int,
    val defaultRowSpan: Int
)

data class InstalledWidgetProviderItem(
    val info: AppWidgetProviderInfo,
    val appName: String,
    val widgetLabel: String,
    val defaultSpan: TileGridSpan,
    val hasRequiredConfig: Boolean,
    val hasAnyConfig: Boolean
)

object QsAppWidgetHostManager {
    private const val TAG = "QsAppWidgetHostMgr"
    private const val HOST_ID = 0x51505747 // "QPWG"
    private const val PREFS_NAME = "quickpanel_app_widgets_prefs"
    private const val KEY_BOUND_META = "bound_app_widgets_json"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var appContext: Context? = null

    @Volatile
    private var appWidgetHost: AppWidgetHost? = null

    @Volatile
    private var appWidgetManager: AppWidgetManager? = null

    @Volatile
    private var isListening = false

    private val _boundWidgets = MutableStateFlow<Map<Int, BoundAppWidgetMeta>>(emptyMap())
    val boundWidgets: StateFlow<Map<Int, BoundAppWidgetMeta>> = _boundWidgets.asStateFlow()

    fun init(context: Context) {
        val appCtx = context.applicationContext
        if (appContext == null) {
            appContext = appCtx
        }
        if (appWidgetManager == null) {
            appWidgetManager = runCatching { AppWidgetManager.getInstance(appCtx) }.getOrNull()
        }
        if (appWidgetHost == null) {
            appWidgetHost = runCatching { AppWidgetHost(appCtx, HOST_ID) }.getOrNull()
        }
        loadPersistedMeta(appCtx)
    }

    fun getHost(context: Context): AppWidgetHost? {
        init(context)
        return appWidgetHost
    }

    fun getManager(context: Context): AppWidgetManager? {
        init(context)
        return appWidgetManager
    }

    fun startListening(context: Context) {
        init(context)
        if (isListening) return
        runCatching {
            appWidgetHost?.startListening()
            isListening = true
        }.onFailure {
            Log.w(TAG, "startListening failed: ${it.message}")
        }
    }

    fun stopListening() {
        if (!isListening) return
        runCatching {
            appWidgetHost?.stopListening()
        }.onFailure {
            Log.w(TAG, "stopListening failed: ${it.message}")
        }
        isListening = false
    }

    fun allocateAppWidgetId(context: Context): Int? {
        init(context)
        return runCatching {
            appWidgetHost?.allocateAppWidgetId()
        }.getOrNull()
    }

    fun deleteRawAppWidgetId(context: Context, appWidgetId: Int) {
        init(context)
        runCatching {
            appWidgetHost?.deleteAppWidgetId(appWidgetId)
        }
    }

    fun tryBindWidget(context: Context, appWidgetId: Int, info: AppWidgetProviderInfo): Boolean {
        init(context)
        val mgr = appWidgetManager ?: return false
        return runCatching {
            mgr.bindAppWidgetIdIfAllowed(appWidgetId, info.provider)
        }.getOrDefault(false)
    }

    fun getProviderInfo(context: Context, appWidgetId: Int): AppWidgetProviderInfo? {
        init(context)
        return runCatching {
            appWidgetManager?.getAppWidgetInfo(appWidgetId)
        }.getOrNull()
    }

    fun createWidgetView(
        context: Context,
        appWidgetId: Int,
        info: AppWidgetProviderInfo
    ): AppWidgetHostView? {
        startListening(context)
        val host = appWidgetHost ?: return null
        val hostCtx = appContext ?: context.applicationContext
        return runCatching {
            host.createView(hostCtx, appWidgetId, info)
        }.onFailure {
            Log.w(TAG, "createView failed for $appWidgetId: ${it.message}")
        }.getOrNull()
    }

    fun startWidgetConfiguration(
        activity: Activity,
        appWidgetId: Int,
        requestCode: Int
    ): Boolean {
        init(activity)
        val host = appWidgetHost ?: return false
        return runCatching {
            host.startAppWidgetConfigureActivityForResult(
                activity,
                appWidgetId,
                0,
                requestCode,
                Bundle()
            )
            true
        }.getOrElse {
            Log.w(TAG, "Failed to launch widget configure activity: ${it.message}")
            false
        }
    }

    fun computeDefaultSpan(
        info: AppWidgetProviderInfo,
        maxCols: Int = PanelPreferences.gridLayout.value.columns.coerceAtLeast(1),
        maxRows: Int = PanelPreferences.gridLayout.value.rows.coerceAtLeast(1)
    ): TileGridSpan {
        val cols = maxCols.coerceAtLeast(1)
        val rows = maxRows.coerceAtLeast(1)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val targetW = info.targetCellWidth
            val targetH = info.targetCellHeight
            if (targetW > 0 && targetH > 0) {
                return TileGridSpan(
                    colSpan = targetW.coerceIn(1, cols),
                    rowSpan = targetH.coerceIn(1, rows)
                )
            }
        }
        val estimatedCols = ceil((info.minWidth + 30.0) / 76.0).toInt().coerceIn(1, cols)
        val estimatedRows = ceil((info.minHeight + 30.0) / 88.0).toInt().coerceIn(1, rows)
        return TileGridSpan(
            colSpan = if (estimatedCols == 1 && estimatedRows == 1 && info.minWidth >= 110) 2.coerceAtMost(cols) else estimatedCols,
            rowSpan = estimatedRows
        )
    }

    fun requiresConfiguration(info: AppWidgetProviderInfo): Boolean {
        if (info.configure == null) return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            (info.widgetFeatures and AppWidgetProviderInfo.WIDGET_FEATURE_CONFIGURATION_OPTIONAL) == 0
        } else {
            true
        }
    }

    fun supportsReconfiguration(info: AppWidgetProviderInfo): Boolean {
        if (info.configure == null) return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            (info.widgetFeatures and AppWidgetProviderInfo.WIDGET_FEATURE_RECONFIGURABLE) != 0 ||
                requiresConfiguration(info)
        } else {
            true
        }
    }

    fun loadInstalledProviders(context: Context): List<InstalledWidgetProviderItem> {
        init(context)
        val mgr = appWidgetManager ?: return emptyList()
        val pm = context.packageManager
        val providers = runCatching { mgr.installedProviders }.getOrDefault(emptyList())
        return providers.mapNotNull { info ->
            val pkg = info.provider?.packageName ?: return@mapNotNull null
            val appName = runCatching {
                val appInfo = pm.getApplicationInfo(pkg, 0)
                pm.getApplicationLabel(appInfo).toString()
            }.getOrDefault(pkg)
            val widgetLabel = runCatching {
                info.loadLabel(pm).toString()
            }.getOrDefault(appName).ifBlank { appName }
            val defaultSpan = computeDefaultSpan(info)
            InstalledWidgetProviderItem(
                info = info,
                appName = appName,
                widgetLabel = widgetLabel,
                defaultSpan = defaultSpan,
                hasRequiredConfig = requiresConfiguration(info),
                hasAnyConfig = info.configure != null
            )
        }.sortedWith(compareBy({ it.appName.lowercase() }, { it.widgetLabel.lowercase() }))
    }

    fun registerBoundWidget(
        context: Context,
        appWidgetId: Int,
        info: AppWidgetProviderInfo,
        addToActive: Boolean = true
    ) {
        val appCtx = context.applicationContext
        init(appCtx)
        val pm = appCtx.packageManager
        val provider = info.provider ?: ComponentName(appCtx.packageName, "unknown")
        val appName = runCatching {
            val appInfo = pm.getApplicationInfo(provider.packageName, 0)
            pm.getApplicationLabel(appInfo).toString()
        }.getOrDefault(provider.packageName)
        val label = runCatching {
            info.loadLabel(pm).toString()
        }.getOrDefault(appName).ifBlank { appName }
        val span = computeDefaultSpan(info)

        val meta = BoundAppWidgetMeta(
            appWidgetId = appWidgetId,
            providerPackage = provider.packageName,
            providerClass = provider.className,
            label = label,
            appName = appName,
            defaultColSpan = span.colSpan,
            defaultRowSpan = span.rowSpan
        )
        val updatedMap = _boundWidgets.value.toMutableMap().apply {
            this[appWidgetId] = meta
        }.toMap()
        _boundWidgets.value = updatedMap
        savePersistedMeta(appCtx, updatedMap)

        val tileId = "${APP_WIDGET_TILE_PREFIX}$appWidgetId"
        PanelPreferences.setTileCellSpan(appCtx, tileId, span.colSpan, span.rowSpan)
        if (addToActive) {
            val currentSaved = PanelPreferences.getSavedActiveTileIds(appCtx) ?: emptyList()
            if (tileId !in currentSaved) {
                PanelPreferences.saveActiveTileIds(appCtx, currentSaved + tileId)
            }
        }

        scope.launch {
            runCatching {
                val dao = QuickPanelDatabase.getInstance(appCtx).tileDao()
                val existing = dao.getAllTilesOnce()
                val nextOrder = (existing.maxOfOrNull { it.orderIndex } ?: 40) + 1
                dao.insert(
                    TileEntity(
                        tileId = tileId,
                        label = label,
                        subtitle = appName,
                        categoryName = TileCategory.WIDGET.name,
                        orderIndex = nextOrder,
                        isVisible = addToActive,
                        isQqsFavorite = false,
                        isExternal = false,
                        packageName = null,
                        serviceClassName = null,
                        settingsAction = null
                    )
                )
            }.onFailure {
                Log.w(TAG, "Failed to insert app widget tile $tileId: ${it.message}")
            }
        }
    }

    fun deleteWidgetTile(context: Context, appWidgetId: Int) {
        val appCtx = context.applicationContext
        init(appCtx)
        val tileId = "${APP_WIDGET_TILE_PREFIX}$appWidgetId"
        val updatedMap = _boundWidgets.value.toMutableMap().apply {
            remove(appWidgetId)
        }.toMap()
        _boundWidgets.value = updatedMap
        savePersistedMeta(appCtx, updatedMap)

        PanelPreferences.setTileCellSpan(appCtx, tileId, 1, 1)
        PanelPreferences.setLargeTileCustomStyle(appCtx, tileId, null)
        PanelPreferences.setTileCornerStyle(appCtx, tileId, null)
        PanelPreferences.setTileInsideStyle(appCtx, tileId, null)

        val currentSaved = PanelPreferences.getSavedActiveTileIds(appCtx)
        if (currentSaved != null && tileId in currentSaved) {
            PanelPreferences.saveActiveTileIds(appCtx, currentSaved - tileId)
        }

        runCatching {
            appWidgetHost?.deleteAppWidgetId(appWidgetId)
        }

        scope.launch {
            runCatching {
                QuickPanelDatabase.getInstance(appCtx).tileDao().deleteById(tileId)
            }.onFailure {
                Log.w(TAG, "Failed to delete app widget tile $tileId: ${it.message}")
            }
        }
    }

    private fun loadPersistedMeta(context: Context) {
        runCatching {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val raw = prefs.getString(KEY_BOUND_META, null) ?: return
            val arr = JSONArray(raw)
            val map = LinkedHashMap<Int, BoundAppWidgetMeta>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optInt("id", -1)
                if (id < 0) continue
                map[id] = BoundAppWidgetMeta(
                    appWidgetId = id,
                    providerPackage = obj.optString("pkg", ""),
                    providerClass = obj.optString("cls", ""),
                    label = obj.optString("label", "Widget"),
                    appName = obj.optString("app", "App"),
                    defaultColSpan = obj.optInt("colSpan", 2).coerceAtLeast(1),
                    defaultRowSpan = obj.optInt("rowSpan", 1).coerceAtLeast(1)
                )
            }
            _boundWidgets.value = map.toMap()
        }
    }

    private fun savePersistedMeta(context: Context, map: Map<Int, BoundAppWidgetMeta>) {
        runCatching {
            val arr = JSONArray()
            map.values.forEach { meta ->
                val obj = JSONObject()
                obj.put("id", meta.appWidgetId)
                obj.put("pkg", meta.providerPackage)
                obj.put("cls", meta.providerClass)
                obj.put("label", meta.label)
                obj.put("app", meta.appName)
                obj.put("colSpan", meta.defaultColSpan)
                obj.put("rowSpan", meta.defaultRowSpan)
                arr.put(obj)
            }
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_BOUND_META, arr.toString())
                .apply()
        }
    }
}
