package com.example.ui.customizer

import androidx.compose.foundation.background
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
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ExpressiveTheme
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.getSettingsCardBackgroundColor
import com.example.ui.theme.getSettingsScreenBackgroundColor
import com.example.ui.theme.rememberExpressivePressProgress

private val CustomizeBentoGap = CustomizeCardShapes.CardSpacing // 4.dp
private val CustomizeBentoOuter = CustomizeCardShapes.OuterCorner // 16.dp
private val CustomizeBentoInner = CustomizeCardShapes.InsideCorner // 4.dp

private data class CategoryBentoMeta(
    val badge: String?,
    val highlights: List<String>,
    val isEmphasized: Boolean,
    val isCompact: Boolean
)

private fun CustomizeCategory.bentoMeta(): CategoryBentoMeta = when (this) {
    CustomizeCategory.HEADS_UP -> CategoryBentoMeta(
        badge = "5",
        highlights = listOf("Tap Actions", "Snooze"),
        isEmphasized = false,
        isCompact = false
    )
    CustomizeCategory.HEADS_UP_DESIGN -> CategoryBentoMeta(
        badge = "5",
        highlights = listOf("Corners", "Margins"),
        isEmphasized = false,
        isCompact = false
    )
    CustomizeCategory.BASIC -> CategoryBentoMeta(
        badge = "2",
        highlights = emptyList(),
        isEmphasized = false,
        isCompact = true
    )
    CustomizeCategory.QS_DESIGN -> CategoryBentoMeta(
        badge = "31",
        highlights = listOf("Icons & Shapes", "Clock & Date", "Glass", "Rims"),
        isEmphasized = true,
        isCompact = false
    )
    CustomizeCategory.QS_TWEAKS -> CategoryBentoMeta(
        badge = "19",
        highlights = listOf("QQS", "QS Grid", "Labels"),
        isEmphasized = true,
        isCompact = false
    )
    CustomizeCategory.THEMES -> CategoryBentoMeta(
        badge = "Profiles",
        highlights = listOf("Save", "Restore"),
        isEmphasized = false,
        isCompact = false
    )
    CustomizeCategory.MISCELLANEOUS -> CategoryBentoMeta(
        badge = "4 Hubs",
        highlights = listOf("Performance", "Gestures", "Triggers", "Debug"),
        isEmphasized = true,
        isCompact = false
    )
    CustomizeCategory.ABOUT -> CategoryBentoMeta(
        badge = null,
        highlights = emptyList(),
        isEmphasized = false,
        isCompact = true
    )
    else -> CategoryBentoMeta(
        badge = null,
        highlights = emptyList(),
        isEmphasized = false,
        isCompact = false
    )
}

@Composable
fun CustomizeCategoryBentoGrid(
    categories: List<CustomizeCategory>,
    onSelectCategory: (CustomizeCategory) -> Unit,
    modifier: Modifier = Modifier,
    gridTestTag: String = "customize_bento_grid"
) {
    if (categories.isEmpty()) return

    if (com.example.ui.theme.LocalIsMaterial2Settings.current) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .testTag(gridTestTag),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            categories.forEach { category ->
                val categoryId = "cat_${category.name.lowercase()}"
                SettingsCard(
                    shape = androidx.compose.ui.graphics.RectangleShape,
                    onClick = { onSelectCategory(category) },
                    featureId = categoryId,
                    featureTitle = category.title,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("category_btn_${category.name.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Icon(
                            imageVector = category.icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                        SettingsTitleDescription(
                            title = category.title,
                            description = category.description,
                            modifier = Modifier.weight(1f),
                            titleFontSize = 15.sp,
                            titleFontWeight = FontWeight.Medium,
                            descriptionFontSize = 12.5.sp
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Open ${category.title}",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
        return
    }

    val fullDefaultSet = setOf(
        CustomizeCategory.HEADS_UP,
        CustomizeCategory.HEADS_UP_DESIGN,
        CustomizeCategory.BASIC,
        CustomizeCategory.QS_DESIGN,
        CustomizeCategory.QS_TWEAKS,
        CustomizeCategory.THEMES,
        CustomizeCategory.MISCELLANEOUS,
        CustomizeCategory.ABOUT
    )
    val isFullMosaic = categories.size == 8 && categories.toSet() == fullDefaultSet

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .testTag(gridTestTag)
    ) {
        if (maxWidth < 300.dp) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(CustomizeBentoGap)
            ) {
                categories.forEachIndexed { index, category ->
                    CustomizeCategoryBentoCard(
                        category = category,
                        shape = CustomizeCardShapes.getShapeForIndex(index, categories.size),
                        onClick = { onSelectCategory(category) },
                        fillHeight = false,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        } else if (isFullMosaic) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(CustomizeBentoGap)
            ) {
                // Tier 1: Heads-Up (wider) + Heads-Up Design (narrower)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(CustomizeBentoGap)
                ) {
                    CustomizeCategoryBentoCard(
                        category = CustomizeCategory.HEADS_UP,
                        shape = RoundedCornerShape(
                            topStart = CustomizeBentoOuter,
                            topEnd = CustomizeBentoInner,
                            bottomEnd = CustomizeBentoInner,
                            bottomStart = CustomizeBentoInner
                        ),
                        onClick = { onSelectCategory(CustomizeCategory.HEADS_UP) },
                        fillHeight = true,
                        modifier = Modifier
                            .weight(1.12f)
                            .fillMaxHeight()
                            .heightIn(min = 134.dp)
                    )
                    CustomizeCategoryBentoCard(
                        category = CustomizeCategory.HEADS_UP_DESIGN,
                        shape = RoundedCornerShape(
                            topStart = CustomizeBentoInner,
                            topEnd = CustomizeBentoOuter,
                            bottomEnd = CustomizeBentoInner,
                            bottomStart = CustomizeBentoInner
                        ),
                        onClick = { onSelectCategory(CustomizeCategory.HEADS_UP_DESIGN) },
                        fillHeight = true,
                        modifier = Modifier
                            .weight(0.88f)
                            .fillMaxHeight()
                            .heightIn(min = 134.dp)
                    )
                }

                // Tier 2: Centerpiece Hero Left (Quick Settings Design) + Stacked Right (QS Tweaks + Basic)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(CustomizeBentoGap)
                ) {
                    CustomizeCategoryBentoCard(
                        category = CustomizeCategory.QS_DESIGN,
                        shape = RoundedCornerShape(CustomizeBentoInner),
                        onClick = { onSelectCategory(CustomizeCategory.QS_DESIGN) },
                        fillHeight = true,
                        isHero = true,
                        modifier = Modifier
                            .weight(1.06f)
                            .fillMaxHeight()
                            .heightIn(min = 256.dp)
                    )

                    Column(
                        modifier = Modifier
                            .weight(0.94f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(CustomizeBentoGap)
                    ) {
                        CustomizeCategoryBentoCard(
                            category = CustomizeCategory.QS_TWEAKS,
                            shape = RoundedCornerShape(CustomizeBentoInner),
                            onClick = { onSelectCategory(CustomizeCategory.QS_TWEAKS) },
                            fillHeight = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1.36f)
                                .heightIn(min = 152.dp)
                        )
                        CustomizeCategoryBentoCard(
                            category = CustomizeCategory.BASIC,
                            shape = RoundedCornerShape(CustomizeBentoInner),
                            onClick = { onSelectCategory(CustomizeCategory.BASIC) },
                            fillHeight = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(0.84f)
                                .heightIn(min = 100.dp)
                        )
                    }
                }

                // Tier 3: Bottom Mosaic — Stacked Left (Themes + About) + Tall Right (Miscellaneous)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(CustomizeBentoGap)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(0.92f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(CustomizeBentoGap)
                    ) {
                        CustomizeCategoryBentoCard(
                            category = CustomizeCategory.THEMES,
                            shape = RoundedCornerShape(CustomizeBentoInner),
                            onClick = { onSelectCategory(CustomizeCategory.THEMES) },
                            fillHeight = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1.16f)
                                .heightIn(min = 124.dp)
                        )
                        CustomizeCategoryBentoCard(
                            category = CustomizeCategory.ABOUT,
                            shape = RoundedCornerShape(
                                topStart = CustomizeBentoInner,
                                topEnd = CustomizeBentoInner,
                                bottomEnd = CustomizeBentoInner,
                                bottomStart = CustomizeBentoOuter
                            ),
                            onClick = { onSelectCategory(CustomizeCategory.ABOUT) },
                            fillHeight = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(0.84f)
                                .heightIn(min = 96.dp)
                        )
                    }

                    CustomizeCategoryBentoCard(
                        category = CustomizeCategory.MISCELLANEOUS,
                        shape = RoundedCornerShape(
                            topStart = CustomizeBentoInner,
                            topEnd = CustomizeBentoInner,
                            bottomEnd = CustomizeBentoOuter,
                            bottomStart = CustomizeBentoInner
                        ),
                        onClick = { onSelectCategory(CustomizeCategory.MISCELLANEOUS) },
                        fillHeight = true,
                        modifier = Modifier
                            .weight(1.08f)
                            .fillMaxHeight()
                            .heightIn(min = 224.dp)
                    )
                }
            }
        } else {
            DynamicSubsetBentoGrid(
                categories = categories,
                onSelectCategory = onSelectCategory
            )
        }
    }
}

@Composable
private fun DynamicSubsetBentoGrid(
    categories: List<CustomizeCategory>,
    onSelectCategory: (CustomizeCategory) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(CustomizeBentoGap)
    ) {
        when (categories.size) {
            1 -> {
                val cat = categories[0]
                CustomizeCategoryBentoCard(
                    category = cat,
                    shape = RoundedCornerShape(CustomizeBentoOuter),
                    onClick = { onSelectCategory(cat) },
                    fillHeight = false,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 112.dp)
                )
            }
            2 -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(CustomizeBentoGap)
                ) {
                    CustomizeCategoryBentoCard(
                        category = categories[0],
                        shape = RoundedCornerShape(
                            topStart = CustomizeBentoOuter,
                            bottomStart = CustomizeBentoOuter,
                            topEnd = CustomizeBentoInner,
                            bottomEnd = CustomizeBentoInner
                        ),
                        onClick = { onSelectCategory(categories[0]) },
                        fillHeight = true,
                        modifier = Modifier
                            .weight(1.14f)
                            .fillMaxHeight()
                            .heightIn(min = 132.dp)
                    )
                    CustomizeCategoryBentoCard(
                        category = categories[1],
                        shape = RoundedCornerShape(
                            topStart = CustomizeBentoInner,
                            bottomStart = CustomizeBentoInner,
                            topEnd = CustomizeBentoOuter,
                            bottomEnd = CustomizeBentoOuter
                        ),
                        onClick = { onSelectCategory(categories[1]) },
                        fillHeight = true,
                        modifier = Modifier
                            .weight(0.86f)
                            .fillMaxHeight()
                            .heightIn(min = 132.dp)
                    )
                }
            }
            3 -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(CustomizeBentoGap)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1.12f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(CustomizeBentoGap)
                    ) {
                        CustomizeCategoryBentoCard(
                            category = categories[0],
                            shape = RoundedCornerShape(
                                topStart = CustomizeBentoOuter,
                                topEnd = CustomizeBentoInner,
                                bottomEnd = CustomizeBentoInner,
                                bottomStart = CustomizeBentoInner
                            ),
                            onClick = { onSelectCategory(categories[0]) },
                            fillHeight = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1.22f)
                                .heightIn(min = 148.dp)
                        )
                        CustomizeCategoryBentoCard(
                            category = categories[1],
                            shape = RoundedCornerShape(
                                topStart = CustomizeBentoInner,
                                topEnd = CustomizeBentoInner,
                                bottomEnd = CustomizeBentoInner,
                                bottomStart = CustomizeBentoOuter
                            ),
                            onClick = { onSelectCategory(categories[1]) },
                            fillHeight = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(0.95f)
                                .heightIn(min = 118.dp)
                        )
                    }
                    CustomizeCategoryBentoCard(
                        category = categories[2],
                        shape = RoundedCornerShape(
                            topStart = CustomizeBentoInner,
                            topEnd = CustomizeBentoOuter,
                            bottomEnd = CustomizeBentoOuter,
                            bottomStart = CustomizeBentoInner
                        ),
                        onClick = { onSelectCategory(categories[2]) },
                        fillHeight = true,
                        modifier = Modifier
                            .weight(0.88f)
                            .fillMaxHeight()
                            .heightIn(min = 270.dp)
                    )
                }
            }
            else -> {
                val rows = categories.chunked(2)
                rows.forEachIndexed { rowIndex, rowItems ->
                    val isFirstRow = rowIndex == 0
                    val isLastRow = rowIndex == rows.lastIndex
                    if (rowItems.size == 1) {
                        val cat = rowItems[0]
                        CustomizeCategoryBentoCard(
                            category = cat,
                            shape = RoundedCornerShape(
                                topStart = if (isFirstRow) CustomizeBentoOuter else CustomizeBentoInner,
                                topEnd = if (isFirstRow) CustomizeBentoOuter else CustomizeBentoInner,
                                bottomStart = if (isLastRow) CustomizeBentoOuter else CustomizeBentoInner,
                                bottomEnd = if (isLastRow) CustomizeBentoOuter else CustomizeBentoInner
                            ),
                            onClick = { onSelectCategory(cat) },
                            fillHeight = false,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 124.dp)
                        )
                    } else {
                        val leftWeight = if (rowIndex % 2 == 0) 1.12f else 0.88f
                        val rightWeight = 2f - leftWeight
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min),
                            horizontalArrangement = Arrangement.spacedBy(CustomizeBentoGap)
                        ) {
                            CustomizeCategoryBentoCard(
                                category = rowItems[0],
                                shape = RoundedCornerShape(
                                    topStart = if (isFirstRow) CustomizeBentoOuter else CustomizeBentoInner,
                                    topEnd = CustomizeBentoInner,
                                    bottomStart = if (isLastRow) CustomizeBentoOuter else CustomizeBentoInner,
                                    bottomEnd = CustomizeBentoInner
                                ),
                                onClick = { onSelectCategory(rowItems[0]) },
                                fillHeight = true,
                                modifier = Modifier
                                    .weight(leftWeight)
                                    .fillMaxHeight()
                                    .heightIn(min = 136.dp)
                            )
                            CustomizeCategoryBentoCard(
                                category = rowItems[1],
                                shape = RoundedCornerShape(
                                    topStart = CustomizeBentoInner,
                                    topEnd = if (isFirstRow) CustomizeBentoOuter else CustomizeBentoInner,
                                    bottomStart = CustomizeBentoInner,
                                    bottomEnd = if (isLastRow) CustomizeBentoOuter else CustomizeBentoInner
                                ),
                                onClick = { onSelectCategory(rowItems[1]) },
                                fillHeight = true,
                                modifier = Modifier
                                    .weight(rightWeight)
                                    .fillMaxHeight()
                                    .heightIn(min = 136.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CustomizeCategoryBentoCard(
    category: CustomizeCategory,
    shape: Shape,
    onClick: () -> Unit,
    fillHeight: Boolean,
    modifier: Modifier = Modifier,
    isHero: Boolean = false
) {
    val meta = category.bentoMeta()
    val colors = ExpressiveTheme.colors
    val isDark = LocalIsDarkTheme.current
    val cardColor = getSettingsCardBackgroundColor(isDark)
    val nestedColor = getSettingsScreenBackgroundColor(isDark)
    val iconContainerColor = if (meta.isEmphasized) colors.buttonPrimary else colors.buttonTertiarySubtle
    val iconTintColor = if (meta.isEmphasized) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onTertiaryContainer
    val categoryId = "cat_${category.name.lowercase()}"
    val interactionSource = remember { MutableInteractionSource() }
    val pressProgress = rememberExpressivePressProgress(interactionSource)
    val density = LocalDensity.current
    val effectiveShape: Shape = if (shape is CornerBasedShape) {
        val refSize = Size(300f, 300f)
        val pressedCornerPx = with(density) { 14.dp.toPx() }
        val ts = with(density) { androidx.compose.ui.util.lerp(shape.topStart.toPx(refSize, density), pressedCornerPx, pressProgress).coerceAtLeast(0f).toDp() }
        val te = with(density) { androidx.compose.ui.util.lerp(shape.topEnd.toPx(refSize, density), pressedCornerPx, pressProgress).coerceAtLeast(0f).toDp() }
        val be = with(density) { androidx.compose.ui.util.lerp(shape.bottomEnd.toPx(refSize, density), pressedCornerPx, pressProgress).coerceAtLeast(0f).toDp() }
        val bs = with(density) { androidx.compose.ui.util.lerp(shape.bottomStart.toPx(refSize, density), pressedCornerPx, pressProgress).coerceAtLeast(0f).toDp() }
        RoundedCornerShape(topStart = ts, topEnd = te, bottomEnd = be, bottomStart = bs)
    } else {
        shape
    }

    SettingsCard(
        shape = effectiveShape,
        colors = CardDefaults.cardColors(containerColor = cardColor),
        onClick = onClick,
        featureId = categoryId,
        featureTitle = category.title,
        fillHeight = fillHeight,
        interactionSource = interactionSource,
        modifier = modifier
            .clip(effectiveShape)
            .testTag("category_btn_${category.name.lowercase()}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (fillHeight) Modifier.fillMaxHeight() else Modifier)
                .padding(horizontal = 16.dp, vertical = if (meta.isCompact) 13.dp else 16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(
                            when {
                                isHero -> 44.dp
                                meta.isCompact -> 34.dp
                                else -> 40.dp
                            }
                        )
                        .clip(CircleShape)
                        .background(iconContainerColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = category.icon,
                        contentDescription = null,
                        tint = iconTintColor,
                        modifier = Modifier.size(
                            when {
                                isHero -> 23.dp
                                meta.isCompact -> 18.dp
                                else -> 21.dp
                            }
                        )
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (meta.badge != null) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(nestedColor)
                                .padding(horizontal = 9.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = meta.badge,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                style = SettingsTypographyDefaults.CompactTextStyle,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Open ${category.title}",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.padding(top = if (meta.isCompact) 8.dp else 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = category.title,
                    fontSize = when {
                        isHero -> 17.5.sp
                        meta.isCompact -> 15.sp
                        else -> 16.sp
                    },
                    fontWeight = FontWeight.Bold,
                    lineHeight = SettingsTypographyDefaults.compactLineHeight(
                        when {
                            isHero -> 17.5.sp
                            meta.isCompact -> 15.sp
                            else -> 16.sp
                        }
                    ),
                    style = SettingsTypographyDefaults.CompactTextStyle,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = category.description,
                    fontSize = 11.5.sp,
                    lineHeight = SettingsTypographyDefaults.compactLineHeight(12.5.sp),
                    style = SettingsTypographyDefaults.CompactTextStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = when {
                        isHero -> 4
                        meta.isCompact -> 2
                        else -> 3
                    },
                    overflow = TextOverflow.Ellipsis
                )

                if (meta.highlights.isNotEmpty() && !meta.isCompact) {
                    Spacer(modifier = Modifier.height(4.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        meta.highlights.forEach { chipLabel ->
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
