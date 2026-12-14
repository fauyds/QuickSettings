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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ComplicationLayoutStyle
import com.example.model.ComplicationSizeBucket
import com.example.model.LargeTileCustomStyle
import com.example.model.ResolvedVisualizerConfig
import com.example.model.VisualizerComplicationStyle
import com.example.model.VisualizerDensityLevel
import com.example.model.VisualizerEnergyLevel
import com.example.ui.theme.ExpressiveTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Size-specific complication style selector for the brand-new "Complication Style" category.
 * Shows only the styles crafted for [bucket], complete with miniature layout schematics and
 * inline sub-options (e.g. Horizontal Progress Line & Progress Bar Around 2×1 Tiles for QQS Row).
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
        // Size-specific header pill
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
                    text = "Tailored layouts arranged specifically for ${bucket.shortLabel} proportions",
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

        // Expressive grouped cards for every style in this size bucket
        Column(
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("${tagPrefix}_list_${bucket.id}")
        ) {
            bucketStyles.forEachIndexed { index, styleOption ->
                val isSelected = effectiveStyle == styleOption
                val cardShape = expressiveGroupedCardShape(index = index, count = bucketStyles.size)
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
                    shape = cardShape,
                    color = if (isSelected) {
                        scheme.primaryContainer.copy(alpha = 0.65f)
                    } else {
                        ExpressiveTheme.colors.nestedElementSurface
                    },
                    border = if (isSelected) {
                        BorderStroke(1.5.dp, scheme.primary)
                    } else null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 54.dp)
                        .testTag("${tagPrefix}_option_${styleOption.id}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ComplicationStyleSchematicPreview(
                            style = styleOption,
                            bucket = bucket,
                            isSelected = isSelected
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = styleOption.label,
                                fontSize = 12.5.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                color = if (isSelected) scheme.onPrimaryContainer else scheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = styleOption.description,
                                fontSize = 10.5.sp,
                                lineHeight = 13.5.sp,
                                color = if (isSelected) {
                                    scheme.onPrimaryContainer.copy(alpha = 0.82f)
                                } else {
                                    scheme.onSurfaceVariant
                                },
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (isSelected) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(scheme.primary),
                                contentAlignment = Alignment.Center
                            ) {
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

        // QQS Row 2×1 dedicated sub-options
        AnimatedVisibility(
            visible = bucket == ComplicationSizeBucket.WIDE_2X1 &&
                effectiveStyle == ComplicationLayoutStyle.QQS_ROW_2X1
        ) {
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
    }
}

/**
 * Visualizer Complication style picker for the "Complication Style" category.
 */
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

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = "Visualizer Style",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = scheme.onSurface
            )
            Text(
                text = "Animates during active media playback; shows a calm centered icon when idle",
                fontSize = 11.sp,
                color = scheme.onSurfaceVariant
            )
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("${tagPrefix}_list")
        ) {
            styles.forEachIndexed { idx, visStyle ->
                val isSelected = effectiveConfig.style == visStyle
                val cardShape = expressiveGroupedCardShape(idx, styles.size)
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
                    shape = cardShape,
                    color = if (isSelected) {
                        scheme.primaryContainer.copy(alpha = 0.65f)
                    } else {
                        ExpressiveTheme.colors.nestedElementSurface
                    },
                    border = if (isSelected) BorderStroke(1.5.dp, scheme.primary) else null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 54.dp)
                        .testTag("${tagPrefix}_option_${visStyle.id}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        VisualizerStyleSchematicIcon(
                            style = visStyle,
                            isSelected = isSelected
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = visStyle.label,
                                fontSize = 12.5.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                color = if (isSelected) scheme.onPrimaryContainer else scheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = visStyle.description,
                                fontSize = 10.5.sp,
                                lineHeight = 13.5.sp,
                                color = if (isSelected) {
                                    scheme.onPrimaryContainer.copy(alpha = 0.82f)
                                } else {
                                    scheme.onSurfaceVariant
                                },
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (isSelected) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(scheme.primary),
                                contentAlignment = Alignment.Center
                            ) {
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
    }
}

/**
 * Visualizer customization options (Density, Motion Energy, Rounded Caps, Track Info Overlay).
 */
@Composable
internal fun VisualizerOptionsControlsContent(
    resolved: LargeTileCustomStyle,
    effectiveConfig: ResolvedVisualizerConfig,
    globalStyle: LargeTileCustomStyle?,
    onStyleChange: (LargeTileCustomStyle?) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val globalDensity = VisualizerDensityLevel.fromValue(globalStyle?.visualizerDensity)
    val globalEnergy = VisualizerEnergyLevel.fromValue(globalStyle?.visualizerEnergy)
    val globalRounded = globalStyle?.visualizerRoundedCaps ?: true
    val globalTrackInfo = globalStyle?.visualizerShowTrackInfo ?: false

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Density segmented selector
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(
                text = "Spectrum Density",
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

        // Motion Energy segmented selector
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(
                text = "Motion Energy",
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

        // Grouped switches for Rounded Caps & Track Info Overlay
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            ExpressiveGroupedSwitchCard(
                title = "Rounded Bar & Block Caps",
                subtitle = "Use smooth capsule tips instead of crisp geometric edges",
                checked = effectiveConfig.roundedCaps,
                shape = expressiveGroupedCardShape(0, 2),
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
            ExpressiveGroupedSwitchCard(
                title = "Show Track Info Overlay",
                subtitle = "Display active song title pill on medium and large visualizer tiles",
                checked = effectiveConfig.showTrackInfo,
                shape = expressiveGroupedCardShape(1, 2),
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
}

/**
 * Global "Complication Style" category content inside Global Style popup.
 * Lets users configure default styles per complication size bucket (including 2×1 QQS Row)
 * and the default Visualizer Complication style.
 */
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

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Horizontal size bucket segmented selector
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

        VisualizerStylePickerControlsContent(
            resolved = globalTileStyle,
            effectiveConfig = effectiveVisConfig,
            globalStyle = null,
            onStyleChange = onGlobalTileStyleChange,
            tagPrefix = "global_visualizer_style"
        )
    }
}

// ============================================================================
// Reusable Expressive Controls & Miniature Layout Schematics
// ============================================================================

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
            Switch(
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

    Box(
        modifier = Modifier
            .size(width = 48.dp, height = 42.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .size(width = w, height = h)
                .clip(RoundedCornerShape(8.dp))
                .background(cardBg)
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
                ComplicationLayoutStyle.CAPSULE_GAUGE, ComplicationLayoutStyle.WAVE_BANNER, ComplicationLayoutStyle.SPLIT_CANVAS -> {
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
            modifier = Modifier
                .size(width = 34.dp, height = 22.dp)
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
                        val hh = midY * frac
                        drawRoundRect(
                            color = accent,
                            topLeft = Offset(idx * (bw + gap), midY - hh),
                            size = Size(bw, hh * 2f),
                            cornerRadius = CornerRadius(bw / 2f, bw / 2f)
                        )
                    }
                }
            }
        }
    }
}
