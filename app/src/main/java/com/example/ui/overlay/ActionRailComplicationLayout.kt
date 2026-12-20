package com.example.ui.overlay

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AvTimer
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.FormatListBulleted
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SignalCellularAlt
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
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
import com.example.model.NotificationRadarMode
import com.example.model.QsTileModel
import com.example.model.RandomizerMode
import com.example.model.ResolvedComplicationElementsConfig
import com.example.model.complicationBaseId
import com.example.service.QuickPanelNotificationListenerService
import com.example.system.ComplicationDataHub
import com.example.system.ComplicationMicroWindowType
import com.example.system.ComplicationSnapshot
import com.example.system.NativeTileManager
import kotlinx.coroutines.flow.MutableStateFlow
import java.util.Locale
import kotlin.math.roundToInt

data class ActionRailControl(
    val key: String,
    val label: String,
    val contentDescription: String,
    val icon: ImageVector? = null,
    val isPrimary: Boolean = false,
    val onClick: () -> Unit
)

data class ActionRailComplicationModel(
    val icon: ImageVector,
    val primaryTitle: String,
    val secondaryText: String,
    val progress: Float?,
    val actions: List<ActionRailControl>,
    val onOverflowSettingsClick: (() -> Unit)? = null
)

@Composable
fun ActionRailComplicationContent(
    tile: QsTileModel,
    fallbackIcon: ImageVector,
    fallbackTitle: String,
    fallbackValue: String,
    fallbackProgress: Float,
    palette: ComplicationWidgetPalette,
    cfg: ResolvedComplicationElementsConfig,
    isInteractive: Boolean,
    onCardClick: () -> Unit = {},
    onAdjustBrightness: ((deltaFraction: Float) -> Unit)? = null,
    onAdjustVolume: ((deltaFraction: Float) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val snapshot by ComplicationDataHub.snapshot.collectAsState()
    val liveNotifications by QuickPanelNotificationListenerService.notifications.collectAsState()
    val liveDailyNotifCount by ComplicationDataHub.dailyNotificationCount.collectAsState()
    val mgr = NativeTileManager.instance
    val btOn by remember(mgr) { mgr?.isBluetoothEnabled ?: MutableStateFlow(false) }.collectAsState()
    val btName by remember(mgr) { mgr?.bluetoothDeviceName ?: MutableStateFlow<String?>(null) }.collectAsState()
    val btLevel by remember(mgr) { mgr?.bluetoothBatteryLevel ?: MutableStateFlow<Int?>(null) }.collectAsState()
    val (batteryPct, batteryCharging, batterySaver) = rememberBatteryComplicationSnapshot(tile)

    val model = remember(
        tile,
        snapshot,
        fallbackIcon,
        fallbackTitle,
        fallbackValue,
        fallbackProgress,
        btOn,
        btName,
        btLevel,
        batteryPct,
        batteryCharging,
        batterySaver,
        liveNotifications.size,
        liveDailyNotifCount
    ) {
        buildActionRailComplicationModel(
            context = context,
            tile = tile,
            snapshot = snapshot,
            fallbackIcon = fallbackIcon,
            fallbackTitle = fallbackTitle,
            fallbackValue = fallbackValue,
            fallbackProgress = fallbackProgress,
            btOn = btOn,
            btName = btName,
            btLevel = btLevel,
            batteryPct = batteryPct,
            batteryCharging = batteryCharging,
            batterySaver = batterySaver,
            notificationsCount = liveNotifications.size,
            dailyNotifCount = liveDailyNotifCount,
            onCardClick = onCardClick,
            onAdjustBrightness = onAdjustBrightness,
            onAdjustVolume = onAdjustVolume
        )
    }

    ActionRailComplicationView(
        tileId = tile.id,
        model = model,
        palette = palette,
        cfg = cfg,
        isInteractive = isInteractive,
        modifier = modifier
    )
}

@Composable
internal fun ActionRailComplicationView(
    tileId: String,
    model: ActionRailComplicationModel,
    palette: ComplicationWidgetPalette,
    cfg: ResolvedComplicationElementsConfig,
    isInteractive: Boolean,
    modifier: Modifier = Modifier
) {
    val scale = cfg.innerScale
    val barH = (5.5.dp * cfg.indicatorThickness.strokeMultiplier).coerceIn(3.dp, 9.dp)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .testTag("action_rail_card_$tileId")
    ) {
        val boxMaxWidth = maxWidth
        val boxMaxHeight = maxHeight
        val compactH = boxMaxHeight < 92.dp
        val ultraNarrow = boxMaxWidth < 110.dp
        val padH = if (ultraNarrow) 8.dp else if (compactH) 10.dp else 12.dp
        val padV = if (compactH) 6.dp else 10.dp
        val innerW = (boxMaxWidth - padH * 2).coerceAtLeast(24.dp)
        val innerH = (boxMaxHeight - padV * 2).coerceAtLeast(24.dp)
        val hasActions = model.actions.isNotEmpty()
        val gap = if (ultraNarrow) 6.dp else 10.dp

        val useHorizontalCompactRail = hasActions && ((compactH && boxMaxWidth >= 140.dp) || ultraNarrow)
        val chipSize = ((if (compactH) 24f else 28f) * scale).coerceIn(20f, 34f).dp
        val titleSp = ((if (compactH) 12f else 13.5f) * scale).coerceIn(10f, 17f)
        val secondarySp = ((if (compactH) 11f else 12f) * scale).coerceIn(9.5f, 15.5f)

        val contentColumn: @Composable (Modifier) -> Unit = { colModifier ->
            Column(
                modifier = colModifier.testTag("action_rail_content_$tileId"),
                verticalArrangement = if (compactH) {
                    Arrangement.spacedBy(4.dp, Alignment.CenterVertically)
                } else {
                    Arrangement.SpaceBetween
                }
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(if (compactH) 3.dp else 5.dp)) {
                    if (cfg.showIcon || cfg.showTitle) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(if (ultraNarrow) 4.dp else 7.dp)
                        ) {
                            if (cfg.showIcon) {
                                Box(
                                    modifier = Modifier
                                        .size(chipSize)
                                        .clip(CircleShape)
                                        .then(
                                            if (cfg.showSecondaryMeta) {
                                                Modifier.background(palette.iconContainerBg)
                                            } else Modifier
                                        )
                                        .testTag("sized_comp_icon_$tileId"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = model.icon,
                                        contentDescription = null,
                                        tint = palette.primaryFill,
                                        modifier = Modifier.size((chipSize * 0.56f).coerceIn(12.dp, 20.dp))
                                    )
                                }
                            }
                            if (cfg.showTitle) {
                                Text(
                                    text = model.primaryTitle,
                                    color = palette.titleColor,
                                    maxLines = if (boxMaxHeight >= 150.dp && !ultraNarrow) 2 else 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = TextStyle(
                                        fontSize = titleSp.sp,
                                        fontWeight = FontWeight.Bold,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("sized_comp_title_$tileId")
                                )
                            }
                        }
                    }

                    if (cfg.showValue && model.secondaryText.isNotBlank()) {
                        val maxStatusLines = when {
                            boxMaxHeight >= 165.dp && !ultraNarrow -> 3
                            boxMaxHeight >= 104.dp -> 2
                            else -> 1
                        }
                        Text(
                            text = model.secondaryText,
                            color = palette.subtitleColor,
                            maxLines = maxStatusLines,
                            overflow = TextOverflow.Ellipsis,
                            style = TextStyle(
                                fontSize = secondarySp.sp,
                                fontWeight = FontWeight.Medium,
                                lineHeight = (secondarySp + 3f).sp,
                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sized_comp_value_$tileId")
                        )
                    }
                }

                if (model.progress != null && cfg.showIndicator) {
                    LinearMetricBar(
                        progress = model.progress,
                        fillColor = palette.primaryFill,
                        trackColor = palette.trackFill,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(barH)
                            .testTag("action_rail_progress_$tileId")
                    )
                }
            }
        }

        val actionRailNode: @Composable () -> Unit = {
            if (hasActions) {
                if (useHorizontalCompactRail) {
                    val maxRailW = when {
                        ultraNarrow -> innerW
                        maxWidth >= 230.dp -> (innerW * 0.56f).coerceIn(48.dp, 212.dp)
                        else -> (innerW * 0.46f).coerceIn(48.dp, 196.dp)
                    }
                    CompactHorizontalActionRail(
                        tileId = tileId,
                        actions = model.actions,
                        maxRailWidth = maxRailW,
                        palette = palette,
                        isInteractive = isInteractive,
                        onOverflowSettingsClick = model.onOverflowSettingsClick
                    )
                } else {
                    val railW = if (maxWidth >= 220.dp) 64.dp else 56.dp
                    VerticalActionRail(
                        tileId = tileId,
                        actions = model.actions,
                        railWidth = railW,
                        availableHeight = innerH,
                        iconOnly = false,
                        palette = palette,
                        isInteractive = isInteractive,
                        onOverflowSettingsClick = model.onOverflowSettingsClick
                    )
                }
            }
        }

        if (ultraNarrow) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = padH, vertical = padV),
                verticalArrangement = Arrangement.spacedBy(if (hasActions) gap else 0.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (cfg.flipArrangement && hasActions) {
                    actionRailNode()
                    contentColumn(Modifier.weight(1f).fillMaxWidth())
                } else {
                    contentColumn(Modifier.weight(1f).fillMaxWidth())
                    if (hasActions) {
                        actionRailNode()
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = padH, vertical = padV),
                horizontalArrangement = Arrangement.spacedBy(if (hasActions) gap else 0.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (cfg.flipArrangement && hasActions) {
                    actionRailNode()
                    contentColumn(Modifier.weight(1f).fillMaxHeight())
                } else {
                    contentColumn(Modifier.weight(1f).fillMaxHeight())
                    if (hasActions) {
                        actionRailNode()
                    }
                }
            }
        }
    }
}

@Composable
private fun VerticalActionRail(
    tileId: String,
    actions: List<ActionRailControl>,
    railWidth: Dp,
    availableHeight: Dp,
    iconOnly: Boolean,
    palette: ComplicationWidgetPalette,
    isInteractive: Boolean,
    onOverflowSettingsClick: (() -> Unit)?
) {
    val actionGap = 4.dp
    val slotHeight = 48.dp
    val maxSlots = (((availableHeight + actionGap) / (slotHeight + actionGap)).toInt()).coerceAtLeast(1)

    val hasOverflow = actions.size > maxSlots
    val visibleActions = if (hasOverflow) {
        if (maxSlots >= 2) actions.take(maxSlots - 1) else emptyList()
    } else {
        actions
    }
    val overflowActions = if (hasOverflow) {
        actions.drop(visibleActions.size)
    } else {
        emptyList()
    }
    val totalSlots = visibleActions.size + if (hasOverflow) 1 else 0
    var overflowMenuExpanded by remember(tileId) { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .width(railWidth)
            .fillMaxHeight()
            .testTag("action_rail_rail_$tileId"),
        verticalArrangement = Arrangement.spacedBy(actionGap, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        visibleActions.forEachIndexed { idx, action ->
            val shape = groupedVerticalActionShape(idx, totalSlots)
            ActionRailButtonSlot(
                action = action,
                shape = shape,
                slotWidth = railWidth,
                slotHeight = slotHeight,
                visualHeight = 42.dp,
                iconOnly = iconOnly,
                palette = palette,
                isInteractive = isInteractive,
                testTag = "action_rail_action_${tileId}_${action.key}"
            )
        }

        if (hasOverflow) {
            val overflowIdx = totalSlots - 1
            val overflowShape = groupedVerticalActionShape(overflowIdx, totalSlots)
            Box {
                ActionRailButtonSlot(
                    action = ActionRailControl(
                        key = "overflow",
                        label = "+${overflowActions.size}",
                        contentDescription = "More actions (${overflowActions.size})",
                        icon = Icons.Default.MoreHoriz,
                        isPrimary = false,
                        onClick = { overflowMenuExpanded = true }
                    ),
                    shape = overflowShape,
                    slotWidth = railWidth,
                    slotHeight = slotHeight,
                    visualHeight = 42.dp,
                    iconOnly = true,
                    palette = palette,
                    isInteractive = isInteractive,
                    testTag = "action_rail_overflow_$tileId"
                )
                ActionRailOverflowMenu(
                    expanded = overflowMenuExpanded,
                    actions = overflowActions,
                    onOverflowSettingsClick = onOverflowSettingsClick,
                    onDismiss = { overflowMenuExpanded = false }
                )
            }
        }
    }
}

@Composable
private fun CompactHorizontalActionRail(
    tileId: String,
    actions: List<ActionRailControl>,
    maxRailWidth: Dp,
    palette: ComplicationWidgetPalette,
    isInteractive: Boolean,
    onOverflowSettingsClick: (() -> Unit)?
) {
    val actionGap = 4.dp
    val slotWidth = 48.dp
    val slotHeight = 48.dp
    val maxSlots = (((maxRailWidth + actionGap) / (slotWidth + actionGap)).toInt()).coerceAtLeast(1)

    val hasOverflow = actions.size > maxSlots
    val visibleActions = if (hasOverflow) {
        if (maxSlots >= 2) actions.take(maxSlots - 1) else emptyList()
    } else {
        actions
    }
    val overflowActions = if (hasOverflow) {
        actions.drop(visibleActions.size)
    } else {
        emptyList()
    }
    val totalSlots = visibleActions.size + if (hasOverflow) 1 else 0
    var overflowMenuExpanded by remember(tileId) { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .widthIn(max = maxRailWidth)
            .testTag("action_rail_rail_$tileId"),
        horizontalArrangement = Arrangement.spacedBy(actionGap, Alignment.End),
        verticalAlignment = Alignment.CenterVertically
    ) {
        visibleActions.forEachIndexed { idx, action ->
            val shape = groupedHorizontalActionShape(idx, totalSlots)
            ActionRailButtonSlot(
                action = action,
                shape = shape,
                slotWidth = slotWidth,
                slotHeight = slotHeight,
                visualHeight = 38.dp,
                iconOnly = false,
                palette = palette,
                isInteractive = isInteractive,
                testTag = "action_rail_action_${tileId}_${action.key}"
            )
        }

        if (hasOverflow) {
            val overflowIdx = totalSlots - 1
            val overflowShape = groupedHorizontalActionShape(overflowIdx, totalSlots)
            Box {
                ActionRailButtonSlot(
                    action = ActionRailControl(
                        key = "overflow",
                        label = "+${overflowActions.size}",
                        contentDescription = "More actions (${overflowActions.size})",
                        icon = Icons.Default.MoreHoriz,
                        isPrimary = false,
                        onClick = { overflowMenuExpanded = true }
                    ),
                    shape = overflowShape,
                    slotWidth = slotWidth,
                    slotHeight = slotHeight,
                    visualHeight = 38.dp,
                    iconOnly = true,
                    palette = palette,
                    isInteractive = isInteractive,
                    testTag = "action_rail_overflow_$tileId"
                )
                ActionRailOverflowMenu(
                    expanded = overflowMenuExpanded,
                    actions = overflowActions,
                    onOverflowSettingsClick = onOverflowSettingsClick,
                    onDismiss = { overflowMenuExpanded = false }
                )
            }
        }
    }
}

@Composable
private fun ActionRailButtonSlot(
    action: ActionRailControl,
    shape: Shape,
    slotWidth: Dp,
    slotHeight: Dp,
    visualHeight: Dp,
    iconOnly: Boolean,
    palette: ComplicationWidgetPalette,
    isInteractive: Boolean,
    testTag: String
) {
    val bgColor = if (action.isPrimary) palette.primaryFill else palette.trackFill
    val contentColor = if (action.isPrimary) palette.onFillColor else palette.titleColor
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(width = slotWidth, height = slotHeight)
            .clip(shape)
            .semantics { contentDescription = action.contentDescription }
            .then(
                if (isInteractive) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = ripple(bounded = true),
                        onClick = action.onClick
                    )
                } else Modifier
            )
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(visualHeight)
                .clip(shape)
                .background(bgColor)
                .padding(horizontal = 4.dp, vertical = 2.dp),
            contentAlignment = Alignment.Center
        ) {
            val showShortLabel = !iconOnly && action.label.isNotBlank()
            if (showShortLabel) {
                Text(
                    text = action.label,
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    style = TextStyle(
                        fontSize = if (action.label.length <= 3) 11.5.sp else 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    )
                )
            } else {
                Icon(
                    imageVector = action.icon ?: Icons.Default.MoreHoriz,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun ActionRailOverflowMenu(
    expanded: Boolean,
    actions: List<ActionRailControl>,
    onOverflowSettingsClick: (() -> Unit)?,
    onDismiss: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss
    ) {
        actions.forEach { extra ->
            DropdownMenuItem(
                text = {
                    Text(
                        text = extra.contentDescription,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = scheme.onSurface
                    )
                },
                leadingIcon = extra.icon?.let { iconVec ->
                    {
                        Icon(
                            imageVector = iconVec,
                            contentDescription = null,
                            tint = if (extra.isPrimary) scheme.primary else scheme.onSurfaceVariant
                        )
                    }
                },
                onClick = {
                    onDismiss()
                    extra.onClick()
                }
            )
        }
        if (onOverflowSettingsClick != null && actions.none { it.key == "edit" || it.key == "open" }) {
            DropdownMenuItem(
                text = { Text("Configure", color = scheme.onSurface) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = null,
                        tint = scheme.onSurfaceVariant
                    )
                },
                onClick = {
                    onDismiss()
                    onOverflowSettingsClick()
                }
            )
        }
    }
}

private fun groupedVerticalActionShape(index: Int, count: Int): RoundedCornerShape {
    if (count <= 1) return RoundedCornerShape(percent = 50)
    val outer = 16.dp
    val inner = 4.dp
    return when (index) {
        0 -> RoundedCornerShape(topStart = outer, topEnd = outer, bottomStart = inner, bottomEnd = inner)
        count - 1 -> RoundedCornerShape(topStart = inner, topEnd = inner, bottomStart = outer, bottomEnd = outer)
        else -> RoundedCornerShape(inner)
    }
}

private fun groupedHorizontalActionShape(index: Int, count: Int): RoundedCornerShape {
    if (count <= 1) return RoundedCornerShape(percent = 50)
    val outer = 16.dp
    val inner = 4.dp
    return when (index) {
        0 -> RoundedCornerShape(topStart = outer, bottomStart = outer, topEnd = inner, bottomEnd = inner)
        count - 1 -> RoundedCornerShape(topStart = inner, bottomStart = inner, topEnd = outer, bottomEnd = outer)
        else -> RoundedCornerShape(inner)
    }
}

internal fun buildActionRailComplicationModel(
    context: Context,
    tile: QsTileModel,
    snapshot: ComplicationSnapshot,
    fallbackIcon: ImageVector,
    fallbackTitle: String,
    fallbackValue: String,
    fallbackProgress: Float,
    btOn: Boolean,
    btName: String?,
    btLevel: Int?,
    batteryPct: Int,
    batteryCharging: Boolean,
    batterySaver: Boolean,
    notificationsCount: Int,
    dailyNotifCount: Int,
    onCardClick: () -> Unit,
    onAdjustBrightness: ((Float) -> Unit)?,
    onAdjustVolume: ((Float) -> Unit)?
): ActionRailComplicationModel {
    val baseId = complicationBaseId(tile.id)
    return when (baseId) {
        "comp_countdown" -> {
            val cd = snapshot.countdownFor(tile.id)
            val status = if (cd.isPast) {
                "Passed • ${cd.compactSubline}"
            } else {
                "${cd.compactSubline} left • ${cd.detailedSubtitle}"
            }
            ActionRailComplicationModel(
                icon = Icons.Default.Event,
                primaryTitle = cd.eventName,
                secondaryText = status,
                progress = cd.progress,
                actions = listOf(
                    ActionRailControl(
                        key = "sub_day",
                        label = "-1d",
                        contentDescription = "Subtract 1 day",
                        icon = Icons.Default.Remove,
                        onClick = { ComplicationDataHub.adjustEventCountdownDays(tile.id, -1) }
                    ),
                    ActionRailControl(
                        key = "add_day",
                        label = "+1d",
                        contentDescription = "Add 1 day",
                        icon = Icons.Default.Add,
                        isPrimary = true,
                        onClick = { ComplicationDataHub.adjustEventCountdownDays(tile.id, 1) }
                    ),
                    ActionRailControl(
                        key = "edit",
                        label = "Edit",
                        contentDescription = "Edit countdown",
                        icon = Icons.Default.Edit,
                        onClick = {
                            ComplicationDataHub.openMicroWindow(
                                ComplicationMicroWindowType.EVENT_COUNTDOWN,
                                tile.id
                            )
                        }
                    )
                ),
                onOverflowSettingsClick = {
                    ComplicationDataHub.openMicroWindow(
                        ComplicationMicroWindowType.EVENT_COUNTDOWN,
                        tile.id
                    )
                }
            )
        }

        "comp_timer" -> {
            val timer = snapshot.timerFor(tile.id)
            ActionRailComplicationModel(
                icon = Icons.Default.Timer,
                primaryTitle = timer.externalTitle?.takeIf { it.isNotBlank() } ?: fallbackTitle,
                secondaryText = "${timer.compactSubline} • ${timer.detailedSubtitle}",
                progress = timer.progress,
                actions = listOf(
                    ActionRailControl(
                        key = "toggle",
                        label = if (timer.isRunning) "Pause" else "Start",
                        contentDescription = if (timer.isRunning) "Pause timer" else "Start timer",
                        icon = if (timer.isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                        isPrimary = true,
                        onClick = { ComplicationDataHub.toggleTimer(context, tile.id) }
                    ),
                    ActionRailControl(
                        key = "add_1m",
                        label = "+1m",
                        contentDescription = "Add 1 minute",
                        icon = Icons.Default.Add,
                        onClick = { ComplicationDataHub.addOneMinuteToTimer(context, tile.id) }
                    ),
                    ActionRailControl(
                        key = "reset",
                        label = "Reset",
                        contentDescription = "Reset timer",
                        icon = Icons.Default.Refresh,
                        onClick = { ComplicationDataHub.resetTimer(tile.id) }
                    ),
                    ActionRailControl(
                        key = "edit",
                        label = "Edit",
                        contentDescription = "Edit timer",
                        icon = Icons.Default.Edit,
                        onClick = {
                            ComplicationDataHub.openMicroWindow(
                                ComplicationMicroWindowType.TIMER,
                                tile.id
                            )
                        }
                    )
                ),
                onOverflowSettingsClick = {
                    ComplicationDataHub.openMicroWindow(ComplicationMicroWindowType.TIMER, tile.id)
                }
            )
        }

        "comp_stopwatch" -> {
            val sw = snapshot.stopwatchFor(tile.id)
            val status = if (sw.laps.isNotEmpty()) {
                "${sw.compactSubline} • ${sw.laps.size} laps"
            } else {
                "${sw.compactSubline} • ${sw.detailedSubtitle}"
            }
            ActionRailComplicationModel(
                icon = Icons.Default.AvTimer,
                primaryTitle = fallbackTitle,
                secondaryText = status,
                progress = if (sw.isRunning || sw.elapsedMs > 0L) sw.progress else null,
                actions = listOf(
                    ActionRailControl(
                        key = "toggle",
                        label = if (sw.isRunning) "Pause" else "Start",
                        contentDescription = if (sw.isRunning) "Pause stopwatch" else "Start stopwatch",
                        icon = if (sw.isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                        isPrimary = true,
                        onClick = { ComplicationDataHub.toggleStopwatch(tile.id) }
                    ),
                    ActionRailControl(
                        key = "lap",
                        label = "Lap",
                        contentDescription = "Record lap",
                        icon = Icons.Default.Flag,
                        onClick = { ComplicationDataHub.lapStopwatch(tile.id) }
                    ),
                    ActionRailControl(
                        key = "reset",
                        label = "Reset",
                        contentDescription = "Reset stopwatch",
                        icon = Icons.Default.Refresh,
                        onClick = { ComplicationDataHub.resetStopwatch(tile.id) }
                    ),
                    ActionRailControl(
                        key = "edit",
                        label = "Edit",
                        contentDescription = "Open stopwatch",
                        icon = Icons.Default.Edit,
                        onClick = {
                            ComplicationDataHub.openMicroWindow(
                                ComplicationMicroWindowType.STOPWATCH,
                                tile.id
                            )
                        }
                    )
                ),
                onOverflowSettingsClick = {
                    ComplicationDataHub.openMicroWindow(ComplicationMicroWindowType.STOPWATCH, tile.id)
                }
            )
        }

        "comp_habit_counter" -> {
            val habit = snapshot.habitCounterFor(tile.id)
            val targetStatus = "${habit.formattedValue} • Step ${habit.safeStep}"
            ActionRailComplicationModel(
                icon = Icons.Default.Repeat,
                primaryTitle = habit.resolvedTitle,
                secondaryText = targetStatus,
                progress = null,
                actions = listOf(
                    ActionRailControl(
                        key = "inc",
                        label = "+${habit.safeStep}",
                        contentDescription = "Increment ${habit.resolvedTitle}",
                        icon = Icons.Default.Add,
                        isPrimary = true,
                        onClick = { ComplicationDataHub.incrementHabitCounter(tile.id) }
                    ),
                    ActionRailControl(
                        key = "dec",
                        label = "-${habit.safeStep}",
                        contentDescription = "Decrement ${habit.resolvedTitle}",
                        icon = Icons.Default.Remove,
                        onClick = { ComplicationDataHub.decrementHabitCounter(tile.id) }
                    ),
                    ActionRailControl(
                        key = "reset",
                        label = "Reset",
                        contentDescription = "Reset ${habit.resolvedTitle}",
                        icon = Icons.Default.Refresh,
                        onClick = { ComplicationDataHub.resetHabitCounter(tile.id) }
                    ),
                    ActionRailControl(
                        key = "edit",
                        label = "Edit",
                        contentDescription = "Edit ${habit.resolvedTitle}",
                        icon = Icons.Default.Edit,
                        onClick = {
                            ComplicationDataHub.openMicroWindow(
                                ComplicationMicroWindowType.HABIT_COUNTER,
                                tile.id
                            )
                        }
                    )
                ),
                onOverflowSettingsClick = {
                    ComplicationDataHub.openMicroWindow(
                        ComplicationMicroWindowType.HABIT_COUNTER,
                        tile.id
                    )
                }
            )
        }

        "comp_goal_progress" -> {
            val goal = snapshot.goalProgressFor(tile.id)
            ActionRailComplicationModel(
                icon = Icons.Default.Flag,
                primaryTitle = goal.resolvedTitle,
                secondaryText = "${goal.formattedRatio} • ${goal.percent}%",
                progress = goal.progress,
                actions = listOf(
                    ActionRailControl(
                        key = "inc",
                        label = "+${goal.safeStep}",
                        contentDescription = "Increase ${goal.resolvedTitle}",
                        icon = Icons.Default.Add,
                        isPrimary = true,
                        onClick = { ComplicationDataHub.incrementGoalProgress(tile.id) }
                    ),
                    ActionRailControl(
                        key = "dec",
                        label = "-${goal.safeStep}",
                        contentDescription = "Decrease ${goal.resolvedTitle}",
                        icon = Icons.Default.Remove,
                        onClick = { ComplicationDataHub.decrementGoalProgress(tile.id) }
                    ),
                    ActionRailControl(
                        key = "reset",
                        label = "Reset",
                        contentDescription = "Reset ${goal.resolvedTitle}",
                        icon = Icons.Default.Refresh,
                        onClick = { ComplicationDataHub.resetGoalProgress(tile.id) }
                    ),
                    ActionRailControl(
                        key = "edit",
                        label = "Edit",
                        contentDescription = "Edit ${goal.resolvedTitle}",
                        icon = Icons.Default.Edit,
                        onClick = {
                            ComplicationDataHub.openMicroWindow(
                                ComplicationMicroWindowType.GOAL_PROGRESS,
                                tile.id
                            )
                        }
                    )
                ),
                onOverflowSettingsClick = {
                    ComplicationDataHub.openMicroWindow(
                        ComplicationMicroWindowType.GOAL_PROGRESS,
                        tile.id
                    )
                }
            )
        }

        "comp_notes" -> {
            val notes = snapshot.notesFor(tile.id)
            val body = notes.body.trim().ifBlank { "Tap Edit to jot a quick note or reminder" }
            val noteActions = buildList {
                add(
                    ActionRailControl(
                        key = "edit",
                        label = "Edit",
                        contentDescription = "Edit note",
                        icon = Icons.Default.Edit,
                        isPrimary = true,
                        onClick = {
                            ComplicationDataHub.openMicroWindow(
                                ComplicationMicroWindowType.NOTES,
                                tile.id
                            )
                        }
                    )
                )
                if (notes.hasContent) {
                    add(
                        ActionRailControl(
                            key = "clear",
                            label = "Clear",
                            contentDescription = "Clear note",
                            icon = Icons.Default.DeleteOutline,
                            onClick = { ComplicationDataHub.clearNoteBody(tile.id) }
                        )
                    )
                }
            }
            ActionRailComplicationModel(
                icon = Icons.Default.Description,
                primaryTitle = notes.resolvedTitle,
                secondaryText = body,
                progress = null,
                actions = noteActions,
                onOverflowSettingsClick = {
                    ComplicationDataHub.openMicroWindow(ComplicationMicroWindowType.NOTES, tile.id)
                }
            )
        }

        "comp_checklist" -> {
            val checklist = snapshot.checklistFor(tile.id)
            val nextUnchecked = checklist.items.firstOrNull { !it.isChecked }
            val statusText = when {
                checklist.items.isEmpty() -> "No tasks yet • Tap Edit to add"
                nextUnchecked != null -> "Next: ${nextUnchecked.text} (${checklist.compactSubline})"
                else -> "All done (${checklist.compactSubline})"
            }
            val listActions = buildList {
                if (nextUnchecked != null) {
                    add(
                        ActionRailControl(
                            key = "check_next",
                            label = "Done",
                            contentDescription = "Complete ${nextUnchecked.text}",
                            icon = Icons.Default.Check,
                            isPrimary = true,
                            onClick = {
                                ComplicationDataHub.toggleChecklistItem(tile.id, nextUnchecked.id)
                            }
                        )
                    )
                }
                add(
                    ActionRailControl(
                        key = "edit",
                        label = "Edit",
                        contentDescription = "Edit checklist",
                        icon = Icons.Default.Edit,
                        isPrimary = nextUnchecked == null,
                        onClick = {
                            ComplicationDataHub.openMicroWindow(
                                ComplicationMicroWindowType.CHECKLIST,
                                tile.id
                            )
                        }
                    )
                )
                if (checklist.completedCount > 0) {
                    add(
                        ActionRailControl(
                            key = "clear_done",
                            label = "Clear",
                            contentDescription = "Clear completed tasks",
                            icon = Icons.Default.DeleteOutline,
                            onClick = { ComplicationDataHub.clearCompletedChecklistItems(tile.id) }
                        )
                    )
                }
            }
            ActionRailComplicationModel(
                icon = Icons.Default.Checklist,
                primaryTitle = checklist.resolvedTitle,
                secondaryText = statusText,
                progress = if (checklist.totalCount > 0) checklist.progress else null,
                actions = listActions,
                onOverflowSettingsClick = {
                    ComplicationDataHub.openMicroWindow(ComplicationMicroWindowType.CHECKLIST, tile.id)
                }
            )
        }

        "comp_randomizer" -> {
            val rng = snapshot.randomizerFor(tile.id)
            val icon = when (rng.mode) {
                RandomizerMode.COIN_FLIP -> Icons.Default.MonetizationOn
                RandomizerMode.RANDOM_NUMBER -> Icons.Default.Casino
                RandomizerMode.CUSTOM_LIST -> Icons.Default.FormatListBulleted
            }
            ActionRailComplicationModel(
                icon = icon,
                primaryTitle = rng.resolvedTitle,
                secondaryText = rng.displayResult,
                progress = null,
                actions = listOf(
                    ActionRailControl(
                        key = "roll",
                        label = "Roll",
                        contentDescription = "Roll ${rng.resolvedTitle}",
                        icon = Icons.Default.Casino,
                        isPrimary = true,
                        onClick = { ComplicationDataHub.rollRandomizer(context, tile.id) }
                    ),
                    ActionRailControl(
                        key = "edit",
                        label = "Mode",
                        contentDescription = "Configure ${rng.resolvedTitle}",
                        icon = Icons.Default.Tune,
                        onClick = {
                            ComplicationDataHub.openMicroWindow(
                                ComplicationMicroWindowType.RANDOMIZER,
                                tile.id
                            )
                        }
                    )
                ),
                onOverflowSettingsClick = {
                    ComplicationDataHub.openMicroWindow(ComplicationMicroWindowType.RANDOMIZER, tile.id)
                }
            )
        }

        "comp_notification_radar" -> {
            val radar = snapshot.notificationRadarFor(tile.id)
            val actions = buildList {
                add(
                    ActionRailControl(
                        key = "open",
                        label = "Open",
                        contentDescription = "Open ${radar.resolvedTitle}",
                        icon = Icons.Default.OpenInNew,
                        isPrimary = true,
                        onClick = {
                            ComplicationDataHub.openMicroWindow(
                                ComplicationMicroWindowType.NOTIFICATION_RADAR,
                                tile.id
                            )
                        }
                    )
                )
                if (radar.mode == NotificationRadarMode.DAILY_COUNTER ||
                    radar.mode == NotificationRadarMode.COMBINED
                ) {
                    add(
                        ActionRailControl(
                            key = "reset",
                            label = "Reset",
                            contentDescription = "Reset daily count",
                            icon = Icons.Default.Refresh,
                            onClick = { ComplicationDataHub.resetDailyNotificationCount(context) }
                        )
                    )
                }
            }
            ActionRailComplicationModel(
                icon = Icons.Default.NotificationsActive,
                primaryTitle = radar.resolvedTitle,
                secondaryText = "$notificationsCount active • $dailyNotifCount today",
                progress = null,
                actions = actions,
                onOverflowSettingsClick = {
                    ComplicationDataHub.openMicroWindow(
                        ComplicationMicroWindowType.NOTIFICATION_RADAR,
                        tile.id
                    )
                }
            )
        }

        "comp_signal" -> {
            val sig = snapshot.signal
            ActionRailComplicationModel(
                icon = if (sig.transportLabel.contains("Wi-Fi", ignoreCase = true)) {
                    Icons.Default.Wifi
                } else {
                    Icons.Default.SignalCellularAlt
                },
                primaryTitle = sig.networkTypeShort,
                secondaryText = sig.detailedSubtitle,
                progress = sig.progress,
                actions = listOf(
                    ActionRailControl(
                        key = "refresh",
                        label = "Scan",
                        contentDescription = "Refresh signal telemetry",
                        icon = Icons.Default.Refresh,
                        isPrimary = true,
                        onClick = { ComplicationDataHub.refreshTelemetryNow() }
                    ),
                    ActionRailControl(
                        key = "open",
                        label = "Setup",
                        contentDescription = "Open signal details",
                        icon = Icons.Default.Settings,
                        onClick = onCardClick
                    )
                ),
                onOverflowSettingsClick = onCardClick
            )
        }

        "comp_brightness", "complication_brightness" -> ActionRailComplicationModel(
            icon = Icons.Default.Brightness6,
            primaryTitle = fallbackTitle,
            secondaryText = fallbackValue,
            progress = fallbackProgress,
            actions = listOf(
                ActionRailControl(
                    key = "dec",
                    label = "-",
                    contentDescription = "Decrease brightness",
                    icon = Icons.Default.Remove,
                    onClick = {
                        onAdjustBrightness?.invoke(-0.10f) ?: ComplicationDataHub.openMicroWindow(
                            ComplicationMicroWindowType.BRIGHTNESS_SLIDER,
                            tile.id
                        )
                    }
                ),
                ActionRailControl(
                    key = "inc",
                    label = "+",
                    contentDescription = "Increase brightness",
                    icon = Icons.Default.Add,
                    isPrimary = true,
                    onClick = {
                        onAdjustBrightness?.invoke(0.10f) ?: ComplicationDataHub.openMicroWindow(
                            ComplicationMicroWindowType.BRIGHTNESS_SLIDER,
                            tile.id
                        )
                    }
                ),
                ActionRailControl(
                    key = "tune",
                    label = "Tune",
                    contentDescription = "Tune brightness",
                    icon = Icons.Default.Tune,
                    onClick = {
                        ComplicationDataHub.openMicroWindow(
                            ComplicationMicroWindowType.BRIGHTNESS_SLIDER,
                            tile.id
                        )
                    }
                )
            ),
            onOverflowSettingsClick = {
                ComplicationDataHub.openMicroWindow(
                    ComplicationMicroWindowType.BRIGHTNESS_SLIDER,
                    tile.id
                )
            }
        )

        "comp_volume", "complication_volume" -> ActionRailComplicationModel(
            icon = Icons.Default.VolumeUp,
            primaryTitle = fallbackTitle,
            secondaryText = fallbackValue,
            progress = fallbackProgress,
            actions = listOf(
                ActionRailControl(
                    key = "dec",
                    label = "-",
                    contentDescription = "Decrease volume",
                    icon = Icons.Default.Remove,
                    onClick = {
                        onAdjustVolume?.invoke(-0.10f) ?: ComplicationDataHub.openMicroWindow(
                            ComplicationMicroWindowType.VOLUME_SLIDER,
                            tile.id
                        )
                    }
                ),
                ActionRailControl(
                    key = "inc",
                    label = "+",
                    contentDescription = "Increase volume",
                    icon = Icons.Default.Add,
                    isPrimary = true,
                    onClick = {
                        onAdjustVolume?.invoke(0.10f) ?: ComplicationDataHub.openMicroWindow(
                            ComplicationMicroWindowType.VOLUME_SLIDER,
                            tile.id
                        )
                    }
                ),
                ActionRailControl(
                    key = "tune",
                    label = "Tune",
                    contentDescription = "Tune volume",
                    icon = Icons.Default.Tune,
                    onClick = {
                        ComplicationDataHub.openMicroWindow(
                            ComplicationMicroWindowType.VOLUME_SLIDER,
                            tile.id
                        )
                    }
                )
            ),
            onOverflowSettingsClick = {
                ComplicationDataHub.openMicroWindow(
                    ComplicationMicroWindowType.VOLUME_SLIDER,
                    tile.id
                )
            }
        )

        // Read-only telemetry & sensor complications: no actions -> rail collapses cleanly
        "comp_cpu" -> {
            val cpu = snapshot.cpu
            ActionRailComplicationModel(
                icon = Icons.Default.Memory,
                primaryTitle = "CPU",
                secondaryText = "${cpu.loadPct}% • ${cpu.coreCount} cores",
                progress = cpu.progress,
                actions = emptyList()
            )
        }

        "comp_ram" -> {
            val ram = snapshot.ram
            val used = String.format(Locale.US, "%.1f", ram.usedGb)
            val total = String.format(Locale.US, "%.1f", ram.totalGb)
            ActionRailComplicationModel(
                icon = Icons.Default.Memory,
                primaryTitle = "RAM",
                secondaryText = "${ram.usagePct}% • $used/$total GB",
                progress = ram.progress,
                actions = emptyList()
            )
        }

        "comp_storage" -> ActionRailComplicationModel(
            icon = Icons.Default.Storage,
            primaryTitle = fallbackTitle,
            secondaryText = fallbackValue,
            progress = fallbackProgress,
            actions = emptyList()
        )

        "comp_battery", "complication_battery", "battery" -> {
            val stateLabel = when {
                batteryCharging -> "$batteryPct% • Charging"
                batterySaver -> "$batteryPct% • Saver On"
                else -> "$batteryPct%"
            }
            ActionRailComplicationModel(
                icon = if (batteryCharging) Icons.Default.BatteryChargingFull else Icons.Default.BatteryFull,
                primaryTitle = "Battery",
                secondaryText = stateLabel,
                progress = (batteryPct / 100f).coerceIn(0f, 1f),
                actions = emptyList()
            )
        }

        "comp_bt_battery" -> {
            val btStatus = when {
                !btName.isNullOrBlank() && btLevel != null -> "$btName • $btLevel%"
                !btName.isNullOrBlank() -> btName
                btOn -> "Bluetooth On"
                else -> "Disconnected"
            }
            ActionRailComplicationModel(
                icon = Icons.Default.Bluetooth,
                primaryTitle = "Bluetooth",
                secondaryText = btStatus,
                progress = btLevel?.let { (it / 100f).coerceIn(0f, 1f) },
                actions = emptyList()
            )
        }

        "comp_net_speed" -> ActionRailComplicationModel(
            icon = Icons.Default.Speed,
            primaryTitle = "Net Speed",
            secondaryText = snapshot.netSpeed.detailedSubtitle,
            progress = snapshot.netSpeed.progress,
            actions = emptyList()
        )

        "comp_download" -> ActionRailComplicationModel(
            icon = Icons.Default.Download,
            primaryTitle = "Downloads",
            secondaryText = snapshot.downloads.detailedSubtitle,
            progress = if (snapshot.downloads.isDownloading) snapshot.downloads.overallProgress else null,
            actions = emptyList()
        )

        "comp_lux" -> ActionRailComplicationModel(
            icon = Icons.Default.WbSunny,
            primaryTitle = "Ambient Light",
            secondaryText = snapshot.lux.detailedSubtitle,
            progress = snapshot.lux.progress,
            actions = emptyList()
        )

        else -> ActionRailComplicationModel(
            icon = fallbackIcon,
            primaryTitle = fallbackTitle,
            secondaryText = fallbackValue,
            progress = tile.complicationSpec?.progress,
            actions = emptyList()
        )
    }
}
