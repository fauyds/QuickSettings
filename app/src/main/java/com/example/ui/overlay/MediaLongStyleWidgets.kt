package com.example.ui.overlay

import android.graphics.Bitmap
import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.CheckCircle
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
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.PanelPreferences
import com.example.model.LargeTileCustomStyle
import com.example.model.MediaLongComplicationStyle
import com.example.model.MediaState
import com.example.model.QsTileModel
import com.example.ui.shape.insideShapeBorder
import com.example.ui.shape.panelTopRim
import com.example.ui.shape.panelTopRimBackground
import com.example.ui.theme.LocalIsDarkTheme
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

private val MediaLongPlayheadRed = Color(0xFFFF2929)

@Composable
private fun rememberResolvedAppIconBitmap(packageName: String): ImageBitmap? {
    val context = LocalContext.current
    return remember(packageName) {
        if (packageName.isBlank()) return@remember null
        runCatching {
            val drawable = context.packageManager.getApplicationIcon(packageName)
            val width = drawable.intrinsicWidth.coerceIn(24, 96)
            val height = drawable.intrinsicHeight.coerceIn(24, 96)
            val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = android.graphics.Canvas(bmp)
            drawable.setBounds(0, 0, canvas.width, canvas.height)
            drawable.draw(canvas)
            bmp.asImageBitmap()
        }.getOrNull()
    }
}

private fun formatZeroPaddedDuration(millis: Long): String {
    val totalSeconds = (millis / 1000L).coerceAtLeast(0L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return "%02d:%02d".format(minutes, seconds)
}

private fun formatCompactDuration(millis: Long): String {
    val totalSeconds = (millis / 1000L).coerceAtLeast(0L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return "%d:%02d".format(minutes, seconds)
}

private fun buildWaveformAmplitudes(seedKey: String, count: Int): List<Float> {
    if (count <= 0) return emptyList()
    val seed = seedKey.ifBlank { "default_media_wave" }.hashCode()
    return List(count) { i ->
        val t = i.toFloat() / count.coerceAtLeast(1).toFloat()
        val phase1 = ((seed and 0xFF) / 255f) * (2f * PI.toFloat())
        val phase2 = (((seed ushr 8) and 0xFF) / 255f) * (2f * PI.toFloat())
        val h1 = abs(sin(t * 11.4f + phase1))
        val h2 = abs(sin(t * 23.8f + phase2)) * 0.65f
        val pseudoRand = (abs((seed * 31 + i * 1733) % 100) / 100f) * 0.45f
        (0.18f + (h1 * 0.48f + h2 * 0.22f + pseudoRand * 0.30f)).coerceIn(0.16f, 1.0f)
    }
}

@Composable
fun MediaLongStyledComplicationCell(
    tile: QsTileModel,
    style: MediaLongComplicationStyle,
    mediaState: MediaState,
    sessions: List<MediaState> = emptyList(),
    selectedSessionIndex: Int = 0,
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
        val tileModifier = Modifier.size(
            width = resolvedShapeWidth,
            height = resolvedShapeHeight
        )
        when (style) {
            MediaLongComplicationStyle.SPLIT_WAVEFORM -> {
                MediaSplitWaveformTile(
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
                    onSeek = onSeek,
                    onOutputDeviceClick = onOutputDeviceClick,
                    onCardClick = onCardClick,
                    modifier = tileModifier
                )
            }
            MediaLongComplicationStyle.DOT_MATRIX_DECK -> {
                MediaDotMatrixDeckTile(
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
                    modifier = tileModifier
                )
            }
            MediaLongComplicationStyle.SPLIT_CONTAINERS -> {
                MediaSplitContainersTile(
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
                    modifier = tileModifier
                )
            }
            MediaLongComplicationStyle.DEFAULT -> {
                if (resolvedShapeHeight >= 112.dp) {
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
                        modifier = tileModifier
                    )
                } else {
                    Media4x1ComplicationTile(
                        mediaState = mediaState,
                        config = com.example.model.Media4x1Config(),
                        cornerDp = cornerDp,
                        accentColor = accentColor,
                        inactiveTrackColor = inactiveTrackColor,
                        isInteractive = isInteractive,
                        largeTileStyle = largeTileStyle,
                        onPlayPauseClick = onPlayPauseClick,
                        onPreviousClick = onPreviousClick,
                        onNextClick = onNextClick,
                        onSeek = onSeek,
                        onOpenAppClick = onCardClick,
                        modifier = tileModifier
                    )
                }
            }
        }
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
 * Long Media Complication Style 1: **Split Waveform**
 * - Left: Large rounded square album art filling card height with a crisp dot-matrix glyph at bottom-left.
 *   Tapping artwork toggles play/pause.
 * - Right: Top row with source app icon + audio output icon button; bold track title + artist subtitle;
 *   right-aligned dot-matrix elapsed time (`01:43`); bottom interactive symmetric waveform scrubber
 *   with bright played bars, muted unplayed bars, and a crisp red vertical playhead marker.
 */
@Composable
fun MediaSplitWaveformTile(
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
    val artCorner = (effectiveCorner - 8f).coerceIn(8f, 18f).dp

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
            .testTag("media_split_waveform_tile")
    ) {
        val boxMaxWidth = maxWidth
        val boxMaxHeight = maxHeight
        val isCompactRow = boxMaxHeight < 108.dp
        val isNarrowWidth = boxMaxWidth < 220.dp
        val innerPad = if (isCompactRow) 7.dp else 10.dp

        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPad)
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
            val appIconBitmap = rememberResolvedAppIconBitmap(cardMedia.packageName)

            var isScrubbing by remember(pageIdx) { mutableStateOf(false) }
            var scrubFraction by remember(pageIdx) { mutableFloatStateOf(cardMedia.progress.coerceIn(0f, 1f)) }
            val targetProgress = if (isScrubbing) scrubFraction else cardMedia.progress.coerceIn(0f, 1f)
            val animatedProgress by animateFloatAsState(
                targetValue = targetProgress,
                animationSpec = if (isScrubbing) tween(0) else tween(200),
                label = "splitWaveProgress"
            )
            val shownPosMs = if (cardMedia.totalDurationMs > 0L) {
                (targetProgress * cardMedia.totalDurationMs).toLong()
            } else {
                cardMedia.currentPositionMs
            }

            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(if (isCompactRow) 8.dp else 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left Album Artwork filling vertical space + bottom-left dot-matrix glyph
                val maxArtWidth = boxMaxWidth * (if (isNarrowWidth) 0.36f else 0.43f)
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .widthIn(max = maxArtWidth)
                        .aspectRatio(1f, matchHeightConstraintsFirst = true)
                        .clip(RoundedCornerShape(artCorner))
                        .background(palette.accent.copy(alpha = if (isDark) 0.24f else 0.14f))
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
                        .testTag("media_split_waveform_art_btn"),
                    contentAlignment = Alignment.Center
                ) {
                    val bitmap = cardMedia.artworkBitmap
                    val imageBitmap = remember(bitmap) { bitmap?.asImageBitmap() }
                    if (imageBitmap != null) {
                        Image(
                            bitmap = imageBitmap,
                            contentDescription = if (cardMedia.isPlaying) {
                                "Pause $displayTitle"
                            } else {
                                "Play $displayTitle"
                            },
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.MusicNote,
                            contentDescription = if (cardMedia.isPlaying) "Pause" else "Play",
                            tint = palette.accent,
                            modifier = Modifier.size(if (isCompactRow) 24.dp else 36.dp)
                        )
                    }

                    // Bottom-left subtle dark corner scrim + Nothing dot-matrix equalizer glyph
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(if (isCompactRow) 4.dp else 7.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color.Black.copy(alpha = 0.36f))
                            .padding(horizontal = 4.dp, vertical = 3.dp)
                    ) {
                        val glyphDots = if (cardMedia.isPlaying) {
                            listOf(2, 4, 3, 2)
                        } else {
                            listOf(2, 2, 1, 2)
                        }
                        Canvas(
                            modifier = Modifier.size(
                                width = if (isCompactRow) 12.dp else 16.dp,
                                height = if (isCompactRow) 8.dp else 11.dp
                            )
                        ) {
                            val cols = glyphDots.size
                            val rows = 4
                            val stepX = size.width / cols
                            val stepY = size.height / rows
                            val r = (minOf(stepX, stepY) * 0.34f).coerceAtLeast(1f)
                            for (c in 0 until cols) {
                                val count = glyphDots[c]
                                for (row in 0 until count) {
                                    val cx = stepX * c + stepX * 0.5f
                                    val cy = size.height - (stepY * row + stepY * 0.5f)
                                    drawCircle(
                                        color = Color.White,
                                        radius = r,
                                        center = Offset(cx, cy)
                                    )
                                }
                            }
                        }
                    }
                }

                // Right Column: Header icons, track title/artist, dot-matrix timer, waveform scrubber
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .then(
                            if (isInteractive) {
                                Modifier.clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = onCardClick
                                )
                            } else Modifier
                        ),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    // Top Row: App Icon (left) + Output Device Button (right)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (appIconBitmap != null) {
                            Image(
                                bitmap = appIconBitmap,
                                contentDescription = cardMedia.appName.ifBlank { "Media app" },
                                modifier = Modifier
                                    .size(if (isCompactRow) 14.dp else 20.dp)
                                    .clip(CircleShape)
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(if (isCompactRow) 14.dp else 20.dp)
                                    .clip(CircleShape)
                                    .background(palette.titleColor.copy(alpha = 0.88f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MusicNote,
                                    contentDescription = cardMedia.appName.ifBlank { "Media app" },
                                    tint = if (palette.titleColor.luminance() > 0.5f) Color(0xFF141414) else Color.White,
                                    modifier = Modifier.size(if (isCompactRow) 9.dp else 13.dp)
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(if (isCompactRow) 24.dp else 28.dp)
                                .clip(CircleShape)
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
                                .testTag("media_split_waveform_output_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (cardMedia.isHeadphonesOrBluetooth) {
                                    Icons.Outlined.Headphones
                                } else {
                                    Icons.Outlined.PhoneAndroid
                                },
                                contentDescription = "Switch audio output (${cardMedia.outputDevice})",
                                tint = palette.titleColor.copy(alpha = 0.92f),
                                modifier = Modifier.size(if (isCompactRow) 14.dp else 18.dp)
                            )
                        }
                    }

                    // Middle Track Title + Artist
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(if (isCompactRow) 0.dp else 2.dp)
                    ) {
                        Text(
                            text = displayTitle,
                            fontSize = when {
                                isCompactRow -> 11.5.sp
                                boxMaxHeight >= 150.dp -> 15.5.sp
                                else -> 13.5.sp
                            },
                            lineHeight = when {
                                isCompactRow -> 13.sp
                                boxMaxHeight >= 150.dp -> 18.5.sp
                                else -> 16.sp
                            },
                            fontWeight = FontWeight.Bold,
                            color = palette.titleColor,
                            maxLines = if (isCompactRow) 1 else 2,
                            overflow = TextOverflow.Ellipsis,
                            style = TextStyle(
                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                            )
                        )
                        if (!isCompactRow || !isNarrowWidth) {
                            Text(
                                text = displayArtist,
                                fontSize = if (isCompactRow) 9.5.sp else 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = palette.subtitleColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = TextStyle(
                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                )
                            )
                        }
                    }

                    // Bottom Section: Right-aligned Dot-Matrix Elapsed Time + Symmetric Waveform Scrubber
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(if (isCompactRow) 2.dp else 4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = formatZeroPaddedDuration(shownPosMs),
                                fontFamily = FontFamily.Default,
                                fontSize = if (isCompactRow) 9.5.sp else 12.sp,
                                color = palette.titleColor,
                                maxLines = 1,
                                style = TextStyle(
                                    fontFeatureSettings = "tnum",
                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                ),
                                modifier = Modifier.testTag("media_split_waveform_time")
                            )
                        }

                        val waveBarCount = if (isNarrowWidth) 18 else 28
                        val waveAmps = remember(displayTitle, displayArtist, waveBarCount) {
                            buildWaveformAmplitudes("$displayTitle|$displayArtist", waveBarCount)
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(if (isCompactRow) 16.dp else 26.dp)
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
                                .testTag("media_split_waveform_scrubber"),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val count = waveAmps.size.coerceAtLeast(1)
                                val barWidth = (size.width / (count * 1.95f)).coerceIn(1.5.dp.toPx(), 2.8.dp.toPx())
                                val stepX = (size.width - barWidth) / (count - 1).coerceAtLeast(1)
                                val playheadX = (size.width * animatedProgress).coerceIn(0f, size.width)
                                val centerY = size.height * 0.5f
                                val maxHalfH = size.height * 0.36f
                                val minHalfH = 1.6.dp.toPx()

                                for (i in 0 until count) {
                                    val amp = waveAmps[i]
                                    val barLeft = i * stepX
                                    val barCenterX = barLeft + barWidth * 0.5f
                                    val halfH = (minHalfH + (maxHalfH - minHalfH) * amp)
                                    val barColor = if (barCenterX <= playheadX) {
                                        palette.titleColor
                                    } else {
                                        palette.titleColor.copy(alpha = 0.28f)
                                    }
                                    drawRoundRect(
                                        color = barColor,
                                        topLeft = Offset(barLeft, centerY - halfH),
                                        size = Size(barWidth, halfH * 2f),
                                        cornerRadius = CornerRadius(barWidth * 0.5f, barWidth * 0.5f)
                                    )
                                }

                                // Vibrant red vertical playhead marker extending slightly taller than bars
                                val needleW = 2.2.dp.toPx()
                                val needleX = playheadX.coerceIn(needleW * 0.5f, size.width - needleW * 0.5f)
                                drawRoundRect(
                                    color = MediaLongPlayheadRed,
                                    topLeft = Offset(needleX - needleW * 0.5f, size.height * 0.06f),
                                    size = Size(needleW, size.height * 0.88f),
                                    cornerRadius = CornerRadius(needleW * 0.5f, needleW * 0.5f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Long Media Complication Style 2: **Dot Matrix Deck**
 * - Top row: Rounded album art with small circular white source-app badge on its top-right corner,
 *   song title & artist alongside it, and circular high-contrast output device switcher on top-right.
 * - Middle: Right-aligned dot-matrix `cur/total` timestamp (`1:13/3:41`) over a 5-row circular
 *   dot-matrix equalizer waveform (bright played dots, red playhead column, dim unplayed dot grid,
 *   and red-to-white baseline seek bar).
 * - Bottom: Clean borderless transport row (Shuffle if supported, Prev, Play/Pause, Next, Favorite/Repeat if supported).
 *   Also adapts gracefully to compact 1-row heights (`2x1`, `3x1`, `4x1`).
 */
@Composable
fun MediaDotMatrixDeckTile(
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
            .testTag("media_dot_matrix_tile")
    ) {
        val boxMaxWidth = maxWidth
        val boxMaxHeight = maxHeight
        val isCompactRow = boxMaxHeight < 112.dp
        val isNarrowWidth = boxMaxWidth < 220.dp
        val padH = if (isCompactRow) 9.dp else 13.dp
        val padV = if (isCompactRow) 6.dp else 11.dp

        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = padH, vertical = padV)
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
            val appIconBitmap = rememberResolvedAppIconBitmap(cardMedia.packageName)

            var isScrubbing by remember(pageIdx) { mutableStateOf(false) }
            var scrubFraction by remember(pageIdx) { mutableFloatStateOf(cardMedia.progress.coerceIn(0f, 1f)) }
            val targetProgress = if (isScrubbing) scrubFraction else cardMedia.progress.coerceIn(0f, 1f)
            val animatedProgress by animateFloatAsState(
                targetValue = targetProgress,
                animationSpec = if (isScrubbing) tween(0) else tween(200),
                label = "dotMatrixProgress"
            )
            val shownPosMs = if (cardMedia.totalDurationMs > 0L) {
                (targetProgress * cardMedia.totalDurationMs).toLong()
            } else {
                cardMedia.currentPositionMs
            }
            val durationLabel = if (cardMedia.totalDurationMs > 0L) {
                "${formatCompactDuration(shownPosMs)}/${formatCompactDuration(cardMedia.totalDurationMs)}"
            } else {
                formatCompactDuration(shownPosMs)
            }

            if (isCompactRow) {
                // Single-row compact Dot Matrix Deck adaptation (for 2x1 / 3x1 / 4x1)
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(modifier = Modifier.size(40.dp)) {
                        MediaComplicationArtwork(
                            mediaState = cardMedia,
                            accentColor = palette.accent,
                            isDark = isDark,
                            cornerDp = 10.dp,
                            size = 40.dp,
                            onClick = if (isInteractive) onCardClick else null,
                            modifier = Modifier.testTag("media_dot_matrix_artwork")
                        )
                        if (appIconBitmap != null) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = 2.dp, y = (-2).dp)
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(Color.White)
                                    .padding(1.5.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    bitmap = appIconBitmap,
                                    contentDescription = cardMedia.appName.ifBlank { "Source app" },
                                    modifier = Modifier.fillMaxSize().clip(CircleShape)
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = displayTitle,
                                fontSize = 11.5.sp,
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
                            Text(
                                text = durationLabel,
                                fontFamily = FontFamily.Default,
                                fontSize = 9.5.sp,
                                color = palette.titleColor.copy(alpha = 0.88f),
                                maxLines = 1,
                                style = TextStyle(
                                    fontFeatureSettings = "tnum",
                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                ),
                                modifier = Modifier.testTag("media_dot_matrix_time")
                            )
                        }

                        DotMatrixEqualizerScrubber(
                            seedKey = "$displayTitle|$displayArtist",
                            progress = animatedProgress,
                            rows = 4,
                            maxColumns = if (isNarrowWidth) 16 else 26,
                            activeDotColor = palette.titleColor,
                            inactiveDotColor = palette.titleColor.copy(alpha = if (isDark) 0.14f else 0.12f),
                            unplayedTrackColor = palette.titleColor.copy(alpha = 0.72f),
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
                                .height(22.dp)
                                .testTag("media_dot_matrix_scrubber")
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(34.dp)
                                .clip(CircleShape)
                                .then(
                                    if (isInteractive) {
                                        Modifier.clickable {
                                            runCatching { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
                                            onPlayPauseClick()
                                        }
                                    } else Modifier
                                )
                                .testTag("media_dot_matrix_play_pause_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (cardMedia.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (cardMedia.isPlaying) "Pause" else "Play",
                                tint = palette.titleColor,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        if (!isNarrowWidth) {
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .then(
                                        if (isInteractive) {
                                            Modifier.clickable {
                                                runCatching { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
                                                onNextClick()
                                            }
                                        } else Modifier
                                    )
                                    .testTag("media_dot_matrix_next_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SkipNext,
                                    contentDescription = "Next track",
                                    tint = palette.titleColor,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }
                }
            } else {
                // Full Multi-Row Dot Matrix Deck (for 3x2, 4x2, 4x3) matching screenshot 2
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    // 1. Top Row: Artwork w/ app badge + Title & Artist + Circular Output Button
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (isInteractive) Modifier.clickable(onClick = onCardClick) else Modifier
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val artSize = if (boxMaxHeight >= 150.dp) 50.dp else 42.dp
                        Box(modifier = Modifier.size(artSize)) {
                            MediaComplicationArtwork(
                                mediaState = cardMedia,
                                accentColor = palette.accent,
                                isDark = isDark,
                                cornerDp = 12.dp,
                                size = artSize,
                                modifier = Modifier.testTag("media_dot_matrix_artwork")
                            )
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = 2.dp, y = (-2).dp)
                                    .size(17.dp)
                                    .clip(CircleShape)
                                    .background(Color.White)
                                    .padding(2.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                if (appIconBitmap != null) {
                                    Image(
                                        bitmap = appIconBitmap,
                                        contentDescription = cardMedia.appName.ifBlank { "Media app" },
                                        modifier = Modifier.fillMaxSize().clip(CircleShape)
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.MusicNote,
                                        contentDescription = cardMedia.appName.ifBlank { "Media app" },
                                        tint = Color(0xFF1A1A1A),
                                        modifier = Modifier.size(11.dp)
                                    )
                                }
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = displayTitle,
                                fontSize = if (boxMaxHeight >= 150.dp) 14.5.sp else 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.titleColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = TextStyle(
                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                )
                            )
                            Text(
                                text = displayArtist,
                                fontSize = if (boxMaxHeight >= 150.dp) 12.sp else 11.sp,
                                fontWeight = FontWeight.Normal,
                                color = palette.subtitleColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = TextStyle(
                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                )
                            )
                        }

                        val outputBg = if (isDark) {
                            Color.White.copy(alpha = 0.88f)
                        } else {
                            Color(0xFF1C1B1F).copy(alpha = 0.12f)
                        }
                        val outputTint = if (isDark) Color(0xFF141414) else palette.titleColor
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(outputBg)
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
                                .testTag("media_dot_matrix_output_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (cardMedia.isHeadphonesOrBluetooth) {
                                    Icons.Outlined.Headphones
                                } else {
                                    Icons.Outlined.PhoneAndroid
                                },
                                contentDescription = "Audio output (${cardMedia.outputDevice})",
                                tint = outputTint,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    // 2. Right-aligned Dot-Matrix Timestamp + 5-row Dot-Matrix Equalizer Scrubber
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            Text(
                                text = durationLabel,
                                fontFamily = FontFamily.Default,
                                fontSize = 11.sp,
                                color = palette.titleColor.copy(alpha = 0.90f),
                                maxLines = 1,
                                style = TextStyle(
                                    fontFeatureSettings = "tnum",
                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                ),
                                modifier = Modifier.testTag("media_dot_matrix_time")
                            )
                        }

                        DotMatrixEqualizerScrubber(
                            seedKey = "$displayTitle|$displayArtist",
                            progress = animatedProgress,
                            rows = 5,
                            maxColumns = if (isNarrowWidth) 22 else 34,
                            activeDotColor = palette.titleColor,
                            inactiveDotColor = palette.titleColor.copy(alpha = if (isDark) 0.14f else 0.12f),
                            unplayedTrackColor = palette.titleColor.copy(alpha = 0.78f),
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
                                .height(if (boxMaxHeight >= 150.dp) 38.dp else 28.dp)
                                .testTag("media_dot_matrix_scrubber")
                        )
                    }

                    // 3. Bottom Transport Controls Row (only real wired controls)
                    val isShuffleActive = cardMedia.shuffleMode != 0 && cardMedia.shuffleMode != -1
                    val isRepeatOne = cardMedia.repeatMode == 1
                    val isRepeatActive = cardMedia.repeatMode != 0 && cardMedia.repeatMode != -1
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(28.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (cardMedia.supportsShuffle) {
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .then(
                                        if (isInteractive) {
                                            Modifier.clickable {
                                                runCatching { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
                                                onShuffleClick()
                                            }
                                        } else Modifier
                                    )
                                    .testTag("media_dot_matrix_shuffle_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Shuffle,
                                    contentDescription = "Shuffle",
                                    tint = if (isShuffleActive) MediaLongPlayheadRed else palette.titleColor.copy(alpha = 0.88f),
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(28.dp)
                                .clip(CircleShape)
                                .then(
                                    if (isInteractive) {
                                        Modifier.clickable {
                                            runCatching { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
                                            onPreviousClick()
                                        }
                                    } else Modifier
                                )
                                .testTag("media_dot_matrix_prev_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.SkipPrevious,
                                contentDescription = "Previous track",
                                tint = palette.titleColor,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(32.dp)
                                .clip(CircleShape)
                                .then(
                                    if (isInteractive) {
                                        Modifier.clickable {
                                            runCatching { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
                                            onPlayPauseClick()
                                        }
                                    } else Modifier
                                )
                                .testTag("media_dot_matrix_play_pause_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (cardMedia.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (cardMedia.isPlaying) "Pause" else "Play",
                                tint = palette.titleColor,
                                modifier = Modifier.size(25.dp)
                            )
                        }

                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(28.dp)
                                .clip(CircleShape)
                                .then(
                                    if (isInteractive) {
                                        Modifier.clickable {
                                            runCatching { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
                                            onNextClick()
                                        }
                                    } else Modifier
                                )
                                .testTag("media_dot_matrix_next_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.SkipNext,
                                contentDescription = "Next track",
                                tint = palette.titleColor,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        if (cardMedia.supportsFavorite) {
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .then(
                                        if (isInteractive) {
                                            Modifier.clickable {
                                                runCatching { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
                                                onFavoriteClick()
                                            }
                                        } else Modifier
                                    )
                                    .testTag("media_dot_matrix_favorite_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (cardMedia.isFavorite) Icons.Default.CheckCircle else Icons.Default.AddCircle,
                                    contentDescription = if (cardMedia.isFavorite) "Saved to library" else "Add to library",
                                    tint = if (cardMedia.isFavorite) MediaLongPlayheadRed else palette.titleColor.copy(alpha = 0.92f),
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        } else if (cardMedia.supportsRepeat) {
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .then(
                                        if (isInteractive) {
                                            Modifier.clickable {
                                                runCatching { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
                                                onRepeatClick()
                                            }
                                        } else Modifier
                                    )
                                    .testTag("media_dot_matrix_repeat_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isRepeatOne) Icons.Default.RepeatOne else Icons.Default.Repeat,
                                    contentDescription = "Repeat",
                                    tint = if (isRepeatActive) MediaLongPlayheadRed else palette.titleColor.copy(alpha = 0.88f),
                                    modifier = Modifier.size(19.dp)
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
private fun DotMatrixEqualizerScrubber(
    seedKey: String,
    progress: Float,
    rows: Int,
    maxColumns: Int,
    activeDotColor: Color,
    inactiveDotColor: Color,
    unplayedTrackColor: Color,
    isInteractive: Boolean,
    onScrubStart: (Float) -> Unit,
    onScrubMove: (Float) -> Unit,
    onScrubEnd: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val amplitudes = remember(seedKey, maxColumns) {
        buildWaveformAmplitudes(seedKey, maxColumns)
    }

    Box(
        modifier = modifier.then(
            if (isInteractive) {
                Modifier.pointerInput(seedKey) {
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
        )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cols = amplitudes.size.coerceAtLeast(1)
            val lineHeight = 1.8.dp.toPx()
            val gapAboveLine = 3.dp.toPx()
            val dotAreaHeight = (size.height - lineHeight - gapAboveLine).coerceAtLeast(8f)

            val cellW = size.width / cols
            val cellH = dotAreaHeight / rows
            val radius = (minOf(cellW, cellH) * 0.36f).coerceIn(1.5f, 4.0.dp.toPx())
            val clampedProgress = progress.coerceIn(0f, 1f)
            val playheadCol = (clampedProgress * (cols - 1)).roundToInt().coerceIn(0, cols - 1)
            val playheadX = (size.width * clampedProgress).coerceIn(0f, size.width)

            for (c in 0 until cols) {
                val activeRows = (amplitudes[c] * rows).roundToInt().coerceIn(1, rows)
                val cx = cellW * c + cellW * 0.5f
                for (r in 0 until rows) {
                    val cy = dotAreaHeight - (cellH * r + cellH * 0.5f)
                    val isWithinAmp = r < activeRows
                    val dotColor = when {
                        c == playheadCol && isWithinAmp -> MediaLongPlayheadRed
                        c < playheadCol && isWithinAmp -> activeDotColor
                        else -> inactiveDotColor
                    }
                    drawCircle(
                        color = dotColor,
                        radius = radius,
                        center = Offset(cx, cy)
                    )
                }
            }

            // Bottom seek baseline: red played segment + light unplayed segment
            val lineY = size.height - lineHeight * 0.5f
            if (playheadX > 0f) {
                drawLine(
                    color = MediaLongPlayheadRed,
                    start = Offset(0f, lineY),
                    end = Offset(playheadX, lineY),
                    strokeWidth = lineHeight
                )
            }
            if (playheadX < size.width) {
                drawLine(
                    color = unplayedTrackColor,
                    start = Offset(playheadX, lineY),
                    end = Offset(size.width, lineY),
                    strokeWidth = lineHeight
                )
            }
        }
    }
}
