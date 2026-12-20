package com.example.ui.overlay

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.CheckCircle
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
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.LargeTileCustomStyle
import com.example.model.MediaState
import com.example.ui.shape.insideShapeBorder
import com.example.ui.shape.panelTopRim
import com.example.ui.shape.panelTopRimBackground
import com.example.ui.theme.LocalIsDarkTheme

private val MediaSplitInnerCorner = 4.dp
private val MediaSplitGap = 4.dp

@Composable
private fun Modifier.mediaSplitCardSurface(
    palette: MediaWidgetPalette,
    shape: Shape,
    useAccentFill: Boolean = false
): Modifier {
    return this
        .panelTopRim(enabled = palette.topRimEnabled, shape = shape, baseColor = palette.rimBaseColor)
        .let { m ->
            when {
                useAccentFill -> m
                palette.outlineBrush != null ->
                    m.insideShapeBorder(palette.outlineWidth, palette.outlineBrush, shape)
                palette.outlineColor != null ->
                    m.insideShapeBorder(palette.outlineWidth, palette.outlineColor, shape)
                else -> m
            }
        }
        .clip(shape)
        .let { m ->
            when {
                useAccentFill -> m.background(palette.accent)
                palette.containerBrush != null -> m.background(palette.containerBrush)
                else -> m.background(palette.containerBg)
            }
        }
        .panelTopRimBackground(enabled = palette.topRimEnabled, baseColor = palette.rimBaseColor)
}

/**
 * Long Media Complication Style 3: **Split Containers**
 * Follows Material 3 Expressive split-container geometry (`4.dp` inter-card gap, `4.dp` inner facing corners,
 * outer corners matched to tile `cornerDp`), breaking album art, track info/scrubber, and transport actions
 * into separate tactile cards.
 */
@Composable
fun MediaSplitContainersTile(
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
    val outerCorner = cornerDp.coerceIn(10f, 32f).dp

    val activeSessions = if (sessions.isNotEmpty()) sessions else listOf(mediaState)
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

    BoxWithConstraints(
        modifier = modifier.testTag("media_split_containers_tile")
    ) {
        val boxMaxWidth = maxWidth
        val boxMaxHeight = maxHeight
        val isCompactRow = boxMaxHeight < 112.dp
        val isNarrowWidth = boxMaxWidth < 220.dp

        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(activeSessions.size) {
                    if (activeSessions.size > 1) {
                        detectHorizontalDragGestures { change, _ -> change.consume() }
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
                animationSpec = if (isScrubbing) tween(0) else tween(200),
                label = "splitContainersProgress"
            )
            val shownPosMs = if (cardMedia.totalDurationMs > 0L) {
                (targetProgress * cardMedia.totalDurationMs).toLong()
            } else {
                cardMedia.currentPositionMs
            }
            val durationText = if (cardMedia.totalDurationMs > 0L) {
                "${MediaState.formatDuration(shownPosMs)} / ${cardMedia.formattedTotalTime}"
            } else {
                MediaState.formatDuration(shownPosMs)
            }

            if (isCompactRow) {
                val leftShape = RoundedCornerShape(
                    topStart = outerCorner,
                    bottomStart = outerCorner,
                    topEnd = MediaSplitInnerCorner,
                    bottomEnd = MediaSplitInnerCorner
                )
                val rightShape = RoundedCornerShape(
                    topStart = MediaSplitInnerCorner,
                    bottomStart = MediaSplitInnerCorner,
                    topEnd = outerCorner,
                    bottomEnd = outerCorner
                )
                val artContainerW = boxMaxHeight.coerceIn(44.dp, boxMaxWidth * 0.34f)
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(MediaSplitGap),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left Artwork Container
                    Box(
                        modifier = Modifier
                            .width(artContainerW)
                            .fillMaxHeight()
                            .mediaSplitCardSurface(palette, leftShape)
                            .padding(5.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val artSide = (artContainerW - 10.dp).coerceAtLeast(28.dp)
                        MediaComplicationArtwork(
                            mediaState = cardMedia,
                            accentColor = palette.accent,
                            isDark = isDark,
                            cornerDp = (outerCorner - 6.dp).coerceIn(6.dp, 14.dp),
                            size = artSide,
                            onClick = if (isInteractive) {
                                {
                                    runCatching { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
                                    onPlayPauseClick()
                                }
                            } else null,
                            modifier = Modifier.testTag("media_split_containers_artwork")
                        )
                    }

                    // Right Track Info, Scrubber & Compact Transport Container
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .mediaSplitCardSurface(palette, rightShape)
                            .then(if (isInteractive) Modifier.clickable(onClick = onCardClick) else Modifier)
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = displayTitle,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.titleColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            SplitContainersProgressBar(
                                progress = animatedProgress,
                                activeColor = palette.accent,
                                trackColor = palette.trackBg,
                                isInteractive = isInteractive,
                                onScrubStart = { frac ->
                                    isScrubbing = true
                                    scrubFraction = frac
                                    runCatching { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
                                },
                                onScrubMove = { frac -> scrubFraction = frac },
                                onScrubEnd = { frac ->
                                    isScrubbing = false
                                    currentOnSeek(frac)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(14.dp)
                                    .testTag("media_split_containers_scrubber")
                            )
                        }

                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(palette.accent)
                                .then(
                                    if (isInteractive) {
                                        Modifier.clickable {
                                            runCatching { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
                                            onPlayPauseClick()
                                        }
                                    } else Modifier
                                )
                                .testTag("media_split_containers_play_pause_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (cardMedia.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (cardMedia.isPlaying) "Pause" else "Play",
                                tint = palette.onAccent,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        if (!isNarrowWidth) {
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(palette.secondaryBtnBg)
                                    .then(
                                        if (isInteractive) {
                                            Modifier.clickable {
                                                runCatching { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
                                                onNextClick()
                                            }
                                        } else Modifier
                                    )
                                    .testTag("media_split_containers_next_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SkipNext,
                                    contentDescription = "Next track",
                                    tint = palette.secondaryBtnFg,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            } else {
                // Multi-Row Split Containers Deck (3x2, 4x2, 4x3)
                val controlsRowH = if (boxMaxHeight >= 150.dp) 46.dp else 38.dp
                val artContainerShape = RoundedCornerShape(
                    topStart = outerCorner,
                    topEnd = MediaSplitInnerCorner,
                    bottomStart = MediaSplitInnerCorner,
                    bottomEnd = MediaSplitInnerCorner
                )
                val infoContainerShape = RoundedCornerShape(
                    topStart = MediaSplitInnerCorner,
                    topEnd = outerCorner,
                    bottomStart = MediaSplitInnerCorner,
                    bottomEnd = MediaSplitInnerCorner
                )

                val isShuffleActive = cardMedia.shuffleMode != 0 && cardMedia.shuffleMode != -1
                val isRepeatOne = cardMedia.repeatMode == 1
                val isRepeatActive = cardMedia.repeatMode != 0 && cardMedia.repeatMode != -1

                data class TransportItem(
                    val key: String,
                    val icon: androidx.compose.ui.graphics.vector.ImageVector,
                    val desc: String,
                    val isAccent: Boolean,
                    val isToggled: Boolean = false,
                    val onClick: () -> Unit
                )

                val transportItems = buildList {
                    if (cardMedia.supportsShuffle) {
                        add(
                            TransportItem(
                                key = "shuffle",
                                icon = Icons.Default.Shuffle,
                                desc = "Shuffle",
                                isAccent = false,
                                isToggled = isShuffleActive,
                                onClick = onShuffleClick
                            )
                        )
                    }
                    add(
                        TransportItem(
                            key = "prev",
                            icon = Icons.Default.SkipPrevious,
                            desc = "Previous track",
                            isAccent = false,
                            onClick = onPreviousClick
                        )
                    )
                    add(
                        TransportItem(
                            key = "play_pause",
                            icon = if (cardMedia.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            desc = if (cardMedia.isPlaying) "Pause" else "Play",
                            isAccent = true,
                            onClick = onPlayPauseClick
                        )
                    )
                    add(
                        TransportItem(
                            key = "next",
                            icon = Icons.Default.SkipNext,
                            desc = "Next track",
                            isAccent = false,
                            onClick = onNextClick
                        )
                    )
                    if (cardMedia.supportsFavorite) {
                        add(
                            TransportItem(
                                key = "favorite",
                                icon = if (cardMedia.isFavorite) Icons.Default.CheckCircle else Icons.Default.AddCircle,
                                desc = if (cardMedia.isFavorite) "Saved to library" else "Add to library",
                                isAccent = false,
                                isToggled = cardMedia.isFavorite,
                                onClick = onFavoriteClick
                            )
                        )
                    } else if (cardMedia.supportsRepeat) {
                        add(
                            TransportItem(
                                key = "repeat",
                                icon = if (isRepeatOne) Icons.Default.RepeatOne else Icons.Default.Repeat,
                                desc = "Repeat",
                                isAccent = false,
                                isToggled = isRepeatActive,
                                onClick = onRepeatClick
                            )
                        )
                    }
                }

                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(MediaSplitGap)
                ) {
                    // Top Row: Split Artwork Card + Track Info / Scrubber Card
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(MediaSplitGap)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .widthIn(max = boxMaxWidth * 0.38f)
                                .aspectRatio(1f, matchHeightConstraintsFirst = true)
                                .mediaSplitCardSurface(palette, artContainerShape)
                                .padding(6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            MediaComplicationArtwork(
                                mediaState = cardMedia,
                                accentColor = palette.accent,
                                isDark = isDark,
                                cornerDp = (outerCorner - 8.dp).coerceIn(8.dp, 16.dp),
                                size = 76.dp,
                                onClick = if (isInteractive) onCardClick else null,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("media_split_containers_artwork")
                            )
                        }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .mediaSplitCardSurface(palette, infoContainerShape)
                                .then(if (isInteractive) Modifier.clickable(onClick = onCardClick) else Modifier)
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 6.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = displayTitle,
                                        fontSize = if (boxMaxHeight >= 150.dp) 14.sp else 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.titleColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                                    )
                                    Text(
                                        text = displayArtist,
                                        fontSize = if (boxMaxHeight >= 150.dp) 11.5.sp else 10.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = palette.subtitleColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(palette.secondaryBtnBg)
                                        .then(
                                            if (isInteractive) {
                                                Modifier.clickable {
                                                    runCatching { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
                                                    onOutputDeviceClick()
                                                }
                                            } else Modifier
                                        )
                                        .testTag("media_split_containers_output_button"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (cardMedia.isHeadphonesOrBluetooth) {
                                            Icons.Outlined.Headphones
                                        } else {
                                            Icons.Outlined.PhoneAndroid
                                        },
                                        contentDescription = "Audio output (${cardMedia.outputDevice})",
                                        tint = palette.secondaryBtnFg,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = durationText,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = palette.subtitleColor,
                                    maxLines = 1,
                                    style = TextStyle(
                                        fontFeatureSettings = "tnum",
                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                    ),
                                    modifier = Modifier.testTag("media_split_containers_time")
                                )
                                SplitContainersProgressBar(
                                    progress = animatedProgress,
                                    activeColor = palette.accent,
                                    trackColor = palette.trackBg,
                                    isInteractive = isInteractive,
                                    onScrubStart = { frac ->
                                        isScrubbing = true
                                        scrubFraction = frac
                                        runCatching { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
                                    },
                                    onScrubMove = { frac -> scrubFraction = frac },
                                    onScrubEnd = { frac ->
                                        isScrubbing = false
                                        currentOnSeek(frac)
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(14.dp)
                                        .testTag("media_split_containers_scrubber")
                                )
                            }
                        }
                    }

                    // Bottom Row: Separate Split Expressive Transport Containers
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(controlsRowH),
                        horizontalArrangement = Arrangement.spacedBy(MediaSplitGap),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        transportItems.forEachIndexed { idx, item ->
                            val isFirst = idx == 0
                            val isLast = idx == transportItems.lastIndex
                            val btnShape = RoundedCornerShape(
                                topStart = MediaSplitInnerCorner,
                                topEnd = MediaSplitInnerCorner,
                                bottomStart = if (isFirst) outerCorner else MediaSplitInnerCorner,
                                bottomEnd = if (isLast) outerCorner else MediaSplitInnerCorner
                            )
                            val tint = when {
                                item.isAccent -> palette.onAccent
                                item.isToggled -> palette.accent
                                else -> palette.titleColor
                            }
                            Box(
                                modifier = Modifier
                                    .weight(if (item.isAccent) 1.35f else 1f)
                                    .fillMaxHeight()
                                    .mediaSplitCardSurface(
                                        palette = palette,
                                        shape = btnShape,
                                        useAccentFill = item.isAccent
                                    )
                                    .then(
                                        if (isInteractive) {
                                            Modifier.clickable {
                                                runCatching { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
                                                item.onClick()
                                            }
                                        } else Modifier
                                    )
                                    .testTag("media_split_containers_${item.key}_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = item.desc,
                                    tint = tint,
                                    modifier = Modifier.size(if (item.isAccent) 22.dp else 19.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SplitContainersProgressBar(
    progress: Float,
    activeColor: Color,
    trackColor: Color,
    isInteractive: Boolean,
    onScrubStart: (Float) -> Unit,
    onScrubMove: (Float) -> Unit,
    onScrubEnd: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.then(
            if (isInteractive) {
                Modifier.pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val width = size.width.toFloat().coerceAtLeast(1f)
                        val startFrac = (down.position.x / width).coerceIn(0f, 1f)
                        onScrubStart(startFrac)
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
                            onScrubMove(nextFrac)
                            lastFrac = nextFrac
                        }
                        onScrubEnd(lastFrac)
                    }
                }
            } else Modifier
        ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val trackH = 5.dp.toPx()
            val y = (size.height - trackH) * 0.5f
            val r = CornerRadius(trackH * 0.5f, trackH * 0.5f)
            drawRoundRect(
                color = trackColor,
                topLeft = Offset(0f, y),
                size = Size(size.width, trackH),
                cornerRadius = r
            )
            val fillW = (size.width * progress.coerceIn(0f, 1f)).coerceIn(0f, size.width)
            if (fillW > 1f) {
                drawRoundRect(
                    color = activeColor,
                    topLeft = Offset(0f, y),
                    size = Size(fillW, trackH),
                    cornerRadius = r
                )
            }
        }
    }
}
