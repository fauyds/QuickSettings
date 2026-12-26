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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.example.data.BatteryIndicatorCategory
import com.example.data.BatteryIndicatorStyle
import com.example.ui.overlay.BatteryIndicatorDisplay
import com.example.ui.theme.ExpressiveMotion
import com.example.ui.theme.ExpressiveTheme
import com.example.ui.theme.LocalIsMaterial2Settings
import com.example.ui.theme.SegmentedButtonShapes
import com.example.ui.theme.animateExpressiveFourCornerShape
import com.example.ui.theme.material2TabIndicator
import com.example.ui.theme.rememberExpressivePressProgress
import com.example.ui.theme.settingsChooserBorder
import com.example.ui.theme.settingsChooserContainerColor
import com.example.ui.theme.settingsChooserContentColor
import com.example.ui.theme.settingsChooserSubtitleColor
import com.example.ui.theme.settingsChooserTabContainerColor
import com.example.ui.theme.settingsChooserTabContentColor
import kotlinx.coroutines.launch

@Composable
internal fun TabbedBatteryStyleChooser(
    selectedStyle: BatteryIndicatorStyle?,
    onSelectStyle: (BatteryIndicatorStyle) -> Unit,
    previewPercentage: Int = 85,
    tabTagPrefix: String,
    pagerTag: String,
    itemTagPrefix: String,
    modifier: Modifier = Modifier
) {
    val categories = BatteryIndicatorCategory.entries
    val pages = remember {
        categories.flatMap { cat ->
            BatteryIndicatorStyle.entries
                .filter { it.category == cat }
                .chunked(4)
                .map { cat to it }
        }
    }
    val initialPage = remember {
        selectedStyle?.let { s -> pages.indexOfFirst { s in it.second }.coerceAtLeast(0) } ?: 0
    }
    val pagerState = rememberPagerState(initialPage = initialPage, pageCount = { pages.size })
    val scope = rememberCoroutineScope()
    var previewCharging by remember { mutableStateOf(false) }

    LaunchedEffect(selectedStyle) {
        if (selectedStyle != null) {
            val targetPage = pages.indexOfFirst { selectedStyle in it.second }
            if (targetPage >= 0 && targetPage != pagerState.currentPage) {
                pagerState.animateScrollToPage(targetPage)
            }
        }
    }

    val targetPageSafe = pagerState.targetPage.coerceIn(0, pages.lastIndex)
    val activeCategory = pages[targetPageSafe].first
    val activeCategoryPageIndices = remember(activeCategory) {
        pages.mapIndexedNotNull { idx, (cat, _) -> if (cat == activeCategory) idx else null }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Category Segmented Tab Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            categories.forEachIndexed { idx, category ->
                val isTabActive = activeCategory == category
                val ownsSelectedStyle = selectedStyle?.category == category
                val tabColor by animateColorAsState(
                    targetValue = settingsChooserTabContainerColor(isTabActive),
                    animationSpec = ExpressiveMotion.effectsFast(),
                    label = "battery_tab_bg_${category.id}"
                )
                val tabTextColor by animateColorAsState(
                    targetValue = settingsChooserTabContentColor(isTabActive),
                    animationSpec = ExpressiveMotion.effectsFast(),
                    label = "battery_tab_fg_${category.id}"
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
                        val catPages = pages.mapIndexedNotNull { pIdx, (c, _) -> if (c == category) pIdx else null }
                        if (catPages.isNotEmpty()) {
                            val nextTarget = if (isTabActive && catPages.size > 1) {
                                val curSub = catPages.indexOf(targetPageSafe)
                                catPages[(curSub + 1) % catPages.size]
                            } else {
                                // If category already contains selectedStyle, jump to it; otherwise use first page
                                val selectedInCat = selectedStyle?.let { s ->
                                    catPages.firstOrNull { pIdx -> s in pages[pIdx].second }
                                }
                                selectedInCat ?: catPages.first()
                            }
                            scope.launch { pagerState.animateScrollToPage(nextTarget) }
                        }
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
                        .heightIn(min = 48.dp)
                        .testTag("${tabTagPrefix}_${category.id}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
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

        // 2x2 Style Cards Pager (isolated from enclosing SettingsCard semantics merging)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .semantics(mergeDescendants = true) {}
        ) {
            HorizontalPager(
                state = pagerState,
                pageSpacing = 8.dp,
                beyondViewportPageCount = 1,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(pagerTag)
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
                            val tileInteraction = remember { MutableInteractionSource() }
                            val tilePress = rememberExpressivePressProgress(tileInteraction)
                            val tileScale = lerp(1f, 0.94f, tilePress).coerceIn(0.85f, 1.06f)
                            val tileShape = animateExpressiveFourCornerShape(
                                topStart = if (isSelected) 48.dp else if (isFirstRow && isFirstCol) 16.dp else 4.dp,
                                topEnd = if (isSelected) 48.dp else if (isFirstRow && isLastCol) 16.dp else 4.dp,
                                bottomEnd = if (isSelected) 48.dp else if (isLastRow && isLastCol) 16.dp else 4.dp,
                                bottomStart = if (isSelected) 48.dp else if (isLastRow && isFirstCol) 16.dp else 4.dp,
                                pressProgress = tilePress,
                                pressedCorner = 12.dp
                            )
                            val tileColor by animateColorAsState(
                                targetValue = settingsChooserContainerColor(isSelected),
                                animationSpec = ExpressiveMotion.effectsFast(),
                                label = "battery_tile_bg_${style.id}"
                            )
                            val isMaterial2 = LocalIsMaterial2Settings.current
                            Surface(
                                onClick = {
                                    if (isSelected) {
                                        previewCharging = !previewCharging
                                    } else {
                                        onSelectStyle(style)
                                    }
                                },
                                shape = tileShape,
                                color = tileColor,
                                border = settingsChooserBorder(isSelected),
                                interactionSource = tileInteraction,
                                modifier = Modifier
                                    .weight(1f)
                                    .graphicsLayer {
                                        scaleX = tileScale
                                        scaleY = tileScale
                                    }
                                    .heightIn(min = 82.dp)
                                    .testTag("${itemTagPrefix}_${style.id}")
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically)
                                ) {
                                    val previewTextColor = if (isSelected && !isMaterial2) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else if (isSelected && isMaterial2) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                    val isDarkPreview = androidx.compose.foundation.isSystemInDarkTheme()
                                    val unifiedAccent = com.example.ui.theme.getHeaderIndicatorsElementColor(isDarkPreview)
                                    val unifiedOnAccent = com.example.ui.theme.getHeaderIndicatorsOnElementColor(isDarkPreview)
                                    val previewAccentColor = if (isSelected && !isMaterial2) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else if (isSelected && isMaterial2) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        unifiedAccent
                                    }
                                    val previewOnAccentColor = if (isSelected && !isMaterial2) {
                                        MaterialTheme.colorScheme.primary
                                    } else if (isSelected && isMaterial2) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        unifiedOnAccent
                                    }
                                    val previewChargingColor = if (isSelected && !isMaterial2) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        Color(0xFF4CAF50)
                                    }

                                    Box(
                                        modifier = Modifier.heightIn(min = 26.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        BatteryIndicatorDisplay(
                                            percentage = previewPercentage,
                                            isCharging = isSelected && previewCharging,
                                            style = style,
                                            contentColor = previewTextColor,
                                            accentColor = previewAccentColor,
                                            onAccentColor = previewOnAccentColor,
                                            chargingColor = previewChargingColor,
                                            sizeScale = 1.12f,
                                            baseFontSize = 13.sp,
                                            isPreview = true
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

        // Sub-page pills when the active category has > 4 items
        if (activeCategoryPageIndices.size > 1) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                activeCategoryPageIndices.forEachIndexed { subIdx, globalPageIdx ->
                    val isSubActive = targetPageSafe == globalPageIdx
                    val ownsStyleOnSubPage = selectedStyle != null && selectedStyle in pages[globalPageIdx].second
                    val subInteraction = remember { MutableInteractionSource() }
                    val subPress = rememberExpressivePressProgress(subInteraction)
                    val subScale = lerp(1f, 0.92f, subPress).coerceIn(0.84f, 1.07f)
                    val subShape = SegmentedButtonShapes.animateShape(
                        index = subIdx,
                        count = activeCategoryPageIndices.size,
                        isSelected = isSubActive,
                        pressProgress = subPress,
                        pressedCorner = 10.dp
                    )
                    Surface(
                        onClick = { scope.launch { pagerState.animateScrollToPage(globalPageIdx) } },
                        shape = subShape,
                        color = settingsChooserContainerColor(isSubActive),
                        border = settingsChooserBorder(isSubActive),
                        interactionSource = subInteraction,
                        modifier = Modifier
                            .graphicsLayer {
                                scaleX = subScale
                                scaleY = subScale
                            }
                            .widthIn(min = 56.dp)
                            .heightIn(min = 32.dp)
                            .testTag("${tabTagPrefix}_subpage_${subIdx}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (!isSubActive && ownsStyleOnSubPage) {
                                Box(
                                    modifier = Modifier
                                        .size(4.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary)
                                )
                            }
                            Text(
                                text = "${subIdx + 1}",
                                fontSize = 11.sp,
                                fontWeight = if (isSubActive) FontWeight.Bold else FontWeight.Medium,
                                color = settingsChooserContentColor(isSubActive),
                                style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                            )
                        }
                    }
                }
            }
        }
    }
}
