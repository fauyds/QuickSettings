package com.example.ui.overlay

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.PanelPreferences
import com.example.model.ComplicationTileModel
import com.example.model.LargeTileCustomStyle
import com.example.model.LargeTileStylePreset
import com.example.model.QsTileModel
import com.example.model.TileState
import com.example.ui.shape.panelTopRim
import com.example.ui.shape.panelTopRimBackground
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.tile.ComplicationTileView
import com.example.ui.tile.qsTilePressAnimation
import com.example.ui.tile.qsTileRippleEffect

fun resolveQqsRow2x1LiveOverrides(
    tileId: String,
    brightness: Int,
    minBrightness: Int,
    maxBrightness: Int,
    volumeFraction: Float
): Pair<Float?, String?> = when (tileId) {
    "comp_brightness" -> {
        val range = (maxBrightness - minBrightness).coerceAtLeast(1)
        val frac = ((brightness - minBrightness).toFloat() / range.toFloat()).coerceIn(0f, 1f)
        frac to "${(frac * 100f).toInt()}%"
    }
    "comp_volume" -> {
        val frac = volumeFraction.coerceIn(0f, 1f)
        frac to "${(frac * 100f).toInt()}%"
    }
    else -> null to null
}

/**
 * Renders any 2x1 complication tile inside the QS or QQS grid using the QQS 2x1 complication
 * row card style, supporting:
 * 1. Default icon progress arc
 * 2. Horizontal progress line
 * 3. Progress bar around the entire 2x1 tile perimeter
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun QqsRow2x1ComplicationGridCell(
    tile: QsTileModel,
    config: ResolvedQqsRow2x1ComplicationConfig,
    cornerDp: Float,
    accentColor: Color,
    inactiveTrackColor: Color,
    isInteractive: Boolean,
    largeTileStyle: LargeTileCustomStyle?,
    tileWidth: Dp,
    tileHeight: Dp,
    shapeWidth: Dp,
    shapeHeight: Dp,
    progressOverride: Float? = null,
    sublineOverride: String? = null,
    onClick: () -> Unit = {},
    onLongClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val haptic = LocalHapticFeedback.current
    val scheme = MaterialTheme.colorScheme
    val isActive = tile.state == TileState.ACTIVE
    val isUnavailable = tile.state == TileState.UNAVAILABLE

    val tileOutlineEnabled by PanelPreferences.tileOutlineEnabled.collectAsState()
    val tileOutlineThicknessDp by PanelPreferences.tileOutlineThicknessDp.collectAsState()
    val enableTileTopRim by PanelPreferences.enableTileTopRim.collectAsState()
    val showQsTileGradient by PanelPreferences.showQsTileGradient.collectAsState()
    val complicationArcThicknessDp by PanelPreferences.complicationArcThicknessDp.collectAsState()

    val inactiveOnTileColor = com.example.ui.theme.getInactiveTilesOnElementColor(isDark)
    val isInactiveTilesCustomized = PanelPreferences.getInactiveTilesUseCustom(isDark).collectAsState().value ||
        PanelPreferences.getInactiveTilesColorMode(isDark).collectAsState().value != com.example.data.ComplicationArcMonetMode.DEFAULT ||
        PanelPreferences.getInactiveTilesHue(isDark).collectAsState().value != 0f ||
        PanelPreferences.getInactiveTilesSat(isDark).collectAsState().value != 1f ||
        PanelPreferences.getInactiveTilesVal(isDark).collectAsState().value != 1f

    val preset = largeTileStyle?.preset ?: LargeTileStylePreset.DEFAULT
    val isEffectiveOutline = tileOutlineEnabled || preset == LargeTileStylePreset.OUTLINE
    val useAnyGradient = showQsTileGradient || preset == LargeTileStylePreset.GRADIENT
    val effectiveTopRim = (largeTileStyle?.topRimOverride ?: enableTileTopRim) && !isEffectiveOutline

    val resolvedAccent = largeTileStyle?.customAccentArgb?.let { Color(it) }
        ?: when (preset) {
            LargeTileStylePreset.SECONDARY -> scheme.secondary
            LargeTileStylePreset.TERTIARY -> scheme.tertiary
            LargeTileStylePreset.CONTRAST -> if (isDark) Color(0xFFF3F4F6) else Color(0xFF18181B)
            else -> accentColor
        }
    val onResolvedAccent = if (com.example.ui.theme.isLightTileAccentColor(resolvedAccent)) {
        Color(0xFF101318)
    } else {
        Color.White
    }

    val compSpec = remember(tile, progressOverride, sublineOverride, resolvedAccent, isActive) {
        val base = tile.complicationSpec ?: ComplicationTileModel(
            id = tile.id,
            title = tile.label,
            subline = sublineOverride ?: tile.subtitle,
            progress = (progressOverride ?: if (isActive) 1f else 0f).coerceIn(0f, 1f),
            icon = tile.iconVector,
            accentColor = resolvedAccent,
            isActive = isActive
        )
        base.copy(
            progress = (progressOverride ?: base.progress).coerceIn(0f, 1f),
            subline = sublineOverride?.takeIf { it.isNotBlank() } ?: base.subline
        )
    }

    val sublineText = compSpec.subline.ifBlank { tile.subtitle }

    ComplicationWidgetGridCellWrapper(
        tile = tile,
        fallbackLabel = tile.label.ifBlank { "Complication" },
        subtitleOverride = sublineText,
        accentColor = resolvedAccent,
        tileWidth = tileWidth,
        tileHeight = tileHeight,
        shapeWidth = shapeWidth,
        shapeHeight = shapeHeight,
        modifier = modifier
    ) { cardWidth, cardHeight, _ ->
        val animatedCornerDp by animateDpAsState(
            targetValue = cornerDp.coerceIn(0f, PanelPreferences.MAX_TILE_CORNER_DP).dp,
            animationSpec = tween(durationMillis = 220),
            label = "comp_2x1_qqs_row_corner_${tile.id}"
        )
        val cardShape = RoundedCornerShape(animatedCornerDp)

        val tertiaryThemeColor = scheme.tertiary
        val gradientBrush = remember(resolvedAccent, tertiaryThemeColor) {
            Brush.linearGradient(
                colors = listOf(resolvedAccent, tertiaryThemeColor),
                start = Offset.Zero,
                end = Offset.Infinite
            )
        }

        val useFilledActiveBg = isActive && !isEffectiveOutline
        val useGradientFill = !isEffectiveOutline && useAnyGradient && (isActive || preset == LargeTileStylePreset.GRADIENT)

        val targetBg = when {
            isEffectiveOutline -> Color.Transparent
            useGradientFill -> Color.Transparent
            preset == LargeTileStylePreset.TONAL -> resolvedAccent.copy(alpha = if (isDark) 0.24f else 0.16f)
            preset == LargeTileStylePreset.GLASS -> resolvedAccent.copy(alpha = 0.16f)
            preset == LargeTileStylePreset.CONTRAST -> if (isDark) Color(0xFF18181B) else Color(0xFFF4F4F5)
            isActive -> resolvedAccent
            isUnavailable -> inactiveTrackColor.copy(alpha = 0.5f)
            else -> inactiveTrackColor
        }
        val containerBg by animateColorAsState(
            targetValue = targetBg,
            animationSpec = tween(durationMillis = 220),
            label = "comp_2x1_qqs_row_bg_${tile.id}"
        )

        val outlineColor = when {
            preset == LargeTileStylePreset.OUTLINE -> resolvedAccent.copy(alpha = 0.88f)
            isActive -> resolvedAccent
            isUnavailable -> inactiveTrackColor.copy(alpha = 0.5f)
            else -> inactiveTrackColor
        }
        val outlineWidthDp = when {
            tileOutlineEnabled -> tileOutlineThicknessDp.coerceIn(0.5f, 6.0f).dp
            preset == LargeTileStylePreset.OUTLINE -> 1.5.dp
            preset == LargeTileStylePreset.GLASS || preset == LargeTileStylePreset.TONAL -> 1.dp
            else -> 0.dp
        }
        val subtleBorderColor = when {
            isEffectiveOutline -> outlineColor
            preset == LargeTileStylePreset.GLASS -> (if (isDark) Color.White else Color.Black).copy(alpha = 0.24f)
            preset == LargeTileStylePreset.TONAL -> resolvedAccent.copy(alpha = 0.28f)
            else -> null
        }

        val avgGradLuminance = (resolvedAccent.luminance() + tertiaryThemeColor.luminance()) * 0.5f
        val onGradientFg = if (avgGradLuminance > 0.33f) Color(0xFF101318) else Color.White

        val isFilledContrastCard = useFilledActiveBg &&
            preset != LargeTileStylePreset.TONAL &&
            preset != LargeTileStylePreset.GLASS &&
            preset != LargeTileStylePreset.CONTRAST

        val titleColor = when {
            useGradientFill -> onGradientFg
            isActive && isEffectiveOutline -> resolvedAccent
            preset == LargeTileStylePreset.CONTRAST && isDark -> Color(0xFFF4F4F5)
            preset == LargeTileStylePreset.CONTRAST -> Color(0xFF18181B)
            isFilledContrastCard -> onResolvedAccent
            isUnavailable -> (if (isInactiveTilesCustomized && !isEffectiveOutline) inactiveOnTileColor else (if (isDark) Color.White else Color(0xFF1E293B))).copy(alpha = 0.45f)
            isInactiveTilesCustomized && !isEffectiveOutline && preset == LargeTileStylePreset.DEFAULT -> inactiveOnTileColor
            else -> if (isDark) Color.White.copy(alpha = 0.92f) else Color(0xFF1E293B)
        }
        val sublineColor = titleColor.copy(alpha = if (isActive || useGradientFill) 0.85f else 0.72f)

        val ringModel = remember(compSpec, isFilledContrastCard, useGradientFill, onGradientFg, isActive, resolvedAccent, onResolvedAccent, isDark) {
            compSpec.copy(
                isActive = isActive,
                accentColor = when {
                    useGradientFill -> onGradientFg
                    isFilledContrastCard -> onResolvedAccent
                    isActive -> resolvedAccent
                    else -> if (isDark) Color(0xFFCCCCCC) else Color(0xFF555555)
                }
            )
        }

        val animatedLineProgress by animateFloatAsState(
            targetValue = compSpec.progress.coerceIn(0f, 1f),
            animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
            label = "comp_2x1_qqs_row_progress_${tile.id}"
        )

        val elementsConfig = remember(largeTileStyle) {
            resolveComplicationElementsConfig(largeTileStyle, null)
        }
        val effectiveThicknessMul = elementsConfig.indicatorThickness.strokeMultiplier
        val innerScale = elementsConfig.innerScale

        val rawProgressDisplayMode = remember(config.useHorizontalLine, config.usePerimeterProgress) {
            PanelPreferences.resolveQqs2x1ProgressDisplayMode(
                useHorizontalLine = config.useHorizontalLine,
                usePerimeterProgress = config.usePerimeterProgress
            )
        }
        val showEffectiveIconArc = elementsConfig.showIndicator && rawProgressDisplayMode.showIconArc
        val showEffectiveHorizontalLine = elementsConfig.showIndicator && rawProgressDisplayMode.showHorizontalLine
        val showEffectivePerimeterBar = elementsConfig.showIndicator && rawProgressDisplayMode.showPerimeterBar

        val perimeterPath = remember { Path() }
        val perimeterProgressPath = remember { Path() }
        val perimeterPathMeasure = remember { PathMeasure() }

        val activeArcOverride = com.example.ui.theme.resolveActiveComplicationArcOverride(isDark)
        val inactiveArcOverride = com.example.ui.theme.resolveInactiveComplicationArcOverride(isDark)
        val trackOverride = com.example.ui.theme.resolveComplicationArcTrackOverride(isDark)

        val perimeterTrackColor = trackOverride ?: when {
            useGradientFill -> onGradientFg.copy(alpha = 0.28f)
            isFilledContrastCard -> onResolvedAccent.copy(alpha = 0.25f)
            isActive -> resolvedAccent.copy(alpha = 0.22f)
            isDark -> Color.White.copy(alpha = 0.14f)
            else -> Color.Black.copy(alpha = 0.12f)
        }
        val defaultProgressFillColor = when {
            useGradientFill -> onGradientFg
            isFilledContrastCard -> onResolvedAccent
            isActive -> resolvedAccent
            else -> compSpec.accentColor ?: resolvedAccent
        }
        val progressFillColor = if (isActive) {
            activeArcOverride ?: defaultProgressFillColor
        } else {
            inactiveArcOverride ?: defaultProgressFillColor
        }

        val rimBaseColor = when {
            isEffectiveOutline -> Color.Transparent
            useGradientFill -> resolvedAccent
            else -> containerBg
        }

        val tileInteractionSource = remember { MutableInteractionSource() }
        val cardHeightVal = cardHeight.value
        val modeStateDesc = when {
            showEffectivePerimeterBar && showEffectiveHorizontalLine -> "qqs_row_perimeter_horizontal_line"
            showEffectivePerimeterBar -> "qqs_row_perimeter"
            showEffectiveHorizontalLine -> "qqs_row_horizontal_line"
            elementsConfig.showIndicator -> "qqs_row_ring"
            else -> "qqs_row_minimal"
        }

        Row(
            modifier = Modifier
                .width(cardWidth)
                .height(cardHeight)
                .semantics {
                    contentDescription = "${tile.label} $sublineText".trim()
                    stateDescription = modeStateDesc
                }
                .then(
                    if (isInteractive) {
                        Modifier.qsTilePressAnimation(
                            interactionSource = tileInteractionSource,
                            enabled = !isUnavailable
                        )
                    } else Modifier
                )
                .panelTopRim(enabled = effectiveTopRim, shape = cardShape, baseColor = rimBaseColor)
                .clip(cardShape)
                .then(
                    if (isInteractive) {
                        Modifier.qsTileRippleEffect(
                            interactionSource = tileInteractionSource,
                            enabled = !isUnavailable,
                            rippleShape = cardShape,
                            rippleColor = titleColor
                        )
                    } else Modifier
                )
                .then(
                    if (outlineWidthDp > 0.dp && subtleBorderColor != null) {
                        if (isEffectiveOutline && useAnyGradient && (isActive || preset == LargeTileStylePreset.GRADIENT || preset == LargeTileStylePreset.OUTLINE)) {
                            Modifier.border(outlineWidthDp, gradientBrush, cardShape)
                        } else {
                            Modifier.border(outlineWidthDp, subtleBorderColor, cardShape)
                        }
                    } else {
                        Modifier
                    }
                )
                .then(
                    if (useGradientFill) {
                        Modifier.background(gradientBrush)
                    } else {
                        Modifier.background(containerBg)
                    }
                )
                .panelTopRimBackground(enabled = effectiveTopRim, baseColor = rimBaseColor)
                .then(
                    if (showEffectivePerimeterBar) {
                        Modifier.drawWithContent {
                            drawContent()
                            val strokePx = (complicationArcThicknessDp * effectiveThicknessMul).coerceIn(1.8f, 6.8f).dp.toPx()
                            val gapPx = if (isEffectiveOutline) {
                                outlineWidthDp.toPx() + 1.5.dp.toPx()
                            } else {
                                1.5.dp.toPx()
                            }
                            val inset = strokePx / 2f + gapPx
                            val left = inset
                            val top = inset
                            val right = size.width - inset
                            val bottom = size.height - inset
                            if (right > left && bottom > top) {
                                val w = right - left
                                val h = bottom - top
                                val r = (animatedCornerDp.toPx() - inset).coerceIn(0f, minOf(w, h) / 2f)
                                val cx = (left + right) / 2f
                                perimeterPath.reset()
                                perimeterPath.moveTo(cx, top)
                                if (r > 0.5f) {
                                    perimeterPath.lineTo(right - r, top)
                                    perimeterPath.arcTo(
                                        rect = Rect(right - 2f * r, top, right, top + 2f * r),
                                        startAngleDegrees = -90f,
                                        sweepAngleDegrees = 90f,
                                        forceMoveTo = false
                                    )
                                    perimeterPath.lineTo(right, bottom - r)
                                    perimeterPath.arcTo(
                                        rect = Rect(right - 2f * r, bottom - 2f * r, right, bottom),
                                        startAngleDegrees = 0f,
                                        sweepAngleDegrees = 90f,
                                        forceMoveTo = false
                                    )
                                    perimeterPath.lineTo(left + r, bottom)
                                    perimeterPath.arcTo(
                                        rect = Rect(left, bottom - 2f * r, left + 2f * r, bottom),
                                        startAngleDegrees = 90f,
                                        sweepAngleDegrees = 90f,
                                        forceMoveTo = false
                                    )
                                    perimeterPath.lineTo(left, top + r)
                                    perimeterPath.arcTo(
                                        rect = Rect(left, top, left + 2f * r, top + 2f * r),
                                        startAngleDegrees = 180f,
                                        sweepAngleDegrees = 90f,
                                        forceMoveTo = false
                                    )
                                    perimeterPath.lineTo(cx, top)
                                } else {
                                    perimeterPath.lineTo(right, top)
                                    perimeterPath.lineTo(right, bottom)
                                    perimeterPath.lineTo(left, bottom)
                                    perimeterPath.lineTo(left, top)
                                    perimeterPath.lineTo(cx, top)
                                }
                                perimeterPath.close()

                                val strokeStyle = Stroke(
                                    width = strokePx,
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round
                                )
                                drawPath(
                                    path = perimeterPath,
                                    color = perimeterTrackColor,
                                    style = strokeStyle
                                )
                                if (animatedLineProgress > 0.005f) {
                                    perimeterPathMeasure.setPath(perimeterPath, false)
                                    val totalLen = perimeterPathMeasure.length
                                    if (totalLen > 0f) {
                                        if (animatedLineProgress >= 0.995f) {
                                            drawPath(
                                                path = perimeterPath,
                                                color = progressFillColor,
                                                style = strokeStyle
                                            )
                                        } else {
                                            perimeterProgressPath.reset()
                                            perimeterPathMeasure.getSegment(
                                                0f,
                                                totalLen * animatedLineProgress,
                                                perimeterProgressPath,
                                                true
                                            )
                                            drawPath(
                                                path = perimeterProgressPath,
                                                color = progressFillColor,
                                                style = strokeStyle
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        Modifier
                    }
                )
                .then(
                    if (isInteractive) {
                        Modifier.combinedClickable(
                            interactionSource = tileInteractionSource,
                            indication = null,
                            enabled = !isUnavailable,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onClick()
                            },
                            onLongClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onLongClick()
                            }
                        )
                    } else Modifier
                )
                .padding(
                    horizontal = if (!showEffectiveIconArc) 12.dp else 10.dp,
                    vertical = if (cardHeightVal < 48f) 4.dp else 6.dp
                )
                .testTag("complication_2x1_qqs_row_${tile.id}"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val scaledRingSize = if (!showEffectiveIconArc) {
                (cardHeightVal * 0.43f * innerScale).coerceIn(16f, 34f).dp
            } else {
                ((cardHeightVal - 18f) * innerScale).coerceIn(24f, 52f).dp
            }
            val scaledIconSize = if (!showEffectiveIconArc) {
                (cardHeightVal * 0.36f * innerScale).coerceIn(14f, 28f).dp
            } else {
                (cardHeightVal * 0.32f * innerScale).coerceIn(12f, 26f).dp
            }
            val showAnyTextColumn = elementsConfig.showTitle ||
                (elementsConfig.showValue && sublineText.isNotBlank()) ||
                showEffectiveHorizontalLine

            val iconSlot: @Composable () -> Unit = {
                if (elementsConfig.showIcon) {
                    Box(modifier = Modifier.testTag("complication_2x1_qqs_row_icon_${tile.id}")) {
                        ComplicationTileView(
                            model = ringModel,
                            showGridCardContainer = false,
                            isInteractive = false,
                            showTitle = false,
                            showBelowSubline = false,
                            showRingBackground = false,
                            showProgressArc = showEffectiveIconArc,
                            showInsideSubline = false,
                            customRingSize = scaledRingSize,
                            customIconSize = scaledIconSize,
                            inactiveIconTintOverride = if (!isActive && !isEffectiveOutline && isInactiveTilesCustomized && preset == LargeTileStylePreset.DEFAULT) inactiveOnTileColor else null
                        )
                    }
                }
            }

            val textAndBarSlot: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {
                if (showEffectiveHorizontalLine) {
                    val lineTrackColor = trackOverride ?: when {
                        useGradientFill -> onGradientFg.copy(alpha = 0.28f)
                        isFilledContrastCard -> onResolvedAccent.copy(alpha = 0.28f)
                        isDark -> Color.White.copy(alpha = 0.16f)
                        else -> Color.Black.copy(alpha = 0.12f)
                    }
                    val lineHeightDp = (complicationArcThicknessDp * effectiveThicknessMul).coerceIn(2.0f, 6.8f).dp

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        if (elementsConfig.showTitle || (elementsConfig.showValue && sublineText.isNotBlank())) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (elementsConfig.showTitle) {
                                    Text(
                                        text = tile.label,
                                        fontSize = (12f * innerScale).coerceIn(9.5f, 15f).sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = titleColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("complication_2x1_qqs_row_title_${tile.id}"),
                                        style = TextStyle(
                                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                                        )
                                    )
                                }
                                if (elementsConfig.showValue && sublineText.isNotBlank()) {
                                    if (elementsConfig.showTitle) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                    }
                                    Text(
                                        text = sublineText,
                                        fontSize = (11f * innerScale).coerceIn(9f, 14f).sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = sublineColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Clip,
                                        modifier = Modifier.testTag("complication_2x1_qqs_row_value_${tile.id}"),
                                        style = TextStyle(
                                            fontFeatureSettings = "tnum",
                                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                                        )
                                    )
                                }
                            }
                        }

                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(lineHeightDp)
                                .testTag("complication_2x1_qqs_row_horizontal_line_${tile.id}")
                        ) {
                            val strokePx = size.height
                            val capInset = strokePx / 2f
                            val y = size.height / 2f
                            val endX = (size.width - capInset).coerceAtLeast(capInset)
                            drawLine(
                                color = lineTrackColor,
                                start = Offset(capInset, y),
                                end = Offset(endX, y),
                                strokeWidth = strokePx,
                                cap = StrokeCap.Round
                            )
                            if (animatedLineProgress > 0.005f) {
                                val fillEndX = (capInset + (endX - capInset) * animatedLineProgress)
                                    .coerceIn(capInset, endX)
                                drawLine(
                                    color = progressFillColor,
                                    start = Offset(capInset, y),
                                    end = Offset(fillEndX, y),
                                    strokeWidth = strokePx,
                                    cap = StrokeCap.Round
                                )
                            }
                        }
                    }
                } else if (showAnyTextColumn) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        if (elementsConfig.showTitle) {
                            Text(
                                text = tile.label,
                                fontSize = (12.5f * innerScale).coerceIn(10f, 16f).sp,
                                fontWeight = FontWeight.SemiBold,
                                color = titleColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("complication_2x1_qqs_row_title_${tile.id}"),
                                style = TextStyle(
                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                )
                            )
                        }
                        if (elementsConfig.showValue && sublineText.isNotBlank()) {
                            Text(
                                text = sublineText,
                                fontSize = (11f * innerScale).coerceIn(9f, 14f).sp,
                                fontWeight = FontWeight.Medium,
                                color = sublineColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("complication_2x1_qqs_row_value_${tile.id}"),
                                style = TextStyle(
                                    fontFeatureSettings = "tnum",
                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                )
                            )
                        }
                    }
                }
            }

            if (elementsConfig.flipArrangement) {
                textAndBarSlot()
                iconSlot()
            } else {
                iconSlot()
                textAndBarSlot()
            }
        }
    }
}
