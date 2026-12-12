package com.example.ui.overlay

import com.example.data.MediaNotificationStyle
import com.example.ui.shape.panelTopRim
import com.example.ui.shape.panelTopRimBackground
import android.os.Build
import androidx.core.graphics.ColorUtils
import android.graphics.Color as AndroidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.filled.ThumbDownOffAlt
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.ThumbUpOffAlt
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.ui.graphics.toArgb
import android.graphics.Bitmap
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import com.example.data.PanelPreferences
import com.example.data.QsSliderTarget
import com.example.ui.components.QsProgressSlider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.palette.graphics.Palette
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.launch
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.MediaState

/**
 * Album Artwork Display Component with Kygo / Kids In Love asset fallback
 */
@Composable
fun AlbumArtworkView(
    mediaState: MediaState,
    size: Dp,
    cornerRadius: Dp,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val shape = RoundedCornerShape(cornerRadius)

    val effectiveArtwork = mediaState.artworkBitmap

    val dominantColor = remember(effectiveArtwork) {
        effectiveArtwork?.let {
            Palette.from(it).generate().dominantSwatch?.rgb?.let { color -> Color(color) }
        } ?: Color(0xFF2E3440) // Fallback
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(dominantColor),
        contentAlignment = Alignment.Center
    ) {
        if (effectiveArtwork != null) {
            Image(
                bitmap = effectiveArtwork.asImageBitmap(),
                contentDescription = "Album Artwork",
                modifier = Modifier.size(size),
                contentScale = ContentScale.Crop
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                Color(0xFF4C566A),
                                Color(0xFF2E3440)
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (mediaState.isPlaying) Icons.Default.GraphicEq else Icons.Default.MusicNote,
                    contentDescription = "Music Artwork",
                    tint = Color.White.copy(alpha = 0.9f),
                    modifier = Modifier.size(size * 0.48f)
                )
            }
        }
    }
}

/**
 * Compact Media Notification style matching the compact notification row:
 * 1. Clock icon replaced with Media artwork (circular thumbnail)
 * 2. "BBQ Timer" replaced with Song name
 * 3. "Paused 05:58.2" replaced with Artist name
 * 4. "(Swipe to stop)" replaced with Album name
 * 5. Reset icon replaced with Previous track button
 * 6. Center: Play/Pause button
 * 7. Stop icon replaced with Next track button
 */
@Composable
fun CompactMediaNotificationCard(
    mediaState: MediaState,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 16.dp,
    backgroundColor: Color = Color(0xFF353A3B),
    contentColor: Color = Color.White,
    onPlayPauseClick: () -> Unit = {},
    onPreviousClick: () -> Unit = {},
    onNextClick: () -> Unit = {},
    onCardClick: () -> Unit = {}
) {
    val isOreoStyle by PanelPreferences.isAndroidOreoStyle.collectAsState()
    val panelOuterCorner by PanelPreferences.panelOuterCorner.collectAsState()
    val panelInnerCorner by PanelPreferences.panelInnerCorner.collectAsState()
    val panelGlobalCornerEnabled by PanelPreferences.panelGlobalCornerEnabled.collectAsState()
    val effectiveCorner = if (panelGlobalCornerEnabled) panelOuterCorner else panelInnerCorner
    val cardShape = if (isOreoStyle) RoundedCornerShape(0.dp) else RoundedCornerShape(effectiveCorner.dp)
    val artworkShape = RoundedCornerShape(effectiveCorner.dp)

    val isDark = com.example.ui.theme.LocalIsDarkTheme.current
    val rawEnableContainerBlur by PanelPreferences.enableContainerBlur.collectAsState()
    val enableContainerBlur = rawEnableContainerBlur && isAndroid16FrostedGlassSupported()
    val showMediaInNotif by PanelPreferences.showMediaInNotificationContainer.collectAsState()
    val qsTransparency by PanelPreferences.qsTransparency.collectAsState()
    val notificationTransparency by PanelPreferences.notificationTransparency.collectAsState()
    val mediaTransparency = if (showMediaInNotif) notificationTransparency else qsTransparency
    val effectiveCardColor = frostedContainerColor(backgroundColor, enableContainerBlur, isDark, mediaTransparency)
    val primaryTextColor = if (isDark) Color.White else Color(0xFF1C1B1F)
    val secondaryTextColor = if (isDark) Color(0xFFB0B0B0) else Color(0xFF49454F)
    val tertiaryTextColor = if (isDark) Color(0xFF8E8E93) else Color(0xFF79747E)

    val effectiveCornerFloat = if (isOreoStyle) 0f else effectiveCorner.toFloat()

    androidx.compose.material3.Surface(
        shape = cardShape,
        color = if (enableContainerBlur) Color.Transparent else effectiveCardColor,
        border = null,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = modifier
            .fillMaxWidth()
            .reportQsCardBlurBounds(
                topCornerRadiusDp = effectiveCornerFloat,
                bottomCornerRadiusDp = effectiveCornerFloat,
                regionKey = "media_player_card",
                isVisible = enableContainerBlur
            )
            .clip(cardShape)
            .then(
                if (enableContainerBlur) {
                    Modifier.frostedGlassSurface(
                        baseColor = backgroundColor,
                        enableBlur = true,
                        isDark = isDark,
                        transparency = mediaTransparency,
                        cornerRadiusDp = effectiveCornerFloat,
                        shape = cardShape
                    )
                } else {
                    Modifier
                }
            )
            .clickable(onClick = onCardClick)
            .testTag("compact_media_notification_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 1. Artwork (44x44dp matching clock position in screenshot, outer corner size)
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(artworkShape)
                    .background(if (isDark) Color(0xFF424242) else Color(0xFFE0E0E0)),
                contentAlignment = Alignment.Center
            ) {
                if (mediaState.artworkBitmap != null) {
                    Image(
                        bitmap = mediaState.artworkBitmap.asImageBitmap(),
                        contentDescription = "Media Artwork",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.MusicNote,
                        contentDescription = "Music",
                        tint = primaryTextColor,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // 2. Metadata Column: Song name, Artist name, Album name
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = mediaState.title.ifBlank { "Track Title" },
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    color = primaryTextColor
                )
                Text(
                    text = mediaState.artist.ifBlank { "Unknown Artist" },
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    color = secondaryTextColor,
                    modifier = Modifier.padding(top = 1.dp)
                )
                val albumText = mediaState.album.ifBlank {
                    if (mediaState.appName.isNotBlank()) mediaState.appName else "Media Player"
                }
                Text(
                    text = albumText,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    color = tertiaryTextColor,
                    modifier = Modifier.padding(top = 1.dp)
                )
            }

            // 3. Control Buttons: Previous track, Play/Pause, Next track
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(
                    onClick = onPreviousClick,
                    modifier = Modifier.size(38.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.SkipPrevious,
                        contentDescription = "Previous Track",
                        tint = primaryTextColor,
                        modifier = Modifier.size(24.dp)
                    )
                }

                IconButton(
                    onClick = onPlayPauseClick,
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = if (mediaState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (mediaState.isPlaying) "Pause" else "Play",
                        tint = primaryTextColor,
                        modifier = Modifier.size(26.dp)
                    )
                }

                IconButton(
                    onClick = onNextClick,
                    modifier = Modifier.size(38.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.SkipNext,
                        contentDescription = "Next Track",
                        tint = primaryTextColor,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}

/**
 * Android QS/QQS Adaptive Media Player Component:
 * - In QQS (Compact mode): Single horizontal row below header with small artwork, title/artist, and 3 controls [Prev, Play/Pause, Next].
 * - In QS (Expanded mode): Rich layout with larger artwork, track metadata, Material You progress slider, timestamps, and 4 controls [Prev, Play/Pause, Next, Favorite].
 */
@Composable
fun AdaptiveMediaPlayerCard(
    mediaState: MediaState,
    isExpanded: Boolean,
    sessions: List<MediaState> = emptyList(),
    selectedIndex: Int = 0,
    onSelectSession: (Int) -> Unit = {},
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 16.dp,
    backgroundColor: Color = Color(0xFF353A3B),
    accentColor: Color = MaterialTheme.colorScheme.primary,
    contentColor: Color = Color.White,
    useArtworkColor: Boolean = true,
    onPlayPauseClick: () -> Unit = {},
    onPreviousClick: () -> Unit = {},
    onNextClick: () -> Unit = {},
    onFavoriteClick: () -> Unit = {},
    onRepeatClick: () -> Unit = {},
    onShuffleClick: () -> Unit = {},
    onSeek: (Float) -> Unit = {},
    onOutputDeviceClick: () -> Unit = {},
    onCloseClick: () -> Unit = {},
    onCardClick: () -> Unit = {},
    isTileMode: Boolean = false
) {
    val isAndroidOreoStyle by PanelPreferences.isAndroidOreoStyle.collectAsState()
    val isAndroidMarshmallowStyle by PanelPreferences.isAndroidMarshmallowStyle.collectAsState()
    val isAndroidKitKatStyle by PanelPreferences.isAndroidKitKatStyle.collectAsState()
    val mediaNotificationStyle by PanelPreferences.mediaNotificationStyle.collectAsState()

    val panelOuterCorner by PanelPreferences.panelOuterCorner.collectAsState()
    val panelInnerCorner by PanelPreferences.panelInnerCorner.collectAsState()
    val panelGlobalCornerEnabled by PanelPreferences.panelGlobalCornerEnabled.collectAsState()
    val isClassicStyle = isAndroidOreoStyle
    val effectiveCorner = if (panelGlobalCornerEnabled) panelOuterCorner else panelInnerCorner
    val effectiveCornerRadius = when {
        isClassicStyle -> 0.dp
        isTileMode -> cornerRadius
        else -> effectiveCorner.dp
    }
    val cardShape = if (isClassicStyle) RoundedCornerShape(0.dp) else RoundedCornerShape(effectiveCornerRadius)
    val activeSessions = if (sessions.isNotEmpty()) sessions else listOf(mediaState)
    val coroutineScope = rememberCoroutineScope()
    val pagerState = rememberPagerState(
        initialPage = selectedIndex.coerceIn(0 until activeSessions.size),
        pageCount = { activeSessions.size }
    )

    LaunchedEffect(selectedIndex) {
        if (activeSessions.size > 1 && selectedIndex in activeSessions.indices && pagerState.currentPage != selectedIndex) {
            pagerState.scrollToPage(selectedIndex)
        }
    }

    LaunchedEffect(pagerState.currentPage) {
        if (activeSessions.size > 1 && pagerState.currentPage in activeSessions.indices && pagerState.currentPage != selectedIndex) {
            onSelectSession(pagerState.currentPage)
        }
    }

    val currentHeaderState = activeSessions.getOrElse(pagerState.currentPage.coerceIn(0 until activeSessions.size)) { mediaState }

    val showMediaInNotifContainer by PanelPreferences.showMediaInNotificationContainer.collectAsState()
    if (showMediaInNotifContainer && mediaNotificationStyle == MediaNotificationStyle.COMPACT) {
        CompactMediaNotificationCard(
            mediaState = currentHeaderState,
            modifier = modifier,
            cornerRadius = effectiveCornerRadius,
            backgroundColor = backgroundColor,
            contentColor = contentColor,
            onPlayPauseClick = onPlayPauseClick,
            onPreviousClick = onPreviousClick,
            onNextClick = onNextClick,
            onCardClick = onCardClick
        )
        return
    }

    val isDark = com.example.ui.theme.LocalIsDarkTheme.current
    val playPauseColor = if (isDark) Color.White else Color.Black.copy(alpha = 0.8f)
    val progressBarStyle by PanelPreferences.progressBarStyle.collectAsState()

    val allowArtworkColor = useArtworkColor && !isAndroidKitKatStyle
    val artworkBitmap = currentHeaderState.artworkBitmap
    val artworkColor = remember(artworkBitmap, isDark, allowArtworkColor) {
        if (!allowArtworkColor) null
        else artworkBitmap?.let {
            Palette.from(it).generate().dominantSwatch?.rgb?.let { colorInt ->
                if (!isDark) {
                    // Light mode: Lighten all by 85%
                    Color(ColorUtils.blendARGB(colorInt, AndroidColor.WHITE, 0.85f))
                } else {
                    // Dark mode: Darken light colors (>0.5) by 70%
                    val luminance = ColorUtils.calculateLuminance(colorInt)
                    if (luminance > 0.5) {
                        Color(ColorUtils.blendARGB(colorInt, AndroidColor.BLACK, 0.7f))
                    } else {
                        Color(colorInt)
                    }
                }
            }
        }
    }

    val rawEnableContainerBlur by PanelPreferences.enableContainerBlur.collectAsState()
    val enableContainerBlur = rawEnableContainerBlur && isAndroid16FrostedGlassSupported()
    val showMediaInNotif by PanelPreferences.showMediaInNotificationContainer.collectAsState()
    val qsTransparency by PanelPreferences.qsTransparency.collectAsState()
    val notificationTransparency by PanelPreferences.notificationTransparency.collectAsState()
    val mediaTransparency = if (showMediaInNotif) notificationTransparency else qsTransparency
    val cardColor = frostedContainerColor(
        baseColor = artworkColor ?: backgroundColor,
        enableBlur = enableContainerBlur,
        isDark = isDark,
        transparency = mediaTransparency
    )

    val enablePanelShadows by PanelPreferences.enablePanelShadows.collectAsState()
    val enablePanelTopRim by PanelPreferences.enablePanelTopRim.collectAsState()
    val panelShadowElevation by PanelPreferences.panelShadowElevation.collectAsState()
    val panelShadowOffsetY by PanelPreferences.panelShadowOffsetY.collectAsState()
    val panelShadowAlpha by PanelPreferences.panelShadowAlpha.collectAsState()

    val shadowModifier = if (!isClassicStyle && enablePanelShadows && panelShadowElevation > 0f) {
        Modifier
            .graphicsLayer {
                clip = false
            }
            .drawBehind {
                val elevationPx = panelShadowElevation.dp.toPx()
                if (elevationPx <= 0.5f || size.width <= 0f || size.height <= 0f) return@drawBehind

                val outline = cardShape.createOutline(size, layoutDirection, this)

                val ambientBaseAlpha = if (isDark) 0.22f else 0.10f
                val keyBaseAlpha = if (isDark) 0.32f else 0.16f
                val elevationFactor = (panelShadowElevation / 8f).coerceIn(0.6f, 1.8f)
                val alphaScale = (panelShadowAlpha / 0.35f).coerceIn(0.3f, 2.5f)

                val ambientAlpha = (ambientBaseAlpha * elevationFactor * alphaScale).coerceIn(0.04f, 0.45f)
                val keyAlpha = (keyBaseAlpha * elevationFactor * alphaScale).coerceIn(0.06f, 0.55f)

                val ambientRadius = (elevationPx * 1.3f).coerceAtLeast(1f)
                val ambientOffsetY = panelShadowOffsetY.dp.toPx() + (elevationPx * 0.15f)

                val keyRadius = (elevationPx * 0.75f).coerceAtLeast(1f)
                val keyOffsetY = panelShadowOffsetY.dp.toPx() + (elevationPx * 0.55f)

                drawIntoCanvas { canvas ->
                    val paint = androidx.compose.ui.graphics.Paint()
                    val frameworkPaint = paint.asFrameworkPaint()
                    frameworkPaint.isAntiAlias = true

                    // 1. Ambient soft omnidirectional shadow
                    frameworkPaint.color = android.graphics.Color.argb((ambientAlpha * 255).toInt(), 0, 0, 0)
                    frameworkPaint.maskFilter = android.graphics.BlurMaskFilter(
                        ambientRadius,
                        android.graphics.BlurMaskFilter.Blur.NORMAL
                    )
                    canvas.save()
                    canvas.translate(0f, ambientOffsetY)
                    canvas.drawOutline(outline = outline, paint = paint)
                    canvas.restore()

                    // 2. Key directional drop shadow
                    frameworkPaint.color = android.graphics.Color.argb((keyAlpha * 255).toInt(), 0, 0, 0)
                    frameworkPaint.maskFilter = android.graphics.BlurMaskFilter(
                        keyRadius,
                        android.graphics.BlurMaskFilter.Blur.NORMAL
                    )
                    canvas.save()
                    canvas.translate(0f, keyOffsetY)
                    canvas.drawOutline(outline = outline, paint = paint)
                    canvas.restore()
                }
            }
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(shadowModifier)
    ) {
        val effectiveShape = if (isClassicStyle) RoundedCornerShape(0.dp) else cardShape
        val effectiveCornerFloat = if (isClassicStyle) 0f else effectiveCornerRadius.value
        Surface(
            shape = effectiveShape,
            color = if (enableContainerBlur) Color.Transparent else cardColor,
            border = null,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
            modifier = Modifier
                .then(if (isTileMode) Modifier.fillMaxSize() else Modifier.fillMaxWidth())
                .reportQsCardBlurBounds(
                    topCornerRadiusDp = effectiveCornerFloat,
                    bottomCornerRadiusDp = effectiveCornerFloat,
                    regionKey = "media_player_card",
                    isVisible = enableContainerBlur && !isTileMode
                )
                .panelTopRim(enabled = enablePanelTopRim, shape = effectiveShape)
                .clip(effectiveShape)
                .then(
                    if (enableContainerBlur) {
                        Modifier.frostedGlassSurface(
                            baseColor = artworkColor ?: backgroundColor,
                            enableBlur = true,
                            isDark = isDark,
                            transparency = mediaTransparency,
                            cornerRadiusDp = effectiveCornerFloat,
                            shape = effectiveShape
                        )
                    } else {
                        Modifier
                    }
                )
                .then(
                    if (isClassicStyle) {
                        Modifier.drawBehind {
                            val strokeWidth = 1.dp.toPx()
                            val lineColor = if (isDark) Color.White.copy(alpha = 0.2f) else Color.Black.copy(alpha = 0.2f)
                            drawLine(lineColor, Offset(0f, 0f), Offset(size.width, 0f), strokeWidth)
                            drawLine(lineColor, Offset(0f, size.height), Offset(size.width, size.height), strokeWidth)
                        }
                    } else Modifier
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onCardClick
                )
                .testTag(if (isExpanded) "expanded_media_card" else "compact_media_card")
        ) {
        Column(
            modifier = Modifier
                .then(if (isTileMode) Modifier.fillMaxSize() else Modifier.fillMaxWidth())
                .panelTopRimBackground(enabled = enablePanelTopRim)
                .padding(
                    start = if (isTileMode) 10.dp else 12.dp,
                    end = if (isTileMode) 10.dp else 12.dp,
                    top = if (isTileMode) 4.dp else 4.dp,
                    bottom = if (isTileMode) 4.dp else if (isExpanded) 6.dp else 5.dp
                ),
            verticalArrangement = if (isTileMode) Arrangement.SpaceBetween else Arrangement.Top
        ) {
            // 1. Top Header Row: Music Note + App Name & Output Switcher Pill & Close "X" Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // App identity (Music note icon + MUSER)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (isTileMode) 4.dp else 5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.MusicNote,
                        contentDescription = "Music App",
                        tint = contentColor.copy(alpha = 0.9f),
                        modifier = Modifier.size(
                            when {
                                isTileMode -> 12.dp
                                isExpanded -> 15.dp
                                else -> 14.dp
                            }
                        )
                    )
                    Text(
                        text = currentHeaderState.appName.uppercase(),
                        fontSize = when {
                            isTileMode -> 10.sp
                            isExpanded -> 12.sp
                            else -> 11.5.sp
                        },
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.4.sp,
                        color = contentColor.copy(alpha = 0.9f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = androidx.compose.ui.text.TextStyle(
                            platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                        )
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (isTileMode) 4.dp else 6.dp)
                ) {
                    // Output Switcher Pill ("Phone speaker")
                    Surface(
                        onClick = onOutputDeviceClick,
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.08f),
                        modifier = Modifier.testTag("media_output_switcher")
                    ) {
                        Row(
                            modifier = Modifier.padding(
                                horizontal = when {
                                    isTileMode -> 6.dp
                                    isExpanded -> 8.dp
                                    else -> 7.dp
                                },
                                vertical = when {
                                    isTileMode -> 1.5.dp
                                    isExpanded -> 2.5.dp
                                    else -> 2.dp
                                }
                            ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = if (currentHeaderState.isHeadphonesOrBluetooth) Icons.Outlined.Headphones else Icons.Outlined.PhoneAndroid,
                                contentDescription = "Audio Output",
                                tint = contentColor.copy(alpha = 0.9f),
                                modifier = Modifier.size(
                                    when {
                                        isTileMode -> 10.dp
                                        isExpanded -> 12.dp
                                        else -> 11.dp
                                    }
                                )
                            )
                            Text(
                                text = currentHeaderState.outputDevice,
                                fontSize = when {
                                    isTileMode -> 9.5.sp
                                    isExpanded -> 11.sp
                                    else -> 10.5.sp
                                },
                                fontWeight = FontWeight.Normal,
                                color = contentColor.copy(alpha = 0.9f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = androidx.compose.ui.text.TextStyle(
                                    platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                                )
                            )
                        }
                    }

                    // Close Button ("X" icon)
                    IconButton(
                        onClick = onCloseClick,
                        modifier = Modifier
                            .size(if (isTileMode) 20.dp else 24.dp)
                            .testTag("media_close_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close Media Card",
                            tint = contentColor.copy(alpha = 0.9f),
                            modifier = Modifier.size(if (isTileMode) 13.dp else 16.dp)
                        )
                    }
                }
            }

            if (!isTileMode) {
                Spacer(modifier = Modifier.height(if (isExpanded) 1.dp else 2.dp))
            }

            // 2. Horizontal Pager with horizontal drag capture & smooth snapping
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures { change, _ ->
                            change.consume()
                        }
                    },
                userScrollEnabled = activeSessions.size > 1,
                flingBehavior = PagerDefaults.flingBehavior(state = pagerState)
            ) { pageIdx ->
                val cardMedia = activeSessions.getOrElse(pageIdx) { mediaState }

                if (!isExpanded) {
                    // COMPACT / QQS MODE: Single Horizontal Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AlbumArtworkView(
                            mediaState = cardMedia,
                            size = 48.dp,
                            cornerRadius = 10.dp
                        )

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = cardMedia.title,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = contentColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(1.dp))
                            Text(
                                text = cardMedia.artist,
                                fontSize = 12.5.sp,
                                color = contentColor.copy(alpha = 0.7f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            IconButton(
                                onClick = onPreviousClick,
                                modifier = Modifier
                                    .size(36.dp)
                                    .testTag("compact_media_prev")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SkipPrevious,
                                    contentDescription = "Previous Track",
                                    tint = contentColor.copy(alpha = 0.9f),
                                    modifier = Modifier.size(22.dp)
                                )
                            }

                            IconButton(
                                onClick = onPlayPauseClick,
                                modifier = Modifier
                                    .size(40.dp)
                                    .testTag("compact_media_play_pause")
                            ) {
                                Icon(
                                    imageVector = if (cardMedia.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = if (cardMedia.isPlaying) "Pause" else "Play",
                                    tint = playPauseColor,
                                    modifier = Modifier.size(28.dp)
                                )
                            }

                            IconButton(
                                onClick = onNextClick,
                                modifier = Modifier
                                    .size(36.dp)
                                    .testTag("compact_media_skip_next")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SkipNext,
                                    contentDescription = "Skip Next",
                                    tint = contentColor.copy(alpha = 0.9f),
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                } else {
                    // EXPANDED / FULL QS MODE (supports compact tile sizing when isTileMode = true)
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(if (isTileMode) 1.dp else 0.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(if (isTileMode) 8.dp else 10.dp)
                        ) {
                            AlbumArtworkView(
                                mediaState = cardMedia,
                                size = if (isTileMode) 36.dp else 52.dp,
                                cornerRadius = if (isTileMode) 8.dp else 10.dp
                            )

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = cardMedia.title,
                                    fontSize = if (isTileMode) 13.sp else 15.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = contentColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = androidx.compose.ui.text.TextStyle(
                                        platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                                    )
                                )
                                Spacer(modifier = Modifier.height(if (isTileMode) 2.dp else 1.dp))
                                Text(
                                    text = cardMedia.artist,
                                    fontSize = if (isTileMode) 10.5.sp else 12.5.sp,
                                    color = contentColor.copy(alpha = 0.65f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = androidx.compose.ui.text.TextStyle(
                                        platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                                    )
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(if (isTileMode) 2.dp else 6.dp))

                        var isDraggingCardSlider by remember { mutableStateOf(false) }
                        var cardLocalProgress by remember { mutableFloatStateOf(cardMedia.progress) }

                        LaunchedEffect(cardMedia.progress) {
                            if (!isDraggingCardSlider) {
                                cardLocalProgress = cardMedia.progress
                            }
                        }

                        val displayCardProgress = if (isDraggingCardSlider) cardLocalProgress else cardMedia.progress.coerceIn(0f, 1f)

                        val inactiveTrackColor = contentColor.copy(alpha = 0.22f)
                        QsProgressSlider(
                            value = displayCardProgress,
                            onValueChange = {
                                isDraggingCardSlider = true
                                cardLocalProgress = it
                            },
                            onValueChangeFinished = {
                                isDraggingCardSlider = false
                                onSeek(cardLocalProgress)
                            },
                            sliderTarget = QsSliderTarget.MEDIA,
                            isPlaying = cardMedia.isPlaying,
                            activeColor = accentColor,
                            inactiveColor = inactiveTrackColor,
                            thumbColor = accentColor,
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(if (isTileMode) Modifier.height(22.dp) else Modifier)
                                .testTag("media_progress_slider")
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = cardMedia.formattedCurrentTime,
                                fontSize = if (isTileMode) 9.5.sp else 11.sp,
                                fontWeight = FontWeight.Normal,
                                color = contentColor.copy(alpha = 0.75f),
                                style = androidx.compose.ui.text.TextStyle(
                                    platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                                )
                            )
                            Text(
                                text = cardMedia.formattedTotalTime,
                                fontSize = if (isTileMode) 9.5.sp else 11.sp,
                                fontWeight = FontWeight.Normal,
                                color = contentColor.copy(alpha = 0.75f),
                                style = androidx.compose.ui.text.TextStyle(
                                    platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                                )
                            )
                        }

                        if (!isTileMode) {
                            Spacer(modifier = Modifier.height(2.dp))
                        }

                        val ctrlBtnSize = if (isTileMode) 28.dp else 34.dp
                        val playBtnSize = if (isTileMode) 30.dp else 38.dp
                        val skipIconSize = if (isTileMode) 18.dp else 22.dp
                        val playIconSize = if (isTileMode) 22.dp else 28.dp
                        val secondaryIconSize = if (isTileMode) 16.dp else 19.dp

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (cardMedia.supportsShuffle) {
                                val isShuffleActive = cardMedia.shuffleMode != 0 && cardMedia.shuffleMode != -1
                                IconButton(
                                    onClick = onShuffleClick,
                                    modifier = Modifier
                                        .size(ctrlBtnSize)
                                        .testTag("media_control_shuffle")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Shuffle,
                                        contentDescription = "Shuffle",
                                        tint = if (isShuffleActive) accentColor else contentColor.copy(alpha = 0.5f),
                                        modifier = Modifier.size(secondaryIconSize)
                                    )
                                }
                            }

                            IconButton(
                                onClick = onPreviousClick,
                                modifier = Modifier
                                    .size(ctrlBtnSize)
                                    .testTag("media_control_previous")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SkipPrevious,
                                    contentDescription = "Previous Track",
                                    tint = contentColor.copy(alpha = 0.9f),
                                    modifier = Modifier.size(skipIconSize)
                                )
                            }

                            IconButton(
                                onClick = onPlayPauseClick,
                                modifier = Modifier
                                    .size(playBtnSize)
                                    .testTag("media_control_play_pause")
                            ) {
                                Icon(
                                    imageVector = if (cardMedia.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = if (cardMedia.isPlaying) "Pause" else "Play",
                                    tint = playPauseColor,
                                    modifier = Modifier.size(playIconSize)
                                )
                            }

                            IconButton(
                                onClick = onNextClick,
                                modifier = Modifier
                                    .size(ctrlBtnSize)
                                    .testTag("media_control_next")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SkipNext,
                                    contentDescription = "Next Track",
                                    tint = contentColor.copy(alpha = 0.9f),
                                    modifier = Modifier.size(skipIconSize)
                                )
                            }

                            if (cardMedia.supportsRepeat) {
                                val isRepeatOne = cardMedia.repeatMode == 1
                                val isRepeatActive = cardMedia.repeatMode != 0 && cardMedia.repeatMode != -1
                                IconButton(
                                    onClick = onRepeatClick,
                                    modifier = Modifier
                                        .size(ctrlBtnSize)
                                        .testTag("media_control_repeat")
                                ) {
                                    Icon(
                                        imageVector = if (isRepeatOne) Icons.Default.RepeatOne else Icons.Default.Repeat,
                                        contentDescription = "Repeat",
                                        tint = if (isRepeatActive) accentColor else contentColor.copy(alpha = 0.5f),
                                        modifier = Modifier.size(secondaryIconSize)
                                    )
                                }
                            }

                            if (cardMedia.supportsFavorite) {
                                IconButton(
                                    onClick = onFavoriteClick,
                                    modifier = Modifier
                                        .size(ctrlBtnSize)
                                        .testTag("media_control_favorite")
                                ) {
                                    Icon(
                                        painter = androidx.compose.ui.res.painterResource(
                                            if (cardMedia.isFavorite) com.example.R.drawable.ic_heart_filled else com.example.R.drawable.ic_heart_outline
                                        ),
                                        contentDescription = if (cardMedia.isFavorite) "Liked" else "Like",
                                        tint = if (cardMedia.isFavorite) accentColor else contentColor.copy(alpha = 0.9f),
                                        modifier = Modifier.size(if (isTileMode) 16.dp else 20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. Repositioned Session Indicator Dots to Bottom Layout (Below controls)
            if (activeSessions.size > 1) {
                Spacer(modifier = Modifier.height(if (isTileMode) 2.dp else 6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = if (isTileMode) 0.dp else 2.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(if (isTileMode) 4.dp else 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        activeSessions.forEachIndexed { idx, _ ->
                            val isSelected = idx == pagerState.currentPage
                            val dotHeight = if (isTileMode) 4.dp else 6.dp
                            val chipWidth = if (isSelected) (if (isTileMode) 14.dp else 18.dp) else dotHeight
                            val chipColor = if (isSelected) accentColor else contentColor.copy(alpha = 0.35f)

                            Box(
                                modifier = Modifier
                                    .height(dotHeight)
                                    .width(chipWidth)
                                    .clip(CircleShape)
                                    .background(chipColor)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null
                                    ) {
                                        coroutineScope.launch {
                                            pagerState.scrollToPage(idx)
                                        }
                                        onSelectSession(idx)
                                    }
                                    .testTag("media_session_dot_$idx")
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
 * Standard Expanded Media Card wrapper for backwards-compatibility and direct usage.
 */
@Composable
fun ExpandedMediaCard(
    mediaState: MediaState,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    backgroundColor: Color = Color(0xFF353A3B),
    accentColor: Color = MaterialTheme.colorScheme.primary,
    contentColor: Color = Color.White,
    onPlayPauseClick: () -> Unit = {},
    onPreviousClick: () -> Unit = {},
    onNextClick: () -> Unit = {},
    onFavoriteClick: () -> Unit = {},
    onRepeatClick: () -> Unit = {},
    onShuffleClick: () -> Unit = {},
    onSeek: (Float) -> Unit = {},
    onOutputDeviceClick: () -> Unit = {},
    onCardClick: () -> Unit = {}
) {
    AdaptiveMediaPlayerCard(
        mediaState = mediaState,
        isExpanded = true,
        modifier = modifier,
        cornerRadius = cornerRadius,
        backgroundColor = backgroundColor,
        accentColor = accentColor,
        contentColor = contentColor,
        onPlayPauseClick = onPlayPauseClick,
        onPreviousClick = onPreviousClick,
        onNextClick = onNextClick,
        onFavoriteClick = onFavoriteClick,
        onRepeatClick = onRepeatClick,
        onShuffleClick = onShuffleClick,
        onSeek = onSeek,
        onOutputDeviceClick = onOutputDeviceClick,
        onCardClick = onCardClick
    )
}

/**
 * Standard Compact Media Card wrapper.
 */
@Composable
fun CompactMediaTile(
    mediaState: MediaState,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 16.dp,
    backgroundColor: Color = Color(0xFF353A3B),
    accentColor: Color = MaterialTheme.colorScheme.primary,
    contentColor: Color = Color.White,
    onPlayPauseClick: () -> Unit = {},
    onPreviousClick: () -> Unit = {},
    onNextClick: () -> Unit = {},
    onTileClick: () -> Unit = {}
) {
    AdaptiveMediaPlayerCard(
        mediaState = mediaState,
        isExpanded = false,
        modifier = modifier,
        cornerRadius = cornerRadius,
        backgroundColor = backgroundColor,
        accentColor = accentColor,
        contentColor = contentColor,
        onPlayPauseClick = onPlayPauseClick,
        onPreviousClick = onPreviousClick,
        onNextClick = onNextClick,
        onCardClick = onTileClick
    )
}

/**
 * Android Q Beta 2 Style Music Player Notification Card (Placed inside Notifications Container)
 */
@Composable
fun AndroidQMediaNotificationCard(
    mediaState: MediaState,
    modifier: Modifier = Modifier,
    shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(16.dp),
    onPlayPauseClick: () -> Unit = {},
    onPreviousClick: () -> Unit = {},
    onNextClick: () -> Unit = {},
    onShuffleClick: () -> Unit = {},
    onRepeatClick: () -> Unit = {},
    onFavoriteClick: () -> Unit = {},
    onSeek: (Float) -> Unit = {},
    onCloseClick: () -> Unit = {},
    onCardClick: () -> Unit = {}
) {
    val context = LocalContext.current
    var isSeekBarVisible by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(true) }
    var isDraggingSlider by remember { mutableStateOf(false) }
    var localProgress by remember { mutableFloatStateOf(mediaState.progress) }

    LaunchedEffect(mediaState.progress) {
        if (!isDraggingSlider) {
            localProgress = mediaState.progress
        }
    }

    // Dynamic background and precise accents extracted from album art using Palette
    val artwork = mediaState.artworkBitmap
    val palette = remember(artwork) {
        artwork?.let {
            Palette.from(it)
                .maximumColorCount(32)
                .clearFilters()
                .generate()
        }
    }
    val isDark = com.example.ui.theme.LocalIsDarkTheme.current
    val extractedColors = remember(artwork, palette, isDark) {
        if (artwork != null) {
            extractAndroidQNotificationColors(artwork, palette)
        } else {
            val neutralBg = if (isDark) Color(0xFF25262B) else Color(0xFFEAEBEF)
            val neutralAccent = if (isDark) Color(0xFFE5B15D) else Color(0xFF1A56DB)
            MediaNotificationColors(backgroundColor = neutralBg, accentColor = neutralAccent)
        }
    }
    val cardBgColor = extractedColors.backgroundColor
    val accentColor = extractedColors.accentColor
    val subTextColor = remember(accentColor) {
        accentColor.copy(alpha = 0.80f)
    }

    // Dynamic App Source & Icon
    val displayAppName = remember(mediaState.appName, mediaState.packageName) {
        if (mediaState.appName.isNotBlank() && mediaState.appName != "MUSER") {
            mediaState.appName
        } else if (mediaState.packageName.isNotBlank()) {
            try {
                val pm = context.packageManager
                val info = pm.getApplicationInfo(mediaState.packageName, 0)
                pm.getApplicationLabel(info).toString()
            } catch (e: Exception) {
                "Music Player"
            }
        } else {
            "Music Player"
        }
    }

    val appIconBitmap = remember(mediaState.packageName) {
        if (mediaState.packageName.isNotBlank()) {
            try {
                val pm = context.packageManager
                val drawable = pm.getApplicationIcon(mediaState.packageName)
                val bmp = Bitmap.createBitmap(
                    drawable.intrinsicWidth.coerceAtLeast(48),
                    drawable.intrinsicHeight.coerceAtLeast(48),
                    Bitmap.Config.ARGB_8888
                )
                val canvas = android.graphics.Canvas(bmp)
                drawable.setBounds(0, 0, canvas.width, canvas.height)
                drawable.draw(canvas)
                bmp
            } catch (e: Exception) {
                null
            }
        } else null
    }

    val displayTitle = mediaState.title.ifBlank { "Track Title" }
    val displayArtist = mediaState.artist.ifBlank { "" }

    val isClassicStyle = PanelPreferences.isClassicStyle(context)
    val effectiveShape = if (isClassicStyle) RoundedCornerShape(0.dp) else shape
    val effectiveElevation = if (isClassicStyle) 0.dp else 2.dp

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(effectiveShape)
            .clickable { onCardClick() }
            .testTag("android_q_media_notification_card"),
        shape = effectiveShape,
        color = cardBgColor,
        shadowElevation = effectiveElevation
    ) {
        Box(
            modifier = Modifier.fillMaxWidth()
        ) {
            // Album art covering the WHOLE right side, without any extra paddings
            Box(
                modifier = Modifier.matchParentSize()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(130.dp)
                        .align(Alignment.CenterEnd)
                ) {
                    if (artwork != null) {
                        Image(
                            bitmap = artwork.asImageBitmap(),
                            contentDescription = "Album Art",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            cardBgColor,
                                            cardBgColor.copy(alpha = 0.8f),
                                            cardBgColor.copy(alpha = 0.3f),
                                            Color.Transparent
                                        )
                                    )
                                )
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(accentColor.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.MusicNote,
                                contentDescription = null,
                                tint = accentColor.copy(alpha = 0.35f),
                                modifier = Modifier.size(44.dp)
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // 1. Top Bar: App Badge + Name + Hide/Show Seekbar Arrow + Close Button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        if (appIconBitmap != null) {
                            Image(
                                bitmap = appIconBitmap.asImageBitmap(),
                                contentDescription = displayAppName,
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(CircleShape)
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(accentColor),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = null,
                                    tint = cardBgColor,
                                    modifier = Modifier.size(11.dp)
                                )
                            }
                        }

                        Text(
                            text = displayAppName,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = accentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        // Arrow toggles seekbar visibility
                        IconButton(
                            onClick = { isSeekBarVisible = !isSeekBarVisible },
                            modifier = Modifier
                                .size(28.dp)
                                .testTag("android_q_media_toggle_seekbar_btn")
                        ) {
                            Icon(
                                imageVector = if (isSeekBarVisible) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                contentDescription = if (isSeekBarVisible) "Hide Seekbar" else "Show Seekbar",
                                tint = accentColor,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        // Close button ("X" icon) right next to expand/collapse icon
                        IconButton(
                            onClick = onCloseClick,
                            modifier = Modifier
                                .size(28.dp)
                                .testTag("android_q_media_close_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close Media Card",
                                tint = accentColor,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // 2. Song Title & Artist
                Column(
                    modifier = Modifier.fillMaxWidth(0.68f),
                    verticalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    Text(
                        text = displayTitle,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = accentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (displayArtist.isNotBlank()) {
                        Text(
                            text = displayArtist,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = subTextColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // 3. Playback Control Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(0.72f),
                    horizontalArrangement = Arrangement.spacedBy(2.dp, Alignment.Start),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Dynamically shown Shuffle button
                    if (mediaState.supportsShuffle) {
                        IconButton(
                            onClick = onShuffleClick,
                            modifier = Modifier
                                .size(30.dp)
                                .testTag("android_q_media_shuffle_btn")
                        ) {
                            val isShuffleActive = mediaState.shuffleMode != 0 && mediaState.shuffleMode != -1
                            Icon(
                                imageVector = Icons.Default.Shuffle,
                                contentDescription = "Shuffle",
                                tint = if (isShuffleActive) accentColor else subTextColor.copy(alpha = 0.45f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // Previous Button
                    IconButton(
                        onClick = onPreviousClick,
                        modifier = Modifier
                            .size(32.dp)
                            .testTag("android_q_media_prev_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.SkipPrevious,
                            contentDescription = "Previous",
                            tint = accentColor,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    // Play / Pause Button
                    IconButton(
                        onClick = onPlayPauseClick,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("android_q_media_play_pause_btn")
                    ) {
                        Icon(
                            imageVector = if (mediaState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (mediaState.isPlaying) "Pause" else "Play",
                            tint = accentColor,
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    // Next Button
                    IconButton(
                        onClick = onNextClick,
                        modifier = Modifier
                            .size(32.dp)
                            .testTag("android_q_media_next_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.SkipNext,
                            contentDescription = "Next",
                            tint = accentColor,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    // Dynamically shown Repeat button
                    if (mediaState.supportsRepeat) {
                        IconButton(
                            onClick = onRepeatClick,
                            modifier = Modifier
                                .size(30.dp)
                                .testTag("android_q_media_repeat_btn")
                        ) {
                            val isRepeatActive = mediaState.repeatMode != 0 && mediaState.repeatMode != -1
                            Icon(
                                imageVector = if (mediaState.repeatMode == 1) Icons.Default.RepeatOne else Icons.Default.Repeat,
                                contentDescription = "Repeat",
                                tint = if (isRepeatActive) accentColor else subTextColor.copy(alpha = 0.45f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // Dynamically shown Like button
                    if (mediaState.supportsFavorite) {
                        IconButton(
                            onClick = onFavoriteClick,
                            modifier = Modifier
                                .size(30.dp)
                                .testTag("android_q_media_like_btn")
                        ) {
                            Icon(
                                imageVector = if (mediaState.isFavorite) Icons.Default.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = if (mediaState.isFavorite) "Liked" else "Like",
                                tint = if (mediaState.isFavorite) accentColor else subTextColor.copy(alpha = 0.6f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // 4. Collapsible Progress Slider & Timestamps (Full Width on top of artwork)
                AnimatedVisibility(
                    visible = isSeekBarVisible,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        val displayProgress = if (isDraggingSlider) localProgress else mediaState.progress.coerceIn(0f, 1f)

                        QsProgressSlider(
                            value = displayProgress,
                            onValueChange = {
                                isDraggingSlider = true
                                localProgress = it
                            },
                            onValueChangeFinished = {
                                isDraggingSlider = false
                                onSeek(localProgress)
                            },
                            sliderTarget = QsSliderTarget.MEDIA,
                            isPlaying = mediaState.isPlaying,
                            activeColor = accentColor,
                            inactiveColor = accentColor.copy(alpha = 0.25f),
                            thumbColor = accentColor,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("android_q_media_progress_slider")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val currMs = if (isDraggingSlider) (displayProgress * mediaState.totalDurationMs).toLong() else mediaState.currentPositionMs
                            Text(
                                text = MediaState.formatDuration(currMs),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = accentColor
                            )
                            Text(
                                text = if (mediaState.totalDurationMs > 0) mediaState.formattedTotalTime else "--:--",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = accentColor
                            )
                        }
                    }
                }
            }
        }
    }
}

data class MediaNotificationColors(
    val backgroundColor: Color,
    val accentColor: Color
)

/**
 * Trims black or near-black letterbox lines from the top and bottom of an artwork bitmap
 * so that black border lines are ignored during color extraction.
 */
fun trimTopBottomBlackLines(bitmap: Bitmap): Bitmap {
    if (bitmap.width <= 0 || bitmap.height <= 0) return bitmap
    try {
        val swBitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && bitmap.config == Bitmap.Config.HARDWARE) {
            bitmap.copy(Bitmap.Config.ARGB_8888, false)
        } else {
            bitmap
        } ?: return bitmap

        val width = swBitmap.width
        val height = swBitmap.height

        fun isRowBlack(y: Int): Boolean {
            val stepX = maxOf(1, width / 20)
            var darkPixelCount = 0
            var sampledCount = 0
            for (x in 0 until width step stepX) {
                val pixel = swBitmap.getPixel(x, y)
                val alpha = (pixel ushr 24) and 0xFF
                if (alpha >= 50) {
                    val lum = ColorUtils.calculateLuminance(pixel)
                    val r = (pixel ushr 16) and 0xFF
                    val g = (pixel ushr 8) and 0xFF
                    val b = pixel and 0xFF
                    // Near-black check: luminance < 0.05 or RGB <= 18
                    if (lum < 0.05f || (r <= 18 && g <= 18 && b <= 18)) {
                        darkPixelCount++
                    }
                }
                sampledCount++
            }
            return sampledCount > 0 && (darkPixelCount.toFloat() / sampledCount) >= 0.85f
        }

        var top = 0
        val maxTrimY = (height * 0.35f).toInt()
        while (top < maxTrimY && isRowBlack(top)) {
            top++
        }

        var bottom = height - 1
        val minBottomY = height - 1 - maxTrimY
        while (bottom > minBottomY && isRowBlack(bottom)) {
            bottom--
        }

        if (top > 0 || bottom < height - 1) {
            val croppedHeight = bottom - top + 1
            if (croppedHeight >= 10 && croppedHeight <= height) {
                return Bitmap.createBitmap(swBitmap, 0, top, width, croppedHeight)
            }
        }
        return swBitmap
    } catch (_: Exception) {
        return bitmap
    }
}

/**
 * Extracts precise background and accent colors for the Android Q media notification design.
 *
 * Rules:
 * 1. Background color (backgroundColor):
 *    - Accurately captures artwork canvas / dominant tone.
 *    - Black canvas (e.g. black with red artwork) -> pure black / dark canvas.
 *    - White canvas (e.g. white with blue artwork) -> pure white / light canvas.
 *    - Preserves gradient blend with artwork left edge.
 * 2. Accent color (accentColor for labels, buttons, seekbar):
 *    - When artwork has a single colorful accent (e.g. red on black, or blue on white), extracts that accent.
 *    - When artwork has multiple distinct colorful hues (e.g. Kygo with cyan & yellow), extracts the second most colorful color.
 *    - Enforces contrast: bright & vivid on dark backgrounds, deep & saturated on light backgrounds.
 */
fun extractAndroidQNotificationColors(
    bitmap: Bitmap?,
    palette: Palette?
): MediaNotificationColors {
    val trimmedBitmap = bitmap?.let { trimTopBottomBlackLines(it) }
    val effectivePalette = if (trimmedBitmap != null && trimmedBitmap != bitmap) {
        Palette.from(trimmedBitmap)
            .maximumColorCount(32)
            .clearFilters()
            .generate()
    } else {
        palette ?: trimmedBitmap?.let {
            Palette.from(it)
                .maximumColorCount(32)
                .clearFilters()
                .generate()
        }
    }

    val cardBgColor = extractNotificationBackgroundColor(trimmedBitmap, effectivePalette)
    val bgArgb = cardBgColor.toArgb()
    val bgLuminance = ColorUtils.calculateLuminance(bgArgb)
    val isDarkBg = bgLuminance < 0.5f

    val accentColor = extractNotificationAccentColor(effectivePalette, isDarkBg, bgArgb)

    return MediaNotificationColors(
        backgroundColor = cardBgColor,
        accentColor = accentColor
    )
}

fun extractNotificationBackgroundColor(bitmap: Bitmap?, palette: Palette?): Color {
    var edgeLuminanceAvg: Float? = null
    var edgeSampleCount = 0
    var edgeLumSum = 0.0

    if (bitmap != null && bitmap.width > 0 && bitmap.height > 0) {
        try {
            val swBitmap = if (bitmap.config == Bitmap.Config.HARDWARE) {
                bitmap.copy(Bitmap.Config.ARGB_8888, false)
            } else {
                bitmap
            }
            if (swBitmap != null) {
                val stepY = maxOf(1, swBitmap.height / 8)
                for (y in 0 until swBitmap.height step stepY) {
                    val pixel = swBitmap.getPixel(0, y)
                    val alpha = (pixel ushr 24) and 0xFF
                    if (alpha >= 50) {
                        edgeLumSum += ColorUtils.calculateLuminance(pixel)
                        edgeSampleCount++
                    }
                }
                val cornerTopRight = swBitmap.getPixel(swBitmap.width - 1, 0)
                val cornerBottomRight = swBitmap.getPixel(swBitmap.width - 1, swBitmap.height - 1)
                val alphaTR = (cornerTopRight ushr 24) and 0xFF
                val alphaBR = (cornerBottomRight ushr 24) and 0xFF
                if (alphaTR >= 50) {
                    edgeLumSum += ColorUtils.calculateLuminance(cornerTopRight)
                    edgeSampleCount++
                }
                if (alphaBR >= 50) {
                    edgeLumSum += ColorUtils.calculateLuminance(cornerBottomRight)
                    edgeSampleCount++
                }

                if (edgeSampleCount > 0) {
                    edgeLuminanceAvg = (edgeLumSum / edgeSampleCount).toFloat()
                }
            }
        } catch (_: Exception) {
            // Safe fallback if bitmap sampling fails
        }
    }

    val dominantSwatch = palette?.dominantSwatch

    // If edge sampling clearly indicates black canvas (luminance < 0.08)
    if (edgeLuminanceAvg != null && edgeLuminanceAvg < 0.08f) {
        return Color(0xFF000000)
    }
    // If edge sampling clearly indicates white canvas (luminance > 0.88)
    if (edgeLuminanceAvg != null && edgeLuminanceAvg > 0.88f) {
        return Color(0xFFFFFFFF)
    }

    if (dominantSwatch != null) {
        val domLum = ColorUtils.calculateLuminance(dominantSwatch.rgb).toFloat()
        // Pure black or near-black dominant canvas
        if (domLum < 0.04f) {
            val r = android.graphics.Color.red(dominantSwatch.rgb)
            val g = android.graphics.Color.green(dominantSwatch.rgb)
            val b = android.graphics.Color.blue(dominantSwatch.rgb)
            if (r <= 14 && g <= 14 && b <= 14) {
                return Color(0xFF000000)
            }
            return Color(dominantSwatch.rgb)
        }
        // Pure white or near-white dominant canvas
        if (domLum > 0.88f) {
            val r = android.graphics.Color.red(dominantSwatch.rgb)
            val g = android.graphics.Color.green(dominantSwatch.rgb)
            val b = android.graphics.Color.blue(dominantSwatch.rgb)
            if (r >= 242 && g >= 242 && b >= 242) {
                return Color(0xFFFFFFFF)
            }
            return Color(dominantSwatch.rgb)
        }

        // Mid-tones: check edge average if available
        if (edgeLuminanceAvg != null) {
            if (edgeLuminanceAvg < 0.12f) return Color(0xFF000000)
            if (edgeLuminanceAvg > 0.82f) return Color(0xFFFFFFFF)
        }

        val domHsl = dominantSwatch.hsl
        return if (domHsl[2] < 0.22f) {
            Color(dominantSwatch.rgb)
        } else if (domHsl[2] > 0.78f) {
            Color(dominantSwatch.rgb)
        } else {
            palette.darkMutedSwatch?.rgb?.let { Color(it) }
                ?: palette.mutedSwatch?.rgb?.let { Color(it) }
                ?: Color(dominantSwatch.rgb)
        }
    }

    return Color(0xFF121212)
}

fun extractNotificationAccentColor(
    palette: Palette?,
    isDarkBg: Boolean,
    bgArgb: Int
): Color {
    if (palette == null) {
        return if (isDarkBg) Color(0xFFE5B15D) else Color(0xFF1A56DB)
    }

    val swatches = palette.swatches
    if (swatches.isEmpty()) {
        val fallbackInt = if (isDarkBg) {
            palette.vibrantSwatch?.rgb ?: palette.lightVibrantSwatch?.rgb ?: 0xFFE5B15D.toInt()
        } else {
            palette.darkVibrantSwatch?.rgb ?: palette.vibrantSwatch?.rgb ?: 0xFF1A56DB.toInt()
        }
        return Color(fallbackInt)
    }

    // Filter swatches that have noticeable saturation and some contrast with the background
    val colorfulCandidates = swatches.filter { swatch ->
        val s = swatch.hsl[1]
        val contrast = ColorUtils.calculateContrast(swatch.rgb, bgArgb)
        s >= 0.15f && contrast >= 1.5
    }.sortedByDescending { it.hsl[1] } // highest saturation first

    if (colorfulCandidates.isEmpty()) {
        // Monochrome fallback
        return if (isDarkBg) Color(0xFFF2F2F2) else Color(0xFF1C1C1E)
    }

    val mostColorful = colorfulCandidates.first()

    // Check for a second distinct colorful hue (>= 25 degrees hue difference)
    val distinctHueCandidates = colorfulCandidates.filter { swatch ->
        val h1 = mostColorful.hsl[0]
        val h2 = swatch.hsl[0]
        val diff = kotlin.math.abs(h1 - h2)
        val hueDistance = kotlin.math.min(diff, 360f - diff)
        hueDistance >= 25f
    }

    // If multiple distinct colorful hues exist (like Kygo), choose the second distinct colorful hue.
    // Otherwise (like black+red or white+blue where all colorful pixels share the same hue family),
    // choose that primary colorful hue!
    val chosenSwatch = if (distinctHueCandidates.isNotEmpty()) {
        distinctHueCandidates.first()
    } else {
        mostColorful
    }

    // Ensure legibility and contrast against the card background:
    // Dark bg -> bright, vivid accent (lightness >= 0.50)
    // Light bg -> deep, saturated accent (lightness <= 0.42)
    val hsl = chosenSwatch.hsl.clone()
    if (isDarkBg) {
        if (hsl[2] < 0.48f) {
            hsl[2] = 0.52f
        }
        if (hsl[1] < 0.65f) {
            hsl[1] = 0.75f
        }
    } else {
        if (hsl[2] > 0.44f) {
            hsl[2] = 0.40f
        }
        if (hsl[1] < 0.65f) {
            hsl[1] = 0.75f
        }
    }

    return Color(ColorUtils.HSLToColor(hsl))
}

/**
 * Extracts the second most colorful (vibrant and distinct) color from the Palette.
 * Maintained as a compatibility helper.
 */
fun extractSecondMostColorfulColor(palette: Palette?): Color {
    return extractNotificationAccentColor(palette, isDarkBg = true, bgArgb = android.graphics.Color.BLACK)
}
