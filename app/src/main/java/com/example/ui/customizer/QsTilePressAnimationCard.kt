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
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.TouchApp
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
import com.example.data.QsTilePressAnimation
import com.example.ui.theme.ExpressiveIconButton
import com.example.ui.theme.ExpressiveMotion
import com.example.ui.theme.ExpressiveTextButton
import com.example.ui.theme.ExpressiveTheme
import com.example.ui.theme.SegmentedButtonShapes
import com.example.ui.theme.animateExpressiveFourCornerShape
import com.example.ui.theme.rememberExpressivePressProgress
import com.example.ui.tile.qsTilePressAnimation
import kotlinx.coroutines.launch

@Composable
fun QsTilePressAnimationCard(
    shape: androidx.compose.ui.graphics.Shape,
    collapseExpandOptions: Boolean = true
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    var expanded by rememberSaveable { mutableStateOf(false) }

    val selectedAnim by PanelPreferences.qsTilePressAnimation.collectAsState()

    val bounceScale by PanelPreferences.qsTilePressBounceScale.collectAsState()
    val bounceBounciness by PanelPreferences.qsTilePressBounceBounciness.collectAsState()
    val bounceDurationMs by PanelPreferences.qsTilePressBounceDurationMs.collectAsState()

    val squeezeScaleY by PanelPreferences.qsTilePressSqueezeScaleY.collectAsState()
    val squeezeScaleX by PanelPreferences.qsTilePressSqueezeScaleX.collectAsState()
    val squeezeBounciness by PanelPreferences.qsTilePressSqueezeBounciness.collectAsState()

    val tiltAngle by PanelPreferences.qsTilePressTiltAngle.collectAsState()
    val tiltScale by PanelPreferences.qsTilePressTiltScale.collectAsState()
    val tiltDepthDp by PanelPreferences.qsTilePressTiltDepthDp.collectAsState()

    val wobbleAngle by PanelPreferences.qsTilePressWobbleAngle.collectAsState()
    val wobbleScale by PanelPreferences.qsTilePressWobbleScale.collectAsState()
    val wobbleDurationMs by PanelPreferences.qsTilePressWobbleDurationMs.collectAsState()

    val popScale by PanelPreferences.qsTilePressPopScale.collectAsState()
    val popBounciness by PanelPreferences.qsTilePressPopBounciness.collectAsState()
    val popDurationMs by PanelPreferences.qsTilePressPopDurationMs.collectAsState()

    val jellyStrength by PanelPreferences.qsTilePressJellyStrength.collectAsState()
    val jellyDurationMs by PanelPreferences.qsTilePressJellyDurationMs.collectAsState()

    val spinAngle by PanelPreferences.qsTilePressSpinAngle.collectAsState()
    val spinScale by PanelPreferences.qsTilePressSpinScale.collectAsState()

    val heartbeatScale by PanelPreferences.qsTilePressHeartbeatScale.collectAsState()
    val heartbeatDurationMs by PanelPreferences.qsTilePressHeartbeatDurationMs.collectAsState()

    val hopHeightDp by PanelPreferences.qsTilePressHopHeightDp.collectAsState()
    val hopScale by PanelPreferences.qsTilePressHopScale.collectAsState()
    val hopBounciness by PanelPreferences.qsTilePressHopBounciness.collectAsState()

    val rubberStretch by PanelPreferences.qsTilePressRubberStretch.collectAsState()
    val rubberDurationMs by PanelPreferences.qsTilePressRubberDurationMs.collectAsState()

    val clickScale by PanelPreferences.qsTilePressClickScale.collectAsState()
    val clickDepthDp by PanelPreferences.qsTilePressClickDepthDp.collectAsState()

    val pages = remember { QsTilePressAnimation.entries.chunked(4) }
    val initialPage = remember { pages.indexOfFirst { selectedAnim in it }.coerceAtLeast(0) }
    val pagerState = rememberPagerState(initialPage = initialPage, pageCount = { pages.size })
    val scope = rememberCoroutineScope()

    LaunchedEffect(selectedAnim) {
        val targetPage = pages.indexOfFirst { selectedAnim in it }
        if (targetPage >= 0 && targetPage != pagerState.currentPage) {
            pagerState.animateScrollToPage(targetPage)
        }
    }

    PinnableCardWrapper("qs_tile_press_animation_card", CustomizeCategory.QS_DESIGN, "Tile Press Animation") {
        SettingsCard(
            shape = shape,
            modifier = Modifier.testTag("qs_tile_press_animation_card")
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
                                imageVector = Icons.Default.TouchApp,
                                contentDescription = null,
                                tint = com.example.ui.theme.settingsOptionIconTint(MaterialTheme.colorScheme.onPrimaryContainer),
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        SettingsTitleDescription(
                            title = "QS Tile On-Press Animation",
                            description = "Choose a press motion style. Tap any preset to feel it live.",
                            modifier = Modifier.weight(1f),
                            descriptionFontSize = 12.sp
                        )
                    }

                    if (collapseExpandOptions) {
                        val chevronRotation by animateFloatAsState(
                            targetValue = if (expanded) 180f else 0f,
                            animationSpec = ExpressiveMotion.spatialFast(),
                            label = "qs_press_anim_chevron"
                        )
                        ExpressiveIconButton(
                            onClick = { expanded = !expanded },
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("toggle_expand_qs_tile_press_animation")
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
                                val ownsSelected = selectedAnim in pageItems
                                val tabColor by animateColorAsState(
                                    targetValue = if (isTabActive) {
                                        ExpressiveTheme.colors.selectorSelected
                                    } else {
                                        ExpressiveTheme.colors.nestedElementSurface
                                    },
                                    animationSpec = ExpressiveMotion.effectsFast(),
                                    label = "press_anim_tab_bg_$idx"
                                )
                                val tabTextColor by animateColorAsState(
                                    targetValue = if (isTabActive) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    animationSpec = ExpressiveMotion.effectsFast(),
                                    label = "press_anim_tab_fg_$idx"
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
                                        .testTag("qs_tile_press_anim_tab_${idx + 1}")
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
                                .testTag("qs_tile_press_anim_pager")
                        ) { pageIndex ->
                            val pageAnims = pages[pageIndex]
                            val rows = remember(pageAnims) { pageAnims.chunked(2) }
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                rows.forEachIndexed { rowIndex, rowAnims ->
                                    val isFirstRow = rowIndex == 0
                                    val isLastRow = rowIndex == rows.lastIndex
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        rowAnims.forEachIndexed { colIndex, anim ->
                                            val isSelected = selectedAnim == anim
                                            val isFirstCol = colIndex == 0
                                            val isLastCol = colIndex == rowAnims.lastIndex
                                            val tileInteraction = remember { MutableInteractionSource() }
                                            val tilePress = rememberExpressivePressProgress(tileInteraction)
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
                                                label = "press_anim_tile_bg_${anim.id}"
                                            )
                                            Surface(
                                                shape = tileShape,
                                                color = tileColor,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .qsTilePressAnimation(
                                                        interactionSource = tileInteraction,
                                                        enabled = true,
                                                        animationOverride = anim
                                                    )
                                                    .clip(tileShape)
                                                    .clickable(
                                                        interactionSource = tileInteraction,
                                                        indication = null,
                                                        onClick = {
                                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                            PanelPreferences.setQsTilePressAnimation(context, anim)
                                                        }
                                                    )
                                                    .heightIn(min = 64.dp)
                                                    .testTag("qs_tile_press_anim_${anim.id}")
                                            ) {
                                                Column(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically)
                                                ) {
                                                    Text(
                                                        text = anim.label,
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
                                                        text = anim.shortLabel,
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

                        if (selectedAnim != QsTilePressAnimation.NONE) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${selectedAnim.label} Settings",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                ExpressiveTextButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        PanelPreferences.resetQsTilePressAnimationParams(context, selectedAnim)
                                    },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                    modifier = Modifier
                                        .heightIn(min = 28.dp)
                                        .testTag("reset_press_anim_params")
                                ) {
                                    Text(
                                        text = "Reset",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }

                            when (selectedAnim) {
                                QsTilePressAnimation.NONE -> Unit
                                QsTilePressAnimation.BOUNCE -> {
                                    PressParamSlider(
                                        label = "Press Scale",
                                        value = bounceScale,
                                        valueRange = 0.72f..0.98f,
                                        valueText = "${(bounceScale * 100).toInt()}%",
                                        onValueChange = { PanelPreferences.setQsTilePressBounceScale(context, it) }
                                    )
                                    PressParamSlider(
                                        label = "Spring Bounciness",
                                        value = bounceBounciness,
                                        valueRange = 0f..1f,
                                        valueText = "${(bounceBounciness * 100).toInt()}%",
                                        onValueChange = { PanelPreferences.setQsTilePressBounceBounciness(context, it) }
                                    )
                                    PressParamSlider(
                                        label = "Response Speed",
                                        value = bounceDurationMs,
                                        valueRange = 80f..320f,
                                        valueText = "${bounceDurationMs.toInt()} ms",
                                        onValueChange = { PanelPreferences.setQsTilePressBounceDurationMs(context, it) }
                                    )
                                }
                                QsTilePressAnimation.ELASTIC_SQUEEZE -> {
                                    PressParamSlider(
                                        label = "Vertical Squash",
                                        value = squeezeScaleY,
                                        valueRange = 0.72f..0.96f,
                                        valueText = "${(squeezeScaleY * 100).toInt()}%",
                                        onValueChange = { PanelPreferences.setQsTilePressSqueezeScaleY(context, it) }
                                    )
                                    PressParamSlider(
                                        label = "Horizontal Stretch",
                                        value = squeezeScaleX,
                                        valueRange = 1.00f..1.20f,
                                        valueText = "${(squeezeScaleX * 100).toInt()}%",
                                        onValueChange = { PanelPreferences.setQsTilePressSqueezeScaleX(context, it) }
                                    )
                                    PressParamSlider(
                                        label = "Spring Elasticity",
                                        value = squeezeBounciness,
                                        valueRange = 0f..1f,
                                        valueText = "${(squeezeBounciness * 100).toInt()}%",
                                        onValueChange = { PanelPreferences.setQsTilePressSqueezeBounciness(context, it) }
                                    )
                                }
                                QsTilePressAnimation.DEPTH_TILT -> {
                                    PressParamSlider(
                                        label = "3D Tilt Angle",
                                        value = tiltAngle,
                                        valueRange = 4f..24f,
                                        valueText = "${tiltAngle.toInt()}°",
                                        onValueChange = { PanelPreferences.setQsTilePressTiltAngle(context, it) }
                                    )
                                    PressParamSlider(
                                        label = "Push Scale",
                                        value = tiltScale,
                                        valueRange = 0.84f..1.00f,
                                        valueText = "${(tiltScale * 100).toInt()}%",
                                        onValueChange = { PanelPreferences.setQsTilePressTiltScale(context, it) }
                                    )
                                    PressParamSlider(
                                        label = "Press Depth",
                                        value = tiltDepthDp,
                                        valueRange = 0f..8f,
                                        valueText = "${String.format("%.1f", tiltDepthDp)} dp",
                                        onValueChange = { PanelPreferences.setQsTilePressTiltDepthDp(context, it) }
                                    )
                                }
                                QsTilePressAnimation.WOBBLE -> {
                                    PressParamSlider(
                                        label = "Wobble Angle",
                                        value = wobbleAngle,
                                        valueRange = 2f..16f,
                                        valueText = "${wobbleAngle.toInt()}°",
                                        onValueChange = { PanelPreferences.setQsTilePressWobbleAngle(context, it) }
                                    )
                                    PressParamSlider(
                                        label = "Press Scale",
                                        value = wobbleScale,
                                        valueRange = 0.82f..0.98f,
                                        valueText = "${(wobbleScale * 100).toInt()}%",
                                        onValueChange = { PanelPreferences.setQsTilePressWobbleScale(context, it) }
                                    )
                                    PressParamSlider(
                                        label = "Wobble Duration",
                                        value = wobbleDurationMs,
                                        valueRange = 120f..400f,
                                        valueText = "${wobbleDurationMs.toInt()} ms",
                                        onValueChange = { PanelPreferences.setQsTilePressWobbleDurationMs(context, it) }
                                    )
                                }
                                QsTilePressAnimation.POP_EXPAND -> {
                                    PressParamSlider(
                                        label = "Pop Scale",
                                        value = popScale,
                                        valueRange = 1.03f..1.22f,
                                        valueText = "${(popScale * 100).toInt()}%",
                                        onValueChange = { PanelPreferences.setQsTilePressPopScale(context, it) }
                                    )
                                    PressParamSlider(
                                        label = "Spring Bounciness",
                                        value = popBounciness,
                                        valueRange = 0f..1f,
                                        valueText = "${(popBounciness * 100).toInt()}%",
                                        onValueChange = { PanelPreferences.setQsTilePressPopBounciness(context, it) }
                                    )
                                    PressParamSlider(
                                        label = "Response Speed",
                                        value = popDurationMs,
                                        valueRange = 80f..300f,
                                        valueText = "${popDurationMs.toInt()} ms",
                                        onValueChange = { PanelPreferences.setQsTilePressPopDurationMs(context, it) }
                                    )
                                }
                                QsTilePressAnimation.JELLY_SPRING -> {
                                    PressParamSlider(
                                        label = "Jelly Strength",
                                        value = jellyStrength,
                                        valueRange = 0.04f..0.24f,
                                        valueText = "${(jellyStrength * 100).toInt()}%",
                                        onValueChange = { PanelPreferences.setQsTilePressJellyStrength(context, it) }
                                    )
                                    PressParamSlider(
                                        label = "Jelly Duration",
                                        value = jellyDurationMs,
                                        valueRange = 140f..450f,
                                        valueText = "${jellyDurationMs.toInt()} ms",
                                        onValueChange = { PanelPreferences.setQsTilePressJellyDurationMs(context, it) }
                                    )
                                }
                                QsTilePressAnimation.SPIN_NUDGE -> {
                                    PressParamSlider(
                                        label = "Tilt Angle",
                                        value = spinAngle,
                                        valueRange = -20f..20f,
                                        valueText = "${spinAngle.toInt()}°",
                                        onValueChange = { PanelPreferences.setQsTilePressSpinAngle(context, it) }
                                    )
                                    PressParamSlider(
                                        label = "Tilt Scale",
                                        value = spinScale,
                                        valueRange = 0.82f..1.06f,
                                        valueText = "${(spinScale * 100).toInt()}%",
                                        onValueChange = { PanelPreferences.setQsTilePressSpinScale(context, it) }
                                    )
                                }
                                QsTilePressAnimation.HEARTBEAT -> {
                                    PressParamSlider(
                                        label = "Pulse Scale",
                                        value = heartbeatScale,
                                        valueRange = 1.04f..1.24f,
                                        valueText = "${(heartbeatScale * 100).toInt()}%",
                                        onValueChange = { PanelPreferences.setQsTilePressHeartbeatScale(context, it) }
                                    )
                                    PressParamSlider(
                                        label = "Pulse Duration",
                                        value = heartbeatDurationMs,
                                        valueRange = 180f..500f,
                                        valueText = "${heartbeatDurationMs.toInt()} ms",
                                        onValueChange = { PanelPreferences.setQsTilePressHeartbeatDurationMs(context, it) }
                                    )
                                }
                                QsTilePressAnimation.SPRING_HOP -> {
                                    PressParamSlider(
                                        label = "Hop Height",
                                        value = hopHeightDp,
                                        valueRange = 2f..14f,
                                        valueText = "${String.format("%.1f", hopHeightDp)} dp",
                                        onValueChange = { PanelPreferences.setQsTilePressHopHeightDp(context, it) }
                                    )
                                    PressParamSlider(
                                        label = "Hop Scale",
                                        value = hopScale,
                                        valueRange = 0.94f..1.16f,
                                        valueText = "${(hopScale * 100).toInt()}%",
                                        onValueChange = { PanelPreferences.setQsTilePressHopScale(context, it) }
                                    )
                                    PressParamSlider(
                                        label = "Spring Bounce",
                                        value = hopBounciness,
                                        valueRange = 0f..1f,
                                        valueText = "${(hopBounciness * 100).toInt()}%",
                                        onValueChange = { PanelPreferences.setQsTilePressHopBounciness(context, it) }
                                    )
                                }
                                QsTilePressAnimation.RUBBER_BAND -> {
                                    PressParamSlider(
                                        label = "Stretch Amount",
                                        value = rubberStretch,
                                        valueRange = 1.05f..1.28f,
                                        valueText = "${(rubberStretch * 100).toInt()}%",
                                        onValueChange = { PanelPreferences.setQsTilePressRubberStretch(context, it) }
                                    )
                                    PressParamSlider(
                                        label = "Rubber Duration",
                                        value = rubberDurationMs,
                                        valueRange = 140f..440f,
                                        valueText = "${rubberDurationMs.toInt()} ms",
                                        onValueChange = { PanelPreferences.setQsTilePressRubberDurationMs(context, it) }
                                    )
                                }
                                QsTilePressAnimation.TACTILE_CLICK -> {
                                    PressParamSlider(
                                        label = "Click Scale",
                                        value = clickScale,
                                        valueRange = 0.86f..0.99f,
                                        valueText = "${(clickScale * 100).toInt()}%",
                                        onValueChange = { PanelPreferences.setQsTilePressClickScale(context, it) }
                                    )
                                    PressParamSlider(
                                        label = "Click Depth",
                                        value = clickDepthDp,
                                        valueRange = 0f..6f,
                                        valueText = "${String.format("%.1f", clickDepthDp)} dp",
                                        onValueChange = { PanelPreferences.setQsTilePressClickDepthDp(context, it) }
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

@Composable
private fun PressParamSlider(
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
