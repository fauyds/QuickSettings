package com.example.ui.customizer

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.example.ui.theme.ExpressiveTheme
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.getSettingsCardBackgroundColor
import com.example.ui.theme.getSettingsScreenBackgroundColor
import com.example.ui.theme.rememberExpressivePressProgress

enum class QsDesignSubPage(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val itemCount: Int,
    val highlights: List<String>
) {
    QS_QQS_ICONS(
        id = "design_sub_icons",
        title = "QS/QQS Icons",
        subtitle = "QQS sizing, quantity, tile shapes, outlines, gradients, press animations & ripple",
        icon = Icons.Default.Widgets,
        itemCount = 8,
        highlights = listOf("Tile Shapes", "Press Anim", "Ripple")
    ),
    QS_QQS_COMPLICATIONS(
        id = "design_sub_complications",
        title = "QS/QQS Complications",
        subtitle = "2x1 row, complication shapes, arc width & outlines",
        icon = Icons.Default.Speed,
        itemCount = 4,
        highlights = listOf("2x1 Row", "Arc Width")
    ),
    QS(
        id = "design_sub_qs",
        title = "QS",
        subtitle = "Expanded shade, media & indicators",
        icon = Icons.Default.Apps,
        itemCount = 3,
        highlights = emptyList()
    ),
    QQS(
        id = "design_sub_qqs",
        title = "QQS",
        subtitle = "Clock, date, battery, header image, Monet surfaces, Clear All FAB & footer",
        icon = Icons.Default.Dashboard,
        itemCount = 10,
        highlights = listOf("Clock & Date", "Battery", "Clear All FAB")
    ),
    OVERALL(
        id = "design_sub_overall",
        title = "Overall",
        subtitle = "Element accents, glass backdrop, slider styles, panel corners & top rims",
        icon = Icons.Default.Palette,
        itemCount = 8,
        highlights = listOf("Accent Colors", "Glass Effect", "Panel Corners", "Top Rims")
    )
}

enum class QsTweaksSubPage(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val itemCount: Int,
    val highlights: List<String>
) {
    QQS(
        id = "tweaks_sub_qqs",
        title = "QQS",
        subtitle = "Hide tiles, drag handle, footer collapse, Clear All pill & FAB, carrier & empty hints",
        icon = Icons.Default.ViewAgenda,
        itemCount = 9,
        highlights = listOf("Hide Tiles", "Drag Handle", "Clear All")
    ),
    QS(
        id = "tweaks_sub_qs",
        title = "QS",
        subtitle = "Horizontal scroll, grid density, advanced editor & carrier",
        icon = Icons.Default.GridView,
        itemCount = 4,
        highlights = emptyList()
    ),
    OVERALL(
        id = "tweaks_sub_overall",
        title = "Overall",
        subtitle = "Tile typography, header icon positions, panel shadows & brightness controls",
        icon = Icons.Default.Tune,
        itemCount = 12,
        highlights = listOf("Typography", "Locations", "Shadows", "Brightness")
    )
}

private val BentoGap = CustomizeCardShapes.CardSpacing // 4.dp
private val BentoOuterCorner = CustomizeCardShapes.OuterCorner // 16.dp
private val BentoInnerCorner = CustomizeCardShapes.InsideCorner // 4.dp

@Composable
fun QsDesignBentoHub(
    onSelectSubPage: (QsDesignSubPage) -> Unit,
    modifier: Modifier = Modifier
) {
    val pages = QsDesignSubPage.entries
    if (com.example.ui.theme.LocalIsMaterial2Settings.current) {
        Material2SubPageList(
            items = pages.map { page ->
                Material2SubPageListItem(
                    testTag = page.id,
                    title = page.title,
                    subtitle = page.subtitle,
                    icon = page.icon,
                    itemCount = page.itemCount,
                    onClick = { onSelectSubPage(page) }
                )
            },
            gridTestTag = "qs_design_bento_grid",
            modifier = modifier
        )
        return
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .testTag("qs_design_bento_grid")
    ) {
        if (maxWidth < 300.dp) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(BentoGap)
            ) {
                pages.forEachIndexed { index, page ->
                    BentoSubPageCard(
                        testTag = page.id,
                        title = page.title,
                        subtitle = page.subtitle,
                        icon = page.icon,
                        itemCount = page.itemCount,
                        highlights = page.highlights,
                        shape = CustomizeCardShapes.getShapeForIndex(index, pages.size),
                        isEmphasized = page == QsDesignSubPage.OVERALL || page == QsDesignSubPage.QQS,
                        isCompact = page == QsDesignSubPage.QS,
                        onClick = { onSelectSubPage(page) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(BentoGap)
            ) {
                // Upper staggered 2-column Bento mosaic (1 -> 2 on left, 3 -> 4 on right)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(BentoGap)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1.08f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(BentoGap)
                    ) {
                        BentoSubPageCard(
                            testTag = QsDesignSubPage.QS_QQS_ICONS.id,
                            title = QsDesignSubPage.QS_QQS_ICONS.title,
                            subtitle = QsDesignSubPage.QS_QQS_ICONS.subtitle,
                            icon = QsDesignSubPage.QS_QQS_ICONS.icon,
                            itemCount = QsDesignSubPage.QS_QQS_ICONS.itemCount,
                            highlights = QsDesignSubPage.QS_QQS_ICONS.highlights,
                            shape = RoundedCornerShape(
                                topStart = BentoOuterCorner,
                                topEnd = BentoInnerCorner,
                                bottomEnd = BentoInnerCorner,
                                bottomStart = BentoInnerCorner
                            ),
                            isEmphasized = true,
                            isCompact = false,
                            onClick = { onSelectSubPage(QsDesignSubPage.QS_QQS_ICONS) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1.22f)
                                .heightIn(min = 160.dp)
                        )

                        BentoSubPageCard(
                            testTag = QsDesignSubPage.QS_QQS_COMPLICATIONS.id,
                            title = QsDesignSubPage.QS_QQS_COMPLICATIONS.title,
                            subtitle = QsDesignSubPage.QS_QQS_COMPLICATIONS.subtitle,
                            icon = QsDesignSubPage.QS_QQS_COMPLICATIONS.icon,
                            itemCount = QsDesignSubPage.QS_QQS_COMPLICATIONS.itemCount,
                            highlights = QsDesignSubPage.QS_QQS_COMPLICATIONS.highlights,
                            shape = RoundedCornerShape(BentoInnerCorner),
                            isEmphasized = false,
                            isCompact = false,
                            onClick = { onSelectSubPage(QsDesignSubPage.QS_QQS_COMPLICATIONS) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1.0f)
                                .heightIn(min = 132.dp)
                        )
                    }

                    Column(
                        modifier = Modifier
                            .weight(0.96f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(BentoGap)
                    ) {
                        BentoSubPageCard(
                            testTag = QsDesignSubPage.QS.id,
                            title = QsDesignSubPage.QS.title,
                            subtitle = QsDesignSubPage.QS.subtitle,
                            icon = QsDesignSubPage.QS.icon,
                            itemCount = QsDesignSubPage.QS.itemCount,
                            highlights = QsDesignSubPage.QS.highlights,
                            shape = RoundedCornerShape(
                                topStart = BentoInnerCorner,
                                topEnd = BentoOuterCorner,
                                bottomEnd = BentoInnerCorner,
                                bottomStart = BentoInnerCorner
                            ),
                            isEmphasized = false,
                            isCompact = true,
                            onClick = { onSelectSubPage(QsDesignSubPage.QS) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(0.84f)
                                .heightIn(min = 114.dp)
                        )

                        BentoSubPageCard(
                            testTag = QsDesignSubPage.QQS.id,
                            title = QsDesignSubPage.QQS.title,
                            subtitle = QsDesignSubPage.QQS.subtitle,
                            icon = QsDesignSubPage.QQS.icon,
                            itemCount = QsDesignSubPage.QQS.itemCount,
                            highlights = QsDesignSubPage.QQS.highlights,
                            shape = RoundedCornerShape(BentoInnerCorner),
                            isEmphasized = true,
                            isCompact = false,
                            onClick = { onSelectSubPage(QsDesignSubPage.QQS) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1.38f)
                                .heightIn(min = 178.dp)
                        )
                    }
                }

                // Bottom full-width anchor hero tile for Overall (9 global design options)
                BentoSubPageCard(
                    testTag = QsDesignSubPage.OVERALL.id,
                    title = QsDesignSubPage.OVERALL.title,
                    subtitle = QsDesignSubPage.OVERALL.subtitle,
                    icon = QsDesignSubPage.OVERALL.icon,
                    itemCount = QsDesignSubPage.OVERALL.itemCount,
                    highlights = QsDesignSubPage.OVERALL.highlights,
                    shape = RoundedCornerShape(
                        topStart = BentoInnerCorner,
                        topEnd = BentoInnerCorner,
                        bottomEnd = BentoOuterCorner,
                        bottomStart = BentoOuterCorner
                    ),
                    isEmphasized = true,
                    isCompact = false,
                    onClick = { onSelectSubPage(QsDesignSubPage.OVERALL) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 144.dp)
                )
            }
        }
    }
}

@Composable
fun QsTweaksBentoHub(
    onSelectSubPage: (QsTweaksSubPage) -> Unit,
    modifier: Modifier = Modifier
) {
    val pages = QsTweaksSubPage.entries
    if (com.example.ui.theme.LocalIsMaterial2Settings.current) {
        Material2SubPageList(
            items = pages.map { page ->
                Material2SubPageListItem(
                    testTag = page.id,
                    title = page.title,
                    subtitle = page.subtitle,
                    icon = page.icon,
                    itemCount = page.itemCount,
                    onClick = { onSelectSubPage(page) }
                )
            },
            gridTestTag = "qs_tweaks_bento_grid",
            modifier = modifier
        )
        return
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .testTag("qs_tweaks_bento_grid")
    ) {
        if (maxWidth < 300.dp) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(BentoGap)
            ) {
                pages.forEachIndexed { index, page ->
                    BentoSubPageCard(
                        testTag = page.id,
                        title = page.title,
                        subtitle = page.subtitle,
                        icon = page.icon,
                        itemCount = page.itemCount,
                        highlights = page.highlights,
                        shape = CustomizeCardShapes.getShapeForIndex(index, pages.size),
                        isEmphasized = page == QsTweaksSubPage.OVERALL || page == QsTweaksSubPage.QQS,
                        isCompact = page == QsTweaksSubPage.QS,
                        onClick = { onSelectSubPage(page) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        } else {
            // Asymmetric 3-tile Bento: Left Column [1. QQS (medium-tall), 2. QS (compact)] | Right Column [3. Overall (tall vertical anchor)]
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(BentoGap)
            ) {
                Column(
                    modifier = Modifier
                        .weight(1.16f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(BentoGap)
                ) {
                    BentoSubPageCard(
                        testTag = QsTweaksSubPage.QQS.id,
                        title = QsTweaksSubPage.QQS.title,
                        subtitle = QsTweaksSubPage.QQS.subtitle,
                        icon = QsTweaksSubPage.QQS.icon,
                        itemCount = QsTweaksSubPage.QQS.itemCount,
                        highlights = QsTweaksSubPage.QQS.highlights,
                        shape = RoundedCornerShape(
                            topStart = BentoOuterCorner,
                            topEnd = BentoInnerCorner,
                            bottomEnd = BentoInnerCorner,
                            bottomStart = BentoInnerCorner
                        ),
                        isEmphasized = true,
                        isCompact = false,
                        onClick = { onSelectSubPage(QsTweaksSubPage.QQS) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1.42f)
                            .heightIn(min = 176.dp)
                    )

                    BentoSubPageCard(
                        testTag = QsTweaksSubPage.QS.id,
                        title = QsTweaksSubPage.QS.title,
                        subtitle = QsTweaksSubPage.QS.subtitle,
                        icon = QsTweaksSubPage.QS.icon,
                        itemCount = QsTweaksSubPage.QS.itemCount,
                        highlights = QsTweaksSubPage.QS.highlights,
                        shape = RoundedCornerShape(
                            topStart = BentoInnerCorner,
                            topEnd = BentoInnerCorner,
                            bottomEnd = BentoInnerCorner,
                            bottomStart = BentoOuterCorner
                        ),
                        isEmphasized = false,
                        isCompact = true,
                        onClick = { onSelectSubPage(QsTweaksSubPage.QS) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1.0f)
                            .heightIn(min = 122.dp)
                    )
                }

                BentoSubPageCard(
                    testTag = QsTweaksSubPage.OVERALL.id,
                    title = QsTweaksSubPage.OVERALL.title,
                    subtitle = QsTweaksSubPage.OVERALL.subtitle,
                    icon = QsTweaksSubPage.OVERALL.icon,
                    itemCount = QsTweaksSubPage.OVERALL.itemCount,
                    highlights = QsTweaksSubPage.OVERALL.highlights,
                    shape = RoundedCornerShape(
                        topStart = BentoInnerCorner,
                        topEnd = BentoOuterCorner,
                        bottomEnd = BentoOuterCorner,
                        bottomStart = BentoInnerCorner
                    ),
                    isEmphasized = true,
                    isCompact = false,
                    onClick = { onSelectSubPage(QsTweaksSubPage.OVERALL) },
                    modifier = Modifier
                        .weight(0.92f)
                        .fillMaxHeight()
                        .heightIn(min = 302.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BentoSubPageCard(
    testTag: String,
    title: String,
    subtitle: String,
    icon: ImageVector,
    itemCount: Int,
    highlights: List<String>,
    shape: Shape,
    isEmphasized: Boolean,
    isCompact: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ExpressiveTheme.colors
    val isDark = LocalIsDarkTheme.current
    val cardColor = getSettingsCardBackgroundColor(isDark)
    val nestedColor = getSettingsScreenBackgroundColor(isDark)
    val iconContainerColor = if (isEmphasized) colors.buttonPrimary else colors.buttonTertiarySubtle
    val iconTintColor = if (isEmphasized) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onTertiaryContainer

    val interactionSource = remember { MutableInteractionSource() }
    val pressProgress = rememberExpressivePressProgress(interactionSource)
    val pressScale = lerp(1f, 0.965f, pressProgress).coerceIn(0.90f, 1.05f)
    val density = LocalDensity.current
    val effectiveShape: Shape = if (shape is CornerBasedShape) {
        val refSize = Size(300f, 300f)
        val pressedCornerPx = with(density) { 14.dp.toPx() }
        val ts = with(density) { lerp(shape.topStart.toPx(refSize, density), pressedCornerPx, pressProgress).coerceAtLeast(0f).toDp() }
        val te = with(density) { lerp(shape.topEnd.toPx(refSize, density), pressedCornerPx, pressProgress).coerceAtLeast(0f).toDp() }
        val be = with(density) { lerp(shape.bottomEnd.toPx(refSize, density), pressedCornerPx, pressProgress).coerceAtLeast(0f).toDp() }
        val bs = with(density) { lerp(shape.bottomStart.toPx(refSize, density), pressedCornerPx, pressProgress).coerceAtLeast(0f).toDp() }
        RoundedCornerShape(topStart = ts, topEnd = te, bottomEnd = be, bottomStart = bs)
    } else {
        shape
    }

    Surface(
        onClick = onClick,
        shape = effectiveShape,
        color = cardColor,
        interactionSource = interactionSource,
        modifier = modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .minimumInteractiveComponentSize()
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .padding(horizontal = 16.dp, vertical = if (isCompact) 13.dp else 16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(if (isCompact) 34.dp else 40.dp)
                        .clip(CircleShape)
                        .background(iconContainerColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTintColor,
                        modifier = Modifier.size(if (isCompact) 18.dp else 21.dp)
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(nestedColor)
                            .padding(horizontal = 9.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "$itemCount",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            style = SettingsTypographyDefaults.CompactTextStyle,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Open $title",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.padding(top = if (isCompact) 8.dp else 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = title,
                    fontSize = if (isCompact) 15.sp else 16.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = SettingsTypographyDefaults.compactLineHeight(if (isCompact) 15.sp else 16.sp),
                    style = SettingsTypographyDefaults.CompactTextStyle,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = subtitle,
                    fontSize = 11.5.sp,
                    lineHeight = SettingsTypographyDefaults.compactLineHeight(12.5.sp),
                    style = SettingsTypographyDefaults.CompactTextStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = if (isCompact) 2 else 3,
                    overflow = TextOverflow.Ellipsis
                )

                if (highlights.isNotEmpty() && !isCompact) {
                    Spacer(modifier = Modifier.height(4.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        highlights.forEach { chipLabel ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(nestedColor)
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = chipLabel,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    style = SettingsTypographyDefaults.CompactTextStyle,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class Material2SubPageListItem(
    val testTag: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val itemCount: Int,
    val onClick: () -> Unit
)

@Composable
private fun Material2SubPageList(
    items: List<Material2SubPageListItem>,
    gridTestTag: String,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val cardColor = getSettingsCardBackgroundColor(isDark)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag(gridTestTag),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items.forEach { item ->
            Surface(
                onClick = item.onClick,
                shape = RoundedCornerShape(4.dp),
                color = cardColor,
                shadowElevation = if (isDark) 1.dp else 2.dp,
                tonalElevation = 0.dp,
                border = androidx.compose.foundation.BorderStroke(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.7f else 0.9f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag(item.testTag)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    SettingsTitleDescription(
                        title = item.title,
                        description = item.subtitle,
                        modifier = Modifier.weight(1f),
                        titleFontSize = 15.sp,
                        titleFontWeight = FontWeight.Medium,
                        descriptionFontSize = 12.5.sp
                    )
                    Text(
                        text = "${item.itemCount}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Open ${item.title}",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}
