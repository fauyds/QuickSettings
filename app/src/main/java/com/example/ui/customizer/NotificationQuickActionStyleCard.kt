package com.example.ui.customizer

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Quickreply
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.example.data.NotificationQuickActionStyle
import com.example.data.PanelPreferences
import com.example.ui.theme.ExpressiveIconButton
import com.example.ui.theme.ExpressiveMotion
import com.example.ui.theme.ExpressiveTheme
import com.example.ui.theme.SegmentedButtonShapes
import com.example.ui.theme.animateExpressiveFourCornerShape
import com.example.ui.theme.rememberExpressivePressProgress
import kotlinx.coroutines.launch

@Composable
fun NotificationQuickActionStyleCard(
    shape: androidx.compose.ui.graphics.Shape,
    collapseExpandOptions: Boolean = true
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    var expanded by rememberSaveable { mutableStateOf(false) }

    val selectedStyle by PanelPreferences.notificationQuickActionStyle.collectAsState()

    val pages = remember { NotificationQuickActionStyle.entries.chunked(4) }
    val initialPage = remember { pages.indexOfFirst { selectedStyle in it }.coerceAtLeast(0) }
    val pagerState = rememberPagerState(initialPage = initialPage, pageCount = { pages.size })
    val scope = rememberCoroutineScope()

    LaunchedEffect(selectedStyle) {
        val targetPage = pages.indexOfFirst { selectedStyle in it }
        if (targetPage >= 0 && targetPage != pagerState.currentPage) {
            pagerState.animateScrollToPage(targetPage)
        }
    }

    PinnableCardWrapper("notification_quick_action_style_card", CustomizeCategory.QS_DESIGN, "Quick Response Style") {
        SettingsCard(
            shape = shape,
            modifier = Modifier.testTag("notification_quick_action_style_card")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .then(
                                if (collapseExpandOptions) Modifier.pinnableClickable { expanded = !expanded } else Modifier
                            )
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(com.example.ui.theme.settingsOptionIconBackground(MaterialTheme.colorScheme.primaryContainer)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Quickreply,
                                contentDescription = null,
                                tint = com.example.ui.theme.settingsOptionIconTint(MaterialTheme.colorScheme.onPrimaryContainer),
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        SettingsTitleDescription(
                            title = "Quick Response Buttons Style",
                            description = "Style notification action and quick reply buttons.",
                            modifier = Modifier.weight(1f),
                            descriptionFontSize = 12.sp
                        )
                    }

                    if (collapseExpandOptions) {
                        val chevronRotation by animateFloatAsState(
                            targetValue = if (expanded) 180f else 0f,
                            animationSpec = ExpressiveMotion.spatialFast(),
                            label = "notif_quick_action_style_chevron"
                        )
                        ExpressiveIconButton(
                            onClick = { expanded = !expanded },
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("toggle_expand_notification_quick_action_style")
                        ) {
                            Icon(
                                imageVector = Icons.Default.ExpandMore,
                                contentDescription = if (expanded) "Collapse" else "Expand",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.graphicsLayer { rotationZ = chevronRotation }
                            )
                        }
                    }
                }

                AnimatedVisibility(
                    visible = !collapseExpandOptions || expanded,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val targetPageSafe = pagerState.targetPage.coerceIn(0, pages.lastIndex)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            pages.forEachIndexed { idx, pageItems ->
                                val isTabActive = targetPageSafe == idx
                                val ownsSelected = selectedStyle in pageItems
                                val tabColor by animateColorAsState(
                                    targetValue = if (isTabActive) {
                                        ExpressiveTheme.colors.selectorSelected
                                    } else {
                                        ExpressiveTheme.colors.nestedElementSurface
                                    },
                                    animationSpec = ExpressiveMotion.effectsFast(),
                                    label = "notif_quick_action_tab_bg_$idx"
                                )
                                val tabTextColor by animateColorAsState(
                                    targetValue = if (isTabActive) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    animationSpec = ExpressiveMotion.effectsFast(),
                                    label = "notif_quick_action_tab_fg_$idx"
                                )
                                val tabInteraction = remember { MutableInteractionSource() }
                                val tabPress = rememberExpressivePressProgress(tabInteraction)
                                val tabScale = lerp(1f, 0.92f, tabPress).coerceIn(0.84f, 1.07f)
                                val tabShape = SegmentedButtonShapes.animateShape(
                                    index = idx,
                                    count = pages.size,
                                    isSelected = isTabActive,
                                    pressProgress = tabPress,
                                    pressedCorner = 10.dp
                                )
                                Surface(
                                    onClick = { scope.launch { pagerState.animateScrollToPage(idx) } },
                                    shape = tabShape,
                                    color = tabColor,
                                    interactionSource = tabInteraction,
                                    modifier = Modifier
                                        .weight(1f)
                                        .graphicsLayer {
                                            scaleX = tabScale
                                            scaleY = tabScale
                                        }
                                        .heightIn(min = 40.dp)
                                        .testTag("notif_quick_action_tab_${idx + 1}")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 8.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (!isTabActive && ownsSelected) {
                                            Box(
                                                modifier = Modifier
                                                    .size(5.dp)
                                                    .clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.primary)
                                            )
                                        }
                                        Text(
                                            text = (idx + 1).toString(),
                                            fontSize = 12.sp,
                                            fontWeight = if (isTabActive) FontWeight.Bold else FontWeight.Medium,
                                            color = tabTextColor,
                                            maxLines = 1,
                                            style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                                        )
                                    }
                                }
                            }
                        }

                        HorizontalPager(
                            state = pagerState,
                            pageSpacing = 8.dp,
                            beyondViewportPageCount = 1,
                            verticalAlignment = Alignment.Top,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("notif_quick_action_pager")
                        ) { pageIndex ->
                            val pageStyles = pages[pageIndex]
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
                                                targetValue = if (isSelected) {
                                                    ExpressiveTheme.colors.selectorSelected
                                                } else {
                                                    ExpressiveTheme.colors.nestedElementSurface
                                                },
                                                animationSpec = ExpressiveMotion.effectsFast(),
                                                label = "notif_quick_action_tile_bg_${style.id}"
                                            )
                                            val contentColor = if (isSelected) {
                                                MaterialTheme.colorScheme.onPrimary
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            }
                                            Surface(
                                                shape = tileShape,
                                                color = tileColor,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .graphicsLayer {
                                                        scaleX = tileScale
                                                        scaleY = tileScale
                                                    }
                                                    .clip(tileShape)
                                                    .clickable(
                                                        interactionSource = tileInteraction,
                                                        indication = null,
                                                        onClick = {
                                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                            PanelPreferences.setNotificationQuickActionStyle(context, style)
                                                        }
                                                    )
                                                    .heightIn(min = 74.dp)
                                                    .testTag("notif_quick_action_style_${style.id}")
                                            ) {
                                                Column(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically)
                                                ) {
                                                    NotificationQuickActionMiniPreview(
                                                        style = style,
                                                        isTileSelected = isSelected
                                                    )
                                                    Text(
                                                        text = style.label,
                                                        fontSize = 12.sp,
                                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                                        color = contentColor,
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
            }
        }
    }
}

@Composable
private fun NotificationQuickActionMiniPreview(
    style: NotificationQuickActionStyle,
    isTileSelected: Boolean
) {
    val fg = if (isTileSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary
    val softBg = if (isTileSelected) {
        MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.22f)
    } else {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
    }
    val solidBg = if (isTileSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary
    val solidFg = if (isTileSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onPrimary

    when (style) {
        NotificationQuickActionStyle.PILL_FILLED -> {
            Surface(shape = RoundedCornerShape(50), color = softBg) {
                Text(
                    text = "Reply",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = fg,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                )
            }
        }
        NotificationQuickActionStyle.OUTLINED_PILL -> {
            Surface(
                shape = RoundedCornerShape(50),
                color = Color.Transparent,
                border = BorderStroke(1.dp, fg.copy(alpha = 0.75f))
            ) {
                Text(
                    text = "Reply",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = fg,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                )
            }
        }
        NotificationQuickActionStyle.SOFT_ROUNDED -> {
            Surface(shape = RoundedCornerShape(8.dp), color = softBg) {
                Text(
                    text = "Reply",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = fg,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                )
            }
        }
        NotificationQuickActionStyle.ACCENT_SOLID -> {
            Surface(shape = RoundedCornerShape(50), color = solidBg) {
                Text(
                    text = "Reply",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = solidFg,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                )
            }
        }
        NotificationQuickActionStyle.TEXT_MINIMAL -> {
            Text(
                text = "REPLY",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.4.sp,
                color = fg,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
            )
        }
        NotificationQuickActionStyle.TONAL_UNDERLINE -> {
            Surface(shape = RoundedCornerShape(6.dp), color = softBg) {
                Column(
                    modifier = Modifier.width(IntrinsicSize.Max),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Reply",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = fg,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                        style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp)
                            .background(fg)
                    )
                }
            }
        }
        NotificationQuickActionStyle.OREO_ACTION_BAR -> {
            val stripBg = if (isTileSelected) {
                Color.Black.copy(alpha = 0.22f)
            } else {
                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
            }
            val stripFg = if (isTileSelected) {
                MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.92f)
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth(0.85f)
                    .clip(RoundedCornerShape(4.dp))
                    .background(stripBg)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(0.8.dp)
                        .background(stripFg.copy(alpha = 0.16f))
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "REPLY",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = stripFg,
                        style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                    )
                    Text(
                        text = "MARK",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = stripFg,
                        style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                    )
                }
            }
        }
    }
}
