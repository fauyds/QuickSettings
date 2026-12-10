package com.example.ui.customizer

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.PanelPreferences
import com.example.data.QsTilePressAnimation
import com.example.ui.tile.qsTilePressAnimation
import com.example.ui.theme.LocalIsDarkTheme

@Composable
fun QsTilePressAnimationCard(
    shape: androidx.compose.ui.graphics.Shape,
    collapseExpandOptions: Boolean = true
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val isDark = LocalIsDarkTheme.current
    var expanded by rememberSaveable { mutableStateOf(false) }

    val selectedAnim by PanelPreferences.qsTilePressAnimation.collectAsState()

    // Parameters
    val bounceScale by PanelPreferences.qsTilePressBounceScale.collectAsState()
    val bounceBounciness by PanelPreferences.qsTilePressBounceBounciness.collectAsState()
    val bounceDurationMs by PanelPreferences.qsTilePressBounceDurationMs.collectAsState()

    val squeezeScaleY by PanelPreferences.qsTilePressSqueezeScaleY.collectAsState()
    val squeezeScaleX by PanelPreferences.qsTilePressSqueezeScaleX.collectAsState()
    val squeezeBounciness by PanelPreferences.qsTilePressSqueezeBounciness.collectAsState()

    val tiltAngle by PanelPreferences.qsTilePressTiltAngle.collectAsState()
    val tiltScale by PanelPreferences.qsTilePressTiltScale.collectAsState()
    val tiltDepthDp by PanelPreferences.qsTilePressTiltDepthDp.collectAsState()

    val glowIntensity by PanelPreferences.qsTilePressGlowIntensity.collectAsState()
    val glowScale by PanelPreferences.qsTilePressGlowScale.collectAsState()
    val glowDurationMs by PanelPreferences.qsTilePressGlowDurationMs.collectAsState()

    val wobbleAngle by PanelPreferences.qsTilePressWobbleAngle.collectAsState()
    val wobbleScale by PanelPreferences.qsTilePressWobbleScale.collectAsState()
    val wobbleDurationMs by PanelPreferences.qsTilePressWobbleDurationMs.collectAsState()

    val popScale by PanelPreferences.qsTilePressPopScale.collectAsState()
    val popBounciness by PanelPreferences.qsTilePressPopBounciness.collectAsState()
    val popDurationMs by PanelPreferences.qsTilePressPopDurationMs.collectAsState()

    PinnableCardWrapper("qs_tile_press_animation_card", CustomizeCategory.QS_DESIGN, "Tile Press Animation") {
        SettingsCard(
            shape = shape,
            modifier = Modifier.testTag("qs_tile_press_animation_card")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (collapseExpandOptions) {
                                Modifier.clickable { expanded = !expanded }
                            } else {
                                Modifier
                            }
                        ),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.TouchApp,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        SettingsTitleDescription(
                            title = "QS Tile On-Press Animation",
                            description = "Current: ${selectedAnim.label}. Tap or hold tiles below to preview live motion.",
                            modifier = Modifier.weight(1f),
                            descriptionFontSize = 12.sp
                        )
                    }

                    if (collapseExpandOptions) {
                        val chevronRotation by animateFloatAsState(
                            targetValue = if (expanded) 180f else 0f,
                            animationSpec = tween(durationMillis = 250),
                            label = "qs_press_anim_chevron"
                        )
                        Icon(
                            imageVector = Icons.Default.ExpandMore,
                            contentDescription = if (expanded) "Collapse" else "Expand",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .size(28.dp)
                                .graphicsLayer { rotationZ = chevronRotation }
                                .testTag("toggle_expand_qs_tile_press_animation")
                        )
                    }
                }

                // Expandable Content
                AnimatedVisibility(
                    visible = !collapseExpandOptions || expanded,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // 1. Live Interactive Preview Stage
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isDark) Color(0xFF262626) else Color(0xFFE6E6E6)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "Interactive Preview Stage",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Circle Tile Preview
                                    val circleInteraction = remember { MutableInteractionSource() }
                                    Box(
                                        modifier = Modifier
                                            .size(56.dp)
                                            .qsTilePressAnimation(
                                                interactionSource = circleInteraction,
                                                enabled = true,
                                                glowShape = CircleShape
                                            )
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary)
                                            .clickable(
                                                interactionSource = circleInteraction,
                                                indication = null,
                                                onClick = { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
                                            )
                                            .testTag("preview_circle_tile"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.TouchApp,
                                            contentDescription = "Test Circle Tile",
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(20.dp))

                                    // Pill Tile Preview
                                    val pillInteraction = remember { MutableInteractionSource() }
                                    val pillShape = RoundedCornerShape(24.dp)
                                    Box(
                                        modifier = Modifier
                                            .height(52.dp)
                                            .width(110.dp)
                                            .qsTilePressAnimation(
                                                interactionSource = pillInteraction,
                                                enabled = true,
                                                glowShape = pillShape
                                            )
                                            .clip(pillShape)
                                            .background(MaterialTheme.colorScheme.primaryContainer)
                                            .clickable(
                                                interactionSource = pillInteraction,
                                                indication = null,
                                                onClick = { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
                                            )
                                            .testTag("preview_pill_tile"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = selectedAnim.shortLabel,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                }

                                Text(
                                    text = "Tap or hold either tile to test the animation",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                )
                            }
                        }

                        // 2. Animation Mode Chooser
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Select Animation Preset",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            // None mode (Full width pill)
                            val isNoneSelected = selectedAnim == QsTilePressAnimation.NONE
                            val noneBg = if (isNoneSelected) MaterialTheme.colorScheme.primary else (if (isDark) Color(0xFF333333) else Color(0xFFF0F0F0))
                            val noneText = if (isNoneSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(24.dp))
                                    .background(noneBg)
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        PanelPreferences.setQsTilePressAnimation(context, QsTilePressAnimation.NONE)
                                    }
                                    .testTag("qs_tile_press_anim_none"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${QsTilePressAnimation.NONE.label} — ${QsTilePressAnimation.NONE.description}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = noneText
                                )
                            }

                            // 2-column Bento Grid for the other 6 animations
                            val gridAnims = listOf(
                                QsTilePressAnimation.BOUNCE,
                                QsTilePressAnimation.ELASTIC_SQUEEZE,
                                QsTilePressAnimation.DEPTH_TILT,
                                QsTilePressAnimation.GLOW_PULSE,
                                QsTilePressAnimation.WOBBLE,
                                QsTilePressAnimation.POP_EXPAND
                            )

                            gridAnims.chunked(2).forEach { rowItems ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    rowItems.forEach { anim ->
                                        val isSelected = selectedAnim == anim
                                        val cellBg = if (isSelected) MaterialTheme.colorScheme.primary else (if (isDark) Color(0xFF333333) else Color(0xFFF0F0F0))
                                        val cellFg = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                        val cellInteraction = remember { MutableInteractionSource() }

                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(64.dp)
                                                .qsTilePressAnimation(
                                                    interactionSource = cellInteraction,
                                                    enabled = true,
                                                    animationOverride = anim,
                                                    glowShape = RoundedCornerShape(16.dp)
                                                )
                                                .clip(RoundedCornerShape(16.dp))
                                                .background(cellBg)
                                                .clickable(
                                                    interactionSource = cellInteraction,
                                                    indication = null,
                                                    onClick = {
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        PanelPreferences.setQsTilePressAnimation(context, anim)
                                                    }
                                                )
                                                .padding(horizontal = 10.dp)
                                                .testTag("qs_tile_press_anim_${anim.id}"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.Center
                                            ) {
                                                Text(
                                                    text = anim.label,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = cellFg,
                                                    maxLines = 1
                                                )
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Text(
                                                    text = anim.shortLabel,
                                                    fontSize = 10.sp,
                                                    color = cellFg.copy(alpha = 0.75f),
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // 3. Per-Animation Setup Sliders Section
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (isDark) Color(0xFF1F1F1F) else Color(0xFFFAFAFA))
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${selectedAnim.label} Parameters",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )

                                if (selectedAnim != QsTilePressAnimation.NONE) {
                                    TextButton(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            PanelPreferences.resetQsTilePressAnimationParams(context, selectedAnim)
                                        },
                                        modifier = Modifier.testTag("reset_press_anim_params")
                                    ) {
                                        Text(text = "Reset Defaults", fontSize = 11.sp)
                                    }
                                }
                            }

                            when (selectedAnim) {
                                QsTilePressAnimation.NONE -> {
                                    Text(
                                        text = "Tiles respond instantly on tap without press motion or physics.",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                QsTilePressAnimation.BOUNCE -> {
                                    SliderParamRow(
                                        label = "Press Scale",
                                        value = bounceScale,
                                        valueRange = 0.72f..0.98f,
                                        valueText = "${(bounceScale * 100).toInt()}%",
                                        onValueChange = { PanelPreferences.setQsTilePressBounceScale(context, it) }
                                    )
                                    SliderParamRow(
                                        label = "Spring Bounciness",
                                        value = bounceBounciness,
                                        valueRange = 0f..1f,
                                        valueText = "${(bounceBounciness * 100).toInt()}%",
                                        onValueChange = { PanelPreferences.setQsTilePressBounceBounciness(context, it) }
                                    )
                                    SliderParamRow(
                                        label = "Response Speed",
                                        value = bounceDurationMs,
                                        valueRange = 80f..320f,
                                        valueText = "${bounceDurationMs.toInt()} ms",
                                        onValueChange = { PanelPreferences.setQsTilePressBounceDurationMs(context, it) }
                                    )
                                }
                                QsTilePressAnimation.ELASTIC_SQUEEZE -> {
                                    SliderParamRow(
                                        label = "Vertical Squash",
                                        value = squeezeScaleY,
                                        valueRange = 0.72f..0.96f,
                                        valueText = "${(squeezeScaleY * 100).toInt()}%",
                                        onValueChange = { PanelPreferences.setQsTilePressSqueezeScaleY(context, it) }
                                    )
                                    SliderParamRow(
                                        label = "Horizontal Stretch",
                                        value = squeezeScaleX,
                                        valueRange = 1.00f..1.20f,
                                        valueText = "${(squeezeScaleX * 100).toInt()}%",
                                        onValueChange = { PanelPreferences.setQsTilePressSqueezeScaleX(context, it) }
                                    )
                                    SliderParamRow(
                                        label = "Spring Elasticity",
                                        value = squeezeBounciness,
                                        valueRange = 0f..1f,
                                        valueText = "${(squeezeBounciness * 100).toInt()}%",
                                        onValueChange = { PanelPreferences.setQsTilePressSqueezeBounciness(context, it) }
                                    )
                                }
                                QsTilePressAnimation.DEPTH_TILT -> {
                                    SliderParamRow(
                                        label = "3D Tilt Angle",
                                        value = tiltAngle,
                                        valueRange = 4f..24f,
                                        valueText = "${tiltAngle.toInt()}°",
                                        onValueChange = { PanelPreferences.setQsTilePressTiltAngle(context, it) }
                                    )
                                    SliderParamRow(
                                        label = "Push Scale",
                                        value = tiltScale,
                                        valueRange = 0.84f..1.00f,
                                        valueText = "${(tiltScale * 100).toInt()}%",
                                        onValueChange = { PanelPreferences.setQsTilePressTiltScale(context, it) }
                                    )
                                    SliderParamRow(
                                        label = "Press Depth",
                                        value = tiltDepthDp,
                                        valueRange = 0f..8f,
                                        valueText = "${String.format("%.1f", tiltDepthDp)} dp",
                                        onValueChange = { PanelPreferences.setQsTilePressTiltDepthDp(context, it) }
                                    )
                                }
                                QsTilePressAnimation.GLOW_PULSE -> {
                                    SliderParamRow(
                                        label = "Glow Intensity",
                                        value = glowIntensity,
                                        valueRange = 0.15f..0.95f,
                                        valueText = "${(glowIntensity * 100).toInt()}%",
                                        onValueChange = { PanelPreferences.setQsTilePressGlowIntensity(context, it) }
                                    )
                                    SliderParamRow(
                                        label = "Press Scale",
                                        value = glowScale,
                                        valueRange = 0.82f..1.00f,
                                        valueText = "${(glowScale * 100).toInt()}%",
                                        onValueChange = { PanelPreferences.setQsTilePressGlowScale(context, it) }
                                    )
                                    SliderParamRow(
                                        label = "Pulse Duration",
                                        value = glowDurationMs,
                                        valueRange = 120f..450f,
                                        valueText = "${glowDurationMs.toInt()} ms",
                                        onValueChange = { PanelPreferences.setQsTilePressGlowDurationMs(context, it) }
                                    )
                                }
                                QsTilePressAnimation.WOBBLE -> {
                                    SliderParamRow(
                                        label = "Wobble Angle",
                                        value = wobbleAngle,
                                        valueRange = 2f..16f,
                                        valueText = "${wobbleAngle.toInt()}°",
                                        onValueChange = { PanelPreferences.setQsTilePressWobbleAngle(context, it) }
                                    )
                                    SliderParamRow(
                                        label = "Press Scale",
                                        value = wobbleScale,
                                        valueRange = 0.82f..0.98f,
                                        valueText = "${(wobbleScale * 100).toInt()}%",
                                        onValueChange = { PanelPreferences.setQsTilePressWobbleScale(context, it) }
                                    )
                                    SliderParamRow(
                                        label = "Wobble Duration",
                                        value = wobbleDurationMs,
                                        valueRange = 120f..400f,
                                        valueText = "${wobbleDurationMs.toInt()} ms",
                                        onValueChange = { PanelPreferences.setQsTilePressWobbleDurationMs(context, it) }
                                    )
                                }
                                QsTilePressAnimation.POP_EXPAND -> {
                                    SliderParamRow(
                                        label = "Pop Scale",
                                        value = popScale,
                                        valueRange = 1.03f..1.22f,
                                        valueText = "${(popScale * 100).toInt()}%",
                                        onValueChange = { PanelPreferences.setQsTilePressPopScale(context, it) }
                                    )
                                    SliderParamRow(
                                        label = "Spring Bounciness",
                                        value = popBounciness,
                                        valueRange = 0f..1f,
                                        valueText = "${(popBounciness * 100).toInt()}%",
                                        onValueChange = { PanelPreferences.setQsTilePressPopBounciness(context, it) }
                                    )
                                    SliderParamRow(
                                        label = "Response Speed",
                                        value = popDurationMs,
                                        valueRange = 80f..300f,
                                        valueText = "${popDurationMs.toInt()} ms",
                                        onValueChange = { PanelPreferences.setQsTilePressPopDurationMs(context, it) }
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
private fun SliderParamRow(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    valueText: String,
    onValueChange: (Float) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = valueText,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            modifier = Modifier.height(28.dp)
        )
    }
}
