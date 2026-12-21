package com.example.ui.overlay

import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.PanelPreferences
import com.example.model.ExpandableRowComplicationConfig
import com.example.model.FolderCollapsedStyle
import com.example.model.FolderSpanCategory
import com.example.model.LargeTileCustomStyle
import com.example.model.QsTileModel
import com.example.model.TileCornerStyle
import com.example.model.TileState
import com.example.system.ComplicationDataHub
import com.example.ui.shape.QsShapeItem
import com.example.ui.shape.QsShapeManager
import com.example.ui.shape.insideShapeBorder
import com.example.ui.shape.panelTopRim
import com.example.ui.shape.panelTopRimBackground
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.tile.QsTileIconHelper

/**
 * Registers each folder tile's root-window anchor [Rect] so [ExpandableFolderFloatingOverlay]
 * can bloom directly out from the tapped tile without shifting any grid rows.
 */
val LocalRegisterFolderAnchor = staticCompositionLocalOf<(String, Rect) -> Unit> { { _, _ -> } }

private val FOLDER_FALLBACK_MINI_ICONS: List<ImageVector> = listOf(
    Icons.Default.Wifi,
    Icons.Default.Bluetooth,
    Icons.Default.FlashlightOn,
    Icons.Default.Notifications,
    Icons.Default.Apps
)

@Immutable
internal data class ResolvedQsTileShapesState(
    val enabledTileShapeId: String,
    val disabledTileShapeId: String,
    val tileCustomShapes: Map<String, String>,
    val tileCustomInactiveShapes: Map<String, String>,
    val replaceCustomXmlWithRoundedShape: Boolean,
    val globalActiveCornerDp: Float,
    val globalInactiveCornerDp: Float,
    val tileCornerStyles: Map<String, TileCornerStyle>,
    val allShapes: List<QsShapeItem>
) {
    fun resolveShapeId(
        tileId: String?,
        isActive: Boolean,
        perTileActiveShapeOverride: String? = null,
        perTileInactiveShapeOverride: String? = null
    ): String {
        val activeOverride = perTileActiveShapeOverride ?: tileId?.let { tileCustomShapes[it] }
        val inactiveOverride = perTileInactiveShapeOverride ?: tileId?.let { tileCustomInactiveShapes[it] }
        return resolvePerTileCustomShapeIdForState(
            isActive = isActive,
            perTileActiveShapeId = activeOverride,
            perTileInactiveShapeId = inactiveOverride,
            globalActiveShapeId = enabledTileShapeId,
            globalInactiveShapeId = disabledTileShapeId
        )
    }

    fun resolveShapeForTile(
        tileId: String?,
        isActive: Boolean,
        allowCustomXmlShape: Boolean,
        fallbackCornerDp: Float? = null,
        perTileActiveShapeOverride: String? = null,
        perTileInactiveShapeOverride: String? = null
    ): Shape {
        val cornerStyle = tileId?.let { tileCornerStyles[it] }
        val useRounded = resolveTileUsesRoundedShape(
            allowCustomShapeByAspect = allowCustomXmlShape,
            globalReplaceXmlWithRounded = replaceCustomXmlWithRoundedShape,
            perTileReplaceXmlWithRounded = cornerStyle?.replaceXmlWithRounded
        )
        if (useRounded) {
            val effectiveDp = resolveEffectiveTileCornerDp(
                isActive = isActive,
                perTileCornerStyle = cornerStyle,
                globalActiveCornerDp = if (cornerStyle == null && fallbackCornerDp != null) fallbackCornerDp else globalActiveCornerDp,
                globalInactiveCornerDp = if (cornerStyle == null && fallbackCornerDp != null) fallbackCornerDp else globalInactiveCornerDp
            )
            return RoundedCornerShape(effectiveDp.coerceIn(0f, PanelPreferences.MAX_TILE_CORNER_DP).dp)
        }
        val shapeId = resolveShapeId(
            tileId = tileId,
            isActive = isActive,
            perTileActiveShapeOverride = perTileActiveShapeOverride,
            perTileInactiveShapeOverride = perTileInactiveShapeOverride
        )
        return QsShapeManager.getComposeShape(shapeId)
    }
}

@Composable
internal fun rememberQsTileShapesState(): ResolvedQsTileShapesState {
    val effectiveScope = currentEffectiveTileStylingScope()
    val useQqsStyling = effectiveScope == TileStylingScope.QQS
    val useLandscapeQsStyling = effectiveScope == TileStylingScope.LANDSCAPE_QS
    val qqsGlobal by PanelPreferences.qqsGlobalTileSettings.collectAsState()
    val qsLandscapeLayout by PanelPreferences.qsLandscapeLayout.collectAsState()
    val landscapeGlobals = qsLandscapeLayout.globalSettings

    val qsEnabledTileShapeId by PanelPreferences.enabledTileShapeId.collectAsState()
    val qsDisabledTileShapeId by PanelPreferences.disabledTileShapeId.collectAsState()
    val qsTileCustomShapes by PanelPreferences.tileCustomShapes.collectAsState()
    val qsTileCustomInactiveShapes by PanelPreferences.tileCustomInactiveShapes.collectAsState()
    val qqsTileCustomShapes by PanelPreferences.qqsTileCustomShapes.collectAsState()
    val qqsTileCustomInactiveShapes by PanelPreferences.qqsTileCustomInactiveShapes.collectAsState()
    val qsReplaceCustomXmlWithRoundedShape by PanelPreferences.replaceCustomXmlWithRoundedShape.collectAsState()
    val qsGlobalActiveCornerDp by PanelPreferences.globalTileActiveCornerDp.collectAsState()
    val qsGlobalInactiveCornerDp by PanelPreferences.globalTileInactiveCornerDp.collectAsState()
    val qsTileCornerStyles by PanelPreferences.tileCornerStyles.collectAsState()
    val qqsTileCornerStyles by PanelPreferences.qqsTileCornerStyles.collectAsState()
    val allShapes by QsShapeManager.allShapes.collectAsState()

    return remember(
        useQqsStyling,
        useLandscapeQsStyling,
        qqsGlobal,
        qsLandscapeLayout,
        qsEnabledTileShapeId,
        qsDisabledTileShapeId,
        qsTileCustomShapes,
        qsTileCustomInactiveShapes,
        qqsTileCustomShapes,
        qqsTileCustomInactiveShapes,
        qsReplaceCustomXmlWithRoundedShape,
        qsGlobalActiveCornerDp,
        qsGlobalInactiveCornerDp,
        qsTileCornerStyles,
        qqsTileCornerStyles,
        allShapes
    ) {
        ResolvedQsTileShapesState(
            enabledTileShapeId = when {
                useQqsStyling -> qqsGlobal.enabledTileShapeId
                useLandscapeQsStyling -> landscapeGlobals.enabledTileShapeId
                else -> qsEnabledTileShapeId
            },
            disabledTileShapeId = when {
                useQqsStyling -> qqsGlobal.disabledTileShapeId
                useLandscapeQsStyling -> landscapeGlobals.disabledTileShapeId
                else -> qsDisabledTileShapeId
            },
            tileCustomShapes = when {
                useQqsStyling -> qqsTileCustomShapes
                useLandscapeQsStyling -> qsLandscapeLayout.tileCustomShapes
                else -> qsTileCustomShapes
            },
            tileCustomInactiveShapes = when {
                useQqsStyling -> qqsTileCustomInactiveShapes
                useLandscapeQsStyling -> qsLandscapeLayout.tileCustomInactiveShapes
                else -> qsTileCustomInactiveShapes
            },
            replaceCustomXmlWithRoundedShape = when {
                useQqsStyling -> qqsGlobal.replaceCustomXmlWithRoundedShape
                useLandscapeQsStyling -> landscapeGlobals.replaceCustomXmlWithRoundedShape
                else -> qsReplaceCustomXmlWithRoundedShape
            },
            globalActiveCornerDp = when {
                useQqsStyling -> qqsGlobal.activeCornerDp
                useLandscapeQsStyling -> landscapeGlobals.activeCornerDp
                else -> qsGlobalActiveCornerDp
            },
            globalInactiveCornerDp = when {
                useQqsStyling -> qqsGlobal.inactiveCornerDp
                useLandscapeQsStyling -> landscapeGlobals.inactiveCornerDp
                else -> qsGlobalInactiveCornerDp
            },
            tileCornerStyles = when {
                useQqsStyling -> qqsTileCornerStyles
                useLandscapeQsStyling -> qsLandscapeLayout.tileCornerStyles
                else -> qsTileCornerStyles
            },
            allShapes = allShapes
        )
    }
}

/**
 * Responsive collapsed folder tile rendered in-place inside the Quick Settings grid.
 *
 * Adapts to its current span (`1×1`, `Wide`, `1×2`, `2×2+`) using the per-span
 * [FolderCollapsedStyle] selected in the Comp Style sheet, supports QS shapes for
 * the 1×1 folder container and nested ON/OFF mini preview tiles, and opens
 * [ExpandableFolderFloatingOverlay] in place on tap without shifting any grid rows.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ExpandableRowHeaderCell(
    tile: QsTileModel,
    configOverride: ExpandableRowComplicationConfig? = null,
    isExpanded: Boolean,
    cornerDp: Float,
    accentColor: Color,
    inactiveTrackColor: Color,
    isInteractive: Boolean,
    largeTileStyle: LargeTileCustomStyle? = null,
    tileWidth: Dp,
    tileHeight: Dp,
    shapeWidth: Dp,
    shapeHeight: Dp,
    colSpan: Int = 2,
    rowSpan: Int = 1,
    allowCustomShape: Boolean = isTileXmlShapeAllowed(colSpan, rowSpan, hasCustomRowHeight = false),
    perTileActiveShapeId: String? = null,
    perTileInactiveShapeId: String? = null,
    spanOverride: FolderSpanCategory? = null,
    allTiles: List<QsTileModel> = LocalAllQsTiles.current,
    dragHoldProgress: Float = 0f,
    dragHoldTileLabel: String? = null,
    onToggleExpand: () -> Unit = {},
    onLongClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val snapshot by ComplicationDataHub.snapshot.collectAsState()
    val config = configOverride ?: snapshot.expandableRowFor(tile.id)
    val isDark = LocalIsDarkTheme.current
    val view = LocalView.current
    val registerAnchor = LocalRegisterFolderAnchor.current
    val qsShapesState = rememberQsTileShapesState()

    val effectiveSpan = spanOverride ?: FolderSpanCategory.fromSpan(colSpan, rowSpan)
    val resolvedStyle = remember(config.stylesBySpan, effectiveSpan) {
        config.styleForSpan(effectiveSpan)
    }

    val tileById = remember(allTiles) { allTiles.associateBy { it.id } }
    val assignedTiles = remember(config.sanitizedItemIds, tileById) {
        config.sanitizedItemIds.mapNotNull { tileById[it] }
    }

    val compElements = remember(largeTileStyle) {
        resolveComplicationElementsConfig(largeTileStyle, null)
    }
    val s = compElements.innerScale
    val palette = rememberComplicationWidgetPalette(
        accentColor = accentColor,
        inactiveTrackColor = inactiveTrackColor,
        largeTileStyle = largeTileStyle,
        isDark = isDark,
        isActive = isExpanded
    )

    val outerCornerDp = cornerDp.coerceIn(12f, PanelPreferences.MAX_TILE_CORNER_DP).dp
    val canUseFolderXmlShape = allowCustomShape && isTileXmlShapeAllowed(colSpan, rowSpan, hasCustomRowHeight = false)
    val headerShape = remember(qsShapesState, tile.id, isExpanded, canUseFolderXmlShape, outerCornerDp, perTileActiveShapeId, perTileInactiveShapeId) {
        if (canUseFolderXmlShape) {
            qsShapesState.resolveShapeForTile(
                tileId = tile.id,
                isActive = isExpanded,
                allowCustomXmlShape = true,
                fallbackCornerDp = outerCornerDp.value,
                perTileActiveShapeOverride = perTileActiveShapeId,
                perTileInactiveShapeOverride = perTileInactiveShapeId
            )
        } else {
            RoundedCornerShape(outerCornerDp)
        }
    }

    val chevronRotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 420f),
        label = "expandableChevronRotation"
    )
    val originAlpha by animateFloatAsState(
        targetValue = if (isExpanded && isInteractive) 0.35f else 1f,
        animationSpec = tween(160),
        label = "expandableOriginAlpha"
    )
    val originScale by animateFloatAsState(
        targetValue = if (isExpanded && isInteractive) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.80f, stiffness = 420f),
        label = "expandableOriginScale"
    )
    val badgeBg by animateColorAsState(
        targetValue = if (isExpanded) palette.primaryFill else palette.iconContainerBg,
        animationSpec = tween(180),
        label = "expandableBadgeBg"
    )
    val badgeIconTint by animateColorAsState(
        targetValue = if (isExpanded) palette.onFillColor else palette.primaryFill,
        animationSpec = tween(180),
        label = "expandableBadgeTint"
    )

    val headerIcon = remember(config.headerIconId) {
        QsTileIconHelper.expandableRowIconVector(config.resolvedHeaderIcon)
    }
    val semanticText = "${config.resolvedLabel}, ${if (isExpanded) "open folder" else "folder"}, ${config.compactSubline}"
    val showSubtitleText = config.showItemCountSubtitle && compElements.showValue && config.itemCount > 0

    val isGreaterThan1x1 = colSpan > 1 || rowSpan > 1 || effectiveSpan != FolderSpanCategory.COMPACT
    ComplicationWidgetGridCellWrapper(
        tile = tile,
        fallbackLabel = config.resolvedLabel,
        subtitleOverride = if (config.showItemCountSubtitle) config.compactSubline else "",
        accentColor = accentColor,
        tileWidth = tileWidth,
        tileHeight = tileHeight,
        shapeWidth = shapeWidth,
        shapeHeight = shapeHeight,
        forceHideOutsideLabel = if (isGreaterThan1x1) false else resolvedStyle.hidesExternalLabel,
        modifier = modifier
    ) { cardW, cardH, _ ->
        val interactionSource = remember { MutableInteractionSource() }
        val clickMod = if (isInteractive) {
            Modifier.combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    runCatching { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
                    onToggleExpand()
                },
                onLongClick = {
                    runCatching { view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS) }
                    onLongClick()
                }
            )
        } else Modifier

        BoxWithConstraints(
            modifier = Modifier
                .size(width = cardW, height = cardH)
                .onGloballyPositioned { coords ->
                    if (coords.isAttached) {
                        registerAnchor(tile.id, coords.boundsInRoot())
                    }
                }
                .graphicsLayer {
                    alpha = originAlpha
                    scaleX = originScale
                    scaleY = originScale
                }
                .semantics { contentDescription = semanticText }
                .panelTopRim(enabled = palette.topRimEnabled, shape = headerShape, baseColor = palette.rimBaseColor)
                .let { m ->
                    when {
                        palette.containerOutlineBrush != null ->
                            m.insideShapeBorder(palette.containerOutlineWidth, palette.containerOutlineBrush, headerShape)
                        palette.containerOutlineColor != null ->
                            m.insideShapeBorder(palette.containerOutlineWidth, palette.containerOutlineColor, headerShape)
                        else -> m
                    }
                }
                .clip(headerShape)
                .let { m ->
                    if (palette.containerBrush != null) m.background(palette.containerBrush)
                    else m.background(palette.containerBg)
                }
                .panelTopRimBackground(enabled = palette.topRimEnabled, baseColor = palette.rimBaseColor)
                .then(clickMod)
                .testTag("expandable_row_header_${tile.id}"),
            contentAlignment = Alignment.Center
        ) {
            val boxMaxHeight = maxHeight
            when (resolvedStyle) {
                // ── 1×1 Compact Styles ──
                FolderCollapsedStyle.COMPACT_MINI_GRID_2X2 -> {
                    val gridCellSize = ((minOf(maxWidth, maxHeight) - 18.dp) / 2f).coerceIn(14.dp, 26.dp)
                    FolderMiniIconMatrix(
                        tiles = assignedTiles,
                        columns = 2,
                        rows = 2,
                        cellSize = gridCellSize,
                        gap = 3.dp,
                        palette = palette,
                        qsShapesState = qsShapesState,
                        modifier = Modifier.testTag("folder_style_render_${resolvedStyle.id}")
                    )
                }

                FolderCollapsedStyle.COMPACT_FOLDER_ICON -> {
                    val badgeSize = (minOf(maxWidth, maxHeight) * 0.58f * s).coerceIn(28.dp, 44.dp)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("folder_style_render_${resolvedStyle.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(badgeSize)
                                .clip(CircleShape)
                                .background(badgeBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = headerIcon,
                                contentDescription = null,
                                tint = badgeIconTint,
                                modifier = Modifier.size((badgeSize * 0.54f).coerceIn(15.dp, 24.dp))
                            )
                        }
                    }
                }

                // ── Wide (2×1, 3×1, 4×1) Styles ──
                FolderCollapsedStyle.WIDE_PREVIEW_TITLE_ARROW -> {
                    val miniCell = ((maxHeight - 20.dp) / 2f).coerceIn(13.dp, 20.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .testTag("folder_style_render_${resolvedStyle.id}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        if (compElements.showIcon) {
                            FolderMiniIconMatrix(
                                tiles = assignedTiles,
                                columns = 2,
                                rows = 2,
                                cellSize = miniCell,
                                gap = 2.5.dp,
                                palette = palette,
                                qsShapesState = qsShapesState
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.Center
                        ) {
                            if (compElements.showTitle) {
                                Text(
                                    text = config.resolvedLabel,
                                    color = palette.titleColor,
                                    fontSize = (13f * s).coerceIn(11f, 16.5f).sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (showSubtitleText && boxMaxHeight >= 46.dp) {
                                Text(
                                    text = config.compactSubline,
                                    color = palette.subtitleColor,
                                    fontSize = (10.5f * s).coerceIn(9.5f, 13f).sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (config.showExpandChevron) {
                            FolderMiniChevronPill(
                                isExpanded = isExpanded,
                                rotation = chevronRotation,
                                palette = palette,
                                size = 26.dp,
                                iconSize = 17.dp
                            )
                        }
                    }
                }

                FolderCollapsedStyle.WIDE_TITLE_ARROW -> {
                    val iconBadgeSize = (maxHeight * 0.56f * s).coerceIn(26.dp, 38.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                            .testTag("folder_style_render_${resolvedStyle.id}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (compElements.showIcon) {
                            Box(
                                modifier = Modifier
                                    .size(iconBadgeSize)
                                    .clip(CircleShape)
                                    .background(badgeBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = headerIcon,
                                    contentDescription = null,
                                    tint = badgeIconTint,
                                    modifier = Modifier.size((iconBadgeSize * 0.52f).coerceIn(14.dp, 21.dp))
                                )
                            }
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.Center
                        ) {
                            if (compElements.showTitle) {
                                Text(
                                    text = config.resolvedLabel,
                                    color = palette.titleColor,
                                    fontSize = (13.5f * s).coerceIn(11f, 17f).sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (showSubtitleText && boxMaxHeight >= 46.dp) {
                                Text(
                                    text = config.compactSubline,
                                    color = palette.subtitleColor,
                                    fontSize = (10.5f * s).coerceIn(9.5f, 13f).sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (config.showExpandChevron) {
                            FolderMiniChevronPill(
                                isExpanded = isExpanded,
                                rotation = chevronRotation,
                                palette = palette,
                                size = 26.dp,
                                iconSize = 17.dp
                            )
                        }
                    }
                }

                FolderCollapsedStyle.WIDE_ICON_STRIP_ARROW -> {
                    val maxIcons = if (maxWidth >= 220.dp) 5 else 4
                    val iconCell = (maxHeight * 0.54f).coerceIn(22.dp, 34.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .testTag("folder_style_render_${resolvedStyle.id}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            for (idx in 0 until maxIcons) {
                                val child = assignedTiles.getOrNull(idx)
                                FolderMiniTileBadge(
                                    tile = child,
                                    fallbackIndex = idx,
                                    size = iconCell,
                                    palette = palette,
                                    qsShapesState = qsShapesState
                                )
                            }
                        }
                        if (config.showExpandChevron) {
                            FolderMiniChevronPill(
                                isExpanded = isExpanded,
                                rotation = chevronRotation,
                                palette = palette,
                                size = 26.dp,
                                iconSize = 17.dp
                            )
                        }
                    }
                }

                // ── Vertical (1×2, 1×3+) Styles ──
                FolderCollapsedStyle.VERTICAL_STACKED_ICONS_ARROW -> {
                    val iconCount = if (maxHeight >= 156.dp) 3 else 2
                    val iconCell = (minOf(maxWidth - 18.dp, (maxHeight - 44.dp) / iconCount)).coerceIn(20.dp, 32.dp)
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 6.dp, vertical = 8.dp)
                            .testTag("folder_style_render_${resolvedStyle.id}"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            for (idx in 0 until iconCount) {
                                FolderMiniTileBadge(
                                    tile = assignedTiles.getOrNull(idx),
                                    fallbackIndex = idx,
                                    size = iconCell,
                                    palette = palette,
                                    qsShapesState = qsShapesState
                                )
                            }
                        }
                        if (config.showExpandChevron) {
                            FolderMiniChevronPill(
                                isExpanded = isExpanded,
                                rotation = chevronRotation,
                                palette = palette,
                                size = 22.dp,
                                iconSize = 14.dp
                            )
                        }
                    }
                }

                FolderCollapsedStyle.VERTICAL_GRID_2X2_ARROW -> {
                    val cellSize = ((maxWidth - 18.dp) / 2f).coerceIn(16.dp, 26.dp)
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 6.dp, vertical = 10.dp)
                            .testTag("folder_style_render_${resolvedStyle.id}"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        FolderMiniIconMatrix(
                            tiles = assignedTiles,
                            columns = 2,
                            rows = 2,
                            cellSize = cellSize,
                            gap = 4.dp,
                            palette = palette,
                            qsShapesState = qsShapesState
                        )
                        if (config.showExpandChevron) {
                            FolderMiniChevronPill(
                                isExpanded = isExpanded,
                                rotation = chevronRotation,
                                palette = palette,
                                size = 24.dp,
                                iconSize = 16.dp
                            )
                        }
                    }
                }

                FolderCollapsedStyle.VERTICAL_GRID_2X2_TITLE -> {
                    val cellSize = ((maxWidth - 18.dp) / 2f).coerceIn(15.dp, 24.dp)
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 6.dp, vertical = 8.dp)
                            .testTag("folder_style_render_${resolvedStyle.id}"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        FolderMiniIconMatrix(
                            tiles = assignedTiles,
                            columns = 2,
                            rows = 2,
                            cellSize = cellSize,
                            gap = 3.5.dp,
                            palette = palette,
                            qsShapesState = qsShapesState
                        )
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            if (compElements.showTitle) {
                                Text(
                                    text = config.resolvedLabel,
                                    color = palette.titleColor,
                                    fontSize = (10.5f * s).coerceIn(9.5f, 12.5f).sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                            }
                            if (showSubtitleText) {
                                Text(
                                    text = config.compactSubline,
                                    color = palette.subtitleColor,
                                    fontSize = 9.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // ── Large (2×2+) Preview-Only Styles ──
                FolderCollapsedStyle.LARGE_PREVIEW_ONLY -> {
                    val gridCols = if (assignedTiles.size > 4) 3 else 2
                    val gridArea = minOf(maxWidth - 22.dp, maxHeight - 22.dp)
                    val gap = if (gridCols == 3) 6.dp else 9.dp
                    val cellSize = ((gridArea - gap * (gridCols - 1)) / gridCols).coerceIn(18.dp, 50.dp)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(10.dp)
                            .testTag("folder_style_render_${resolvedStyle.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        FolderMiniIconMatrix(
                            tiles = assignedTiles,
                            columns = gridCols,
                            rows = gridCols,
                            cellSize = cellSize,
                            gap = gap,
                            palette = palette,
                            qsShapesState = qsShapesState
                        )
                        if (config.showExpandChevron) {
                            FolderMiniChevronPill(
                                isExpanded = isExpanded,
                                rotation = chevronRotation,
                                palette = palette,
                                size = 22.dp,
                                iconSize = 14.dp,
                                modifier = Modifier.align(Alignment.BottomEnd)
                            )
                        }
                    }
                }

                FolderCollapsedStyle.LARGE_PREVIEW_2X2 -> {
                    val gridArea = minOf(maxWidth - 20.dp, maxHeight - 20.dp)
                    val gap = 9.dp
                    val cellSize = ((gridArea - gap) / 2f).coerceIn(22.dp, 52.dp)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(10.dp)
                            .testTag("folder_style_render_${resolvedStyle.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        FolderMiniIconMatrix(
                            tiles = assignedTiles,
                            columns = 2,
                            rows = 2,
                            cellSize = cellSize,
                            gap = gap,
                            palette = palette,
                            qsShapesState = qsShapesState
                        )
                        if (config.showExpandChevron) {
                            FolderMiniChevronPill(
                                isExpanded = isExpanded,
                                rotation = chevronRotation,
                                palette = palette,
                                size = 22.dp,
                                iconSize = 14.dp,
                                modifier = Modifier.align(Alignment.BottomEnd)
                            )
                        }
                    }
                }

                FolderCollapsedStyle.LARGE_PREVIEW_3X3 -> {
                    val gridArea = minOf(maxWidth - 20.dp, maxHeight - 20.dp)
                    val gap = 5.5.dp
                    val cellSize = ((gridArea - gap * 2f) / 3f).coerceIn(16.dp, 34.dp)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(10.dp)
                            .testTag("folder_style_render_${resolvedStyle.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        FolderMiniIconMatrix(
                            tiles = assignedTiles,
                            columns = 3,
                            rows = 3,
                            cellSize = cellSize,
                            gap = gap,
                            palette = palette,
                            qsShapesState = qsShapesState
                        )
                        if (config.showExpandChevron) {
                            FolderMiniChevronPill(
                                isExpanded = isExpanded,
                                rotation = chevronRotation,
                                palette = palette,
                                size = 20.dp,
                                iconSize = 13.dp,
                                modifier = Modifier.align(Alignment.BottomEnd)
                            )
                        }
                    }
                }

                FolderCollapsedStyle.LARGE_PREVIEW_SQUIRCLE -> {
                    val gridCols = if (assignedTiles.size > 4) 3 else 2
                    val gridArea = minOf(maxWidth - 20.dp, maxHeight - 20.dp)
                    val gap = if (gridCols == 3) 6.dp else 8.dp
                    val cellSize = ((gridArea - gap * (gridCols - 1)) / gridCols).coerceIn(18.dp, 50.dp)
                    val tileBadgeShape = RoundedCornerShape((cellSize.value * 0.28f).coerceIn(6f, 14f).dp)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(10.dp)
                            .testTag("folder_style_render_${resolvedStyle.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        FolderMiniIconMatrix(
                            tiles = assignedTiles,
                            columns = gridCols,
                            rows = gridCols,
                            cellSize = cellSize,
                            gap = gap,
                            palette = palette,
                            badgeShapeOverride = tileBadgeShape,
                            qsShapesState = qsShapesState
                        )
                        if (config.showExpandChevron) {
                            FolderMiniChevronPill(
                                isExpanded = isExpanded,
                                rotation = chevronRotation,
                                palette = palette,
                                size = 22.dp,
                                iconSize = 14.dp,
                                modifier = Modifier.align(Alignment.BottomEnd)
                            )
                        }
                    }
                }

                FolderCollapsedStyle.LARGE_PREVIEW_SPOTLIGHT -> {
                    val contentW = (maxWidth - 28.dp).coerceAtLeast(64.dp)
                    val contentH = (maxHeight - 20.dp).coerceAtLeast(56.dp)
                    val heroTile = assignedTiles.getOrNull(0)
                    val heroActive = heroTile?.state == TileState.ACTIVE
                    val heroBg = when {
                        heroTile == null -> palette.iconContainerBg.copy(alpha = 0.65f)
                        heroActive -> palette.primaryFill
                        else -> palette.iconContainerBg
                    }
                    val heroTint = when {
                        heroTile == null -> palette.subtitleColor.copy(alpha = 0.78f)
                        heroActive -> palette.onFillColor
                        else -> palette.titleColor.copy(alpha = 0.90f)
                    }
                    val heroIcon = if (heroTile != null) {
                        QsTileIconHelper.getTileImageVector(heroTile)
                    } else {
                        FOLDER_FALLBACK_MINI_ICONS[0]
                    }
                    val clusterTiles = if (assignedTiles.size > 1) assignedTiles.drop(1) else emptyList()
                    val miniGap = 5.dp
                    val miniCell = ((minOf(contentW * 0.48f, contentH) - miniGap) / 2f).coerceIn(14.dp, 28.dp)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(10.dp)
                            .testTag("folder_style_render_${resolvedStyle.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(heroBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = heroIcon,
                                    contentDescription = null,
                                    tint = heroTint,
                                    modifier = Modifier.size((minOf(contentW * 0.46f, contentH) * 0.42f).coerceIn(18.dp, 30.dp))
                                )
                            }
                            FolderMiniIconMatrix(
                                tiles = clusterTiles,
                                columns = 2,
                                rows = 2,
                                cellSize = miniCell,
                                gap = miniGap,
                                palette = palette,
                                qsShapesState = qsShapesState
                            )
                        }
                        if (config.showExpandChevron) {
                            FolderMiniChevronPill(
                                isExpanded = isExpanded,
                                rotation = chevronRotation,
                                palette = palette,
                                size = 20.dp,
                                iconSize = 13.dp,
                                modifier = Modifier.align(Alignment.BottomEnd)
                            )
                        }
                    }
                }

                FolderCollapsedStyle.LARGE_PREVIEW_PILL_STACK -> {
                    val topRowH = ((maxHeight - 28.dp) * 0.44f).coerceIn(24.dp, 42.dp)
                    val bottomCircle = ((maxWidth - 36.dp) / 3f).coerceIn(18.dp, 34.dp)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(10.dp)
                            .testTag("folder_style_render_${resolvedStyle.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                for (idx in 0..1) {
                                    val child = assignedTiles.getOrNull(idx)
                                    val isActive = child?.state == TileState.ACTIVE
                                    val pillBg = when {
                                        child == null -> palette.iconContainerBg.copy(alpha = 0.55f)
                                        isActive -> palette.primaryFill
                                        else -> palette.iconContainerBg
                                    }
                                    val pillTint = when {
                                        child == null -> palette.subtitleColor.copy(alpha = 0.72f)
                                        isActive -> palette.onFillColor
                                        else -> palette.titleColor.copy(alpha = 0.88f)
                                    }
                                    val iconVec = if (child != null) {
                                        QsTileIconHelper.getTileImageVector(child)
                                    } else {
                                        FOLDER_FALLBACK_MINI_ICONS[idx % FOLDER_FALLBACK_MINI_ICONS.size]
                                    }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(topRowH)
                                            .clip(CircleShape)
                                            .background(pillBg),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = iconVec,
                                            contentDescription = null,
                                            tint = pillTint,
                                            modifier = Modifier.size((topRowH * 0.52f).coerceIn(14.dp, 22.dp))
                                        )
                                    }
                                }
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                for (idx in 2..4) {
                                    FolderMiniTileBadge(
                                        tile = assignedTiles.getOrNull(idx),
                                        fallbackIndex = idx,
                                        size = bottomCircle,
                                        palette = palette,
                                        qsShapesState = qsShapesState
                                    )
                                }
                            }
                        }
                        if (config.showExpandChevron) {
                            FolderMiniChevronPill(
                                isExpanded = isExpanded,
                                rotation = chevronRotation,
                                palette = palette,
                                size = 20.dp,
                                iconSize = 13.dp,
                                modifier = Modifier.align(Alignment.BottomEnd)
                            )
                        }
                    }
                }
            }

            // Visual feedback overlay for edit-mode 2-second drag-and-hold adding into folder
            val clampedHold = dragHoldProgress.coerceIn(0f, 1f)
            if (clampedHold > 0.001f) {
                val scheme = MaterialTheme.colorScheme
                val ringColor = palette.primaryFill
                val isCompactHold = minOf(maxWidth, maxHeight) < 92.dp
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(headerShape)
                        .background(scheme.surface.copy(alpha = 0.78f))
                        .border(
                            width = 2.5.dp,
                            color = ringColor,
                            shape = headerShape
                        )
                        .testTag("expandable_row_drag_hold_overlay_${tile.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(if (isCompactHold) 2.dp else 4.dp),
                        modifier = Modifier.padding(4.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(if (isCompactHold) 28.dp else 40.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val strokeW = (if (isCompactHold) 3.dp else 4.dp).toPx()
                                val inset = strokeW / 2f
                                val arcSize = Size(size.width - strokeW, size.height - strokeW)
                                drawArc(
                                    color = ringColor.copy(alpha = 0.22f),
                                    startAngle = -90f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    topLeft = Offset(inset, inset),
                                    size = arcSize,
                                    style = Stroke(width = strokeW, cap = StrokeCap.Round)
                                )
                                drawArc(
                                    color = ringColor,
                                    startAngle = -90f,
                                    sweepAngle = 360f * clampedHold,
                                    useCenter = false,
                                    topLeft = Offset(inset, inset),
                                    size = arcSize,
                                    style = Stroke(width = strokeW, cap = StrokeCap.Round)
                                )
                            }
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Hold to add tile to folder",
                                tint = ringColor,
                                modifier = Modifier.size(if (isCompactHold) 14.dp else 18.dp)
                            )
                        }
                        if (!isCompactHold || !dragHoldTileLabel.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(percent = 50),
                                color = ringColor
                            ) {
                                Text(
                                    text = dragHoldTileLabel?.takeIf { it.isNotBlank() }?.let { "Add • $it" } ?: "Hold to add",
                                    fontSize = if (isCompactHold) 8.sp else 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.onFillColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false)),
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FolderMiniIconMatrix(
    tiles: List<QsTileModel>,
    columns: Int,
    rows: Int,
    cellSize: Dp,
    gap: Dp,
    palette: ComplicationWidgetPalette,
    badgeShapeOverride: Shape? = null,
    qsShapesState: ResolvedQsTileShapesState? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(gap),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        for (row in 0 until rows) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(gap),
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (col in 0 until columns) {
                    val index = row * columns + col
                    val child = tiles.getOrNull(index)
                    val showFallback = tiles.isEmpty() && index < 4
                    if (child != null || showFallback) {
                        FolderMiniTileBadge(
                            tile = child,
                            fallbackIndex = index,
                            size = cellSize,
                            palette = palette,
                            shapeOverride = badgeShapeOverride,
                            qsShapesState = qsShapesState
                        )
                    } else {
                        val emptyShape = badgeShapeOverride
                            ?: qsShapesState?.resolveShapeForTile(
                                tileId = null,
                                isActive = false,
                                allowCustomXmlShape = true
                            )
                            ?: CircleShape
                        Box(
                            modifier = Modifier
                                .size(cellSize)
                                .clip(emptyShape)
                                .background(palette.trackFill.copy(alpha = 0.28f))
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FolderMiniTileBadge(
    tile: QsTileModel?,
    fallbackIndex: Int,
    size: Dp,
    palette: ComplicationWidgetPalette,
    shapeOverride: Shape? = null,
    qsShapesState: ResolvedQsTileShapesState? = null
) {
    val isActive = tile?.state == TileState.ACTIVE
    val resolvedShape = shapeOverride
        ?: qsShapesState?.resolveShapeForTile(
            tileId = tile?.id,
            isActive = isActive,
            allowCustomXmlShape = true
        )
        ?: CircleShape
    val bgColor = when {
        tile == null -> palette.iconContainerBg.copy(alpha = 0.55f)
        isActive -> palette.primaryFill
        else -> palette.iconContainerBg
    }
    val tintColor = when {
        tile == null -> palette.subtitleColor.copy(alpha = 0.72f)
        isActive -> palette.onFillColor
        else -> palette.titleColor.copy(alpha = 0.88f)
    }
    val iconSize = (size * 0.56f).coerceIn(9.dp, 22.dp)
    Box(
        modifier = Modifier
            .size(size)
            .clip(resolvedShape)
            .background(bgColor),
        contentAlignment = Alignment.Center
    ) {
        val iconVector = if (tile != null) {
            QsTileIconHelper.getTileImageVector(tile)
        } else {
            FOLDER_FALLBACK_MINI_ICONS[fallbackIndex % FOLDER_FALLBACK_MINI_ICONS.size]
        }
        Icon(
            imageVector = iconVector,
            contentDescription = null,
            tint = tintColor,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
private fun FolderMiniChevronPill(
    isExpanded: Boolean,
    rotation: Float,
    palette: ComplicationWidgetPalette,
    size: Dp,
    iconSize: Dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(
                if (isExpanded) palette.primaryFill.copy(alpha = 0.22f)
                else palette.trackFill.copy(alpha = 0.78f)
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Default.KeyboardArrowDown,
            contentDescription = if (isExpanded) "Close folder" else "Open folder",
            tint = if (isExpanded) palette.primaryFill else palette.subtitleColor,
            modifier = Modifier
                .size(iconSize)
                .rotate(rotation)
        )
    }
}
