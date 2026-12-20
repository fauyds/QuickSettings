package com.example.ui.overlay

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.FormatListBulleted
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.PanelPreferences
import com.example.model.LargeTileCustomStyle
import com.example.model.QsTileModel
import com.example.model.RandomizerComplicationConfig
import com.example.model.RandomizerMode
import com.example.system.ComplicationDataHub
import com.example.ui.shape.insideShapeBorder
import com.example.ui.shape.panelTopRim
import com.example.ui.shape.panelTopRimBackground
import com.example.ui.theme.LocalIsDarkTheme
import kotlinx.coroutines.delay
import kotlin.random.Random

/**
 * Interactive Randomizer / RNG multi-complication card supporting Coin Flip,
 * Random Number / Dice, and Custom List Picker across 1×1, 2×1, 1×2, and 2×2+ spans.
 *
 * Single tap triggers a lightweight ~340ms rolling/scramble animation with optional haptic
 * feedback before settling on the persisted rolled value.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RandomizerComplicationCard(
    tile: QsTileModel,
    configOverride: RandomizerComplicationConfig? = null,
    colSpan: Int,
    rowSpan: Int,
    cornerDp: Float,
    accentColor: Color,
    inactiveTrackColor: Color,
    isInteractive: Boolean,
    largeTileStyle: LargeTileCustomStyle? = null,
    tileWidth: Dp,
    tileHeight: Dp,
    shapeWidth: Dp,
    shapeHeight: Dp,
    onRoll: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current
    val isDark = LocalIsDarkTheme.current
    val snapshot by ComplicationDataHub.snapshot.collectAsState()
    val config = configOverride ?: snapshot.randomizerFor(tile.id)

    var rollAnimationNonce by remember(tile.id) { mutableIntStateOf(0) }
    var isScrambling by remember(tile.id) { mutableStateOf(false) }
    var scrambleDisplay by remember(tile.id) { mutableStateOf<String?>(null) }

    LaunchedEffect(rollAnimationNonce) {
        if (rollAnimationNonce <= 0) return@LaunchedEffect
        isScrambling = true
        val frames = 6
        val listCandidates = config.parsedCustomItems
        for (step in 0 until frames) {
            scrambleDisplay = when (config.mode) {
                RandomizerMode.COIN_FLIP -> if (step % 2 == 0) "Heads" else "Tails"
                RandomizerMode.RANDOM_NUMBER -> {
                    val lo = config.safeMin
                    val hi = config.safeMax
                    Random.nextInt(lo, hi + 1).toString()
                }
                RandomizerMode.CUSTOM_LIST -> {
                    if (listCandidates.isNotEmpty()) {
                        listCandidates[(step + Random.nextInt(listCandidates.size)) % listCandidates.size]
                    } else {
                        "..."
                    }
                }
            }
            delay(55L)
        }
        scrambleDisplay = null
        isScrambling = false
    }

    val pulseScale by animateFloatAsState(
        targetValue = if (isScrambling) 1.07f else 1f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 500f),
        label = "randomizerPulseScale"
    )
    val badgeSpin by animateFloatAsState(
        targetValue = if (isScrambling) 18f else 0f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 480f),
        label = "randomizerSpin"
    )

    val palette = rememberComplicationWidgetPalette(
        accentColor = accentColor,
        inactiveTrackColor = inactiveTrackColor,
        largeTileStyle = largeTileStyle,
        isDark = isDark,
        isActive = isScrambling || config.lastResult.isNotBlank()
    )
    val compElements = remember(largeTileStyle) {
        resolveComplicationElementsConfig(largeTileStyle, null)
    }
    val s = compElements.innerScale
    val outerCornerDp = cornerDp.coerceIn(12f, PanelPreferences.MAX_TILE_CORNER_DP).dp
    val cardShape = RoundedCornerShape(outerCornerDp)

    val displayedValue = scrambleDisplay ?: config.displayResult
    val modeIcon = remember(config.mode) { randomizerModeIcon(config.mode) }
    val subtitleHint = remember(config.mode, config.minValue, config.maxValue, config.customItemsRaw) {
        when (config.mode) {
            RandomizerMode.COIN_FLIP -> "Coin Flip"
            RandomizerMode.RANDOM_NUMBER -> "${config.safeMin}–${config.safeMax}"
            RandomizerMode.CUSTOM_LIST -> {
                val n = config.parsedCustomItems.size
                if (n > 0) "$n options" else "Custom list"
            }
        }
    }

    val triggerRoll: () -> Unit = {
        if (config.hapticsEnabled) {
            runCatching { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
        }
        if (onRoll != null) {
            onRoll()
        } else {
            ComplicationDataHub.rollRandomizer(context, tile.id)
        }
        rollAnimationNonce += 1
    }

    ComplicationWidgetGridCellWrapper(
        tile = tile,
        fallbackLabel = config.resolvedTitle,
        subtitleOverride = displayedValue,
        accentColor = accentColor,
        tileWidth = tileWidth,
        tileHeight = tileHeight,
        shapeWidth = shapeWidth,
        shapeHeight = shapeHeight,
        forceHideOutsideLabel = colSpan >= 2 && config.showTitle,
        modifier = modifier
    ) { cardW, cardH, _ ->
        val interactionSource = remember { MutableInteractionSource() }
        val clickMod = if (isInteractive) {
            Modifier.combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = triggerRoll,
                onLongClick = {
                    if (config.hapticsEnabled) {
                        runCatching { view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS) }
                    }
                    onLongClick?.invoke()
                }
            )
        } else Modifier

        BoxWithConstraints(
            modifier = Modifier
                .size(width = cardW, height = cardH)
                .semantics { contentDescription = "${config.resolvedTitle}: $displayedValue, tap to roll" }
                .panelTopRim(enabled = palette.topRimEnabled, shape = cardShape, baseColor = palette.rimBaseColor)
                .let { m ->
                    when {
                        palette.containerOutlineBrush != null ->
                            m.insideShapeBorder(palette.containerOutlineWidth, palette.containerOutlineBrush, cardShape)
                        palette.containerOutlineColor != null ->
                            m.insideShapeBorder(palette.containerOutlineWidth, palette.containerOutlineColor, cardShape)
                        else -> m
                    }
                }
                .clip(cardShape)
                .let { m ->
                    if (palette.containerBrush != null) m.background(palette.containerBrush)
                    else m.background(palette.containerBg)
                }
                .panelTopRimBackground(enabled = palette.topRimEnabled, baseColor = palette.rimBaseColor)
                .then(clickMod)
                .testTag("randomizer_card_${tile.id}"),
            contentAlignment = Alignment.Center
        ) {
            val boxMaxHeight = maxHeight
            val isCompact1x1 = colSpan <= 1 && rowSpan <= 1
            val isVertical = colSpan <= 1 && rowSpan >= 2
            val isLarge = colSpan >= 2 && rowSpan >= 2

            when {
                isCompact1x1 -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        if (compElements.showIcon) {
                            Icon(
                                imageVector = modeIcon,
                                contentDescription = null,
                                tint = palette.primaryFill,
                                modifier = Modifier
                                    .size((18f * s).coerceIn(14f, 22f).dp)
                                    .graphicsLayer { rotationZ = badgeSpin }
                            )
                        }
                        Text(
                            text = displayedValue,
                            color = palette.titleColor,
                            fontSize = (if (displayedValue.length <= 3) 18f else 12f * s).coerceIn(10.5f, 22f).sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .graphicsLayer {
                                    scaleX = pulseScale
                                    scaleY = pulseScale
                                }
                                .testTag("randomizer_value_${tile.id}")
                        )
                    }
                }

                isVertical -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        if (compElements.showIcon) {
                            Box(
                                modifier = Modifier
                                    .size((32f * s).coerceIn(26f, 38f).dp)
                                    .clip(CircleShape)
                                    .background(palette.iconContainerBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = modeIcon,
                                    contentDescription = null,
                                    tint = palette.primaryFill,
                                    modifier = Modifier
                                        .size(18.dp)
                                        .graphicsLayer { rotationZ = badgeSpin }
                                )
                            }
                        }
                        Text(
                            text = displayedValue,
                            color = palette.titleColor,
                            fontSize = (if (displayedValue.length <= 3) 24f else 13.5f * s).coerceIn(11f, 28f).sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .graphicsLayer {
                                    scaleX = pulseScale
                                    scaleY = pulseScale
                                }
                                .testTag("randomizer_value_${tile.id}")
                        )
                        if (config.showTitle && compElements.showTitle) {
                            Text(
                                text = config.resolvedTitle,
                                color = palette.subtitleColor,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                isLarge -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (compElements.showIcon) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(palette.iconContainerBg),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = modeIcon,
                                        contentDescription = null,
                                        tint = palette.primaryFill,
                                        modifier = Modifier
                                            .size(19.dp)
                                            .graphicsLayer { rotationZ = badgeSpin }
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                if (config.showTitle && compElements.showTitle) {
                                    Text(
                                        text = config.resolvedTitle,
                                        color = palette.titleColor,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = subtitleHint,
                                    color = palette.subtitleColor,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = displayedValue,
                                color = palette.primaryFill,
                                fontSize = (if (displayedValue.length <= 4) 36f else if (displayedValue.length <= 10) 22f else 17f).sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .graphicsLayer {
                                        scaleX = pulseScale
                                        scaleY = pulseScale
                                    }
                                    .testTag("randomizer_value_${tile.id}")
                            )
                        }

                        Text(
                            text = if (isScrambling) "Rolling…" else "Tap to roll",
                            color = palette.subtitleColor,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }

                else -> {
                    // Wide (2×1, 3×1, 4×1)
                    val badgeSize = (maxHeight * 0.56f * s).coerceIn(28.dp, 40.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (compElements.showIcon) {
                            Box(
                                modifier = Modifier
                                    .size(badgeSize)
                                    .clip(CircleShape)
                                    .background(palette.iconContainerBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = modeIcon,
                                    contentDescription = null,
                                    tint = palette.primaryFill,
                                    modifier = Modifier
                                        .size((badgeSize * 0.54f).coerceIn(15.dp, 22.dp))
                                        .graphicsLayer { rotationZ = badgeSpin }
                                )
                            }
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = displayedValue,
                                color = palette.titleColor,
                                fontSize = (if (displayedValue.length <= 6) 17f else 14f * s).coerceIn(12f, 20f).sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .graphicsLayer {
                                        scaleX = pulseScale
                                        scaleY = pulseScale
                                    }
                                    .testTag("randomizer_value_${tile.id}")
                            )
                            if (config.showTitle && compElements.showTitle && boxMaxHeight >= 46.dp) {
                                Text(
                                    text = "${config.resolvedTitle} • $subtitleHint",
                                    color = palette.subtitleColor,
                                    fontSize = (10.5f * s).coerceIn(9.5f, 13f).sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

internal fun randomizerModeIcon(mode: RandomizerMode): ImageVector = when (mode) {
    RandomizerMode.COIN_FLIP -> Icons.Default.MonetizationOn
    RandomizerMode.RANDOM_NUMBER -> Icons.Default.Casino
    RandomizerMode.CUSTOM_LIST -> Icons.Default.FormatListBulleted
}
