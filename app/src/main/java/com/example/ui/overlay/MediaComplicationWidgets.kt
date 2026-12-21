package com.example.ui.overlay

import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.PanelPreferences
import com.example.model.LargeTileCustomStyle
import com.example.model.LargeTileStylePreset
import com.example.model.Media4x1Config
import com.example.model.MediaState
import com.example.model.QsTileModel
import com.example.ui.shape.insideShapeBorder
import com.example.ui.shape.panelTopRim
import com.example.ui.shape.panelTopRimBackground
import com.example.ui.theme.LocalIsDarkTheme
import kotlinx.coroutines.launch

/**
 * Shared artwork thumbnail for Media Complication widgets (4x1 and 2x2).
 */
@Composable
internal fun MediaComplicationArtwork(
    mediaState: MediaState,
    accentColor: Color,
    isDark: Boolean,
    cornerDp: Dp,
    size: Dp,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val artShape = RoundedCornerShape(cornerDp)
    val bitmap = mediaState.artworkBitmap
    val imageBitmap = remember(bitmap) { bitmap?.asImageBitmap() }

    Box(
        modifier = modifier
            .size(size)
            .clip(artShape)
            .background(accentColor.copy(alpha = if (isDark) 0.24f else 0.16f))
            .then(
                if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        if (imageBitmap != null) {
            Image(
                bitmap = imageBitmap,
                contentDescription = mediaState.title.ifBlank { "Media artwork" },
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = Icons.Default.MusicNote,
                contentDescription = "Media artwork",
                tint = accentColor,
                modifier = Modifier.size(size * 0.52f)
            )
        }
    }
}

/**
 * Resolves container palette for 4x1 and 2x2 Media Complication tiles in harmony with LargeTileCustomStyle.
 */
internal data class MediaWidgetPalette(
    val accent: Color,
    val onAccent: Color,
    val containerBg: Color,
    val containerBrush: Brush?,
    val outlineColor: Color?,
    val outlineBrush: Brush?,
    val outlineWidth: Dp,
    val topRimEnabled: Boolean,
    val rimBaseColor: Color,
    val titleColor: Color,
    val subtitleColor: Color,
    val secondaryBtnBg: Color,
    val secondaryBtnFg: Color,
    val trackBg: Color
)

@Composable
internal fun rememberMediaWidgetPalette(
    largeTileStyle: LargeTileCustomStyle?,
    accentColor: Color,
    inactiveTrackColor: Color,
    isDark: Boolean
): MediaWidgetPalette {
    val scheme = MaterialTheme.colorScheme
    val mediaScope = currentEffectiveTileStylingScope()
    val mediaQqsGlobal by PanelPreferences.qqsGlobalTileSettings.collectAsState()
    val mediaLandscapeLayout by PanelPreferences.qsLandscapeLayout.collectAsState()
    val qsTileOutlineEnabled by PanelPreferences.tileOutlineEnabled.collectAsState()
    val qsTileOutlineThicknessDp by PanelPreferences.tileOutlineThicknessDp.collectAsState()
    val qsShowQsTileGradient by PanelPreferences.showQsTileGradient.collectAsState()
    val qsEnableTileTopRim by PanelPreferences.enableTileTopRim.collectAsState()
    val tileOutlineEnabled = when (mediaScope) {
        TileStylingScope.QQS -> mediaQqsGlobal.tileOutlineEnabled
        TileStylingScope.LANDSCAPE_QS -> mediaLandscapeLayout.globalSettings.tileOutlineEnabled
        TileStylingScope.PORTRAIT_QS -> qsTileOutlineEnabled
    }
    val tileOutlineThicknessDp = when (mediaScope) {
        TileStylingScope.QQS -> mediaQqsGlobal.tileOutlineThicknessDp
        TileStylingScope.LANDSCAPE_QS -> mediaLandscapeLayout.globalSettings.tileOutlineThicknessDp
        TileStylingScope.PORTRAIT_QS -> qsTileOutlineThicknessDp
    }
    val showQsTileGradient = when (mediaScope) {
        TileStylingScope.QQS -> mediaQqsGlobal.showTileGradient
        TileStylingScope.LANDSCAPE_QS -> mediaLandscapeLayout.globalSettings.showTileGradient
        TileStylingScope.PORTRAIT_QS -> qsShowQsTileGradient
    }
    val enableTileTopRim = when (mediaScope) {
        TileStylingScope.QQS -> mediaQqsGlobal.enableTileTopRim
        TileStylingScope.LANDSCAPE_QS -> mediaLandscapeLayout.globalSettings.enableTileTopRim
        TileStylingScope.PORTRAIT_QS -> qsEnableTileTopRim
    }

    val preset = largeTileStyle?.preset ?: LargeTileStylePreset.DEFAULT
    val isEffectiveOutline = tileOutlineEnabled || preset == LargeTileStylePreset.OUTLINE
    val useAnyGradient = showQsTileGradient || preset == LargeTileStylePreset.GRADIENT
    val effectiveTopRim = (largeTileStyle?.topRimOverride ?: enableTileTopRim) && !isEffectiveOutline

    val accent = remember(largeTileStyle, accentColor, scheme, isDark) {
        when {
            largeTileStyle?.customAccentArgb != null -> Color(largeTileStyle.customAccentArgb)
            largeTileStyle?.preset == LargeTileStylePreset.SECONDARY -> scheme.secondary
            largeTileStyle?.preset == LargeTileStylePreset.TERTIARY -> scheme.tertiary
            largeTileStyle?.preset == LargeTileStylePreset.CONTRAST ->
                if (isDark) Color(0xFFF3F4F6) else Color(0xFF18181B)
            else -> accentColor
        }
    }
    val onAccent = remember(accent) {
        com.example.ui.theme.resolveOnTileAccentColor(accent)
    }
    val isContrast = preset == LargeTileStylePreset.CONTRAST
    val isSolidGradient = !isEffectiveOutline && useAnyGradient

    val containerBg = when {
        isEffectiveOutline -> Color.Transparent
        isSolidGradient -> Color.Transparent
        preset == LargeTileStylePreset.TONAL -> accent.copy(alpha = if (isDark) 0.24f else 0.14f)
        preset == LargeTileStylePreset.GLASS -> accent.copy(alpha = 0.18f)
        preset == LargeTileStylePreset.CONTRAST -> if (isDark) Color(0xFF18181B) else Color(0xFFF4F4F5)
        else -> inactiveTrackColor
    }
    val containerBrush = if (isSolidGradient) {
        Brush.linearGradient(listOf(accent, scheme.tertiary))
    } else null

    val outlineBrush = if (isEffectiveOutline && useAnyGradient) {
        Brush.linearGradient(listOf(accent, scheme.tertiary))
    } else null
    val outlineColor = if (outlineBrush != null) {
        null
    } else if (isEffectiveOutline) {
        accent.copy(alpha = 0.85f)
    } else {
        when (preset) {
            LargeTileStylePreset.GLASS -> (if (isDark) Color.White else Color.Black).copy(alpha = 0.24f)
            LargeTileStylePreset.TONAL -> accent.copy(alpha = 0.28f)
            else -> null
        }
    }
    val outlineWidth = when {
        tileOutlineEnabled -> tileOutlineThicknessDp.coerceIn(0.5f, 6.0f).dp
        preset == LargeTileStylePreset.OUTLINE -> 1.5.dp
        else -> 1.dp
    }
    val rimBaseColor = when {
        isEffectiveOutline -> Color.Transparent
        isSolidGradient -> accent
        else -> containerBg
    }

    val avgGradLuminance = (accent.luminance() + scheme.tertiary.luminance()) * 0.5f
    val onGradientFg = if (avgGradLuminance > 0.33f) Color(0xFF101318) else Color.White
    val onGradientBtnContent = if (onGradientFg == Color.White) {
        if (!com.example.ui.theme.isLightTileAccentColor(accent)) accent else Color(0xFF101318)
    } else {
        Color.White
    }

    val effectiveAccent = if (isSolidGradient) onGradientFg else accent
    val effectiveOnAccent = if (isSolidGradient) onGradientBtnContent else onAccent
    val titleColor = when {
        isSolidGradient -> onGradientFg
        isContrast -> if (isDark) Color.White else Color(0xFF111827)
        isDark -> Color.White
        else -> Color(0xFF111827)
    }
    val subtitleColor = titleColor.copy(alpha = if (isSolidGradient) 0.82f else 0.68f)
    val secondaryBtnBg = if (isSolidGradient) {
        onGradientFg.copy(alpha = 0.20f)
    } else if (isDark) {
        Color.White.copy(alpha = 0.11f)
    } else {
        Color.Black.copy(alpha = 0.07f)
    }
    val secondaryBtnFg = titleColor
    val trackBg = if (isSolidGradient) {
        onGradientFg.copy(alpha = 0.28f)
    } else if (isDark) {
        Color.White.copy(alpha = 0.16f)
    } else {
        Color.Black.copy(alpha = 0.12f)
    }

    return MediaWidgetPalette(
        accent = effectiveAccent,
        onAccent = effectiveOnAccent,
        containerBg = containerBg,
        containerBrush = containerBrush,
        outlineColor = outlineColor,
        outlineBrush = outlineBrush,
        outlineWidth = outlineWidth,
        topRimEnabled = effectiveTopRim,
        rimBaseColor = rimBaseColor,
        titleColor = titleColor,
        subtitleColor = subtitleColor,
        secondaryBtnBg = secondaryBtnBg,
        secondaryBtnFg = secondaryBtnFg,
        trackBg = trackBg
    )
}

/**
 * 4x1 Media Complication Widget:
 * - Left side: Media artwork (can be hidden via [Media4x1Config.hideArtwork])
 * - Center: Interactive seekable media progress bar (with compact title & time)
 * - Right side: Configurable buttons — Prev ([Media4x1Config.showPrevButton]), Play/Pause ([Media4x1Config.showPlayPauseButton]), and Next ([Media4x1Config.showNextButton])
 */
@Composable
fun Media4x1ComplicationTile(
    mediaState: MediaState,
    config: Media4x1Config,
    cornerDp: Float,
    accentColor: Color,
    inactiveTrackColor: Color,
    isInteractive: Boolean,
    largeTileStyle: LargeTileCustomStyle? = null,
    onPlayPauseClick: () -> Unit,
    onPreviousClick: () -> Unit,
    onNextClick: () -> Unit = {},
    onSeek: (Float) -> Unit,
    onOpenAppClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val isDark = LocalIsDarkTheme.current
    val palette = rememberMediaWidgetPalette(largeTileStyle, accentColor, inactiveTrackColor, isDark)

    val effectiveCorner = cornerDp.coerceIn(10f, 36f)
    val outerShape = RoundedCornerShape(effectiveCorner.dp)
    val artCorner = (effectiveCorner - 6f).coerceIn(8f, 16.dp.value).dp

    var isScrubbing by remember { mutableStateOf(false) }
    var scrubFraction by remember { mutableFloatStateOf(mediaState.progress.coerceIn(0f, 1f)) }
    val targetProgress = if (isScrubbing) scrubFraction else mediaState.progress.coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = if (isScrubbing) tween(0) else tween(220),
        label = "media4x1Progress"
    )
    val currentOnSeek by rememberUpdatedState(onSeek)

    val displayTitle = mediaState.title.ifBlank { "No Media" }

    Box(
        modifier = modifier
            .panelTopRim(enabled = palette.topRimEnabled, shape = outerShape, baseColor = palette.rimBaseColor)
            .let { m ->
                when {
                    palette.outlineBrush != null ->
                        m.insideShapeBorder(palette.outlineWidth, palette.outlineBrush, outerShape)
                    palette.outlineColor != null ->
                        m.insideShapeBorder(palette.outlineWidth, palette.outlineColor, outerShape)
                    else -> m
                }
            }
            .clip(outerShape)
            .let { m ->
                if (palette.containerBrush != null) m.background(palette.containerBrush)
                else m.background(palette.containerBg)
            }
            .panelTopRimBackground(enabled = palette.topRimEnabled, baseColor = palette.rimBaseColor)
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .testTag("media_4x1_complication_tile"),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Left side: Media artwork (toggleable)
            if (!config.hideArtwork) {
                MediaComplicationArtwork(
                    mediaState = mediaState,
                    accentColor = palette.accent,
                    isDark = isDark,
                    cornerDp = artCorner,
                    size = 38.dp,
                    onClick = if (isInteractive) onOpenAppClick else null,
                    modifier = Modifier.testTag("media_4x1_artwork")
                )
            }

            // Center: Interactive progress bar + compact track metadata
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.Center
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = displayTitle,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.titleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 6.dp),
                        style = TextStyle(
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        )
                    )
                    if (mediaState.totalDurationMs > 0L) {
                        val shownPosMs = (targetProgress * mediaState.totalDurationMs).toLong()
                        Text(
                            text = "${MediaState.formatDuration(shownPosMs)} / ${mediaState.formattedTotalTime}",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Medium,
                            color = palette.subtitleColor,
                            maxLines = 1,
                            style = TextStyle(
                                fontFeatureSettings = "tnum",
                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Interactive Seekable Progress Bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(16.dp)
                        .then(
                            if (isInteractive) {
                                Modifier.pointerInput(Unit) {
                                    awaitEachGesture {
                                        val down = awaitFirstDown(requireUnconsumed = false)
                                        val width = size.width.toFloat().coerceAtLeast(1f)
                                        val startFrac = (down.position.x / width).coerceIn(0f, 1f)
                                        isScrubbing = true
                                        scrubFraction = startFrac
                                        runCatching {
                                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        }
                                        var lastFrac = startFrac
                                        while (true) {
                                            val event = awaitPointerEvent()
                                            val change = event.changes.firstOrNull() ?: break
                                            if (!change.pressed) {
                                                change.consume()
                                                break
                                            }
                                            change.consume()
                                            val nextFrac = (change.position.x / width).coerceIn(0f, 1f)
                                            scrubFraction = nextFrac
                                            lastFrac = nextFrac
                                        }
                                        isScrubbing = false
                                        currentOnSeek(lastFrac)
                                    }
                                }
                            } else Modifier
                        )
                        .testTag("media_4x1_progress_bar"),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(14.dp)
                    ) {
                        val trackHeight = 6.dp.toPx()
                        val trackY = (size.height - trackHeight) / 2f
                        val radius = CornerRadius(trackHeight / 2f, trackHeight / 2f)

                        // Inactive track
                        drawRoundRect(
                            color = palette.trackBg,
                            topLeft = Offset(0f, trackY),
                            size = Size(size.width, trackHeight),
                            cornerRadius = radius
                        )

                        // Active filled progress
                        val fillWidth = (size.width * animatedProgress).coerceIn(trackHeight, size.width)
                        if (animatedProgress > 0.005f) {
                            drawRoundRect(
                                color = palette.accent,
                                topLeft = Offset(0f, trackY),
                                size = Size(fillWidth, trackHeight),
                                cornerRadius = radius
                            )
                        }

                        // Crisp pill thumb
                        val thumbWidth = 4.dp.toPx()
                        val thumbHeight = 13.dp.toPx()
                        val thumbX = (size.width * animatedProgress)
                            .coerceIn(thumbWidth / 2f, size.width - thumbWidth / 2f)
                        drawRoundRect(
                            color = palette.accent,
                            topLeft = Offset(thumbX - thumbWidth / 2f, (size.height - thumbHeight) / 2f),
                            size = Size(thumbWidth, thumbHeight),
                            cornerRadius = CornerRadius(thumbWidth / 2f, thumbWidth / 2f)
                        )
                    }
                }
            }

            // Right side: Configurable Prev, Play/Pause & Next buttons
            if (config.showPrevButton || config.showPlayPauseButton || config.showNextButton) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (config.showPrevButton) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(palette.secondaryBtnBg)
                                .then(
                                    if (isInteractive) {
                                        Modifier.clickable {
                                            runCatching {
                                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                            }
                                            onPreviousClick()
                                        }
                                    } else Modifier
                                )
                                .testTag("media_4x1_prev_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.SkipPrevious,
                                contentDescription = "Previous track",
                                tint = palette.secondaryBtnFg,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    if (config.showPlayPauseButton) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(palette.accent)
                                .then(
                                    if (isInteractive) {
                                        Modifier.clickable {
                                            runCatching {
                                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                            }
                                            onPlayPauseClick()
                                        }
                                    } else Modifier
                                )
                                .testTag("media_4x1_play_pause_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (mediaState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (mediaState.isPlaying) "Pause" else "Play",
                                tint = palette.onAccent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    if (config.showNextButton) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(palette.secondaryBtnBg)
                                .then(
                                    if (isInteractive) {
                                        Modifier.clickable {
                                            runCatching {
                                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                            }
                                            onNextClick()
                                        }
                                    } else Modifier
                                )
                                .testTag("media_4x1_next_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.SkipNext,
                                contentDescription = "Next track",
                                tint = palette.secondaryBtnFg,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * 2x2 Media Complication Widget:
 * - Top-left: Media artwork
 * - Alongside artwork: Song name & artist
 * - Bottom: Prev, Play/Pause, Next buttons
 */
@Composable
fun Media2x2ComplicationTile(
    mediaState: MediaState,
    cornerDp: Float,
    accentColor: Color,
    inactiveTrackColor: Color,
    isInteractive: Boolean,
    largeTileStyle: LargeTileCustomStyle? = null,
    onPlayPauseClick: () -> Unit,
    onPreviousClick: () -> Unit,
    onNextClick: () -> Unit,
    onOpenAppClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val isDark = LocalIsDarkTheme.current
    val palette = rememberMediaWidgetPalette(largeTileStyle, accentColor, inactiveTrackColor, isDark)

    val effectiveCorner = cornerDp.coerceIn(12f, 36f)
    val outerShape = RoundedCornerShape(effectiveCorner.dp)
    val innerCorner = (effectiveCorner - 8f).coerceIn(10f, 20f).dp
    val innerShape = RoundedCornerShape(innerCorner)

    val animatedProgress by animateFloatAsState(
        targetValue = mediaState.progress.coerceIn(0f, 1f),
        animationSpec = tween(220),
        label = "media2x2Progress"
    )
    val displayTitle = mediaState.title.ifBlank { "No Media" }
    val displayArtist = mediaState.artist.ifBlank { mediaState.appName.ifBlank { "Not playing" } }

    Box(
        modifier = modifier
            .panelTopRim(enabled = palette.topRimEnabled, shape = outerShape, baseColor = palette.rimBaseColor)
            .let { m ->
                when {
                    palette.outlineBrush != null ->
                        m.insideShapeBorder(palette.outlineWidth, palette.outlineBrush, outerShape)
                    palette.outlineColor != null ->
                        m.insideShapeBorder(palette.outlineWidth, palette.outlineColor, outerShape)
                    else -> m
                }
            }
            .clip(outerShape)
            .let { m ->
                if (palette.containerBrush != null) m.background(palette.containerBrush)
                else m.background(palette.containerBg)
            }
            .panelTopRimBackground(enabled = palette.topRimEnabled, baseColor = palette.rimBaseColor)
            .padding(10.dp)
            .testTag("media_2x2_complication_tile")
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top section: top-left artwork + alongside song name & artist
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .then(
                        if (isInteractive) Modifier.clickable(onClick = onOpenAppClick) else Modifier
                    ),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MediaComplicationArtwork(
                    mediaState = mediaState,
                    accentColor = palette.accent,
                    isDark = isDark,
                    cornerDp = 12.dp,
                    size = 48.dp,
                    modifier = Modifier.testTag("media_2x2_artwork")
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(top = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = displayTitle,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.titleColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        lineHeight = 14.sp,
                        style = TextStyle(
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        )
                    )
                    Text(
                        text = displayArtist,
                        fontSize = 10.sp,
                        lineHeight = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = palette.subtitleColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        style = TextStyle(
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        )
                    )
                }
            }

            // Subtle progress hairline between top info and bottom transport buttons
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp)
                    .height(3.dp)
                    .clip(CircleShape)
                    .background(palette.trackBg)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(animatedProgress.coerceIn(0f, 1f))
                        .clip(CircleShape)
                        .background(palette.accent)
                )
            }

            // Bottom section: Prev, Play/Pause, Next buttons
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(36.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Prev
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(innerShape)
                        .background(palette.secondaryBtnBg)
                        .then(
                            if (isInteractive) {
                                Modifier.clickable {
                                    runCatching {
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    }
                                    onPreviousClick()
                                }
                            } else Modifier
                        )
                        .testTag("media_2x2_prev_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.SkipPrevious,
                        contentDescription = "Previous track",
                        tint = palette.secondaryBtnFg,
                        modifier = Modifier.size(20.dp)
                    )
                }

                // Play / Pause
                Box(
                    modifier = Modifier
                        .weight(1.15f)
                        .fillMaxHeight()
                        .clip(innerShape)
                        .background(palette.accent)
                        .then(
                            if (isInteractive) {
                                Modifier.clickable {
                                    runCatching {
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    }
                                    onPlayPauseClick()
                                }
                            } else Modifier
                        )
                        .testTag("media_2x2_play_pause_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (mediaState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (mediaState.isPlaying) "Pause" else "Play",
                        tint = palette.onAccent,
                        modifier = Modifier.size(22.dp)
                    )
                }

                // Next
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(innerShape)
                        .background(palette.secondaryBtnBg)
                        .then(
                            if (isInteractive) {
                                Modifier.clickable {
                                    runCatching {
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    }
                                    onNextClick()
                                }
                            } else Modifier
                        )
                        .testTag("media_2x2_next_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.SkipNext,
                        contentDescription = "Next track",
                        tint = palette.secondaryBtnFg,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
internal fun rememberShowMediaOutsideLabel(tileId: String): Boolean {
    val scope = currentEffectiveTileStylingScope()
    val useQqsStyling = scope == TileStylingScope.QQS
    if (LocalForceHideTileOutsideLabels.current || useQqsStyling) return false
    val isLandscapeQs = scope == TileStylingScope.LANDSCAPE_QS
    val experimentalAdvancedEditMode by PanelPreferences.experimentalAdvancedEditMode.collectAsState()
    val qsLandscapeLayout by PanelPreferences.qsLandscapeLayout.collectAsState()
    val portraitInsideStyles by PanelPreferences.tileInsideStyles.collectAsState()
    val tileInsideStyles = if (isLandscapeQs) qsLandscapeLayout.tileInsideStyles else portraitInsideStyles
    val perTileInside = if (experimentalAdvancedEditMode) {
        tileInsideStyles[tileId]?.takeIf { !it.isDefault }
    } else {
        null
    }
    val qsDisableLabelsInExpanded by PanelPreferences.disableLabelsInExpanded.collectAsState()
    val qsTileLabelsInside by PanelPreferences.tileLabelsInside.collectAsState()
    val disableLabelsInExpanded = if (isLandscapeQs) qsLandscapeLayout.globalSettings.hideLabels else qsDisableLabelsInExpanded
    val tileLabelsInside = if (isLandscapeQs) qsLandscapeLayout.globalSettings.labelsInside else qsTileLabelsInside

    val effectiveHideLabels = perTileInside?.hideLabel ?: disableLabelsInExpanded
    val effectiveLabelsInside = if (experimentalAdvancedEditMode) {
        perTileInside?.labelsInside ?: tileLabelsInside
    } else {
        false
    }
    return !effectiveHideLabels && !effectiveLabelsInside
}

@Composable
internal fun rememberShowMediaOutsideSubtitle(tileId: String, subtitle: String): Boolean {
    if (subtitle.isBlank()) return false
    val scope = currentEffectiveTileStylingScope()
    val useQqsStyling = scope == TileStylingScope.QQS
    if (LocalForceHideTileOutsideLabels.current || useQqsStyling) return false
    val isLandscapeQs = scope == TileStylingScope.LANDSCAPE_QS
    val experimentalAdvancedEditMode by PanelPreferences.experimentalAdvancedEditMode.collectAsState()
    val qsLandscapeLayout by PanelPreferences.qsLandscapeLayout.collectAsState()
    val portraitInsideStyles by PanelPreferences.tileInsideStyles.collectAsState()
    val tileInsideStyles = if (isLandscapeQs) qsLandscapeLayout.tileInsideStyles else portraitInsideStyles
    val allowInsideStyle = experimentalAdvancedEditMode || isLandscapeQs
    val perTileInside = if (allowInsideStyle) {
        tileInsideStyles[tileId]?.takeIf { !it.isDefault }
    } else {
        null
    }
    val qsDisableLabelsInExpanded by PanelPreferences.disableLabelsInExpanded.collectAsState()
    val qsHideTileSubtitles by PanelPreferences.hideTileSubtitles.collectAsState()
    val qsTileSubtitlesInside by PanelPreferences.tileSubtitlesInside.collectAsState()
    val disableLabelsInExpanded = if (isLandscapeQs) qsLandscapeLayout.globalSettings.hideLabels else qsDisableLabelsInExpanded
    val hideTileSubtitles = if (isLandscapeQs) qsLandscapeLayout.globalSettings.hideSubtitles else qsHideTileSubtitles
    val tileSubtitlesInside = if (isLandscapeQs) qsLandscapeLayout.globalSettings.subtitlesInside else qsTileSubtitlesInside

    val effectiveHideLabels = perTileInside?.hideLabel ?: disableLabelsInExpanded
    val effectiveHideSubtitles = effectiveHideLabels || (
        if (allowInsideStyle) {
            perTileInside?.hideSubtitle ?: hideTileSubtitles
        } else {
            false
        }
    )
    val effectiveSubtitlesInside = if (allowInsideStyle) {
        perTileInside?.subtitlesInside ?: tileSubtitlesInside
    } else {
        false
    }
    return !effectiveHideLabels && !effectiveHideSubtitles && !effectiveSubtitlesInside
}

internal fun resolveMediaOutsideSubtitleText(tile: QsTileModel, mediaState: MediaState): String {
    return tile.subtitle.takeIf { it.isNotBlank() }
        ?: mediaState.artist.takeIf { it.isNotBlank() }
        ?: if (mediaState.isPlaying) "Playing" else "Paused"
}

@Composable
internal fun MediaComplicationOutsideLabel(
    label: String,
    accentColor: Color,
    subtitle: String = "",
    showLabel: Boolean = true,
    showSubtitle: Boolean = false
) {
    if (!showLabel && !showSubtitle) return
    val isDark = LocalIsDarkTheme.current
    val qsTileLabelFontSize by PanelPreferences.qsTileLabelFontSize.collectAsState()
    val qsTileSubtitleFontSize by PanelPreferences.qsTileSubtitleFontSize.collectAsState()
    val isAndroidOreoStyle by PanelPreferences.isAndroidOreoStyle.collectAsState()
    val isAndroidMarshmallowStyle by PanelPreferences.isAndroidMarshmallowStyle.collectAsState()
    val tileLabelColor = when {
        isAndroidOreoStyle -> accentColor
        else -> if (isDark) Color(0xFFCCCCCC) else Color(0xFF333333)
    }
    val tileSubtitleColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
    Spacer(modifier = Modifier.height(4.dp))
    if (showLabel) {
        Text(
            text = label.ifBlank { "Media" },
            fontSize = qsTileLabelFontSize.sp,
            lineHeight = (qsTileLabelFontSize * 1.16f).sp,
            fontWeight = FontWeight.Bold,
            color = tileLabelColor,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.testTag("media_outside_label"),
            style = TextStyle(
                platformStyle = PlatformTextStyle(includeFontPadding = false)
            )
        )
    }
    if (showSubtitle && subtitle.isNotBlank()) {
        val subtitleOffset = if (isAndroidMarshmallowStyle) 1.dp else 0.dp
        Text(
            text = subtitle,
            fontSize = qsTileSubtitleFontSize.sp,
            lineHeight = (qsTileSubtitleFontSize * 1.16f).sp,
            color = tileSubtitleColor,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .padding(horizontal = 2.dp)
                .offset(y = subtitleOffset)
                .testTag("media_outside_subtitle"),
            style = TextStyle(
                platformStyle = PlatformTextStyle(includeFontPadding = false)
            )
        )
    }
}

/**
 * Grid-cell wrapper for the 4x1 Media Complication widget, including its tile label below the tile.
 */
@Composable
fun Media4x1ComplicationCell(
    tile: QsTileModel,
    mediaState: MediaState,
    config: Media4x1Config,
    cornerDp: Float,
    accentColor: Color,
    inactiveTrackColor: Color,
    isInteractive: Boolean,
    largeTileStyle: LargeTileCustomStyle? = null,
    tileWidth: Dp,
    tileHeight: Dp,
    shapeWidth: Dp,
    shapeHeight: Dp,
    onPlayPauseClick: () -> Unit,
    onPreviousClick: () -> Unit,
    onNextClick: () -> Unit = {},
    onSeek: (Float) -> Unit,
    onOpenAppClick: () -> Unit = {},
    sessions: List<MediaState> = emptyList(),
    selectedSessionIndex: Int = 0,
    onSelectSession: (Int) -> Unit = {},
    onFavoriteClick: () -> Unit = {},
    onRepeatClick: () -> Unit = {},
    onShuffleClick: () -> Unit = {},
    onOutputDeviceClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val longStyle = resolveMediaLongComplicationStyle(largeTileStyle)
    if (longStyle != com.example.model.MediaLongComplicationStyle.DEFAULT) {
        MediaLongStyledComplicationCell(
            tile = tile,
            style = longStyle,
            mediaState = mediaState,
            sessions = sessions,
            selectedSessionIndex = selectedSessionIndex,
            cornerDp = cornerDp,
            accentColor = accentColor,
            inactiveTrackColor = inactiveTrackColor,
            isInteractive = isInteractive,
            largeTileStyle = largeTileStyle,
            tileWidth = tileWidth,
            tileHeight = tileHeight,
            shapeWidth = shapeWidth,
            shapeHeight = shapeHeight,
            onSelectSession = onSelectSession,
            onPlayPauseClick = onPlayPauseClick,
            onPreviousClick = onPreviousClick,
            onNextClick = onNextClick,
            onFavoriteClick = onFavoriteClick,
            onRepeatClick = onRepeatClick,
            onShuffleClick = onShuffleClick,
            onSeek = onSeek,
            onOutputDeviceClick = onOutputDeviceClick,
            onCardClick = onOpenAppClick,
            modifier = modifier
        )
        return
    }
    val showOutsideLabel = rememberShowMediaOutsideLabel(tile.id)
    val outsideSubtitle = resolveMediaOutsideSubtitleText(tile, mediaState)
    val showOutsideSubtitle = rememberShowMediaOutsideSubtitle(tile.id, outsideSubtitle)
    val showAnyOutsideText = showOutsideLabel || showOutsideSubtitle
    val fontScale = LocalDensity.current.fontScale
    val qsTileLabelFontSize by PanelPreferences.qsTileLabelFontSize.collectAsState()
    val qsTileSubtitleFontSize by PanelPreferences.qsTileSubtitleFontSize.collectAsState()
    val isAndroidMarshmallowStyle by PanelPreferences.isAndroidMarshmallowStyle.collectAsState()
    val labelReserveDp = computeComplicationOutsideLabelReserveDp(
        labelFontSizeSp = qsTileLabelFontSize,
        subtitleFontSizeSp = qsTileSubtitleFontSize,
        showOutsideLabel = showOutsideLabel,
        showOutsideSubtitle = showOutsideSubtitle,
        fontScale = fontScale,
        hasExtraMarshmallowOffset = isAndroidMarshmallowStyle
    )
    val (resolvedShapeWidth, resolvedShapeHeight) = resolveComplicationCellShapeDimensions(
        tileWidth = tileWidth,
        tileHeight = tileHeight,
        shapeWidth = shapeWidth,
        shapeHeight = shapeHeight,
        showOutsideLabel = showAnyOutsideText,
        labelReserveDp = labelReserveDp
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .width(tileWidth)
            .height(tileHeight)
            .wrapContentHeight(Alignment.CenterVertically)
    ) {
        Media4x1ComplicationTile(
            mediaState = mediaState,
            config = config,
            cornerDp = cornerDp,
            accentColor = accentColor,
            inactiveTrackColor = inactiveTrackColor,
            isInteractive = isInteractive,
            largeTileStyle = largeTileStyle,
            onPlayPauseClick = onPlayPauseClick,
            onPreviousClick = onPreviousClick,
            onNextClick = onNextClick,
            onSeek = onSeek,
            onOpenAppClick = onOpenAppClick,
            modifier = Modifier.size(
                width = resolvedShapeWidth,
                height = resolvedShapeHeight
            )
        )
        if (showAnyOutsideText) {
            MediaComplicationOutsideLabel(
                label = tile.label,
                accentColor = accentColor,
                subtitle = outsideSubtitle,
                showLabel = showOutsideLabel,
                showSubtitle = showOutsideSubtitle
            )
        }
    }
}

/**
 * Grid-cell wrapper for the 2x2 Media Complication widget, including its tile label below the tile.
 */
@Composable
fun Media2x2ComplicationCell(
    tile: QsTileModel,
    mediaState: MediaState,
    cornerDp: Float,
    accentColor: Color,
    inactiveTrackColor: Color,
    isInteractive: Boolean,
    largeTileStyle: LargeTileCustomStyle? = null,
    tileWidth: Dp,
    tileHeight: Dp,
    shapeWidth: Dp,
    shapeHeight: Dp,
    onPlayPauseClick: () -> Unit,
    onPreviousClick: () -> Unit,
    onNextClick: () -> Unit,
    onOpenAppClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val showOutsideLabel = rememberShowMediaOutsideLabel(tile.id)
    val outsideSubtitle = resolveMediaOutsideSubtitleText(tile, mediaState)
    val showOutsideSubtitle = rememberShowMediaOutsideSubtitle(tile.id, outsideSubtitle)
    val showAnyOutsideText = showOutsideLabel || showOutsideSubtitle
    val fontScale = LocalDensity.current.fontScale
    val qsTileLabelFontSize by PanelPreferences.qsTileLabelFontSize.collectAsState()
    val qsTileSubtitleFontSize by PanelPreferences.qsTileSubtitleFontSize.collectAsState()
    val isAndroidMarshmallowStyle by PanelPreferences.isAndroidMarshmallowStyle.collectAsState()
    val labelReserveDp = computeComplicationOutsideLabelReserveDp(
        labelFontSizeSp = qsTileLabelFontSize,
        subtitleFontSizeSp = qsTileSubtitleFontSize,
        showOutsideLabel = showOutsideLabel,
        showOutsideSubtitle = showOutsideSubtitle,
        fontScale = fontScale,
        hasExtraMarshmallowOffset = isAndroidMarshmallowStyle
    )
    val (resolvedShapeWidth, resolvedShapeHeight) = resolveComplicationCellShapeDimensions(
        tileWidth = tileWidth,
        tileHeight = tileHeight,
        shapeWidth = shapeWidth,
        shapeHeight = shapeHeight,
        showOutsideLabel = showAnyOutsideText,
        labelReserveDp = labelReserveDp
    )
    val unusedVerticalSpace = (tileHeight - resolvedShapeHeight - labelReserveDp).coerceAtLeast(0.dp)
    val upwardShiftPadding = (unusedVerticalSpace * 0.5f).coerceIn(0.dp, 20.dp)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .width(tileWidth)
            .height(tileHeight)
            .wrapContentHeight(Alignment.CenterVertically)
            .padding(bottom = upwardShiftPadding)
    ) {
        Media2x2ComplicationTile(
            mediaState = mediaState,
            cornerDp = cornerDp,
            accentColor = accentColor,
            inactiveTrackColor = inactiveTrackColor,
            isInteractive = isInteractive,
            largeTileStyle = largeTileStyle,
            onPlayPauseClick = onPlayPauseClick,
            onPreviousClick = onPreviousClick,
            onNextClick = onNextClick,
            onOpenAppClick = onOpenAppClick,
            modifier = Modifier.size(
                width = resolvedShapeWidth,
                height = resolvedShapeHeight
            )
        )
        if (showAnyOutsideText) {
            MediaComplicationOutsideLabel(
                label = tile.label,
                accentColor = accentColor,
                subtitle = outsideSubtitle,
                showLabel = showOutsideLabel,
                showSubtitle = showOutsideSubtitle
            )
        }
    }
}

/**
 * 4x2 Media Complication Widget matching the 2x2 Media Complication visual design language
 * with additional controls:
 * - Top: Artwork + song title & artist + compact output device switcher pill
 * - Middle: Interactive seekable progress bar with current/total timestamps
 * - Bottom: Full rounded tile-button transport row — Shuffle, Previous, Play/Pause, Next, Repeat, Favorite
 * - Supports multi-session horizontal paging when multiple sessions are active.
 */
@Composable
fun Media4x2ComplicationTile(
    mediaState: MediaState,
    sessions: List<MediaState> = emptyList(),
    selectedSessionIndex: Int = 0,
    cornerDp: Float,
    accentColor: Color,
    inactiveTrackColor: Color,
    isInteractive: Boolean,
    largeTileStyle: LargeTileCustomStyle? = null,
    onSelectSession: (Int) -> Unit = {},
    onPlayPauseClick: () -> Unit = {},
    onPreviousClick: () -> Unit = {},
    onNextClick: () -> Unit = {},
    onFavoriteClick: () -> Unit = {},
    onRepeatClick: () -> Unit = {},
    onShuffleClick: () -> Unit = {},
    onSeek: (Float) -> Unit = {},
    onOutputDeviceClick: () -> Unit = {},
    onCardClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val isDark = LocalIsDarkTheme.current
    val palette = rememberMediaWidgetPalette(largeTileStyle, accentColor, inactiveTrackColor, isDark)

    val effectiveCorner = cornerDp.coerceIn(12f, 36f)
    val outerShape = RoundedCornerShape(effectiveCorner.dp)
    val innerCorner = (effectiveCorner - 8f).coerceIn(10f, 20f).dp
    val innerShape = RoundedCornerShape(innerCorner)

    val activeSessions = if (sessions.isNotEmpty()) sessions else listOf(mediaState)
    val coroutineScope = rememberCoroutineScope()
    val pagerState = rememberPagerState(
        initialPage = selectedSessionIndex.coerceIn(0 until activeSessions.size),
        pageCount = { activeSessions.size }
    )

    LaunchedEffect(selectedSessionIndex) {
        if (activeSessions.size > 1 && selectedSessionIndex in activeSessions.indices && pagerState.currentPage != selectedSessionIndex) {
            pagerState.scrollToPage(selectedSessionIndex)
        }
    }

    LaunchedEffect(pagerState.currentPage) {
        if (activeSessions.size > 1 && pagerState.currentPage in activeSessions.indices && pagerState.currentPage != selectedSessionIndex) {
            onSelectSession(pagerState.currentPage)
        }
    }

    val currentOnSeek by rememberUpdatedState(onSeek)

    Box(
        modifier = modifier
            .panelTopRim(enabled = palette.topRimEnabled, shape = outerShape, baseColor = palette.rimBaseColor)
            .let { m ->
                when {
                    palette.outlineBrush != null ->
                        m.insideShapeBorder(palette.outlineWidth, palette.outlineBrush, outerShape)
                    palette.outlineColor != null ->
                        m.insideShapeBorder(palette.outlineWidth, palette.outlineColor, outerShape)
                    else -> m
                }
            }
            .clip(outerShape)
            .let { m ->
                if (palette.containerBrush != null) m.background(palette.containerBrush)
                else m.background(palette.containerBg)
            }
            .panelTopRimBackground(enabled = palette.topRimEnabled, baseColor = palette.rimBaseColor)
            .padding(10.dp)
            .testTag("media_4x2_complication_tile")
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures { change, _ ->
                            change.consume()
                        }
                    },
                userScrollEnabled = isInteractive && activeSessions.size > 1,
                flingBehavior = PagerDefaults.flingBehavior(state = pagerState)
            ) { pageIdx ->
                val cardMedia = activeSessions.getOrElse(pageIdx) { mediaState }
                val displayTitle = cardMedia.title.ifBlank { "No Media" }
                val displayArtist = cardMedia.artist.ifBlank { cardMedia.appName.ifBlank { "Not playing" } }

                var isScrubbing by remember(pageIdx) { mutableStateOf(false) }
                var scrubFraction by remember(pageIdx) { mutableFloatStateOf(cardMedia.progress.coerceIn(0f, 1f)) }
                val targetProgress = if (isScrubbing) scrubFraction else cardMedia.progress.coerceIn(0f, 1f)
                val animatedProgress by animateFloatAsState(
                    targetValue = targetProgress,
                    animationSpec = if (isScrubbing) tween(0) else tween(220),
                    label = "media4x2Progress"
                )

                val isShuffleActive = cardMedia.shuffleMode != 0 && cardMedia.shuffleMode != -1
                val isRepeatOne = cardMedia.repeatMode == 1
                val isRepeatActive = cardMedia.repeatMode != 0 && cardMedia.repeatMode != -1

                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    // Top section: Artwork + Song Name & Artist + Output Switcher Pill (same style as 2x2)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .then(
                                if (isInteractive) Modifier.clickable(onClick = onCardClick) else Modifier
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MediaComplicationArtwork(
                            mediaState = cardMedia,
                            accentColor = palette.accent,
                            isDark = isDark,
                            cornerDp = 12.dp,
                            size = 46.dp,
                            modifier = Modifier.testTag("media_4x2_artwork")
                        )

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = displayTitle,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.titleColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                lineHeight = 15.sp,
                                style = TextStyle(
                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                )
                            )
                            Text(
                                text = displayArtist,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = palette.subtitleColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = TextStyle(
                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                )
                            )
                        }

                        // Compact Output Switcher Pill
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(palette.secondaryBtnBg)
                                .then(
                                    if (isInteractive) {
                                        Modifier.clickable {
                                            runCatching {
                                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                            }
                                            onOutputDeviceClick()
                                        }
                                    } else Modifier
                                )
                                .padding(horizontal = 8.dp, vertical = 5.dp)
                                .testTag("media_4x2_output_switcher"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (cardMedia.isHeadphonesOrBluetooth) {
                                        Icons.Outlined.Headphones
                                    } else {
                                        Icons.Outlined.PhoneAndroid
                                    },
                                    contentDescription = "Audio output",
                                    tint = palette.secondaryBtnFg,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = cardMedia.outputDevice.ifBlank { "Speaker" },
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.secondaryBtnFg,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = TextStyle(
                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                    )
                                )
                            }
                        }
                    }

                    // Middle section: Interactive Seekable Progress Bar with Timestamps
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val shownPosMs = (targetProgress * cardMedia.totalDurationMs).toLong()
                        Text(
                            text = if (cardMedia.totalDurationMs > 0L) {
                                MediaState.formatDuration(shownPosMs)
                            } else {
                                cardMedia.formattedCurrentTime
                            },
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = palette.subtitleColor,
                            maxLines = 1,
                            style = TextStyle(
                                fontFeatureSettings = "tnum",
                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                            )
                        )

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(16.dp)
                                .then(
                                    if (isInteractive) {
                                        Modifier.pointerInput(pageIdx) {
                                            awaitEachGesture {
                                                val down = awaitFirstDown(requireUnconsumed = false)
                                                val width = size.width.toFloat().coerceAtLeast(1f)
                                                val startFrac = (down.position.x / width).coerceIn(0f, 1f)
                                                isScrubbing = true
                                                scrubFraction = startFrac
                                                runCatching {
                                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                                }
                                                var lastFrac = startFrac
                                                while (true) {
                                                    val event = awaitPointerEvent()
                                                    val change = event.changes.firstOrNull() ?: break
                                                    if (!change.pressed) {
                                                        change.consume()
                                                        break
                                                    }
                                                    change.consume()
                                                    val nextFrac = (change.position.x / width).coerceIn(0f, 1f)
                                                    scrubFraction = nextFrac
                                                    lastFrac = nextFrac
                                                }
                                                isScrubbing = false
                                                currentOnSeek(lastFrac)
                                            }
                                        }
                                    } else Modifier
                                )
                                .testTag("media_4x2_progress_slider"),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(12.dp)
                            ) {
                                val trackHeight = 5.dp.toPx()
                                val trackY = (size.height - trackHeight) / 2f
                                val radius = CornerRadius(trackHeight / 2f, trackHeight / 2f)

                                drawRoundRect(
                                    color = palette.trackBg,
                                    topLeft = Offset(0f, trackY),
                                    size = Size(size.width, trackHeight),
                                    cornerRadius = radius
                                )

                                val fillWidth = (size.width * animatedProgress).coerceIn(trackHeight, size.width)
                                if (animatedProgress > 0.005f) {
                                    drawRoundRect(
                                        color = palette.accent,
                                        topLeft = Offset(0f, trackY),
                                        size = Size(fillWidth, trackHeight),
                                        cornerRadius = radius
                                    )
                                }

                                val thumbWidth = 4.dp.toPx()
                                val thumbHeight = 11.dp.toPx()
                                val thumbX = (size.width * animatedProgress)
                                    .coerceIn(thumbWidth / 2f, size.width - thumbWidth / 2f)
                                drawRoundRect(
                                    color = palette.accent,
                                    topLeft = Offset(thumbX - thumbWidth / 2f, (size.height - thumbHeight) / 2f),
                                    size = Size(thumbWidth, thumbHeight),
                                    cornerRadius = CornerRadius(thumbWidth / 2f, thumbWidth / 2f)
                                )
                            }
                        }

                        Text(
                            text = cardMedia.formattedTotalTime,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = palette.subtitleColor,
                            maxLines = 1,
                            style = TextStyle(
                                fontFeatureSettings = "tnum",
                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                            )
                        )
                    }

                    // Bottom section: Same 2x2 rounded button style with additional Shuffle, Repeat, Favorite buttons
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(36.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Shuffle
                        Box(
                            modifier = Modifier
                                .weight(0.85f)
                                .fillMaxHeight()
                                .clip(innerShape)
                                .background(if (isShuffleActive) palette.accent else palette.secondaryBtnBg)
                                .then(
                                    if (isInteractive) {
                                        Modifier.clickable {
                                            runCatching {
                                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                            }
                                            onShuffleClick()
                                        }
                                    } else Modifier
                                )
                                .testTag("media_4x2_shuffle_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Shuffle,
                                contentDescription = "Shuffle",
                                tint = if (isShuffleActive) palette.onAccent else palette.secondaryBtnFg,
                                modifier = Modifier.size(17.dp)
                            )
                        }

                        // Previous
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(innerShape)
                                .background(palette.secondaryBtnBg)
                                .then(
                                    if (isInteractive) {
                                        Modifier.clickable {
                                            runCatching {
                                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                            }
                                            onPreviousClick()
                                        }
                                    } else Modifier
                                )
                                .testTag("media_4x2_prev_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.SkipPrevious,
                                contentDescription = "Previous track",
                                tint = palette.secondaryBtnFg,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        // Play / Pause (primary accent button matching 2x2)
                        Box(
                            modifier = Modifier
                                .weight(1.35f)
                                .fillMaxHeight()
                                .clip(innerShape)
                                .background(palette.accent)
                                .then(
                                    if (isInteractive) {
                                        Modifier.clickable {
                                            runCatching {
                                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                            }
                                            onPlayPauseClick()
                                        }
                                    } else Modifier
                                )
                                .testTag("media_4x2_play_pause_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (cardMedia.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (cardMedia.isPlaying) "Pause" else "Play",
                                tint = palette.onAccent,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        // Next
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(innerShape)
                                .background(palette.secondaryBtnBg)
                                .then(
                                    if (isInteractive) {
                                        Modifier.clickable {
                                            runCatching {
                                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                            }
                                            onNextClick()
                                        }
                                    } else Modifier
                                )
                                .testTag("media_4x2_next_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.SkipNext,
                                contentDescription = "Next track",
                                tint = palette.secondaryBtnFg,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        // Repeat
                        Box(
                            modifier = Modifier
                                .weight(0.85f)
                                .fillMaxHeight()
                                .clip(innerShape)
                                .background(if (isRepeatActive) palette.accent else palette.secondaryBtnBg)
                                .then(
                                    if (isInteractive) {
                                        Modifier.clickable {
                                            runCatching {
                                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                            }
                                            onRepeatClick()
                                        }
                                    } else Modifier
                                )
                                .testTag("media_4x2_repeat_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isRepeatOne) Icons.Default.RepeatOne else Icons.Default.Repeat,
                                contentDescription = "Repeat",
                                tint = if (isRepeatActive) palette.onAccent else palette.secondaryBtnFg,
                                modifier = Modifier.size(17.dp)
                            )
                        }

                        // Favorite / Like
                        Box(
                            modifier = Modifier
                                .weight(0.85f)
                                .fillMaxHeight()
                                .clip(innerShape)
                                .background(if (cardMedia.isFavorite) palette.accent else palette.secondaryBtnBg)
                                .then(
                                    if (isInteractive) {
                                        Modifier.clickable {
                                            runCatching {
                                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                            }
                                            onFavoriteClick()
                                        }
                                    } else Modifier
                                )
                                .testTag("media_4x2_favorite_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(
                                    if (cardMedia.isFavorite) R.drawable.ic_heart_filled else R.drawable.ic_heart_outline
                                ),
                                contentDescription = if (cardMedia.isFavorite) "Liked" else "Like",
                                tint = if (cardMedia.isFavorite) palette.onAccent else palette.secondaryBtnFg,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }
            }

            // Multi-session indicator dots (only shown when > 1 session exists)
            if (activeSessions.size > 1) {
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        activeSessions.forEachIndexed { idx, _ ->
                            val isSelected = idx == pagerState.currentPage
                            Box(
                                modifier = Modifier
                                    .height(4.dp)
                                    .width(if (isSelected) 14.dp else 4.dp)
                                    .clip(CircleShape)
                                    .background(if (isSelected) palette.accent else palette.trackBg)
                                    .then(
                                        if (isInteractive) {
                                            Modifier.clickable(
                                                interactionSource = remember { MutableInteractionSource() },
                                                indication = null
                                            ) {
                                                coroutineScope.launch {
                                                    pagerState.scrollToPage(idx)
                                                }
                                            }
                                        } else Modifier
                                    )
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Grid-cell wrapper for the 4x2 Media Complication widget, including its restored tile label below the tile.
 */
@Composable
fun Media4x2ComplicationCell(
    tile: QsTileModel,
    mediaState: MediaState,
    sessions: List<MediaState>,
    selectedSessionIndex: Int,
    cornerDp: Float,
    accentColor: Color,
    inactiveTrackColor: Color,
    isInteractive: Boolean,
    largeTileStyle: LargeTileCustomStyle? = null,
    tileWidth: Dp,
    tileHeight: Dp,
    shapeWidth: Dp,
    shapeHeight: Dp,
    onSelectSession: (Int) -> Unit = {},
    onPlayPauseClick: () -> Unit = {},
    onPreviousClick: () -> Unit = {},
    onNextClick: () -> Unit = {},
    onFavoriteClick: () -> Unit = {},
    onRepeatClick: () -> Unit = {},
    onShuffleClick: () -> Unit = {},
    onSeek: (Float) -> Unit = {},
    onOutputDeviceClick: () -> Unit = {},
    onCardClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val longStyle = resolveMediaLongComplicationStyle(largeTileStyle)
    if (longStyle != com.example.model.MediaLongComplicationStyle.DEFAULT) {
        MediaLongStyledComplicationCell(
            tile = tile,
            style = longStyle,
            mediaState = mediaState,
            sessions = sessions,
            selectedSessionIndex = selectedSessionIndex,
            cornerDp = cornerDp,
            accentColor = accentColor,
            inactiveTrackColor = inactiveTrackColor,
            isInteractive = isInteractive,
            largeTileStyle = largeTileStyle,
            tileWidth = tileWidth,
            tileHeight = tileHeight,
            shapeWidth = shapeWidth,
            shapeHeight = shapeHeight,
            onSelectSession = onSelectSession,
            onPlayPauseClick = onPlayPauseClick,
            onPreviousClick = onPreviousClick,
            onNextClick = onNextClick,
            onFavoriteClick = onFavoriteClick,
            onRepeatClick = onRepeatClick,
            onShuffleClick = onShuffleClick,
            onSeek = onSeek,
            onOutputDeviceClick = onOutputDeviceClick,
            onCardClick = onCardClick,
            modifier = modifier
        )
        return
    }
    val showOutsideLabel = rememberShowMediaOutsideLabel(tile.id)
    val outsideSubtitle = resolveMediaOutsideSubtitleText(tile, mediaState)
    val showOutsideSubtitle = rememberShowMediaOutsideSubtitle(tile.id, outsideSubtitle)
    val showAnyOutsideText = showOutsideLabel || showOutsideSubtitle
    val fontScale = LocalDensity.current.fontScale
    val qsTileLabelFontSize by PanelPreferences.qsTileLabelFontSize.collectAsState()
    val qsTileSubtitleFontSize by PanelPreferences.qsTileSubtitleFontSize.collectAsState()
    val isAndroidMarshmallowStyle by PanelPreferences.isAndroidMarshmallowStyle.collectAsState()
    val labelReserveDp = computeComplicationOutsideLabelReserveDp(
        labelFontSizeSp = qsTileLabelFontSize,
        subtitleFontSizeSp = qsTileSubtitleFontSize,
        showOutsideLabel = showOutsideLabel,
        showOutsideSubtitle = showOutsideSubtitle,
        fontScale = fontScale,
        hasExtraMarshmallowOffset = isAndroidMarshmallowStyle
    )
    val (resolvedShapeWidth, resolvedShapeHeight) = resolveComplicationCellShapeDimensions(
        tileWidth = tileWidth,
        tileHeight = tileHeight,
        shapeWidth = shapeWidth,
        shapeHeight = shapeHeight,
        showOutsideLabel = showAnyOutsideText,
        labelReserveDp = labelReserveDp
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .width(tileWidth)
            .height(tileHeight)
            .wrapContentHeight(Alignment.CenterVertically)
    ) {
        Media4x2ComplicationTile(
            mediaState = mediaState,
            sessions = sessions,
            selectedSessionIndex = selectedSessionIndex,
            cornerDp = cornerDp,
            accentColor = accentColor,
            inactiveTrackColor = inactiveTrackColor,
            isInteractive = isInteractive,
            largeTileStyle = largeTileStyle,
            onSelectSession = onSelectSession,
            onPlayPauseClick = onPlayPauseClick,
            onPreviousClick = onPreviousClick,
            onNextClick = onNextClick,
            onFavoriteClick = onFavoriteClick,
            onRepeatClick = onRepeatClick,
            onShuffleClick = onShuffleClick,
            onSeek = onSeek,
            onOutputDeviceClick = onOutputDeviceClick,
            onCardClick = onCardClick,
            modifier = Modifier.size(
                width = resolvedShapeWidth,
                height = resolvedShapeHeight
            )
        )
        if (showAnyOutsideText) {
            MediaComplicationOutsideLabel(
                label = tile.label,
                accentColor = accentColor,
                subtitle = outsideSubtitle,
                showLabel = showOutsideLabel,
                showSubtitle = showOutsideSubtitle
            )
        }
    }
}
