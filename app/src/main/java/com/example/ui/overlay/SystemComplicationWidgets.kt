package com.example.ui.overlay

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Memory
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
    val rxText = formatSpeedShort(net.rxBytesPerSec)
    val txText = formatSpeedShort(net.txBytesPerSec)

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
                    Box(
                        modifier = Modifier
                            .size(if (compactVert) 26.dp else 30.dp)
                            .clip(CircleShape)
                            .background(palette.iconContainerBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Speed,
                            contentDescription = null,
                            tint = palette.primaryFill,
                            modifier = Modifier.size(if (compactVert) 14.dp else 16.dp)
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(if (tall) 10.dp else if (compactVert) 3.dp else 4.dp, Alignment.CenterVertically)
                    ) {
                        Text(
                            text = net.compactSubline,
                            style = tabularTextStyle(if (tall) 14f else 13f, FontWeight.ExtraBold),
                            color = palette.titleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(if (compactVert) 1.dp else 2.dp)
                        ) {
                            Text(
                                text = "↓ $rxText",
                                style = tabularTextStyle(9.5f, FontWeight.SemiBold),
                                color = palette.primaryFill,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "↑ $txText",
                                style = tabularTextStyle(9.5f, FontWeight.Medium),
                                color = palette.subtitleColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    LinearMetricBar(
                        progress = net.progress,
                        fillColor = palette.primaryFill,
                        trackColor = palette.trackFill,
                        isVertical = false,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (tall) 6.dp else 4.5.dp)
                    )
                }
            }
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
                        Icon(
                            imageVector = Icons.Default.Speed,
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
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (showInsideLabel) "Net" else "↓ $rxText",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.titleColor,
                                maxLines = 1,
                                style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                            )
                            Text(
                                text = if (showInsideLabel) "↓$rxText ↑$txText" else "↑ $txText",
                                style = tabularTextStyle(11f, FontWeight.SemiBold),
                                color = palette.primaryFill,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.End,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        LinearMetricBar(
                            progress = net.progress,
                            fillColor = palette.primaryFill,
                            trackColor = palette.trackFill,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(palette.iconContainerBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Speed,
                                    contentDescription = null,
                                    tint = palette.primaryFill,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                            if (showInsideLabel) {
                                Text(
                                    text = "Net Speed",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.titleColor,
                                    maxLines = 1
                                )
                            }
                        }
                        Text(
                            text = net.compactSubline,
                            style = tabularTextStyle(15f, FontWeight.ExtraBold),
                            color = palette.primaryFill,
                            maxLines = 1
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(Icons.Default.ArrowDownward, null, tint = palette.primaryFill, modifier = Modifier.size(13.dp))
                            Text(rxText, style = tabularTextStyle(11.5f, FontWeight.SemiBold), color = palette.titleColor)
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(Icons.Default.ArrowUpward, null, tint = palette.subtitleColor, modifier = Modifier.size(13.dp))
                            Text(txText, style = tabularTextStyle(11.5f, FontWeight.SemiBold), color = palette.subtitleColor)
                        }
                    }

                    LinearMetricBar(
                        progress = net.progress,
                        fillColor = palette.primaryFill,
                        trackColor = palette.trackFill,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                    )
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
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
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
                        Icon(
                            imageVector = icon,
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
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = title,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.titleColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f).padding(end = 6.dp)
                            )
                            Text(
                                text = metricValue,
                                style = tabularTextStyle(12.5f, FontWeight.ExtraBold),
                                color = palette.primaryFill,
                                maxLines = 1
                            )
                        }
                        LinearMetricBar(
                            progress = progress,
                            fillColor = palette.primaryFill,
                            trackColor = palette.trackFill,
                            isVertical = false,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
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
                    Box(
                        modifier = Modifier
                            .size(if (compactVert) 26.dp else 30.dp)
                            .clip(CircleShape)
                            .background(palette.iconContainerBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = palette.primaryFill,
                            modifier = Modifier.size(if (compactVert) 14.dp else 16.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .padding(vertical = if (compactVert) 3.dp else 5.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        LinearMetricBar(
                            progress = progress,
                            fillColor = palette.primaryFill,
                            trackColor = palette.trackFill,
                            isVertical = true,
                            modifier = Modifier
                                .width(10.dp)
                                .fillMaxHeight()
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = metricValue,
                            style = tabularTextStyle(13f, FontWeight.ExtraBold),
                            color = palette.primaryFill,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = title,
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
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = palette.primaryFill,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(percent = 50))
                                .background(palette.trackFill)
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = metricValue,
                                style = tabularTextStyle(12f, FontWeight.ExtraBold),
                                color = palette.primaryFill,
                                maxLines = 1
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = title,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.titleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                        )
                        Text(
                            text = subtitle,
                            fontSize = 10.5.sp,
                            lineHeight = 12.5.sp,
                            color = palette.subtitleColor,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                        )
                    }

                    LinearMetricBar(
                        progress = progress,
                        fillColor = palette.primaryFill,
                        trackColor = palette.trackFill,
                        isVertical = false,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                    )
                }
            }
        }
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
