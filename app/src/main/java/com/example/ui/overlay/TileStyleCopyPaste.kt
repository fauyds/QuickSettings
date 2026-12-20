package com.example.ui.overlay

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RoundedCorner
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.Title
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.example.data.PanelPreferences
import com.example.model.LargeTileCustomStyle
import com.example.model.TileCornerStyle
import com.example.model.TileInsideStyle
import com.example.ui.shape.QsShapeManager
import com.example.ui.theme.ExpressiveTheme
import kotlin.math.roundToInt

/**
 * Selectable style categories for Batch Style Copy & Paste in the Advanced Tile Editor.
 * Users can apply all categories at once, any single category, or any combination (e.g. 2 or 3).
 */
enum class TileStyleCopyParameter(
    val id: String,
    val label: String,
    val description: String
) {
    SHAPE(
        id = "shape",
        label = "XML Tile Shapes",
        description = "Custom 1:1 On & Off vector shapes"
    ),
    CORNERS(
        id = "corners",
        label = "Corner Radius",
        description = "Rounded shape override & On/Off corner radii"
    ),
    APPEARANCE(
        id = "appearance",
        label = "Tile Style & Colors",
        description = "Style preset, accent color, top rim & widget padding"
    ),
    INSIDE_ICON(
        id = "inside_icon",
        label = "Icon & Backdrop",
        description = "Icon alignment, size, offset padding & icon background"
    ),
    INSIDE_LABELS(
        id = "inside_labels",
        label = "Labels & Subtitles",
        description = "Label/subtitle visibility, inside placement, alignment & size"
    )
}

/**
 * Immutable snapshot of a source tile's styling configuration captured when starting Batch Style Copy.
 */
data class CopiedTileStyleSnapshot(
    val sourceTileId: String,
    val sourceLabel: String,
    val activeShapeId: String?,
    val inactiveShapeId: String?,
    val cornerStyle: TileCornerStyle?,
    val largeStyle: LargeTileCustomStyle?,
    val insideStyle: TileInsideStyle?
) {
    fun hasCustomParameter(parameter: TileStyleCopyParameter): Boolean = when (parameter) {
        TileStyleCopyParameter.SHAPE -> !activeShapeId.isNullOrBlank() || !inactiveShapeId.isNullOrBlank()
        TileStyleCopyParameter.CORNERS -> cornerStyle != null && !cornerStyle.isDefault
        TileStyleCopyParameter.APPEARANCE -> largeStyle != null && !largeStyle.isDefault
        TileStyleCopyParameter.INSIDE_ICON -> insideStyle != null && (
            insideStyle.iconPosition != null ||
                insideStyle.iconBgEnabled != null ||
                insideStyle.iconBgUseRounded != null ||
                insideStyle.iconBgCornerDp != null ||
                insideStyle.iconBgShapeId != null ||
                insideStyle.iconBgStyle != null ||
                insideStyle.iconSizeDp != null ||
                insideStyle.iconOffsetPaddingDp != null
            )
        TileStyleCopyParameter.INSIDE_LABELS -> insideStyle != null && (
            insideStyle.hideLabel != null ||
                insideStyle.labelsInside != null ||
                insideStyle.labelPosition != null ||
                insideStyle.labelSizeSp != null ||
                insideStyle.labelOffsetPaddingDp != null ||
                insideStyle.hideSubtitle != null ||
                insideStyle.subtitlesInside != null
            )
    }

    fun summaryFor(parameter: TileStyleCopyParameter): String = when (parameter) {
        TileStyleCopyParameter.SHAPE -> when {
            activeShapeId.isNullOrBlank() && inactiveShapeId.isNullOrBlank() -> "Follow global shape"
            activeShapeId == inactiveShapeId -> QsShapeManager.getShapeItem(activeShapeId!!).label
            else -> {
                val onLabel = activeShapeId?.let { QsShapeManager.getShapeItem(it).label } ?: "Global"
                val offLabel = inactiveShapeId?.let { QsShapeManager.getShapeItem(it).label } ?: "Global"
                "On: $onLabel • Off: $offLabel"
            }
        }
        TileStyleCopyParameter.CORNERS -> {
            val cs = cornerStyle
            if (cs == null || cs.isDefault) {
                "Follow global corners"
            } else {
                buildList {
                    if (cs.replaceXmlWithRounded == true) add("Rounded")
                    cs.activeCornerDp?.let { add("On ${it.roundToInt()}dp") }
                    cs.inactiveCornerDp?.let { add("Off ${it.roundToInt()}dp") }
                }.ifEmpty { listOf("Custom corners") }.joinToString(" • ")
            }
        }
        TileStyleCopyParameter.APPEARANCE -> {
            val ls = largeStyle
            if (ls == null || ls.isDefault) {
                "Follow global tile style"
            } else {
                buildList {
                    add(ls.preset.label)
                    if (ls.customAccentArgb != null) add("Custom accent")
                    if (ls.topRimOverride != null) add(if (ls.topRimOverride) "Top rim On" else "Top rim Off")
                    if (ls.removeBackground == true) add("No background")
                    ls.contentPaddingDp?.let { add("Pad ${it.roundToInt()}dp") }
                    ls.widthScale?.let { add("Width ${(it * 100f).roundToInt()}%") }
                    if (ls.useQqsRow2x1Style == true) add("2×1 QQS Row")
                    if (ls.qqsRow2x1HorizontalLine == true) add("Horizontal line")
                    if (ls.qqsRow2x1PerimeterProgress == true) add("Perimeter bar")
                    ls.complicationSizeStyles.forEach { (bucketId, styleId) ->
                        val styleLabel = com.example.model.ComplicationLayoutStyle.fromId(styleId)?.label
                        if (styleLabel != null && styleId != com.example.model.ComplicationLayoutStyle.QQS_ROW_2X1.id) {
                            add("$bucketId: $styleLabel")
                        }
                    }
                    ls.visualizerStyleId?.let { vid ->
                        add("Visualizer: ${com.example.model.VisualizerComplicationStyle.fromId(vid).label}")
                    }
                    ls.mediaLongStyleId?.let { mid ->
                        add("Media: ${com.example.model.MediaLongComplicationStyle.fromId(mid).label}")
                    }
                    val hiddenElements = buildList {
                        if (ls.compShowIcon == false) add("Icon")
                        if (ls.compShowTitle == false) add("Title")
                        if (ls.compShowValue == false) add("Value")
                        if (ls.compShowIndicator == false) add("Gauge")
                        if (ls.compShowSecondaryMeta == false) add("Accents")
                    }
                    if (hiddenElements.isNotEmpty()) {
                        add("Hidden: ${hiddenElements.joinToString("/")}")
                    }
                    if (ls.compFlipArrangement == true) add("Flipped")
                }.joinToString(" • ")
            }
        }
        TileStyleCopyParameter.INSIDE_ICON -> {
            val ins = insideStyle
            if (ins == null || !hasCustomParameter(TileStyleCopyParameter.INSIDE_ICON)) {
                "Follow global icon style"
            } else {
                buildList {
                    ins.iconPosition?.let { add(it.label) }
                    ins.iconSizeDp?.let { add("${it.roundToInt()}dp") }
                    if (ins.iconBgEnabled == true) add("Backdrop On")
                    else if (ins.iconBgEnabled == false) add("Backdrop Off")
                }.ifEmpty { listOf("Custom icon layout") }.joinToString(" • ")
            }
        }
        TileStyleCopyParameter.INSIDE_LABELS -> {
            val ins = insideStyle
            if (ins == null || !hasCustomParameter(TileStyleCopyParameter.INSIDE_LABELS)) {
                "Follow global label style"
            } else {
                buildList {
                    when (ins.hideLabel) {
                        true -> add("Labels hidden")
                        false -> add("Labels visible")
                        null -> {}
                    }
                    when (ins.labelsInside) {
                        true -> add("Inside (${ins.labelPosition?.label ?: "Custom"})")
                        false -> add("Below tile")
                        null -> ins.labelPosition?.let { add(it.label) }
                    }
                    when (ins.hideSubtitle) {
                        true -> add("Subtitle hidden")
                        false -> add("Subtitle shown")
                        null -> {}
                    }
                    if (ins.subtitlesInside == true) add("Subtitle inside")
                    ins.labelSizeSp?.let { add("${it.roundToInt()}sp") }
                }.ifEmpty { listOf("Custom label layout") }.joinToString(" • ")
            }
        }
    }
}

/**
 * Captures a [CopiedTileStyleSnapshot] from the current [PanelPreferences] state for [tileId].
 */
fun captureTileStyleSnapshot(
    tileId: String,
    tileLabel: String,
    isQqs: Boolean = false,
    scope: TileStylingScope = if (isQqs) TileStylingScope.QQS else TileStylingScope.PORTRAIT_QS
): CopiedTileStyleSnapshot {
    val land = PanelPreferences.qsLandscapeLayout.value
    return CopiedTileStyleSnapshot(
        sourceTileId = tileId,
        sourceLabel = tileLabel,
        activeShapeId = when (scope) {
            TileStylingScope.QQS -> PanelPreferences.qqsTileCustomShapes.value[tileId]
            TileStylingScope.LANDSCAPE_QS -> land.tileCustomShapes[tileId]
            TileStylingScope.PORTRAIT_QS -> PanelPreferences.tileCustomShapes.value[tileId]
        },
        inactiveShapeId = when (scope) {
            TileStylingScope.QQS -> PanelPreferences.qqsTileCustomInactiveShapes.value[tileId]
            TileStylingScope.LANDSCAPE_QS -> land.tileCustomInactiveShapes[tileId]
            TileStylingScope.PORTRAIT_QS -> PanelPreferences.tileCustomInactiveShapes.value[tileId]
        },
        cornerStyle = when (scope) {
            TileStylingScope.QQS -> PanelPreferences.qqsTileCornerStyles.value[tileId]
            TileStylingScope.LANDSCAPE_QS -> land.tileCornerStyles[tileId]
            TileStylingScope.PORTRAIT_QS -> PanelPreferences.tileCornerStyles.value[tileId]
        },
        largeStyle = when (scope) {
            TileStylingScope.QQS -> PanelPreferences.qqsLargeTileStyles.value[tileId]
            TileStylingScope.LANDSCAPE_QS -> land.largeTileStyles[tileId]
            TileStylingScope.PORTRAIT_QS -> PanelPreferences.largeTileStyles.value[tileId]
        },
        insideStyle = when (scope) {
            TileStylingScope.QQS -> PanelPreferences.qqsTileInsideStyles.value[tileId]
            TileStylingScope.LANDSCAPE_QS -> land.tileInsideStyles[tileId]
            TileStylingScope.PORTRAIT_QS -> PanelPreferences.tileInsideStyles.value[tileId]
        }
    )
}

/**
 * Merges only the selected inside-style subgroups ([copyIcon] and/or [copyLabels]) from [source]
 * onto [existing], preserving any unselected subgroup fields on the target tile.
 */
fun mergeTileInsideStyleForPaste(
    existing: TileInsideStyle?,
    source: TileInsideStyle?,
    copyIcon: Boolean,
    copyLabels: Boolean
): TileInsideStyle? {
    if (!copyIcon && !copyLabels) return existing?.takeIf { !it.isDefault }
    val base = existing ?: TileInsideStyle()
    val src = source ?: TileInsideStyle()
    val merged = TileInsideStyle(
        iconPosition = if (copyIcon) src.iconPosition else base.iconPosition,
        iconBgEnabled = if (copyIcon) src.iconBgEnabled else base.iconBgEnabled,
        iconBgUseRounded = if (copyIcon) src.iconBgUseRounded else base.iconBgUseRounded,
        iconBgCornerDp = if (copyIcon) src.iconBgCornerDp else base.iconBgCornerDp,
        iconBgShapeId = if (copyIcon) src.iconBgShapeId else base.iconBgShapeId,
        iconBgStyle = if (copyIcon) src.iconBgStyle else base.iconBgStyle,
        iconSizeDp = if (copyIcon) src.iconSizeDp else base.iconSizeDp,
        iconOffsetPaddingDp = if (copyIcon) src.iconOffsetPaddingDp else base.iconOffsetPaddingDp,
        hideLabel = if (copyLabels) src.hideLabel else base.hideLabel,
        labelsInside = if (copyLabels) src.labelsInside else base.labelsInside,
        labelPosition = if (copyLabels) src.labelPosition else base.labelPosition,
        labelSizeSp = if (copyLabels) src.labelSizeSp else base.labelSizeSp,
        labelOffsetPaddingDp = if (copyLabels) src.labelOffsetPaddingDp else base.labelOffsetPaddingDp,
        hideSubtitle = if (copyLabels) src.hideSubtitle else base.hideSubtitle,
        subtitlesInside = if (copyLabels) src.subtitlesInside else base.subtitlesInside
    )
    return merged.takeIf { !it.isDefault }
}

/**
 * Applies ONLY the chosen [selectedParameters] from [snapshot] to every tile ID in [targetTileIds].
 * Unselected parameters on target tiles remain completely untouched.
 */
fun applyCopiedTileStyleToTargets(
    context: Context,
    snapshot: CopiedTileStyleSnapshot,
    targetTileIds: Collection<String>,
    selectedParameters: Set<TileStyleCopyParameter>,
    isQqs: Boolean = false,
    scope: TileStylingScope = if (isQqs) TileStylingScope.QQS else TileStylingScope.PORTRAIT_QS
) {
    if (targetTileIds.isEmpty() || selectedParameters.isEmpty()) return

    val copyShape = TileStyleCopyParameter.SHAPE in selectedParameters
    val copyCorners = TileStyleCopyParameter.CORNERS in selectedParameters
    val copyAppearance = TileStyleCopyParameter.APPEARANCE in selectedParameters
    val copyInsideIcon = TileStyleCopyParameter.INSIDE_ICON in selectedParameters
    val copyInsideLabels = TileStyleCopyParameter.INSIDE_LABELS in selectedParameters

    for (targetId in targetTileIds.distinct()) {
        if (targetId == snapshot.sourceTileId) continue

        if (copyShape) {
            when (scope) {
                TileStylingScope.QQS -> {
                    PanelPreferences.setQqsTileCustomActiveShapeId(context, targetId, snapshot.activeShapeId)
                    PanelPreferences.setQqsTileCustomInactiveShapeId(context, targetId, snapshot.inactiveShapeId)
                }
                TileStylingScope.LANDSCAPE_QS -> {
                    PanelPreferences.setQsLandscapeTileCustomActiveShapeId(context, targetId, snapshot.activeShapeId)
                    PanelPreferences.setQsLandscapeTileCustomInactiveShapeId(context, targetId, snapshot.inactiveShapeId)
                }
                TileStylingScope.PORTRAIT_QS -> {
                    PanelPreferences.setTileCustomActiveShapeId(context, targetId, snapshot.activeShapeId)
                    PanelPreferences.setTileCustomInactiveShapeId(context, targetId, snapshot.inactiveShapeId)
                }
            }
        }
        if (copyCorners) {
            val cleanCorner = snapshot.cornerStyle?.takeIf { !it.isDefault }
            when (scope) {
                TileStylingScope.QQS -> PanelPreferences.setQqsTileCornerStyle(context, targetId, cleanCorner)
                TileStylingScope.LANDSCAPE_QS -> PanelPreferences.setQsLandscapeTileCornerStyle(context, targetId, cleanCorner)
                TileStylingScope.PORTRAIT_QS -> PanelPreferences.setTileCornerStyle(context, targetId, cleanCorner)
            }
        }
        if (copyAppearance) {
            val cleanLarge = snapshot.largeStyle?.takeIf { !it.isDefault }
            when (scope) {
                TileStylingScope.QQS -> PanelPreferences.setQqsLargeTileCustomStyle(context, targetId, cleanLarge)
                TileStylingScope.LANDSCAPE_QS -> PanelPreferences.setQsLandscapeLargeTileCustomStyle(context, targetId, cleanLarge)
                TileStylingScope.PORTRAIT_QS -> PanelPreferences.setLargeTileCustomStyle(context, targetId, cleanLarge)
            }
        }
        if (copyInsideIcon || copyInsideLabels) {
            val existingInside = when (scope) {
                TileStylingScope.QQS -> PanelPreferences.qqsTileInsideStyles.value[targetId]
                TileStylingScope.LANDSCAPE_QS -> PanelPreferences.qsLandscapeLayout.value.tileInsideStyles[targetId]
                TileStylingScope.PORTRAIT_QS -> PanelPreferences.tileInsideStyles.value[targetId]
            }
            val merged = mergeTileInsideStyleForPaste(
                existing = existingInside,
                source = snapshot.insideStyle,
                copyIcon = copyInsideIcon,
                copyLabels = copyInsideLabels
            )
            when (scope) {
                TileStylingScope.QQS -> PanelPreferences.setQqsTileInsideStyle(context, targetId, merged)
                TileStylingScope.LANDSCAPE_QS -> PanelPreferences.setQsLandscapeTileInsideStyle(context, targetId, merged)
                TileStylingScope.PORTRAIT_QS -> PanelPreferences.setTileInsideStyle(context, targetId, merged)
            }
        }
    }
}

/**
 * Material 3 Expressive final parameter selection dialog shown after selecting target tiles
 * and tapping Done in Batch Style Copy/Paste mode.
 */
@Composable
fun BatchStylePasteParametersDialog(
    snapshot: CopiedTileStyleSnapshot,
    targetCount: Int,
    onApply: (Set<TileStyleCopyParameter>) -> Unit,
    onDismiss: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val allParams = TileStyleCopyParameter.entries
    val defaultSelection = remember(snapshot) {
        val customized = allParams.filter { snapshot.hasCustomParameter(it) }.toSet()
        customized.ifEmpty { allParams.toSet() }
    }
    var selectedParams by remember(snapshot) { mutableStateOf(defaultSelection) }
    val allSelected = selectedParams.size == allParams.size

    Popup(
        alignment = Alignment.Center,
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true)
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.56f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss
                    )
            )
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = ExpressiveTheme.colors.cardSurface,
                tonalElevation = 6.dp,
                shadowElevation = 18.dp,
                modifier = Modifier
                    .padding(horizontal = 20.dp, vertical = 24.dp)
                    .fillMaxWidth()
                    .widthIn(max = 396.dp)
                    .pointerInput(Unit) { detectTapGestures {} }
                    .testTag("batch_paste_parameters_dialog")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "APPLY COPIED STYLE",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp,
                                color = scheme.primary
                            )
                            Text(
                                text = "From ${snapshot.sourceLabel} → $targetCount ${if (targetCount == 1) "tile" else "tiles"}",
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = scheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("batch_paste_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close paste parameters dialog",
                                tint = scheme.onSurfaceVariant
                            )
                        }
                    }

                    // Quick Select All / Clear row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Choose parameters (${selectedParams.size}/${allParams.size})",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = scheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Surface(
                                onClick = { selectedParams = allParams.toSet() },
                                shape = if (allSelected) {
                                    RoundedCornerShape(percent = 50)
                                } else {
                                    RoundedCornerShape(
                                        topStart = CornerSize(50),
                                        bottomStart = CornerSize(50),
                                        topEnd = CornerSize(4.dp),
                                        bottomEnd = CornerSize(4.dp)
                                    )
                                },
                                color = if (allSelected) {
                                    ExpressiveTheme.colors.selectorSelected
                                } else {
                                    ExpressiveTheme.colors.nestedElementSurface
                                },
                                modifier = Modifier
                                    .heightIn(min = 34.dp)
                                    .testTag("batch_paste_select_all_button")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = "All",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (allSelected) scheme.onPrimary else scheme.onSurface
                                    )
                                }
                            }
                            Surface(
                                onClick = { selectedParams = emptySet() },
                                shape = if (selectedParams.isEmpty()) {
                                    RoundedCornerShape(percent = 50)
                                } else {
                                    RoundedCornerShape(
                                        topStart = CornerSize(4.dp),
                                        bottomStart = CornerSize(4.dp),
                                        topEnd = CornerSize(50),
                                        bottomEnd = CornerSize(50)
                                    )
                                },
                                color = if (selectedParams.isEmpty()) {
                                    ExpressiveTheme.colors.selectorSelected
                                } else {
                                    ExpressiveTheme.colors.nestedElementSurface
                                },
                                modifier = Modifier
                                    .heightIn(min = 34.dp)
                                    .testTag("batch_paste_clear_all_button")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = "None",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selectedParams.isEmpty()) scheme.onPrimary else scheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    // Expressive grouped cards list for parameter selection
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        allParams.forEachIndexed { index, param ->
                            val isSelected = param in selectedParams
                            val isFirst = index == 0
                            val isLast = index == allParams.lastIndex
                            val cardShape = RoundedCornerShape(
                                topStart = if (isFirst) 16.dp else 4.dp,
                                topEnd = if (isFirst) 16.dp else 4.dp,
                                bottomStart = if (isLast) 16.dp else 4.dp,
                                bottomEnd = if (isLast) 16.dp else 4.dp
                            )
                            val paramIcon: ImageVector = when (param) {
                                TileStyleCopyParameter.SHAPE -> Icons.Default.Category
                                TileStyleCopyParameter.CORNERS -> Icons.Default.RoundedCorner
                                TileStyleCopyParameter.APPEARANCE -> Icons.Default.Style
                                TileStyleCopyParameter.INSIDE_ICON -> Icons.Default.Palette
                                TileStyleCopyParameter.INSIDE_LABELS -> Icons.Default.Title
                            }
                            val hasSourceOverride = snapshot.hasCustomParameter(param)
                            val summary = remember(snapshot, param) { snapshot.summaryFor(param) }

                            Surface(
                                onClick = {
                                    selectedParams = if (isSelected) {
                                        selectedParams - param
                                    } else {
                                        selectedParams + param
                                    }
                                },
                                shape = cardShape,
                                color = ExpressiveTheme.colors.nestedElementSurface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 58.dp)
                                    .then(
                                        if (isSelected) {
                                            Modifier.border(
                                                width = 1.5.dp,
                                                color = scheme.primary.copy(alpha = 0.75f),
                                                shape = cardShape
                                            )
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .testTag("batch_paste_param_${param.id}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (isSelected) {
                                                    scheme.primary.copy(alpha = 0.16f)
                                                } else {
                                                    scheme.onSurface.copy(alpha = 0.08f)
                                                }
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = paramIcon,
                                            contentDescription = null,
                                            tint = if (isSelected) scheme.primary else scheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = param.label,
                                                fontSize = 13.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = scheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (hasSourceOverride) {
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(percent = 50))
                                                        .background(scheme.primary.copy(alpha = 0.14f))
                                                        .padding(horizontal = 6.dp, vertical = 1.dp)
                                                ) {
                                                    Text(
                                                        text = "Custom",
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = scheme.primary
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = summary,
                                            fontSize = 11.5.sp,
                                            color = if (hasSourceOverride) scheme.primary.copy(alpha = 0.9f) else scheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (isSelected) scheme.primary else Color.Transparent
                                            )
                                            .border(
                                                width = 1.8.dp,
                                                color = if (isSelected) scheme.primary else scheme.onSurfaceVariant.copy(alpha = 0.45f),
                                                shape = CircleShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = "Selected",
                                                tint = scheme.onPrimary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Footer buttons (Pill shaped standalone buttons)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(percent = 50),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("batch_paste_cancel_button")
                        ) {
                            Text("Cancel", fontSize = 12.5.sp)
                        }
                        Button(
                            onClick = { onApply(selectedParams) },
                            enabled = selectedParams.isNotEmpty(),
                            shape = RoundedCornerShape(percent = 50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ExpressiveTheme.colors.buttonPrimary
                            ),
                            modifier = Modifier
                                .weight(1.35f)
                                .heightIn(min = 48.dp)
                                .testTag("batch_paste_apply_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Apply (${selectedParams.size})",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}
