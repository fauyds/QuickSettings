package com.example.ui.overlay

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.ViewColumn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ExpandableRowComplicationConfig
import com.example.model.FolderCollapsedStyle
import com.example.model.FolderSpanCategory
import com.example.ui.theme.ExpressiveTheme

/**
 * Folder collapsed-style picker integrated directly into the existing "Comp Style" tab
 * of the unified tile customization bottom sheet.
 *
 * Includes a quick span-switcher row (`1×1`, `Wide`, `1×2`, `2×2`), size badge,
 * 2-column Expressive style card grid with miniature wireframe schematics, and toggles for
 * the expand chevron and item-count subtitle.
 */
@Composable
internal fun FolderCompStyleControlsContent(
    config: ExpandableRowComplicationConfig,
    selectedSpan: FolderSpanCategory,
    onSelectSpan: (FolderSpanCategory) -> Unit,
    onSelectStyle: (FolderSpanCategory, FolderCollapsedStyle) -> Unit,
    onToggleShowChevron: (Boolean) -> Unit,
    onToggleShowItemCount: (Boolean) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val stylesForSpan = remember(selectedSpan) {
        FolderCollapsedStyle.stylesForSpan(selectedSpan)
    }
    val activeStyle = remember(config.stylesBySpan, selectedSpan) {
        config.styleForSpan(selectedSpan)
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Quick span-switcher chips so users can configure styles per size without resizing first
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("folder_comp_style_span_switcher"),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            val spans = FolderSpanCategory.entries
            spans.forEachIndexed { index, span ->
                val isSelected = span == selectedSpan
                val chipShape = when {
                    isSelected -> RoundedCornerShape(percent = 50)
                    index == 0 -> RoundedCornerShape(
                        topStart = 24.dp, bottomStart = 24.dp,
                        topEnd = 4.dp, bottomEnd = 4.dp
                    )
                    index == spans.lastIndex -> RoundedCornerShape(
                        topStart = 4.dp, bottomStart = 4.dp,
                        topEnd = 24.dp, bottomEnd = 24.dp
                    )
                    else -> RoundedCornerShape(4.dp)
                }
                Surface(
                    onClick = { onSelectSpan(span) },
                    shape = chipShape,
                    color = if (isSelected) {
                        ExpressiveTheme.colors.selectorSelected
                    } else {
                        ExpressiveTheme.colors.nestedElementSurface
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("folder_comp_style_span_${span.id}")
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                        Text(
                            text = span.chipLabel,
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                            color = if (isSelected) scheme.onPrimary else scheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Header row with size badge matching existing Comp Style UI
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${selectedSpan.badgeLabel} Folder Styles",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = scheme.onSurface
                )
                Text(
                    text = "Saved independently per tile size when resized",
                    fontSize = 11.sp,
                    color = scheme.onSurfaceVariant
                )
            }
            Surface(
                shape = RoundedCornerShape(percent = 50),
                color = scheme.primaryContainer,
                modifier = Modifier.testTag("folder_comp_style_badge_${selectedSpan.id}")
            ) {
                Text(
                    text = selectedSpan.badgeLabel,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = scheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        // 2-column Expressive card grid matching ComplicationSizeStyleControlsContent
        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("folder_comp_style_list_${selectedSpan.id}")
        ) {
            stylesForSpan.chunked(2).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    rowItems.forEach { styleOption ->
                        val isSelected = activeStyle == styleOption
                        Surface(
                            onClick = { onSelectStyle(selectedSpan, styleOption) },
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
                                .testTag("folder_comp_style_option_${styleOption.id}")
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
                                    FolderStyleWireframePreview(
                                        style = styleOption,
                                        isSelected = isSelected
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (isSelected) scheme.primary
                                                else ExpressiveTheme.colors.cardSurface
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (isSelected) Icons.Default.Check else iconForFolderStyle(styleOption),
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

        // Expressive grouped toggles (outer 16dp / inner 4dp / 4dp gap)
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Surface(
                shape = RoundedCornerShape(
                    topStart = 16.dp, topEnd = 16.dp,
                    bottomStart = 4.dp, bottomEnd = 4.dp
                ),
                color = ExpressiveTheme.colors.nestedElementSurface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Show expand chevron",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = scheme.onSurface
                        )
                        Text(
                            text = "Display folder arrow indicator on supported styles",
                            fontSize = 10.5.sp,
                            color = scheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = config.showExpandChevron,
                        onCheckedChange = onToggleShowChevron,
                        modifier = Modifier.testTag("folder_comp_style_chevron_toggle")
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(
                    topStart = 4.dp, topEnd = 4.dp,
                    bottomStart = 16.dp, bottomEnd = 16.dp
                ),
                color = ExpressiveTheme.colors.nestedElementSurface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Show item count subtitle",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = scheme.onSurface
                        )
                        Text(
                            text = "Show e.g. \"4 tiles\" below the folder name",
                            fontSize = 10.5.sp,
                            color = scheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = config.showItemCountSubtitle,
                        onCheckedChange = onToggleShowItemCount,
                        modifier = Modifier.testTag("folder_comp_style_count_toggle")
                    )
                }
            }
        }
    }
}

private fun iconForFolderStyle(style: FolderCollapsedStyle): ImageVector = when (style) {
    FolderCollapsedStyle.COMPACT_MINI_GRID_2X2,
    FolderCollapsedStyle.COMPACT_MINI_GRID_ARROW -> Icons.Default.GridView
    FolderCollapsedStyle.COMPACT_FOLDER_ICON -> Icons.Default.Folder
    FolderCollapsedStyle.WIDE_PREVIEW_TITLE_ARROW,
    FolderCollapsedStyle.WIDE_TITLE_ARROW,
    FolderCollapsedStyle.WIDE_ICON_STRIP_ARROW -> Icons.Default.ViewAgenda
    FolderCollapsedStyle.VERTICAL_STACKED_ICONS_ARROW,
    FolderCollapsedStyle.VERTICAL_GRID_2X2_ARROW,
    FolderCollapsedStyle.VERTICAL_GRID_2X2_TITLE -> Icons.Default.ViewColumn
    FolderCollapsedStyle.LARGE_GRID_2X2_FOOTER,
    FolderCollapsedStyle.LARGE_GRID_3X3_FOOTER,
    FolderCollapsedStyle.LARGE_PREVIEW_ONLY -> Icons.Default.Apps
}

@Composable
private fun FolderStyleWireframePreview(
    style: FolderCollapsedStyle,
    isSelected: Boolean
) {
    val scheme = MaterialTheme.colorScheme
    val accent = if (isSelected) scheme.primary else scheme.onSurfaceVariant.copy(alpha = 0.72f)
    val muted = if (isSelected) scheme.primary.copy(alpha = 0.36f) else scheme.onSurfaceVariant.copy(alpha = 0.28f)
    val frameBg = if (isSelected) scheme.surface.copy(alpha = 0.75f) else ExpressiveTheme.colors.cardSurface

    val (w, h) = when (style.span) {
        FolderSpanCategory.COMPACT -> 30.dp to 30.dp
        FolderSpanCategory.WIDE -> 48.dp to 24.dp
        FolderSpanCategory.VERTICAL -> 24.dp to 38.dp
        FolderSpanCategory.LARGE -> 38.dp to 34.dp
    }

    Canvas(
        modifier = Modifier
            .size(width = w, height = h)
            .clip(RoundedCornerShape(8.dp))
            .background(frameBg)
    ) {
        when (style) {
            FolderCollapsedStyle.COMPACT_MINI_GRID_2X2 -> {
                drawMiniDotsGrid(2, 2, accent, insetX = 5f, insetY = 5f, areaW = size.width - 10f, areaH = size.height - 10f)
            }
            FolderCollapsedStyle.COMPACT_MINI_GRID_ARROW -> {
                drawMiniDotsGrid(2, 2, accent, insetX = 4f, insetY = 4f, areaW = size.width - 12f, areaH = size.height - 12f)
                drawCircle(color = accent, radius = 3.2f, center = Offset(size.width - 6f, size.height - 6f))
            }
            FolderCollapsedStyle.COMPACT_FOLDER_ICON -> {
                drawRoundRect(
                    color = accent,
                    topLeft = Offset(size.width * 0.22f, size.height * 0.32f),
                    size = Size(size.width * 0.56f, size.height * 0.42f),
                    cornerRadius = CornerRadius(4f, 4f)
                )
                drawRoundRect(
                    color = muted,
                    topLeft = Offset(size.width * 0.22f, size.height * 0.24f),
                    size = Size(size.width * 0.28f, size.height * 0.16f),
                    cornerRadius = CornerRadius(3f, 3f)
                )
            }
            FolderCollapsedStyle.WIDE_PREVIEW_TITLE_ARROW -> {
                drawMiniDotsGrid(2, 2, accent, insetX = 5f, insetY = 5f, areaW = size.height - 10f, areaH = size.height - 10f)
                drawLine(accent, Offset(size.height + 2f, size.height * 0.38f), Offset(size.width - 14f, size.height * 0.38f), strokeWidth = 3f, cap = StrokeCap.Round)
                drawLine(muted, Offset(size.height + 2f, size.height * 0.64f), Offset(size.width - 20f, size.height * 0.64f), strokeWidth = 2.5f, cap = StrokeCap.Round)
                drawCircle(muted, radius = 3.5f, center = Offset(size.width - 7f, size.height * 0.5f))
            }
            FolderCollapsedStyle.WIDE_TITLE_ARROW -> {
                drawCircle(accent, radius = 5.5f, center = Offset(10f, size.height * 0.5f))
                drawLine(accent, Offset(20f, size.height * 0.42f), Offset(size.width - 14f, size.height * 0.42f), strokeWidth = 3f, cap = StrokeCap.Round)
                drawLine(muted, Offset(20f, size.height * 0.66f), Offset(size.width - 22f, size.height * 0.66f), strokeWidth = 2.4f, cap = StrokeCap.Round)
                drawCircle(muted, radius = 3.5f, center = Offset(size.width - 7f, size.height * 0.5f))
            }
            FolderCollapsedStyle.WIDE_ICON_STRIP_ARROW -> {
                for (i in 0..2) {
                    drawCircle(accent, radius = 4f, center = Offset(9f + i * 11f, size.height * 0.5f))
                }
                drawCircle(muted, radius = 3.5f, center = Offset(size.width - 7f, size.height * 0.5f))
            }
            FolderCollapsedStyle.VERTICAL_STACKED_ICONS_ARROW -> {
                for (i in 0..2) {
                    drawCircle(accent, radius = 3.6f, center = Offset(size.width * 0.5f, 8f + i * 9f))
                }
                drawCircle(muted, radius = 2.8f, center = Offset(size.width * 0.5f, size.height - 5.5f))
            }
            FolderCollapsedStyle.VERTICAL_GRID_2X2_ARROW -> {
                drawMiniDotsGrid(2, 2, accent, insetX = 4f, insetY = 5f, areaW = size.width - 8f, areaH = size.width - 8f)
                drawCircle(muted, radius = 3.2f, center = Offset(size.width * 0.5f, size.height - 7f))
            }
            FolderCollapsedStyle.VERTICAL_GRID_2X2_TITLE -> {
                drawMiniDotsGrid(2, 2, accent, insetX = 4f, insetY = 5f, areaW = size.width - 8f, areaH = size.width - 8f)
                drawLine(accent, Offset(5f, size.height - 6.5f), Offset(size.width - 5f, size.height - 6.5f), strokeWidth = 2.8f, cap = StrokeCap.Round)
            }
            FolderCollapsedStyle.LARGE_GRID_2X2_FOOTER -> {
                drawMiniDotsGrid(2, 2, accent, insetX = 7f, insetY = 4f, areaW = size.width - 14f, areaH = size.height - 14f)
                drawLine(accent, Offset(7f, size.height - 5.5f), Offset(size.width - 14f, size.height - 5.5f), strokeWidth = 2.8f, cap = StrokeCap.Round)
                drawCircle(muted, radius = 2.8f, center = Offset(size.width - 7f, size.height - 5.5f))
            }
            FolderCollapsedStyle.LARGE_GRID_3X3_FOOTER -> {
                drawMiniDotsGrid(3, 3, accent, insetX = 6f, insetY = 4f, areaW = size.width - 12f, areaH = size.height - 14f)
                drawLine(accent, Offset(7f, size.height - 5.5f), Offset(size.width - 14f, size.height - 5.5f), strokeWidth = 2.8f, cap = StrokeCap.Round)
                drawCircle(muted, radius = 2.8f, center = Offset(size.width - 7f, size.height - 5.5f))
            }
            FolderCollapsedStyle.LARGE_PREVIEW_ONLY -> {
                drawMiniDotsGrid(2, 2, accent, insetX = 6f, insetY = 5f, areaW = size.width - 12f, areaH = size.height - 10f)
            }
        }
    }
}

private fun DrawScope.drawMiniDotsGrid(
    cols: Int,
    rows: Int,
    color: Color,
    insetX: Float,
    insetY: Float,
    areaW: Float,
    areaH: Float
) {
    val cellW = areaW / cols
    val cellH = areaH / rows
    val radius = (minOf(cellW, cellH) * 0.36f).coerceAtLeast(1.8f)
    for (r in 0 until rows) {
        for (c in 0 until cols) {
            drawCircle(
                color = color,
                radius = radius,
                center = Offset(
                    x = insetX + cellW * (c + 0.5f),
                    y = insetY + cellH * (r + 0.5f)
                )
            )
        }
    }
}
