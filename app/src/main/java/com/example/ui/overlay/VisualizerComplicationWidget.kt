package com.example.ui.overlay

import android.content.Context
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.LargeTileCustomStyle
import com.example.model.QsTileModel
import com.example.model.ResolvedVisualizerConfig
import com.example.model.VisualizerComplicationStyle
import com.example.model.VisualizerDensityLevel
import com.example.service.AudioVisualizerCaptureEngine
import com.example.service.AudioVisualizerFrame
import com.example.service.MediaSessionManagerHelper
import com.example.service.sampleSpectrumBand
import com.example.service.sampleWaveformAmplitude
import com.example.ui.theme.LocalIsDarkTheme
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Pure helper computing responsive spectrum bar count from available width and density level.
 */
fun computeVisualizerBarCount(
    widthDp: Float,
    density: VisualizerDensityLevel,
    isRadial: Boolean = false
): Int {
    if (isRadial) {
        val base = when (density) {
            VisualizerDensityLevel.MINIMAL -> 14
            VisualizerDensityLevel.BALANCED -> 22
            VisualizerDensityLevel.DENSE -> 30
        }
        return if (widthDp < 72f) (base * 0.72f).roundToInt().coerceIn(10, 24) else base
    }
    val stepDp = when (density) {
        VisualizerDensityLevel.MINIMAL -> 15f
        VisualizerDensityLevel.BALANCED -> 10.5f
        VisualizerDensityLevel.DENSE -> 7.5f
    }
    return (widthDp / stepDp).roundToInt().coerceIn(5, 32)
}

@Composable
fun rememberRequestAudioPermissionAction(): () -> Unit {
    val context = LocalContext.current
    val registryOwner = androidx.activity.compose.LocalActivityResultRegistryOwner.current
    if (registryOwner != null) {
        val launcher = androidx.activity.compose.rememberLauncherForActivityResult(
            contract = androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
        ) {
            AudioVisualizerCaptureEngine.onSystemPermissionResult(context)
        }
        return {
            runCatching {
                launcher.launch(android.Manifest.permission.RECORD_AUDIO)
            }.onFailure {
                AudioVisualizerCaptureEngine.requestAudioPermission(context)
            }
        }
    }
    return { AudioVisualizerCaptureEngine.requestAudioPermission(context) }
}

/**
 * Grid-cell wrapper for the Visualizer Complication (`comp_visualizer`).
 * Captures real-time output-mix FFT spectrum & waveform frames via [AudioVisualizerCaptureEngine]
 * when audio is playing and `RECORD_AUDIO` permission is granted.
 */
@Composable
fun VisualizerComplicationGridCell(
    tile: QsTileModel,
    config: ResolvedVisualizerConfig,
    cornerDp: Float,
    accentColor: Color,
    inactiveTrackColor: Color,
    isInteractive: Boolean,
    largeTileStyle: LargeTileCustomStyle?,
    tileWidth: Dp,
    tileHeight: Dp,
    shapeWidth: Dp,
    shapeHeight: Dp,
    spectrumOverride: AudioVisualizerFrame? = null,
    trackTitleOverride: String? = null,
    onRequestAudioPermission: (() -> Unit)? = null,
    onClick: () -> Unit = {},
    onLongClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val mediaState by MediaSessionManagerHelper.mediaState.collectAsState()
    val liveFrame by AudioVisualizerCaptureEngine.frame.collectAsState()

    val consumerToken = remember(tile.id) {
        "vis_${tile.id}_${java.util.UUID.randomUUID()}"
    }
    if (spectrumOverride == null) {
        DisposableEffect(context, consumerToken) {
            AudioVisualizerCaptureEngine.acquireConsumer(context, consumerToken)
            onDispose {
                AudioVisualizerCaptureEngine.releaseConsumer(consumerToken)
            }
        }
    }

    val effectiveFrame = spectrumOverride ?: liveFrame
    val realSessionPlaying = remember(mediaState) {
        MediaSessionManagerHelper.hasRealPlayingMedia()
    }
    val isPlaybackActive = effectiveFrame.isPlaybackActive ||
        (spectrumOverride == null && realSessionPlaying)
    val isLiveVisualizing = isPlaybackActive &&
        effectiveFrame.hasPermission &&
        !effectiveFrame.captureError

    val activeTrackTitle = trackTitleOverride?.takeIf { it.isNotBlank() }
        ?: (if (realSessionPlaying) MediaSessionManagerHelper.realMediaTrackTitle() else null)
        ?: if (isLiveVisualizing) "Live Audio" else ""

    val subtitleText = when {
        !effectiveFrame.hasPermission -> "Tap for audio access"
        isLiveVisualizing -> activeTrackTitle.ifBlank { "Playing" }
        else -> "Idle"
    }

    val resolvedOnClick: () -> Unit = {
        if (!effectiveFrame.hasPermission) {
            if (onRequestAudioPermission != null) {
                onRequestAudioPermission()
            } else {
                AudioVisualizerCaptureEngine.requestAudioPermission(context)
            }
        } else {
            onClick()
        }
    }

    ComplicationWidgetGridCellWrapper(
        tile = tile,
        fallbackLabel = "Visualizer",
        subtitleOverride = subtitleText,
        accentColor = accentColor,
        tileWidth = tileWidth,
        tileHeight = tileHeight,
        shapeWidth = shapeWidth,
        shapeHeight = shapeHeight,
        modifier = modifier
    ) { cardW, cardH, _ ->
        VisualizerComplicationCard(
            tileId = tile.id,
            config = config,
            frame = effectiveFrame,
            isPlaying = isLiveVisualizing,
            trackTitle = activeTrackTitle,
            cornerDp = cornerDp,
            accentColor = accentColor,
            inactiveTrackColor = inactiveTrackColor,
            isInteractive = isInteractive,
            largeTileStyle = largeTileStyle,
            onClick = resolvedOnClick,
            onLongClick = onLongClick,
            modifier = Modifier.size(width = cardW, height = cardH)
        )
    }
}

/**
 * Core Visualizer Complication surface driven purely by live [AudioVisualizerFrame] data.
 * - When [isPlaying] is false (silent/idle or missing permission): renders a calm centered
 *   visualizer icon (`Icons.Default.GraphicEq`) with zero placeholder motion.
 * - When [isPlaying] is true: renders live captured frequency bands and waveforms for the
 *   selected [VisualizerComplicationStyle].
 */
@Composable
fun VisualizerComplicationCard(
    tileId: String,
    config: ResolvedVisualizerConfig,
    frame: AudioVisualizerFrame,
    isPlaying: Boolean,
    trackTitle: String = "",
    cornerDp: Float,
    accentColor: Color,
    inactiveTrackColor: Color,
    isInteractive: Boolean,
    largeTileStyle: LargeTileCustomStyle?,
    onClick: () -> Unit = {},
    onLongClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val palette = rememberComplicationWidgetPalette(
        accentColor = accentColor,
        inactiveTrackColor = inactiveTrackColor,
        largeTileStyle = largeTileStyle,
        isDark = isDark,
        isActive = isPlaying
    )

    val stateDesc = when {
        !frame.hasPermission -> "visualizer_needs_permission"
        isPlaying -> "visualizer_playing_${config.style.id}"
        else -> "visualizer_idle"
    }

    val elementsConfig = remember(largeTileStyle) {
        resolveComplicationElementsConfig(largeTileStyle, null)
    }

    ComplicationWidgetCardSurface(
        palette = palette,
        cornerDp = cornerDp,
        isInteractive = isInteractive,
        semanticDescription = when {
            !frame.hasPermission -> "Visualizer Tap to allow audio access"
            isPlaying -> "Visualizer Live $trackTitle".trim()
            else -> "Visualizer Idle"
        },
        tag = "visualizer_complication_card_$tileId",
        onClick = onClick,
        onLongClick = onLongClick,
        modifier = modifier.semantics { stateDescription = stateDesc }
    ) {
        AnimatedContent(
            targetState = isPlaying,
            modifier = Modifier.fillMaxSize(),
            transitionSpec = {
                fadeIn(animationSpec = tween(200)) togetherWith fadeOut(animationSpec = tween(180))
            },
            label = "visualizer_playback_state_$tileId"
        ) { playing ->
            if (!playing) {
                VisualizerIdleStateContent(
                    tileId = tileId,
                    palette = palette,
                    hasPermission = frame.hasPermission,
                    showLabel = config.showTrackInfo && elementsConfig.showTitle,
                    elementsConfig = elementsConfig
                )
            } else {
                VisualizerActiveCanvasContent(
                    tileId = tileId,
                    config = config,
                    elementsConfig = elementsConfig,
                    frame = frame,
                    trackTitle = trackTitle,
                    palette = palette
                )
            }
        }
    }
}

@Composable
private fun VisualizerIdleStateContent(
    tileId: String,
    palette: ComplicationWidgetPalette,
    hasPermission: Boolean,
    showLabel: Boolean,
    elementsConfig: com.example.model.ResolvedComplicationElementsConfig
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .testTag("visualizer_idle_state_$tileId"),
        contentAlignment = Alignment.Center
    ) {
        val minDim = minOf(maxWidth, maxHeight)
        val scale = elementsConfig.innerScale
        val haloSize = (minDim * 0.56f * scale).coerceIn(26.dp, 64.dp)
        val iconSize = (haloSize * 0.56f).coerceIn(14.dp, 36.dp)
        val needsPermCaption = !hasPermission && maxHeight >= 60.dp && maxWidth >= 88.dp
        val showIdleCaption = needsPermCaption || (showLabel && maxHeight >= 76.dp && maxWidth >= 80.dp)

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterVertically),
            modifier = Modifier.padding(6.dp)
        ) {
            if (elementsConfig.showIcon) {
                Box(
                    modifier = Modifier
                        .size(haloSize)
                        .clip(CircleShape)
                        .then(
                            if (elementsConfig.showSecondaryMeta) {
                                Modifier.background(palette.iconContainerBg.copy(alpha = 0.72f))
                            } else {
                                Modifier
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.GraphicEq,
                        contentDescription = if (hasPermission) "Visualizer idle" else "Allow audio access",
                        tint = palette.titleColor.copy(alpha = 0.78f),
                        modifier = Modifier
                            .size(iconSize)
                            .testTag("visualizer_idle_icon_$tileId")
                    )
                }
            }
            if (showIdleCaption) {
                Text(
                    text = if (!hasPermission) "Allow audio" else "Idle",
                    color = palette.subtitleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = TextStyle(
                        fontSize = (10f * scale).coerceIn(8.5f, 12.5f).sp,
                        fontWeight = FontWeight.Medium,
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    )
                )
            }
        }
    }
}

@Composable
private fun VisualizerActiveCanvasContent(
    tileId: String,
    config: ResolvedVisualizerConfig,
    elementsConfig: com.example.model.ResolvedComplicationElementsConfig,
    frame: AudioVisualizerFrame,
    trackTitle: String,
    palette: ComplicationWidgetPalette
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .testTag("visualizer_active_state_${config.style.id}_$tileId")
    ) {
        val minDim = minOf(maxWidth, maxHeight)
        val padScale = (1f / elementsConfig.innerScale).coerceIn(0.75f, 1.3f)
        val padH = (maxWidth * 0.08f * padScale).coerceIn(5.dp, 16.dp)
        val padV = (maxHeight * 0.12f * padScale).coerceIn(5.dp, 16.dp)
        val showOverlayChip = config.showTrackInfo &&
            elementsConfig.showTitle &&
            trackTitle.isNotBlank() &&
            maxWidth >= 108.dp &&
            maxHeight >= 52.dp

        val canvasWidthDp = (maxWidth - padH * 2).value.coerceAtLeast(24f)
        val barCount = computeVisualizerBarCount(
            widthDp = canvasWidthDp,
            density = config.density,
            isRadial = config.style == VisualizerComplicationStyle.RADIAL_ARC
        )
        val secondaryTint = palette.primaryFill.copy(
            alpha = if (elementsConfig.showSecondaryMeta) 0.42f else 0.18f
        )
        val dimTrack = if (elementsConfig.showIndicator) palette.trackFill else Color.Transparent
        val primaryTint = palette.primaryFill
        val ampBoost = config.energy.amplitudeBoost
        val rounded = config.roundedCaps
        val strokeMul = elementsConfig.indicatorThickness.strokeMultiplier
        val flip = elementsConfig.flipArrangement
        val showGlow = elementsConfig.showSecondaryMeta

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = padH,
                    end = padH,
                    top = padV,
                    bottom = if (showOverlayChip && maxHeight >= 86.dp) padV + 18.dp else padV
                )
                .testTag("visualizer_canvas_${config.style.id}_$tileId")
        ) {
            when (config.style) {
                VisualizerComplicationStyle.VERTICAL_BARS -> drawVerticalBarsVisualizer(
                    barCount = barCount,
                    bands = frame.bands,
                    ampBoost = ampBoost,
                    rounded = rounded,
                    primaryColor = primaryTint,
                    secondaryColor = secondaryTint,
                    trackColor = dimTrack,
                    flipTopDown = flip,
                    showPeakCaps = showGlow
                )

                VisualizerComplicationStyle.SMOOTH_WAVEFORM -> drawSmoothWaveformVisualizer(
                    waveform = frame.waveform,
                    bands = frame.bands,
                    density = config.density,
                    ampBoost = ampBoost,
                    primaryColor = primaryTint,
                    secondaryColor = secondaryTint,
                    strokeMul = strokeMul,
                    showFillGlow = showGlow
                )

                VisualizerComplicationStyle.EQUALIZER_BLOCKS -> drawEqualizerBlocksVisualizer(
                    barCount = barCount.coerceAtMost(20),
                    bands = frame.bands,
                    ampBoost = ampBoost,
                    rounded = rounded,
                    primaryColor = primaryTint,
                    secondaryColor = secondaryTint,
                    trackColor = dimTrack,
                    flipTopDown = flip
                )

                VisualizerComplicationStyle.RADIAL_ARC -> drawRadialMeterVisualizer(
                    rayCount = barCount,
                    bands = frame.bands,
                    peakEnergy = frame.peakEnergy,
                    ampBoost = ampBoost,
                    rounded = rounded,
                    primaryColor = primaryTint,
                    secondaryColor = secondaryTint,
                    trackColor = dimTrack,
                    strokeMul = strokeMul,
                    showCoreGlow = showGlow,
                    reverseRotation = flip
                )

                VisualizerComplicationStyle.MIRRORED_PULSE -> drawMirroredPulseVisualizer(
                    barCount = barCount,
                    bands = frame.bands,
                    ampBoost = ampBoost,
                    rounded = rounded,
                    primaryColor = primaryTint,
                    secondaryColor = secondaryTint,
                    trackColor = dimTrack
                )
            }
        }

        if (showOverlayChip) {
            Row(
                modifier = Modifier
                    .align(if (maxHeight >= 86.dp) Alignment.BottomStart else Alignment.TopStart)
                    .padding(horizontal = 8.dp, vertical = 6.dp)
                    .clip(RoundedCornerShape(percent = 50))
                    .background(palette.containerBg.copy(alpha = 0.78f))
                    .padding(horizontal = 8.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(palette.primaryFill)
                )
                Text(
                    text = trackTitle,
                    color = palette.titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = TextStyle(
                        fontSize = (minDim.value * 0.14f).coerceIn(9.5f, 11.5f).sp,
                        fontWeight = FontWeight.SemiBold,
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    )
                )
            }
        }
    }
}

// ============================================================================
// 5 Distinct Real-Audio Canvas Visualizer Renderers
// ============================================================================

private fun DrawScope.drawVerticalBarsVisualizer(
    barCount: Int,
    bands: List<Float>,
    ampBoost: Float,
    rounded: Boolean,
    primaryColor: Color,
    secondaryColor: Color,
    trackColor: Color,
    flipTopDown: Boolean = false,
    showPeakCaps: Boolean = true
) {
    if (size.width <= 1f || size.height <= 1f || barCount <= 0) return
    val gap = (size.width * 0.24f / barCount.coerceAtLeast(1)).coerceIn(2.dp.toPx(), 6.dp.toPx())
    val barW = ((size.width - gap * (barCount - 1)) / barCount).coerceAtLeast(2.dp.toPx())
    val corner = if (rounded) CornerRadius(barW / 2f, barW / 2f) else CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx())
    val minBaselineH = barW.coerceAtMost(size.height * 0.12f).coerceAtLeast(2.dp.toPx())
    val peakCapH = (barW * 0.45f).coerceIn(2.dp.toPx(), 4.dp.toPx())
    val brush = Brush.verticalGradient(
        colors = if (flipTopDown) listOf(secondaryColor, primaryColor) else listOf(primaryColor, secondaryColor)
    )

    for (i in 0 until barCount) {
        val x = i * (barW + gap)
        val level = sampleSpectrumBand(bands, i, barCount, ampBoost)
        val barH = (minBaselineH + (size.height * 0.90f - minBaselineH) * level)
            .coerceIn(minBaselineH, size.height)
        val topY = if (flipTopDown) 0f else size.height - barH

        if (trackColor.alpha > 0.01f) {
            drawRoundRect(
                color = trackColor.copy(alpha = 0.45f),
                topLeft = Offset(x, 0f),
                size = Size(barW, size.height),
                cornerRadius = corner
            )
        }
        drawRoundRect(
            brush = brush,
            topLeft = Offset(x, topY),
            size = Size(barW, barH),
            cornerRadius = corner
        )
        if (showPeakCaps && level > 0.05f && size.height >= 28.dp.toPx()) {
            if (flipTopDown && barH + peakCapH + 3.dp.toPx() < size.height) {
                drawRoundRect(
                    color = primaryColor,
                    topLeft = Offset(x, (barH + 2.dp.toPx()).coerceAtMost(size.height - peakCapH)),
                    size = Size(barW, peakCapH),
                    cornerRadius = corner
                )
            } else if (!flipTopDown && topY > peakCapH + 3.dp.toPx()) {
                val peakY = (topY - peakCapH - 2.dp.toPx()).coerceAtLeast(0f)
                drawRoundRect(
                    color = primaryColor,
                    topLeft = Offset(x, peakY),
                    size = Size(barW, peakCapH),
                    cornerRadius = corner
                )
            }
        }
    }
}

private fun DrawScope.drawSmoothWaveformVisualizer(
    waveform: List<Float>,
    bands: List<Float>,
    density: VisualizerDensityLevel,
    ampBoost: Float,
    primaryColor: Color,
    secondaryColor: Color,
    strokeMul: Float = 1.0f,
    showFillGlow: Boolean = true
) {
    if (size.width <= 2f || size.height <= 2f) return
    val samples = when (density) {
        VisualizerDensityLevel.MINIMAL -> 16
        VisualizerDensityLevel.BALANCED -> 26
        VisualizerDensityLevel.DENSE -> 38
    }
    val midY = size.height * 0.52f
    val maxAmp = (size.height * 0.44f).coerceAtLeast(2f)

    fun buildWaveformPath(
        closeToBottom: Boolean,
        sampleFn: (fraction: Float) -> Float
    ): Path {
        val path = Path()
        val stepX = size.width / samples.toFloat()
        var prevX = 0f
        var prevY = midY
        for (i in 0..samples) {
            val t = i.toFloat() / samples.toFloat()
            // Gentle edge taper so curves start/end cleanly at container padding
            val edgeTaper = sin(t * PI.toFloat()).coerceIn(0f, 1f)
            val amplitude = sampleFn(t) * (0.25f + 0.75f * edgeTaper)
            val x = i * stepX
            val y = (midY - amplitude * maxAmp).coerceIn(2f, size.height - 2f)
            if (i == 0) {
                path.moveTo(x, y)
            } else {
                val cx = (prevX + x) * 0.5f
                path.cubicTo(cx, prevY, cx, y, x, y)
            }
            prevX = x
            prevY = y
        }
        if (closeToBottom) {
            path.lineTo(size.width, size.height)
            path.lineTo(0f, size.height)
            path.close()
        }
        return path
    }

    val frontSample: (Float) -> Float = { t ->
        val rawWave = sampleWaveformAmplitude(waveform, t, ampBoost)
        if (abs(rawWave) > 0.002f) {
            rawWave
        } else {
            // If only FFT arrived on this frame, derive symmetrical contour from real spectrum bands
            val bandIdx = (t * (bands.size - 1).coerceAtLeast(0)).roundToInt()
            val bandVal = bands.getOrElse(bandIdx) { 0f } * ampBoost
            if (bandIdx % 2 == 0) bandVal * 0.65f else -bandVal * 0.65f
        }
    }

    val bassBandEnergy = if (bands.isNotEmpty()) {
        (bands.take(6).average().toFloat() * ampBoost).coerceIn(0f, 1f)
    } else 0f
    val backSample: (Float) -> Float = { t ->
        val f = frontSample(t)
        (f * -0.58f + (bassBandEnergy * 0.28f * (if (t < 0.5f) 1f else -1f))).coerceIn(-1f, 1f)
    }

    if (showFillGlow) {
        val backFill = buildWaveformPath(closeToBottom = true, sampleFn = backSample)
        drawPath(
            path = backFill,
            brush = Brush.verticalGradient(
                colors = listOf(secondaryColor.copy(alpha = 0.34f), Color.Transparent)
            )
        )
        val frontFill = buildWaveformPath(closeToBottom = true, sampleFn = frontSample)
        drawPath(
            path = frontFill,
            brush = Brush.verticalGradient(
                colors = listOf(primaryColor.copy(alpha = 0.40f), primaryColor.copy(alpha = 0.04f))
            )
        )
    }
    val backStroke = buildWaveformPath(closeToBottom = false, sampleFn = backSample)
    drawPath(
        path = backStroke,
        color = primaryColor.copy(alpha = 0.45f),
        style = Stroke(width = (1.8f * strokeMul).dp.toPx(), cap = StrokeCap.Round)
    )
    val frontStroke = buildWaveformPath(closeToBottom = false, sampleFn = frontSample)
    drawPath(
        path = frontStroke,
        color = primaryColor,
        style = Stroke(width = (2.6f * strokeMul).dp.toPx(), cap = StrokeCap.Round)
    )
}

private fun DrawScope.drawEqualizerBlocksVisualizer(
    barCount: Int,
    bands: List<Float>,
    ampBoost: Float,
    rounded: Boolean,
    primaryColor: Color,
    secondaryColor: Color,
    trackColor: Color,
    flipTopDown: Boolean = false
) {
    if (size.width <= 1f || size.height <= 1f || barCount <= 0) return
    val cols = barCount.coerceIn(4, 20)
    val rows = (size.height / 7.5.dp.toPx()).roundToInt().coerceIn(4, 12)
    val hGap = (size.width * 0.22f / cols).coerceIn(2.dp.toPx(), 5.dp.toPx())
    val vGap = 2.dp.toPx()
    val cellW = ((size.width - hGap * (cols - 1)) / cols).coerceAtLeast(3.dp.toPx())
    val cellH = ((size.height - vGap * (rows - 1)) / rows).coerceAtLeast(2.dp.toPx())
    val corner = if (rounded) {
        CornerRadius((minOf(cellW, cellH) * 0.45f), (minOf(cellW, cellH) * 0.45f))
    } else {
        CornerRadius(1.dp.toPx(), 1.dp.toPx())
    }

    for (c in 0 until cols) {
        val x = c * (cellW + hGap)
        val level = sampleSpectrumBand(bands, c, cols, ampBoost)
        val litRows = if (level <= 0.02f) {
            0
        } else {
            (level * rows + 0.35f).toInt().coerceIn(1, rows)
        }
        for (r in 0 until rows) {
            val y = if (flipTopDown) {
                r * (cellH + vGap)
            } else {
                size.height - (r + 1) * cellH - r * vGap
            }
            val color = when {
                litRows > 0 && r == litRows - 1 -> primaryColor
                litRows > 0 && r < litRows -> secondaryColor.copy(alpha = 0.65f + 0.30f * (r.toFloat() / rows))
                trackColor.alpha > 0.01f -> trackColor.copy(alpha = 0.45f)
                else -> Color.Transparent
            }
            if (color.alpha > 0.01f) {
                drawRoundRect(
                    color = color,
                    topLeft = Offset(x, y),
                    size = Size(cellW, cellH),
                    cornerRadius = corner
                )
            }
        }
    }
}

private fun DrawScope.drawRadialMeterVisualizer(
    rayCount: Int,
    bands: List<Float>,
    peakEnergy: Float,
    ampBoost: Float,
    rounded: Boolean,
    primaryColor: Color,
    secondaryColor: Color,
    trackColor: Color,
    strokeMul: Float = 1.0f,
    showCoreGlow: Boolean = true,
    reverseRotation: Boolean = false
) {
    if (size.width <= 1f || size.height <= 1f || rayCount <= 0) return
    val minDim = minOf(size.width, size.height)
    val center = Offset(size.width / 2f, size.height / 2f)
    val innerR = minDim * 0.22f
    val maxOuterR = minDim * 0.48f
    val strokeW = (minDim * 0.055f * strokeMul).coerceIn(1.6.dp.toPx(), 6.dp.toPx())
    val cap = if (rounded) StrokeCap.Round else StrokeCap.Butt

    if (trackColor.alpha > 0.01f) {
        drawCircle(
            color = trackColor.copy(alpha = 0.55f),
            radius = innerR * 0.86f,
            center = center
        )
    }
    if (showCoreGlow) {
        val coreBoost = (peakEnergy * ampBoost).coerceIn(0f, 1f)
        drawCircle(
            color = primaryColor.copy(alpha = 0.22f + 0.24f * coreBoost),
            radius = innerR * (0.48f + 0.36f * coreBoost),
            center = center
        )
    }

    val dir = if (reverseRotation) -1f else 1f
    val stepAngle = (2.0 * PI / rayCount.toDouble()).toFloat() * dir
    val minRayLen = (strokeW * 0.6f).coerceAtMost((maxOuterR - innerR) * 0.25f)
    for (i in 0 until rayCount) {
        val angle = i * stepAngle - (PI.toFloat() / 2f)
        val level = sampleSpectrumBand(bands, i, rayCount, ampBoost)
        val rayLen = minRayLen + ((maxOuterR - innerR) - minRayLen) * level
        val start = Offset(
            center.x + cos(angle) * innerR,
            center.y + sin(angle) * innerR
        )
        val end = Offset(
            center.x + cos(angle) * (innerR + rayLen),
            center.y + sin(angle) * (innerR + rayLen)
        )
        drawLine(
            color = if (level > 0.65f) primaryColor else secondaryColor.copy(alpha = 0.85f),
            start = start,
            end = end,
            strokeWidth = strokeW,
            cap = cap
        )
    }

    if (size.width > size.height * 1.85f) {
        val sideSpace = (size.width - minDim) * 0.42f
        val sideBars = (sideSpace / 10.dp.toPx()).roundToInt().coerceIn(2, 6)
        val barW = (3f * strokeMul).coerceIn(2f, 5f).dp.toPx()
        val gap = (sideSpace - sideBars * barW) / (sideBars + 1)
        val corner = if (rounded) CornerRadius(barW / 2f, barW / 2f) else CornerRadius.Zero
        val minSideH = 3.dp.toPx()
        for (i in 0 until sideBars) {
            val leftLevel = sampleSpectrumBand(bands, i, sideBars, ampBoost)
            val rightLevel = sampleSpectrumBand(bands, sideBars - 1 - i, sideBars, ampBoost)
            val leftH = (minSideH + (size.height * 0.72f - minSideH) * leftLevel)
                .coerceIn(minSideH, size.height)
            val rightH = (minSideH + (size.height * 0.72f - minSideH) * rightLevel)
                .coerceIn(minSideH, size.height)
            val leftX = gap + i * (barW + gap)
            val rightX = size.width - leftX - barW
            drawRoundRect(
                color = primaryColor.copy(alpha = 0.65f),
                topLeft = Offset(leftX, (size.height - leftH) / 2f),
                size = Size(barW, leftH),
                cornerRadius = corner
            )
            drawRoundRect(
                color = primaryColor.copy(alpha = 0.65f),
                topLeft = Offset(rightX, (size.height - rightH) / 2f),
                size = Size(barW, rightH),
                cornerRadius = corner
            )
        }
    }
}

private fun DrawScope.drawMirroredPulseVisualizer(
    barCount: Int,
    bands: List<Float>,
    ampBoost: Float,
    rounded: Boolean,
    primaryColor: Color,
    secondaryColor: Color,
    trackColor: Color
) {
    if (size.width <= 1f || size.height <= 1f || barCount <= 0) return
    val midY = size.height / 2f
    val gap = (size.width * 0.24f / barCount.coerceAtLeast(1)).coerceIn(2.dp.toPx(), 6.dp.toPx())
    val barW = ((size.width - gap * (barCount - 1)) / barCount).coerceAtLeast(2.dp.toPx())
    val corner = if (rounded) CornerRadius(barW / 2f, barW / 2f) else CornerRadius(1.dp.toPx(), 1.dp.toPx())
    val minHalfH = 1.5.dp.toPx()

    drawLine(
        color = trackColor,
        start = Offset(0f, midY),
        end = Offset(size.width, midY),
        strokeWidth = 1.5.dp.toPx(),
        cap = StrokeCap.Round
    )

    for (i in 0 until barCount) {
        val x = i * (barW + gap)
        val level = sampleSpectrumBand(bands, i, barCount, ampBoost)
        val halfH = (minHalfH + (midY * 0.90f - minHalfH) * level).coerceIn(minHalfH, midY)
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(primaryColor, secondaryColor, primaryColor),
                startY = midY - halfH,
                endY = midY + halfH
            ),
            topLeft = Offset(x, midY - halfH),
            size = Size(barW, halfH * 2f),
            cornerRadius = corner
        )
    }
}
