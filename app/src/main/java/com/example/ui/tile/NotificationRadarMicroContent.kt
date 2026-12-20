package com.example.ui.tile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.NotificationRadarFilterMode
import com.example.model.NotificationRadarMode
import com.example.model.NotificationRadarTapAction
import com.example.service.QuickPanelNotificationListenerService
import com.example.system.ComplicationDataHub
import com.example.system.ComplicationSnapshot
import com.example.ui.theme.ExpressiveTheme

private val RadarCardTopShape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 4.dp, bottomEnd = 4.dp)
private val RadarCardMidShape = RoundedCornerShape(4.dp)
private val RadarCardBottomShape = RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomStart = 16.dp, bottomEnd = 16.dp)
private val RadarPillShape = RoundedCornerShape(percent = 50)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NotificationRadarMicroContent(
    instanceId: String,
    snapshot: ComplicationSnapshot,
    onDismiss: () -> Unit,
    embeddedInCustomizer: Boolean = false
) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    val config = snapshot.notificationRadarFor(instanceId)
    val liveNotifications by QuickPanelNotificationListenerService.notifications.collectAsState()
    val dailyCount by ComplicationDataHub.dailyNotificationCount.collectAsState()
    val hasPermission = remember(liveNotifications.size) {
        QuickPanelNotificationListenerService.isPermissionGranted(context)
    }

    var titleText by remember(instanceId) { mutableStateOf(config.title) }
    var packageInput by remember(instanceId) { mutableStateOf("") }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = ExpressiveTheme.colors.nestedElementSurface,
        unfocusedContainerColor = ExpressiveTheme.colors.nestedElementSurface,
        focusedBorderColor = ExpressiveTheme.colors.buttonPrimary,
        unfocusedBorderColor = Color.Transparent
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("notification_radar_micro_content_$instanceId"),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // Permission banner if missing
        if (!hasPermission) {
            Surface(
                shape = RadarCardTopShape,
                color = scheme.errorContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.NotificationsOff,
                        contentDescription = null,
                        tint = scheme.onErrorContainer
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Notification Access Required",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = scheme.onErrorContainer
                        )
                        Text(
                            text = "Grant access so Notification Radar can count active and daily alerts.",
                            fontSize = 11.sp,
                            color = scheme.onErrorContainer.copy(alpha = 0.85f)
                        )
                    }
                    Button(
                        onClick = { QuickPanelNotificationListenerService.openPermissionSettings(context) },
                        shape = RadarPillShape,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("notification_radar_grant_access_btn")
                    ) {
                        Text("Enable", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // 1. Display Mode (2x2 Expressive grid)
        Surface(
            shape = if (hasPermission) RadarCardTopShape else RadarCardMidShape,
            color = ExpressiveTheme.colors.cardSurface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Display Mode",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = scheme.onSurface
                    )
                    Text(
                        text = "Today: $dailyCount",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = scheme.primary
                    )
                }

                NotificationRadarMode.entries.chunked(2).forEach { rowModes ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        rowModes.forEach { mode ->
                            val selected = config.mode == mode
                            Surface(
                                onClick = {
                                    ComplicationDataHub.setNotificationRadarMode(context, instanceId, mode)
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) scheme.primaryContainer.copy(alpha = 0.78f)
                                else ExpressiveTheme.colors.nestedElementSurface,
                                border = if (selected) BorderStroke(1.5.dp, scheme.primary) else null,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 56.dp)
                                    .testTag("notification_radar_mode_${mode.id}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = mode.label,
                                        fontSize = 12.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                        color = if (selected) scheme.onPrimaryContainer else scheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = mode.description,
                                        fontSize = 10.sp,
                                        color = if (selected) scheme.onPrimaryContainer.copy(alpha = 0.8f)
                                        else scheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. Tap Action & Ongoing Filter
        Surface(
            shape = RadarCardMidShape,
            color = ExpressiveTheme.colors.cardSurface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Tap Action",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = scheme.onSurface
                )
                val actions = NotificationRadarTapAction.entries
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    actions.forEachIndexed { idx, action ->
                        val selected = config.tapAction == action
                        val shape = when {
                            selected -> RadarPillShape
                            idx == 0 -> RoundedCornerShape(topStart = 24.dp, bottomStart = 24.dp, topEnd = 4.dp, bottomEnd = 4.dp)
                            idx == actions.lastIndex -> RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp, topEnd = 24.dp, bottomEnd = 24.dp)
                            else -> RoundedCornerShape(4.dp)
                        }
                        Surface(
                            onClick = {
                                ComplicationDataHub.setNotificationRadarTapAction(context, instanceId, action)
                            },
                            shape = shape,
                            color = if (selected) ExpressiveTheme.colors.selectorSelected
                            else ExpressiveTheme.colors.nestedElementSurface,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("notification_radar_tap_${action.id}")
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                                Text(
                                    text = action.label,
                                    fontSize = 11.5.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) scheme.onPrimary else scheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Ignore ongoing & persistent alerts",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = scheme.onSurface
                        )
                        Text(
                            text = "Excludes ongoing system notifications and group summaries",
                            fontSize = 10.5.sp,
                            color = scheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = config.ignoreOngoingAndSilent,
                        onCheckedChange = { enabled ->
                            ComplicationDataHub.setNotificationRadarIgnoreOngoing(context, instanceId, enabled)
                        },
                        modifier = Modifier.testTag("notification_radar_ignore_ongoing_toggle")
                    )
                }
            }
        }

        // 3. Per-Instance App Filter & Custom Title
        Surface(
            shape = RadarCardBottomShape,
            color = ExpressiveTheme.colors.cardSurface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = titleText,
                    onValueChange = { updated ->
                        titleText = updated
                        ComplicationDataHub.setNotificationRadarTitle(context, instanceId, updated)
                    },
                    label = { Text("Tile Label") },
                    singleLine = true,
                    colors = fieldColors,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("notification_radar_title_input")
                )

                Text(
                    text = "App Package Filter",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = scheme.onSurface
                )
                val filterModes = NotificationRadarFilterMode.entries
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    filterModes.forEachIndexed { idx, fMode ->
                        val selected = config.filterMode == fMode
                        val shape = when {
                            selected -> RadarPillShape
                            idx == 0 -> RoundedCornerShape(topStart = 24.dp, bottomStart = 24.dp, topEnd = 4.dp, bottomEnd = 4.dp)
                            idx == filterModes.lastIndex -> RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp, topEnd = 24.dp, bottomEnd = 24.dp)
                            else -> RoundedCornerShape(4.dp)
                        }
                        Surface(
                            onClick = {
                                ComplicationDataHub.setNotificationRadarFilterMode(context, instanceId, fMode)
                            },
                            shape = shape,
                            color = if (selected) ExpressiveTheme.colors.selectorSelected
                            else ExpressiveTheme.colors.nestedElementSurface,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("notification_radar_filter_${fMode.id}")
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                                Text(
                                    text = fMode.label,
                                    fontSize = 11.5.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) scheme.onPrimary else scheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                if (config.filterMode != NotificationRadarFilterMode.ALL) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = packageInput,
                            onValueChange = { packageInput = it },
                            label = { Text("Add package (e.g. com.whatsapp)") },
                            singleLine = true,
                            colors = fieldColors,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("notification_radar_pkg_input")
                        )
                        IconButton(
                            onClick = {
                                val trimmed = packageInput.trim()
                                if (trimmed.isNotEmpty()) {
                                    ComplicationDataHub.setNotificationRadarFilteredPackages(
                                        context,
                                        instanceId,
                                        config.normalizedFilterPackages + trimmed
                                    )
                                    packageInput = ""
                                }
                            },
                            modifier = Modifier.testTag("notification_radar_pkg_add_btn")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Add package")
                        }
                    }

                    // Active notification apps as quick-toggle chips
                    val suggestedApps = remember(liveNotifications) {
                        liveNotifications.distinctBy { it.packageName }.take(8)
                    }
                    if (suggestedApps.isNotEmpty() || config.normalizedFilterPackages.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            config.normalizedFilterPackages.forEach { pkg ->
                                Surface(
                                    onClick = {
                                        ComplicationDataHub.setNotificationRadarFilteredPackages(
                                            context,
                                            instanceId,
                                            config.normalizedFilterPackages - pkg
                                        )
                                    },
                                    shape = RadarPillShape,
                                    color = scheme.primaryContainer,
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = pkg.substringAfterLast('.'),
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = scheme.onPrimaryContainer
                                        )
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Remove $pkg",
                                            tint = scheme.onPrimaryContainer,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                            suggestedApps
                                .filterNot { it.packageName in config.normalizedFilterPackages }
                                .forEach { item ->
                                    Surface(
                                        onClick = {
                                            ComplicationDataHub.setNotificationRadarFilteredPackages(
                                                context,
                                                instanceId,
                                                config.normalizedFilterPackages + item.packageName
                                            )
                                        },
                                        shape = RadarPillShape,
                                        color = ExpressiveTheme.colors.nestedElementSurface,
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Add,
                                                contentDescription = "Add ${item.appName}",
                                                tint = scheme.onSurfaceVariant,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = item.appName,
                                                fontSize = 11.5.sp,
                                                color = scheme.onSurface
                                            )
                                        }
                                    }
                                }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // 4. Standalone Pill Actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = { ComplicationDataHub.resetDailyNotificationCount(context) },
                shape = RadarPillShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = ExpressiveTheme.colors.buttonTertiarySubtle,
                    contentColor = scheme.onTertiaryContainer
                ),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("notification_radar_reset_today_btn")
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Reset Today", fontWeight = FontWeight.SemiBold)
            }

            if (!embeddedInCustomizer) {
                Button(
                    onClick = onDismiss,
                    shape = RadarPillShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ExpressiveTheme.colors.buttonPrimary,
                        contentColor = scheme.onPrimary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("notification_radar_done_btn")
                ) {
                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Done", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
