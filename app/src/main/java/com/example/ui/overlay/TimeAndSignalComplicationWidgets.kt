package com.example.ui.overlay

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AvTimer
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SignalCellularAlt
import androidx.compose.material.icons.filled.SignalCellularOff
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.COMP_COUNTDOWN_BASE_ID
import com.example.model.COMP_STOPWATCH_BASE_ID
import com.example.model.COMP_TIMER_BASE_ID
import com.example.model.LargeTileCustomStyle
import com.example.model.QsTileModel
import com.example.system.ComplicationDataHub
import com.example.system.ComplicationMicroWindowType
import com.example.ui.theme.LocalIsDarkTheme

/**
 * Unified dispatcher rendering all rich complication widget kinds across any span larger than 1x1.
 */
@Composable
fun RichComplicationWidgetCell(
    kind: RichComplicationWidgetKind,
    tile: QsTileModel,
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
    onClick: () -> Unit = {},
    onLongClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    when (kind) {
        RichComplicationWidgetKind.BT_BATTERY,
        RichComplicationWidgetKind.CPU,
        RichComplicationWidgetKind.RAM,
        RichComplicationWidgetKind.NET_SPEED,
        RichComplicationWidgetKind.DOWNLOAD -> SystemComplicationWidgetCell(
            kind = kind,
            tile = tile,
            colSpan = colSpan,
            rowSpan = rowSpan,
            cornerDp = cornerDp,
            accentColor = accentColor,
            inactiveTrackColor = inactiveTrackColor,
            isInteractive = isInteractive,
            largeTileStyle = largeTileStyle,
            tileWidth = tileWidth,
            tileHeight = tileHeight,
            shapeWidth = shapeWidth,
            shapeHeight = shapeHeight,
            onClick = onClick,
            onLongClick = onLongClick,
            modifier = modifier
        )

        RichComplicationWidgetKind.TIMER,
        RichComplicationWidgetKind.TARGET_EVENT,
        RichComplicationWidgetKind.STOPWATCH,
        RichComplicationWidgetKind.SIGNAL -> TimeAndSignalComplicationWidgetCell(
            kind = kind,
            tile = tile,
            colSpan = colSpan,
            rowSpan = rowSpan,
            cornerDp = cornerDp,
            accentColor = accentColor,
            inactiveTrackColor = inactiveTrackColor,
            isInteractive = isInteractive,
            largeTileStyle = largeTileStyle,
            tileWidth = tileWidth,
            tileHeight = tileHeight,
            shapeWidth = shapeWidth,
            shapeHeight = shapeHeight,
            onClick = onClick,
            onLongClick = onLongClick,
            modifier = modifier
        )

        RichComplicationWidgetKind.NOTES,
        RichComplicationWidgetKind.CHECKLIST,
        RichComplicationWidgetKind.APP_LAUNCHER,
        RichComplicationWidgetKind.HABIT_COUNTER,
        RichComplicationWidgetKind.GOAL_PROGRESS,
        RichComplicationWidgetKind.PHOTO,
        RichComplicationWidgetKind.TEXT_NAME,
        RichComplicationWidgetKind.CLIPBOARD_SNIPPET -> MultiInstanceComplicationWidgetCell(
            kind = kind,
            tile = tile,
            colSpan = colSpan,
            rowSpan = rowSpan,
            cornerDp = cornerDp,
            accentColor = accentColor,
            inactiveTrackColor = inactiveTrackColor,
            isInteractive = isInteractive,
            largeTileStyle = largeTileStyle,
            tileWidth = tileWidth,
            tileHeight = tileHeight,
            shapeWidth = shapeWidth,
            shapeHeight = shapeHeight,
            onClick = onClick,
            onLongClick = onLongClick,
            modifier = modifier
        )

        RichComplicationWidgetKind.RANDOMIZER -> RandomizerComplicationCard(
            tile = tile,
            colSpan = colSpan,
            rowSpan = rowSpan,
            cornerDp = cornerDp,
            accentColor = accentColor,
            inactiveTrackColor = inactiveTrackColor,
            isInteractive = isInteractive,
            largeTileStyle = largeTileStyle,
            tileWidth = tileWidth,
            tileHeight = tileHeight,
            shapeWidth = shapeWidth,
            shapeHeight = shapeHeight,
            onLongClick = onLongClick,
            modifier = modifier
        )

        RichComplicationWidgetKind.NOTIFICATION_RADAR -> NotificationRadarComplicationCard(
            tile = tile,
            colSpan = colSpan,
            rowSpan = rowSpan,
            cornerDp = cornerDp,
            accentColor = accentColor,
            inactiveTrackColor = inactiveTrackColor,
            isInteractive = isInteractive,
            largeTileStyle = largeTileStyle,
            tileWidth = tileWidth,
            tileHeight = tileHeight,
            shapeWidth = shapeWidth,
            shapeHeight = shapeHeight,
            onLongClick = onLongClick,
            modifier = modifier
        )

        RichComplicationWidgetKind.TILT_FLUID -> TiltFluidComplicationCard(
            tile = tile,
            colSpan = colSpan,
            rowSpan = rowSpan,
            cornerDp = cornerDp,
            accentColor = accentColor,
            inactiveTrackColor = inactiveTrackColor,
            isInteractive = isInteractive,
            largeTileStyle = largeTileStyle,
            tileWidth = tileWidth,
            tileHeight = tileHeight,
            shapeWidth = shapeWidth,
            shapeHeight = shapeHeight,
            onLongClick = onLongClick,
            modifier = modifier
        )
    }
}

@Composable
fun TimeAndSignalComplicationWidgetCell(
    kind: RichComplicationWidgetKind,
    tile: QsTileModel,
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
    onClick: () -> Unit = {},
    onLongClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val layoutMode = resolveComplicationWidgetLayoutMode(colSpan, rowSpan)
    val isExtraLarge = colSpan > 2 || rowSpan > 2
    val snapshot by ComplicationDataHub.snapshot.collectAsState()

    val instanceTimer = snapshot.timerFor(tile.id)
    val instanceStopwatch = snapshot.stopwatchFor(tile.id)
    val instanceCountdown = snapshot.countdownFor(tile.id)

    val (fallbackLabel, outsideSub) = when (kind) {
        RichComplicationWidgetKind.TIMER -> "Timer" to instanceTimer.compactSubline
        RichComplicationWidgetKind.STOPWATCH -> "Stopwatch" to instanceStopwatch.compactSubline
        RichComplicationWidgetKind.TARGET_EVENT -> instanceCountdown.eventName to instanceCountdown.compactSubline
        RichComplicationWidgetKind.SIGNAL -> "Signal" to "${snapshot.signal.networkTypeShort} • ${snapshot.signal.strengthPct}%"
        else -> tile.label to tile.subtitle
    }

    ComplicationWidgetGridCellWrapper(
        tile = tile,
        fallbackLabel = fallbackLabel,
        subtitleOverride = outsideSub,
        accentColor = accentColor,
        tileWidth = tileWidth,
        tileHeight = tileHeight,
        shapeWidth = shapeWidth,
        shapeHeight = shapeHeight,
        modifier = modifier
    ) { cardW, cardH, showInsideLabel ->
        val cardMod = Modifier.size(width = cardW, height = cardH)
        when (kind) {
            RichComplicationWidgetKind.TIMER -> TimerComplicationCard(
                timer = instanceTimer,
                layoutMode = layoutMode,
                cornerDp = cornerDp,
                accentColor = accentColor,
                inactiveTrackColor = inactiveTrackColor,
                isInteractive = isInteractive,
                showInsideLabel = showInsideLabel,
                largeTileStyle = largeTileStyle,
                tileId = tile.id,
                isExtraLarge = isExtraLarge,
                onToggle = {
                    if (isInteractive) ComplicationDataHub.toggleTimer(context, tile.id) else onClick()
                },
                onAddOneMin = {
                    if (isInteractive) ComplicationDataHub.addOneMinuteToTimer(context, tile.id) else onClick()
                },
                onSubOneMin = {
                    if (isInteractive) ComplicationDataHub.adjustTimerSeconds(-60, tile.id) else onClick()
                },
                onAddFiveMin = {
                    if (isInteractive) ComplicationDataHub.adjustTimerSeconds(300, tile.id) else onClick()
                },
                onSetDuration = { durationMs ->
                    if (isInteractive) ComplicationDataHub.setTimerDuration(durationMs, tile.id) else onClick()
                },
                onReset = {
                    if (isInteractive) ComplicationDataHub.resetTimer(tile.id) else onClick()
                },
                onCardClick = {
                    if (isInteractive) ComplicationDataHub.openMicroWindow(ComplicationMicroWindowType.TIMER, tile.id) else onClick()
                },
                onLongClick = onLongClick,
                modifier = cardMod
            )
            RichComplicationWidgetKind.STOPWATCH -> StopwatchComplicationCard(
                sw = instanceStopwatch,
                layoutMode = layoutMode,
                cornerDp = cornerDp,
                accentColor = accentColor,
                inactiveTrackColor = inactiveTrackColor,
                isInteractive = isInteractive,
                showInsideLabel = showInsideLabel,
                largeTileStyle = largeTileStyle,
                tileId = tile.id,
                isExtraLarge = isExtraLarge,
                onToggle = {
                    if (isInteractive) ComplicationDataHub.toggleStopwatch(tile.id) else onClick()
                },
                onLap = {
                    if (isInteractive) ComplicationDataHub.lapStopwatch(tile.id) else onClick()
                },
                onReset = {
                    if (isInteractive) ComplicationDataHub.resetStopwatch(tile.id) else onClick()
                },
                onCardClick = {
                    if (isInteractive) ComplicationDataHub.openMicroWindow(ComplicationMicroWindowType.STOPWATCH, tile.id) else onClick()
                },
                onLongClick = onLongClick,
                modifier = cardMod
            )
            RichComplicationWidgetKind.TARGET_EVENT -> TargetEventComplicationCard(
                cd = instanceCountdown,
                layoutMode = layoutMode,
                cornerDp = cornerDp,
                accentColor = accentColor,
                inactiveTrackColor = inactiveTrackColor,
                isInteractive = isInteractive,
                showInsideLabel = showInsideLabel,
                largeTileStyle = largeTileStyle,
                tileId = tile.id,
                isExtraLarge = isExtraLarge,
                onAdjustDays = { deltaDays ->
                    if (isInteractive) ComplicationDataHub.adjustEventCountdownDays(tile.id, deltaDays) else onClick()
                },
                onClick = {
                    if (isInteractive) ComplicationDataHub.openMicroWindow(ComplicationMicroWindowType.EVENT_COUNTDOWN, tile.id) else onClick()
                },
                onLongClick = onLongClick,
                modifier = cardMod
            )
            RichComplicationWidgetKind.SIGNAL -> SignalComplicationCard(
                sig = snapshot.signal,
                layoutMode = layoutMode,
                cornerDp = cornerDp,
                accentColor = accentColor,
                inactiveTrackColor = inactiveTrackColor,
                isInteractive = isInteractive,
                showInsideLabel = showInsideLabel,
                largeTileStyle = largeTileStyle,
                tileId = tile.id,
                isExtraLarge = isExtraLarge,
                onRefresh = {
                    if (isInteractive) ComplicationDataHub.refreshTelemetryNow() else onClick()
                },
                onClick = onClick,
                onLongClick = onLongClick,
                modifier = cardMod
            )
            else -> Unit
        }
    }
}

@Composable
fun TimerComplicationCard(
    timer: com.example.system.TimerComplicationState,
    layoutMode: ComplicationWidgetLayoutMode,
    cornerDp: Float,
    accentColor: Color,
    inactiveTrackColor: Color,
    isInteractive: Boolean,
    showInsideLabel: Boolean = true,
    largeTileStyle: LargeTileCustomStyle? = null,
    tileId: String = COMP_TIMER_BASE_ID,
    isExtraLarge: Boolean = false,
    onToggle: () -> Unit = {},
    onAddOneMin: () -> Unit = {},
    onSubOneMin: () -> Unit = {},
    onAddFiveMin: () -> Unit = {},
    onSetDuration: (Long) -> Unit = {},
    onReset: () -> Unit = {},
    onCardClick: () -> Unit = {},
    onLongClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val scheme = MaterialTheme.colorScheme
    val palette = rememberComplicationWidgetPalette(
        accentColor = accentColor,
        inactiveTrackColor = inactiveTrackColor,
        largeTileStyle = largeTileStyle,
        isDark = isDark,
        isActive = timer.isRunning || timer.isFinished,
        semanticAccentOverride = if (timer.isFinished && largeTileStyle?.customAccentArgb == null) scheme.error else null
    )
    val compElements = remember(largeTileStyle) { resolveComplicationElementsConfig(largeTileStyle, null) }
    val s = compElements.innerScale
    val barThickness = compElements.indicatorThickness.barHeightDp
    val timeText = ComplicationDataHub.formatDurationPrecise(timer.remainingMs)
    val statusText = when {
        timer.isFinished -> "Finished"
        timer.isRunning -> timer.externalAppName ?: "Running"
        timer.remainingMs < timer.totalDurationMs -> "Paused"
        else -> "Ready"
    }

    ComplicationWidgetCardSurface(
        palette = palette,
        cornerDp = cornerDp,
        isInteractive = isInteractive,
        semanticDescription = "Timer $timeText $statusText",
        tag = "timer_complication_widget",
        onClick = onCardClick,
        onLongClick = onLongClick,
        modifier = modifier
    ) {
        val compact = maxHeight < 70.dp
        val isWide = maxWidth >= 190.dp
        val spacious = isExtraLarge || (maxWidth >= 230.dp && maxHeight >= 150.dp) || maxHeight >= 230.dp
        when (layoutMode) {
            ComplicationWidgetLayoutMode.HORIZONTAL -> {
                val wideExtra = isExtraLarge || maxWidth >= 240.dp
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 10.dp, vertical = if (compact) 6.dp else 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val iconBlock: @Composable () -> Unit = {
                        if (compElements.showIcon) {
                            Box(
                                modifier = Modifier
                                    .size(((if (compact) 28f else 32f) * s).coerceIn(22f, 40f).dp)
                                    .let { m -> if (compElements.showSecondaryMeta) m.clip(CircleShape).background(palette.iconContainerBg) else m },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Timer,
                                    contentDescription = null,
                                    tint = palette.primaryFill,
                                    modifier = Modifier.size((16f * s).coerceIn(13f, 22f).dp)
                                )
                            }
                        }
                    }
                    val infoBlock: @Composable (Modifier) -> Unit = { mod ->
                        Column(
                            modifier = mod,
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            if (compElements.showValue || (showInsideLabel && isWide && compElements.showTitle)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (compElements.showValue) {
                                        Text(
                                            text = timeText,
                                            style = tabularTextStyle((14f * s).coerceIn(10f, 20f), FontWeight.ExtraBold),
                                            color = palette.titleColor,
                                            maxLines = 1
                                        )
                                    }
                                    if (showInsideLabel && isWide && compElements.showTitle) {
                                        Text(
                                            text = statusText,
                                            fontSize = (10.5f * s).coerceIn(8.5f, 14f).sp,
                                            color = palette.subtitleColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            textAlign = TextAlign.End,
                                            modifier = Modifier.weight(1f),
                                            style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                                        )
                                    }
                                }
                            }
                            if (compElements.showIndicator) {
                                LinearMetricBar(
                                    progress = timer.progress,
                                    fillColor = palette.primaryFill,
                                    trackColor = palette.trackFill,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(barThickness)
                                )
                            }
                        }
                    }
                    val controlsBlock: @Composable () -> Unit = {
                        WidgetActionPill(
                            icon = if (timer.isFinished) Icons.Default.Check else if (timer.isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (timer.isFinished) "Dismiss timer" else if (timer.isRunning) "Pause timer" else "Start timer",
                            bgColor = palette.primaryFill,
                            tint = palette.onFillColor,
                            sizeDp = if (compact) 30.dp else 34.dp,
                            isInteractive = isInteractive,
                            tag = "timer_toggle_$tileId",
                            onClick = onToggle
                        )
                        if (wideExtra) {
                            WidgetActionPill(
                                icon = Icons.Default.Remove,
                                contentDescription = "Subtract 1 minute",
                                bgColor = palette.iconContainerBg,
                                tint = palette.primaryFill,
                                sizeDp = if (compact) 30.dp else 34.dp,
                                isInteractive = isInteractive,
                                tag = "timer_minus1m_$tileId",
                                onClick = onSubOneMin
                            )
                        }
                        if (isWide) {
                            WidgetActionPill(
                                icon = Icons.Default.Add,
                                contentDescription = "Add 1 minute",
                                bgColor = palette.iconContainerBg,
                                tint = palette.primaryFill,
                                sizeDp = if (compact) 30.dp else 34.dp,
                                isInteractive = isInteractive,
                                tag = "timer_plus1m_$tileId",
                                onClick = onAddOneMin
                            )
                        }
                        if (wideExtra) {
                            WidgetActionPill(
                                icon = Icons.Default.Refresh,
                                contentDescription = "Reset timer",
                                bgColor = palette.trackFill,
                                tint = palette.titleColor,
                                sizeDp = if (compact) 30.dp else 34.dp,
                                isInteractive = isInteractive,
                                tag = "timer_reset_$tileId",
                                onClick = onReset
                            )
                        }
                    }
                    if (compElements.flipArrangement) {
                        controlsBlock()
                        infoBlock(Modifier.weight(1f))
                        iconBlock()
                    } else {
                        iconBlock()
                        infoBlock(Modifier.weight(1f))
                        controlsBlock()
                    }
                }
            }
            ComplicationWidgetLayoutMode.VERTICAL -> {
                val tall = maxHeight >= 210.dp
                val compactVert = maxHeight < 145.dp
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 8.dp, vertical = if (tall) 12.dp else if (compactVert) 7.dp else 9.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    if (compElements.showIcon) {
                        Icon(
                            imageVector = Icons.Default.Timer,
                            contentDescription = null,
                            tint = palette.primaryFill,
                            modifier = Modifier.size(((if (tall) 20f else if (compactVert) 16f else 18f) * s).coerceIn(13f, 26f).dp)
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(if (tall) 10.dp else if (compactVert) 4.dp else 6.dp, Alignment.CenterVertically)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            if (compElements.showValue) {
                                Text(
                                    text = timer.compactSubline,
                                    style = tabularTextStyle(((if (tall) 15f else 14f) * s).coerceIn(10f, 21f), FontWeight.ExtraBold),
                                    color = palette.titleColor,
                                    maxLines = 1
                                )
                            }
                            if (compElements.showSecondaryMeta) {
                                Text(
                                    text = statusText,
                                    fontSize = (9.5f * s).coerceIn(8f, 14f).sp,
                                    color = palette.subtitleColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                                )
                            }
                        }
                        if (compElements.showIndicator) {
                            LinearMetricBar(
                                progress = timer.progress,
                                fillColor = palette.primaryFill,
                                trackColor = palette.trackFill,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(barThickness.coerceAtLeast(if (tall) 6.dp else 4.5.dp))
                            )
                        }
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        WidgetActionPill(
                            icon = if (timer.isFinished) Icons.Default.Check else if (timer.isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (timer.isFinished) "Dismiss timer" else if (timer.isRunning) "Pause timer" else "Start timer",
                            bgColor = palette.primaryFill,
                            tint = palette.onFillColor,
                            sizeDp = if (tall) 38.dp else if (compactVert) 30.dp else 34.dp,
                            isInteractive = isInteractive,
                            tag = "timer_toggle_$tileId",
                            onClick = onToggle
                        )
                        if (spacious) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                WidgetActionPill(
                                    icon = Icons.Default.Add,
                                    contentDescription = "Add 1 minute",
                                    bgColor = palette.iconContainerBg,
                                    tint = palette.primaryFill,
                                    sizeDp = 30.dp,
                                    isInteractive = isInteractive,
                                    tag = "timer_plus1m_$tileId",
                                    onClick = onAddOneMin
                                )
                                WidgetActionPill(
                                    icon = Icons.Default.Refresh,
                                    contentDescription = "Reset timer",
                                    bgColor = palette.trackFill,
                                    tint = palette.titleColor,
                                    sizeDp = 30.dp,
                                    isInteractive = isInteractive,
                                    tag = "timer_reset_$tileId",
                                    onClick = onReset
                                )
                            }
                        }
                    }
                }
            }
            ComplicationWidgetLayoutMode.EXPANDED -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(if (spacious) 14.dp else 12.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val leftHeader: @Composable () -> Unit = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (compElements.showIcon) {
                                    Icon(
                                        Icons.Default.Timer,
                                        null,
                                        tint = palette.primaryFill,
                                        modifier = Modifier.size(((if (spacious) 20f else 16f) * s).coerceIn(13f, 26f).dp)
                                    )
                                }
                                if (showInsideLabel && compElements.showTitle) {
                                    Text(
                                        "Timer",
                                        fontSize = ((if (spacious) 14f else 12f) * s).coerceIn(10f, 18f).sp,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.titleColor
                                    )
                                }
                            }
                        }
                        val rightHeader: @Composable () -> Unit = {
                            if (compElements.showSecondaryMeta) {
                                Text(
                                    text = statusText,
                                    fontSize = ((if (spacious) 12f else 10.5f) * s).coerceIn(9f, 15f).sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.primaryFill,
                                    maxLines = 1
                                )
                            }
                        }
                        if (compElements.flipArrangement) {
                            rightHeader()
                            leftHeader()
                        } else {
                            leftHeader()
                            rightHeader()
                        }
                    }

                    if (compElements.showValue) {
                        Text(
                            text = timeText,
                            style = tabularTextStyle(((if (spacious) 30f else 22f) * s).coerceIn(16f, 38f), FontWeight.ExtraBold),
                            color = palette.titleColor,
                            maxLines = 1
                        )
                    }

                    if (compElements.showIndicator) {
                        LinearMetricBar(
                            progress = timer.progress,
                            fillColor = palette.primaryFill,
                            trackColor = palette.trackFill,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(barThickness.coerceAtLeast(if (spacious) 8.dp else 6.dp))
                        )
                    }

                    if (spacious) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                "1m" to 60_000L,
                                "5m" to 300_000L,
                                "10m" to 600_000L
                            ).forEach { (presetLabel, durationMs) ->
                                WidgetCompactLabelChip(
                                    label = presetLabel,
                                    bgColor = palette.trackFill,
                                    contentColor = palette.titleColor,
                                    isInteractive = isInteractive,
                                    tag = "timer_preset_${presetLabel}_$tileId",
                                    onClick = { onSetDuration(durationMs) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        WidgetTextActionChip(
                            icon = if (timer.isFinished) Icons.Default.Check else if (timer.isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                            label = if (timer.isFinished) "Stop" else if (timer.isRunning) "Pause" else "Start",
                            bgColor = palette.primaryFill,
                            contentColor = palette.onFillColor,
                            isInteractive = isInteractive,
                            tag = "timer_toggle_$tileId",
                            onClick = onToggle,
                            modifier = Modifier.weight(1.3f)
                        )
                        if (spacious) {
                            WidgetCompactLabelChip(
                                label = "-1m",
                                bgColor = palette.iconContainerBg,
                                contentColor = palette.primaryFill,
                                isInteractive = isInteractive,
                                tag = "timer_minus1m_$tileId",
                                onClick = onSubOneMin,
                                modifier = Modifier.weight(0.8f)
                            )
                            WidgetCompactLabelChip(
                                label = "+1m",
                                bgColor = palette.iconContainerBg,
                                contentColor = palette.primaryFill,
                                isInteractive = isInteractive,
                                tag = "timer_plus1m_$tileId",
                                onClick = onAddOneMin,
                                modifier = Modifier.weight(0.8f)
                            )
                            WidgetCompactLabelChip(
                                label = "+5m",
                                bgColor = palette.iconContainerBg,
                                contentColor = palette.primaryFill,
                                isInteractive = isInteractive,
                                tag = "timer_plus5m_$tileId",
                                onClick = onAddFiveMin,
                                modifier = Modifier.weight(0.8f)
                            )
                        } else {
                            WidgetActionPill(
                                icon = Icons.Default.Add,
                                contentDescription = "Add 1 minute",
                                bgColor = palette.iconContainerBg,
                                tint = palette.primaryFill,
                                sizeDp = 32.dp,
                                isInteractive = isInteractive,
                                tag = "timer_plus1m_$tileId",
                                onClick = onAddOneMin
                            )
                        }
                        WidgetActionPill(
                            icon = Icons.Default.Refresh,
                            contentDescription = "Reset timer",
                            bgColor = palette.iconContainerBg,
                            tint = palette.titleColor,
                            sizeDp = 32.dp,
                            isInteractive = isInteractive,
                            tag = "timer_reset_$tileId",
                            onClick = onReset
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun StopwatchComplicationCard(
    sw: com.example.system.StopwatchComplicationState,
    layoutMode: ComplicationWidgetLayoutMode,
    cornerDp: Float,
    accentColor: Color,
    inactiveTrackColor: Color,
    isInteractive: Boolean,
    showInsideLabel: Boolean = true,
    largeTileStyle: LargeTileCustomStyle? = null,
    tileId: String = COMP_STOPWATCH_BASE_ID,
    isExtraLarge: Boolean = false,
    onToggle: () -> Unit = {},
    onLap: () -> Unit = {},
    onReset: () -> Unit = {},
    onCardClick: () -> Unit = {},
    onLongClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val palette = rememberComplicationWidgetPalette(
        accentColor = accentColor,
        inactiveTrackColor = inactiveTrackColor,
        largeTileStyle = largeTileStyle,
        isDark = isDark,
        isActive = sw.isRunning
    )
    val compElements = remember(largeTileStyle) { resolveComplicationElementsConfig(largeTileStyle, null) }
    val s = compElements.innerScale
    val barThickness = compElements.indicatorThickness.barHeightDp
    val elapsedText = ComplicationDataHub.formatDurationPrecise(sw.elapsedMs, showTenths = sw.isRunning)
    val latestLap = sw.laps.firstOrNull()?.let { "Lap ${sw.laps.size}: ${ComplicationDataHub.formatDurationPrecise(it, showTenths = true)}" }
        ?: if (sw.isRunning) (sw.externalAppName ?: "Running") else if (sw.elapsedMs > 0L) "Paused" else "Ready"

    ComplicationWidgetCardSurface(
        palette = palette,
        cornerDp = cornerDp,
        isInteractive = isInteractive,
        semanticDescription = "Stopwatch $elapsedText",
        tag = "stopwatch_complication_widget",
        onClick = onCardClick,
        onLongClick = onLongClick,
        modifier = modifier
    ) {
        val compact = maxHeight < 70.dp
        val isWide = maxWidth >= 190.dp
        val spacious = isExtraLarge || (maxWidth >= 230.dp && maxHeight >= 150.dp) || maxHeight >= 230.dp
        when (layoutMode) {
            ComplicationWidgetLayoutMode.HORIZONTAL -> {
                val wideExtra = isExtraLarge || maxWidth >= 240.dp
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 10.dp, vertical = if (compact) 6.dp else 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val iconBlock: @Composable () -> Unit = {
                        if (compElements.showIcon) {
                            Box(
                                modifier = Modifier
                                    .size(((if (compact) 28f else 32f) * s).coerceIn(22f, 40f).dp)
                                    .let { m -> if (compElements.showSecondaryMeta) m.clip(CircleShape).background(palette.iconContainerBg) else m },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.AvTimer, null, tint = palette.primaryFill, modifier = Modifier.size((16f * s).coerceIn(13f, 22f).dp))
                            }
                        }
                    }
                    val infoBlock: @Composable (Modifier) -> Unit = { mod ->
                        Column(
                            modifier = mod,
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            if (compElements.showValue || (showInsideLabel && isWide && compElements.showSecondaryMeta)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (compElements.showValue) {
                                        Text(
                                            text = elapsedText,
                                            style = tabularTextStyle((14f * s).coerceIn(10f, 20f), FontWeight.ExtraBold),
                                            color = palette.titleColor,
                                            maxLines = 1
                                        )
                                    }
                                    if (showInsideLabel && isWide && compElements.showSecondaryMeta) {
                                        Text(
                                            text = latestLap,
                                            fontSize = (10f * s).coerceIn(8.5f, 14f).sp,
                                            color = palette.subtitleColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            textAlign = TextAlign.End,
                                            modifier = Modifier.weight(1f),
                                            style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                                        )
                                    }
                                }
                            }
                            if (compElements.showIndicator) {
                                LinearMetricBar(
                                    progress = sw.progress,
                                    fillColor = palette.primaryFill,
                                    trackColor = palette.trackFill,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(barThickness)
                                )
                            }
                        }
                    }
                    val controlsBlock: @Composable () -> Unit = {
                        WidgetActionPill(
                            icon = if (sw.isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (sw.isRunning) "Pause stopwatch" else "Start stopwatch",
                            bgColor = palette.primaryFill,
                            tint = palette.onFillColor,
                            sizeDp = if (compact) 30.dp else 34.dp,
                            isInteractive = isInteractive,
                            tag = "stopwatch_toggle_$tileId",
                            onClick = onToggle
                        )
                        if (wideExtra) {
                            WidgetActionPill(
                                icon = Icons.Default.Flag,
                                contentDescription = "Lap stopwatch",
                                bgColor = palette.iconContainerBg,
                                tint = palette.primaryFill,
                                sizeDp = if (compact) 30.dp else 34.dp,
                                isInteractive = isInteractive,
                                tag = "stopwatch_lap_$tileId",
                                onClick = onLap
                            )
                            WidgetActionPill(
                                icon = Icons.Default.Refresh,
                                contentDescription = "Reset stopwatch",
                                bgColor = palette.trackFill,
                                tint = palette.titleColor,
                                sizeDp = if (compact) 30.dp else 34.dp,
                                isInteractive = isInteractive,
                                tag = "stopwatch_reset_$tileId",
                                onClick = onReset
                            )
                        } else if (isWide) {
                            WidgetActionPill(
                                icon = if (sw.isRunning) Icons.Default.Flag else Icons.Default.Refresh,
                                contentDescription = if (sw.isRunning) "Lap stopwatch" else "Reset stopwatch",
                                bgColor = palette.iconContainerBg,
                                tint = palette.primaryFill,
                                sizeDp = if (compact) 30.dp else 34.dp,
                                isInteractive = isInteractive,
                                tag = if (sw.isRunning) "stopwatch_lap_$tileId" else "stopwatch_reset_$tileId",
                                onClick = if (sw.isRunning) onLap else onReset
                            )
                        }
                    }
                    if (compElements.flipArrangement) {
                        controlsBlock()
                        infoBlock(Modifier.weight(1f))
                        iconBlock()
                    } else {
                        iconBlock()
                        infoBlock(Modifier.weight(1f))
                        controlsBlock()
                    }
                }
            }
            ComplicationWidgetLayoutMode.VERTICAL -> {
                val tall = maxHeight >= 210.dp
                val compactVert = maxHeight < 145.dp
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 8.dp, vertical = if (tall) 12.dp else if (compactVert) 7.dp else 9.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    if (compElements.showIcon) {
                        Icon(
                            Icons.Default.AvTimer,
                            null,
                            tint = palette.primaryFill,
                            modifier = Modifier.size(((if (tall) 20f else if (compactVert) 16f else 18f) * s).coerceIn(13f, 26f).dp)
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(if (tall) 10.dp else if (compactVert) 4.dp else 6.dp, Alignment.CenterVertically)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            if (compElements.showValue) {
                                Text(
                                    text = sw.compactSubline,
                                    style = tabularTextStyle(((if (tall) 15f else 14f) * s).coerceIn(10f, 21f), FontWeight.ExtraBold),
                                    color = palette.titleColor,
                                    maxLines = 1
                                )
                            }
                            if (compElements.showSecondaryMeta) {
                                Text(
                                    text = if (sw.laps.isNotEmpty()) "${sw.laps.size} laps" else if (sw.isRunning) "Running" else "Ready",
                                    fontSize = (9.5f * s).coerceIn(8f, 14f).sp,
                                    color = palette.subtitleColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                                )
                            }
                        }
                        if (compElements.showIndicator) {
                            LinearMetricBar(
                                progress = sw.progress,
                                fillColor = palette.primaryFill,
                                trackColor = palette.trackFill,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(barThickness.coerceAtLeast(if (tall) 6.dp else 4.5.dp))
                            )
                        }
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        WidgetActionPill(
                            icon = if (sw.isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (sw.isRunning) "Pause stopwatch" else "Start stopwatch",
                            bgColor = palette.primaryFill,
                            tint = palette.onFillColor,
                            sizeDp = if (tall) 38.dp else if (compactVert) 30.dp else 34.dp,
                            isInteractive = isInteractive,
                            tag = "stopwatch_toggle_$tileId",
                            onClick = onToggle
                        )
                        if (spacious) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                WidgetActionPill(
                                    icon = Icons.Default.Flag,
                                    contentDescription = "Record lap",
                                    bgColor = palette.iconContainerBg,
                                    tint = palette.primaryFill,
                                    sizeDp = 30.dp,
                                    isInteractive = isInteractive,
                                    tag = "stopwatch_lap_$tileId",
                                    onClick = onLap
                                )
                                WidgetActionPill(
                                    icon = Icons.Default.Refresh,
                                    contentDescription = "Reset stopwatch",
                                    bgColor = palette.trackFill,
                                    tint = palette.titleColor,
                                    sizeDp = 30.dp,
                                    isInteractive = isInteractive,
                                    tag = "stopwatch_reset_$tileId",
                                    onClick = onReset
                                )
                            }
                        }
                    }
                }
            }
            ComplicationWidgetLayoutMode.EXPANDED -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(if (spacious) 14.dp else 12.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val leftHeader: @Composable () -> Unit = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (compElements.showIcon) {
                                    Icon(
                                        Icons.Default.AvTimer,
                                        null,
                                        tint = palette.primaryFill,
                                        modifier = Modifier.size(((if (spacious) 20f else 16f) * s).coerceIn(13f, 26f).dp)
                                    )
                                }
                                if (showInsideLabel && compElements.showTitle) {
                                    Text(
                                        "Stopwatch",
                                        fontSize = ((if (spacious) 14f else 12f) * s).coerceIn(10f, 18f).sp,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.titleColor
                                    )
                                }
                            }
                        }
                        val rightHeader: @Composable () -> Unit = {
                            if (compElements.showSecondaryMeta) {
                                Text(
                                    text = latestLap,
                                    style = tabularTextStyle(((if (spacious) 11.5f else 10.5f) * s).coerceIn(9f, 15f), FontWeight.SemiBold),
                                    color = palette.primaryFill,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (compElements.flipArrangement) {
                            rightHeader()
                            leftHeader()
                        } else {
                            leftHeader()
                            rightHeader()
                        }
                    }

                    if (compElements.showValue) {
                        Text(
                            text = elapsedText,
                            style = tabularTextStyle(((if (spacious) 30f else 22f) * s).coerceIn(16f, 38f), FontWeight.ExtraBold),
                            color = palette.titleColor,
                            maxLines = 1
                        )
                    }

                    if (spacious && sw.laps.isNotEmpty() && compElements.showSecondaryMeta) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            sw.laps.take(3).forEachIndexed { idx, lapMs ->
                                val lapNum = sw.laps.size - idx
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Lap $lapNum",
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.subtitleColor
                                    )
                                    Text(
                                        text = ComplicationDataHub.formatDurationPrecise(lapMs, showTenths = true),
                                        style = tabularTextStyle(10.5f, FontWeight.Bold),
                                        color = palette.titleColor
                                    )
                                }
                            }
                        }
                    }

                    if (compElements.showIndicator) {
                        LinearMetricBar(
                            progress = sw.progress,
                            fillColor = palette.primaryFill,
                            trackColor = palette.trackFill,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(barThickness.coerceAtLeast(if (spacious) 8.dp else 6.dp))
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        WidgetTextActionChip(
                            icon = if (sw.isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                            label = if (sw.isRunning) "Pause" else "Start",
                            bgColor = palette.primaryFill,
                            contentColor = palette.onFillColor,
                            isInteractive = isInteractive,
                            tag = "stopwatch_toggle_$tileId",
                            onClick = onToggle,
                            modifier = Modifier.weight(1f)
                        )
                        if (spacious) {
                            WidgetTextActionChip(
                                icon = Icons.Default.Flag,
                                label = "Lap",
                                bgColor = palette.iconContainerBg,
                                contentColor = palette.primaryFill,
                                isInteractive = isInteractive,
                                tag = "stopwatch_lap_$tileId",
                                onClick = onLap,
                                modifier = Modifier.weight(0.85f)
                            )
                            WidgetTextActionChip(
                                icon = Icons.Default.Refresh,
                                label = "Reset",
                                bgColor = palette.trackFill,
                                contentColor = palette.titleColor,
                                isInteractive = isInteractive,
                                tag = "stopwatch_reset_$tileId",
                                onClick = onReset,
                                modifier = Modifier.weight(0.85f)
                            )
                        } else {
                            WidgetActionPill(
                                icon = if (sw.isRunning) Icons.Default.Flag else Icons.Default.Refresh,
                                contentDescription = if (sw.isRunning) "Record lap" else "Reset stopwatch",
                                bgColor = palette.iconContainerBg,
                                tint = palette.primaryFill,
                                sizeDp = 32.dp,
                                isInteractive = isInteractive,
                                tag = if (sw.isRunning) "stopwatch_lap_$tileId" else "stopwatch_reset_$tileId",
                                onClick = if (sw.isRunning) onLap else onReset
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TargetEventComplicationCard(
    cd: com.example.system.EventCountdownState,
    layoutMode: ComplicationWidgetLayoutMode,
    cornerDp: Float,
    accentColor: Color,
    inactiveTrackColor: Color,
    isInteractive: Boolean,
    showInsideLabel: Boolean = true,
    largeTileStyle: LargeTileCustomStyle? = null,
    tileId: String = COMP_COUNTDOWN_BASE_ID,
    isExtraLarge: Boolean = false,
    onAdjustDays: (Int) -> Unit = {},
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
        isActive = cd.isPast
    )
    val compElements = remember(largeTileStyle) { resolveComplicationElementsConfig(largeTileStyle, null) }
    val s = compElements.innerScale
    val barThickness = compElements.indicatorThickness.barHeightDp
    val detailText = when {
        cd.isPast -> "Event arrived"
        cd.daysLeft >= 1L -> "${cd.daysLeft}d ${cd.hoursLeft}h left"
        cd.hoursLeft >= 1L -> "${cd.hoursLeft}h ${cd.minutesLeft}m left"
        else -> "${cd.minutesLeft}m left"
    }

    ComplicationWidgetCardSurface(
        palette = palette,
        cornerDp = cornerDp,
        isInteractive = isInteractive,
        semanticDescription = "${cd.eventName}, $detailText",
        tag = "target_event_complication_widget",
        onClick = onClick,
        onLongClick = onLongClick,
        modifier = modifier
    ) {
        val compact = maxHeight < 70.dp
        val spacious = isExtraLarge || (maxWidth >= 230.dp && maxHeight >= 150.dp) || maxHeight >= 230.dp
        when (layoutMode) {
            ComplicationWidgetLayoutMode.HORIZONTAL -> {
                val wideExtra = isExtraLarge || maxWidth >= 240.dp
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp, vertical = if (compact) 7.dp else 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val iconBlock: @Composable () -> Unit = {
                        if (compElements.showIcon) {
                            Box(
                                modifier = Modifier
                                    .size(((if (compact) 28f else 32f) * s).coerceIn(22f, 40f).dp)
                                    .let { m -> if (compElements.showSecondaryMeta) m.clip(CircleShape).background(palette.iconContainerBg) else m },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Event, null, tint = palette.primaryFill, modifier = Modifier.size((16f * s).coerceIn(13f, 22f).dp))
                            }
                        }
                    }
                    val infoBlock: @Composable (Modifier) -> Unit = { mod ->
                        Column(
                            modifier = mod,
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            if (compElements.showTitle || compElements.showValue) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (compElements.showTitle) {
                                        Text(
                                            text = if (showInsideLabel) cd.eventName else "Countdown",
                                            fontSize = (12f * s).coerceIn(9.5f, 17f).sp,
                                            fontWeight = FontWeight.Bold,
                                            color = palette.titleColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f).padding(end = 6.dp)
                                        )
                                    }
                                    if (compElements.showValue) {
                                        Text(
                                            text = cd.compactSubline,
                                            style = tabularTextStyle((13f * s).coerceIn(10f, 19f), FontWeight.ExtraBold),
                                            color = palette.primaryFill,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                            if (compElements.showIndicator) {
                                LinearMetricBar(
                                    progress = 1f - cd.progress.coerceIn(0f, 0.96f),
                                    fillColor = palette.primaryFill,
                                    trackColor = palette.trackFill,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(barThickness)
                                )
                            }
                        }
                    }
                    if (compElements.flipArrangement) {
                        infoBlock(Modifier.weight(1f))
                        iconBlock()
                    } else {
                        iconBlock()
                        infoBlock(Modifier.weight(1f))
                    }
                    if (wideExtra) {
                        WidgetActionPill(
                            icon = Icons.Default.Remove,
                            contentDescription = "Subtract 1 day",
                            bgColor = palette.iconContainerBg,
                            tint = palette.primaryFill,
                            sizeDp = if (compact) 28.dp else 32.dp,
                            isInteractive = isInteractive,
                            tag = "countdown_minus1d_$tileId",
                            onClick = { onAdjustDays(-1) }
                        )
                        WidgetActionPill(
                            icon = Icons.Default.Add,
                            contentDescription = "Add 1 day",
                            bgColor = palette.primaryFill,
                            tint = palette.onFillColor,
                            sizeDp = if (compact) 28.dp else 32.dp,
                            isInteractive = isInteractive,
                            tag = "countdown_plus1d_$tileId",
                            onClick = { onAdjustDays(1) }
                        )
                    }
                }
            }
            ComplicationWidgetLayoutMode.VERTICAL -> {
                val tall = maxHeight >= 210.dp
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 8.dp, vertical = if (tall) 12.dp else 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    if (compElements.showIcon) {
                        Box(
                            modifier = Modifier
                                .size((30f * s).coerceIn(22f, 40f).dp)
                                .let { m -> if (compElements.showSecondaryMeta) m.clip(CircleShape).background(palette.iconContainerBg) else m },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Event, null, tint = palette.primaryFill, modifier = Modifier.size((16f * s).coerceIn(13f, 22f).dp))
                        }
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically)
                    ) {
                        if (compElements.showValue) {
                            Text(
                                text = cd.compactSubline,
                                style = tabularTextStyle(((if (tall) 17f else 16f) * s).coerceIn(12f, 24f), FontWeight.ExtraBold),
                                color = palette.primaryFill,
                                maxLines = 1
                            )
                        }
                        if (compElements.showTitle) {
                            Text(
                                text = cd.eventName,
                                fontSize = (10f * s).coerceIn(8.5f, 15f).sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.titleColor,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (compElements.showIndicator) {
                        LinearMetricBar(
                            progress = 1f - cd.progress.coerceIn(0f, 0.96f),
                            fillColor = palette.primaryFill,
                            trackColor = palette.trackFill,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(barThickness.coerceAtLeast(if (tall) 6.dp else 5.dp))
                        )
                    }
                    if (spacious) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            WidgetActionPill(
                                icon = Icons.Default.Remove,
                                contentDescription = "Subtract 1 day",
                                bgColor = palette.iconContainerBg,
                                tint = palette.primaryFill,
                                sizeDp = 30.dp,
                                isInteractive = isInteractive,
                                tag = "countdown_minus1d_$tileId",
                                onClick = { onAdjustDays(-1) }
                            )
                            WidgetActionPill(
                                icon = Icons.Default.Add,
                                contentDescription = "Add 1 day",
                                bgColor = palette.primaryFill,
                                tint = palette.onFillColor,
                                sizeDp = 30.dp,
                                isInteractive = isInteractive,
                                tag = "countdown_plus1d_$tileId",
                                onClick = { onAdjustDays(1) }
                            )
                        }
                    }
                }
            }
            ComplicationWidgetLayoutMode.EXPANDED -> {
                val showBreakdownTiles = spacious && maxHeight >= 205.dp && compElements.showValue
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(if (maxHeight >= 230.dp) 14.dp else 10.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val iconPart: @Composable () -> Unit = {
                            if (compElements.showIcon) {
                                Box(
                                    modifier = Modifier
                                        .size(((if (spacious) 32f else 30f) * s).coerceIn(24f, 42f).dp)
                                        .let { m -> if (compElements.showSecondaryMeta) m.clip(CircleShape).background(palette.iconContainerBg) else m },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.Event, null, tint = palette.primaryFill, modifier = Modifier.size(((if (spacious) 17f else 16f) * s).coerceIn(13f, 22f).dp))
                                }
                            }
                        }
                        val pillPart: @Composable () -> Unit = {
                            if (compElements.showValue) {
                                Box(
                                    modifier = Modifier
                                        .let { m ->
                                            if (compElements.showSecondaryMeta) {
                                                m.clip(RoundedCornerShape(percent = 50))
                                                    .background(palette.trackFill)
                                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                                            } else m
                                        }
                                ) {
                                    Text(
                                        text = cd.compactSubline,
                                        style = tabularTextStyle(((if (spacious) 14f else 12f) * s).coerceIn(10f, 20f), FontWeight.ExtraBold),
                                        color = palette.primaryFill,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                        if (compElements.flipArrangement) {
                            pillPart()
                            iconPart()
                        } else {
                            iconPart()
                            pillPart()
                        }
                    }

                    if (compElements.showTitle || compElements.showSecondaryMeta) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            if (compElements.showTitle) {
                                Text(
                                    text = cd.eventName,
                                    fontSize = ((if (spacious) 15f else 13.5f) * s).coerceIn(10f, 20f).sp,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.titleColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                                )
                            }
                            if (compElements.showSecondaryMeta && !showBreakdownTiles) {
                                Text(
                                    text = detailText,
                                    fontSize = ((if (spacious) 12f else 11f) * s).coerceIn(9f, 15f).sp,
                                    lineHeight = ((if (spacious) 14f else 12.5f) * s).coerceIn(11f, 18f).sp,
                                    color = palette.subtitleColor,
                                    maxLines = if (spacious) 1 else 2,
                                    overflow = TextOverflow.Ellipsis,
                                    style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                                )
                            }
                        }
                    }

                    if (showBreakdownTiles) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                "${cd.daysLeft}" to "DAYS",
                                "${cd.hoursLeft}" to "HRS",
                                "${cd.minutesLeft}" to "MIN"
                            ).forEach { (num, unit) ->
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(palette.trackFill)
                                        .padding(vertical = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = num,
                                        style = tabularTextStyle((14.5f * s).coerceIn(11f, 20f), FontWeight.ExtraBold),
                                        color = palette.primaryFill,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = unit,
                                        fontSize = 8.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.subtitleColor,
                                        maxLines = 1,
                                        style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                                    )
                                }
                            }
                        }
                    }

                    if (compElements.showIndicator) {
                        LinearMetricBar(
                            progress = 1f - cd.progress.coerceIn(0f, 0.96f),
                            fillColor = palette.primaryFill,
                            trackColor = palette.trackFill,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(barThickness.coerceAtLeast(if (spacious) 8.dp else 6.5.dp))
                        )
                    }

                    if (spacious) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            WidgetCompactLabelChip(
                                label = "-1d",
                                bgColor = palette.iconContainerBg,
                                contentColor = palette.primaryFill,
                                isInteractive = isInteractive,
                                tag = "countdown_minus1d_$tileId",
                                onClick = { onAdjustDays(-1) },
                                modifier = Modifier.weight(1f)
                            )
                            WidgetCompactLabelChip(
                                label = "+1d",
                                bgColor = palette.primaryFill,
                                contentColor = palette.onFillColor,
                                isInteractive = isInteractive,
                                tag = "countdown_plus1d_$tileId",
                                onClick = { onAdjustDays(1) },
                                modifier = Modifier.weight(1f)
                            )
                            WidgetTextActionChip(
                                icon = Icons.Default.Edit,
                                label = "Edit",
                                bgColor = palette.trackFill,
                                contentColor = palette.titleColor,
                                isInteractive = isInteractive,
                                tag = "countdown_edit_$tileId",
                                onClick = onClick,
                                modifier = Modifier.weight(1.1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SignalComplicationCard(
    sig: com.example.system.SignalQualityState,
    layoutMode: ComplicationWidgetLayoutMode,
    cornerDp: Float,
    accentColor: Color,
    inactiveTrackColor: Color,
    isInteractive: Boolean,
    showInsideLabel: Boolean = true,
    largeTileStyle: LargeTileCustomStyle? = null,
    tileId: String = "comp_signal",
    isExtraLarge: Boolean = false,
    onRefresh: () -> Unit = {},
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
        isActive = sig.isConnected
    )
    val compElements = remember(largeTileStyle) { resolveComplicationElementsConfig(largeTileStyle, null) }
    val s = compElements.innerScale
    val icon = when {
        !sig.isConnected -> Icons.Default.SignalCellularOff
        sig.transportLabel.contains("Wi-Fi", ignoreCase = true) -> Icons.Default.Wifi
        else -> Icons.Default.SignalCellularAlt
    }
    val techDetail = buildString {
        append(sig.qualityLabel)
        sig.rssiDbm?.let { append(" • ${it} dBm") }
        sig.linkSpeedMbps?.takeIf { it > 0 }?.let { append(" • ${it} Mbps") }
    }

    ComplicationWidgetCardSurface(
        palette = palette,
        cornerDp = cornerDp,
        isInteractive = isInteractive,
        semanticDescription = "Signal ${sig.networkTypeShort} ${sig.strengthPct}% ${sig.qualityLabel}",
        tag = "signal_complication_widget",
        onClick = onClick,
        onLongClick = onLongClick,
        modifier = modifier
    ) {
        val compact = maxHeight < 70.dp
        val spacious = isExtraLarge || (maxWidth >= 230.dp && maxHeight >= 150.dp) || maxHeight >= 230.dp
        when (layoutMode) {
            ComplicationWidgetLayoutMode.HORIZONTAL -> {
                val narrowHorizontal = maxWidth < 185.dp
                val wideExtra = isExtraLarge || maxWidth >= 240.dp
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = if (narrowHorizontal) 10.dp else 12.dp, vertical = if (compact) 7.dp else 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (narrowHorizontal) 8.dp else 10.dp)
                ) {
                    val iconPart: @Composable () -> Unit = {
                        if (compElements.showIcon) {
                            Box(
                                modifier = Modifier
                                    .size(((if (compact) 28f else 32f) * s).coerceIn(22f, 40f).dp)
                                    .let { m -> if (compElements.showSecondaryMeta) m.clip(CircleShape).background(palette.iconContainerBg) else m },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(icon, null, tint = palette.primaryFill, modifier = Modifier.size((16f * s).coerceIn(13f, 22f).dp))
                            }
                        }
                    }
                    val infoPart: @Composable (Modifier) -> Unit = { mod ->
                        Column(
                            modifier = mod,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            if (compElements.showTitle) {
                                Text(
                                    text = if (showInsideLabel) sig.networkTypeShort else sig.qualityLabel,
                                    fontSize = (12.5f * s).coerceIn(9.5f, 17f).sp,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.titleColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                                )
                            }
                            if (compElements.showValue || compElements.showSecondaryMeta) {
                                Text(
                                    text = if (sig.isConnected) "${sig.strengthPct}% • ${sig.qualityLabel}" else "Disconnected",
                                    style = tabularTextStyle(((if (narrowHorizontal) 10f else 10.5f) * s).coerceIn(8.5f, 15f), FontWeight.Medium).copy(lineHeight = 11.5.sp),
                                    color = palette.subtitleColor,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    val barsPart: @Composable () -> Unit = {
                        if (compElements.showIndicator) {
                            SteppedSignalBars(
                                strengthFraction = sig.progress,
                                activeColor = palette.primaryFill,
                                inactiveColor = palette.trackFill,
                                modifier = Modifier
                                    .size(width = if (narrowHorizontal) 22.dp else 28.dp, height = 18.dp)
                            )
                        }
                    }
                    if (compElements.flipArrangement) {
                        barsPart()
                        infoPart(Modifier.weight(1f))
                        iconPart()
                    } else {
                        iconPart()
                        infoPart(Modifier.weight(1f))
                        barsPart()
                    }
                    if (wideExtra) {
                        WidgetActionPill(
                            icon = Icons.Default.Refresh,
                            contentDescription = "Refresh signal",
                            bgColor = palette.iconContainerBg,
                            tint = palette.primaryFill,
                            sizeDp = if (compact) 28.dp else 32.dp,
                            isInteractive = isInteractive,
                            tag = "signal_refresh_$tileId",
                            onClick = onRefresh
                        )
                    }
                }
            }
            ComplicationWidgetLayoutMode.VERTICAL -> {
                val tall = maxHeight >= 210.dp
                val compactVert = maxHeight < 145.dp
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 6.dp, vertical = if (tall) 12.dp else if (compactVert) 7.dp else 9.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    if (compElements.showIcon) {
                        Icon(
                            icon,
                            null,
                            tint = palette.primaryFill,
                            modifier = Modifier.size(((if (tall) 20f else if (compactVert) 16f else 18f) * s).coerceIn(13f, 26f).dp)
                        )
                    }
                    if (compElements.showIndicator) {
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            SteppedSignalBars(
                                strengthFraction = sig.progress,
                                activeColor = palette.primaryFill,
                                inactiveColor = palette.trackFill,
                                modifier = Modifier
                                    .size(
                                        width = if (tall) 42.dp else 34.dp,
                                        height = if (tall) 46.dp else if (compactVert) 24.dp else 32.dp
                                    )
                            )
                        }
                    } else {
                        Box(modifier = Modifier.weight(1f))
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        if (compElements.showValue) {
                            Text(
                                text = "${sig.strengthPct}%",
                                style = tabularTextStyle((13f * s).coerceIn(10f, 18f), FontWeight.ExtraBold),
                                color = palette.primaryFill,
                                maxLines = 1
                            )
                        }
                        if (compElements.showTitle) {
                            Text(
                                text = sig.networkTypeShort,
                                fontSize = (9.5f * s).coerceIn(8f, 14f).sp,
                                lineHeight = (11f * s).coerceIn(9.5f, 16f).sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.subtitleColor,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                            )
                        }
                    }
                    if (spacious) {
                        WidgetActionPill(
                            icon = Icons.Default.Refresh,
                            contentDescription = "Refresh signal",
                            bgColor = palette.iconContainerBg,
                            tint = palette.primaryFill,
                            sizeDp = 30.dp,
                            isInteractive = isInteractive,
                            tag = "signal_refresh_$tileId",
                            onClick = onRefresh
                        )
                    }
                }
            }
            ComplicationWidgetLayoutMode.EXPANDED -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(if (spacious) 14.dp else 12.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val iconPart: @Composable () -> Unit = {
                            if (compElements.showIcon) {
                                Box(
                                    modifier = Modifier
                                        .size(((if (spacious) 36f else 30f) * s).coerceIn(24f, 46f).dp)
                                        .let { m -> if (compElements.showSecondaryMeta) m.clip(CircleShape).background(palette.iconContainerBg) else m },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(icon, null, tint = palette.primaryFill, modifier = Modifier.size(((if (spacious) 19f else 16f) * s).coerceIn(13f, 25f).dp))
                                }
                            }
                        }
                        val barsPart: @Composable () -> Unit = {
                            if (compElements.showIndicator) {
                                SteppedSignalBars(
                                    strengthFraction = sig.progress,
                                    activeColor = palette.primaryFill,
                                    inactiveColor = palette.trackFill,
                                    modifier = Modifier.size(
                                        width = if (spacious) 48.dp else 34.dp,
                                        height = if (spacious) 30.dp else 22.dp
                                    )
                                )
                            }
                        }
                        if (compElements.flipArrangement) {
                            barsPart()
                            iconPart()
                        } else {
                            iconPart()
                            barsPart()
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        if (compElements.showTitle || compElements.showValue) {
                            val headline = when {
                                compElements.showTitle && compElements.showValue -> "${sig.networkTypeShort} • ${sig.strengthPct}%"
                                compElements.showValue -> "${sig.strengthPct}%"
                                else -> sig.networkTypeShort
                            }
                            Text(
                                text = headline,
                                style = tabularTextStyle(((if (spacious) 18f else 14f) * s).coerceIn(11f, 24f), FontWeight.ExtraBold),
                                color = palette.titleColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (compElements.showSecondaryMeta) {
                            Text(
                                text = techDetail,
                                style = tabularTextStyle(((if (spacious) 12f else 10.5f) * s).coerceIn(9f, 15f), FontWeight.Medium).copy(lineHeight = 14.sp),
                                color = palette.subtitleColor,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (spacious) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            WidgetTextActionChip(
                                icon = Icons.Default.Refresh,
                                label = "Refresh",
                                bgColor = palette.primaryFill,
                                contentColor = palette.onFillColor,
                                isInteractive = isInteractive,
                                tag = "signal_refresh_$tileId",
                                onClick = onRefresh,
                                modifier = Modifier.weight(1f)
                            )
                            WidgetTextActionChip(
                                icon = Icons.Default.Settings,
                                label = "Settings",
                                bgColor = palette.iconContainerBg,
                                contentColor = palette.primaryFill,
                                isInteractive = isInteractive,
                                tag = "signal_settings_$tileId",
                                onClick = onClick,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WidgetActionPill(
    icon: ImageVector,
    contentDescription: String,
    bgColor: Color,
    tint: Color,
    sizeDp: Dp,
    isInteractive: Boolean,
    tag: String? = null,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .size(sizeDp)
            .clip(CircleShape)
            .background(bgColor)
            .semantics { this.contentDescription = contentDescription }
            .then(
                if (isInteractive) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = onClick
                    )
                } else Modifier
            )
            .let { if (tag != null) it.testTag(tag) else it },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size((sizeDp * 0.52f).coerceIn(14.dp, 20.dp))
        )
    }
}

@Composable
private fun WidgetTextActionChip(
    icon: ImageVector,
    label: String,
    bgColor: Color,
    contentColor: Color,
    isInteractive: Boolean,
    tag: String? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .height(32.dp)
            .clip(RoundedCornerShape(percent = 50))
            .background(bgColor)
            .semantics { contentDescription = label }
            .then(
                if (isInteractive) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = onClick
                    )
                } else Modifier
            )
            .padding(horizontal = 10.dp)
            .let { if (tag != null) it.testTag(tag) else it },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)
    ) {
        Icon(icon, null, tint = contentColor, modifier = Modifier.size(15.dp))
        Text(
            text = label,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun WidgetCompactLabelChip(
    label: String,
    bgColor: Color,
    contentColor: Color,
    isInteractive: Boolean,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .height(32.dp)
            .clip(RoundedCornerShape(percent = 50))
            .background(bgColor)
            .semantics { contentDescription = label }
            .then(
                if (isInteractive) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = onClick
                    )
                } else Modifier
            )
            .padding(horizontal = 6.dp)
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
