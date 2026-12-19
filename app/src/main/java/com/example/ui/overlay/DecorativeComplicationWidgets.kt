package com.example.ui.overlay

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Photo
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.PanelPreferences
import com.example.model.LargeTileCustomStyle
import com.example.model.PhotoComplicationConfig
import com.example.model.PhotoComplicationScaleType
import com.example.model.PhotoComplicationShape
import com.example.model.TextComplicationAlignment
import com.example.model.TextComplicationBackgroundMode
import com.example.model.TextComplicationColorMode
import com.example.model.TextNameComplicationConfig
import com.example.system.DecorativeComplicationStorage
import com.example.ui.shape.insideShapeBorder
import com.example.ui.shape.panelTopRim
import com.example.ui.shape.panelTopRimBackground
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.tile.qsTilePressAnimation
import com.example.ui.tile.qsTileRippleEffect
import java.io.File

// =============================================================================
// 1. Image / Photo Multi-Complication Card
// =============================================================================

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PhotoComplicationCard(
    tileId: String,
    config: PhotoComplicationConfig,
    cornerDp: Float,
    accentColor: Color,
    inactiveTrackColor: Color,
    isInteractive: Boolean,
    showInsideLabel: Boolean = true,
    largeTileStyle: LargeTileCustomStyle? = null,
    onCardClick: () -> Unit = {},
    onLongClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current
    val isDark = LocalIsDarkTheme.current
    val compElements = remember(largeTileStyle) {
        resolveComplicationElementsConfig(largeTileStyle, null)
    }
    val palette = rememberComplicationWidgetPalette(
        accentColor = accentColor,
        inactiveTrackColor = inactiveTrackColor,
        largeTileStyle = largeTileStyle,
        isDark = isDark,
        isActive = config.hasImage
    )
    val outerShape = when (config.shape) {
        PhotoComplicationShape.GRID -> RoundedCornerShape(
            cornerDp.coerceIn(0f, PanelPreferences.MAX_TILE_CORNER_DP).dp
        )
        PhotoComplicationShape.PILL_CIRCLE -> RoundedCornerShape(percent = 50)
        PhotoComplicationShape.SHARP -> RoundedCornerShape(0.dp)
    }
    val imageFile = remember(config.imagePath, config.imageVersion) {
        config.imagePath?.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.exists() && it.isFile }
    }
    val hasValidImage = imageFile != null
    val interactionSource = remember { MutableInteractionSource() }

    val clickMod = if (isInteractive) {
        Modifier.combinedClickable(
            interactionSource = interactionSource,
            indication = null,
            onClick = {
                runCatching { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
                onCardClick()
            },
            onLongClick = {
                runCatching { view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS) }
                onLongClick()
            }
        )
    } else {
        Modifier
    }

    BoxWithConstraints(
        modifier = modifier
            .qsTilePressAnimation(interactionSource = interactionSource, enabled = isInteractive)
            .semantics {
                contentDescription = if (hasValidImage) {
                    "Photo complication, ${config.scaleType.label}, ${config.shape.label}"
                } else {
                    "Photo complication, no image selected, tap to pick"
                }
            }
            .panelTopRim(enabled = palette.topRimEnabled && !hasValidImage, shape = outerShape, baseColor = palette.rimBaseColor)
            .clip(outerShape)
            .let { m ->
                if (palette.containerBrush != null) m.background(palette.containerBrush)
                else m.background(palette.containerBg)
            }
            .qsTileRippleEffect(
                interactionSource = interactionSource,
                enabled = isInteractive,
                rippleShape = outerShape,
                rippleColor = if (hasValidImage) Color.White else palette.titleColor
            )
            .then(clickMod)
            .testTag("photo_complication_$tileId"),
        contentAlignment = Alignment.Center
    ) {
        if (imageFile != null) {
            val imageRequest = remember(imageFile.absolutePath, config.imageVersion) {
                ImageRequest.Builder(context)
                    .data(imageFile)
                    .memoryCacheKey("${imageFile.absolutePath}_${config.imageVersion}")
                    .diskCacheKey("${imageFile.absolutePath}_${config.imageVersion}")
                    .crossfade(true)
                    .build()
            }
            AsyncImage(
                model = imageRequest,
                contentDescription = "Selected photo complication",
                contentScale = when (config.scaleType) {
                    PhotoComplicationScaleType.CROP -> ContentScale.Crop
                    PhotoComplicationScaleType.FIT -> ContentScale.Fit
                },
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("photo_complication_image_$tileId")
            )
            if (config.safeTintAlpha > 0.005f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(accentColor.copy(alpha = config.safeTintAlpha))
                )
            }
        } else {
            val compact = minOf(maxWidth, maxHeight) < 68.dp
            val iconScale = compElements.innerScale
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(if (compact) 6.dp else 10.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (compElements.showIcon) {
                    Box(
                        modifier = Modifier
                            .size(((if (compact) 28f else 36f) * iconScale).coerceIn(22f, 44f).dp)
                            .clip(CircleShape)
                            .background(palette.iconContainerBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Photo,
                            contentDescription = null,
                            tint = palette.primaryFill,
                            modifier = Modifier.size(((if (compact) 16f else 20f) * iconScale).coerceIn(13f, 24f).dp)
                        )
                    }
                }
                if (!compact && showInsideLabel && compElements.showTitle) {
                    Text(
                        text = "Pick Photo",
                        fontSize = (11f * iconScale).coerceIn(9.5f, 14f).sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.subtitleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 5.dp)
                    )
                }
            }
        }

        if (config.showBorderOverlay) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .border(
                        width = 1.5.dp,
                        color = if (hasValidImage) {
                            accentColor.copy(alpha = 0.78f)
                        } else {
                            palette.primaryFill.copy(alpha = 0.65f)
                        },
                        shape = outerShape
                    )
            )
        } else if (palette.containerOutlineBrush != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .insideShapeBorder(palette.containerOutlineWidth, palette.containerOutlineBrush, outerShape)
            )
        } else if (palette.containerOutlineColor != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .insideShapeBorder(palette.containerOutlineWidth, palette.containerOutlineColor, outerShape)
            )
        }
    }
}

// =============================================================================
// 2. Text / Name (+ Optional Combined Badge) Multi-Complication Card
// =============================================================================

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TextNameComplicationCard(
    tileId: String,
    config: TextNameComplicationConfig,
    cornerDp: Float,
    accentColor: Color,
    inactiveTrackColor: Color,
    isInteractive: Boolean,
    largeTileStyle: LargeTileCustomStyle? = null,
    onCardClick: () -> Unit = {},
    onLongClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current
    val isDark = LocalIsDarkTheme.current
    val scheme = MaterialTheme.colorScheme
    val compElements = remember(largeTileStyle) {
        resolveComplicationElementsConfig(largeTileStyle, null)
    }
    val palette = rememberComplicationWidgetPalette(
        accentColor = accentColor,
        inactiveTrackColor = inactiveTrackColor,
        largeTileStyle = largeTileStyle,
        isDark = isDark,
        isActive = false
    )
    val outerShape = RoundedCornerShape(
        cornerDp.coerceIn(0f, PanelPreferences.MAX_TILE_CORNER_DP).dp
    )
    val fontFamily = remember(
        config.fontId,
        config.customFontPath,
        config.fontWeight
    ) {
        DecorativeComplicationStorage.resolveFontFamily(config)
    }
    val fontWeight = remember(config.fontWeight) {
        DecorativeComplicationStorage.resolveComposeFontWeight(config.fontWeight)
    }
    val resolvedTextColor = when (config.colorMode) {
        TextComplicationColorMode.DEFAULT_TEXT -> {
            if (config.backgroundMode == TextComplicationBackgroundMode.TRANSPARENT) {
                if (isDark) Color.White else scheme.onSurface
            } else {
                palette.titleColor
            }
        }
        TextComplicationColorMode.MONET_ACCENT -> accentColor
        TextComplicationColorMode.CUSTOM -> Color(config.customColorArgb)
    }
    val textAlign = when (config.alignment) {
        TextComplicationAlignment.START -> TextAlign.Start
        TextComplicationAlignment.CENTER -> TextAlign.Center
        TextComplicationAlignment.END -> TextAlign.End
    }
    val horizontalAlignment = when (config.alignment) {
        TextComplicationAlignment.START -> Alignment.Start
        TextComplicationAlignment.CENTER -> Alignment.CenterHorizontally
        TextComplicationAlignment.END -> Alignment.End
    }
    val horizontalArrangement = when (config.alignment) {
        TextComplicationAlignment.START -> Arrangement.Start
        TextComplicationAlignment.CENTER -> Arrangement.Center
        TextComplicationAlignment.END -> Arrangement.End
    }
    val contentBoxAlignment = when (config.alignment) {
        TextComplicationAlignment.START -> Alignment.CenterStart
        TextComplicationAlignment.CENTER -> Alignment.Center
        TextComplicationAlignment.END -> Alignment.CenterEnd
    }

    val interactionSource = remember { MutableInteractionSource() }
    val clickMod = if (isInteractive) {
        Modifier.combinedClickable(
            interactionSource = interactionSource,
            indication = null,
            onClick = {
                runCatching { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
                onCardClick()
            },
            onLongClick = {
                runCatching { view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS) }
                onLongClick()
            }
        )
    } else {
        Modifier
    }

    val surfaceModifier = when (config.backgroundMode) {
        TextComplicationBackgroundMode.SOLID -> {
            Modifier
                .panelTopRim(enabled = palette.topRimEnabled, shape = outerShape, baseColor = palette.rimBaseColor)
                .let { m ->
                    when {
                        palette.containerOutlineBrush != null ->
                            m.insideShapeBorder(palette.containerOutlineWidth, palette.containerOutlineBrush, outerShape)
                        palette.containerOutlineColor != null ->
                            m.insideShapeBorder(palette.containerOutlineWidth, palette.containerOutlineColor, outerShape)
                        else -> m
                    }
                }
                .clip(outerShape)
                .let { m ->
                    if (palette.containerBrush != null) m.background(palette.containerBrush)
                    else m.background(palette.containerBg)
                }
                .panelTopRimBackground(enabled = palette.topRimEnabled, baseColor = palette.rimBaseColor)
        }
        TextComplicationBackgroundMode.TRANSLUCENT -> {
            Modifier
                .clip(outerShape)
                .background(
                    palette.containerBg.copy(alpha = if (isDark) 0.44f else 0.56f),
                    outerShape
                )
                .border(
                    width = 1.dp,
                    color = (if (isDark) Color.White else Color.Black).copy(alpha = 0.14f),
                    shape = outerShape
                )
        }
        TextComplicationBackgroundMode.TRANSPARENT -> {
            Modifier.clip(outerShape)
        }
    }

    val badgeFile = remember(config.badgeImagePath, config.badgeImageVersion, config.badgeModeEnabled) {
        if (!config.badgeModeEnabled) null
        else config.badgeImagePath?.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.exists() && it.isFile }
    }

    BoxWithConstraints(
        modifier = modifier
            .qsTilePressAnimation(interactionSource = interactionSource, enabled = isInteractive)
            .semantics {
                contentDescription = if (config.badgeModeEnabled) {
                    "Badge complication: ${config.resolvedText}"
                } else {
                    "Text complication: ${config.resolvedText}"
                }
            }
            .then(surfaceModifier)
            .qsTileRippleEffect(
                interactionSource = interactionSource,
                enabled = isInteractive,
                rippleShape = outerShape,
                rippleColor = resolvedTextColor
            )
            .then(clickMod)
            .testTag("text_name_complication_$tileId"),
        contentAlignment = contentBoxAlignment
    ) {
        val compact = minOf(maxWidth, maxHeight) < 64.dp
        val isHorizontalBadge = maxWidth >= maxHeight * 1.15f
        val innerScale = compElements.innerScale
        val rawSp = config.safeFontSizeSp.toFloat() * innerScale
        val effectiveFontSp = if (compact) {
            rawSp.coerceIn(9.5f, 16f)
        } else if (config.badgeModeEnabled && !isHorizontalBadge && maxHeight < 105.dp) {
            rawSp.coerceIn(10f, 18f)
        } else {
            rawSp.coerceIn(10f, 44f)
        }
        val effectiveMaxLines = when {
            compact -> 2
            maxHeight >= 150.dp -> 4
            maxHeight >= 95.dp -> 3
            else -> 2
        }
        val padH = if (compact) 6.dp else 12.dp
        val padV = if (compact) 4.dp else 8.dp

        val styledText: @Composable (Modifier) -> Unit = { textMod ->
            Text(
                text = config.resolvedText,
                fontFamily = fontFamily,
                fontWeight = fontWeight,
                fontSize = effectiveFontSp.sp,
                lineHeight = (effectiveFontSp * 1.18f).sp,
                color = resolvedTextColor,
                textAlign = textAlign,
                maxLines = effectiveMaxLines,
                overflow = TextOverflow.Ellipsis,
                style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false)),
                modifier = textMod.testTag("text_name_value_$tileId")
            )
        }

        if (config.badgeModeEnabled) {
            val avatarSize = if (isHorizontalBadge) {
                (maxHeight * 0.62f).coerceIn(26.dp, 54.dp)
            } else {
                (minOf(maxWidth, maxHeight) * 0.44f).coerceIn(24.dp, 56.dp)
            }
            val avatarContent: @Composable () -> Unit = {
                Box(
                    modifier = Modifier
                        .size(avatarSize)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.18f))
                        .border(1.dp, accentColor.copy(alpha = 0.45f), CircleShape)
                        .testTag("text_name_badge_avatar_$tileId"),
                    contentAlignment = Alignment.Center
                ) {
                    if (badgeFile != null) {
                        val req = remember(badgeFile.absolutePath, config.badgeImageVersion) {
                            ImageRequest.Builder(context)
                                .data(badgeFile)
                                .memoryCacheKey("${badgeFile.absolutePath}_${config.badgeImageVersion}")
                                .diskCacheKey("${badgeFile.absolutePath}_${config.badgeImageVersion}")
                                .crossfade(true)
                                .build()
                        }
                        AsyncImage(
                            model = req,
                            contentDescription = "Badge avatar",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size((avatarSize.value * 0.56f).dp)
                        )
                    }
                }
            }

            if (isHorizontalBadge) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = padH, vertical = padV)
                        .testTag("text_name_badge_row_$tileId"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 10.dp)
                ) {
                    avatarContent()
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = contentBoxAlignment
                    ) {
                        styledText(Modifier.fillMaxWidth())
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = padH, vertical = padV)
                        .testTag("text_name_badge_col_$tileId"),
                    verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp, Alignment.CenterVertically),
                    horizontalAlignment = horizontalAlignment
                ) {
                    avatarContent()
                    styledText(Modifier.fillMaxWidth())
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = padH, vertical = padV),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = horizontalArrangement
            ) {
                styledText(Modifier.fillMaxWidth())
            }
        }
    }
}
