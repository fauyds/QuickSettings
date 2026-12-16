package com.example.ui.overlay

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.TileIconBgStyle
import com.example.model.TileInsideIconPosition
import com.example.model.TileInsideLabelPosition
import com.example.model.TileInsideStyle
import com.example.ui.shape.QsShapeItem
import com.example.ui.shape.QsShapeManager
import com.example.ui.shape.insideShapeBorder
import com.example.ui.theme.ExpressiveTheme
import kotlin.math.roundToInt

internal fun tileInsideIconAlignment(position: TileInsideIconPosition): Alignment = when (position) {
    TileInsideIconPosition.TOP_START -> Alignment.TopStart
    TileInsideIconPosition.TOP_CENTER -> Alignment.TopCenter
    TileInsideIconPosition.TOP_END -> Alignment.TopEnd
    TileInsideIconPosition.CENTER_START -> Alignment.CenterStart
    TileInsideIconPosition.CENTER -> Alignment.Center
    TileInsideIconPosition.CENTER_END -> Alignment.CenterEnd
    TileInsideIconPosition.BOTTOM_START -> Alignment.BottomStart
    TileInsideIconPosition.BOTTOM_CENTER -> Alignment.BottomCenter
    TileInsideIconPosition.BOTTOM_END -> Alignment.BottomEnd
}

internal fun tileInsideLabelAlignment(position: TileInsideLabelPosition): Alignment = when (position) {
    TileInsideLabelPosition.TOP_START -> Alignment.TopStart
    TileInsideLabelPosition.TOP_CENTER -> Alignment.TopCenter
    TileInsideLabelPosition.TOP_END -> Alignment.TopEnd
    TileInsideLabelPosition.CENTER_START -> Alignment.CenterStart
    TileInsideLabelPosition.CENTER -> Alignment.Center
    TileInsideLabelPosition.CENTER_END -> Alignment.CenterEnd
    TileInsideLabelPosition.BOTTOM_START -> Alignment.BottomStart
    TileInsideLabelPosition.BOTTOM_CENTER -> Alignment.BottomCenter
    TileInsideLabelPosition.BOTTOM_END -> Alignment.BottomEnd
}

internal fun resolveTileIconBgForegroundTint(
    iconBgEnabled: Boolean,
    iconBgStyle: TileIconBgStyle,
    baseFgColor: Color,
    gradientStart: Color,
    gradientEnd: Color,
    isDark: Boolean = false,
    isActive: Boolean = true
): Color {
    if (!iconBgEnabled) return baseFgColor
    if (!isActive) return baseFgColor
    return when (iconBgStyle) {
        TileIconBgStyle.FILLED -> com.example.ui.theme.resolveOnTileAccentColor(baseFgColor)
        TileIconBgStyle.GRADIENT -> {
            val avgLum = (gradientStart.luminance() + gradientEnd.luminance()) * 0.5f
            if (avgLum > 0.33f) Color(0xFF111827) else Color.White
        }
        else -> baseFgColor
    }
}

internal fun resolveTileIconBackdropSolidColor(
    style: TileIconBgStyle,
    fgColor: Color,
    isDark: Boolean,
    isActive: Boolean
): Color? {
    val useDarkDisabledBackdrop = isDark && !isActive
    val useLightDisabledBackdrop = !isDark && !isActive
    return when (style) {
        TileIconBgStyle.SOFT_TINTED -> when {
            useDarkDisabledBackdrop -> Color.Black.copy(alpha = 0.30f)
            useLightDisabledBackdrop -> Color.Black.copy(alpha = 0.08f)
            else -> fgColor.copy(alpha = 0.18f)
        }
        TileIconBgStyle.FILLED -> when {
            useDarkDisabledBackdrop -> Color.Black.copy(alpha = 0.36f)
            useLightDisabledBackdrop -> Color.Black.copy(alpha = 0.11f)
            else -> fgColor.copy(alpha = 0.94f)
        }
        TileIconBgStyle.OUTLINED -> when {
            useDarkDisabledBackdrop -> Color.Black.copy(alpha = 0.22f)
            useLightDisabledBackdrop -> Color.Black.copy(alpha = 0.07f)
            else -> null
        }
        TileIconBgStyle.TONAL_RING -> when {
            useDarkDisabledBackdrop -> Color.Black.copy(alpha = 0.30f)
            useLightDisabledBackdrop -> Color.Black.copy(alpha = 0.09f)
            else -> fgColor.copy(alpha = 0.14f)
        }
        else -> null
    }
}

internal fun resolveTileIconBackdropGradientStops(
    style: TileIconBgStyle,
    fgColor: Color,
    gradientStart: Color,
    gradientEnd: Color,
    isDark: Boolean,
    isActive: Boolean
): List<Color>? {
    val useDarkDisabledBackdrop = isDark && !isActive
    val useLightDisabledBackdrop = !isDark && !isActive
    return when (style) {
        TileIconBgStyle.GLASS -> when {
            useDarkDisabledBackdrop -> listOf(
                Color.Black.copy(alpha = 0.32f),
                Color.Black.copy(alpha = 0.16f)
            )
            useLightDisabledBackdrop -> listOf(
                Color.Black.copy(alpha = 0.10f),
                Color.Black.copy(alpha = 0.05f)
            )
            else -> {
                val isLightFg = com.example.ui.theme.isLightTileAccentColor(fgColor)
                val topCol = if (isLightFg) Color.White.copy(alpha = 0.28f) else Color.Black.copy(alpha = 0.12f)
                val botCol = if (isLightFg) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.04f)
                listOf(topCol, botCol)
            }
        }
        TileIconBgStyle.GRADIENT -> when {
            useDarkDisabledBackdrop -> listOf(
                Color.Black.copy(alpha = 0.42f),
                Color.Black.copy(alpha = 0.22f)
            )
            useLightDisabledBackdrop -> listOf(
                Color.Black.copy(alpha = 0.12f),
                Color.Black.copy(alpha = 0.06f)
            )
            else -> listOf(gradientStart, gradientEnd)
        }
        else -> null
    }
}

internal fun Modifier.tileIconBackdropModifier(
    enabled: Boolean,
    size: Dp,
    shape: Shape,
    style: TileIconBgStyle,
    fgColor: Color,
    gradientStart: Color,
    gradientEnd: Color,
    isDark: Boolean = false,
    isActive: Boolean = true
): Modifier {
    if (!enabled) return this
    val sized = this.size(size)
    val useDarkDisabledBackdrop = isDark && !isActive
    val useLightDisabledBackdrop = !isDark && !isActive
    val solidBg = resolveTileIconBackdropSolidColor(
        style = style,
        fgColor = fgColor,
        isDark = isDark,
        isActive = isActive
    )
    val gradientStops = resolveTileIconBackdropGradientStops(
        style = style,
        fgColor = fgColor,
        gradientStart = gradientStart,
        gradientEnd = gradientEnd,
        isDark = isDark,
        isActive = isActive
    )
    return when (style) {
        TileIconBgStyle.SOFT_TINTED -> sized
            .clip(shape)
            .background(solidBg ?: fgColor.copy(alpha = 0.18f))
        TileIconBgStyle.FILLED -> sized
            .clip(shape)
            .background(solidBg ?: fgColor.copy(alpha = 0.94f))
        TileIconBgStyle.OUTLINED -> when {
            useDarkDisabledBackdrop -> sized
                .insideShapeBorder(1.2.dp, fgColor.copy(alpha = 0.32f), shape)
                .clip(shape)
                .background(solidBg ?: Color.Black.copy(alpha = 0.22f))
            useLightDisabledBackdrop -> sized
                .insideShapeBorder(1.2.dp, fgColor.copy(alpha = 0.24f), shape)
                .clip(shape)
                .background(solidBg ?: Color.Black.copy(alpha = 0.07f))
            else -> sized
                .insideShapeBorder(1.5.dp, fgColor.copy(alpha = 0.72f), shape)
                .clip(shape)
        }
        TileIconBgStyle.TONAL_RING -> sized
            .insideShapeBorder(
                1.2.dp,
                when {
                    useDarkDisabledBackdrop -> fgColor.copy(alpha = 0.26f)
                    useLightDisabledBackdrop -> fgColor.copy(alpha = 0.22f)
                    else -> fgColor.copy(alpha = 0.45f)
                },
                shape
            )
            .clip(shape)
            .background(solidBg ?: fgColor.copy(alpha = 0.14f))
        TileIconBgStyle.GLASS -> {
            val borderCol = when {
                useDarkDisabledBackdrop -> Color.White.copy(alpha = 0.14f)
                useLightDisabledBackdrop -> Color.Black.copy(alpha = 0.12f)
                com.example.ui.theme.isLightTileAccentColor(fgColor) -> Color.White.copy(alpha = 0.42f)
                else -> Color.Black.copy(alpha = 0.22f)
            }
            sized
                .insideShapeBorder(1.dp, borderCol, shape)
                .clip(shape)
                .background(Brush.verticalGradient(gradientStops.orEmpty()))
        }
        TileIconBgStyle.GRADIENT -> sized
            .clip(shape)
            .background(Brush.linearGradient(gradientStops.orEmpty()))
    }
}

private fun iconGridCoords(pos: TileInsideIconPosition): Pair<Int, Int> = when (pos) {
    TileInsideIconPosition.TOP_START -> 0 to 0
    TileInsideIconPosition.TOP_CENTER -> 0 to 1
    TileInsideIconPosition.TOP_END -> 0 to 2
    TileInsideIconPosition.CENTER_START -> 1 to 0
    TileInsideIconPosition.CENTER -> 1 to 1
    TileInsideIconPosition.CENTER_END -> 1 to 2
    TileInsideIconPosition.BOTTOM_START -> 2 to 0
    TileInsideIconPosition.BOTTOM_CENTER -> 2 to 1
    TileInsideIconPosition.BOTTOM_END -> 2 to 2
}

private fun labelGridCoords(pos: TileInsideLabelPosition): Pair<Int, Int> = when (pos) {
    TileInsideLabelPosition.TOP_START -> 0 to 0
    TileInsideLabelPosition.TOP_CENTER -> 0 to 1
    TileInsideLabelPosition.TOP_END -> 0 to 2
    TileInsideLabelPosition.CENTER_START -> 1 to 0
    TileInsideLabelPosition.CENTER -> 1 to 1
    TileInsideLabelPosition.CENTER_END -> 1 to 2
    TileInsideLabelPosition.BOTTOM_START -> 2 to 0
    TileInsideLabelPosition.BOTTOM_CENTER -> 2 to 1
    TileInsideLabelPosition.BOTTOM_END -> 2 to 2
}

/**
 * Shared inside-tile layout engine for icons and optional inside labels.
 *
 * Relational placement rules:
 * - Same-row horizontal anchors involving Left/Right Center place the label alongside the icon.
 * - Same-row Top anchors place the label under the icon (or alongside when in different corners).
 * - Same-row Bottom anchors place the label above the icon (or alongside when in different corners).
 */
@Composable
internal fun TileInsideIconAndLabelLayout(
    showInsideLabel: Boolean,
    iconPosition: TileInsideIconPosition,
    labelPosition: TileInsideLabelPosition,
    iconPadding: Dp,
    labelPadding: Dp,
    labelText: String,
    labelFontSize: TextUnit,
    labelFontWeight: FontWeight,
    labelColor: Color,
    showInsideSubtitle: Boolean = false,
    subtitleText: String = "",
    subtitleFontSize: TextUnit = 8.5.sp,
    subtitleColor: Color = labelColor.copy(alpha = 0.78f),
    iconSlot: @Composable () -> Unit
) {
    val iconAlign = tileInsideIconAlignment(iconPosition)
    val labelAlign = tileInsideLabelAlignment(labelPosition)
    val arrangedGap = (labelPadding * 0.40f).coerceIn(0.dp, 12.dp)
    val hasInsideTitle = showInsideLabel && labelText.isNotBlank()
    val hasInsideSub = showInsideSubtitle && subtitleText.isNotBlank()
    val hasAnyInsideText = hasInsideTitle || hasInsideSub

    @Composable
    fun InsideLabelText(
        textAlign: TextAlign,
        modifier: Modifier = Modifier
    ) {
        when {
            hasInsideTitle && hasInsideSub -> {
                val colAlign = when (textAlign) {
                    TextAlign.Start -> Alignment.Start
                    TextAlign.End -> Alignment.End
                    else -> Alignment.CenterHorizontally
                }
                Column(
                    modifier = modifier,
                    horizontalAlignment = colAlign,
                    verticalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    Text(
                        text = labelText,
                        fontSize = labelFontSize,
                        fontWeight = labelFontWeight,
                        color = labelColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = textAlign,
                        style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                    )
                    Text(
                        text = subtitleText,
                        fontSize = subtitleFontSize,
                        fontWeight = FontWeight.Medium,
                        color = subtitleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = textAlign,
                        style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                    )
                }
            }
            hasInsideTitle -> {
                Text(
                    text = labelText,
                    fontSize = labelFontSize,
                    fontWeight = labelFontWeight,
                    color = labelColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = textAlign,
                    style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false)),
                    modifier = modifier
                )
            }
            else -> {
                Text(
                    text = subtitleText,
                    fontSize = subtitleFontSize,
                    fontWeight = FontWeight.Medium,
                    color = subtitleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = textAlign,
                    style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false)),
                    modifier = modifier
                )
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (!hasAnyInsideText) {
            BoxWithConstraints(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = iconAlign
            ) {
                val minDim = minOf(maxWidth.value, maxHeight.value).coerceAtLeast(16f)
                val padVal = iconPadding.value.coerceIn(0f, 24f)
                val availSide = (minDim - padVal * 2f).coerceAtLeast(8f)
                val availAtDefault = (minDim - TileInsideStyle.DEFAULT_OFFSET_PADDING_DP * 2f).coerceAtLeast(12f)
                val iconPadScale = if (iconPosition == TileInsideIconPosition.CENTER) {
                    (availSide / availAtDefault).coerceIn(0.35f, 1.18f)
                } else {
                    (availSide / 24f).coerceIn(0.45f, 1.0f)
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(iconPadding),
                    contentAlignment = iconAlign
                ) {
                    Box(
                        modifier = Modifier.graphicsLayer {
                            scaleX = iconPadScale
                            scaleY = iconPadScale
                        },
                        contentAlignment = Alignment.Center
                    ) {
                        iconSlot()
                    }
                }
            }
            return@Box
        }

        val (iconRow, iconCol) = iconGridCoords(iconPosition)
        val (labelRow, labelCol) = labelGridCoords(labelPosition)
        val sameRow = iconRow == labelRow
        val sameAnchor = sameRow && iconCol == labelCol

        if (sameRow && iconRow == 1) {
            // Middle row: Left Center / Center / Right Center -> place label alongside icon cleanly
            when {
                sameAnchor && iconCol == 0 -> {
                    Row(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(iconPadding),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(arrangedGap)
                    ) {
                        iconSlot()
                        InsideLabelText(
                            textAlign = TextAlign.Start,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }
                }
                sameAnchor && iconCol == 2 -> {
                    Row(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(iconPadding),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(arrangedGap)
                    ) {
                        InsideLabelText(
                            textAlign = TextAlign.End,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        iconSlot()
                    }
                }
                sameAnchor && iconCol == 1 -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(iconPadding),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(arrangedGap)
                    ) {
                        iconSlot()
                        InsideLabelText(textAlign = TextAlign.Center)
                    }
                }
                iconCol == 0 -> {
                    // Icon Left Center, Label Center or Right Center -> alongside on left-to-right row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.Center)
                            .padding(iconPadding),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(arrangedGap)
                    ) {
                        iconSlot()
                        InsideLabelText(
                            textAlign = if (labelCol == 2) TextAlign.End else TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                iconCol == 2 -> {
                    // Icon Right Center, Label Left Center or Center -> alongside on row with icon on right
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.Center)
                            .padding(iconPadding),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(arrangedGap)
                    ) {
                        InsideLabelText(
                            textAlign = if (labelCol == 0) TextAlign.Start else TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                        iconSlot()
                    }
                }
                labelCol == 0 -> {
                    // Icon Center, Label Left Center -> label left alongside icon
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.Center)
                            .padding(iconPadding),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(arrangedGap)
                    ) {
                        InsideLabelText(
                            textAlign = TextAlign.Start,
                            modifier = Modifier.weight(1f)
                        )
                        iconSlot()
                    }
                }
                else -> {
                    // Icon Center, Label Right Center -> icon then label right alongside
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.Center)
                            .padding(iconPadding),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(arrangedGap)
                    ) {
                        iconSlot()
                        InsideLabelText(
                            textAlign = TextAlign.End,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        } else if (sameAnchor && iconRow == 0) {
            // Top row same anchor -> label UNDER icon
            val colHoriz = when (iconCol) {
                0 -> Alignment.Start
                2 -> Alignment.End
                else -> Alignment.CenterHorizontally
            }
            val textAlign = when (iconCol) {
                0 -> TextAlign.Start
                2 -> TextAlign.End
                else -> TextAlign.Center
            }
            Column(
                modifier = Modifier
                    .align(iconAlign)
                    .padding(iconPadding),
                horizontalAlignment = colHoriz,
                verticalArrangement = Arrangement.spacedBy(arrangedGap)
            ) {
                iconSlot()
                InsideLabelText(textAlign = textAlign)
            }
        } else if (sameAnchor && iconRow == 2) {
            // Bottom row same anchor -> label ABOVE icon
            val colHoriz = when (iconCol) {
                0 -> Alignment.Start
                2 -> Alignment.End
                else -> Alignment.CenterHorizontally
            }
            val textAlign = when (iconCol) {
                0 -> TextAlign.Start
                2 -> TextAlign.End
                else -> TextAlign.Center
            }
            Column(
                modifier = Modifier
                    .align(iconAlign)
                    .padding(iconPadding),
                horizontalAlignment = colHoriz,
                verticalArrangement = Arrangement.spacedBy(arrangedGap)
            ) {
                InsideLabelText(textAlign = textAlign)
                iconSlot()
            }
        } else if (sameRow) {
            // Different horizontal columns in Top or Bottom row -> prevent horizontal collision cleanly
            val rowAlign = if (iconRow == 0) Alignment.TopCenter else Alignment.BottomCenter
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(rowAlign)
                    .padding(iconPadding),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(arrangedGap)
            ) {
                if (iconCol < labelCol) {
                    iconSlot()
                    InsideLabelText(
                        textAlign = if (labelCol == 2) TextAlign.End else TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    InsideLabelText(
                        textAlign = if (labelCol == 0) TextAlign.Start else TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                    iconSlot()
                }
            }
        } else {
            // Independent vertical rows (e.g., Icon Top Center + Label Bottom Center, or Icon Left Center + Label Bottom Center)
            Box(
                modifier = Modifier
                    .align(iconAlign)
                    .padding(iconPadding)
            ) {
                iconSlot()
            }
            val textAlign = when (labelCol) {
                0 -> TextAlign.Start
                2 -> TextAlign.End
                else -> TextAlign.Center
            }
            InsideLabelText(
                textAlign = textAlign,
                modifier = Modifier
                    .align(labelAlign)
                    .padding(labelPadding)
            )
        }
    }
}

/**
 * Material 3 Expressive 3×3 visual position selector grid using crisp tile-anchor icons
 * instead of text labels.
 *
 * - Selected cell smoothly morphs into a full pill (`24.dp` radius) in `selectorSelected`.
 * - Unselected cells sit on `nestedElementSurface` with `16.dp` outer grid corners and `4.dp` inner corners.
 * - Each cell carries accessibility semantics (`contentDescription`, `selected`, `Role.RadioButton`).
 */
@Composable
private fun <T> ExpressivePositionIconGrid(
    positions: List<T>,
    selectedPosition: T,
    coordsOf: (T) -> Pair<Int, Int>,
    labelOf: (T) -> String,
    testTagOf: (T) -> String,
    isLabelGlyph: Boolean,
    onSelect: (T) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val rows = positions.chunked(3)
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        rows.forEachIndexed { rowIndex, rowPositions ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                rowPositions.forEachIndexed { colIndex, pos ->
                    val isSelected = selectedPosition == pos
                    val (anchorRow, anchorCol) = coordsOf(pos)
                    val label = labelOf(pos)

                    val isTop = rowIndex == 0
                    val isBottom = rowIndex == rows.lastIndex
                    val isStart = colIndex == 0
                    val isEnd = colIndex == rowPositions.lastIndex

                    val topStartDp by animateDpAsState(
                        targetValue = when {
                            isSelected -> 24.dp
                            isTop && isStart -> 16.dp
                            else -> 4.dp
                        },
                        animationSpec = spring(dampingRatio = 0.8f, stiffness = 500f),
                        label = "pos_ts"
                    )
                    val topEndDp by animateDpAsState(
                        targetValue = when {
                            isSelected -> 24.dp
                            isTop && isEnd -> 16.dp
                            else -> 4.dp
                        },
                        animationSpec = spring(dampingRatio = 0.8f, stiffness = 500f),
                        label = "pos_te"
                    )
                    val bottomStartDp by animateDpAsState(
                        targetValue = when {
                            isSelected -> 24.dp
                            isBottom && isStart -> 16.dp
                            else -> 4.dp
                        },
                        animationSpec = spring(dampingRatio = 0.8f, stiffness = 500f),
                        label = "pos_bs"
                    )
                    val bottomEndDp by animateDpAsState(
                        targetValue = when {
                            isSelected -> 24.dp
                            isBottom && isEnd -> 16.dp
                            else -> 4.dp
                        },
                        animationSpec = spring(dampingRatio = 0.8f, stiffness = 500f),
                        label = "pos_be"
                    )

                    val containerColor by animateColorAsState(
                        targetValue = if (isSelected) {
                            ExpressiveTheme.colors.selectorSelected
                        } else {
                            ExpressiveTheme.colors.nestedElementSurface
                        },
                        animationSpec = spring(stiffness = 460f),
                        label = "pos_bg"
                    )
                    val glyphColor by animateColorAsState(
                        targetValue = if (isSelected) {
                            scheme.onPrimary
                        } else {
                            scheme.onSurface
                        },
                        animationSpec = spring(stiffness = 460f),
                        label = "pos_fg"
                    )

                    val interactionSource = remember { MutableInteractionSource() }
                    val isPressed by interactionSource.collectIsPressedAsState()
                    val pressScale by animateFloatAsState(
                        targetValue = when {
                            isPressed -> 0.90f
                            isSelected -> 1.0f
                            else -> 0.96f
                        },
                        animationSpec = spring(dampingRatio = 0.72f, stiffness = 500f),
                        label = "pos_scale"
                    )

                    Surface(
                        onClick = { onSelect(pos) },
                        shape = RoundedCornerShape(
                            topStart = topStartDp,
                            topEnd = topEndDp,
                            bottomStart = bottomStartDp,
                            bottomEnd = bottomEndDp
                        ),
                        color = containerColor,
                        interactionSource = interactionSource,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .graphicsLayer {
                                scaleX = pressScale
                                scaleY = pressScale
                            }
                            .semantics {
                                contentDescription = label
                                selected = isSelected
                                role = Role.RadioButton
                            }
                            .testTag(testTagOf(pos))
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            PositionAnchorGlyph(
                                anchorRow = anchorRow,
                                anchorCol = anchorCol,
                                isLabelGlyph = isLabelGlyph,
                                isSelected = isSelected,
                                color = glyphColor
                            )
                        }
                    }
                }
                repeat(3 - rowPositions.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

/**
 * Draws a crisp 24dp tile-alignment glyph showing either an icon dot (`isLabelGlyph = false`)
 * or a horizontal label pill (`isLabelGlyph = true`) anchored at the specified 3×3 `(anchorRow, anchorCol)`.
 */
@Composable
private fun PositionAnchorGlyph(
    anchorRow: Int,
    anchorCol: Int,
    isLabelGlyph: Boolean,
    isSelected: Boolean,
    color: Color
) {
    val glyphPop by animateFloatAsState(
        targetValue = if (isSelected) 1.15f else 1.0f,
        animationSpec = spring(dampingRatio = 0.75f, stiffness = 480f),
        label = "glyph_pop"
    )
    Canvas(
        modifier = Modifier
            .size(24.dp)
            .graphicsLayer {
                scaleX = glyphPop
                scaleY = glyphPop
            }
    ) {
        val strokePx = 1.6.dp.toPx()
        val inset = strokePx / 2f + 1.dp.toPx()
        val frameW = size.width - inset * 2f
        val frameH = size.height - inset * 2f
        val frameCorner = 5.5.dp.toPx()

        // Outer mini tile container outline
        drawRoundRect(
            color = color.copy(alpha = if (isSelected) 0.62f else 0.40f),
            topLeft = Offset(inset, inset),
            size = Size(frameW, frameH),
            cornerRadius = CornerRadius(frameCorner, frameCorner),
            style = Stroke(width = strokePx)
        )

        val innerPad = inset + 2.8.dp.toPx()
        if (isLabelGlyph) {
            val barW = 8.5.dp.toPx()
            val barH = 3.2.dp.toPx()
            val barLeft = when (anchorCol) {
                0 -> innerPad
                2 -> size.width - innerPad - barW
                else -> (size.width - barW) / 2f
            }
            val barTop = when (anchorRow) {
                0 -> innerPad
                2 -> size.height - innerPad - barH
                else -> (size.height - barH) / 2f
            }
            drawRoundRect(
                color = color,
                topLeft = Offset(barLeft, barTop),
                size = Size(barW, barH),
                cornerRadius = CornerRadius(barH / 2f, barH / 2f)
            )
        } else {
            val dotRadius = 3.1.dp.toPx()
            val cx = when (anchorCol) {
                0 -> innerPad + dotRadius
                2 -> size.width - innerPad - dotRadius
                else -> size.width / 2f
            }
            val cy = when (anchorRow) {
                0 -> innerPad + dotRadius
                2 -> size.height - innerPad - dotRadius
                else -> size.height / 2f
            }
            drawCircle(
                color = color,
                radius = dotRadius,
                center = Offset(cx, cy)
            )
        }
    }
}

/**
 * Builds the 4 Expressive category items for the `Inside` customization tab
 * (used by both [UnifiedTileCustomizePopup] and [GlobalTileInsideStylePopup]).
 */
internal fun buildTileInsideCategoryItems(
    tileId: String,
    currentInsideStyle: TileInsideStyle?,
    globalIconPosition: TileInsideIconPosition,
    globalIconBgEnabled: Boolean,
    globalIconBgUseRounded: Boolean,
    globalIconBgCornerDp: Float,
    globalIconBgShapeId: String,
    globalIconBgStyle: TileIconBgStyle = TileIconBgStyle.SOFT_TINTED,
    globalHideLabels: Boolean,
    globalLabelsInside: Boolean,
    globalHideSubtitles: Boolean = false,
    globalSubtitlesInside: Boolean = false,
    globalLabelPosition: TileInsideLabelPosition,
    globalIconSizeDp: Float = TileInsideStyle.DEFAULT_ICON_SIZE_DP,
    globalLabelSizeSp: Float = TileInsideStyle.DEFAULT_LABEL_SIZE_SP,
    globalIconOffsetPaddingDp: Float = TileInsideStyle.DEFAULT_OFFSET_PADDING_DP,
    globalLabelOffsetPaddingDp: Float = TileInsideStyle.DEFAULT_OFFSET_PADDING_DP,
    allShapes: List<QsShapeItem>,
    tagPrefix: String = "inside_cat",
    onInsideStyleChange: (TileInsideStyle?) -> Unit
): List<ExpressiveCategoryItem> {
    val base = currentInsideStyle ?: TileInsideStyle()

    val effectiveIconPos = base.iconPosition ?: globalIconPosition
    val effectiveIconBgEnabled = base.iconBgEnabled ?: globalIconBgEnabled
    val effectiveIconBgUseRounded = base.iconBgUseRounded ?: globalIconBgUseRounded
    val effectiveIconBgCornerDp = (base.iconBgCornerDp ?: globalIconBgCornerDp).coerceIn(0f, 28f)
    val effectiveIconBgShapeId = base.iconBgShapeId?.takeIf { it.isNotBlank() } ?: globalIconBgShapeId
    val effectiveIconBgStyle = base.iconBgStyle ?: globalIconBgStyle
    val effectiveHideLabels = base.hideLabel ?: globalHideLabels
    val effectiveLabelsInside = base.labelsInside ?: globalLabelsInside
    val effectiveHideSubtitles = base.hideSubtitle ?: globalHideSubtitles
    val effectiveSubtitlesInside = base.subtitlesInside ?: globalSubtitlesInside
    val effectiveLabelPos = base.labelPosition ?: globalLabelPosition
    val effectiveIconSizeDp = (base.iconSizeDp ?: globalIconSizeDp)
        .coerceIn(TileInsideStyle.MIN_ICON_SIZE_DP, TileInsideStyle.MAX_ICON_SIZE_DP)
    val effectiveLabelSizeSp = (base.labelSizeSp ?: globalLabelSizeSp)
        .coerceIn(TileInsideStyle.MIN_LABEL_SIZE_SP, TileInsideStyle.MAX_LABEL_SIZE_SP)
    val effectiveIconOffsetPaddingDp = (base.iconOffsetPaddingDp ?: globalIconOffsetPaddingDp)
        .coerceIn(TileInsideStyle.MIN_OFFSET_PADDING_DP, TileInsideStyle.MAX_OFFSET_PADDING_DP)
    val effectiveLabelOffsetPaddingDp = (base.labelOffsetPaddingDp ?: globalLabelOffsetPaddingDp)
        .coerceIn(TileInsideStyle.MIN_OFFSET_PADDING_DP, TileInsideStyle.MAX_OFFSET_PADDING_DP)

    fun emitUpdated(next: TileInsideStyle) {
        onInsideStyleChange(next.takeIf { !it.isDefault })
    }

    val isGlobal = tileId == "global" || tileId == "global_qqs"
    val posCustomized = if (isGlobal) effectiveIconPos != TileInsideIconPosition.CENTER else base.iconPosition != null
    val bgCustomized = if (isGlobal) {
        effectiveIconBgEnabled || !effectiveIconBgUseRounded ||
            kotlin.math.abs(effectiveIconBgCornerDp - 12f) > 0.05f ||
            effectiveIconBgShapeId != "circle" ||
            effectiveIconBgStyle != TileIconBgStyle.SOFT_TINTED
    } else {
        base.iconBgEnabled != null || base.iconBgUseRounded != null ||
            base.iconBgCornerDp != null || base.iconBgShapeId != null || base.iconBgStyle != null
    }
    val labelsCustomized = if (isGlobal) {
        effectiveHideLabels || effectiveLabelsInside || effectiveHideSubtitles ||
            effectiveSubtitlesInside || effectiveLabelPos != TileInsideLabelPosition.BOTTOM_CENTER
    } else {
        base.hideLabel != null || base.labelsInside != null ||
            base.hideSubtitle != null || base.subtitlesInside != null || base.labelPosition != null
    }
    val sizingCustomized = if (isGlobal) {
        kotlin.math.abs(effectiveIconSizeDp - TileInsideStyle.DEFAULT_ICON_SIZE_DP) > 0.05f ||
            kotlin.math.abs(effectiveLabelSizeSp - TileInsideStyle.DEFAULT_LABEL_SIZE_SP) > 0.05f ||
            kotlin.math.abs(effectiveIconOffsetPaddingDp - TileInsideStyle.DEFAULT_OFFSET_PADDING_DP) > 0.05f ||
            kotlin.math.abs(effectiveLabelOffsetPaddingDp - TileInsideStyle.DEFAULT_OFFSET_PADDING_DP) > 0.05f
    } else {
        base.iconSizeDp != null || base.labelSizeSp != null ||
            base.iconOffsetPaddingDp != null || base.labelOffsetPaddingDp != null
    }

    return listOf(
        ExpressiveCategoryItem(
            id = "inside_icon_pos",
            label = "Icon Pos",
            icon = Icons.Default.Place,
            summary = effectiveIconPos.label,
            hasOverride = posCustomized,
            testTag = "${tagPrefix}_icon_pos"
        ) {
            ExpressivePositionIconGrid(
                positions = TileInsideIconPosition.entries,
                selectedPosition = effectiveIconPos,
                coordsOf = ::iconGridCoords,
                labelOf = { it.label },
                testTagOf = { "per_tile_icon_pos_${it.id}" },
                isLabelGlyph = false,
                onSelect = { pos ->
                    emitUpdated(
                        base.copy(
                            iconPosition = if (pos == globalIconPosition) null else pos
                        )
                    )
                }
            )
        },
        ExpressiveCategoryItem(
            id = "inside_icon_bg",
            label = "Backdrop",
            icon = Icons.Default.Layers,
            summary = if (effectiveIconBgEnabled) effectiveIconBgStyle.label else "Off",
            hasOverride = bgCustomized,
            testTag = "${tagPrefix}_icon_bg"
        ) {
            val scheme = MaterialTheme.colorScheme
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                    Text(
                        text = "Icon Background",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = scheme.onSurface
                    )
                    Text(
                        text = "Add a rounded or custom XML shape behind the icon",
                        fontSize = 11.sp,
                        color = scheme.onSurfaceVariant
                    )
                }
                ExpressiveAnimatedSwitch(
                    checked = effectiveIconBgEnabled,
                    onCheckedChange = { checked ->
                        emitUpdated(
                            base.copy(
                                iconBgEnabled = if (checked == globalIconBgEnabled) null else checked
                            )
                        )
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = scheme.onPrimary,
                        checkedTrackColor = scheme.primary
                    ),
                    modifier = Modifier.testTag("per_tile_icon_bg_toggle")
                )
            }

            if (effectiveIconBgEnabled) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Icon Background Style",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = scheme.onSurfaceVariant
                    )
                    TileIconBgStyle.entries.chunked(3).forEach { rowStyles ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            rowStyles.forEach { bgStyle ->
                                val selected = effectiveIconBgStyle == bgStyle
                                val interactionSource = remember { MutableInteractionSource() }
                                val isPressed by interactionSource.collectIsPressedAsState()
                                val scale by animateFloatAsState(
                                    targetValue = when {
                                        isPressed -> 0.91f
                                        selected -> 1.02f
                                        else -> 0.98f
                                    },
                                    animationSpec = spring(dampingRatio = 0.72f, stiffness = 500f),
                                    label = "bg_style_scale_${bgStyle.id}"
                                )
                                val cornerRadius by animateDpAsState(
                                    targetValue = if (selected) 16.dp else 10.dp,
                                    animationSpec = spring(dampingRatio = 0.78f, stiffness = 460f),
                                    label = "bg_style_corner_${bgStyle.id}"
                                )
                                val containerColor by animateColorAsState(
                                    targetValue = if (selected) scheme.primary.copy(alpha = 0.16f)
                                    else ExpressiveTheme.colors.nestedElementSurface,
                                    animationSpec = spring(stiffness = 460f),
                                    label = "bg_style_color_${bgStyle.id}"
                                )
                                val borderColor by animateColorAsState(
                                    targetValue = if (selected) scheme.primary else Color.Transparent,
                                    animationSpec = spring(stiffness = 460f),
                                    label = "bg_style_border_${bgStyle.id}"
                                )

                                Surface(
                                    onClick = {
                                        emitUpdated(
                                            base.copy(
                                                iconBgStyle = if (bgStyle == globalIconBgStyle) null else bgStyle
                                            )
                                        )
                                    },
                                    shape = RoundedCornerShape(cornerRadius),
                                    color = containerColor,
                                    border = BorderStroke(if (selected) 1.5.dp else 1.dp, borderColor),
                                    interactionSource = interactionSource,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 52.dp)
                                        .graphicsLayer {
                                            scaleX = scale
                                            scaleY = scale
                                        }
                                        .testTag("per_tile_icon_bg_style_${bgStyle.id}")
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 4.dp, vertical = 6.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier.tileIconBackdropModifier(
                                                enabled = true,
                                                size = 20.dp,
                                                shape = RoundedCornerShape(6.dp),
                                                style = bgStyle,
                                                fgColor = scheme.primary,
                                                gradientStart = scheme.primary,
                                                gradientEnd = scheme.tertiary
                                            )
                                        )
                                        Text(
                                            text = bgStyle.label,
                                            fontSize = 10.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (selected) scheme.primary else scheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                            repeat(3 - rowStyles.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                        Text(
                            text = "Rounded Icon Backdrop",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = scheme.onSurface
                        )
                        Text(
                            text = if (effectiveIconBgUseRounded) {
                                "Using adjustable corner radius"
                            } else {
                                "Using custom XML shape below"
                            },
                            fontSize = 10.5.sp,
                            color = scheme.onSurfaceVariant
                        )
                    }
                    ExpressiveAnimatedSwitch(
                        checked = effectiveIconBgUseRounded,
                        onCheckedChange = { checked ->
                            emitUpdated(
                                base.copy(
                                    iconBgUseRounded = if (checked == globalIconBgUseRounded) null else checked
                                )
                            )
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = scheme.onPrimary,
                            checkedTrackColor = scheme.primary
                        ),
                        modifier = Modifier.testTag("per_tile_icon_bg_rounded_toggle")
                    )
                }

                if (effectiveIconBgUseRounded) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Icon Background Corner Radius",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = scheme.onSurface
                            )
                            Text(
                                text = "${effectiveIconBgCornerDp.roundToInt()} dp",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = scheme.primary
                            )
                        }
                        Slider(
                            value = effectiveIconBgCornerDp,
                            onValueChange = { raw ->
                                val snapped = raw.roundToInt().toFloat().coerceIn(0f, 28f)
                                emitUpdated(
                                    base.copy(
                                        iconBgCornerDp = if (kotlin.math.abs(snapped - globalIconBgCornerDp) < 0.05f) null else snapped
                                    )
                                )
                            },
                            valueRange = 0f..28f,
                            colors = SliderDefaults.colors(
                                thumbColor = scheme.primary,
                                activeTrackColor = scheme.primary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("per_tile_icon_bg_corner_slider")
                        )
                    }
                } else {
                    val builtInShapes = remember(allShapes) { allShapes.filter { !it.isCustom } }
                    val customXmlShapes = remember(allShapes) { allShapes.filter { it.isCustom } }
                    var shapeTab by remember { mutableIntStateOf(0) }
                    val displayedShapes = if (shapeTab == 0) builtInShapes else customXmlShapes

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Icon Background XML Shape",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = scheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf(
                                "Built-In (${builtInShapes.size})",
                                "Custom XML (${customXmlShapes.size})"
                            ).forEachIndexed { idx, tabLabel ->
                                val isSel = shapeTab == idx
                                val interactionSource = remember { MutableInteractionSource() }
                                val isPressed by interactionSource.collectIsPressedAsState()
                                val scale by animateFloatAsState(
                                    targetValue = if (isPressed) 0.93f else 1.0f,
                                    animationSpec = spring(dampingRatio = 0.72f, stiffness = 500f),
                                    label = "shape_tab_scale_$idx"
                                )
                                val targetStartCorner = if (isSel || idx == 0) 50.dp else 4.dp
                                val targetEndCorner = if (isSel || idx == 1) 50.dp else 4.dp
                                val startCornerDp by animateDpAsState(
                                    targetValue = targetStartCorner,
                                    animationSpec = spring(dampingRatio = 0.78f, stiffness = 460f),
                                    label = "shape_tab_cs_$idx"
                                )
                                val endCornerDp by animateDpAsState(
                                    targetValue = targetEndCorner,
                                    animationSpec = spring(dampingRatio = 0.78f, stiffness = 460f),
                                    label = "shape_tab_ce_$idx"
                                )
                                val containerColor by animateColorAsState(
                                    targetValue = if (isSel) {
                                        ExpressiveTheme.colors.selectorSelected
                                    } else {
                                        ExpressiveTheme.colors.nestedElementSurface
                                    },
                                    animationSpec = spring(stiffness = 460f),
                                    label = "shape_tab_bg_$idx"
                                )
                                val textColor by animateColorAsState(
                                    targetValue = if (isSel) scheme.onPrimary else scheme.onSurfaceVariant,
                                    animationSpec = spring(stiffness = 460f),
                                    label = "shape_tab_fg_$idx"
                                )
                                Surface(
                                    onClick = { shapeTab = idx },
                                    shape = RoundedCornerShape(
                                        topStart = startCornerDp,
                                        bottomStart = startCornerDp,
                                        topEnd = endCornerDp,
                                        bottomEnd = endCornerDp
                                    ),
                                    color = containerColor,
                                    interactionSource = interactionSource,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 40.dp)
                                        .graphicsLayer {
                                            scaleX = scale
                                            scaleY = scale
                                        }
                                        .testTag("per_tile_icon_bg_shape_tab_$idx")
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = tabLabel,
                                            fontSize = 11.sp,
                                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                            color = textColor
                                        )
                                    }
                                }
                            }
                        }

                        if (displayedShapes.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(ExpressiveTheme.colors.nestedElementSurface)
                                    .padding(vertical = 14.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "No custom XML shapes imported yet.",
                                    fontSize = 11.5.sp,
                                    color = scheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        } else {
                            val rows = remember(displayedShapes) { displayedShapes.chunked(4) }
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 156.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                items(rows) { rowItems ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        rowItems.forEach { shapeItem ->
                                            val isSelected = effectiveIconBgShapeId == shapeItem.id
                                            val interactionSource = remember { MutableInteractionSource() }
                                            val isPressed by interactionSource.collectIsPressedAsState()
                                            val scale by animateFloatAsState(
                                                targetValue = when {
                                                    isPressed -> 0.90f
                                                    isSelected -> 1.04f
                                                    else -> 1.0f
                                                },
                                                animationSpec = spring(dampingRatio = 0.75f, stiffness = 500f),
                                                label = "shape_scale_${shapeItem.id}"
                                            )
                                            val cornerRadius by animateDpAsState(
                                                targetValue = if (isSelected) 16.dp else 12.dp,
                                                animationSpec = spring(dampingRatio = 0.78f, stiffness = 460f),
                                                label = "shape_corner_${shapeItem.id}"
                                            )
                                            val containerColor by animateColorAsState(
                                                targetValue = if (isSelected) scheme.primary.copy(alpha = 0.16f)
                                                else ExpressiveTheme.colors.nestedElementSurface,
                                                animationSpec = spring(stiffness = 460f),
                                                label = "shape_bg_${shapeItem.id}"
                                            )
                                            val borderColor by animateColorAsState(
                                                targetValue = if (isSelected) scheme.primary else Color.Transparent,
                                                animationSpec = spring(stiffness = 460f),
                                                label = "shape_border_${shapeItem.id}"
                                            )
                                            val previewShape = remember(shapeItem.id) {
                                                QsShapeManager.getComposeShape(shapeItem.id)
                                            }
                                            Surface(
                                                onClick = {
                                                    emitUpdated(
                                                        base.copy(
                                                            iconBgShapeId = if (shapeItem.id == globalIconBgShapeId) null else shapeItem.id
                                                        )
                                                    )
                                                },
                                                shape = RoundedCornerShape(cornerRadius),
                                                color = containerColor,
                                                border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, borderColor),
                                                interactionSource = interactionSource,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .graphicsLayer {
                                                        scaleX = scale
                                                        scaleY = scale
                                                    }
                                                    .testTag("per_tile_icon_bg_shape_${shapeItem.id}")
                                            ) {
                                                Column(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(vertical = 6.dp, horizontal = 3.dp),
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(28.dp)
                                                            .clip(previewShape)
                                                            .background(
                                                                if (isSelected) scheme.primary
                                                                else scheme.onSurfaceVariant.copy(alpha = 0.25f)
                                                            )
                                                    )
                                                    Text(
                                                        text = shapeItem.label,
                                                        fontSize = 9.sp,
                                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                        color = if (isSelected) scheme.primary else scheme.onSurface,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        textAlign = TextAlign.Center
                                                    )
                                                }
                                            }
                                        }
                                        repeat(4 - rowItems.size) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        ExpressiveCategoryItem(
            id = "inside_labels",
            label = "Labels",
            icon = Icons.Default.TextFields,
            summary = when {
                effectiveHideLabels -> "Hidden"
                effectiveLabelsInside -> "Inside"
                else -> "Below"
            },
            hasOverride = labelsCustomized,
            testTag = "${tagPrefix}_labels"
        ) {
            val scheme = MaterialTheme.colorScheme
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                    Text(
                        text = "Hide Labels",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = scheme.onSurface
                    )
                    Text(
                        text = "Hide title and subtitle for this tile",
                        fontSize = 11.sp,
                        color = scheme.onSurfaceVariant
                    )
                }
                ExpressiveAnimatedSwitch(
                    checked = effectiveHideLabels,
                    onCheckedChange = { checked ->
                        emitUpdated(
                            base.copy(
                                hideLabel = if (checked == globalHideLabels) null else checked
                            )
                        )
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = scheme.onPrimary,
                        checkedTrackColor = scheme.primary
                    ),
                    modifier = Modifier.testTag("per_tile_hide_labels_toggle")
                )
            }

            if (!effectiveHideLabels) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                        Text(
                            text = "Labels Inside Tile",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = scheme.onSurface
                        )
                        Text(
                            text = "Place the label inside this tile's surface",
                            fontSize = 11.sp,
                            color = scheme.onSurfaceVariant
                        )
                    }
                    ExpressiveAnimatedSwitch(
                        checked = effectiveLabelsInside,
                        onCheckedChange = { checked ->
                            emitUpdated(
                                base.copy(
                                    labelsInside = if (checked == globalLabelsInside) null else checked
                                )
                            )
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = scheme.onPrimary,
                            checkedTrackColor = scheme.primary
                        ),
                        modifier = Modifier.testTag("per_tile_labels_inside_toggle")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                        Text(
                            text = "Hide Subtitle",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = scheme.onSurface
                        )
                        Text(
                            text = if (isGlobal) {
                                "Hide the secondary status text on tiles"
                            } else {
                                "Hide the secondary status text for this tile"
                            },
                            fontSize = 11.sp,
                            color = scheme.onSurfaceVariant
                        )
                    }
                    ExpressiveAnimatedSwitch(
                        checked = effectiveHideSubtitles,
                        onCheckedChange = { checked ->
                            emitUpdated(
                                base.copy(
                                    hideSubtitle = if (checked == globalHideSubtitles) null else checked
                                )
                            )
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = scheme.onPrimary,
                            checkedTrackColor = scheme.primary
                        ),
                        modifier = Modifier.testTag("per_tile_hide_subtitle_toggle")
                    )
                }

                if (!effectiveHideSubtitles) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                            Text(
                                text = "Subtitle Inside Tile",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = scheme.onSurface
                            )
                            Text(
                                text = if (isGlobal) {
                                    "Move tile subtitles inside the tile surface"
                                } else {
                                    "Move the subtitle inside this tile's surface"
                                },
                                fontSize = 11.sp,
                                color = scheme.onSurfaceVariant
                            )
                        }
                        ExpressiveAnimatedSwitch(
                            checked = effectiveSubtitlesInside,
                            onCheckedChange = { checked ->
                                emitUpdated(
                                    base.copy(
                                        subtitlesInside = if (checked == globalSubtitlesInside) null else checked
                                    )
                                )
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = scheme.onPrimary,
                                checkedTrackColor = scheme.primary
                            ),
                            modifier = Modifier.testTag("per_tile_subtitles_inside_toggle")
                        )
                    }
                }

                if (effectiveLabelsInside || (!effectiveHideSubtitles && effectiveSubtitlesInside)) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Label Position Inside Tile",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = scheme.onSurfaceVariant
                            )
                            Text(
                                text = effectiveLabelPos.label,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = scheme.primary
                            )
                        }
                        ExpressivePositionIconGrid(
                            positions = TileInsideLabelPosition.entries,
                            selectedPosition = effectiveLabelPos,
                            coordsOf = ::labelGridCoords,
                            labelOf = { it.label },
                            testTagOf = { "per_tile_label_pos_${it.id}" },
                            isLabelGlyph = true,
                            onSelect = { pos ->
                                emitUpdated(
                                    base.copy(
                                        labelPosition = if (pos == globalLabelPosition) null else pos
                                    )
                                )
                            }
                        )
                    }
                }
            }
        },
        ExpressiveCategoryItem(
            id = "inside_sizing",
            label = "Sizing",
            icon = Icons.Default.FormatSize,
            summary = "${effectiveIconSizeDp.roundToInt()} dp",
            hasOverride = sizingCustomized,
            testTag = "${tagPrefix}_sizing"
        ) {
            val scheme = MaterialTheme.colorScheme
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Inside Icon Size",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = scheme.onSurface
                    )
                    Text(
                        text = "${effectiveIconSizeDp.roundToInt()} dp",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = scheme.primary
                    )
                }
                Slider(
                    value = effectiveIconSizeDp,
                    onValueChange = { raw ->
                        val snapped = raw.roundToInt().toFloat()
                            .coerceIn(TileInsideStyle.MIN_ICON_SIZE_DP, TileInsideStyle.MAX_ICON_SIZE_DP)
                        emitUpdated(
                            base.copy(
                                iconSizeDp = if (kotlin.math.abs(snapped - globalIconSizeDp) < 0.05f) null else snapped
                            )
                        )
                    },
                    valueRange = TileInsideStyle.MIN_ICON_SIZE_DP..TileInsideStyle.MAX_ICON_SIZE_DP,
                    colors = SliderDefaults.colors(
                        thumbColor = scheme.primary,
                        activeTrackColor = scheme.primary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("per_tile_inside_icon_size_slider")
                )
            }

            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Inside Label Size",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = scheme.onSurface
                    )
                    val formattedSp = if (kotlin.math.abs(effectiveLabelSizeSp - effectiveLabelSizeSp.roundToInt()) < 0.05f) {
                        "${effectiveLabelSizeSp.roundToInt()} sp"
                    } else {
                        String.format(java.util.Locale.US, "%.1f sp", effectiveLabelSizeSp)
                    }
                    Text(
                        text = formattedSp,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = scheme.primary
                    )
                }
                Slider(
                    value = effectiveLabelSizeSp,
                    onValueChange = { raw ->
                        val snapped = ((raw * 2f).roundToInt() / 2f)
                            .coerceIn(TileInsideStyle.MIN_LABEL_SIZE_SP, TileInsideStyle.MAX_LABEL_SIZE_SP)
                        emitUpdated(
                            base.copy(
                                labelSizeSp = if (kotlin.math.abs(snapped - globalLabelSizeSp) < 0.05f) null else snapped
                            )
                        )
                    },
                    valueRange = TileInsideStyle.MIN_LABEL_SIZE_SP..TileInsideStyle.MAX_LABEL_SIZE_SP,
                    colors = SliderDefaults.colors(
                        thumbColor = scheme.primary,
                        activeTrackColor = scheme.primary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("per_tile_inside_label_size_slider")
                )
            }

            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Icon Offset Padding",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = scheme.onSurface
                    )
                    Text(
                        text = "${effectiveIconOffsetPaddingDp.roundToInt()} dp",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = scheme.primary
                    )
                }
                Slider(
                    value = effectiveIconOffsetPaddingDp,
                    onValueChange = { raw ->
                        val snapped = raw.roundToInt().toFloat()
                            .coerceIn(TileInsideStyle.MIN_OFFSET_PADDING_DP, TileInsideStyle.MAX_OFFSET_PADDING_DP)
                        emitUpdated(
                            base.copy(
                                iconOffsetPaddingDp = if (kotlin.math.abs(snapped - globalIconOffsetPaddingDp) < 0.05f) null else snapped
                            )
                        )
                    },
                    valueRange = TileInsideStyle.MIN_OFFSET_PADDING_DP..TileInsideStyle.MAX_OFFSET_PADDING_DP,
                    colors = SliderDefaults.colors(
                        thumbColor = scheme.primary,
                        activeTrackColor = scheme.primary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("per_tile_inside_icon_offset_padding_slider")
                )
            }

            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Label Offset Padding",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = scheme.onSurface
                    )
                    Text(
                        text = "${effectiveLabelOffsetPaddingDp.roundToInt()} dp",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = scheme.primary
                    )
                }
                Slider(
                    value = effectiveLabelOffsetPaddingDp,
                    onValueChange = { raw ->
                        val snapped = raw.roundToInt().toFloat()
                            .coerceIn(TileInsideStyle.MIN_OFFSET_PADDING_DP, TileInsideStyle.MAX_OFFSET_PADDING_DP)
                        emitUpdated(
                            base.copy(
                                labelOffsetPaddingDp = if (kotlin.math.abs(snapped - globalLabelOffsetPaddingDp) < 0.05f) null else snapped
                            )
                        )
                    },
                    valueRange = TileInsideStyle.MIN_OFFSET_PADDING_DP..TileInsideStyle.MAX_OFFSET_PADDING_DP,
                    colors = SliderDefaults.colors(
                        thumbColor = scheme.primary,
                        activeTrackColor = scheme.primary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("per_tile_inside_label_offset_padding_slider")
                )
            }
        }
    )
}

/**
 * Per-tile Inside Styling editor section displayed inside [UnifiedTileCustomizePopup]
 * for every tile in Advanced Edit Mode.
 *
 * Allows overriding:
 * 1. Icon position (Center, Top Left, Top Right, Bottom Left, Bottom Right)
 * 2. Icon background toggle + Corner radius slider
 * 3. Icon background XML shape selector
 * 4. Hide labels toggle
 * 5. Labels inside tile toggle
 * 6. Label position inside tile (7 anchors)
 */
@Composable
internal fun PerTileInsideStyleSection(
    tileId: String,
    currentInsideStyle: TileInsideStyle?,
    globalIconPosition: TileInsideIconPosition,
    globalIconBgEnabled: Boolean,
    globalIconBgUseRounded: Boolean,
    globalIconBgCornerDp: Float,
    globalIconBgShapeId: String,
    globalIconBgStyle: TileIconBgStyle = TileIconBgStyle.SOFT_TINTED,
    globalHideLabels: Boolean,
    globalLabelsInside: Boolean,
    globalHideSubtitles: Boolean = false,
    globalSubtitlesInside: Boolean = false,
    globalLabelPosition: TileInsideLabelPosition,
    globalIconSizeDp: Float = TileInsideStyle.DEFAULT_ICON_SIZE_DP,
    globalLabelSizeSp: Float = TileInsideStyle.DEFAULT_LABEL_SIZE_SP,
    globalIconOffsetPaddingDp: Float = TileInsideStyle.DEFAULT_OFFSET_PADDING_DP,
    globalLabelOffsetPaddingDp: Float = TileInsideStyle.DEFAULT_OFFSET_PADDING_DP,
    allShapes: List<QsShapeItem>,
    onInsideStyleChange: (TileInsideStyle?) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val base = currentInsideStyle ?: TileInsideStyle()

    val effectiveIconPos = base.iconPosition ?: globalIconPosition
    val effectiveIconBgEnabled = base.iconBgEnabled ?: globalIconBgEnabled
    val effectiveIconBgUseRounded = base.iconBgUseRounded ?: globalIconBgUseRounded
    val effectiveIconBgCornerDp = (base.iconBgCornerDp ?: globalIconBgCornerDp).coerceIn(0f, 28f)
    val effectiveIconBgShapeId = base.iconBgShapeId?.takeIf { it.isNotBlank() } ?: globalIconBgShapeId
    val effectiveIconBgStyle = base.iconBgStyle ?: globalIconBgStyle
    val effectiveHideLabels = base.hideLabel ?: globalHideLabels
    val effectiveLabelsInside = base.labelsInside ?: globalLabelsInside
    val effectiveHideSubtitles = base.hideSubtitle ?: globalHideSubtitles
    val effectiveSubtitlesInside = base.subtitlesInside ?: globalSubtitlesInside
    val effectiveLabelPos = base.labelPosition ?: globalLabelPosition
    val effectiveIconSizeDp = (base.iconSizeDp ?: globalIconSizeDp)
        .coerceIn(TileInsideStyle.MIN_ICON_SIZE_DP, TileInsideStyle.MAX_ICON_SIZE_DP)
    val effectiveLabelSizeSp = (base.labelSizeSp ?: globalLabelSizeSp)
        .coerceIn(TileInsideStyle.MIN_LABEL_SIZE_SP, TileInsideStyle.MAX_LABEL_SIZE_SP)
    val effectiveIconOffsetPaddingDp = (base.iconOffsetPaddingDp ?: globalIconOffsetPaddingDp)
        .coerceIn(TileInsideStyle.MIN_OFFSET_PADDING_DP, TileInsideStyle.MAX_OFFSET_PADDING_DP)
    val effectiveLabelOffsetPaddingDp = (base.labelOffsetPaddingDp ?: globalLabelOffsetPaddingDp)
        .coerceIn(TileInsideStyle.MIN_OFFSET_PADDING_DP, TileInsideStyle.MAX_OFFSET_PADDING_DP)

    fun emitUpdated(next: TileInsideStyle) {
        onInsideStyleChange(next.takeIf { !it.isDefault })
    }

    val expandedSections = remember { mutableStateMapOf<String, Boolean>() }
    fun isSecExp(key: String): Boolean = expandedSections.getOrDefault(key, true)
    fun toggleSec(key: String) { expandedSections[key] = !isSecExp(key) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("per_tile_inside_section_$tileId"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Icon Position Section
        val isPosExp = isSecExp("inside_icon_pos")
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(ExpressiveTheme.colors.cardSurface)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ExpressiveSectionHeaderRow(
                icon = Icons.Default.Place,
                title = "Icon Position",
                summaryValue = effectiveIconPos.label,
                isExpanded = isPosExp,
                onClick = { toggleSec("inside_icon_pos") }
            )

            AnimatedVisibility(visible = isPosExp) {
                ExpressivePositionIconGrid(
                    positions = TileInsideIconPosition.entries,
                    selectedPosition = effectiveIconPos,
                    coordsOf = ::iconGridCoords,
                    labelOf = { it.label },
                    testTagOf = { "per_tile_icon_pos_${it.id}" },
                    isLabelGlyph = false,
                    onSelect = { pos ->
                        emitUpdated(
                            base.copy(
                                iconPosition = if (pos == globalIconPosition) null else pos
                            )
                        )
                    }
                )
            }
        }

        // 2 & 3. Icon Background Section
        val isBgExp = isSecExp("inside_icon_bg")
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(ExpressiveTheme.colors.cardSurface)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ExpressiveSectionHeaderRow(
                icon = Icons.Default.Layers,
                title = "Icon Background",
                summaryValue = if (effectiveIconBgEnabled) effectiveIconBgStyle.label else "Off",
                isExpanded = isBgExp,
                onClick = { toggleSec("inside_icon_bg") }
            )

            AnimatedVisibility(visible = isBgExp) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                            Text(
                                text = "Icon Background",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = scheme.onSurface
                            )
                            Text(
                                text = "Add a rounded or custom XML shape behind the icon",
                                fontSize = 11.sp,
                                color = scheme.onSurfaceVariant
                            )
                        }
                        ExpressiveAnimatedSwitch(
                            checked = effectiveIconBgEnabled,
                            onCheckedChange = { checked ->
                                emitUpdated(
                                    base.copy(
                                        iconBgEnabled = if (checked == globalIconBgEnabled) null else checked
                                    )
                                )
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = scheme.onPrimary,
                                checkedTrackColor = scheme.primary
                            ),
                            modifier = Modifier.testTag("per_tile_icon_bg_toggle")
                        )
                    }

                    if (effectiveIconBgEnabled) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Icon Background Style",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = scheme.onSurfaceVariant
                            )
                            TileIconBgStyle.entries.chunked(3).forEach { rowStyles ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    rowStyles.forEach { bgStyle ->
                                        val selected = effectiveIconBgStyle == bgStyle
                                        val chipShape = RoundedCornerShape(12.dp)
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 52.dp)
                                                .clip(chipShape)
                                                .background(
                                                    if (selected) scheme.primary.copy(alpha = 0.16f)
                                                    else ExpressiveTheme.colors.nestedElementSurface
                                                )
                                                .border(
                                                    width = if (selected) 1.5.dp else 1.dp,
                                                    color = if (selected) scheme.primary else Color.Transparent,
                                                    shape = chipShape
                                                )
                                                .clickable {
                                                    emitUpdated(
                                                        base.copy(
                                                            iconBgStyle = if (bgStyle == globalIconBgStyle) null else bgStyle
                                                        )
                                                    )
                                                }
                                                .padding(horizontal = 4.dp, vertical = 6.dp)
                                                .testTag("per_tile_icon_bg_style_${bgStyle.id}"),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier.tileIconBackdropModifier(
                                                    enabled = true,
                                                    size = 20.dp,
                                                    shape = RoundedCornerShape(6.dp),
                                                    style = bgStyle,
                                                    fgColor = scheme.primary,
                                                    gradientStart = scheme.primary,
                                                    gradientEnd = scheme.tertiary
                                                )
                                            )
                                            Text(
                                                text = bgStyle.label,
                                                fontSize = 10.sp,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (selected) scheme.primary else scheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                    repeat(3 - rowStyles.size) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                Text(
                                    text = "Rounded Icon Backdrop",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = scheme.onSurface
                                )
                                Text(
                                    text = if (effectiveIconBgUseRounded) {
                                        "Using adjustable corner radius"
                                    } else {
                                        "Using custom XML shape below"
                                    },
                                    fontSize = 10.5.sp,
                                    color = scheme.onSurfaceVariant
                                )
                            }
                            ExpressiveAnimatedSwitch(
                                checked = effectiveIconBgUseRounded,
                                onCheckedChange = { checked ->
                                    emitUpdated(
                                        base.copy(
                                            iconBgUseRounded = if (checked == globalIconBgUseRounded) null else checked
                                        )
                                    )
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = scheme.onPrimary,
                                    checkedTrackColor = scheme.primary
                                ),
                                modifier = Modifier.testTag("per_tile_icon_bg_rounded_toggle")
                            )
                        }

                        if (effectiveIconBgUseRounded) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Icon Background Corner Radius",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = scheme.onSurface
                                    )
                                    Text(
                                        text = "${effectiveIconBgCornerDp.roundToInt()} dp",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = scheme.primary
                                    )
                                }
                                Slider(
                                    value = effectiveIconBgCornerDp,
                                    onValueChange = { raw ->
                                        val snapped = raw.roundToInt().toFloat().coerceIn(0f, 28f)
                                        emitUpdated(
                                            base.copy(
                                                iconBgCornerDp = if (kotlin.math.abs(snapped - globalIconBgCornerDp) < 0.05f) null else snapped
                                            )
                                        )
                                    },
                                    valueRange = 0f..28f,
                                    colors = SliderDefaults.colors(
                                        thumbColor = scheme.primary,
                                        activeTrackColor = scheme.primary
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("per_tile_icon_bg_corner_slider")
                                )
                            }
                        } else {
                            val builtInShapes = remember(allShapes) { allShapes.filter { !it.isCustom } }
                            val customXmlShapes = remember(allShapes) { allShapes.filter { it.isCustom } }
                            var shapeTab by remember { mutableIntStateOf(0) }
                            val displayedShapes = if (shapeTab == 0) builtInShapes else customXmlShapes

                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Icon Background XML Shape",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = scheme.onSurfaceVariant
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    listOf(
                                        "Built-In (${builtInShapes.size})",
                                        "Custom XML (${customXmlShapes.size})"
                                    ).forEachIndexed { idx, tabLabel ->
                                        val isSel = shapeTab == idx
                                        val segShape = when {
                                            isSel -> RoundedCornerShape(percent = 50)
                                            idx == 0 -> RoundedCornerShape(
                                                topStart = CornerSize(50),
                                                bottomStart = CornerSize(50),
                                                topEnd = CornerSize(4.dp),
                                                bottomEnd = CornerSize(4.dp)
                                            )
                                            else -> RoundedCornerShape(
                                                topStart = CornerSize(4.dp),
                                                bottomStart = CornerSize(4.dp),
                                                topEnd = CornerSize(50),
                                                bottomEnd = CornerSize(50)
                                            )
                                        }
                                        Surface(
                                            onClick = { shapeTab = idx },
                                            shape = segShape,
                                            color = if (isSel) {
                                                ExpressiveTheme.colors.selectorSelected
                                            } else {
                                                ExpressiveTheme.colors.nestedElementSurface
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 40.dp)
                                                .testTag("per_tile_icon_bg_shape_tab_$idx")
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                            ) {
                                                Text(
                                                    text = tabLabel,
                                                    fontSize = 11.sp,
                                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (isSel) scheme.onPrimary else scheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }

                                if (displayedShapes.isEmpty()) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(ExpressiveTheme.colors.nestedElementSurface)
                                            .padding(vertical = 14.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "No custom XML shapes imported yet.",
                                            fontSize = 11.5.sp,
                                            color = scheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                } else {
                                    val rows = remember(displayedShapes) { displayedShapes.chunked(4) }
                                    LazyColumn(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(max = 156.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        items(rows) { rowItems ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                rowItems.forEach { shapeItem ->
                                                    val isSelected = effectiveIconBgShapeId == shapeItem.id
                                                    val previewShape = remember(shapeItem.id) {
                                                        QsShapeManager.getComposeShape(shapeItem.id)
                                                    }
                                                    Column(
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .clip(RoundedCornerShape(12.dp))
                                                            .background(
                                                                if (isSelected) scheme.primary.copy(alpha = 0.16f)
                                                                else ExpressiveTheme.colors.nestedElementSurface
                                                            )
                                                            .border(
                                                                width = if (isSelected) 1.5.dp else 1.dp,
                                                                color = if (isSelected) scheme.primary else Color.Transparent,
                                                                shape = RoundedCornerShape(12.dp)
                                                            )
                                                            .clickable {
                                                                emitUpdated(
                                                                    base.copy(
                                                                        iconBgShapeId = if (shapeItem.id == globalIconBgShapeId) null else shapeItem.id
                                                                    )
                                                                )
                                                            }
                                                            .padding(vertical = 6.dp, horizontal = 3.dp)
                                                            .testTag("per_tile_icon_bg_shape_${shapeItem.id}"),
                                                        horizontalAlignment = Alignment.CenterHorizontally,
                                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(28.dp)
                                                                .clip(previewShape)
                                                                .background(
                                                                    if (isSelected) scheme.primary
                                                                    else scheme.onSurfaceVariant.copy(alpha = 0.25f)
                                                                )
                                                        )
                                                        Text(
                                                            text = shapeItem.label,
                                                            fontSize = 9.sp,
                                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                            color = if (isSelected) scheme.primary else scheme.onSurface,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                            textAlign = TextAlign.Center
                                                        )
                                                    }
                                                }
                                                repeat(4 - rowItems.size) {
                                                    Spacer(modifier = Modifier.weight(1f))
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

        // 4, 5 & 6. Hide Labels, Labels Inside Tile, and Label Position Inside Tile
        val isLabelsExp = isSecExp("inside_labels")
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(ExpressiveTheme.colors.cardSurface)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ExpressiveSectionHeaderRow(
                icon = Icons.Default.TextFields,
                title = "Tile Labels",
                summaryValue = when {
                    effectiveHideLabels -> "Hidden"
                    effectiveLabelsInside -> "Inside"
                    else -> "Below"
                },
                isExpanded = isLabelsExp,
                onClick = { toggleSec("inside_labels") }
            )

            AnimatedVisibility(visible = isLabelsExp) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    // 4. Hide Labels toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                            Text(
                                text = "Hide Labels",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = scheme.onSurface
                            )
                            Text(
                                text = "Hide title and subtitle for this tile",
                                fontSize = 11.sp,
                                color = scheme.onSurfaceVariant
                            )
                        }
                        ExpressiveAnimatedSwitch(
                            checked = effectiveHideLabels,
                            onCheckedChange = { checked ->
                                emitUpdated(
                                    base.copy(
                                        hideLabel = if (checked == globalHideLabels) null else checked
                                    )
                                )
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = scheme.onPrimary,
                                checkedTrackColor = scheme.primary
                            ),
                            modifier = Modifier.testTag("per_tile_hide_labels_toggle")
                        )
                    }

                    // 5. Labels Inside Tile toggle
                    if (!effectiveHideLabels) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                Text(
                                    text = "Labels Inside Tile",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = scheme.onSurface
                                )
                                Text(
                                    text = "Place the label inside this tile's surface",
                                    fontSize = 11.sp,
                                    color = scheme.onSurfaceVariant
                                )
                            }
                            ExpressiveAnimatedSwitch(
                                checked = effectiveLabelsInside,
                                onCheckedChange = { checked ->
                                    emitUpdated(
                                        base.copy(
                                            labelsInside = if (checked == globalLabelsInside) null else checked
                                        )
                                    )
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = scheme.onPrimary,
                                    checkedTrackColor = scheme.primary
                                ),
                                modifier = Modifier.testTag("per_tile_labels_inside_toggle")
                            )
                        }

                        // 5b. Hide Subtitle toggle
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                Text(
                                    text = "Hide Subtitle",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = scheme.onSurface
                                )
                                Text(
                                    text = if (tileId == "global") {
                                        "Hide the secondary status text on tiles"
                                    } else {
                                        "Hide the secondary status text for this tile"
                                    },
                                    fontSize = 11.sp,
                                    color = scheme.onSurfaceVariant
                                )
                            }
                            ExpressiveAnimatedSwitch(
                                checked = effectiveHideSubtitles,
                                onCheckedChange = { checked ->
                                    emitUpdated(
                                        base.copy(
                                            hideSubtitle = if (checked == globalHideSubtitles) null else checked
                                        )
                                    )
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = scheme.onPrimary,
                                    checkedTrackColor = scheme.primary
                                ),
                                modifier = Modifier.testTag("per_tile_hide_subtitle_toggle")
                            )
                        }

                        // 5c. Subtitle Inside Tile toggle
                        if (!effectiveHideSubtitles) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                    Text(
                                        text = "Subtitle Inside Tile",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = scheme.onSurface
                                    )
                                    Text(
                                        text = if (tileId == "global") {
                                            "Move tile subtitles inside the tile surface"
                                        } else {
                                            "Move the subtitle inside this tile's surface"
                                        },
                                        fontSize = 11.sp,
                                        color = scheme.onSurfaceVariant
                                    )
                                }
                                ExpressiveAnimatedSwitch(
                                    checked = effectiveSubtitlesInside,
                                    onCheckedChange = { checked ->
                                        emitUpdated(
                                            base.copy(
                                                subtitlesInside = if (checked == globalSubtitlesInside) null else checked
                                            )
                                        )
                                    },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = scheme.onPrimary,
                                        checkedTrackColor = scheme.primary
                                    ),
                                    modifier = Modifier.testTag("per_tile_subtitles_inside_toggle")
                                )
                            }
                        }

                        // 6. Label Position Inside Tile
                        if (effectiveLabelsInside || (!effectiveHideSubtitles && effectiveSubtitlesInside)) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Label Position Inside Tile",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = scheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = effectiveLabelPos.label,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = scheme.primary
                                    )
                                }
                                ExpressivePositionIconGrid(
                                    positions = TileInsideLabelPosition.entries,
                                    selectedPosition = effectiveLabelPos,
                                    coordsOf = ::labelGridCoords,
                                    labelOf = { it.label },
                                    testTagOf = { "per_tile_label_pos_${it.id}" },
                                    isLabelGlyph = true,
                                    onSelect = { pos ->
                                        emitUpdated(
                                            base.copy(
                                                labelPosition = if (pos == globalLabelPosition) null else pos
                                            )
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // 7. Inside Icon Size, Inside Label Size, and Icon & Label Offset Padding Sliders
        val isPaddingExp = isSecExp("inside_padding")
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(ExpressiveTheme.colors.cardSurface)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ExpressiveSectionHeaderRow(
                icon = Icons.Default.FormatSize,
                title = "Size & Offset Padding",
                summaryValue = "${effectiveIconSizeDp.roundToInt()} dp",
                isExpanded = isPaddingExp,
                onClick = { toggleSec("inside_padding") }
            )

            AnimatedVisibility(visible = isPaddingExp) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {

            // Inside Icon Size slider
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Inside Icon Size",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = scheme.onSurface
                    )
                    Text(
                        text = "${effectiveIconSizeDp.roundToInt()} dp",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = scheme.primary
                    )
                }
                Slider(
                    value = effectiveIconSizeDp,
                    onValueChange = { raw ->
                        val snapped = raw.roundToInt().toFloat()
                            .coerceIn(TileInsideStyle.MIN_ICON_SIZE_DP, TileInsideStyle.MAX_ICON_SIZE_DP)
                        emitUpdated(
                            base.copy(
                                iconSizeDp = if (kotlin.math.abs(snapped - globalIconSizeDp) < 0.05f) null else snapped
                            )
                        )
                    },
                    valueRange = TileInsideStyle.MIN_ICON_SIZE_DP..TileInsideStyle.MAX_ICON_SIZE_DP,
                    colors = SliderDefaults.colors(
                        thumbColor = scheme.primary,
                        activeTrackColor = scheme.primary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("per_tile_inside_icon_size_slider")
                )
            }

            // Inside Label Size slider
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Inside Label Size",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = scheme.onSurface
                    )
                    val formattedSp = if (kotlin.math.abs(effectiveLabelSizeSp - effectiveLabelSizeSp.roundToInt()) < 0.05f) {
                        "${effectiveLabelSizeSp.roundToInt()} sp"
                    } else {
                        String.format(java.util.Locale.US, "%.1f sp", effectiveLabelSizeSp)
                    }
                    Text(
                        text = formattedSp,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = scheme.primary
                    )
                }
                Slider(
                    value = effectiveLabelSizeSp,
                    onValueChange = { raw ->
                        val snapped = ((raw * 2f).roundToInt() / 2f)
                            .coerceIn(TileInsideStyle.MIN_LABEL_SIZE_SP, TileInsideStyle.MAX_LABEL_SIZE_SP)
                        emitUpdated(
                            base.copy(
                                labelSizeSp = if (kotlin.math.abs(snapped - globalLabelSizeSp) < 0.05f) null else snapped
                            )
                        )
                    },
                    valueRange = TileInsideStyle.MIN_LABEL_SIZE_SP..TileInsideStyle.MAX_LABEL_SIZE_SP,
                    colors = SliderDefaults.colors(
                        thumbColor = scheme.primary,
                        activeTrackColor = scheme.primary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("per_tile_inside_label_size_slider")
                )
            }

            // Icon Offset Padding slider
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Icon Offset Padding",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = scheme.onSurface
                    )
                    Text(
                        text = "${effectiveIconOffsetPaddingDp.roundToInt()} dp",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = scheme.primary
                    )
                }
                Slider(
                    value = effectiveIconOffsetPaddingDp,
                    onValueChange = { raw ->
                        val snapped = raw.roundToInt().toFloat()
                            .coerceIn(TileInsideStyle.MIN_OFFSET_PADDING_DP, TileInsideStyle.MAX_OFFSET_PADDING_DP)
                        emitUpdated(
                            base.copy(
                                iconOffsetPaddingDp = if (kotlin.math.abs(snapped - globalIconOffsetPaddingDp) < 0.05f) null else snapped
                            )
                        )
                    },
                    valueRange = TileInsideStyle.MIN_OFFSET_PADDING_DP..TileInsideStyle.MAX_OFFSET_PADDING_DP,
                    colors = SliderDefaults.colors(
                        thumbColor = scheme.primary,
                        activeTrackColor = scheme.primary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("per_tile_inside_icon_offset_padding_slider")
                )
            }

            // Label Offset Padding slider
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Label Offset Padding",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = scheme.onSurface
                    )
                    Text(
                        text = "${effectiveLabelOffsetPaddingDp.roundToInt()} dp",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = scheme.primary
                    )
                }
                Slider(
                    value = effectiveLabelOffsetPaddingDp,
                    onValueChange = { raw ->
                        val snapped = raw.roundToInt().toFloat()
                            .coerceIn(TileInsideStyle.MIN_OFFSET_PADDING_DP, TileInsideStyle.MAX_OFFSET_PADDING_DP)
                        emitUpdated(
                            base.copy(
                                labelOffsetPaddingDp = if (kotlin.math.abs(snapped - globalLabelOffsetPaddingDp) < 0.05f) null else snapped
                            )
                        )
                    },
                    valueRange = TileInsideStyle.MIN_OFFSET_PADDING_DP..TileInsideStyle.MAX_OFFSET_PADDING_DP,
                    colors = SliderDefaults.colors(
                        thumbColor = scheme.primary,
                        activeTrackColor = scheme.primary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("per_tile_inside_label_offset_padding_slider")
                )
            }
        }
    }
}
}
}
