package com.example.ui.overlay

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Radar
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.example.data.PanelPreferences
import com.example.model.LargeTileCustomStyle
import com.example.model.NotificationItem
import com.example.model.NotificationRadarAppCount
import com.example.model.NotificationRadarComplicationConfig
import com.example.model.NotificationRadarMode
import com.example.model.NotificationRadarTapAction
import com.example.model.QsTileModel
import com.example.service.QuickPanelNotificationListenerService
import com.example.system.ComplicationDataHub
import com.example.system.ComplicationMicroWindowType
import com.example.ui.shape.insideShapeBorder
import com.example.ui.shape.panelTopRim
import com.example.ui.shape.panelTopRimBackground
import com.example.ui.theme.LocalIsDarkTheme

/**
 * Pure helper to filter active notifications and compute top-app breakdowns
 * for a given [NotificationRadarComplicationConfig].
 */
fun computeNotificationRadarStats(
    notifications: List<NotificationItem>,
    config: NotificationRadarComplicationConfig,
    maxApps: Int = 4
): Pair<Int, List<NotificationRadarAppCount>> {
    val filtered = notifications.filter { item ->
        if (config.ignoreOngoingAndSilent && (item.isOngoing || !item.isClearable)) {
            return@filter false
        }
        config.matchesPackage(item.packageName)
    }
    val topApps = filtered
        .groupBy { it.packageName }
        .map { (pkg, items) ->
            NotificationRadarAppCount(
                packageName = pkg,
                appName = items.firstOrNull()?.appName?.ifBlank { pkg.substringAfterLast('.') } ?: pkg,
                count = items.size
            )
        }
        .sortedByDescending { it.count }
        .take(maxApps)
    return filtered.size to topApps
}

/**
 * Notification Radar / Counter multi-complication card supporting:
 * - Active Unread Count
 * - Top Apps Breakdown (top 2–4 apps with unread counts)
 * - Daily Notification Counter (auto-resets at 00:00 local time)
 * - Combined Mode (`"3 active • 42 today"`)
 *
 * When Notification Access is not granted, renders a clean compact fallback state that
 * opens Notification Access settings on tap.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NotificationRadarComplicationCard(
    tile: QsTileModel,
    configOverride: NotificationRadarComplicationConfig? = null,
    notificationsOverride: List<NotificationItem>? = null,
    dailyCountOverride: Int? = null,
    permissionGrantedOverride: Boolean? = null,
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
    onLongClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current
    val isDark = LocalIsDarkTheme.current
    val snapshot by ComplicationDataHub.snapshot.collectAsState()
    val config = configOverride ?: snapshot.notificationRadarFor(tile.id)
    val liveNotifications by QuickPanelNotificationListenerService.notifications.collectAsState()
    val liveDailyCount by ComplicationDataHub.dailyNotificationCount.collectAsState()

    val hasPermission = permissionGrantedOverride
        ?: remember(liveNotifications.size) { QuickPanelNotificationListenerService.isPermissionGranted(context) }

    val notifications = notificationsOverride ?: liveNotifications
    val todayTotal = dailyCountOverride ?: liveDailyCount
    val (activeCount, topApps) = remember(notifications, config) {
        computeNotificationRadarStats(notifications, config, maxApps = 4)
    }

    val palette = rememberComplicationWidgetPalette(
        accentColor = accentColor,
        inactiveTrackColor = inactiveTrackColor,
        largeTileStyle = largeTileStyle,
        isDark = isDark,
        isActive = hasPermission && (activeCount > 0 || (config.mode == NotificationRadarMode.DAILY_COUNTER && todayTotal > 0))
    )
    val compElements = remember(largeTileStyle) {
        resolveComplicationElementsConfig(largeTileStyle, null)
    }
    val s = compElements.innerScale
    val outerCornerDp = cornerDp.coerceIn(12f, PanelPreferences.MAX_TILE_CORNER_DP).dp
    val cardShape = RoundedCornerShape(outerCornerDp)

    val handleTap: () -> Unit = {
        runCatching { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
        if (!hasPermission) {
            runCatching { QuickPanelNotificationListenerService.openPermissionSettings(context) }
        } else {
            when (config.tapAction) {
                NotificationRadarTapAction.OPEN_TOP_APP -> {
                    val topPkg = topApps.firstOrNull()?.packageName
                    val matchingItem = notifications.firstOrNull { it.packageName == topPkg }
                    if (matchingItem != null) {
                        QuickPanelNotificationListenerService.launchNotification(matchingItem, context)
                    } else {
                        ComplicationDataHub.openMicroWindow(ComplicationMicroWindowType.NOTIFICATION_RADAR, tile.id)
                    }
                }
                NotificationRadarTapAction.CLEAR_NOTIFICATIONS -> {
                    if (config.filterMode == com.example.model.NotificationRadarFilterMode.ALL) {
                        QuickPanelNotificationListenerService.dismissAllNotifications()
                    } else {
                        notifications
                            .filter { it.isClearable && config.matchesPackage(it.packageName) }
                            .forEach { QuickPanelNotificationListenerService.dismissNotification(it.key) }
                    }
                }
                NotificationRadarTapAction.OPEN_SHADE -> {
                    ComplicationDataHub.openMicroWindow(ComplicationMicroWindowType.NOTIFICATION_RADAR, tile.id)
                }
            }
        }
    }

    val summarySubline = when {
        !hasPermission -> "Enable Access"
        config.mode == NotificationRadarMode.ACTIVE_UNREAD -> "$activeCount active"
        config.mode == NotificationRadarMode.DAILY_COUNTER -> "$todayTotal today"
        config.mode == NotificationRadarMode.COMBINED -> "$activeCount active • $todayTotal today"
        else -> topApps.firstOrNull()?.let { "${it.appName} (${it.count})" } ?: "All clear"
    }

    ComplicationWidgetGridCellWrapper(
        tile = tile,
        fallbackLabel = config.resolvedTitle,
        subtitleOverride = summarySubline,
        accentColor = accentColor,
        tileWidth = tileWidth,
        tileHeight = tileHeight,
        shapeWidth = shapeWidth,
        shapeHeight = shapeHeight,
        forceHideOutsideLabel = colSpan >= 2,
        modifier = modifier
    ) { cardW, cardH, _ ->
        val interactionSource = remember { MutableInteractionSource() }
        val clickMod = if (isInteractive) {
            Modifier.combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = handleTap,
                onLongClick = {
                    runCatching { view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS) }
                    onLongClick?.invoke()
                }
            )
        } else Modifier

        BoxWithConstraints(
            modifier = Modifier
                .size(width = cardW, height = cardH)
                .semantics { contentDescription = "${config.resolvedTitle}: $summarySubline" }
                .panelTopRim(enabled = palette.topRimEnabled, shape = cardShape, baseColor = palette.rimBaseColor)
                .let { m ->
                    when {
                        palette.containerOutlineBrush != null ->
                            m.insideShapeBorder(palette.containerOutlineWidth, palette.containerOutlineBrush, cardShape)
                        palette.containerOutlineColor != null ->
                            m.insideShapeBorder(palette.containerOutlineWidth, palette.containerOutlineColor, cardShape)
                        else -> m
                    }
                }
                .clip(cardShape)
                .let { m ->
                    if (palette.containerBrush != null) m.background(palette.containerBrush)
                    else m.background(palette.containerBg)
                }
                .panelTopRimBackground(enabled = palette.topRimEnabled, baseColor = palette.rimBaseColor)
                .then(clickMod)
                .testTag("notification_radar_card_${tile.id}"),
            contentAlignment = Alignment.Center
        ) {
            if (!hasPermission) {
                NotificationRadarPermissionPrompt(
                    isCompact = colSpan <= 1,
                    palette = palette,
                    tileId = tile.id
                )
            } else {
                val isCompact1x1 = colSpan <= 1 && rowSpan <= 1
                val isVertical = colSpan <= 1 && rowSpan >= 2
                val isLarge = colSpan >= 2 && rowSpan >= 2

                when (config.mode) {
                    NotificationRadarMode.TOP_APPS -> {
                        NotificationRadarTopAppsBody(
                            tileId = tile.id,
                            title = config.resolvedTitle,
                            activeCount = activeCount,
                            topApps = topApps,
                            notifications = notifications,
                            isCompact1x1 = isCompact1x1,
                            isVertical = isVertical,
                            isLarge = isLarge,
                            palette = palette
                        )
                    }
                    else -> {
                        val primaryNumber = when (config.mode) {
                            NotificationRadarMode.DAILY_COUNTER -> todayTotal
                            else -> activeCount
                        }
                        val secondaryText = when (config.mode) {
                            NotificationRadarMode.ACTIVE_UNREAD -> if (activeCount == 1) "unread" else "unread"
                            NotificationRadarMode.DAILY_COUNTER -> "today"
                            NotificationRadarMode.COMBINED -> "$activeCount active • $todayTotal today"
                            NotificationRadarMode.TOP_APPS -> ""
                        }
                        val leadIcon = when {
                            activeCount > 0 -> Icons.Default.NotificationsActive
                            config.mode == NotificationRadarMode.DAILY_COUNTER -> Icons.Default.Radar
                            else -> Icons.Default.Notifications
                        }
                        NotificationRadarCounterBody(
                            tileId = tile.id,
                            title = config.resolvedTitle,
                            primaryNumber = primaryNumber,
                            secondaryText = secondaryText,
                            leadIcon = leadIcon,
                            isCombined = config.mode == NotificationRadarMode.COMBINED,
                            isCompact1x1 = isCompact1x1,
                            isVertical = isVertical,
                            isLarge = isLarge,
                            showIcon = compElements.showIcon,
                            scale = s,
                            palette = palette
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationRadarPermissionPrompt(
    isCompact: Boolean,
    palette: ComplicationWidgetPalette,
    tileId: String
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(8.dp)
            .testTag("notification_radar_permission_prompt_$tileId"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.NotificationsOff,
            contentDescription = "Notification access required",
            tint = palette.primaryFill,
            modifier = Modifier.size(if (isCompact) 18.dp else 20.dp)
        )
        Text(
            text = if (isCompact) "Access" else "Enable Access",
            color = palette.titleColor,
            fontSize = if (isCompact) 10.sp else 12.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (!isCompact) {
            Text(
                text = "Tap for Notification Access",
                color = palette.subtitleColor,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun NotificationRadarCounterBody(
    tileId: String,
    title: String,
    primaryNumber: Int,
    secondaryText: String,
    leadIcon: androidx.compose.ui.graphics.vector.ImageVector,
    isCombined: Boolean,
    isCompact1x1: Boolean,
    isVertical: Boolean,
    isLarge: Boolean,
    showIcon: Boolean,
    scale: Float,
    palette: ComplicationWidgetPalette
) {
    when {
        isCompact1x1 -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                if (showIcon) {
                    Icon(
                        imageVector = leadIcon,
                        contentDescription = null,
                        tint = palette.primaryFill,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = primaryNumber.toString(),
                    color = palette.titleColor,
                    fontSize = (19f * scale).coerceIn(15f, 24f).sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    modifier = Modifier.testTag("notification_radar_count_$tileId")
                )
            }
        }

        isVertical -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                if (showIcon) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(palette.iconContainerBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = leadIcon,
                            contentDescription = null,
                            tint = palette.primaryFill,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Text(
                    text = primaryNumber.toString(),
                    color = palette.titleColor,
                    fontSize = (26f * scale).coerceIn(20f, 32f).sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    modifier = Modifier.testTag("notification_radar_count_$tileId")
                )
                Text(
                    text = secondaryText,
                    color = palette.subtitleColor,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    textAlign = TextAlign.Center,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        isLarge -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (showIcon) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(palette.iconContainerBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = leadIcon,
                                contentDescription = null,
                                tint = palette.primaryFill,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Text(
                        text = title,
                        color = palette.titleColor,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = primaryNumber.toString(),
                    color = palette.primaryFill,
                    fontSize = 38.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    modifier = Modifier.testTag("notification_radar_count_$tileId")
                )
                Text(
                    text = secondaryText,
                    color = palette.subtitleColor,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("notification_radar_subtitle_$tileId")
                )
            }
        }

        else -> {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (showIcon) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(palette.iconContainerBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = leadIcon,
                            contentDescription = null,
                            tint = palette.primaryFill,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                    Text(
                        text = if (isCombined) "$primaryNumber" else "$primaryNumber $secondaryText",
                        color = palette.titleColor,
                        fontSize = (16f * scale).coerceIn(13f, 20f).sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("notification_radar_count_$tileId")
                    )
                    Text(
                        text = if (isCombined) secondaryText else title,
                        color = palette.subtitleColor,
                        fontSize = (10.5f * scale).coerceIn(9.5f, 13f).sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("notification_radar_subtitle_$tileId")
                    )
                }
            }
        }
    }
}

@Composable
private fun NotificationRadarTopAppsBody(
    tileId: String,
    title: String,
    activeCount: Int,
    topApps: List<NotificationRadarAppCount>,
    notifications: List<NotificationItem>,
    isCompact1x1: Boolean,
    isVertical: Boolean,
    isLarge: Boolean,
    palette: ComplicationWidgetPalette
) {
    if (topApps.isEmpty()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp)
                .testTag("notification_radar_top_apps_$tileId"),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Default.Notifications,
                contentDescription = null,
                tint = palette.subtitleColor,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = "All clear",
                color = palette.subtitleColor,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
        return
    }

    val iconMap = remember(notifications) {
        notifications.associate { it.packageName to it.appIcon }
    }

    when {
        isCompact1x1 -> {
            val topTwo = topApps.take(2)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(6.dp)
                    .testTag("notification_radar_top_apps_$tileId"),
                verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                topTwo.forEach { app ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = app.appName.take(4),
                            color = palette.titleColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(percent = 50))
                                .background(palette.primaryFill)
                                .padding(horizontal = 5.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = "${app.count}",
                                color = palette.onFillColor,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        isVertical -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 6.dp, vertical = 8.dp)
                    .testTag("notification_radar_top_apps_$tileId"),
                verticalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                topApps.take(3).forEach { app ->
                    NotificationAppBadgeChip(
                        app = app,
                        drawable = iconMap[app.packageName],
                        compact = true,
                        palette = palette
                    )
                }
            }
        }

        isLarge -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp)
                    .testTag("notification_radar_top_apps_$tileId"),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        color = palette.titleColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "$activeCount",
                        color = palette.primaryFill,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                topApps.take(4).forEach { app ->
                    NotificationAppBadgeChip(
                        app = app,
                        drawable = iconMap[app.packageName],
                        compact = false,
                        palette = palette,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        else -> {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .testTag("notification_radar_top_apps_$tileId"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                topApps.take(3).forEach { app ->
                    NotificationAppBadgeChip(
                        app = app,
                        drawable = iconMap[app.packageName],
                        compact = true,
                        palette = palette,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun NotificationAppBadgeChip(
    app: NotificationRadarAppCount,
    drawable: android.graphics.drawable.Drawable?,
    compact: Boolean,
    palette: ComplicationWidgetPalette,
    modifier: Modifier = Modifier
) {
    val bitmap = remember(drawable) {
        drawable?.let { runCatching { it.toBitmap(40, 40).asImageBitmap() }.getOrNull() }
    }
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(percent = 50))
            .background(palette.iconContainerBg.copy(alpha = 0.72f))
            .padding(horizontal = 6.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = app.appName,
                modifier = Modifier
                    .size(16.dp)
                    .clip(CircleShape)
            )
        } else {
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(palette.primaryFill.copy(alpha = 0.25f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = app.appName.take(1).uppercase(),
                    color = palette.primaryFill,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        if (!compact) {
            Text(
                text = app.appName,
                color = palette.titleColor,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
        Text(
            text = "${app.count}",
            color = palette.primaryFill,
            fontSize = 11.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1
        )
    }
}
