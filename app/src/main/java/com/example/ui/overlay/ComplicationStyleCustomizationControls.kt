package com.example.ui.overlay

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DonutLarge
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.LinearScale
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Title
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ViewModule
import androidx.compose.material.icons.filled.ViewQuilt
import androidx.compose.material.icons.filled.ViewWeek
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.service.AudioVisualizerCaptureEngine
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ComplicationAccentFillStyle
import com.example.model.ComplicationElementToggleKey
import com.example.model.ComplicationIndicatorThickness
import com.example.model.ComplicationLayoutStyle
import com.example.model.ComplicationSizeBucket
import com.example.model.ComplicationStyleControlKind
import com.example.model.LargeTileCustomStyle
import com.example.model.MediaLongComplicationStyle
import com.example.model.ResolvedComplicationElementsConfig
import com.example.model.ResolvedVisualizerConfig
import com.example.model.TileIconBgStyle
import com.example.model.TileInsideIconPosition
import com.example.model.TileInsideLabelPosition
import com.example.model.TileInsideStyle
import com.example.ui.shape.QsShapeItem
import com.example.model.VisualizerComplicationStyle
import com.example.model.VisualizerDensityLevel
import com.example.model.VisualizerEnergyLevel
import com.example.model.complicationInsideElementsFor
import com.example.model.controlKind
import com.example.model.shortButtonLabel
import com.example.model.styleButtonLabel
import com.example.ui.theme.ExpressiveTheme
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

// ============================================================================
// Per-Tile Complication Style Category Builders (Inside `Style` Tab)
// ============================================================================

private fun iconForComplicationLayoutStyle(style: ComplicationLayoutStyle): ImageVector = when (style.controlKind) {
    ComplicationStyleControlKind.QQS_ROW_2X1 -> Icons.Default.LinearScale
    ComplicationStyleControlKind.RING_ARC -> Icons.Default.DonutLarge
    ComplicationStyleControlKind.DIAL_BAR -> Icons.Default.ViewWeek
    ComplicationStyleControlKind.LEVEL_FILL -> Icons.Default.WaterDrop
    ComplicationStyleControlKind.SPLIT_METER -> Icons.Default.GridView
    ComplicationStyleControlKind.ACTION_RAIL -> Icons.Default.ViewWeek
    ComplicationStyleControlKind.DEFAULT -> Icons.Default.Tune
}

private fun iconForVisualizerStyle(style: VisualizerComplicationStyle): ImageVector = when (style) {
    VisualizerComplicationStyle.VERTICAL_BARS -> Icons.Default.BarChart
    VisualizerComplicationStyle.SMOOTH_WAVEFORM -> Icons.Default.GraphicEq
    VisualizerComplicationStyle.EQUALIZER_BLOCKS -> Icons.Default.ViewModule
    VisualizerComplicationStyle.RADIAL_ARC -> Icons.Default.DonutLarge
    VisualizerComplicationStyle.MIRRORED_PULSE -> Icons.Default.Equalizer
}

/**
 * Builds the complication style category buttons placed inside `TileCustomizeTab.STYLE`:
 * 1. `Comp Style` — size-specific visual button grid (or 5 Visualizer style buttons)
 * 2. A **distinct style-specific button** whose label, icon, summary, and controls adapt
 *    to the currently active complication style (e.g., `QQS Progress`, `Ring & Pill`,
 *    `Level Fill`, `Step Blocks`, `Bars`, `Wave`, `Blocks`, `Radial`, `Pulse`).
 * 3. For Visualizer complications, an additional `Motion` button for energy & live caption.
 */
internal fun buildPerTileComplicationStyleCategories(
    isVisualizerComplication: Boolean,
    isMediaLongComplication: Boolean = false,
    effectiveMediaLongStyle: MediaLongComplicationStyle = MediaLongComplicationStyle.DEFAULT,
    bucket: ComplicationSizeBucket,
    resolved: LargeTileCustomStyle,
    effectiveStyle: ComplicationLayoutStyle,
    effectiveQqs2x1Config: ResolvedQqsRow2x1ComplicationConfig,
    effectiveVisualizerConfig: ResolvedVisualizerConfig,
    globalStyle: LargeTileCustomStyle?,
    onStyleChange: (LargeTileCustomStyle?) -> Unit
): List<ExpressiveCategoryItem> = buildList {
    val effectiveElements = resolveComplicationElementsConfig(resolved, globalStyle)

    if (isMediaLongComplication) {
        add(
            ExpressiveCategoryItem(
                id = "media_long_style",
                label = "Comp Style",
                icon = Icons.Default.MusicNote,
                summary = effectiveMediaLongStyle.shortButtonLabel,
                hasOverride = resolved.mediaLongStyleId != null,
                testTag = "unified_tile_cat_complication_style"
            ) {
                MediaLongStylePickerControlsContent(
                    resolved = resolved,
                    effectiveStyle = effectiveMediaLongStyle,
                    globalStyle = globalStyle,
                    onStyleChange = onStyleChange
                )
            }
        )
    } else if (isVisualizerComplication) {
        val activeVisStyle = effectiveVisualizerConfig.style
        add(
            ExpressiveCategoryItem(
                id = "visualizer_style",
                label = "Comp Style",
                icon = Icons.Default.GraphicEq,
                summary = activeVisStyle.shortButtonLabel,
                hasOverride = resolved.visualizerStyleId != null,
                testTag = "unified_tile_cat_complication_style"
            ) {
                VisualizerStylePickerControlsContent(
                    resolved = resolved,
                    effectiveConfig = effectiveVisualizerConfig,
                    globalStyle = globalStyle,
                    onStyleChange = onStyleChange
                )
            }
        )
        add(
            ExpressiveCategoryItem(
                id = "vis_style_specific_${activeVisStyle.id}",
                label = activeVisStyle.shortButtonLabel,
                icon = iconForVisualizerStyle(activeVisStyle),
                summary = when (activeVisStyle) {
                    VisualizerComplicationStyle.SMOOTH_WAVEFORM ->
                        "${effectiveVisualizerConfig.density.label} • ${effectiveElements.indicatorThickness.label}"
                    VisualizerComplicationStyle.RADIAL_ARC ->
                        "${effectiveVisualizerConfig.density.label} • ${effectiveElements.indicatorThickness.label}"
                    else ->
                        "${effectiveVisualizerConfig.density.label} • ${if (effectiveVisualizerConfig.roundedCaps) "Round" else "Sharp"}"
                },
                hasOverride = resolved.visualizerDensity != null ||
                    resolved.visualizerRoundedCaps != null ||
                    resolved.compIndicatorThickness != null ||
                    resolved.compFlipArrangement != null,
                testTag = "unified_tile_cat_comp_style_specific"
            ) {
                VisualizerStyleSpecificControlsContent(
                    activeStyle = activeVisStyle,
                    resolved = resolved,
                    effectiveConfig = effectiveVisualizerConfig,
                    effectiveElements = effectiveElements,
                    globalStyle = globalStyle,
                    onStyleChange = onStyleChange
                )
            }
        )
    } else {
        val styleHasOverride = resolved.complicationSizeStyles.containsKey(bucket.id) ||
            (bucket == ComplicationSizeBucket.WIDE_2X1 && resolved.useQqsRow2x1Style != null)

        add(
            ExpressiveCategoryItem(
                id = "complication_style",
                label = "Comp Style",
                icon = Icons.Default.ViewQuilt,
                summary = effectiveStyle.label,
                hasOverride = styleHasOverride,
                testTag = "unified_tile_cat_complication_style"
            ) {
                ComplicationSizeStyleControlsContent(
                    bucket = bucket,
                    resolved = resolved,
                    effectiveStyle = effectiveStyle,
                    effectiveQqs2x1Config = effectiveQqs2x1Config,
                    globalStyle = globalStyle,
                    onStyleChange = onStyleChange
                )
            }
        )

        if (effectiveStyle != ComplicationLayoutStyle.DEFAULT) {
            val specificSummary = when (effectiveStyle.controlKind) {
                ComplicationStyleControlKind.QQS_ROW_2X1 -> buildList {
                    if (effectiveQqs2x1Config.useHorizontalLine) add("Line")
                    if (effectiveQqs2x1Config.usePerimeterProgress) add("Around")
                }.ifEmpty { listOf("Ring") }.joinToString(" • ")

                ComplicationStyleControlKind.LEVEL_FILL ->
                    "${effectiveElements.accentFillStyle.label} • ${effectiveElements.indicatorThickness.label}"

                ComplicationStyleControlKind.RING_ARC,
                ComplicationStyleControlKind.DIAL_BAR,
                ComplicationStyleControlKind.SPLIT_METER ->
                    buildList {
                        add(effectiveElements.indicatorThickness.label)
                        if (effectiveElements.flipArrangement) add("Flipped")
                    }.joinToString(" • ")

                ComplicationStyleControlKind.ACTION_RAIL ->
                    buildList {
                        add(if (effectiveElements.flipArrangement) "Left Rail" else "Right Rail")
                        add(effectiveElements.indicatorThickness.label)
                    }.joinToString(" • ")

                ComplicationStyleControlKind.DEFAULT ->
                    "${effectiveElements.indicatorThickness.label} • ${(effectiveElements.innerScale * 100f).roundToInt()}%"
            }
            val specificHasOverride = when (effectiveStyle.controlKind) {
                ComplicationStyleControlKind.QQS_ROW_2X1 ->
                    resolved.qqsRow2x1HorizontalLine != null ||
                        resolved.qqsRow2x1PerimeterProgress != null ||
                        resolved.compIndicatorThickness != null ||
                        resolved.compFlipArrangement != null
                ComplicationStyleControlKind.LEVEL_FILL ->
                    resolved.compAccentFillStyle != null ||
                        resolved.compIndicatorThickness != null ||
                        resolved.compFlipArrangement != null
                ComplicationStyleControlKind.ACTION_RAIL ->
                    resolved.compFlipArrangement != null ||
                        resolved.compIndicatorThickness != null ||
                        resolved.compInnerScale != null
                else ->
                    resolved.compIndicatorThickness != null ||
                        resolved.compFlipArrangement != null ||
                        resolved.compAccentFillStyle != null ||
                        resolved.compInnerScale != null
            }

            add(
                ExpressiveCategoryItem(
                    id = "comp_style_specific_${effectiveStyle.id}",
                    label = effectiveStyle.styleButtonLabel,
                    icon = iconForComplicationLayoutStyle(effectiveStyle),
                    summary = specificSummary,
                    hasOverride = specificHasOverride,
                    testTag = "unified_tile_cat_comp_style_specific"
                ) {
                    ComplicationStyleSpecificControlsContent(
                        style = effectiveStyle,
                        bucket = bucket,
                        resolved = resolved,
                        effectiveQqs2x1Config = effectiveQqs2x1Config,
                        effectiveElements = effectiveElements,
                        globalStyle = globalStyle,
                        onStyleChange = onStyleChange
                    )
                }
            )
        }
    }
}

// ============================================================================
// Per-Complication `Inside` Tab Category Builder (Dedicated Inside Buttons)
// ============================================================================

/**
 * Builds complication-tailored `Inside` tab buttons for EVERY complication tile:
 * 1. `Elements` — turn OFF/ON unneeded internal elements (icon, title, value, gauge/indicator, badges)
 *    with complication-specific names and 1-tap clutter-reduction presets.
 * 2. `Layout` — flip arrangement, inner scale, and indicator weight.
 * 3. `Outside Text` — hide/move outside tile labels & subtitles.
 * 4. Optional classic `Icon Pos` & `Backdrop` when editing a 1×1 default circular complication.
 */
internal fun buildComplicationInsideCategoryItems(
    tileId: String,
    tileLabel: String,
    isVisualizerComplication: Boolean,
    isBatteryWidget: Boolean = false,
    includeClassicIconPosAndBackdrop: Boolean,
    includeElements: Boolean = true,
    includeLayout: Boolean = true,
    resolvedLargeStyle: LargeTileCustomStyle,
    globalLargeStyle: LargeTileCustomStyle?,
    currentInsideStyle: TileInsideStyle?,
    globalIconPosition: TileInsideIconPosition,
    globalIconBgEnabled: Boolean,
    globalIconBgUseRounded: Boolean,
    globalIconBgCornerDp: Float,
    globalIconBgShapeId: String,
    globalIconBgStyle: TileIconBgStyle,
    globalHideLabels: Boolean,
    globalLabelsInside: Boolean,
    globalHideSubtitles: Boolean,
    globalSubtitlesInside: Boolean,
    globalLabelPosition: TileInsideLabelPosition,
    globalIconSizeDp: Float,
    globalLabelSizeSp: Float,
    globalIconOffsetPaddingDp: Float,
    globalLabelOffsetPaddingDp: Float,
    allShapes: List<QsShapeItem>,
    effectiveVisualizerConfig: ResolvedVisualizerConfig? = null,
    onLargeStyleChange: (LargeTileCustomStyle?) -> Unit,
    onInsideStyleChange: (TileInsideStyle?) -> Unit
): List<ExpressiveCategoryItem> = buildList {
    val effectiveElements = resolveComplicationElementsConfig(resolvedLargeStyle, globalLargeStyle)
    val elementSpecs = complicationInsideElementsFor(tileId, isVisualizerComplication)
    val hiddenCount = elementSpecs.count { spec -> !isElementVisible(effectiveElements, spec.key) }

    if (isVisualizerComplication && effectiveVisualizerConfig != null) {
        add(
            ExpressiveCategoryItem(
                id = "visualizer_options",
                label = "Motion",
                icon = Icons.Default.GraphicEq,
                summary = effectiveVisualizerConfig.energy.label,
                hasOverride = resolvedLargeStyle.visualizerEnergy != null ||
                    resolvedLargeStyle.visualizerShowTrackInfo != null,
                testTag = "unified_tile_cat_visualizer_options"
            ) {
                VisualizerMotionControlsContent(
                    resolved = resolvedLargeStyle,
                    effectiveConfig = effectiveVisualizerConfig,
                    globalStyle = globalLargeStyle,
                    onStyleChange = onLargeStyleChange
                )
            }
        )
    }

    if (includeElements) {
        add(
            ExpressiveCategoryItem(
                id = "comp_inside_elements",
                label = "Elements",
                icon = Icons.Default.Visibility,
                summary = if (hiddenCount == 0) "All On" else "$hiddenCount hidden",
                hasOverride = resolvedLargeStyle.compShowIcon != null ||
                    resolvedLargeStyle.compShowTitle != null ||
                    resolvedLargeStyle.compShowValue != null ||
                    resolvedLargeStyle.compShowIndicator != null ||
                    resolvedLargeStyle.compShowSecondaryMeta != null,
                testTag = "unified_tile_cat_comp_inside_elements"
            ) {
                ComplicationInsideElementsControlsContent(
                    tileId = tileId,
                    tileLabel = tileLabel,
                    isVisualizerComplication = isVisualizerComplication,
                    resolved = resolvedLargeStyle,
                    effectiveElements = effectiveElements,
                    globalStyle = globalLargeStyle,
                    onStyleChange = onLargeStyleChange
                )
            }
        )
    }

    if (includeLayout) {
        add(
            ExpressiveCategoryItem(
                id = "comp_inside_layout",
                label = "Layout",
                icon = Icons.Default.Tune,
                summary = buildList {
                    add("${(effectiveElements.innerScale * 100f).roundToInt()}%")
                    if (isBatteryWidget && resolvedLargeStyle.batteryInsideHeightScale != null) {
                        val activeBatteryStyle = com.example.model.resolveBatteryComplicationStyle(
                            largeTileStyle = resolvedLargeStyle,
                            globalStyle = globalLargeStyle
                        )
                        val maxH = if (activeBatteryStyle is com.example.model.BatteryComplicationStyleSelection.ClassicAndroid16Pill) {
                            LargeTileCustomStyle.MAX_CLASSIC_BATTERY_INSIDE_HEIGHT_SCALE
                        } else {
                            LargeTileCustomStyle.MAX_BATTERY_INSIDE_HEIGHT_SCALE
                        }
                        val pct = (com.example.model.resolveBatteryInsideHeightScale(resolvedLargeStyle, globalLargeStyle)
                            .coerceIn(LargeTileCustomStyle.MIN_BATTERY_INSIDE_HEIGHT_SCALE, maxH) * 100f).roundToInt()
                        add("H $pct%")
                    }
                    if (effectiveElements.flipArrangement) add("Flip")
                }.joinToString(" • "),
                hasOverride = resolvedLargeStyle.compFlipArrangement != null ||
                    resolvedLargeStyle.compInnerScale != null ||
                    resolvedLargeStyle.compIndicatorThickness != null ||
                    (isBatteryWidget && resolvedLargeStyle.batteryInsideHeightScale != null),
                testTag = "unified_tile_cat_comp_inside_layout"
            ) {
                ComplicationInsideLayoutControlsContent(
                    resolved = resolvedLargeStyle,
                    effectiveElements = effectiveElements,
                    globalStyle = globalLargeStyle,
                    isBatteryWidget = isBatteryWidget,
                    onStyleChange = onLargeStyleChange
                )
            }
        )
    }

    val baseInside = currentInsideStyle ?: TileInsideStyle()
    val effectiveHideLabels = baseInside.hideLabel ?: globalHideLabels
    val effectiveLabelsInside = baseInside.labelsInside ?: globalLabelsInside
    val effectiveHideSubtitles = baseInside.hideSubtitle ?: globalHideSubtitles
    val effectiveSubtitlesInside = baseInside.subtitlesInside ?: globalSubtitlesInside
    val labelsCustomized = baseInside.hideLabel != null ||
        baseInside.labelsInside != null ||
        baseInside.hideSubtitle != null ||
        baseInside.subtitlesInside != null

    add(
        ExpressiveCategoryItem(
            id = "comp_inside_outside_text",
            label = "Outside Text",
            icon = Icons.Default.Title,
            summary = when {
                effectiveHideLabels && effectiveHideSubtitles -> "Hidden"
                effectiveHideLabels -> "No Title"
                effectiveLabelsInside -> "Inside"
                else -> "Below"
            },
            hasOverride = labelsCustomized,
            testTag = "unified_tile_cat_comp_inside_labels"
        ) {
            ComplicationOutsideTextControlsContent(
                baseInside = baseInside,
                globalHideLabels = globalHideLabels,
                globalLabelsInside = globalLabelsInside,
                globalHideSubtitles = globalHideSubtitles,
                globalSubtitlesInside = globalSubtitlesInside,
                onInsideStyleChange = onInsideStyleChange
            )
        }
    )

    if (includeClassicIconPosAndBackdrop) {
        val classicItems = buildTileInsideCategoryItems(
            tileId = tileId,
            currentInsideStyle = currentInsideStyle,
            globalIconPosition = globalIconPosition,
            globalIconBgEnabled = globalIconBgEnabled,
            globalIconBgUseRounded = globalIconBgUseRounded,
            globalIconBgCornerDp = globalIconBgCornerDp,
            globalIconBgShapeId = globalIconBgShapeId,
            globalIconBgStyle = globalIconBgStyle,
            globalHideLabels = globalHideLabels,
            globalLabelsInside = globalLabelsInside,
            globalHideSubtitles = globalHideSubtitles,
            globalSubtitlesInside = globalSubtitlesInside,
            globalLabelPosition = globalLabelPosition,
            globalIconSizeDp = globalIconSizeDp,
            globalLabelSizeSp = globalLabelSizeSp,
            globalIconOffsetPaddingDp = globalIconOffsetPaddingDp,
            globalLabelOffsetPaddingDp = globalLabelOffsetPaddingDp,
            allShapes = allShapes,
            tagPrefix = "unified_tile_cat_inside",
            onInsideStyleChange = onInsideStyleChange
        )
        addAll(classicItems.filter { it.id == "inside_icon_pos" || it.id == "inside_icon_bg" })
    }
}

private fun isElementVisible(
    cfg: ResolvedComplicationElementsConfig,
    key: ComplicationElementToggleKey
): Boolean = when (key) {
    ComplicationElementToggleKey.ICON -> cfg.showIcon
    ComplicationElementToggleKey.TITLE -> cfg.showTitle
    ComplicationElementToggleKey.VALUE -> cfg.showValue
    ComplicationElementToggleKey.INDICATOR -> cfg.showIndicator
    ComplicationElementToggleKey.SECONDARY_META -> cfg.showSecondaryMeta
}

private fun updateElementVisibility(
    resolved: LargeTileCustomStyle,
    globalStyle: LargeTileCustomStyle?,
    key: ComplicationElementToggleKey,
    visible: Boolean
): LargeTileCustomStyle {
    val globalCfg = resolveComplicationElementsConfig(globalStyle, null)
    val globalDefault = isElementVisible(globalCfg, key)
    val nextVal: Boolean? = if (globalStyle != null && visible == globalDefault) {
        null
    } else if (globalStyle == null && visible) {
        null
    } else {
        visible
    }
    return when (key) {
        ComplicationElementToggleKey.ICON -> resolved.copy(compShowIcon = nextVal)
        ComplicationElementToggleKey.TITLE -> resolved.copy(compShowTitle = nextVal)
        ComplicationElementToggleKey.VALUE -> resolved.copy(compShowValue = nextVal)
        ComplicationElementToggleKey.INDICATOR -> resolved.copy(compShowIndicator = nextVal)
        ComplicationElementToggleKey.SECONDARY_META -> resolved.copy(compShowSecondaryMeta = nextVal)
    }
}

// ============================================================================
// Complication Style Picker & Style-Specific Controls
// ============================================================================

/**
 * Size-specific complication style button grid.
 * Each complication style renders as its own tactile Expressive button card with a dedicated
 * miniature layout schematic, style badge icon, and clear active pill state.
 */
@Composable
internal fun ComplicationSizeStyleControlsContent(
    bucket: ComplicationSizeBucket,
    resolved: LargeTileCustomStyle,
    effectiveStyle: ComplicationLayoutStyle,
    effectiveQqs2x1Config: ResolvedQqsRow2x1ComplicationConfig,
    globalStyle: LargeTileCustomStyle?,
    onStyleChange: (LargeTileCustomStyle?) -> Unit,
    tagPrefix: String = "comp_style"
) {
    val scheme = MaterialTheme.colorScheme
    val bucketStyles = remember(bucket) { ComplicationLayoutStyle.stylesForBucket(bucket) }
    val globalHorizLine = globalStyle?.qqsRow2x1HorizontalLine == true
    val globalPerimeter = globalStyle?.qqsRow2x1PerimeterProgress == true

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${bucket.label} Styles",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = scheme.onSurface
                )
                Text(
                    text = "Each style unlocks its own tailored controls button in this tab",
                    fontSize = 11.sp,
                    color = scheme.onSurfaceVariant
                )
            }
            Surface(
                shape = RoundedCornerShape(percent = 50),
                color = scheme.primaryContainer,
                modifier = Modifier.testTag("${tagPrefix}_bucket_badge_${bucket.id}")
            ) {
                Text(
                    text = bucket.shortLabel,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = scheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        // Tactile 2-column Expressive button grid — distinct button for every style
        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("${tagPrefix}_list_${bucket.id}")
        ) {
            bucketStyles.chunked(2).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    rowItems.forEach { styleOption ->
                        val isSelected = effectiveStyle == styleOption
                        Surface(
                            onClick = {
                                val updated = updateComplicationStyleForBucket(
                                    current = resolved,
                                    bucket = bucket,
                                    selectedStyle = styleOption,
                                    globalStyle = globalStyle
                                )
                                onStyleChange(updated.takeIf { !it.isDefault })
                            },
                            shape = RoundedCornerShape(16.dp),
                            color = if (isSelected) {
                                scheme.primaryContainer.copy(alpha = 0.72f)
                            } else {
                                ExpressiveTheme.colors.nestedElementSurface
                            },
                            border = if (isSelected) {
                                BorderStroke(1.5.dp, scheme.primary)
                            } else null,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 96.dp)
                                .testTag("${tagPrefix}_option_${styleOption.id}")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 9.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    ComplicationStyleSchematicPreview(
                                        style = styleOption,
                                        bucket = bucket,
                                        isSelected = isSelected
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (isSelected) scheme.primary else ExpressiveTheme.colors.cardSurface
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (isSelected) Icons.Default.Check else iconForComplicationLayoutStyle(styleOption),
                                            contentDescription = if (isSelected) "Selected" else styleOption.label,
                                            tint = if (isSelected) scheme.onPrimary else scheme.onSurfaceVariant,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                    Text(
                                        text = styleOption.label,
                                        fontSize = 12.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                        color = if (isSelected) scheme.onPrimaryContainer else scheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = styleOption.description,
                                        fontSize = 10.sp,
                                        lineHeight = 12.5.sp,
                                        color = if (isSelected) {
                                            scheme.onPrimaryContainer.copy(alpha = 0.80f)
                                        } else {
                                            scheme.onSurfaceVariant
                                        },
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                    if (rowItems.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        // Inline QQS Row 2×1 quick toggles when QQS Row is active
        AnimatedVisibility(
            visible = bucket == ComplicationSizeBucket.WIDE_2X1 &&
                effectiveStyle == ComplicationLayoutStyle.QQS_ROW_2X1
        ) {
            QqsRow2x1ProgressSwitchesBlock(
                resolved = resolved,
                effectiveQqs2x1Config = effectiveQqs2x1Config,
                globalStyle = globalStyle,
                globalHorizLine = globalHorizLine,
                globalPerimeter = globalPerimeter,
                tagPrefix = tagPrefix,
                onStyleChange = onStyleChange
            )
        }
    }
}

@Composable
private fun QqsRow2x1ProgressSwitchesBlock(
    resolved: LargeTileCustomStyle,
    effectiveQqs2x1Config: ResolvedQqsRow2x1ComplicationConfig,
    globalStyle: LargeTileCustomStyle?,
    globalHorizLine: Boolean,
    globalPerimeter: Boolean,
    tagPrefix: String,
    onStyleChange: (LargeTileCustomStyle?) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = "QQS Row Progress Options",
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = scheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 2.dp, bottom = 2.dp)
        )
        ExpressiveGroupedSwitchCard(
            title = "Horizontal Progress Line",
            subtitle = "Show a horizontal progress bar inside the 2×1 complication card",
            checked = effectiveQqs2x1Config.useHorizontalLine,
            shape = expressiveGroupedCardShape(0, 2),
            switchTestTag = if (tagPrefix == "global_comp_style") {
                "global_style_comp_2x1_horizontal_line_toggle"
            } else {
                "comp_2x1_qqs_row_horizontal_line_switch"
            },
            onCheckedChange = { checked ->
                val nextVal = if (globalStyle != null && checked == globalHorizLine) {
                    null
                } else if (globalStyle == null && !checked) {
                    null
                } else {
                    checked
                }
                val updated = resolved.copy(qqsRow2x1HorizontalLine = nextVal)
                onStyleChange(updated.takeIf { !it.isDefault })
            }
        )
        ExpressiveGroupedSwitchCard(
            title = "Progress Bar Around 2×1 Tiles",
            subtitle = "Draw the complication progress bar around the outer edge of the 2×1 tile",
            checked = effectiveQqs2x1Config.usePerimeterProgress,
            shape = expressiveGroupedCardShape(1, 2),
            switchTestTag = if (tagPrefix == "global_comp_style") {
                "global_style_comp_2x1_perimeter_progress_toggle"
            } else {
                "comp_2x1_qqs_row_perimeter_progress_switch"
            },
            onCheckedChange = { checked ->
                val nextVal = if (globalStyle != null && checked == globalPerimeter) {
                    null
                } else if (globalStyle == null && !checked) {
                    null
                } else {
                    checked
                }
                val updated = resolved.copy(qqsRow2x1PerimeterProgress = nextVal)
                onStyleChange(updated.takeIf { !it.isDefault })
            }
        )
    }
}

/**
 * Tailored controls opened by the style-specific button in the `Style` tab.
 * Each [ComplicationStyleControlKind] renders controls bespoke to that style's visual anatomy.
 */
@Composable
internal fun ComplicationStyleSpecificControlsContent(
    style: ComplicationLayoutStyle,
    bucket: ComplicationSizeBucket,
    resolved: LargeTileCustomStyle,
    effectiveQqs2x1Config: ResolvedQqsRow2x1ComplicationConfig,
    effectiveElements: ResolvedComplicationElementsConfig,
    globalStyle: LargeTileCustomStyle?,
    onStyleChange: (LargeTileCustomStyle?) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val globalElements = resolveComplicationElementsConfig(globalStyle, null)

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.testTag("comp_style_specific_panel_${style.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${style.label} Controls",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = scheme.onSurface
                )
                Text(
                    text = style.description,
                    fontSize = 11.sp,
                    color = scheme.onSurfaceVariant,
                    maxLines = 2
                )
            }
            Surface(
                shape = RoundedCornerShape(percent = 50),
                color = scheme.primaryContainer
            ) {
                Text(
                    text = bucket.shortLabel,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = scheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        when (style.controlKind) {
            ComplicationStyleControlKind.QQS_ROW_2X1 -> {
                QqsRow2x1ProgressSwitchesBlock(
                    resolved = resolved,
                    effectiveQqs2x1Config = effectiveQqs2x1Config,
                    globalStyle = globalStyle,
                    globalHorizLine = globalStyle?.qqsRow2x1HorizontalLine == true,
                    globalPerimeter = globalStyle?.qqsRow2x1PerimeterProgress == true,
                    tagPrefix = "comp_style",
                    onStyleChange = onStyleChange
                )
                IndicatorWeightSelector(
                    label = "Progress Bar Weight",
                    selected = effectiveElements.indicatorThickness,
                    tagPrefix = "comp_style_thickness",
                    onSelect = { next ->
                        val nextVal = if (globalStyle != null && next == globalElements.indicatorThickness) null
                        else if (globalStyle == null && next == ComplicationIndicatorThickness.REGULAR) null
                        else next.value
                        onStyleChange(resolved.copy(compIndicatorThickness = nextVal).takeIf { !it.isDefault })
                    }
                )
                ExpressiveGroupedSwitchCard(
                    title = "Swap Icon & Text Sides",
                    subtitle = "Place the icon ring on the right and text readout on the left",
                    checked = effectiveElements.flipArrangement,
                    shape = RoundedCornerShape(16.dp),
                    switchTestTag = "comp_style_flip_switch",
                    onCheckedChange = { checked ->
                        val nextVal = if (globalStyle != null && checked == globalElements.flipArrangement) null
                        else if (globalStyle == null && !checked) null
                        else checked
                        onStyleChange(resolved.copy(compFlipArrangement = nextVal).takeIf { !it.isDefault })
                    }
                )
            }

            ComplicationStyleControlKind.RING_ARC -> {
                IndicatorWeightSelector(
                    label = "Ring Arc Thickness",
                    selected = effectiveElements.indicatorThickness,
                    tagPrefix = "comp_style_thickness",
                    onSelect = { next ->
                        val nextVal = if (globalStyle != null && next == globalElements.indicatorThickness) null
                        else if (globalStyle == null && next == ComplicationIndicatorThickness.REGULAR) null
                        else next.value
                        onStyleChange(resolved.copy(compIndicatorThickness = nextVal).takeIf { !it.isDefault })
                    }
                )
                ExpressiveGroupedSwitchCard(
                    title = "Invert Ring & Value Order",
                    subtitle = "Flip the ring gauge position relative to the title and readout",
                    checked = effectiveElements.flipArrangement,
                    shape = RoundedCornerShape(16.dp),
                    switchTestTag = "comp_style_flip_switch",
                    onCheckedChange = { checked ->
                        val nextVal = if (globalStyle != null && checked == globalElements.flipArrangement) null
                        else if (globalStyle == null && !checked) null
                        else checked
                        onStyleChange(resolved.copy(compFlipArrangement = nextVal).takeIf { !it.isDefault })
                    }
                )
            }

            ComplicationStyleControlKind.DIAL_BAR -> {
                IndicatorWeightSelector(
                    label = "Edge / Rail Thickness",
                    selected = effectiveElements.indicatorThickness,
                    tagPrefix = "comp_style_thickness",
                    onSelect = { next ->
                        val nextVal = if (globalStyle != null && next == globalElements.indicatorThickness) null
                        else if (globalStyle == null && next == ComplicationIndicatorThickness.REGULAR) null
                        else next.value
                        onStyleChange(resolved.copy(compIndicatorThickness = nextVal).takeIf { !it.isDefault })
                    }
                )
                ExpressiveGroupedSwitchCard(
                    title = "Mirror Bar & Icon Anchor",
                    subtitle = "Swap edge bar and icon placement to the opposite side",
                    checked = effectiveElements.flipArrangement,
                    shape = RoundedCornerShape(16.dp),
                    switchTestTag = "comp_style_flip_switch",
                    onCheckedChange = { checked ->
                        val nextVal = if (globalStyle != null && checked == globalElements.flipArrangement) null
                        else if (globalStyle == null && !checked) null
                        else checked
                        onStyleChange(resolved.copy(compFlipArrangement = nextVal).takeIf { !it.isDefault })
                    }
                )
            }

            ComplicationStyleControlKind.LEVEL_FILL -> {
                AccentFillStyleSelector(
                    label = "Fill Intensity",
                    selected = effectiveElements.accentFillStyle,
                    tagPrefix = "comp_style_fill_intensity",
                    onSelect = { next ->
                        val nextVal = if (globalStyle != null && next == globalElements.accentFillStyle) null
                        else if (globalStyle == null && next == ComplicationAccentFillStyle.TONAL) null
                        else next.value
                        onStyleChange(resolved.copy(compAccentFillStyle = nextVal).takeIf { !it.isDefault })
                    }
                )
                IndicatorWeightSelector(
                    label = "Leading Edge Weight",
                    selected = effectiveElements.indicatorThickness,
                    tagPrefix = "comp_style_thickness",
                    onSelect = { next ->
                        val nextVal = if (globalStyle != null && next == globalElements.indicatorThickness) null
                        else if (globalStyle == null && next == ComplicationIndicatorThickness.REGULAR) null
                        else next.value
                        onStyleChange(resolved.copy(compIndicatorThickness = nextVal).takeIf { !it.isDefault })
                    }
                )
                ExpressiveGroupedSwitchCard(
                    title = "Reverse Fill Direction",
                    subtitle = "Sweep progress fill from the opposite edge of the tile",
                    checked = effectiveElements.flipArrangement,
                    shape = RoundedCornerShape(16.dp),
                    switchTestTag = "comp_style_flip_switch",
                    onCheckedChange = { checked ->
                        val nextVal = if (globalStyle != null && checked == globalElements.flipArrangement) null
                        else if (globalStyle == null && !checked) null
                        else checked
                        onStyleChange(resolved.copy(compFlipArrangement = nextVal).takeIf { !it.isDefault })
                    }
                )
            }

            ComplicationStyleControlKind.SPLIT_METER -> {
                IndicatorWeightSelector(
                    label = "Block / Divider Weight",
                    selected = effectiveElements.indicatorThickness,
                    tagPrefix = "comp_style_thickness",
                    onSelect = { next ->
                        val nextVal = if (globalStyle != null && next == globalElements.indicatorThickness) null
                        else if (globalStyle == null && next == ComplicationIndicatorThickness.REGULAR) null
                        else next.value
                        onStyleChange(resolved.copy(compIndicatorThickness = nextVal).takeIf { !it.isDefault })
                    }
                )
                AccentFillStyleSelector(
                    label = "Zone Surface Tint",
                    selected = effectiveElements.accentFillStyle,
                    tagPrefix = "comp_style_fill_intensity",
                    onSelect = { next ->
                        val nextVal = if (globalStyle != null && next == globalElements.accentFillStyle) null
                        else if (globalStyle == null && next == ComplicationAccentFillStyle.TONAL) null
                        else next.value
                        onStyleChange(resolved.copy(compAccentFillStyle = nextVal).takeIf { !it.isDefault })
                    }
                )
                ExpressiveGroupedSwitchCard(
                    title = "Flip Split Zones",
                    subtitle = "Swap the primary header/value and stepped meter zones",
                    checked = effectiveElements.flipArrangement,
                    shape = RoundedCornerShape(16.dp),
                    switchTestTag = "comp_style_flip_switch",
                    onCheckedChange = { checked ->
                        val nextVal = if (globalStyle != null && checked == globalElements.flipArrangement) null
                        else if (globalStyle == null && !checked) null
                        else checked
                        onStyleChange(resolved.copy(compFlipArrangement = nextVal).takeIf { !it.isDefault })
                    }
                )
            }

            ComplicationStyleControlKind.ACTION_RAIL -> {
                ExpressiveGroupedSwitchCard(
                    title = "Pin Action Rail to Leading Edge",
                    subtitle = "Swap the content column and action rail sides horizontally",
                    checked = effectiveElements.flipArrangement,
                    shape = RoundedCornerShape(16.dp),
                    switchTestTag = "comp_style_flip_switch",
                    onCheckedChange = { checked ->
                        val nextVal = if (globalStyle != null && checked == globalElements.flipArrangement) null
                        else if (globalStyle == null && !checked) null
                        else checked
                        onStyleChange(resolved.copy(compFlipArrangement = nextVal).takeIf { !it.isDefault })
                    }
                )
                IndicatorWeightSelector(
                    label = "Progress Indicator Weight",
                    selected = effectiveElements.indicatorThickness,
                    tagPrefix = "comp_style_thickness",
                    onSelect = { next ->
                        val nextVal = if (globalStyle != null && next == globalElements.indicatorThickness) null
                        else if (globalStyle == null && next == ComplicationIndicatorThickness.REGULAR) null
                        else next.value
                        onStyleChange(resolved.copy(compIndicatorThickness = nextVal).takeIf { !it.isDefault })
                    }
                )
                InnerScaleSliderCard(
                    innerScale = effectiveElements.innerScale,
                    globalInnerScale = globalElements.innerScale,
                    hasGlobal = globalStyle != null,
                    sliderTestTag = "comp_style_inner_scale_slider",
                    onScaleChange = { nextVal ->
                        onStyleChange(resolved.copy(compInnerScale = nextVal).takeIf { !it.isDefault })
                    }
                )
            }

            ComplicationStyleControlKind.DEFAULT -> {
                IndicatorWeightSelector(
                    label = "Progress Arc Weight",
                    selected = effectiveElements.indicatorThickness,
                    tagPrefix = "comp_style_thickness",
                    onSelect = { next ->
                        val nextVal = if (globalStyle != null && next == globalElements.indicatorThickness) null
                        else if (globalStyle == null && next == ComplicationIndicatorThickness.REGULAR) null
                        else next.value
                        onStyleChange(resolved.copy(compIndicatorThickness = nextVal).takeIf { !it.isDefault })
                    }
                )
                InnerScaleSliderCard(
                    innerScale = effectiveElements.innerScale,
                    globalInnerScale = globalElements.innerScale,
                    hasGlobal = globalStyle != null,
                    sliderTestTag = "comp_style_inner_scale_slider",
                    onScaleChange = { nextVal ->
                        onStyleChange(resolved.copy(compInnerScale = nextVal).takeIf { !it.isDefault })
                    }
                )
            }
        }
    }
}

// ============================================================================
// Visualizer Style Picker & Per-Style Controls
// ============================================================================

@Composable
internal fun VisualizerStylePickerControlsContent(
    resolved: LargeTileCustomStyle,
    effectiveConfig: ResolvedVisualizerConfig,
    globalStyle: LargeTileCustomStyle?,
    onStyleChange: (LargeTileCustomStyle?) -> Unit,
    tagPrefix: String = "visualizer_style"
) {
    val scheme = MaterialTheme.colorScheme
    val styles = VisualizerComplicationStyle.entries
    val globalVisStyle = VisualizerComplicationStyle.fromId(globalStyle?.visualizerStyleId)
    val liveVisFrame by AudioVisualizerCaptureEngine.frame.collectAsState()
    val requestAudioPermission = rememberRequestAudioPermissionAction()

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (!liveVisFrame.hasPermission && tagPrefix == "visualizer_style") {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = ExpressiveTheme.colors.nestedElementSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("visualizer_permission_prompt_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Live Audio Access Needed",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = scheme.onSurface
                        )
                        Text(
                            text = "Allow audio permission so the visualizer reacts dynamically to real playing music",
                            fontSize = 10.5.sp,
                            color = scheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        onClick = requestAudioPermission,
                        shape = RoundedCornerShape(percent = 50),
                        color = ExpressiveTheme.colors.buttonPrimary,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("visualizer_style_allow_audio_btn")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = "Allow",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = scheme.onPrimary
                            )
                        }
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = "Visualizer Style",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = scheme.onSurface
            )
            Text(
                text = "Reacts dynamically to live playing audio; shows a calm centered icon when idle",
                fontSize = 11.sp,
                color = scheme.onSurfaceVariant
            )
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("${tagPrefix}_list")
        ) {
            styles.chunked(2).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    rowItems.forEach { visStyle ->
                        val isSelected = effectiveConfig.style == visStyle
                        Surface(
                            onClick = {
                                val nextId = if (globalStyle != null && visStyle == globalVisStyle) {
                                    null
                                } else if (globalStyle == null && visStyle == VisualizerComplicationStyle.VERTICAL_BARS) {
                                    null
                                } else {
                                    visStyle.id
                                }
                                val updated = resolved.copy(visualizerStyleId = nextId)
                                onStyleChange(updated.takeIf { !it.isDefault })
                            },
                            shape = RoundedCornerShape(16.dp),
                            color = if (isSelected) {
                                scheme.primaryContainer.copy(alpha = 0.72f)
                            } else {
                                ExpressiveTheme.colors.nestedElementSurface
                            },
                            border = if (isSelected) BorderStroke(1.5.dp, scheme.primary) else null,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 92.dp)
                                .testTag("${tagPrefix}_option_${visStyle.id}")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 9.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    VisualizerStyleSchematicIcon(
                                        style = visStyle,
                                        isSelected = isSelected
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (isSelected) scheme.primary else ExpressiveTheme.colors.cardSurface
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (isSelected) Icons.Default.Check else iconForVisualizerStyle(visStyle),
                                            contentDescription = if (isSelected) "Selected" else visStyle.label,
                                            tint = if (isSelected) scheme.onPrimary else scheme.onSurfaceVariant,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                    Text(
                                        text = visStyle.label,
                                        fontSize = 12.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                        color = if (isSelected) scheme.onPrimaryContainer else scheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = visStyle.description,
                                        fontSize = 10.sp,
                                        lineHeight = 12.5.sp,
                                        color = if (isSelected) {
                                            scheme.onPrimaryContainer.copy(alpha = 0.80f)
                                        } else {
                                            scheme.onSurfaceVariant
                                        },
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                    if (rowItems.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
internal fun MediaLongStylePickerControlsContent(
    resolved: LargeTileCustomStyle,
    effectiveStyle: MediaLongComplicationStyle,
    globalStyle: LargeTileCustomStyle?,
    onStyleChange: (LargeTileCustomStyle?) -> Unit,
    tagPrefix: String = "media_long_style"
) {
    val scheme = MaterialTheme.colorScheme
    val globalLongStyle = MediaLongComplicationStyle.fromId(globalStyle?.mediaLongStyleId)
    val styles = MediaLongComplicationStyle.entries

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.testTag("${tagPrefix}_panel")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = "Media Player Long Style",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = scheme.onSurface
            )
            Text(
                text = "Choose how long media player complications (2×1, 3×1, 4×1, 3×2, 4×2) render artwork, scrubbers, and controls",
                fontSize = 11.sp,
                color = scheme.onSurfaceVariant
            )
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("${tagPrefix}_list")
        ) {
            styles.chunked(2).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    rowItems.forEach { styleOption ->
                        val isSelected = effectiveStyle == styleOption
                        Surface(
                            onClick = {
                                val nextId = if (globalStyle != null && styleOption == globalLongStyle) {
                                    null
                                } else if (globalStyle == null && styleOption == MediaLongComplicationStyle.DEFAULT) {
                                    null
                                } else {
                                    styleOption.id
                                }
                                val updated = resolved.copy(mediaLongStyleId = nextId)
                                onStyleChange(updated.takeIf { !it.isDefault })
                            },
                            shape = RoundedCornerShape(16.dp),
                            color = if (isSelected) {
                                scheme.primaryContainer.copy(alpha = 0.72f)
                            } else {
                                ExpressiveTheme.colors.nestedElementSurface
                            },
                            border = if (isSelected) BorderStroke(1.5.dp, scheme.primary) else null,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 96.dp)
                                .testTag("${tagPrefix}_option_${styleOption.id}")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 9.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    MediaLongStyleSchematicIcon(
                                        style = styleOption,
                                        isSelected = isSelected
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (isSelected) scheme.primary else ExpressiveTheme.colors.cardSurface
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (isSelected) Icons.Default.Check else Icons.Default.MusicNote,
                                            contentDescription = if (isSelected) "Selected" else styleOption.label,
                                            tint = if (isSelected) scheme.onPrimary else scheme.onSurfaceVariant,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                    Text(
                                        text = styleOption.label,
                                        fontSize = 12.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                        color = if (isSelected) scheme.onPrimaryContainer else scheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = styleOption.description,
                                        fontSize = 10.sp,
                                        lineHeight = 12.5.sp,
                                        color = if (isSelected) {
                                            scheme.onPrimaryContainer.copy(alpha = 0.80f)
                                        } else {
                                            scheme.onSurfaceVariant
                                        },
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                    if (rowItems.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
internal fun VisualizerStyleSpecificControlsContent(
    activeStyle: VisualizerComplicationStyle,
    resolved: LargeTileCustomStyle,
    effectiveConfig: ResolvedVisualizerConfig,
    effectiveElements: ResolvedComplicationElementsConfig,
    globalStyle: LargeTileCustomStyle?,
    onStyleChange: (LargeTileCustomStyle?) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val globalDensity = VisualizerDensityLevel.fromValue(globalStyle?.visualizerDensity)
    val globalRounded = globalStyle?.visualizerRoundedCaps ?: true
    val globalElements = resolveComplicationElementsConfig(globalStyle, null)

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.testTag("visualizer_style_specific_panel_${activeStyle.id}")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = "${activeStyle.label} Settings",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = scheme.onSurface
            )
            Text(
                text = activeStyle.description,
                fontSize = 11.sp,
                color = scheme.onSurfaceVariant
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(
                text = when (activeStyle) {
                    VisualizerComplicationStyle.SMOOTH_WAVEFORM -> "Wave Harmonic Detail"
                    VisualizerComplicationStyle.RADIAL_ARC -> "Radial Ray Count"
                    VisualizerComplicationStyle.EQUALIZER_BLOCKS -> "Equalizer Column Density"
                    else -> "Spectrum Bar Density"
                },
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = scheme.onSurface
            )
            ExpressiveSegmentedOptionRow(
                options = VisualizerDensityLevel.entries.map { it to it.label },
                selected = effectiveConfig.density,
                tagPrefix = "visualizer_density",
                onSelect = { next ->
                    val nextVal = if (globalStyle != null && next == globalDensity) {
                        null
                    } else if (globalStyle == null && next == VisualizerDensityLevel.BALANCED) {
                        null
                    } else {
                        next.value
                    }
                    onStyleChange(resolved.copy(visualizerDensity = nextVal).takeIf { !it.isDefault })
                }
            )
        }

        if (activeStyle == VisualizerComplicationStyle.SMOOTH_WAVEFORM || activeStyle == VisualizerComplicationStyle.RADIAL_ARC) {
            IndicatorWeightSelector(
                label = if (activeStyle == VisualizerComplicationStyle.SMOOTH_WAVEFORM) "Wave Stroke Weight" else "Ray Stroke Weight",
                selected = effectiveElements.indicatorThickness,
                tagPrefix = "comp_style_thickness",
                onSelect = { next ->
                    val nextVal = if (globalStyle != null && next == globalElements.indicatorThickness) null
                    else if (globalStyle == null && next == ComplicationIndicatorThickness.REGULAR) null
                    else next.value
                    onStyleChange(resolved.copy(compIndicatorThickness = nextVal).takeIf { !it.isDefault })
                }
            )
        }

        if (activeStyle != VisualizerComplicationStyle.SMOOTH_WAVEFORM) {
            ExpressiveGroupedSwitchCard(
                title = when (activeStyle) {
                    VisualizerComplicationStyle.EQUALIZER_BLOCKS -> "Rounded LED Blocks"
                    VisualizerComplicationStyle.RADIAL_ARC -> "Rounded Ray Tips"
                    else -> "Rounded Bar Caps"
                },
                subtitle = "Use smooth capsule tips instead of sharp geometric edges",
                checked = effectiveConfig.roundedCaps,
                shape = RoundedCornerShape(16.dp),
                switchTestTag = "visualizer_rounded_caps_switch",
                onCheckedChange = { checked ->
                    val nextVal = if (globalStyle != null && checked == globalRounded) {
                        null
                    } else if (globalStyle == null && checked) {
                        null
                    } else {
                        checked
                    }
                    onStyleChange(resolved.copy(visualizerRoundedCaps = nextVal).takeIf { !it.isDefault })
                }
            )
        }

        if (activeStyle == VisualizerComplicationStyle.VERTICAL_BARS ||
            activeStyle == VisualizerComplicationStyle.EQUALIZER_BLOCKS ||
            activeStyle == VisualizerComplicationStyle.RADIAL_ARC
        ) {
            ExpressiveGroupedSwitchCard(
                title = if (activeStyle == VisualizerComplicationStyle.RADIAL_ARC) {
                    "Reverse Radial Sweep"
                } else {
                    "Top-Down Drop Bars"
                },
                subtitle = if (activeStyle == VisualizerComplicationStyle.RADIAL_ARC) {
                    "Sweep spectrum harmonics counter-clockwise around the core"
                } else {
                    "Anchor spectrum columns from the top edge downward"
                },
                checked = effectiveElements.flipArrangement,
                shape = RoundedCornerShape(16.dp),
                switchTestTag = "comp_style_flip_switch",
                onCheckedChange = { checked ->
                    val nextVal = if (globalStyle != null && checked == globalElements.flipArrangement) null
                    else if (globalStyle == null && !checked) null
                    else checked
                    onStyleChange(resolved.copy(compFlipArrangement = nextVal).takeIf { !it.isDefault })
                }
            )
        }
    }
}

@Composable
internal fun VisualizerMotionControlsContent(
    resolved: LargeTileCustomStyle,
    effectiveConfig: ResolvedVisualizerConfig,
    globalStyle: LargeTileCustomStyle?,
    onStyleChange: (LargeTileCustomStyle?) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val globalEnergy = VisualizerEnergyLevel.fromValue(globalStyle?.visualizerEnergy)
    val globalTrackInfo = globalStyle?.visualizerShowTrackInfo ?: false

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(
                text = "Audio Response Sensitivity",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = scheme.onSurface
            )
            ExpressiveSegmentedOptionRow(
                options = VisualizerEnergyLevel.entries.map { it to it.label },
                selected = effectiveConfig.energy,
                tagPrefix = "visualizer_energy",
                onSelect = { next ->
                    val nextVal = if (globalStyle != null && next == globalEnergy) {
                        null
                    } else if (globalStyle == null && next == VisualizerEnergyLevel.DYNAMIC) {
                        null
                    } else {
                        next.value
                    }
                    onStyleChange(resolved.copy(visualizerEnergy = nextVal).takeIf { !it.isDefault })
                }
            )
        }

        ExpressiveGroupedSwitchCard(
            title = "Show Track Info Overlay",
            subtitle = "Display active song title pill on medium and large visualizer tiles",
            checked = effectiveConfig.showTrackInfo,
            shape = RoundedCornerShape(16.dp),
            switchTestTag = "visualizer_track_info_switch",
            onCheckedChange = { checked ->
                val nextVal = if (globalStyle != null && checked == globalTrackInfo) {
                    null
                } else if (globalStyle == null && !checked) {
                    null
                } else {
                    checked
                }
                onStyleChange(resolved.copy(visualizerShowTrackInfo = nextVal).takeIf { !it.isDefault })
            }
        )
    }
}

// ============================================================================
// Complication `Inside` Tab Panel Contents
// ============================================================================

@Composable
internal fun ComplicationInsideElementsControlsContent(
    tileId: String,
    tileLabel: String,
    isVisualizerComplication: Boolean,
    resolved: LargeTileCustomStyle,
    effectiveElements: ResolvedComplicationElementsConfig,
    globalStyle: LargeTileCustomStyle?,
    onStyleChange: (LargeTileCustomStyle?) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val specs = remember(tileId, isVisualizerComplication) {
        complicationInsideElementsFor(tileId, isVisualizerComplication)
    }
    val hasHidden = specs.any { !isElementVisible(effectiveElements, it.key) }

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.testTag("comp_inside_elements_panel_$tileId")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${tileLabel.ifBlank { "Complication" }} Elements",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = scheme.onSurface
                )
                Text(
                    text = "Turn off any unneeded internal icons, labels, readouts, or meters",
                    fontSize = 11.sp,
                    color = scheme.onSurfaceVariant
                )
            }
            if (hasHidden) {
                Surface(
                    onClick = {
                        val updated = resolved.copy(
                            compShowIcon = if (globalStyle?.compShowIcon == false) true else null,
                            compShowTitle = if (globalStyle?.compShowTitle == false) true else null,
                            compShowValue = if (globalStyle?.compShowValue == false) true else null,
                            compShowIndicator = if (globalStyle?.compShowIndicator == false) true else null,
                            compShowSecondaryMeta = if (globalStyle?.compShowSecondaryMeta == false) true else null
                        )
                        onStyleChange(updated.takeIf { !it.isDefault })
                    },
                    shape = RoundedCornerShape(percent = 50),
                    color = ExpressiveTheme.colors.buttonTertiarySubtle,
                    modifier = Modifier
                        .heightIn(min = 34.dp)
                        .testTag("comp_inside_show_all_btn")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = "Show All",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = scheme.onTertiaryContainer
                        )
                    }
                }
            }
        }

        // Quick clutter-reduction preset pills
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val isFull = !hasHidden
            val isMinimal = if (isVisualizerComplication) {
                effectiveElements.showIcon && !effectiveElements.showSecondaryMeta && !effectiveElements.showIndicator
            } else {
                effectiveElements.showIcon && effectiveElements.showValue && !effectiveElements.showTitle && !effectiveElements.showSecondaryMeta
            }
            val isUltraClean = if (isVisualizerComplication) {
                !effectiveElements.showIcon && !effectiveElements.showIndicator && !effectiveElements.showSecondaryMeta
            } else {
                !effectiveElements.showIcon && !effectiveElements.showTitle && effectiveElements.showValue && !effectiveElements.showSecondaryMeta
            }

            QuickPresetPill(
                label = "Full",
                selected = isFull,
                testTag = "comp_inside_preset_full",
                modifier = Modifier.weight(1f),
                onClick = {
                    val updated = resolved.copy(
                        compShowIcon = if (globalStyle?.compShowIcon == false) true else null,
                        compShowTitle = if (globalStyle?.compShowTitle == false) true else null,
                        compShowValue = if (globalStyle?.compShowValue == false) true else null,
                        compShowIndicator = if (globalStyle?.compShowIndicator == false) true else null,
                        compShowSecondaryMeta = if (globalStyle?.compShowSecondaryMeta == false) true else null
                    )
                    onStyleChange(updated.takeIf { !it.isDefault })
                }
            )
            QuickPresetPill(
                label = "Minimal",
                selected = isMinimal,
                testTag = "comp_inside_preset_minimal",
                modifier = Modifier.weight(1f),
                onClick = {
                    val updated = if (isVisualizerComplication) {
                        resolved.copy(
                            compShowIcon = true,
                            compShowIndicator = false,
                            compShowSecondaryMeta = false,
                            compShowTitle = false
                        )
                    } else {
                        resolved.copy(
                            compShowIcon = true,
                            compShowTitle = false,
                            compShowValue = true,
                            compShowIndicator = true,
                            compShowSecondaryMeta = false
                        )
                    }
                    onStyleChange(updated.takeIf { !it.isDefault })
                }
            )
            QuickPresetPill(
                label = if (isVisualizerComplication) "Pure Wave" else "Value Only",
                selected = isUltraClean,
                testTag = "comp_inside_preset_clean",
                modifier = Modifier.weight(1f),
                onClick = {
                    val updated = if (isVisualizerComplication) {
                        resolved.copy(
                            compShowIcon = false,
                            compShowTitle = false,
                            compShowIndicator = false,
                            compShowSecondaryMeta = false
                        )
                    } else {
                        resolved.copy(
                            compShowIcon = false,
                            compShowTitle = false,
                            compShowValue = true,
                            compShowIndicator = false,
                            compShowSecondaryMeta = false
                        )
                    }
                    onStyleChange(updated.takeIf { !it.isDefault })
                }
            )
        }

        // Expressive grouped switch cards for every inside element
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            specs.forEachIndexed { idx, spec ->
                val isOn = isElementVisible(effectiveElements, spec.key)
                ExpressiveGroupedSwitchCard(
                    title = spec.label,
                    subtitle = spec.subtitle,
                    checked = isOn,
                    shape = expressiveGroupedCardShape(idx, specs.size),
                    switchTestTag = "comp_inside_toggle_${spec.key.id}",
                    onCheckedChange = { checked ->
                        val updated = updateElementVisibility(
                            resolved = resolved,
                            globalStyle = globalStyle,
                            key = spec.key,
                            visible = checked
                        )
                        onStyleChange(updated.takeIf { !it.isDefault })
                    }
                )
            }
        }
    }
}

@Composable
private fun QuickPresetPill(
    label: String,
    selected: Boolean,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(percent = 50),
        color = if (selected) ExpressiveTheme.colors.selectorSelected else ExpressiveTheme.colors.nestedElementSurface,
        modifier = modifier
            .heightIn(min = 38.dp)
            .testTag(testTag)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) scheme.onPrimary else scheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ComplicationInsideLayoutControlsContent(
    resolved: LargeTileCustomStyle,
    effectiveElements: ResolvedComplicationElementsConfig,
    globalStyle: LargeTileCustomStyle?,
    isBatteryWidget: Boolean = false,
    onStyleChange: (LargeTileCustomStyle?) -> Unit
) {
    val globalElements = resolveComplicationElementsConfig(globalStyle, null)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (isBatteryWidget) {
            val activeBatteryStyle = com.example.model.resolveBatteryComplicationStyle(
                largeTileStyle = resolved,
                globalStyle = globalStyle
            )
            val isClassicPillSelected =
                activeBatteryStyle is com.example.model.BatteryComplicationStyleSelection.ClassicAndroid16Pill
            val effectiveBatteryHeight = com.example.model.resolveBatteryInsideHeightScale(
                largeTileStyle = resolved,
                globalStyle = globalStyle
            )
            val globalBatteryHeight = com.example.model.resolveBatteryInsideHeightScale(
                largeTileStyle = globalStyle,
                globalStyle = null
            )
            BatteryInsideHeightSliderCard(
                heightScale = effectiveBatteryHeight,
                globalHeightScale = globalBatteryHeight,
                hasGlobal = globalStyle != null,
                isClassicPillSelected = isClassicPillSelected,
                sliderTestTag = "comp_inside_battery_height_slider",
                onHeightScaleChange = { nextVal ->
                    onStyleChange(resolved.copy(batteryInsideHeightScale = nextVal).takeIf { !it.isDefault })
                }
            )
        }

        ExpressiveGroupedSwitchCard(
            title = "Flip Internal Arrangement",
            subtitle = "Mirror icon, gauge, and metric positions inside this complication",
            checked = effectiveElements.flipArrangement,
            shape = RoundedCornerShape(16.dp),
            switchTestTag = "comp_inside_flip_switch",
            onCheckedChange = { checked ->
                val nextVal = if (globalStyle != null && checked == globalElements.flipArrangement) null
                else if (globalStyle == null && !checked) null
                else checked
                onStyleChange(resolved.copy(compFlipArrangement = nextVal).takeIf { !it.isDefault })
            }
        )

        InnerScaleSliderCard(
            innerScale = effectiveElements.innerScale,
            globalInnerScale = globalElements.innerScale,
            hasGlobal = globalStyle != null,
            sliderTestTag = "comp_inside_scale_slider",
            onScaleChange = { nextVal ->
                onStyleChange(resolved.copy(compInnerScale = nextVal).takeIf { !it.isDefault })
            }
        )

        IndicatorWeightSelector(
            label = "Indicator & Meter Weight",
            selected = effectiveElements.indicatorThickness,
            tagPrefix = "comp_inside_thickness",
            onSelect = { next ->
                val nextVal = if (globalStyle != null && next == globalElements.indicatorThickness) null
                else if (globalStyle == null && next == ComplicationIndicatorThickness.REGULAR) null
                else next.value
                onStyleChange(resolved.copy(compIndicatorThickness = nextVal).takeIf { !it.isDefault })
            }
        )
    }
}

@Composable
private fun ComplicationOutsideTextControlsContent(
    baseInside: TileInsideStyle,
    globalHideLabels: Boolean,
    globalLabelsInside: Boolean,
    globalHideSubtitles: Boolean,
    globalSubtitlesInside: Boolean,
    onInsideStyleChange: (TileInsideStyle?) -> Unit
) {
    val effectiveHideLabels = baseInside.hideLabel ?: globalHideLabels
    val effectiveLabelsInside = baseInside.labelsInside ?: globalLabelsInside
    val effectiveHideSubtitles = baseInside.hideSubtitle ?: globalHideSubtitles
    val effectiveSubtitlesInside = baseInside.subtitlesInside ?: globalSubtitlesInside

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        ExpressiveGroupedSwitchCard(
            title = "Hide Tile Label",
            subtitle = "Remove the outer complication name shown below the tile",
            checked = effectiveHideLabels,
            shape = expressiveGroupedCardShape(0, 4),
            switchTestTag = "comp_outside_hide_label_switch",
            onCheckedChange = { checked ->
                val next = baseInside.copy(hideLabel = if (checked == globalHideLabels) null else checked)
                onInsideStyleChange(next.takeIf { !it.isDefault })
            }
        )
        ExpressiveGroupedSwitchCard(
            title = "Place Label Inside Tile",
            subtitle = "Render the tile title inside the complication card instead of below",
            checked = effectiveLabelsInside,
            shape = expressiveGroupedCardShape(1, 4),
            switchTestTag = "comp_outside_labels_inside_switch",
            onCheckedChange = { checked ->
                val next = baseInside.copy(labelsInside = if (checked == globalLabelsInside) null else checked)
                onInsideStyleChange(next.takeIf { !it.isDefault })
            }
        )
        ExpressiveGroupedSwitchCard(
            title = "Hide Outer Subtitle",
            subtitle = "Hide the secondary subtitle line below the complication",
            checked = effectiveHideSubtitles,
            shape = expressiveGroupedCardShape(2, 4),
            switchTestTag = "comp_outside_hide_subtitle_switch",
            onCheckedChange = { checked ->
                val next = baseInside.copy(hideSubtitle = if (checked == globalHideSubtitles) null else checked)
                onInsideStyleChange(next.takeIf { !it.isDefault })
            }
        )
        ExpressiveGroupedSwitchCard(
            title = "Place Subtitle Inside Tile",
            subtitle = "Keep the subtitle inside the card when visible",
            checked = effectiveSubtitlesInside,
            shape = expressiveGroupedCardShape(3, 4),
            switchTestTag = "comp_outside_subtitles_inside_switch",
            onCheckedChange = { checked ->
                val next = baseInside.copy(subtitlesInside = if (checked == globalSubtitlesInside) null else checked)
                onInsideStyleChange(next.takeIf { !it.isDefault })
            }
        )
    }
}

// ============================================================================
// Global "Complication Style" Category Content (Inside Global `Style` Tab)
// ============================================================================

@Composable
internal fun GlobalComplicationStyleControlsContent(
    globalTileStyle: LargeTileCustomStyle,
    onGlobalTileStyleChange: (LargeTileCustomStyle?) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    var selectedBucket by remember { mutableStateOf(ComplicationSizeBucket.WIDE_2X1) }
    val effectiveForBucket = resolveComplicationStyleForBucket(selectedBucket, globalTileStyle, null)
    val effective2x1Config = ResolvedQqsRow2x1ComplicationConfig(
        enabled = effectiveForBucket == ComplicationLayoutStyle.QQS_ROW_2X1,
        useHorizontalLine = globalTileStyle.qqsRow2x1HorizontalLine == true,
        usePerimeterProgress = globalTileStyle.qqsRow2x1PerimeterProgress == true
    )
    val effectiveVisConfig = resolveVisualizerConfig(globalTileStyle, null)
    val effectiveElements = resolveComplicationElementsConfig(globalTileStyle, null)
    val globalActionRailActive = isGlobalActionRailEnabled(globalTileStyle)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Global one-tap "Action Rail" layout preset across all supported complication sizes
        Surface(
            onClick = {
                val updated = withGlobalActionRailEnabled(globalTileStyle, !globalActionRailActive)
                onGlobalTileStyleChange(updated.takeIf { !it.isDefault })
            },
            shape = RoundedCornerShape(16.dp),
            color = if (globalActionRailActive) {
                scheme.primaryContainer.copy(alpha = 0.72f)
            } else {
                ExpressiveTheme.colors.nestedElementSurface
            },
            border = if (globalActionRailActive) BorderStroke(1.5.dp, scheme.primary) else null,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("global_comp_style_action_rail_card")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ComplicationStyleSchematicPreview(
                    style = ComplicationLayoutStyle.ACTION_RAIL_2X2,
                    bucket = ComplicationSizeBucket.SQUARE_2X2,
                    isSelected = globalActionRailActive
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Action Rail (Global)",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (globalActionRailActive) scheme.onPrimaryContainer else scheme.onSurface
                    )
                    Text(
                        text = "Main content column with pinned trailing actions, clean zero-action expansion, and safe fallback",
                        fontSize = 11.sp,
                        lineHeight = 14.sp,
                        color = if (globalActionRailActive) {
                            scheme.onPrimaryContainer.copy(alpha = 0.84f)
                        } else {
                            scheme.onSurfaceVariant
                        },
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                ExpressiveAnimatedSwitch(
                    checked = globalActionRailActive,
                    onCheckedChange = { checked ->
                        val updated = withGlobalActionRailEnabled(globalTileStyle, checked)
                        onGlobalTileStyleChange(updated.takeIf { !it.isDefault })
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = scheme.onPrimary,
                        checkedTrackColor = scheme.primary
                    ),
                    modifier = Modifier.testTag("global_comp_style_action_rail_switch")
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(
                text = "Complication Size",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = scheme.onSurfaceVariant
            )
            val buckets = ComplicationSizeBucket.entries
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                buckets.forEachIndexed { idx, bucket ->
                    val isSelected = selectedBucket == bucket
                    val segShape = when {
                        isSelected -> RoundedCornerShape(percent = 50)
                        idx == 0 -> RoundedCornerShape(
                            topStart = CornerSize(50),
                            bottomStart = CornerSize(50),
                            topEnd = CornerSize(4.dp),
                            bottomEnd = CornerSize(4.dp)
                        )
                        idx == buckets.lastIndex -> RoundedCornerShape(
                            topStart = CornerSize(4.dp),
                            bottomStart = CornerSize(4.dp),
                            topEnd = CornerSize(50),
                            bottomEnd = CornerSize(50)
                        )
                        else -> RoundedCornerShape(4.dp)
                    }
                    Surface(
                        onClick = { selectedBucket = bucket },
                        shape = segShape,
                        color = if (isSelected) {
                            ExpressiveTheme.colors.selectorSelected
                        } else {
                            ExpressiveTheme.colors.nestedElementSurface
                        },
                        modifier = Modifier
                            .heightIn(min = 40.dp)
                            .testTag("global_comp_size_bucket_${bucket.id}")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = bucket.shortLabel,
                                fontSize = 11.5.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) scheme.onPrimary else scheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        ComplicationSizeStyleControlsContent(
            bucket = selectedBucket,
            resolved = globalTileStyle,
            effectiveStyle = effectiveForBucket,
            effectiveQqs2x1Config = effective2x1Config,
            globalStyle = null,
            onStyleChange = onGlobalTileStyleChange,
            tagPrefix = "global_comp_style"
        )

        HorizontalDivider(color = scheme.onSurface.copy(alpha = 0.08f))

        ComplicationInsideElementsControlsContent(
            tileId = "global",
            tileLabel = "Global Complication",
            isVisualizerComplication = false,
            resolved = globalTileStyle,
            effectiveElements = effectiveElements,
            globalStyle = null,
            onStyleChange = onGlobalTileStyleChange
        )

        HorizontalDivider(color = scheme.onSurface.copy(alpha = 0.08f))

        VisualizerStylePickerControlsContent(
            resolved = globalTileStyle,
            effectiveConfig = effectiveVisConfig,
            globalStyle = null,
            onStyleChange = onGlobalTileStyleChange,
            tagPrefix = "global_visualizer_style"
        )

        HorizontalDivider(color = scheme.onSurface.copy(alpha = 0.08f))

        MediaLongStylePickerControlsContent(
            resolved = globalTileStyle,
            effectiveStyle = MediaLongComplicationStyle.fromId(globalTileStyle.mediaLongStyleId),
            globalStyle = null,
            onStyleChange = onGlobalTileStyleChange,
            tagPrefix = "global_media_long_style"
        )
    }
}

// ============================================================================
// Reusable Expressive Controls & Miniature Layout Schematics
// ============================================================================

@Composable
private fun IndicatorWeightSelector(
    label: String,
    selected: ComplicationIndicatorThickness,
    tagPrefix: String,
    onSelect: (ComplicationIndicatorThickness) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = scheme.onSurface
        )
        ExpressiveSegmentedOptionRow(
            options = ComplicationIndicatorThickness.entries.map { it to it.label },
            selected = selected,
            tagPrefix = tagPrefix,
            onSelect = onSelect
        )
    }
}

@Composable
private fun AccentFillStyleSelector(
    label: String,
    selected: ComplicationAccentFillStyle,
    tagPrefix: String,
    onSelect: (ComplicationAccentFillStyle) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = scheme.onSurface
        )
        ExpressiveSegmentedOptionRow(
            options = ComplicationAccentFillStyle.entries.map { it to it.label },
            selected = selected,
            tagPrefix = tagPrefix,
            onSelect = onSelect
        )
    }
}

@Composable
private fun InnerScaleSliderCard(
    innerScale: Float,
    globalInnerScale: Float,
    hasGlobal: Boolean,
    sliderTestTag: String,
    onScaleChange: (Float?) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ExpressiveTheme.colors.nestedElementSurface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                    Text(
                        text = "Inner Content Scale",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = scheme.onSurface
                    )
                    Text(
                        text = "Scale internal icon, typography, and ring size cleanly",
                        fontSize = 11.sp,
                        color = scheme.onSurfaceVariant
                    )
                }
                Text(
                    text = "${(innerScale * 100f).roundToInt()}%",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = scheme.primary
                )
            }
            Slider(
                value = innerScale.coerceIn(
                    ResolvedComplicationElementsConfig.MIN_INNER_SCALE,
                    ResolvedComplicationElementsConfig.MAX_INNER_SCALE
                ),
                onValueChange = { raw ->
                    val snapped = ((raw * 50f).roundToInt() / 50f).coerceIn(
                        ResolvedComplicationElementsConfig.MIN_INNER_SCALE,
                        ResolvedComplicationElementsConfig.MAX_INNER_SCALE
                    )
                    val nextOverride = if (hasGlobal && abs(snapped - globalInnerScale) < 0.01f) {
                        null
                    } else if (!hasGlobal && abs(snapped - 1.0f) < 0.01f) {
                        null
                    } else {
                        snapped
                    }
                    onScaleChange(nextOverride)
                },
                valueRange = ResolvedComplicationElementsConfig.MIN_INNER_SCALE..ResolvedComplicationElementsConfig.MAX_INNER_SCALE,
                colors = SliderDefaults.colors(
                    thumbColor = scheme.primary,
                    activeTrackColor = scheme.primary,
                    inactiveTrackColor = scheme.onSurface.copy(alpha = 0.16f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(sliderTestTag)
            )
        }
    }
}

@Composable
internal fun BatteryInsideHeightSliderCard(
    heightScale: Float,
    globalHeightScale: Float,
    hasGlobal: Boolean,
    isClassicPillSelected: Boolean,
    sliderTestTag: String,
    onHeightScaleChange: (Float?) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val minScale = LargeTileCustomStyle.MIN_BATTERY_INSIDE_HEIGHT_SCALE
    val maxScale = if (isClassicPillSelected) {
        LargeTileCustomStyle.MAX_CLASSIC_BATTERY_INSIDE_HEIGHT_SCALE
    } else {
        LargeTileCustomStyle.MAX_BATTERY_INSIDE_HEIGHT_SCALE
    }
    val displayScale = heightScale.coerceIn(minScale, maxScale)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ExpressiveTheme.colors.nestedElementSurface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                    Text(
                        text = "Inside Battery Height",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = scheme.onSurface
                    )
                    Text(
                        text = "Adjust the vertical height of the battery graphic inside the tile",
                        fontSize = 11.sp,
                        color = scheme.onSurfaceVariant
                    )
                }
                Text(
                    text = "${(displayScale * 100f).roundToInt()}%",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = scheme.primary
                )
            }
            Slider(
                value = displayScale,
                onValueChange = { raw ->
                    val snapped = ((raw * 50f).roundToInt() / 50f).coerceIn(minScale, maxScale)
                    val nextOverride = if (hasGlobal && abs(snapped - globalHeightScale) < 0.01f) {
                        null
                    } else if (!hasGlobal && abs(snapped - LargeTileCustomStyle.DEFAULT_BATTERY_INSIDE_HEIGHT_SCALE) < 0.01f) {
                        null
                    } else {
                        snapped
                    }
                    onHeightScaleChange(nextOverride)
                },
                valueRange = minScale..maxScale,
                colors = SliderDefaults.colors(
                    thumbColor = scheme.primary,
                    activeTrackColor = scheme.primary,
                    inactiveTrackColor = scheme.onSurface.copy(alpha = 0.16f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(sliderTestTag)
            )
        }
    }
}

@Composable
private fun <T> ExpressiveSegmentedOptionRow(
    options: List<Pair<T, String>>,
    selected: T,
    tagPrefix: String,
    onSelect: (T) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        options.forEachIndexed { idx, (value, label) ->
            val isSelected = value == selected
            val segShape = when {
                isSelected -> RoundedCornerShape(percent = 50)
                idx == 0 -> RoundedCornerShape(
                    topStart = CornerSize(50),
                    bottomStart = CornerSize(50),
                    topEnd = CornerSize(4.dp),
                    bottomEnd = CornerSize(4.dp)
                )
                idx == options.lastIndex -> RoundedCornerShape(
                    topStart = CornerSize(4.dp),
                    bottomStart = CornerSize(4.dp),
                    topEnd = CornerSize(50),
                    bottomEnd = CornerSize(50)
                )
                else -> RoundedCornerShape(4.dp)
            }
            Surface(
                onClick = { onSelect(value) },
                shape = segShape,
                color = if (isSelected) {
                    ExpressiveTheme.colors.selectorSelected
                } else {
                    ExpressiveTheme.colors.nestedElementSurface
                },
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 44.dp)
                    .testTag("${tagPrefix}_${label.lowercase()}")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = label,
                        fontSize = 11.5.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) scheme.onPrimary else scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun ExpressiveGroupedSwitchCard(
    title: String,
    subtitle: String,
    checked: Boolean,
    shape: RoundedCornerShape,
    switchTestTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = shape,
        color = ExpressiveTheme.colors.nestedElementSurface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 10.dp)
            ) {
                Text(
                    text = title,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.onSurface
                )
                Text(
                    text = subtitle,
                    fontSize = 11.sp,
                    color = scheme.onSurfaceVariant
                )
            }
            ExpressiveAnimatedSwitch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = scheme.onPrimary,
                    checkedTrackColor = scheme.primary
                ),
                modifier = Modifier.testTag(switchTestTag)
            )
        }
    }
}

@Composable
private fun ComplicationStyleSchematicPreview(
    style: ComplicationLayoutStyle,
    bucket: ComplicationSizeBucket,
    isSelected: Boolean
) {
    val scheme = MaterialTheme.colorScheme
    val accent = if (isSelected) scheme.primary else scheme.onSurfaceVariant
    val muted = accent.copy(alpha = 0.25f)
    val cardBg = ExpressiveTheme.colors.cardSurface

    val (w, h) = when (bucket) {
        ComplicationSizeBucket.SQUARE_1X1 -> 34.dp to 34.dp
        ComplicationSizeBucket.WIDE_2X1 -> 44.dp to 28.dp
        ComplicationSizeBucket.TALL_1X2 -> 28.dp to 42.dp
        ComplicationSizeBucket.SQUARE_2X2 -> 36.dp to 36.dp
        ComplicationSizeBucket.BANNER_WIDE -> 48.dp to 24.dp
        ComplicationSizeBucket.CUSTOM_LARGE -> 44.dp to 34.dp
    }

    val isSplitPreview = style == ComplicationLayoutStyle.SPLIT_CONTAINERS_1X1 ||
        style == ComplicationLayoutStyle.SPLIT_CONTAINERS_2X1 ||
        style == ComplicationLayoutStyle.SPLIT_CONTAINERS_1X2 ||
        style == ComplicationLayoutStyle.SPLIT_CONTAINERS_2X2 ||
        style == ComplicationLayoutStyle.SPLIT_CONTAINERS_WIDE ||
        style == ComplicationLayoutStyle.SPLIT_CONTAINERS_LARGE

    Box(
        modifier = Modifier.size(width = 48.dp, height = 42.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .size(width = w, height = h)
                .clip(RoundedCornerShape(8.dp))
                .then(if (isSplitPreview) Modifier else Modifier.background(cardBg))
        ) {
            val pad = 4.dp.toPx()
            val innerW = (size.width - pad * 2f).coerceAtLeast(4f)
            val innerH = (size.height - pad * 2f).coerceAtLeast(4f)
            when (style) {
                ComplicationLayoutStyle.DEFAULT -> {
                    drawCircle(
                        color = muted,
                        radius = minOf(innerW, innerH) * 0.36f,
                        center = center,
                        style = Stroke(width = 2.dp.toPx())
                    )
                    drawCircle(
                        color = accent,
                        radius = minOf(innerW, innerH) * 0.16f,
                        center = center
                    )
                }
                ComplicationLayoutStyle.COMPACT_RING_BADGE -> {
                    val r = innerH * 0.28f
                    drawCircle(color = accent, radius = r, center = Offset(center.x, pad + r), style = Stroke(2.dp.toPx()))
                    drawRoundRect(color = accent, topLeft = Offset(pad + 2f, size.height - pad - 5f), size = Size(innerW - 4f, 5f), cornerRadius = CornerRadius(3f, 3f))
                }
                ComplicationLayoutStyle.CORNER_DIAL -> {
                    drawCircle(color = accent, radius = 4.dp.toPx(), center = Offset(size.width - pad - 4.dp.toPx(), pad + 4.dp.toPx()))
                    drawRoundRect(color = accent, topLeft = Offset(pad, size.height - pad - 8.dp.toPx()), size = Size(innerW * 0.55f, 4.dp.toPx()), cornerRadius = CornerRadius(2f, 2f))
                    drawRect(color = accent, topLeft = Offset(0f, size.height - 3.dp.toPx()), size = Size(size.width * 0.68f, 3.dp.toPx()))
                }
                ComplicationLayoutStyle.LIQUID_FILL, ComplicationLayoutStyle.THERMOMETER_FILL -> {
                    drawRect(color = muted, topLeft = Offset(0f, size.height * 0.42f), size = Size(size.width, size.height * 0.58f))
                    drawLine(color = accent, start = Offset(0f, size.height * 0.42f), end = Offset(size.width, size.height * 0.42f), strokeWidth = 2.dp.toPx())
                    drawCircle(color = accent, radius = 3.5.dp.toPx(), center = Offset(center.x, size.height * 0.25f))
                }
                ComplicationLayoutStyle.SPLIT_METER -> {
                    drawRect(color = muted, topLeft = Offset.Zero, size = Size(size.width, size.height * 0.46f))
                    drawRect(color = accent, topLeft = Offset(0f, size.height * 0.46f), size = Size(size.width * 0.7f, 2.5.dp.toPx()))
                    drawRoundRect(color = accent, topLeft = Offset(pad + 3f, size.height * 0.65f), size = Size(innerW - 6f, 4.dp.toPx()), cornerRadius = CornerRadius(2f, 2f))
                }
                ComplicationLayoutStyle.QQS_ROW_2X1 -> {
                    val r = innerH * 0.36f
                    drawCircle(color = accent, radius = r, center = Offset(pad + r, center.y), style = Stroke(2.dp.toPx()))
                    drawRoundRect(color = accent, topLeft = Offset(pad + r * 2f + 4f, pad + 3f), size = Size(innerW - r * 2f - 6f, 3.dp.toPx()), cornerRadius = CornerRadius(2f, 2f))
                    drawRoundRect(color = muted, topLeft = Offset(pad + r * 2f + 4f, center.y + 2f), size = Size((innerW - r * 2f) * 0.6f, 3.dp.toPx()), cornerRadius = CornerRadius(2f, 2f))
                }
                ComplicationLayoutStyle.METRO_SPLIT, ComplicationLayoutStyle.HORIZON_DASH -> {
                    drawRoundRect(color = muted, topLeft = Offset(pad, pad), size = Size(innerH, innerH), cornerRadius = CornerRadius(4f, 4f))
                    drawRoundRect(color = accent, topLeft = Offset(pad + innerH + 4f, center.y + 1f), size = Size(innerW - innerH - 12f, 3.dp.toPx()), cornerRadius = CornerRadius(2f, 2f))
                    drawCircle(color = accent, radius = 3.dp.toPx(), center = Offset(size.width - pad - 3.dp.toPx(), center.y))
                }
                ComplicationLayoutStyle.CAPSULE_GAUGE, ComplicationLayoutStyle.SPLIT_CANVAS -> {
                    drawRect(color = muted, topLeft = Offset.Zero, size = Size(size.width * 0.62f, size.height))
                    drawLine(color = accent, start = Offset(size.width * 0.62f, 0f), end = Offset(size.width * 0.62f, size.height), strokeWidth = 2.dp.toPx())
                    drawRoundRect(color = accent, topLeft = Offset(size.width - pad - 10.dp.toPx(), center.y - 3.dp.toPx()), size = Size(10.dp.toPx(), 6.dp.toPx()), cornerRadius = CornerRadius(6f, 6f))
                }
                ComplicationLayoutStyle.DUAL_PILL_HEADER, ComplicationLayoutStyle.TICKER_PILLS, ComplicationLayoutStyle.GLASS_KPI -> {
                    drawRoundRect(color = accent, topLeft = Offset(pad, pad), size = Size(innerW * 0.45f, 3.dp.toPx()), cornerRadius = CornerRadius(2f, 2f))
                    val blocks = 5
                    val gap = 2.dp.toPx()
                    val bw = (innerW - gap * (blocks - 1)) / blocks
                    for (i in 0 until blocks) {
                        drawRoundRect(
                            color = if (i < 3) accent else muted,
                            topLeft = Offset(pad + i * (bw + gap), size.height - pad - 5.dp.toPx()),
                            size = Size(bw, 5.dp.toPx()),
                            cornerRadius = CornerRadius(2f, 2f)
                        )
                    }
                }
                ComplicationLayoutStyle.VERTICAL_TOWER -> {
                    drawCircle(color = accent, radius = 3.5.dp.toPx(), center = Offset(center.x, pad + 3.5.dp.toPx()))
                    drawRoundRect(color = muted, topLeft = Offset(center.x - 3.dp.toPx(), pad + 10.dp.toPx()), size = Size(6.dp.toPx(), innerH - 16.dp.toPx()), cornerRadius = CornerRadius(3f, 3f))
                    drawRoundRect(color = accent, topLeft = Offset(center.x - 3.dp.toPx(), size.height * 0.5f), size = Size(6.dp.toPx(), size.height * 0.3f), cornerRadius = CornerRadius(3f, 3f))
                }
                ComplicationLayoutStyle.TOP_VALUE_STACK, ComplicationLayoutStyle.SIDE_RAIL_METRIC -> {
                    drawRoundRect(color = accent, topLeft = Offset(size.width - pad - 3.dp.toPx(), pad), size = Size(3.dp.toPx(), innerH), cornerRadius = CornerRadius(2f, 2f))
                    drawRoundRect(color = accent, topLeft = Offset(pad, pad + 2f), size = Size(innerW * 0.55f, 5.dp.toPx()), cornerRadius = CornerRadius(2f, 2f))
                    drawCircle(color = muted, radius = 4.dp.toPx(), center = Offset(pad + 4.dp.toPx(), size.height - pad - 4.dp.toPx()))
                }
                ComplicationLayoutStyle.FLOATING_ORBIT, ComplicationLayoutStyle.RING_DASHBOARD, ComplicationLayoutStyle.COMMAND_DECK, ComplicationLayoutStyle.SPLIT_TELEMETRY -> {
                    val r = minOf(innerW, innerH) * 0.34f
                    drawArc(
                        color = muted,
                        startAngle = 135f,
                        sweepAngle = 270f,
                        useCenter = false,
                        topLeft = Offset(center.x - r, center.y - r),
                        size = Size(r * 2f, r * 2f),
                        style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = accent,
                        startAngle = 135f,
                        sweepAngle = 185f,
                        useCenter = false,
                        topLeft = Offset(center.x - r, center.y - r),
                        size = Size(r * 2f, r * 2f),
                        style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
                ComplicationLayoutStyle.EDITORIAL_HERO -> {
                    drawCircle(color = muted, radius = 3.5.dp.toPx(), center = Offset(pad + 3.5.dp.toPx(), pad + 3.5.dp.toPx()))
                    drawRoundRect(color = accent, topLeft = Offset(pad, center.y), size = Size(innerW * 0.65f, 5.dp.toPx()), cornerRadius = CornerRadius(2f, 2f))
                    drawRoundRect(color = accent, topLeft = Offset(pad, size.height - pad - 3.dp.toPx()), size = Size(innerW * 0.72f, 3.dp.toPx()), cornerRadius = CornerRadius(2f, 2f))
                }
                ComplicationLayoutStyle.BENTO_QUAD -> {
                    drawRoundRect(color = muted, topLeft = Offset(pad, pad), size = Size(innerW, 6.dp.toPx()), cornerRadius = CornerRadius(3f, 3f))
                    drawRoundRect(color = accent, topLeft = Offset(pad, size.height - pad - 8.dp.toPx()), size = Size(innerW * 0.55f, 6.dp.toPx()), cornerRadius = CornerRadius(2f, 2f))
                    drawRoundRect(color = accent, topLeft = Offset(size.width - pad - 5.dp.toPx(), pad + 9.dp.toPx()), size = Size(5.dp.toPx(), innerH - 9.dp.toPx()), cornerRadius = CornerRadius(3f, 3f))
                }
                ComplicationLayoutStyle.RADIAL_CORNER_ACCENT -> {
                    drawRect(color = accent, topLeft = Offset.Zero, size = Size(size.width * 0.72f, 3.dp.toPx()))
                    drawRoundRect(color = accent, topLeft = Offset(pad, pad + 4.dp.toPx()), size = Size(innerW * 0.55f, 5.dp.toPx()), cornerRadius = CornerRadius(2f, 2f))
                    drawCircle(color = muted, radius = 7.dp.toPx(), center = Offset(size.width - pad - 4.dp.toPx(), size.height - pad - 4.dp.toPx()))
                }
                ComplicationLayoutStyle.SPLIT_CONTAINERS_1X1,
                ComplicationLayoutStyle.SPLIT_CONTAINERS_1X2 -> {
                    val gap = 2.dp.toPx()
                    val halfH = (size.height - gap) * 0.5f
                    drawRoundRect(color = muted, topLeft = Offset.Zero, size = Size(size.width, halfH), cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()))
                    drawRoundRect(color = muted, topLeft = Offset(0f, halfH + gap), size = Size(size.width, halfH), cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()))
                    drawCircle(color = accent, radius = 3.dp.toPx(), center = Offset(center.x, halfH * 0.5f))
                    drawRoundRect(color = accent, topLeft = Offset(pad, halfH + gap + halfH * 0.35f), size = Size(innerW, 3.dp.toPx()), cornerRadius = CornerRadius(2f, 2f))
                }
                ComplicationLayoutStyle.SPLIT_CONTAINERS_2X1,
                ComplicationLayoutStyle.SPLIT_CONTAINERS_WIDE -> {
                    val gap = 2.dp.toPx()
                    val leftW = size.width * 0.34f
                    val rightW = (size.width - leftW - gap).coerceAtLeast(4f)
                    drawRoundRect(color = muted, topLeft = Offset.Zero, size = Size(leftW, size.height), cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()))
                    drawRoundRect(color = muted, topLeft = Offset(leftW + gap, 0f), size = Size(rightW, size.height), cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()))
                    drawCircle(color = accent, radius = 3.dp.toPx(), center = Offset(leftW * 0.5f, center.y))
                    drawRoundRect(color = accent, topLeft = Offset(leftW + gap + 3.dp.toPx(), center.y - 1.5.dp.toPx()), size = Size((rightW - 6.dp.toPx()).coerceAtLeast(4f), 3.dp.toPx()), cornerRadius = CornerRadius(2f, 2f))
                }
                ComplicationLayoutStyle.SPLIT_CONTAINERS_2X2,
                ComplicationLayoutStyle.SPLIT_CONTAINERS_LARGE -> {
                    val gap = 2.dp.toPx()
                    val topH = size.height * 0.52f
                    val botH = (size.height - topH - gap).coerceAtLeast(4f)
                    val topLeftW = size.width * 0.42f
                    val topRightW = (size.width - topLeftW - gap).coerceAtLeast(4f)
                    drawRoundRect(color = muted, topLeft = Offset.Zero, size = Size(topLeftW, topH), cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()))
                    drawRoundRect(color = muted, topLeft = Offset(topLeftW + gap, 0f), size = Size(topRightW, topH), cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()))
                    drawRoundRect(color = muted, topLeft = Offset(0f, topH + gap), size = Size(size.width, botH), cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()))
                    drawCircle(color = accent, radius = 3.dp.toPx(), center = Offset(topLeftW * 0.5f, topH * 0.5f))
                    drawRoundRect(color = accent, topLeft = Offset(pad, topH + gap + botH * 0.36f), size = Size(innerW * 0.72f, 3.dp.toPx()), cornerRadius = CornerRadius(2f, 2f))
                }
                ComplicationLayoutStyle.ACTION_RAIL_2X1,
                ComplicationLayoutStyle.ACTION_RAIL_1X2,
                ComplicationLayoutStyle.ACTION_RAIL_2X2,
                ComplicationLayoutStyle.ACTION_RAIL_WIDE,
                ComplicationLayoutStyle.ACTION_RAIL_LARGE -> {
                    val railW = (innerW * 0.30f).coerceAtLeast(6.dp.toPx())
                    val colW = (innerW - railW - 3.dp.toPx()).coerceAtLeast(6.dp.toPx())
                    val railX = size.width - pad - railW
                    // Left content column: icon badge + title + status + optional bar
                    drawCircle(color = accent, radius = 3.dp.toPx(), center = Offset(pad + 3.dp.toPx(), pad + 3.dp.toPx()))
                    drawRoundRect(color = accent, topLeft = Offset(pad + 8.dp.toPx(), pad + 1.5.dp.toPx()), size = Size((colW - 8.dp.toPx()).coerceAtLeast(4f), 3.dp.toPx()), cornerRadius = CornerRadius(2f, 2f))
                    drawRoundRect(color = muted, topLeft = Offset(pad, pad + 9.dp.toPx()), size = Size(colW * 0.85f, 3.dp.toPx()), cornerRadius = CornerRadius(2f, 2f))
                    drawRoundRect(color = accent, topLeft = Offset(pad, size.height - pad - 3.dp.toPx()), size = Size(colW * 0.75f, 2.5.dp.toPx()), cornerRadius = CornerRadius(2f, 2f))
                    // Right trailing action rail: 3 stacked action pills
                    val slotGap = 1.5.dp.toPx()
                    val slotH = ((innerH - slotGap * 2f) / 3f).coerceAtLeast(3.dp.toPx())
                    for (i in 0 until 3) {
                        drawRoundRect(
                            color = if (i == 1) accent else muted,
                            topLeft = Offset(railX, pad + i * (slotH + slotGap)),
                            size = Size(railW, slotH),
                            cornerRadius = CornerRadius(2.5.dp.toPx(), 2.5.dp.toPx())
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VisualizerStyleSchematicIcon(
    style: VisualizerComplicationStyle,
    isSelected: Boolean
) {
    val scheme = MaterialTheme.colorScheme
    val accent = if (isSelected) scheme.primary else scheme.onSurfaceVariant
    val muted = accent.copy(alpha = 0.28f)
    val cardBg = ExpressiveTheme.colors.cardSurface

    Box(
        modifier = Modifier
            .size(width = 44.dp, height = 34.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(cardBg),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier.size(width = 34.dp, height = 22.dp)
        ) {
            when (style) {
                VisualizerComplicationStyle.VERTICAL_BARS -> {
                    val heights = floatArrayOf(0.42f, 0.85f, 0.62f, 0.96f, 0.54f, 0.74f)
                    val gap = 2.dp.toPx()
                    val bw = (size.width - gap * (heights.size - 1)) / heights.size
                    heights.forEachIndexed { idx, frac ->
                        val bh = size.height * frac
                        drawRoundRect(
                            color = accent,
                            topLeft = Offset(idx * (bw + gap), size.height - bh),
                            size = Size(bw, bh),
                            cornerRadius = CornerRadius(bw / 2f, bw / 2f)
                        )
                    }
                }
                VisualizerComplicationStyle.SMOOTH_WAVEFORM -> {
                    val path = Path()
                    val steps = 16
                    for (i in 0..steps) {
                        val t = i.toFloat() / steps
                        val x = t * size.width
                        val y = size.height * 0.5f - sin(t * 2f * PI.toFloat() * 1.5f) * size.height * 0.38f * sin(t * PI.toFloat())
                        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    drawPath(path, color = accent, style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round))
                }
                VisualizerComplicationStyle.EQUALIZER_BLOCKS -> {
                    val levels = intArrayOf(2, 4, 3, 4, 2)
                    val cols = levels.size
                    val rows = 4
                    val hGap = 2.dp.toPx()
                    val vGap = 1.5.dp.toPx()
                    val cw = (size.width - hGap * (cols - 1)) / cols
                    val ch = (size.height - vGap * (rows - 1)) / rows
                    for (c in 0 until cols) {
                        for (r in 0 until rows) {
                            val y = size.height - (r + 1) * ch - r * vGap
                            drawRoundRect(
                                color = if (r < levels[c]) accent else muted,
                                topLeft = Offset(c * (cw + hGap), y),
                                size = Size(cw, ch),
                                cornerRadius = CornerRadius(1.5f, 1.5f)
                            )
                        }
                    }
                }
                VisualizerComplicationStyle.RADIAL_ARC -> {
                    val minD = minOf(size.width, size.height)
                    val innerR = minD * 0.22f
                    val rays = 12
                    for (i in 0 until rays) {
                        val angle = (2.0 * PI * i / rays).toFloat()
                        val len = minD * (if (i % 2 == 0) 0.26f else 0.16f)
                        drawLine(
                            color = accent,
                            start = Offset(center.x + cos(angle) * innerR, center.y + sin(angle) * innerR),
                            end = Offset(center.x + cos(angle) * (innerR + len), center.y + sin(angle) * (innerR + len)),
                            strokeWidth = 1.8.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                }
                VisualizerComplicationStyle.MIRRORED_PULSE -> {
                    val heights = floatArrayOf(0.35f, 0.78f, 0.55f, 0.94f, 0.66f, 0.40f)
                    val gap = 2.dp.toPx()
                    val bw = (size.width - gap * (heights.size - 1)) / heights.size
                    val midY = size.height / 2f
                    heights.forEachIndexed { idx, frac ->
                        val half = midY * frac
                        drawRoundRect(
                            color = accent,
                            topLeft = Offset(idx * (bw + gap), midY - half),
                            size = Size(bw, half * 2f),
                            cornerRadius = CornerRadius(bw / 2f, bw / 2f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MediaLongStyleSchematicIcon(
    style: MediaLongComplicationStyle,
    isSelected: Boolean
) {
    val scheme = MaterialTheme.colorScheme
    val accent = if (isSelected) scheme.primary else scheme.onSurfaceVariant
    val muted = accent.copy(alpha = 0.28f)
    val playheadRed = Color(0xFFFF2929)
    val cardBg = ExpressiveTheme.colors.cardSurface

    Box(
        modifier = Modifier
            .size(width = 48.dp, height = 34.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(cardBg),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier.size(width = 40.dp, height = 24.dp)
        ) {
            when (style) {
                MediaLongComplicationStyle.DEFAULT -> {
                    drawRoundRect(
                        color = muted,
                        topLeft = Offset.Zero,
                        size = Size(10.dp.toPx(), 10.dp.toPx()),
                        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                    )
                    drawRoundRect(
                        color = accent,
                        topLeft = Offset(13.dp.toPx(), 1.5.dp.toPx()),
                        size = Size(size.width - 13.dp.toPx(), 3.dp.toPx()),
                        cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx())
                    )
                    drawRoundRect(
                        color = muted,
                        topLeft = Offset(0f, 14.dp.toPx()),
                        size = Size(size.width, 2.5.dp.toPx()),
                        cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx())
                    )
                    drawRoundRect(
                        color = accent,
                        topLeft = Offset(0f, 14.dp.toPx()),
                        size = Size(size.width * 0.55f, 2.5.dp.toPx()),
                        cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx())
                    )
                    drawCircle(color = muted, radius = 2.dp.toPx(), center = Offset(size.width * 0.25f, 21.dp.toPx()))
                    drawCircle(color = accent, radius = 2.5.dp.toPx(), center = Offset(size.width * 0.50f, 21.dp.toPx()))
                    drawCircle(color = muted, radius = 2.dp.toPx(), center = Offset(size.width * 0.75f, 21.dp.toPx()))
                }
                MediaLongComplicationStyle.SPLIT_WAVEFORM -> {
                    val artSide = size.height
                    drawRoundRect(
                        color = muted,
                        topLeft = Offset.Zero,
                        size = Size(artSide * 0.88f, artSide),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )
                    val rightX = artSide * 0.88f + 3.dp.toPx()
                    val rightW = (size.width - rightX).coerceAtLeast(6f)
                    drawRoundRect(
                        color = accent,
                        topLeft = Offset(rightX, 2.dp.toPx()),
                        size = Size(rightW * 0.82f, 3.dp.toPx()),
                        cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx())
                    )
                    val bars = floatArrayOf(0.45f, 0.85f, 0.6f, 0.95f, 0.4f, 0.7f, 0.5f)
                    val gap = 1.2.dp.toPx()
                    val bw = ((rightW - gap * (bars.size - 1)) / bars.size).coerceAtLeast(1f)
                    val baseCenterY = size.height - 5.dp.toPx()
                    bars.forEachIndexed { idx, amp ->
                        val bx = rightX + idx * (bw + gap)
                        val halfH = 3.5.dp.toPx() * amp
                        drawRoundRect(
                            color = when {
                                idx == 3 -> playheadRed
                                idx < 3 -> accent
                                else -> muted
                            },
                            topLeft = Offset(bx, baseCenterY - halfH),
                            size = Size(bw, halfH * 2f),
                            cornerRadius = CornerRadius(bw / 2f, bw / 2f)
                        )
                    }
                }
                MediaLongComplicationStyle.DOT_MATRIX_DECK -> {
                    drawRoundRect(
                        color = muted,
                        topLeft = Offset.Zero,
                        size = Size(8.dp.toPx(), 8.dp.toPx()),
                        cornerRadius = CornerRadius(2.5.dp.toPx(), 2.5.dp.toPx())
                    )
                    drawRoundRect(
                        color = accent,
                        topLeft = Offset(11.dp.toPx(), 2.dp.toPx()),
                        size = Size(size.width * 0.45f, 2.5.dp.toPx()),
                        cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx())
                    )
                    val cols = 10
                    val rows = 3
                    val levels = intArrayOf(2, 3, 2, 3, 2, 1, 2, 3, 2, 1)
                    val stepX = size.width / cols
                    val topY = 11.dp.toPx()
                    val stepY = 2.8.dp.toPx()
                    val r = 1.0.dp.toPx()
                    for (c in 0 until cols) {
                        for (row in 0 until rows) {
                            val cy = topY + (rows - 1 - row) * stepY
                            val dotColor = when {
                                c == 4 && row < levels[c] -> playheadRed
                                c < 4 && row < levels[c] -> accent
                                else -> muted
                            }
                            drawCircle(color = dotColor, radius = r, center = Offset(c * stepX + stepX * 0.5f, cy))
                        }
                    }
                    val lineY = topY + rows * stepY + 1.5.dp.toPx()
                    drawLine(color = playheadRed, start = Offset(0f, lineY), end = Offset(size.width * 0.44f, lineY), strokeWidth = 1.4.dp.toPx())
                    drawLine(color = muted, start = Offset(size.width * 0.44f, lineY), end = Offset(size.width, lineY), strokeWidth = 1.4.dp.toPx())
                }
                MediaLongComplicationStyle.SPLIT_CONTAINERS -> {
                    val gap = 2.dp.toPx()
                    val topH = size.height * 0.62f
                    val botH = (size.height - topH - gap).coerceAtLeast(4f)
                    val artW = topH
                    val infoW = (size.width - artW - gap).coerceAtLeast(6f)
                    drawRoundRect(
                        color = muted,
                        topLeft = Offset.Zero,
                        size = Size(artW, topH),
                        cornerRadius = CornerRadius(3.5.dp.toPx(), 3.5.dp.toPx())
                    )
                    drawRoundRect(
                        color = muted,
                        topLeft = Offset(artW + gap, 0f),
                        size = Size(infoW, topH),
                        cornerRadius = CornerRadius(3.5.dp.toPx(), 3.5.dp.toPx())
                    )
                    drawRoundRect(
                        color = accent,
                        topLeft = Offset(artW + gap + 2.dp.toPx(), 3.dp.toPx()),
                        size = Size((infoW - 4.dp.toPx()).coerceAtLeast(4f), 2.5.dp.toPx()),
                        cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx())
                    )
                    drawRoundRect(
                        color = accent,
                        topLeft = Offset(artW + gap + 2.dp.toPx(), topH - 4.5.dp.toPx()),
                        size = Size((infoW - 4.dp.toPx()).coerceAtLeast(4f) * 0.65f, 2.dp.toPx()),
                        cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx())
                    )
                    val btns = 3
                    val bw = (size.width - gap * (btns - 1)) / btns
                    for (i in 0 until btns) {
                        drawRoundRect(
                            color = if (i == 1) accent else muted,
                            topLeft = Offset(i * (bw + gap), topH + gap),
                            size = Size(bw, botH),
                            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                        )
                    }
                }
            }
        }
    }
}
