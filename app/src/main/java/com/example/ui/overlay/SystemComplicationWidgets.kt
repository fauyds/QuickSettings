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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.Icon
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
import com.example.model.LargeTileCustomStyle
import com.example.model.QsTileModel
import com.example.system.ComplicationDataHub
import com.example.system.NativeTileManager
import com.example.ui.theme.LocalIsDarkTheme
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.MutableStateFlow

@Composable
fun SystemComplicationWidgetCell(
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
    val mgr = NativeTileManager.instance
    val btOnFlow = remember(mgr) { mgr?.isBluetoothEnabled ?: MutableStateFlow(false) }
    val btNameFlow = remember(mgr) { mgr?.bluetoothDeviceName ?: MutableStateFlow<String?>(null) }
    val btLevelFlow = remember(mgr) { mgr?.bluetoothBatteryLevel ?: MutableStateFlow<Int?>(null) }
    val btOn by btOnFlow.collectAsState()
    val btName by btNameFlow.collectAsState()
    val btLevel by btLevelFlow.collectAsState()

    val (fallbackLabel, outsideSub) = when (kind) {
        RichComplicationWidgetKind.BT_BATTERY -> {
            val dev = btName?.takeIf { it.isNotBlank() }
            val sub = when {
                dev != null && btLevel != null -> "$dev • $btLevel%"
                dev != null -> dev
                btOn -> "Bluetooth On"
                else -> "Off"
            }
            "BT Battery" to sub
        }
        RichComplicationWidgetKind.CPU -> "CPU" to "${snapshot.cpu.loadPct}%"
        RichComplicationWidgetKind.RAM -> "RAM" to "${snapshot.ram.usagePct}%"
        RichComplicationWidgetKind.NET_SPEED -> "Net Speed" to snapshot.netSpeed.compactSubline
        RichComplicationWidgetKind.DOWNLOAD -> "Download" to snapshot.downloads.compactSubline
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
            RichComplicationWidgetKind.BT_BATTERY -> BtBatteryComplicationCard(
                btOn = btOn,
                deviceName = btName,
                batteryPct = btLevel,
                layoutMode = layoutMode,
                cornerDp = cornerDp,
                accentColor = accentColor,
                inactiveTrackColor = inactiveTrackColor,
                isInteractive = isInteractive,
                showInsideLabel = showInsideLabel,
                largeTileStyle = largeTileStyle,
                isExtraLarge = isExtraLarge,
                onRefresh = { if (isInteractive) ComplicationDataHub.refreshTelemetryNow() },
                onClick = onClick,
                onLongClick = onLongClick,
                modifier = cardMod
            )
            RichComplicationWidgetKind.CPU -> CpuComplicationCard(
                cpu = snapshot.cpu,
                layoutMode = layoutMode,
                cornerDp = cornerDp,
                accentColor = accentColor,
                inactiveTrackColor = inactiveTrackColor,
                isInteractive = isInteractive,
                showInsideLabel = showInsideLabel,
                largeTileStyle = largeTileStyle,
                isExtraLarge = isExtraLarge,
                onRefresh = { if (isInteractive) ComplicationDataHub.refreshTelemetryNow() },
                onClick = onClick,
                onLongClick = onLongClick,
                modifier = cardMod
            )
            RichComplicationWidgetKind.RAM -> RamComplicationCard(
                ram = snapshot.ram,
                layoutMode = layoutMode,
                cornerDp = cornerDp,
                accentColor = accentColor,
                inactiveTrackColor = inactiveTrackColor,
                isInteractive = isInteractive,
                showInsideLabel = showInsideLabel,
                largeTileStyle = largeTileStyle,
                isExtraLarge = isExtraLarge,
                onRefresh = { if (isInteractive) ComplicationDataHub.refreshTelemetryNow() },
                onClick = onClick,
                onLongClick = onLongClick,
                modifier = cardMod
            )
            RichComplicationWidgetKind.NET_SPEED -> NetSpeedComplicationCard(
                net = snapshot.netSpeed,
                layoutMode = layoutMode,
                cornerDp = cornerDp,
                accentColor = accentColor,
                inactiveTrackColor = inactiveTrackColor,
                isInteractive = isInteractive,
                showInsideLabel = showInsideLabel,
                largeTileStyle = largeTileStyle,
                isExtraLarge = isExtraLarge,
                onRefresh = { if (isInteractive) ComplicationDataHub.refreshTelemetryNow() },
                onResetPeak = { if (isInteractive) ComplicationDataHub.resetNetworkPeak() },
                onClick = onClick,
                onLongClick = onLongClick,
                modifier = cardMod
            )
            RichComplicationWidgetKind.DOWNLOAD -> DownloadComplicationCard(
                downloads = snapshot.downloads,
                layoutMode = layoutMode,
                cornerDp = cornerDp,
                accentColor = accentColor,
                inactiveTrackColor = inactiveTrackColor,
                isInteractive = isInteractive,
                showInsideLabel = showInsideLabel,
                largeTileStyle = largeTileStyle,
                isExtraLarge = isExtraLarge,
                onRefresh = { if (isInteractive) ComplicationDataHub.refreshTelemetryNow() },
                onClick = {
                    if (isInteractive) ComplicationDataHub.openActiveDownloadApp(context)
                    else onClick()
                },
                onLongClick = onLongClick,
                modifier = cardMod
            )
            else -> Unit
        }
    }
}

@Composable
fun BtBatteryComplicationCard(
    btOn: Boolean,
    deviceName: String?,
    batteryPct: Int?,
    layoutMode: ComplicationWidgetLayoutMode,
    cornerDp: Float,
    accentColor: Color,
    inactiveTrackColor: Color,
    isInteractive: Boolean,
    showInsideLabel: Boolean = true,
    largeTileStyle: LargeTileCustomStyle? = null,
    isExtraLarge: Boolean = false,
    onRefresh: () -> Unit = {},
    onClick: () -> Unit = {},
    onLongClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val hasDevice = !deviceName.isNullOrBlank()
    val effectivePct = (batteryPct ?: if (hasDevice) 100 else 0).coerceIn(0, 100)
    val progress = if (hasDevice) effectivePct / 100f else 0f
    val palette = rememberComplicationWidgetPalette(
        accentColor = accentColor,
        inactiveTrackColor = inactiveTrackColor,
        largeTileStyle = largeTileStyle,
        isDark = isDark,
        isActive = btOn && hasDevice
    )
    val headline = deviceName?.takeIf { it.isNotBlank() } ?: if (btOn) "Bluetooth On" else "BT Off"
    val metricText = if (hasDevice) "$effectivePct%" else if (btOn) "Ready" else "Off"
    val icon = if (hasDevice) Icons.Default.Headphones else Icons.Default.Bluetooth

    MetricWidgetCard(
        palette = palette,
        cornerDp = cornerDp,
        isInteractive = isInteractive,
        semanticDescription = "Bluetooth battery $headline $metricText",
        tag = "bt_battery_complication_widget",
        icon = icon,
        title = if (showInsideLabel) headline else "BT",
        subtitle = if (hasDevice) "Audio Device" else if (btOn) "No device" else "Tap to turn on",
        metricValue = metricText,
        progress = progress,
        layoutMode = layoutMode,
        largeTileStyle = largeTileStyle,
        isExtraLarge = isExtraLarge,
        onRefresh = onRefresh,
        onClick = onClick,
        onLongClick = onLongClick,
        modifier = modifier
    )
}

@Composable
fun CpuComplicationCard(
    cpu: com.example.system.CpuMonitorState,
    layoutMode: ComplicationWidgetLayoutMode,
    cornerDp: Float,
    accentColor: Color,
    inactiveTrackColor: Color,
    isInteractive: Boolean,
    showInsideLabel: Boolean = true,
    largeTileStyle: LargeTileCustomStyle? = null,
    isExtraLarge: Boolean = false,
    onRefresh: () -> Unit = {},
    onClick: () -> Unit = {},
    onLongClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val loadColor = ComplicationDataHub.loadGradientColor(cpu.progress)
    val palette = rememberComplicationWidgetPalette(
        accentColor = accentColor,
        inactiveTrackColor = inactiveTrackColor,
        largeTileStyle = largeTileStyle,
        isDark = isDark,
        isActive = cpu.loadPct >= 65,
        semanticAccentOverride = if (largeTileStyle?.customAccentArgb == null) loadColor else null
    )
    val detail = buildString {
        append("${cpu.coreCount}C")
        if (cpu.avgFreqMhz > 0) append(" • ${cpu.avgFreqMhz} MHz")
    }

    MetricWidgetCard(
        palette = palette,
        cornerDp = cornerDp,
        isInteractive = isInteractive,
        semanticDescription = "CPU usage ${cpu.loadPct}%, $detail",
        tag = "cpu_complication_widget",
        icon = Icons.Default.Memory,
        title = if (showInsideLabel) "CPU" else "${cpu.coreCount}C",
        subtitle = detail,
        metricValue = "${cpu.loadPct}%",
        progress = cpu.progress,
        layoutMode = layoutMode,
        largeTileStyle = largeTileStyle,
        isExtraLarge = isExtraLarge,
        onRefresh = onRefresh,
        onClick = onClick,
        onLongClick = onLongClick,
        modifier = modifier
    )
}

@Composable
fun RamComplicationCard(
    ram: com.example.system.RamMonitorState,
    layoutMode: ComplicationWidgetLayoutMode,
    cornerDp: Float,
    accentColor: Color,
    inactiveTrackColor: Color,
    isInteractive: Boolean,
    showInsideLabel: Boolean = true,
    largeTileStyle: LargeTileCustomStyle? = null,
    isExtraLarge: Boolean = false,
    onRefresh: () -> Unit = {},
    onClick: () -> Unit = {},
    onLongClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val loadColor = ComplicationDataHub.loadGradientColor(ram.progress)
    val palette = rememberComplicationWidgetPalette(
        accentColor = accentColor,
        inactiveTrackColor = inactiveTrackColor,
        largeTileStyle = largeTileStyle,
        isDark = isDark,
        isActive = ram.lowMemory || ram.usagePct >= 80,
        semanticAccentOverride = if (largeTileStyle?.customAccentArgb == null) loadColor else null
    )
    val detail = if (ram.totalGb > 0f) {
        String.format(Locale.US, "%.1f/%.1f GB", ram.usedGb, ram.totalGb)
    } else {
        String.format(Locale.US, "%.1f GB free", ram.availableGb)
    }
    val subNote = if (ram.lowMemory) "Low Memory" else String.format(Locale.US, "%.1fG free", ram.availableGb)

    MetricWidgetCard(
        palette = palette,
        cornerDp = cornerDp,
        isInteractive = isInteractive,
        semanticDescription = "RAM usage ${ram.usagePct}%, $detail",
        tag = "ram_complication_widget",
        icon = Icons.Default.Storage,
        title = if (showInsideLabel) "RAM" else detail,
        subtitle = if (layoutMode == ComplicationWidgetLayoutMode.EXPANDED) "$detail • $subNote" else detail,
        metricValue = "${ram.usagePct}%",
        progress = ram.progress,
        layoutMode = layoutMode,
        largeTileStyle = largeTileStyle,
        isExtraLarge = isExtraLarge,
        onRefresh = onRefresh,
        onClick = onClick,
        onLongClick = onLongClick,
        modifier = modifier
    )
}

@Composable
fun NetSpeedComplicationCard(
    net: com.example.system.NetworkSpeedState,
    layoutMode: ComplicationWidgetLayoutMode,
    cornerDp: Float,
    accentColor: Color,
    inactiveTrackColor: Color,
    isInteractive: Boolean,
    showInsideLabel: Boolean = true,
    largeTileStyle: LargeTileCustomStyle? = null,
    isExtraLarge: Boolean = false,
    onRefresh: () -> Unit = {},
    onResetPeak: () -> Unit = {},
    onClick: () -> Unit = {},
    onLongClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val isActive = net.totalBytesPerSec > 2048L
    val palette = rememberComplicationWidgetPalette(
        accentColor = accentColor,
        inactiveTrackColor = inactiveTrackColor,
        largeTileStyle = largeTileStyle,
        isDark = isDark,
        isActive = isActive
    )
    val compElements = remember(largeTileStyle) { resolveComplicationElementsConfig(largeTileStyle, null) }
    val s = compElements.innerScale
    val barThickness = compElements.indicatorThickness.barHeightDp
    val rxText = formatSpeedShort(net.rxBytesPerSec)
    val txText = formatSpeedShort(net.txBytesPerSec)
    val totalSafe = net.totalBytesPerSec.coerceAtLeast(1L).toFloat()
    val rxRatio = (net.rxBytesPerSec / totalSafe).coerceIn(0f, 1f) * net.progress
    val txRatio = (net.txBytesPerSec / totalSafe).coerceIn(0f, 1f) * net.progress

    ComplicationWidgetCardSurface(
        palette = palette,
        cornerDp = cornerDp,
        isInteractive = isInteractive,
        semanticDescription = "Network speed down $rxText, up $txText",
        tag = "net_speed_complication_widget",
        onClick = onClick,
        onLongClick = onLongClick,
        modifier = modifier
    ) {
        val compact = maxHeight < 70.dp
        val spacious = isExtraLarge || (maxWidth >= 230.dp && maxHeight >= 150.dp) || maxHeight >= 230.dp
        when (layoutMode) {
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
                    val iconBlock: @Composable () -> Unit = {
                        if (compElements.showIcon) {
                            SystemIconBadge(
                                icon = Icons.Default.Speed,
                                palette = palette,
                                showChip = compElements.showSecondaryMeta,
                                boxSize = ((if (compactVert) 26f else 30f) * s).coerceIn(22f, 40f).dp,
                                iconSize = ((if (compactVert) 14f else 16f) * s).coerceIn(12f, 22f).dp
                            )
                        }
                    }
                    val metricBlock: @Composable () -> Unit = {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(if (tall) 10.dp else if (compactVert) 3.dp else 4.dp, Alignment.CenterVertically)
                        ) {
                            if (compElements.showValue) {
                                Text(
                                    text = net.compactSubline,
                                    style = tabularTextStyle(((if (tall) 14f else 13f) * s).coerceIn(10f, 20f), FontWeight.ExtraBold),
                                    color = palette.titleColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (compElements.showSecondaryMeta) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(if (compactVert) 1.dp else 2.dp)
                                ) {
                                    Text(
                                        text = "↓ $rxText",
                                        style = tabularTextStyle((9.5f * s).coerceIn(8f, 13f), FontWeight.SemiBold),
                                        color = palette.primaryFill,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "↑ $txText",
                                        style = tabularTextStyle((9.5f * s).coerceIn(8f, 13f), FontWeight.Medium),
                                        color = palette.subtitleColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                    if (compElements.flipArrangement) {
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) { metricBlock() }
                        iconBlock()
                    } else {
                        iconBlock()
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) { metricBlock() }
                    }
                    if (compElements.showIndicator) {
                        LinearMetricBar(
                            progress = net.progress,
                            fillColor = palette.primaryFill,
                            trackColor = palette.trackFill,
                            isVertical = false,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(barThickness.coerceAtLeast(if (tall) 6.dp else 4.5.dp))
                        )
                    }
                    if (spacious) {
                        SystemQuickActionPill(
                            icon = Icons.Default.Refresh,
                            label = "Refresh",
                            bgColor = palette.iconContainerBg,
                            contentColor = palette.primaryFill,
                            isInteractive = isInteractive,
                            tag = "net_speed_refresh",
                            onClick = onRefresh,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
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
                            SystemIconBadge(
                                icon = Icons.Default.Speed,
                                palette = palette,
                                showChip = compElements.showSecondaryMeta,
                                boxSize = ((if (compact) 28f else 32f) * s).coerceIn(24f, 42f).dp,
                                iconSize = (16f * s).coerceIn(13f, 22f).dp
                            )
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
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (compElements.showTitle) {
                                        Text(
                                            text = if (showInsideLabel) "Net" else "↓ $rxText",
                                            fontSize = (11.5f * s).coerceIn(9.5f, 16f).sp,
                                            fontWeight = FontWeight.Bold,
                                            color = palette.titleColor,
                                            maxLines = 1,
                                            style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                                        )
                                    }
                                    if (compElements.showValue) {
                                        Text(
                                            text = if (showInsideLabel) "↓$rxText ↑$txText" else "↑ $txText",
                                            style = tabularTextStyle((11f * s).coerceIn(9f, 15f), FontWeight.SemiBold),
                                            color = palette.primaryFill,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            textAlign = if (compElements.showTitle) TextAlign.End else TextAlign.Start,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                            if (compElements.showIndicator) {
                                LinearMetricBar(
                                    progress = net.progress,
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
                        SystemIconActionCircle(
                            icon = Icons.Default.Refresh,
                            contentDescription = "Refresh network speed",
                            bgColor = palette.iconContainerBg,
                            tint = palette.primaryFill,
                            isInteractive = isInteractive,
                            tag = "net_speed_refresh",
                            onClick = onRefresh
                        )
                        SystemIconActionCircle(
                            icon = Icons.Default.RestartAlt,
                            contentDescription = "Reset peak speed",
                            bgColor = palette.trackFill,
                            tint = palette.titleColor,
                            isInteractive = isInteractive,
                            tag = "net_speed_reset_peak",
                            onClick = onResetPeak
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
                        val headerLeft: @Composable () -> Unit = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (compElements.showIcon) {
                                    SystemIconBadge(
                                        icon = Icons.Default.Speed,
                                        palette = palette,
                                        showChip = compElements.showSecondaryMeta,
                                        boxSize = ((if (spacious) 34f else 28f) * s).coerceIn(24f, 44f).dp,
                                        iconSize = ((if (spacious) 18f else 15f) * s).coerceIn(13f, 24f).dp
                                    )
                                }
                                if (showInsideLabel && compElements.showTitle) {
                                    Text(
                                        text = "Net Speed",
                                        fontSize = ((if (spacious) 14f else 12f) * s).coerceIn(10f, 18f).sp,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.titleColor,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                        val headerRight: @Composable () -> Unit = {
                            if (compElements.showValue) {
                                Text(
                                    text = net.compactSubline,
                                    style = tabularTextStyle(((if (spacious) 20f else 15f) * s).coerceIn(12f, 26f), FontWeight.ExtraBold),
                                    color = palette.primaryFill,
                                    maxLines = 1
                                )
                            }
                        }
                        if (compElements.flipArrangement) {
                            headerRight()
                            headerLeft()
                        } else {
                            headerLeft()
                            headerRight()
                        }
                    }

                    if (compElements.showSecondaryMeta) {
                        if (spacious) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(Icons.Default.ArrowDownward, null, tint = palette.primaryFill, modifier = Modifier.size(14.dp))
                                        Text("Down $rxText", style = tabularTextStyle((12.5f * s).coerceIn(10f, 16f), FontWeight.SemiBold), color = palette.titleColor)
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(Icons.Default.ArrowUpward, null, tint = palette.subtitleColor, modifier = Modifier.size(14.dp))
                                        Text("Up $txText", style = tabularTextStyle((12.5f * s).coerceIn(10f, 16f), FontWeight.SemiBold), color = palette.subtitleColor)
                                    }
                                }
                                if (compElements.showIndicator) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        LinearMetricBar(
                                            progress = rxRatio,
                                            fillColor = palette.primaryFill,
                                            trackColor = palette.trackFill,
                                            modifier = Modifier.weight(1f).height(barThickness.coerceAtLeast(6.dp))
                                        )
                                        LinearMetricBar(
                                            progress = txRatio,
                                            fillColor = palette.subtitleColor,
                                            trackColor = palette.trackFill,
                                            modifier = Modifier.weight(1f).height(barThickness.coerceAtLeast(6.dp))
                                        )
                                    }
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(Icons.Default.ArrowDownward, null, tint = palette.primaryFill, modifier = Modifier.size(13.dp))
                                    Text(rxText, style = tabularTextStyle((11.5f * s).coerceIn(9.5f, 15f), FontWeight.SemiBold), color = palette.titleColor)
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(Icons.Default.ArrowUpward, null, tint = palette.subtitleColor, modifier = Modifier.size(13.dp))
                                    Text(txText, style = tabularTextStyle((11.5f * s).coerceIn(9.5f, 15f), FontWeight.SemiBold), color = palette.subtitleColor)
                                }
                            }
                        }
                    }

                    if (compElements.showIndicator && !spacious) {
                        LinearMetricBar(
                            progress = net.progress,
                            fillColor = palette.primaryFill,
                            trackColor = palette.trackFill,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(barThickness.coerceAtLeast(6.dp))
                        )
                    }

                    if (spacious) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            SystemQuickActionPill(
                                icon = Icons.Default.Refresh,
                                label = "Refresh",
                                bgColor = palette.primaryFill,
                                contentColor = palette.onFillColor,
                                isInteractive = isInteractive,
                                tag = "net_speed_refresh",
                                onClick = onRefresh,
                                modifier = Modifier.weight(1f)
                            )
                            SystemQuickActionPill(
                                icon = Icons.Default.RestartAlt,
                                label = "Peak",
                                bgColor = palette.iconContainerBg,
                                contentColor = palette.primaryFill,
                                isInteractive = isInteractive,
                                tag = "net_speed_reset_peak",
                                onClick = onResetPeak,
                                modifier = Modifier.weight(1f)
                            )
                            SystemQuickActionPill(
                                icon = Icons.Default.OpenInNew,
                                label = "Details",
                                bgColor = palette.trackFill,
                                contentColor = palette.titleColor,
                                isInteractive = isInteractive,
                                tag = "net_speed_details",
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
fun DownloadComplicationCard(
    downloads: com.example.system.DownloadProgressState,
    layoutMode: ComplicationWidgetLayoutMode,
    cornerDp: Float,
    accentColor: Color,
    inactiveTrackColor: Color,
    isInteractive: Boolean,
    showInsideLabel: Boolean = true,
    largeTileStyle: LargeTileCustomStyle? = null,
    isExtraLarge: Boolean = false,
    onRefresh: () -> Unit = {},
    onClick: () -> Unit = {},
    onLongClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val primaryEntry = downloads.entries.firstOrNull()
    val palette = rememberComplicationWidgetPalette(
        accentColor = accentColor,
        inactiveTrackColor = inactiveTrackColor,
        largeTileStyle = largeTileStyle,
        isDark = isDark,
        isActive = downloads.isDownloading
    )
    val title = primaryEntry?.title?.takeIf { it.isNotBlank() }
        ?: if (downloads.isDownloading) "Downloading" else "Downloads"
    val metric = when {
        downloads.isDownloading && downloads.overallProgress > 0f -> "${(downloads.overallProgress * 100f).roundToInt().coerceIn(0, 100)}%"
        downloads.isDownloading -> "Active"
        else -> "Idle"
    }
    val sub = when {
        downloads.isDownloading && downloads.totalSpeedBytesPerSec > 0L -> formatSpeedShort(downloads.totalSpeedBytesPerSec)
        primaryEntry != null -> primaryEntry.subtitle
        else -> "No active downloads"
    }

    MetricWidgetCard(
        palette = palette,
        cornerDp = cornerDp,
        isInteractive = isInteractive,
        semanticDescription = "$title $metric $sub",
        tag = "download_complication_widget",
        icon = Icons.Default.Download,
        title = if (showInsideLabel) title else "DL",
        subtitle = sub,
        metricValue = metric,
        progress = if (downloads.isDownloading) downloads.overallProgress.coerceIn(0.08f, 1f) else 0f,
        layoutMode = layoutMode,
        largeTileStyle = largeTileStyle,
        isExtraLarge = isExtraLarge,
        onRefresh = onRefresh,
        onClick = onClick,
        onLongClick = onLongClick,
        modifier = modifier
    )
}

@Composable
private fun MetricWidgetCard(
    palette: ComplicationWidgetPalette,
    cornerDp: Float,
    isInteractive: Boolean,
    semanticDescription: String,
    tag: String,
    icon: ImageVector,
    title: String,
    subtitle: String,
    metricValue: String,
    progress: Float,
    layoutMode: ComplicationWidgetLayoutMode,
    largeTileStyle: LargeTileCustomStyle? = null,
    isExtraLarge: Boolean = false,
    onRefresh: () -> Unit = {},
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val compElements = remember(largeTileStyle) { resolveComplicationElementsConfig(largeTileStyle, null) }
    val s = compElements.innerScale
    val barThickness = compElements.indicatorThickness.barHeightDp

    ComplicationWidgetCardSurface(
        palette = palette,
        cornerDp = cornerDp,
        isInteractive = isInteractive,
        semanticDescription = semanticDescription,
        tag = tag,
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
                            SystemIconBadge(
                                icon = icon,
                                palette = palette,
                                showChip = compElements.showSecondaryMeta,
                                boxSize = ((if (compact) 28f else 32f) * s).coerceIn(22f, 42f).dp,
                                iconSize = (16f * s).coerceIn(13f, 22f).dp
                            )
                        }
                    }
                    val metricColumn: @Composable (Modifier) -> Unit = { mod ->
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
                                            text = title,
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
                                            text = metricValue,
                                            style = tabularTextStyle((12.5f * s).coerceIn(10f, 18f), FontWeight.ExtraBold),
                                            color = palette.primaryFill,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                            if (compElements.showIndicator) {
                                LinearMetricBar(
                                    progress = progress,
                                    fillColor = palette.primaryFill,
                                    trackColor = palette.trackFill,
                                    isVertical = false,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(barThickness)
                                )
                            }
                        }
                    }
                    if (compElements.flipArrangement) {
                        metricColumn(Modifier.weight(1f))
                        iconBlock()
                    } else {
                        iconBlock()
                        metricColumn(Modifier.weight(1f))
                    }
                    if (wideExtra) {
                        SystemIconActionCircle(
                            icon = Icons.Default.Refresh,
                            contentDescription = "Refresh $title",
                            bgColor = palette.iconContainerBg,
                            tint = palette.primaryFill,
                            isInteractive = isInteractive,
                            tag = "system_refresh_$tag",
                            onClick = onRefresh
                        )
                    }
                }
            }
            ComplicationWidgetLayoutMode.VERTICAL -> {
                val compactVert = maxHeight < 145.dp
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 6.dp, vertical = if (compactVert) 7.dp else 9.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    val iconBlock: @Composable () -> Unit = {
                        if (compElements.showIcon) {
                            SystemIconBadge(
                                icon = icon,
                                palette = palette,
                                showChip = compElements.showSecondaryMeta,
                                boxSize = ((if (compactVert) 26f else 30f) * s).coerceIn(22f, 40f).dp,
                                iconSize = ((if (compactVert) 14f else 16f) * s).coerceIn(12f, 22f).dp
                            )
                        }
                    }
                    val barBlock: @Composable (Modifier) -> Unit = { mod ->
                        if (compElements.showIndicator) {
                            Box(
                                modifier = mod.padding(vertical = if (compactVert) 3.dp else 5.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                LinearMetricBar(
                                    progress = progress,
                                    fillColor = palette.primaryFill,
                                    trackColor = palette.trackFill,
                                    isVertical = true,
                                    modifier = Modifier
                                        .width((barThickness * 1.75f).coerceIn(7.dp, 14.dp))
                                        .fillMaxHeight()
                                )
                            }
                        } else {
                            Box(modifier = mod)
                        }
                    }
                    val textBlock: @Composable () -> Unit = {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            if (compElements.showValue) {
                                Text(
                                    text = metricValue,
                                    style = tabularTextStyle((13f * s).coerceIn(10f, 18f), FontWeight.ExtraBold),
                                    color = palette.primaryFill,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (compElements.showTitle) {
                                Text(
                                    text = title,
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
                    }
                    if (compElements.flipArrangement) {
                        textBlock()
                        barBlock(Modifier.weight(1f))
                        iconBlock()
                    } else {
                        iconBlock()
                        barBlock(Modifier.weight(1f))
                        textBlock()
                    }
                    if (spacious) {
                        SystemQuickActionPill(
                            icon = Icons.Default.Refresh,
                            label = "Refresh",
                            bgColor = palette.iconContainerBg,
                            contentColor = palette.primaryFill,
                            isInteractive = isInteractive,
                            tag = "system_refresh_$tag",
                            onClick = onRefresh,
                            modifier = Modifier.fillMaxWidth()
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
                                SystemIconBadge(
                                    icon = icon,
                                    palette = palette,
                                    showChip = compElements.showSecondaryMeta,
                                    boxSize = ((if (spacious) 36f else 30f) * s).coerceIn(24f, 46f).dp,
                                    iconSize = ((if (spacious) 19f else 16f) * s).coerceIn(13f, 25f).dp
                                )
                            }
                        }
                        val badgePart: @Composable () -> Unit = {
                            if (compElements.showValue) {
                                Box(
                                    modifier = Modifier
                                        .let { m ->
                                            if (compElements.showSecondaryMeta) {
                                                m.clip(RoundedCornerShape(percent = 50))
                                                    .background(palette.trackFill)
                                                    .padding(horizontal = if (spacious) 10.dp else 8.dp, vertical = if (spacious) 4.dp else 3.dp)
                                            } else m
                                        }
                                ) {
                                    Text(
                                        text = metricValue,
                                        style = tabularTextStyle(((if (spacious) 18f else 12f) * s).coerceIn(10f, 24f), FontWeight.ExtraBold),
                                        color = palette.primaryFill,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                        if (compElements.flipArrangement) {
                            badgePart()
                            iconPart()
                        } else {
                            iconPart()
                            badgePart()
                        }
                    }

                    if (compElements.showTitle || compElements.showSecondaryMeta) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            if (compElements.showTitle) {
                                Text(
                                    text = title,
                                    fontSize = ((if (spacious) 16f else 13f) * s).coerceIn(10f, 22f).sp,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.titleColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                                )
                            }
                            if (compElements.showSecondaryMeta) {
                                Text(
                                    text = subtitle,
                                    fontSize = ((if (spacious) 12.5f else 10.5f) * s).coerceIn(9f, 16f).sp,
                                    lineHeight = ((if (spacious) 15f else 12.5f) * s).coerceIn(11f, 19f).sp,
                                    color = palette.subtitleColor,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                                )
                            }
                        }
                    }

                    if (compElements.showIndicator) {
                        LinearMetricBar(
                            progress = progress,
                            fillColor = palette.primaryFill,
                            trackColor = palette.trackFill,
                            isVertical = false,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(barThickness.coerceAtLeast(if (spacious) 8.dp else 6.dp))
                        )
                    }

                    if (spacious) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SystemQuickActionPill(
                                icon = Icons.Default.Refresh,
                                label = "Refresh",
                                bgColor = palette.primaryFill,
                                contentColor = palette.onFillColor,
                                isInteractive = isInteractive,
                                tag = "system_refresh_$tag",
                                onClick = onRefresh,
                                modifier = Modifier.weight(1f)
                            )
                            SystemQuickActionPill(
                                icon = Icons.Default.OpenInNew,
                                label = "Details",
                                bgColor = palette.iconContainerBg,
                                contentColor = palette.primaryFill,
                                isInteractive = isInteractive,
                                tag = "system_details_$tag",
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
private fun SystemIconBadge(
    icon: ImageVector,
    palette: ComplicationWidgetPalette,
    showChip: Boolean,
    boxSize: Dp,
    iconSize: Dp
) {
    Box(
        modifier = Modifier
            .size(boxSize)
            .let { m ->
                if (showChip) m.clip(CircleShape).background(palette.iconContainerBg) else m
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = palette.primaryFill,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
private fun SystemIconActionCircle(
    icon: ImageVector,
    contentDescription: String,
    bgColor: Color,
    tint: Color,
    isInteractive: Boolean,
    tag: String,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .size(32.dp)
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
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
    }
}

@Composable
private fun SystemQuickActionPill(
    icon: ImageVector,
    label: String,
    bgColor: Color,
    contentColor: Color,
    isInteractive: Boolean,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .height(34.dp)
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
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)
    ) {
        Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(15.dp))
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

private fun formatSpeedShort(bps: Long): String {
    val v = bps.coerceAtLeast(0L)
    return when {
        v < 1024L -> "$v B/s"
        v < 1024L * 1024L -> "${v / 1024L} K/s"
        else -> String.format(Locale.US, "%.1f M/s", v / (1024f * 1024f))
    }
}
