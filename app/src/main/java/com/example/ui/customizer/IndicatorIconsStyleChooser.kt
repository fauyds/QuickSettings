package com.example.ui.customizer

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.example.ui.overlay.HeaderActiveIndicators
import com.example.ui.overlay.HeaderStatusIndicatorIcons
import com.example.ui.theme.ExpressiveMotion
import com.example.ui.theme.ExpressiveTheme
import com.example.ui.theme.animateExpressiveFourCornerShape
import com.example.ui.theme.rememberExpressivePressProgress

@Composable
internal fun IndicatorIconsStyleChooser(
    selectedStyle: IndicatorIconsStyle,
    onSelectStyle: (IndicatorIconsStyle) -> Unit,
    itemTagPrefix: String,
    modifier: Modifier = Modifier
) {
    val rows = remember { IndicatorIconsStyle.entries.chunked(2) }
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
                        targetValue = if (isSelected) {
                            ExpressiveTheme.colors.selectorSelected
                        } else {
                            ExpressiveTheme.colors.nestedElementSurface
                        },
                        animationSpec = ExpressiveMotion.effectsFast(),
                        label = "indicator_style_bg_${style.id}"
                    )

                    Surface(
                        onClick = { onSelectStyle(style) },
                        shape = tileShape,
                        color = tileColor,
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
                            val previewTint = if (isSelected) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
                            val previewAccent = if (isSelected) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.primary
                            }
                            val previewOnAccent = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onPrimary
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
                                    backgroundEnabledOverride = false
                                )
                            }

                            Text(
                                text = style.label,
                                fontSize = 11.5.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.92f)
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
