package com.example.ui.overlay

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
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
import com.example.model.LargeTileCustomStyle
import com.example.model.QsTileModel
import com.example.system.ComplicationDataHub
import com.example.system.ComplicationMicroWindowType
import com.example.ui.theme.LocalIsDarkTheme

/**
 * Unified dispatcher rendering all 9 rich complication widget kinds across any span larger than 1x1.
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
        RichComplicationWidgetKind.GOAL_PROGRESS -> MultiInstanceComplicationWidgetCell(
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
                onToggle = {
                    if (isInteractive) ComplicationDataHub.toggleTimer(context, tile.id) else onClick()
                },
                onAddOneMin = {
                    if (isInteractive) ComplicationDataHub.addOneMinuteToTimer(context, tile.id) else onClick()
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
    onToggle: () -> Unit = {},
    onAddOneMin: () -> Unit = {},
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
        when (layoutMode) {
            ComplicationWidgetLayoutMode.HORIZONTAL -> {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 10.dp, vertical = if (compact) 6.dp else 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (compact) 28.dp else 32.dp)
                            .clip(CircleShape)
                            .background(palette.iconContainerBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Timer,
                            contentDescription = null,
                            tint = palette.primaryFill,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = timeText,
                                style = tabularTextStyle(14f, FontWeight.ExtraBold),
                                color = palette.titleColor,
                                maxLines = 1
                            )
                            if (showInsideLabel && isWide) {
                                Text(
                                    text = statusText,
                                    fontSize = 10.5.sp,
                                    color = palette.subtitleColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.weight(1f),
                                    style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                                )
                            }
                        }
                        LinearMetricBar(
                            progress = timer.progress,
                            fillColor = palette.primaryFill,
                            trackColor = palette.trackFill,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.5.dp)
                        )
                    }
                    WidgetActionPill(
                        icon = if (timer.isFinished) Icons.Default.Check else if (timer.isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (timer.isFinished) "Dismiss timer" else if (timer.isRunning) "Pause timer" else "Start timer",
                        bgColor = palette.primaryFill,
                        tint = palette.onFillColor,
                        sizeDp = if (compact) 30.dp else 34.dp,
                        isInteractive = isInteractive,
                        onClick = onToggle
                    )
                    if (isWide) {
                        WidgetActionPill(
                            icon = Icons.Default.Add,
                            contentDescription = "Add 1 minute",
                            bgColor = palette.iconContainerBg,
                            tint = palette.primaryFill,
                            sizeDp = if (compact) 30.dp else 34.dp,
                            isInteractive = isInteractive,
                            onClick = onAddOneMin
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
                        .padding(horizontal = 8.dp, vertical = if (tall) 12.dp else if (compactVert) 7.dp else 9.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Icon(
                        imageVector = Icons.Default.Timer,
                        contentDescription = null,
                        tint = palette.primaryFill,
                        modifier = Modifier.size(if (tall) 20.dp else if (compactVert) 16.dp else 18.dp)
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(if (tall) 10.dp else if (compactVert) 4.dp else 6.dp, Alignment.CenterVertically)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = timer.compactSubline,
                                style = tabularTextStyle(if (tall) 15f else 14f, FontWeight.ExtraBold),
                                color = palette.titleColor,
                                maxLines = 1
                            )
                            Text(
                                text = statusText,
                                fontSize = 9.5.sp,
                                color = palette.subtitleColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                            )
                        }
                        LinearMetricBar(
                            progress = timer.progress,
                            fillColor = palette.primaryFill,
                            trackColor = palette.trackFill,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(if (tall) 6.dp else 4.5.dp)
                        )
                    }
                    WidgetActionPill(
                        icon = if (timer.isFinished) Icons.Default.Check else if (timer.isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (timer.isFinished) "Dismiss timer" else if (timer.isRunning) "Pause timer" else "Start timer",
                        bgColor = palette.primaryFill,
                        tint = palette.onFillColor,
                        sizeDp = if (tall) 38.dp else if (compactVert) 30.dp else 34.dp,
                        isInteractive = isInteractive,
                        onClick = onToggle
                    )
                }
            }
            ComplicationWidgetLayoutMode.EXPANDED -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.Timer, null, tint = palette.primaryFill, modifier = Modifier.size(16.dp))
                            if (showInsideLabel) {
                                Text("Timer", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = palette.titleColor)
                            }
                        }
                        Text(
                            text = statusText,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.primaryFill,
                            maxLines = 1
                        )
                    }

                    Text(
                        text = timeText,
                        style = tabularTextStyle(22f, FontWeight.ExtraBold),
                        color = palette.titleColor,
                        maxLines = 1
                    )

                    LinearMetricBar(
                        progress = timer.progress,
                        fillColor = palette.primaryFill,
                        trackColor = palette.trackFill,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        WidgetTextActionChip(
                            icon = if (timer.isFinished) Icons.Default.Check else if (timer.isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                            label = if (timer.isFinished) "Stop" else if (timer.isRunning) "Pause" else "Start",
                            bgColor = palette.primaryFill,
                            contentColor = palette.onFillColor,
                            isInteractive = isInteractive,
                            onClick = onToggle,
                            modifier = Modifier.weight(1f)
                        )
                        WidgetActionPill(
                            icon = Icons.Default.Add,
                            contentDescription = "Add 1 minute",
                            bgColor = palette.iconContainerBg,
                            tint = palette.primaryFill,
                            sizeDp = 32.dp,
                            isInteractive = isInteractive,
                            onClick = onAddOneMin
                        )
                        WidgetActionPill(
                            icon = Icons.Default.Refresh,
                            contentDescription = "Reset timer",
                            bgColor = palette.iconContainerBg,
                            tint = palette.titleColor,
                            sizeDp = 32.dp,
                            isInteractive = isInteractive,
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
        when (layoutMode) {
            ComplicationWidgetLayoutMode.HORIZONTAL -> {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 10.dp, vertical = if (compact) 6.dp else 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (compact) 28.dp else 32.dp)
                            .clip(CircleShape)
                            .background(palette.iconContainerBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.AvTimer, null, tint = palette.primaryFill, modifier = Modifier.size(16.dp))
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = elapsedText,
                                style = tabularTextStyle(14f, FontWeight.ExtraBold),
                                color = palette.titleColor,
                                maxLines = 1
                            )
                            if (showInsideLabel && isWide) {
                                Text(
                                    text = latestLap,
                                    fontSize = 10.sp,
                                    color = palette.subtitleColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.weight(1f),
                                    style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                                )
                            }
                        }
                        LinearMetricBar(
                            progress = sw.progress,
                            fillColor = palette.primaryFill,
                            trackColor = palette.trackFill,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.5.dp)
                        )
                    }
                    WidgetActionPill(
                        icon = if (sw.isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (sw.isRunning) "Pause stopwatch" else "Start stopwatch",
                        bgColor = palette.primaryFill,
                        tint = palette.onFillColor,
                        sizeDp = if (compact) 30.dp else 34.dp,
                        isInteractive = isInteractive,
                        onClick = onToggle
                    )
                    if (isWide) {
                        WidgetActionPill(
                            icon = if (sw.isRunning) Icons.Default.Flag else Icons.Default.Refresh,
                            contentDescription = if (sw.isRunning) "Lap stopwatch" else "Reset stopwatch",
                            bgColor = palette.iconContainerBg,
                            tint = palette.primaryFill,
                            sizeDp = if (compact) 30.dp else 34.dp,
                            isInteractive = isInteractive,
                            onClick = if (sw.isRunning) onLap else onReset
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
                        .padding(horizontal = 8.dp, vertical = if (tall) 12.dp else if (compactVert) 7.dp else 9.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Icon(Icons.Default.AvTimer, null, tint = palette.primaryFill, modifier = Modifier.size(if (tall) 20.dp else if (compactVert) 16.dp else 18.dp))
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(if (tall) 10.dp else if (compactVert) 4.dp else 6.dp, Alignment.CenterVertically)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = sw.compactSubline,
                                style = tabularTextStyle(if (tall) 15f else 14f, FontWeight.ExtraBold),
                                color = palette.titleColor,
                                maxLines = 1
                            )
                            Text(
                                text = if (sw.laps.isNotEmpty()) "${sw.laps.size} laps" else if (sw.isRunning) "Running" else "Ready",
                                fontSize = 9.5.sp,
                                color = palette.subtitleColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                            )
                        }
                        LinearMetricBar(
                            progress = sw.progress,
                            fillColor = palette.primaryFill,
                            trackColor = palette.trackFill,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(if (tall) 6.dp else 4.5.dp)
                        )
                    }
                    WidgetActionPill(
                        icon = if (sw.isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (sw.isRunning) "Pause stopwatch" else "Start stopwatch",
                        bgColor = palette.primaryFill,
                        tint = palette.onFillColor,
                        sizeDp = if (tall) 38.dp else if (compactVert) 30.dp else 34.dp,
                        isInteractive = isInteractive,
                        onClick = onToggle
                    )
                }
            }
            ComplicationWidgetLayoutMode.EXPANDED -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.AvTimer, null, tint = palette.primaryFill, modifier = Modifier.size(16.dp))
                            if (showInsideLabel) {
                                Text("Stopwatch", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = palette.titleColor)
                            }
                        }
                        Text(
                            text = latestLap,
                            style = tabularTextStyle(10.5f, FontWeight.SemiBold),
                            color = palette.primaryFill,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Text(
                        text = elapsedText,
                        style = tabularTextStyle(22f, FontWeight.ExtraBold),
                        color = palette.titleColor,
                        maxLines = 1
                    )

                    LinearMetricBar(
                        progress = sw.progress,
                        fillColor = palette.primaryFill,
                        trackColor = palette.trackFill,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                    )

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
                            onClick = onToggle,
                            modifier = Modifier.weight(1f)
                        )
                        WidgetActionPill(
                            icon = if (sw.isRunning) Icons.Default.Flag else Icons.Default.Refresh,
                            contentDescription = if (sw.isRunning) "Record lap" else "Reset stopwatch",
                            bgColor = palette.iconContainerBg,
                            tint = palette.primaryFill,
                            sizeDp = 32.dp,
                            isInteractive = isInteractive,
                            onClick = if (sw.isRunning) onLap else onReset
                        )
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
        when (layoutMode) {
            ComplicationWidgetLayoutMode.HORIZONTAL -> {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp, vertical = if (compact) 7.dp else 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (compact) 28.dp else 32.dp)
                            .clip(CircleShape)
                            .background(palette.iconContainerBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Event, null, tint = palette.primaryFill, modifier = Modifier.size(16.dp))
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (showInsideLabel) cd.eventName else "Countdown",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.titleColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f).padding(end = 6.dp)
                            )
                            Text(
                                text = cd.compactSubline,
                                style = tabularTextStyle(13f, FontWeight.ExtraBold),
                                color = palette.primaryFill,
                                maxLines = 1
                            )
                        }
                        LinearMetricBar(
                            progress = 1f - cd.progress.coerceIn(0f, 0.96f),
                            fillColor = palette.primaryFill,
                            trackColor = palette.trackFill,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.5.dp)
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
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(palette.iconContainerBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Event, null, tint = palette.primaryFill, modifier = Modifier.size(16.dp))
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically)
                    ) {
                        Text(
                            text = cd.compactSubline,
                            style = tabularTextStyle(if (tall) 17f else 16f, FontWeight.ExtraBold),
                            color = palette.primaryFill,
                            maxLines = 1
                        )
                        Text(
                            text = cd.eventName,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.titleColor,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    LinearMetricBar(
                        progress = 1f - cd.progress.coerceIn(0f, 0.96f),
                        fillColor = palette.primaryFill,
                        trackColor = palette.trackFill,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (tall) 6.dp else 5.dp)
                    )
                }
            }
            ComplicationWidgetLayoutMode.EXPANDED -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(palette.iconContainerBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Event, null, tint = palette.primaryFill, modifier = Modifier.size(16.dp))
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(percent = 50))
                                .background(palette.trackFill)
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = cd.compactSubline,
                                style = tabularTextStyle(12f, FontWeight.ExtraBold),
                                color = palette.primaryFill,
                                maxLines = 1
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = cd.eventName,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.titleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = detailText,
                            fontSize = 11.sp,
                            lineHeight = 12.5.sp,
                            color = palette.subtitleColor,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                        )
                    }

                    LinearMetricBar(
                        progress = 1f - cd.progress.coerceIn(0f, 0.96f),
                        fillColor = palette.primaryFill,
                        trackColor = palette.trackFill,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.5.dp)
                    )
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
        when (layoutMode) {
            ComplicationWidgetLayoutMode.HORIZONTAL -> {
                val narrowHorizontal = maxWidth < 185.dp
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = if (narrowHorizontal) 10.dp else 12.dp, vertical = if (compact) 7.dp else 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (narrowHorizontal) 8.dp else 10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (compact) 28.dp else 32.dp)
                            .clip(CircleShape)
                            .background(palette.iconContainerBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(icon, null, tint = palette.primaryFill, modifier = Modifier.size(16.dp))
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = if (showInsideLabel) sig.networkTypeShort else sig.qualityLabel,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.titleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                        )
                        Text(
                            text = if (sig.isConnected) "${sig.strengthPct}% • ${sig.qualityLabel}" else "Disconnected",
                            style = tabularTextStyle(if (narrowHorizontal) 10f else 10.5f, FontWeight.Medium).copy(lineHeight = 11.5.sp),
                            color = palette.subtitleColor,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    SteppedSignalBars(
                        strengthFraction = sig.progress,
                        activeColor = palette.primaryFill,
                        inactiveColor = palette.trackFill,
                        modifier = Modifier
                            .size(width = if (narrowHorizontal) 22.dp else 28.dp, height = 18.dp)
                    )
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
                    Icon(icon, null, tint = palette.primaryFill, modifier = Modifier.size(if (tall) 20.dp else if (compactVert) 16.dp else 18.dp))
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
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${sig.strengthPct}%",
                            style = tabularTextStyle(13f, FontWeight.ExtraBold),
                            color = palette.primaryFill,
                            maxLines = 1
                        )
                        Text(
                            text = sig.networkTypeShort,
                            fontSize = 9.5.sp,
                            lineHeight = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.subtitleColor,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                        )
                    }
                }
            }
            ComplicationWidgetLayoutMode.EXPANDED -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(palette.iconContainerBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(icon, null, tint = palette.primaryFill, modifier = Modifier.size(16.dp))
                        }
                        SteppedSignalBars(
                            strengthFraction = sig.progress,
                            activeColor = palette.primaryFill,
                            inactiveColor = palette.trackFill,
                            modifier = Modifier.size(width = 34.dp, height = 22.dp)
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "${sig.networkTypeShort} • ${sig.strengthPct}%",
                            style = tabularTextStyle(14f, FontWeight.ExtraBold),
                            color = palette.titleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = techDetail,
                            style = tabularTextStyle(10.5f, FontWeight.Medium).copy(lineHeight = 12.5.sp),
                            color = palette.subtitleColor,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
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
            ),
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
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .height(32.dp)
            .clip(RoundedCornerShape(percent = 50))
            .background(bgColor)
            .then(
                if (isInteractive) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = onClick
                    )
                } else Modifier
            )
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)
    ) {
        Icon(icon, null, tint = contentColor, modifier = Modifier.size(15.dp))
        Text(
            text = label,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            color = contentColor,
            maxLines = 1
        )
    }
}
