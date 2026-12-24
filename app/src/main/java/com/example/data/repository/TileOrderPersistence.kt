package com.example.data.repository

import android.content.Context
import android.util.Log
import com.example.data.PanelPreferences
import com.example.data.local.QuickPanelDatabase
import com.example.data.local.TileEntity
import com.example.model.QsTileModel
import com.example.model.TileCategory
import com.example.model.isComplicationInstanceId
import com.example.system.ComplicationDataHub
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Serialized, non-cancellable persistence for QS tile order and visibility.
 *
 * Ensures FIFO write ordering via [writeMutex], avoids cancellation when the panel closes
 * immediately after pressing Done, reconciles any previously-visible Room rows omitted from
 * [activeTiles] to `isVisible = false`, and deletes orphaned spawned multi-instance
 * complications no longer referenced by Portrait QS, QQS, 2x1 row, or Landscape QS.
 */
object TileOrderPersistence {
    private const val TAG = "TileOrderPersistence"
    private val persistenceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val writeMutex = Mutex()

    fun normalizeTileId(tile: QsTileModel): String {
        val isExt = tile.isExternal ||
            tile.category == TileCategory.THIRD_PARTY ||
            tile.category == TileCategory.EXTERNAL ||
            tile.id.contains("/")
        val pkg = tile.packageName ?: if (tile.id.contains("/")) tile.id.substringBefore('/') else null
        val cls = tile.serviceClassName ?: if (tile.id.contains("/")) tile.id.substringAfter('/') else null
        return if (isExt && pkg != null && cls != null) "$pkg/$cls" else tile.id
    }

    fun enqueue(
        context: Context,
        activeTiles: List<QsTileModel>,
        inactiveTiles: List<QsTileModel>
    ): Job {
        val appContext = context.applicationContext
        val activeSnapshot = activeTiles.toList()
        val inactiveSnapshot = inactiveTiles.toList()
        return persistenceScope.launch {
            persistNow(appContext, activeSnapshot, inactiveSnapshot)
        }
    }

    suspend fun persistNow(
        context: Context,
        activeTiles: List<QsTileModel>,
        inactiveTiles: List<QsTileModel>
    ) {
        val appContext = context.applicationContext
        withContext(Dispatchers.IO + NonCancellable) {
            writeMutex.withLock {
                try {
                    val db = QuickPanelDatabase.getInstance(appContext)
                    val repo = TileRepository(db.tileDao())
                    val entities = mutableListOf<TileEntity>()
                    var order = 0
                    val activeTileIds = LinkedHashSet<String>(activeTiles.size)
                    val handledTileIds = HashSet<String>(activeTiles.size + inactiveTiles.size)

                    for (tile in activeTiles) {
                        val isExt = tile.isExternal ||
                            tile.category == TileCategory.THIRD_PARTY ||
                            tile.category == TileCategory.EXTERNAL ||
                            tile.id.contains("/")
                        val pkg = tile.packageName ?: if (tile.id.contains("/")) tile.id.substringBefore('/') else null
                        val cls = tile.serviceClassName ?: if (tile.id.contains("/")) tile.id.substringAfter('/') else null
                        val compId = if (isExt && pkg != null && cls != null) "$pkg/$cls" else tile.id
                        if (!activeTileIds.add(compId)) continue
                        handledTileIds.add(compId)

                        entities.add(
                            TileEntity(
                                tileId = compId,
                                label = tile.label,
                                subtitle = tile.subtitle,
                                categoryName = if (isExt) TileCategory.THIRD_PARTY.name else tile.category.name,
                                orderIndex = order++,
                                isVisible = true,
                                isQqsFavorite = tile.isQqsFavorite,
                                isExternal = isExt,
                                packageName = pkg,
                                serviceClassName = cls,
                                settingsAction = tile.settingsAction
                            )
                        )
                    }

                    val crossModeReferencedIds = buildSet {
                        PanelPreferences.qqsCustomTileIds.value.forEach { add(it) }
                        PanelPreferences.qqs2x1ComplicationIds.value.forEach { add(it) }
                        PanelPreferences.qsLandscapeLayout.value.activeTileIds.forEach { add(it) }
                    }

                    val orphanedInstanceIds = LinkedHashSet<String>()

                    for (tile in inactiveTiles) {
                        val isExt = tile.isExternal ||
                            tile.category == TileCategory.THIRD_PARTY ||
                            tile.category == TileCategory.EXTERNAL ||
                            tile.id.contains("/")
                        val pkg = tile.packageName ?: if (tile.id.contains("/")) tile.id.substringBefore('/') else null
                        val cls = tile.serviceClassName ?: if (tile.id.contains("/")) tile.id.substringAfter('/') else null
                        val compId = if (isExt && pkg != null && cls != null) "$pkg/$cls" else tile.id
                        if (!handledTileIds.add(compId)) continue

                        if (isComplicationInstanceId(compId) && compId !in crossModeReferencedIds) {
                            orphanedInstanceIds.add(compId)
                            continue
                        }

                        entities.add(
                            TileEntity(
                                tileId = compId,
                                label = tile.label,
                                subtitle = tile.subtitle,
                                categoryName = if (isExt) TileCategory.THIRD_PARTY.name else tile.category.name,
                                orderIndex = order++,
                                isVisible = false,
                                isQqsFavorite = tile.isQqsFavorite,
                                isExternal = isExt,
                                packageName = pkg,
                                serviceClassName = cls,
                                settingsAction = tile.settingsAction
                            )
                        )
                    }

                    // Reconcile against existing Room rows so removed tiles can never remain isVisible = true
                    val existingEntities = repo.getAllTilesOnce()
                    for (existing in existingEntities) {
                        if (existing.tileId in handledTileIds) continue
                        if (isComplicationInstanceId(existing.tileId) && existing.tileId !in crossModeReferencedIds) {
                            orphanedInstanceIds.add(existing.tileId)
                        } else if (existing.isVisible) {
                            entities.add(
                                existing.copy(
                                    isVisible = false,
                                    orderIndex = order++
                                )
                            )
                        }
                    }

                    if (entities.isNotEmpty()) {
                        repo.insertAll(entities)
                    }
                    for (orphanId in orphanedInstanceIds) {
                        ComplicationDataHub.deleteComplicationInstanceData(orphanId)
                        PanelPreferences.resetTileStylingOptions(appContext, orphanId)
                        PanelPreferences.resetQqsTileStylingOptions(appContext, orphanId)
                        PanelPreferences.resetQsLandscapeTileStylingOptions(appContext, orphanId)
                        repo.deleteById(orphanId)
                    }

                    PanelPreferences.saveActiveTileIds(appContext, activeTileIds.toList())
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to persist tile order and visibility: ${e.message}", e)
                }
            }
        }
    }
}
