package com.example.ui.customizer

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.example.data.IndicatorIconsStyle
import com.example.data.IndicatorIconsStyleCategory
import com.example.ui.overlay.HeaderActiveIndicators
import com.example.ui.overlay.HeaderStatusIndicatorIcons
import com.example.ui.theme.ExpressiveMotion
import com.example.ui.theme.ExpressiveTheme
import com.example.ui.theme.LocalIsMaterial2Settings
import com.example.ui.theme.SegmentedButtonShapes
import com.example.ui.theme.animateExpressiveFourCornerShape
import com.example.ui.theme.material2TabIndicator
import com.example.ui.theme.rememberExpressivePressProgress
import com.example.ui.theme.settingsChooserBorder
import com.example.ui.theme.settingsChooserContainerColor
import com.example.ui.theme.settingsChooserSubtitleColor
import com.example.ui.theme.settingsChooserTabContainerColor
import com.example.ui.theme.settingsChooserTabContentColor
import kotlinx.coroutines.launch

@Composable
internal fun IndicatorIconsStyleChooser(
    selectedStyle: IndicatorIconsStyle,
    onSelectStyle: (IndicatorIconsStyle) -> Unit,
    itemTagPrefix: String,
    modifier: Modifier = Modifier
) {
    val categories = IndicatorIconsStyleCategory.entries
    val pages = remember {
        categories.map { cat ->
            cat to IndicatorIconsStyle.entries.filter { it.category == cat }
        }
    }
    val initialPage = remember { pages.indexOfFirst { selectedStyle in it.second }.coerceAtLeast(0) }
    val pagerState = rememberPagerState(initialPage = initialPage, pageCount = { pages.size })
    val scope = rememberCoroutineScope()

    LaunchedEffect(selectedStyle) {
        val targetPage = pages.indexOfFirst { selectedStyle in it.second }
        if (targetPage >= 0 && targetPage != pagerState.currentPage) {
            pagerState.animateScrollToPage(targetPage)
        }
    }

    val targetPageSafe = pagerState.targetPage.coerceIn(0, pages.lastIndex)
    val activeCategory = pages[targetPageSafe].first

    val previewIndicators = remember {
        HeaderActiveIndicators(
            bluetooth = true,
            mobileData = true,
            hotspot = true,
            ringerMode = true,
            wifi = true
        )
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 2-Tab Category Segmented Selector
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            categories.forEachIndexed { idx, category ->
                val isTabActive = activeCategory == category
                val ownsSelectedStyle = selectedStyle.category == category
                val tabColor by animateColorAsState(
                    targetValue = settingsChooserTabContainerColor(isTabActive),
                    animationSpec = ExpressiveMotion.effectsFast(),
                    label = "indicator_tab_bg_${category.id}"
                )
                val tabTextColor by animateColorAsState(
                    targetValue = settingsChooserTabContentColor(isTabActive),
                    animationSpec = ExpressiveMotion.effectsFast(),
                    label = "indicator_tab_fg_${category.id}"
                )
                val tabInteraction = remember { MutableInteractionSource() }
                val tabPress = rememberExpressivePressProgress(tabInteraction)
                val tabScale = lerp(1f, 0.92f, tabPress).coerceIn(0.84f, 1.07f)
                val tabShape = SegmentedButtonShapes.animateShape(
                    index = idx,
                    count = categories.size,
                    isSelected = isTabActive,
                    pressProgress = tabPress,
                    pressedCorner = 10.dp
                )

                Surface(
                    onClick = {
                        scope.launch { pagerState.animateScrollToPage(idx) }
                    },
                    shape = tabShape,
                    color = tabColor,
                    interactionSource = tabInteraction,
                    modifier = Modifier
                        .weight(1f)
                        .graphicsLayer {
                            scaleX = tabScale
                            scaleY = tabScale
                        }
                        .material2TabIndicator(isTabActive)
                        .heightIn(min = 42.dp)
                        .testTag("${itemTagPrefix}_tab_${category.id}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (!isTabActive && ownsSelectedStyle) {
                            Box(
                                modifier = Modifier
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary)
                            )
                        }
                        Text(
                            text = category.label,
                            fontSize = 11.5.sp,
                            fontWeight = if (isTabActive) FontWeight.Bold else FontWeight.Medium,
                            color = tabTextColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                        )
                    }
                }
            }
        }

        // 2x2 Style Cards Pager (1 page per tab)
        HorizontalPager(
            state = pagerState,
            pageSpacing = 8.dp,
            beyondViewportPageCount = 1,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("${itemTagPrefix}_pager")
        ) { pageIndex ->
            val pageStyles = pages[pageIndex].second
            val rows = remember(pageStyles) { pageStyles.chunked(2) }
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                rows.forEachIndexed { rowIndex, rowStyles ->
                    val isFirstRow = rowIndex == 0
                    val isLastRow = rowIndex == rows.lastIndex
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        rowStyles.forEachIndexed { colIndex, style ->
                            val isSelected = selectedStyle == style
                            val isFirstCol = colIndex == 0
                            val isLastCol = colIndex == rowStyles.lastIndex
                            val interactionSource = remember { MutableInteractionSource() }
                            val pressProgress = rememberExpressivePressProgress(interactionSource)
                            val scale = lerp(1f, 0.94f, pressProgress).coerceIn(0.85f, 1.06f)
                            val tileShape = animateExpressiveFourCornerShape(
                                topStart = if (isSelected) 48.dp else if (isFirstRow && isFirstCol) 16.dp else 4.dp,
                                topEnd = if (isSelected) 48.dp else if (isFirstRow && isLastCol) 16.dp else 4.dp,
                                bottomEnd = if (isSelected) 48.dp else if (isLastRow && isLastCol) 16.dp else 4.dp,
                                bottomStart = if (isSelected) 48.dp else if (isLastRow && isFirstCol) 16.dp else 4.dp,
                                pressProgress = pressProgress,
                                pressedCorner = 12.dp
                            )
                            val tileColor by animateColorAsState(
                                targetValue = settingsChooserContainerColor(isSelected),
                                animationSpec = ExpressiveMotion.effectsFast(),
                                label = "indicator_style_bg_${style.id}"
                            )
                            val isMaterial2 = LocalIsMaterial2Settings.current

                            Surface(
                                onClick = { onSelectStyle(style) },
                                shape = tileShape,
                                color = tileColor,
                                border = settingsChooserBorder(isSelected),
                                interactionSource = interactionSource,
                                modifier = Modifier
                                    .weight(1f)
                                    .graphicsLayer {
                                        scaleX = scale
                                        scaleY = scale
                                    }
                                    .heightIn(min = 78.dp)
                                    .testTag("${itemTagPrefix}_${style.id}")
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically)
                                ) {
                                    val previewTint = if (isSelected && !isMaterial2) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else if (isSelected && isMaterial2) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                    val isDarkPreview = androidx.compose.foundation.isSystemInDarkTheme()
                                    val unifiedAccent = com.example.ui.theme.getHeaderIndicatorsElementColor(isDarkPreview)
                                    val unifiedOnAccent = com.example.ui.theme.getHeaderIndicatorsOnElementColor(isDarkPreview)
                                    val previewAccent = if (isSelected && !isMaterial2) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else if (isSelected && isMaterial2) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        unifiedAccent
                                    }
                                    val previewOnAccent = if (isSelected && !isMaterial2) {
                                        MaterialTheme.colorScheme.primary
                                    } else if (isSelected && isMaterial2) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        unifiedOnAccent
                                    }

                                    Box(
                                        modifier = Modifier.heightIn(min = 24.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        HeaderStatusIndicatorIcons(
                                            indicators = previewIndicators,
                                            tint = previewTint,
                                            iconSize = 14.dp,
                                            spacing = 4.dp,
                                            styleOverride = style,
                                            accentColorOverride = previewAccent,
                                            onAccentColorOverride = previewOnAccent,
                                            backgroundEnabledOverride = false,
                                            sizeScaleOverride = 1.0f
                                        )
                                    }

                                    Text(
                                        text = style.label,
                                        fontSize = 11.5.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = settingsChooserSubtitleColor(
                                            isSelected = isSelected,
                                            material3Selected = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.92f)
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
