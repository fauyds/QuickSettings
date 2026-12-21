package com.example.ui.overlay

import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDp
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.data.PanelPreferences
import com.example.model.ExpandableRowComplicationConfig
import com.example.model.ExpandableRowLayoutMode
import com.example.model.QsTileModel
import com.example.model.TileState
import com.example.model.isExpandableRowComplicationId
import com.example.system.ComplicationDataHub
import com.example.system.ExternalTileIcon
import com.example.ui.shape.insideShapeBorder
import com.example.ui.shape.panelTopRim
import com.example.ui.shape.panelTopRimBackground
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.tile.QsTileIconHelper
import kotlin.math.roundToInt

/**
 * Computed anchored placement and transform origin for the floating folder overlay card,
 * strictly clamped inside the Quick Settings panel bounds.
 */
data class FolderCardPlacement(
    val offsetX: Int,
    val offsetY: Int,
    val transformOrigin: TransformOrigin
)

/**
 * Computes the clamped top-left offset and expansion [TransformOrigin] for a floating folder
 * card anchored to [anchorLocalRect] inside a panel of size ([panelWidthPx], [panelHeightPx]).
 */
fun computeClampedFolderCardPlacement(
    panelWidthPx: Float,
    panelHeightPx: Float,
    cardWidthPx: Float,
    cardHeightPx: Float,
    anchorLocalRect: Rect?,
    horizontalMarginPx: Float,
    topMarginPx: Float,
    bottomMarginPx: Float
): FolderCardPlacement {
    val safeCardW = cardWidthPx.coerceAtLeast(1f)
    val safeCardH = cardHeightPx.coerceAtLeast(1f)
    val maxX = (panelWidthPx - safeCardW - horizontalMarginPx).coerceAtLeast(horizontalMarginPx)
    val maxY = (panelHeightPx - safeCardH - bottomMarginPx).coerceAtLeast(topMarginPx)

    if (anchorLocalRect == null || anchorLocalRect.width <= 0f || anchorLocalRect.height <= 0f) {
        val centeredX = ((panelWidthPx - safeCardW) / 2f).coerceIn(horizontalMarginPx, maxX)
        val centeredY = ((panelHeightPx - safeCardH) / 2f).coerceIn(topMarginPx, maxY)
        return FolderCardPlacement(
            offsetX = centeredX.roundToInt(),
            offsetY = centeredY.roundToInt(),
            transformOrigin = TransformOrigin.Center
        )
    }

    val anchorCenterX = anchorLocalRect.center.x
    val anchorCenterY = anchorLocalRect.center.y
    val clampedX = (anchorCenterX - safeCardW / 2f).coerceIn(horizontalMarginPx, maxX)
    val clampedY = (anchorCenterY - safeCardH / 2f).coerceIn(topMarginPx, maxY)

    val pivotX = ((anchorCenterX - clampedX) / safeCardW).coerceIn(0.10f, 0.90f)
    val pivotY = ((anchorCenterY - clampedY) / safeCardH).coerceIn(0.10f, 0.90f)

    return FolderCardPlacement(
        offsetX = clampedX.roundToInt(),
        offsetY = clampedY.roundToInt(),
        transformOrigin = TransformOrigin(pivotX, pivotY)
    )
}

/**
 * Resolves a clean 2–4 column count for the Pixel Launcher-style circular tile grid inside
 * the floating folder card.
 */
fun resolveFolderGridColumns(
    config: ExpandableRowComplicationConfig,
    itemCount: Int
): Int {
    if (itemCount <= 0) return 3
    return when (config.layoutMode) {
        ExpandableRowLayoutMode.ROW -> 1
        ExpandableRowLayoutMode.GRID -> {
            val preferred = config.safeGridColumns.coerceIn(2, 4)
            if (itemCount in 1..3 && preferred == 4) 3 else preferred
        }
    }
}

/**
 * Pixel Launcher-style floating folder overlay rendered above the Quick Settings panel.
 *
 * - Never shifts, pushes, or reflows the underlying QS grid rows.
 * - Opens with a smooth scale + fade + animated corner radius bloom directly out from the
 *   tapped folder tile's coordinates, clamped safely inside the QS panel bounds.
 * - Dims the background with a translucent scrim that immediately collapses the folder on tap.
 * - Renders uniform circular QS icon tiles with labels underneath, plus the folder name
 *   centered at the bottom inside the card.
 */
@Composable
fun ExpandableFolderFloatingOverlay(
    activeFolderId: String?,
    allTiles: List<QsTileModel>,
    anchorBoundsMap: Map<String, Rect>,
    onDismiss: () -> Unit,
    onNestedTileClick: (QsTileModel) -> Unit,
    onNestedTileLongClick: (QsTileModel) -> Unit,
    modifier: Modifier = Modifier
) {
    val isOpen = activeFolderId != null
    var lastFolderId by remember { mutableStateOf<String?>(null) }
    if (activeFolderId != null) {
        lastFolderId = activeFolderId
    }

    val transition = updateTransition(targetState = isOpen, label = "floating_folder_transition")
    val shouldComposeOverlay = transition.currentState || transition.targetState
    val folderId = activeFolderId ?: lastFolderId

    val backDispatcher = LocalOnBackPressedDispatcherOwner.current
    if (backDispatcher != null && isOpen) {
        BackHandler(enabled = true) {
            onDismiss()
        }
    }

    if (!shouldComposeOverlay || folderId == null) {
        return
    }

    val snapshot by ComplicationDataHub.snapshot.collectAsState()
    val clipboardCopiedIds by ComplicationDataHub.clipboardCopiedIds.collectAsState()
    val config = snapshot.expandableRowFor(folderId)
    val isDark = LocalIsDarkTheme.current
    val density = LocalDensity.current

    val rawEnableContainerBlur by PanelPreferences.enableContainerBlur.collectAsState()
    val enableContainerBlur = rawEnableContainerBlur && isAndroid16FrostedGlassSupported()
    val enablePanelTopRim by PanelPreferences.enablePanelTopRim.collectAsState()
    val qsTransparency by PanelPreferences.qsTransparency.collectAsState()

    val tilesById = remember(allTiles) { allTiles.associateBy { it.id } }
    val resolvedItems = remember(config.sanitizedItemIds, tilesById) {
        config.sanitizedItemIds.mapNotNull { id ->
            if (isExpandableRowComplicationId(id)) null else tilesById[id]
        }
    }

    val isRowLayout = config.layoutMode == ExpandableRowLayoutMode.ROW
    val cols = remember(config.layoutMode, config.safeGridColumns, resolvedItems.size) {
        resolveFolderGridColumns(config, resolvedItems.size)
    }
    val tileRows = remember(resolvedItems, cols, isRowLayout) {
        if (isRowLayout) {
            if (resolvedItems.isEmpty()) emptyList() else listOf(resolvedItems)
        } else {
            resolvedItems.chunked(cols)
        }
    }

    val scrimAlpha by transition.animateFloat(
        transitionSpec = {
            if (targetState) tween(durationMillis = 190) else tween(durationMillis = 140)
        },
        label = "folder_scrim_alpha"
    ) { open ->
        if (!open) 0f
        else if (enableContainerBlur) {
            if (isDark) 0.42f else 0.26f
        } else {
            if (isDark) 0.52f else 0.34f
        }
    }

    val cardScale by transition.animateFloat(
        transitionSpec = {
            if (targetState) {
                spring(dampingRatio = 0.78f, stiffness = 380f)
            } else {
                tween(durationMillis = 140)
            }
        },
        label = "folder_card_scale"
    ) { open -> if (open) 1f else 0.36f }

    val cardAlpha by transition.animateFloat(
        transitionSpec = {
            if (targetState) tween(durationMillis = 160) else tween(durationMillis = 120)
        },
        label = "folder_card_alpha"
    ) { open -> if (open) 1f else 0f }

    val cardCornerDp by transition.animateDp(
        transitionSpec = {
            if (targetState) {
                spring(dampingRatio = 0.82f, stiffness = 360f)
            } else {
                tween(durationMillis = 140)
            }
        },
        label = "folder_card_corner"
    ) { open -> if (open) 28.dp else 16.dp }

    var overlayRootRect by remember { mutableStateOf<Rect?>(null) }
    var measuredCardSize by remember(folderId) { mutableStateOf(IntSize.Zero) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .zIndex(9800f)
            .onGloballyPositioned { coords ->
                if (coords.isAttached) {
                    overlayRootRect = coords.boundsInRoot()
                }
            }
    ) {
        val panelWidthPx = with(density) { maxWidth.toPx() }
        val panelHeightPx = with(density) { maxHeight.toPx() }

        val horizontalMarginDp = 16.dp
        val topMarginDp = 20.dp
        val bottomMarginDp = 24.dp
        val maxCardWidthDp = (maxWidth - horizontalMarginDp * 2).coerceAtLeast(180.dp)
        val preferredCardWidthDp = if (isRowLayout) {
            268.dp
        } else {
            when {
                cols <= 2 -> 244.dp
                cols == 3 -> 304.dp
                else -> 352.dp
            }
        }
        val cardWidthDp = preferredCardWidthDp.coerceAtMost(maxCardWidthDp)
        val maxGridHeightDp = (maxHeight * 0.56f).coerceIn(200.dp, 360.dp)

        // Fallback height estimate before first layout pass so frame 1 is accurately anchored.
        val estimatedCardHeightPx = if (isRowLayout) {
            val estimatedRows = resolvedItems.size.coerceAtLeast(1)
            val estimatedListDp = (estimatedRows * 60).dp.coerceAtMost(maxGridHeightDp)
            with(density) { (estimatedListDp + 64.dp).toPx() }
        } else {
            val estimatedRows = tileRows.size.coerceAtLeast(1)
            val estimatedGridDp = (estimatedRows * 96).dp.coerceAtMost(maxGridHeightDp)
            with(density) { (estimatedGridDp + 86.dp).toPx() }
        }
        val cardWidthPx = if (measuredCardSize.width > 0) {
            measuredCardSize.width.toFloat()
        } else {
            with(density) { cardWidthDp.toPx() }
        }
        val cardHeightPx = if (measuredCardSize.height > 0) {
            measuredCardSize.height.toFloat()
        } else {
            estimatedCardHeightPx
        }

        val anchorLocalRect = remember(anchorBoundsMap[folderId], overlayRootRect) {
            val anchor = anchorBoundsMap[folderId]
            val root = overlayRootRect
            if (anchor != null && root != null) {
                Rect(
                    left = anchor.left - root.left,
                    top = anchor.top - root.top,
                    right = anchor.right - root.left,
                    bottom = anchor.bottom - root.top
                )
            } else {
                anchor
            }
        }

        val placement = computeClampedFolderCardPlacement(
            panelWidthPx = panelWidthPx,
            panelHeightPx = panelHeightPx,
            cardWidthPx = cardWidthPx,
            cardHeightPx = cardHeightPx,
            anchorLocalRect = with(density) { anchorLocalRect },
            horizontalMarginPx = with(density) { horizontalMarginDp.toPx() },
            topMarginPx = with(density) { topMarginDp.toPx() },
            bottomMarginPx = with(density) { bottomMarginDp.toPx() }
        )

        // 1. Translucent Scrim Backdrop — tap anywhere outside the card to dismiss
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = scrimAlpha))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    enabled = isOpen,
                    onClick = onDismiss
                )
                .semantics { contentDescription = "Close ${config.resolvedLabel} folder" }
                .testTag("expandable_folder_scrim")
        )

        // 2. Anchored Floating Folder Card (Pixel Launcher style)
        val cardShape = RoundedCornerShape(cardCornerDp)
        val panelBaseColor = com.example.ui.theme.getQsPanelBackgroundColor(isDark)
        val borderColor = if (isDark) {
            Color.White.copy(alpha = 0.14f)
        } else {
            Color.Black.copy(alpha = 0.08f)
        }
        val folderTitleColor = if (isDark) {
            Color.White.copy(alpha = 0.92f)
        } else {
            Color(0xFF1F1F1F)
        }

        Box(
            modifier = Modifier
                .offset { IntOffset(placement.offsetX, placement.offsetY) }
                .width(cardWidthDp)
                .onSizeChanged { measuredCardSize = it }
                .graphicsLayer {
                    scaleX = cardScale
                    scaleY = cardScale
                    alpha = cardAlpha
                    transformOrigin = placement.transformOrigin
                    clip = false
                }
                .shadow(
                    elevation = 18.dp,
                    shape = cardShape,
                    clip = false,
                    ambientColor = Color.Black.copy(alpha = if (isDark) 0.45f else 0.22f),
                    spotColor = Color.Black.copy(alpha = if (isDark) 0.55f else 0.28f)
                )
                .panelTopRim(enabled = enablePanelTopRim, shape = cardShape)
                .clip(cardShape)
                .frostedGlassSurface(
                    baseColor = panelBaseColor,
                    enableBlur = enableContainerBlur,
                    isDark = isDark,
                    transparency = if (enableContainerBlur) qsTransparency else 0.04f,
                    cornerRadiusDp = cardCornerDp.value,
                    shape = cardShape
                )
                .panelTopRimBackground(enabled = enablePanelTopRim)
                .border(width = 1.dp, color = borderColor, shape = cardShape)
                .pointerInput(Unit) {
                    detectTapGestures(onTap = {})
                }
                .padding(
                    start = if (isRowLayout) 14.dp else 16.dp,
                    end = if (isRowLayout) 14.dp else 16.dp,
                    top = if (isRowLayout) 12.dp else 20.dp,
                    bottom = if (isRowLayout) 14.dp else 16.dp
                )
                .testTag("expandable_folder_card_$folderId")
        ) {
            if (isRowLayout) {
                // Vertical stacked row list layout (distinct from multi-column Grid folder)
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = config.resolvedLabel,
                            color = folderTitleColor,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("expandable_folder_title_$folderId")
                        )
                        if (resolvedItems.isNotEmpty()) {
                            Text(
                                text = if (resolvedItems.size == 1) "1 item" else "${resolvedItems.size} items",
                                color = folderTitleColor.copy(alpha = 0.62f),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1
                            )
                        }
                    }

                    if (resolvedItems.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    com.example.ui.theme.getInactiveTilesElementColor(isDark).copy(alpha = 0.55f)
                                )
                                .testTag("expandable_row_empty_$folderId"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No tiles yet • Add items in Edit Mode",
                                color = folderTitleColor.copy(alpha = 0.72f),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = maxGridHeightDp)
                                .verticalScroll(rememberScrollState())
                                .testTag("expandable_folder_row_layout_$folderId"),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            resolvedItems.forEach { nestedTile ->
                                FolderRowChipItem(
                                    folderId = folderId,
                                    tile = nestedTile,
                                    isCopiedSnippet = nestedTile.id in clipboardCopiedIds,
                                    onClick = { onNestedTileClick(nestedTile) },
                                    onLongClick = { onNestedTileLongClick(nestedTile) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (resolvedItems.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(84.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    com.example.ui.theme.getInactiveTilesElementColor(isDark).copy(alpha = 0.55f)
                                )
                                .testTag("expandable_row_empty_$folderId"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No tiles yet • Add items in Edit Mode",
                                color = folderTitleColor.copy(alpha = 0.72f),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = maxGridHeightDp)
                                .verticalScroll(rememberScrollState())
                                .testTag("expandable_folder_grid_layout_$folderId"),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            tileRows.forEach { rowItems ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    rowItems.forEach { nestedTile ->
                                        FolderCircularTileItem(
                                            folderId = folderId,
                                            tile = nestedTile,
                                            isCopiedSnippet = nestedTile.id in clipboardCopiedIds,
                                            onClick = { onNestedTileClick(nestedTile) },
                                            onLongClick = { onNestedTileLongClick(nestedTile) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    repeat((cols - rowItems.size).coerceAtLeast(0)) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Centered folder name at the bottom inside the card (Pixel Launcher style)
                    Text(
                        text = config.resolvedLabel,
                        color = folderTitleColor,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp)
                            .testTag("expandable_folder_title_$folderId")
                    )
                }
            }
        }
    }
}

/**
 * Compact horizontal pill tile rendered inside the Expandable Folder when configured in
 * [ExpandableRowLayoutMode.ROW], displaying the tile's QS-shaped icon badge beside its label
 * in a single horizontally scrollable row strip.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FolderRowChipItem(
    folderId: String,
    tile: QsTileModel,
    isCopiedSnippet: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val isDark = LocalIsDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme

    val primaryColor = com.example.ui.theme.getQsTilesElementColor(isDark)
    val onPrimaryColor = com.example.ui.theme.getQsTilesOnElementColor(isDark)
    val inactiveTileColor = com.example.ui.theme.getInactiveTilesElementColor(isDark)
    val inactiveOnTileColor = com.example.ui.theme.getInactiveTilesOnElementColor(isDark)
    val scope = currentEffectiveTileStylingScope()
    val qqsGlobal by PanelPreferences.qqsGlobalTileSettings.collectAsState()
    val landscapeLayout by PanelPreferences.qsLandscapeLayout.collectAsState()
    val qsShowQsTileGradient by PanelPreferences.showQsTileGradient.collectAsState()
    val qsTileOutlineEnabled by PanelPreferences.tileOutlineEnabled.collectAsState()
    val qsTileOutlineThicknessDp by PanelPreferences.tileOutlineThicknessDp.collectAsState()
    val qsEnableTileTopRim by PanelPreferences.enableTileTopRim.collectAsState()
    val showQsTileGradient = when (scope) {
        TileStylingScope.QQS -> qqsGlobal.showTileGradient
        TileStylingScope.LANDSCAPE_QS -> landscapeLayout.globalSettings.showTileGradient
        TileStylingScope.PORTRAIT_QS -> qsShowQsTileGradient
    }
    val tileOutlineEnabled = when (scope) {
        TileStylingScope.QQS -> qqsGlobal.tileOutlineEnabled
        TileStylingScope.LANDSCAPE_QS -> landscapeLayout.globalSettings.tileOutlineEnabled
        TileStylingScope.PORTRAIT_QS -> qsTileOutlineEnabled
    }
    val tileOutlineThicknessDp = when (scope) {
        TileStylingScope.QQS -> qqsGlobal.tileOutlineThicknessDp
        TileStylingScope.LANDSCAPE_QS -> landscapeLayout.globalSettings.tileOutlineThicknessDp
        TileStylingScope.PORTRAIT_QS -> qsTileOutlineThicknessDp
    }
    val enableTileTopRim = when (scope) {
        TileStylingScope.QQS -> qqsGlobal.enableTileTopRim
        TileStylingScope.LANDSCAPE_QS -> landscapeLayout.globalSettings.enableTileTopRim
        TileStylingScope.PORTRAIT_QS -> qsEnableTileTopRim
    }
    val qsTileLabelFontSize by PanelPreferences.qsTileLabelFontSize.collectAsState()

    val isActive = tile.state == TileState.ACTIVE || isCopiedSnippet
    val isUnavailable = tile.state == TileState.UNAVAILABLE && !isCopiedSnippet
    val qsShapesState = rememberQsTileShapesState()
    val iconBadgeShape = remember(qsShapesState, tile.id, isActive) {
        qsShapesState.resolveShapeForTile(
            tileId = tile.id,
            isActive = isActive,
            allowCustomXmlShape = true,
            fallbackCornerDp = 18f
        )
    }

    val chipShape = RoundedCornerShape(percent = 50)
    val chipFillColor by animateColorAsState(
        targetValue = when {
            tileOutlineEnabled -> Color.Transparent
            isUnavailable -> (if (isDark) Color(0xFF9E9E9E) else Color(0xFF757575)).copy(alpha = 0.16f)
            isActive -> primaryColor
            else -> inactiveTileColor
        },
        animationSpec = tween(180),
        label = "folderRowChipBg_${tile.id}"
    )
    val contentTint by animateColorAsState(
        targetValue = when {
            isUnavailable -> (if (isDark) Color(0xFF8E918F) else Color(0xFF757575)).copy(alpha = 0.55f)
            tileOutlineEnabled -> if (isActive) primaryColor else inactiveOnTileColor
            isActive -> if (primaryColor.luminance() > 0.58f) Color(0xFF141414) else onPrimaryColor
            else -> inactiveOnTileColor
        },
        animationSpec = tween(180),
        label = "folderRowChipTint_${tile.id}"
    )
    val iconBadgeBg = when {
        tileOutlineEnabled -> Color.Transparent
        isActive -> contentTint.copy(alpha = 0.14f)
        else -> (if (isDark) Color.White else Color.Black).copy(alpha = 0.08f)
    }
    val activeGradientBrush = remember(showQsTileGradient, isActive, primaryColor, colorScheme.tertiary, tileOutlineEnabled) {
        if (showQsTileGradient && isActive && !tileOutlineEnabled) {
            Brush.linearGradient(colors = listOf(primaryColor, colorScheme.tertiary))
        } else {
            null
        }
    }
    val displayLabel = if (isCopiedSnippet) "Copied!" else tile.label

    Row(
        modifier = modifier
            .heightIn(min = 52.dp)
            .panelTopRim(enabled = enableTileTopRim && !tileOutlineEnabled, shape = chipShape)
            .then(
                if (tileOutlineEnabled) {
                    Modifier.insideShapeBorder(
                        width = tileOutlineThicknessDp.coerceIn(1f, 3f).dp,
                        color = if (isActive) primaryColor else inactiveTileColor,
                        shape = chipShape
                    )
                } else {
                    Modifier
                }
            )
            .clip(chipShape)
            .then(
                if (activeGradientBrush != null) {
                    Modifier.background(activeGradientBrush)
                } else {
                    Modifier.background(chipFillColor)
                }
            )
            .panelTopRimBackground(enabled = enableTileTopRim && !tileOutlineEnabled)
            .combinedClickable(
                onClick = {
                    runCatching { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
                    onClick()
                },
                onLongClick = {
                    runCatching { view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS) }
                    onLongClick()
                }
            )
            .padding(start = 8.dp, end = 14.dp, top = 7.dp, bottom = 7.dp)
            .semantics { contentDescription = "${tile.label}, ${tile.subtitle}" }
            .testTag("expandable_row_item_${folderId}_${tile.id}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(iconBadgeShape)
                .background(iconBadgeBg),
            contentAlignment = Alignment.Center
        ) {
            val isThirdParty = tile.category == com.example.model.TileCategory.THIRD_PARTY ||
                !tile.packageName.isNullOrBlank()
            if (isCopiedSnippet) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = contentTint,
                    modifier = Modifier.size(19.dp)
                )
            } else if (isThirdParty) {
                val pkg = tile.packageName ?: if (tile.id.contains("/")) tile.id.substringBefore('/') else null
                val cls = tile.serviceClassName ?: if (tile.id.contains("/")) tile.id.substringAfter('/') else null
                ExternalTileIcon(
                    packageName = pkg,
                    serviceClassName = cls,
                    tintColor = contentTint,
                    contentDescription = tile.label,
                    fallbackDrawable = tile.externalDrawable,
                    modifier = Modifier.size(19.dp)
                )
            } else {
                val iconVec = tile.complicationSpec?.icon ?: QsTileIconHelper.getTileImageVector(tile)
                Icon(
                    imageVector = iconVec,
                    contentDescription = null,
                    tint = contentTint,
                    modifier = Modifier.size(19.dp)
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = displayLabel,
                color = contentTint,
                fontSize = qsTileLabelFontSize.coerceIn(11.5f, 13.5f).sp,
                fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = TextStyle(
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                    lineHeightStyle = LineHeightStyle(
                        alignment = LineHeightStyle.Alignment.Center,
                        trim = LineHeightStyle.Trim.Both
                    )
                )
            )
            val subtitleText = if (isCopiedSnippet) "" else tile.subtitle.trim()
            if (subtitleText.isNotEmpty()) {
                Text(
                    text = subtitleText,
                    color = contentTint.copy(alpha = 0.72f),
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = TextStyle(
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                        lineHeightStyle = LineHeightStyle(
                            alignment = LineHeightStyle.Alignment.Center,
                            trim = LineHeightStyle.Trim.Both
                        )
                    )
                )
            }
        }
    }
}

/**
 * Circular Quick Settings tile rendered inside the floating folder, matching the main QS
 * panel's circular icon + centered label-underneath styling and Monet color tokens.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FolderCircularTileItem(
    folderId: String,
    tile: QsTileModel,
    isCopiedSnippet: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val isDark = LocalIsDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme

    val primaryColor = com.example.ui.theme.getQsTilesElementColor(isDark)
    val onPrimaryColor = com.example.ui.theme.getQsTilesOnElementColor(isDark)
    val inactiveTileColor = com.example.ui.theme.getInactiveTilesElementColor(isDark)
    val inactiveOnTileColor = com.example.ui.theme.getInactiveTilesOnElementColor(isDark)
    val scope = currentEffectiveTileStylingScope()
    val qqsGlobal by PanelPreferences.qqsGlobalTileSettings.collectAsState()
    val landscapeLayout by PanelPreferences.qsLandscapeLayout.collectAsState()
    val qsShowQsTileGradient by PanelPreferences.showQsTileGradient.collectAsState()
    val qsTileOutlineEnabled by PanelPreferences.tileOutlineEnabled.collectAsState()
    val qsTileOutlineThicknessDp by PanelPreferences.tileOutlineThicknessDp.collectAsState()
    val qsEnableTileTopRim by PanelPreferences.enableTileTopRim.collectAsState()
    val showQsTileGradient = when (scope) {
        TileStylingScope.QQS -> qqsGlobal.showTileGradient
        TileStylingScope.LANDSCAPE_QS -> landscapeLayout.globalSettings.showTileGradient
        TileStylingScope.PORTRAIT_QS -> qsShowQsTileGradient
    }
    val tileOutlineEnabled = when (scope) {
        TileStylingScope.QQS -> qqsGlobal.tileOutlineEnabled
        TileStylingScope.LANDSCAPE_QS -> landscapeLayout.globalSettings.tileOutlineEnabled
        TileStylingScope.PORTRAIT_QS -> qsTileOutlineEnabled
    }
    val tileOutlineThicknessDp = when (scope) {
        TileStylingScope.QQS -> qqsGlobal.tileOutlineThicknessDp
        TileStylingScope.LANDSCAPE_QS -> landscapeLayout.globalSettings.tileOutlineThicknessDp
        TileStylingScope.PORTRAIT_QS -> qsTileOutlineThicknessDp
    }
    val enableTileTopRim = when (scope) {
        TileStylingScope.QQS -> qqsGlobal.enableTileTopRim
        TileStylingScope.LANDSCAPE_QS -> landscapeLayout.globalSettings.enableTileTopRim
        TileStylingScope.PORTRAIT_QS -> qsEnableTileTopRim
    }
    val qsTileLabelFontSize by PanelPreferences.qsTileLabelFontSize.collectAsState()

    val isActive = tile.state == TileState.ACTIVE || isCopiedSnippet
    val isUnavailable = tile.state == TileState.UNAVAILABLE && !isCopiedSnippet
    val qsShapesState = rememberQsTileShapesState()
    val tileShape = remember(qsShapesState, tile.id, isActive) {
        qsShapesState.resolveShapeForTile(
            tileId = tile.id,
            isActive = isActive,
            allowCustomXmlShape = true,
            fallbackCornerDp = 28f
        )
    }

    val circleFillColor by animateColorAsState(
        targetValue = when {
            tileOutlineEnabled -> Color.Transparent
            isUnavailable -> (if (isDark) Color(0xFF9E9E9E) else Color(0xFF757575)).copy(alpha = 0.22f)
            isActive -> primaryColor
            else -> inactiveTileColor
        },
        animationSpec = tween(180),
        label = "folderTileBg_${tile.id}"
    )

    val iconTint by animateColorAsState(
        targetValue = when {
            isUnavailable -> (if (isDark) Color(0xFF8E918F) else Color(0xFF757575)).copy(alpha = 0.50f)
            tileOutlineEnabled -> if (isActive) primaryColor else inactiveTileColor
            isActive -> {
                if (primaryColor.luminance() > 0.58f) Color(0xFF141414) else onPrimaryColor
            }
            else -> inactiveOnTileColor
        },
        animationSpec = tween(180),
        label = "folderTileTint_${tile.id}"
    )

    val labelColor = when {
        isUnavailable -> (if (isDark) Color(0xFF8E918F) else Color(0xFF757575)).copy(alpha = 0.55f)
        isDark -> Color(0xFFE0E0E0)
        else -> Color(0xFF2B2B2B)
    }

    val displayLabel = if (isCopiedSnippet) "Copied!" else tile.label
    val activeGradientBrush = remember(showQsTileGradient, isActive, primaryColor, colorScheme.tertiary) {
        if (showQsTileGradient && isActive && !tileOutlineEnabled) {
            Brush.linearGradient(colors = listOf(primaryColor, colorScheme.tertiary))
        } else {
            null
        }
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .combinedClickable(
                onClick = {
                    runCatching { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
                    onClick()
                },
                onLongClick = {
                    runCatching { view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS) }
                    onLongClick()
                }
            )
            .padding(vertical = 4.dp, horizontal = 2.dp)
            .semantics { contentDescription = "${tile.label}, ${tile.subtitle}" }
            .testTag("expandable_row_item_${folderId}_${tile.id}"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .panelTopRim(enabled = enableTileTopRim && !tileOutlineEnabled, shape = tileShape)
                .then(
                    if (tileOutlineEnabled) {
                        Modifier.insideShapeBorder(
                            width = tileOutlineThicknessDp.coerceIn(1f, 3f).dp,
                            color = if (isActive) primaryColor else inactiveTileColor,
                            shape = tileShape
                        )
                    } else {
                        Modifier
                    }
                )
                .clip(tileShape)
                .then(
                    if (activeGradientBrush != null) {
                        Modifier.background(activeGradientBrush)
                    } else {
                        Modifier.background(circleFillColor)
                    }
                )
                .panelTopRimBackground(enabled = enableTileTopRim && !tileOutlineEnabled),
            contentAlignment = Alignment.Center
        ) {
            val isThirdParty = tile.category == com.example.model.TileCategory.THIRD_PARTY ||
                !tile.packageName.isNullOrBlank()
            if (isCopiedSnippet) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(24.dp)
                )
            } else if (isThirdParty) {
                val pkg = tile.packageName ?: if (tile.id.contains("/")) tile.id.substringBefore('/') else null
                val cls = tile.serviceClassName ?: if (tile.id.contains("/")) tile.id.substringAfter('/') else null
                ExternalTileIcon(
                    packageName = pkg,
                    serviceClassName = cls,
                    tintColor = iconTint,
                    contentDescription = tile.label,
                    fallbackDrawable = tile.externalDrawable,
                    modifier = Modifier.size(24.dp)
                )
            } else {
                val iconVec = tile.complicationSpec?.icon ?: QsTileIconHelper.getTileImageVector(tile)
                Icon(
                    imageVector = iconVec,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = displayLabel,
            color = labelColor,
            fontSize = qsTileLabelFontSize.coerceIn(10.5f, 12.5f).sp,
            fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            style = TextStyle(
                lineHeight = (qsTileLabelFontSize.coerceIn(10.5f, 12.5f) * 1.18f).sp,
                platformStyle = PlatformTextStyle(includeFontPadding = false),
                lineHeightStyle = LineHeightStyle(
                    alignment = LineHeightStyle.Alignment.Center,
                    trim = LineHeightStyle.Trim.Both
                )
            )
        )
    }
}
