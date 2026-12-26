package com.example.ui.customizer

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import com.example.data.PanelPreferences
import com.example.data.QsTileRippleEffect
import com.example.ui.theme.ExpressiveIconButton
import com.example.ui.theme.ExpressiveMotion
import com.example.ui.theme.ExpressiveTextButton
import com.example.ui.theme.ExpressiveTheme
import com.example.ui.theme.SegmentedButtonShapes
import com.example.ui.theme.animateExpressiveFourCornerShape
import com.example.ui.theme.rememberExpressivePressProgress
import com.example.ui.tile.qsTileRippleEffect
import kotlinx.coroutines.launch

@Composable
fun QsTileRippleEffectCard(
    shape: androidx.compose.ui.graphics.Shape,
    collapseExpandOptions: Boolean = true
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    var expanded by rememberSaveable { mutableStateOf(false) }

    val selectedEffect by PanelPreferences.qsTileRippleEffect.collectAsState()
    val glowIntensity by PanelPreferences.qsTilePressGlowIntensity.collectAsState()
    val glowDurationMs by PanelPreferences.qsTilePressGlowDurationMs.collectAsState()

    val pages = remember { QsTileRippleEffect.entries.chunked(4) }
    val initialPage = remember { pages.indexOfFirst { selectedEffect in it }.coerceAtLeast(0) }
    val pagerState = rememberPagerState(initialPage = initialPage, pageCount = { pages.size })
    val scope = rememberCoroutineScope()

    LaunchedEffect(selectedEffect) {
        val targetPage = pages.indexOfFirst { selectedEffect in it }
        if (targetPage >= 0 && targetPage != pagerState.currentPage) {
            pagerState.animateScrollToPage(targetPage)
        }
    }

    PinnableCardWrapper("qs_tile_ripple_effect_card", CustomizeCategory.QS_DESIGN, "Ripple Effect Chooser") {
        SettingsCard(
            shape = shape,
            modifier = Modifier.testTag("qs_tile_ripple_effect_card")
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
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = com.example.ui.theme.settingsOptionIconTint(MaterialTheme.colorScheme.onPrimaryContainer),
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        SettingsTitleDescription(
                            title = "Ripple Effect Chooser",
                            description = "Choose a touch ripple style. Tap any preset to preview it directly.",
                            modifier = Modifier.weight(1f),
                            descriptionFontSize = 12.sp
                        )
                    }

                    if (collapseExpandOptions) {
                        val chevronRotation by animateFloatAsState(
                            targetValue = if (expanded) 180f else 0f,
                            animationSpec = ExpressiveMotion.spatialFast(),
                            label = "qs_ripple_effect_chevron"
                        )
                        ExpressiveIconButton(
                            onClick = { expanded = !expanded },
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("toggle_expand_qs_tile_ripple_effect")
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
                                val ownsSelected = selectedEffect in pageItems
                                val tabColor by animateColorAsState(
                                    targetValue = if (isTabActive) {
                                        ExpressiveTheme.colors.selectorSelected
                                    } else {
                                        ExpressiveTheme.colors.nestedElementSurface
                                    },
                                    animationSpec = ExpressiveMotion.effectsFast(),
                                    label = "ripple_tab_bg_$idx"
                                )
                                val tabTextColor by animateColorAsState(
                                    targetValue = if (isTabActive) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    animationSpec = ExpressiveMotion.effectsFast(),
                                    label = "ripple_tab_fg_$idx"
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
                                        .heightIn(min = 40.dp)
                                        .testTag("qs_tile_ripple_tab_${idx + 1}")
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
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("qs_tile_ripple_pager")
                        ) { pageIndex ->
                            val pageEffects = pages[pageIndex]
                            val rows = remember(pageEffects) { pageEffects.chunked(2) }
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                rows.forEachIndexed { rowIndex, rowEffects ->
                                    val isFirstRow = rowIndex == 0
                                    val isLastRow = rowIndex == rows.lastIndex
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        rowEffects.forEachIndexed { colIndex, effect ->
                                            val isSelected = selectedEffect == effect
                                            val isFirstCol = colIndex == 0
                                            val isLastCol = colIndex == rowEffects.lastIndex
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
                                                label = "ripple_effect_tile_bg_${effect.id}"
                                            )
                                            val rippleTint = if (isSelected) {
                                                MaterialTheme.colorScheme.onPrimary
                                            } else {
                                                MaterialTheme.colorScheme.primary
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
                                                    .qsTileRippleEffect(
                                                        interactionSource = tileInteraction,
                                                        enabled = true,
                                                        effectOverride = effect,
                                                        rippleShape = tileShape,
                                                        rippleColor = rippleTint
                                                    )
                                                    .clickable(
                                                        interactionSource = tileInteraction,
                                                        indication = null,
                                                        onClick = {
                                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                            PanelPreferences.setQsTileRippleEffect(context, effect)
                                                        }
                                                    )
                                                    .heightIn(min = 64.dp)
                                                    .testTag("qs_tile_ripple_effect_${effect.id}")
                                            ) {
                                                Column(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically)
                                                ) {
                                                    Text(
                                                        text = effect.label,
                                                        fontSize = 13.sp,
                                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                                        color = if (isSelected) {
                                                            MaterialTheme.colorScheme.onPrimary
                                                        } else {
                                                            MaterialTheme.colorScheme.onSurface
                                                        },
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                                                    )
                                                    Text(
                                                        text = effect.shortLabel,
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Medium,
                                                        color = if (isSelected) {
                                                            MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                                                        } else {
                                                            MaterialTheme.colorScheme.onSurfaceVariant
                                                        },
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

                        if (selectedEffect != QsTileRippleEffect.NONE && selectedEffect != QsTileRippleEffect.STANDARD_RIPPLE) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${selectedEffect.label} Settings",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                ExpressiveTextButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        PanelPreferences.resetQsTileRippleEffectParams(context, selectedEffect)
                                    },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                    modifier = Modifier
                                        .heightIn(min = 28.dp)
                                        .testTag("reset_ripple_effect_params")
                                ) {
                                    Text(
                                        text = "Reset",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }

                            RippleParamSlider(
                                label = "Effect Intensity",
                                value = glowIntensity,
                                valueRange = 0.15f..0.95f,
                                valueText = "${(glowIntensity * 100).toInt()}%",
                                onValueChange = { PanelPreferences.setQsTilePressGlowIntensity(context, it) }
                            )
                            RippleParamSlider(
                                label = "Effect Duration",
                                value = glowDurationMs,
                                valueRange = 120f..450f,
                                valueText = "${glowDurationMs.toInt()} ms",
                                onValueChange = { PanelPreferences.setQsTilePressGlowDurationMs(context, it) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RippleParamSlider(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    valueText: String,
    onValueChange: (Float) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = valueText,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            modifier = Modifier.fillMaxWidth(),
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f)
            )
        )
    }
}
