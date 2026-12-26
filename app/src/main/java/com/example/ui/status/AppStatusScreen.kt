package com.example.ui.status

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.theme.ExpressiveFilledTonalButton
import com.example.data.PanelPreferences
import com.example.model.PrivilegeMode
import com.example.service.QuickPanelNotificationListenerService
import com.example.ui.customizer.SettingsTitleDescription
import com.example.ui.customizer.SettingsTypographyDefaults
import com.example.ui.theme.ExpressiveCardShapes

object AppStatusCardShapes {
    val OuterCorner = 16.dp
    val InsideCorner = 5.dp
    val CardSpacing = 4.dp

    val TopCard = RoundedCornerShape(
        topStart = OuterCorner,
        topEnd = OuterCorner,
        bottomStart = InsideCorner,
        bottomEnd = InsideCorner
    )
    val CenterCard = RoundedCornerShape(InsideCorner)
    val BottomCard = RoundedCornerShape(
        topStart = InsideCorner,
        topEnd = InsideCorner,
        bottomStart = OuterCorner,
        bottomEnd = OuterCorner
    )
    val SingleCard = RoundedCornerShape(OuterCorner)
}

/**
 * Radial Counter of Allowed Permissions
 * Material You Red when 0 allowed, Material You Green when all allowed, Amber when partial.
 */
@Composable
fun RadialPermissionCounter(
    allowedCount: Int,
    totalCount: Int,
    modifier: Modifier = Modifier,
    statusColor: Color? = null,
    textColor: Color? = null
) {
    val colorScheme = MaterialTheme.colorScheme
    val isDark = com.example.ui.theme.LocalIsDarkTheme.current
    val nonGrantedRed = com.example.ui.theme.getNonGrantedRedColor(isDark)
    val materialYouGreen = if (!isDark) Color(0xFF2E7D32) else Color(0xFF4CAF50)
    val materialYouAmber = if (!isDark) Color(0xFFE65100) else Color(0xFFFF9800)

    val progressColor = statusColor ?: when {
        allowedCount == 0 -> nonGrantedRed
        allowedCount >= totalCount -> materialYouGreen
        else -> materialYouAmber
    }

    val effectiveTextColor = textColor ?: if (isDark) Color.White else Color.Black

    val progress = if (totalCount > 0) (allowedCount.toFloat() / totalCount.toFloat()).coerceIn(0f, 1f) else 0f
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(durationMillis = 800, easing = FastOutSlowInEasing),
        label = "radial_permission_progress_anim"
    )

    Box(
        modifier = modifier.size(68.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(4.dp)
        ) {
            val strokeWidthPx = 6.dp.toPx()

            // Background Track Arc
            drawArc(
                color = progressColor.copy(alpha = 0.18f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = strokeWidthPx, cap = StrokeCap.Round)
            )

            // Active Progress Arc
            if (animatedProgress > 0f) {
                drawArc(
                    color = progressColor,
                    startAngle = -90f,
                    sweepAngle = animatedProgress * 360f,
                    useCenter = false,
                    style = Stroke(width = strokeWidthPx, cap = StrokeCap.Round)
                )
            }
        }

        Box(
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "$allowedCount/$totalCount",
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
                color = effectiveTextColor,
                lineHeight = 16.sp,
                style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
            )
        }
    }
}

/**
 * App Status screen displaying service health, overlay triggers, diagnostics,
 * and the top gesture trigger strip bar.
 */
@Composable
fun AppStatusScreen(
    isOverlayEnabled: Boolean,
    isOverlayRunning: Boolean,
    hasOverlayPermission: Boolean,
    hasWriteSettingsPermission: Boolean = false,
    hasNotificationPolicyPermission: Boolean = false,
    hasLocationPermission: Boolean = false,
    hasNearbyDevicesPermission: Boolean = false,
    isAccessibilityRunning: Boolean,
    currentMode: PrivilegeMode,
    isRootAvailable: Boolean,
    isShizukuAvailable: Boolean,
    tilesCount: Int,
    notificationsCount: Int,
    onToggleOverlay: (Boolean) -> Unit,
    onTestFloatingOverlay: () -> Unit,
    onRequestPermission: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onSimulateSwipeDown: () -> Unit,
    onLaunchInitialSetup: (() -> Unit)? = null,
    isInitialSetupDone: Boolean? = null,
    onNavigateToPrivileges: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme
    val isDark = com.example.ui.theme.LocalIsDarkTheme.current
    val isMaterial2 = com.example.ui.theme.LocalIsMaterial2Settings.current
    val screenBg = com.example.ui.theme.getSettingsScreenBackgroundColor(isDark)
    val cardBg = com.example.ui.theme.getSettingsCardBackgroundColor(isDark)
    val inputBg = com.example.ui.theme.getSettingsInputContainerColor(isDark)
    val nonGrantedRed = com.example.ui.theme.getNonGrantedRedColor(isDark)

    val storedInitialSetupDone by PanelPreferences.initialSetupCompleted.collectAsStateWithLifecycle(initialValue = PanelPreferences.initialSetupCompleted.value)
    val effectiveSetupDone = isInitialSetupDone ?: storedInitialSetupDone

    val allowedCount = (if (hasOverlayPermission) 1 else 0) +
            (if (hasWriteSettingsPermission) 1 else 0) +
            (if (hasNotificationPolicyPermission) 1 else 0) +
            (if (isAccessibilityRunning) 1 else 0) +
            (if (hasLocationPermission) 1 else 0) +
            (if (hasNearbyDevicesPermission) 1 else 0)
    val totalCount = 6

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(screenBg)
            .verticalScroll(rememberScrollState())
            .padding(
                horizontal = if (isMaterial2) 0.dp else 14.dp,
                vertical = if (isMaterial2) 6.dp else 10.dp
            )
            .testTag("app_status_screen"),
        verticalArrangement = Arrangement.spacedBy(if (isMaterial2) 0.dp else AppStatusCardShapes.CardSpacing)
    ) {
        // 1. Header Card
        Card(
            shape = if (isMaterial2) RectangleShape else AppStatusCardShapes.TopCard,
            colors = CardDefaults.cardColors(containerColor = cardBg),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("app_status_header_card")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(com.example.ui.theme.settingsOptionIconBackground(colorScheme.primary)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = com.example.ui.theme.settingsOptionIconTint(colorScheme.onPrimary),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    SettingsTitleDescription(
                        title = "App Status",
                        titleFontSize = 18.sp,
                        titleColor = colorScheme.onSurface,
                        description = "Overlay Service & System Health",
                        descriptionFontSize = 12.sp,
                        descriptionColor = colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        if (isMaterial2) {
            HorizontalDivider(thickness = 0.5.dp, color = colorScheme.outlineVariant.copy(alpha = 0.45f))
        }

        if (onLaunchInitialSetup != null && !effectiveSetupDone) {
            Card(
                shape = if (isMaterial2) RectangleShape else AppStatusCardShapes.CenterCard,
                colors = CardDefaults.cardColors(containerColor = cardBg),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("app_status_initial_setup_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(com.example.ui.theme.settingsOptionIconBackground(colorScheme.primaryContainer)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Build,
                                contentDescription = null,
                                tint = com.example.ui.theme.settingsOptionIconTint(colorScheme.onPrimaryContainer),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        SettingsTitleDescription(
                            title = "Initial Setup Wizard",
                            titleColor = colorScheme.onSurface,
                            description = "Setup privileges, configure tiles & triggers",
                            descriptionColor = colorScheme.onSurfaceVariant
                        )
                    }
                    ExpressiveFilledTonalButton(
                        onClick = onLaunchInitialSetup,
                        restingCorner = 12.dp,
                        pressedCorner = 6.dp,
                        colors = androidx.compose.material3.ButtonDefaults.filledTonalButtonColors(
                            containerColor = if (isMaterial2) inputBg else screenBg
                        ),
                        modifier = Modifier.testTag("btn_launch_initial_setup")
                    ) {
                        Text("Start", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
            if (isMaterial2) {
                HorizontalDivider(thickness = 0.5.dp, color = colorScheme.outlineVariant.copy(alpha = 0.45f))
            }
        }

        // 2. Top Trigger Strip Bar
        TopTriggerStripBar(
            isOverlayEnabled = isOverlayEnabled,
            isOverlayRunning = isOverlayRunning,
            hasOverlayPermission = hasOverlayPermission,
            isAccessibilityRunning = isAccessibilityRunning,
            onToggleOverlay = onToggleOverlay,
            onTestFloatingOverlay = onTestFloatingOverlay,
            onRequestPermission = onRequestPermission,
            onOpenAccessibilitySettings = onOpenAccessibilitySettings,
            onSimulateSwipeDown = onSimulateSwipeDown
        )

        // 3. Consolidated Single Tall Card with Radial Counter
        Text(
            text = "SERVICE HEALTH DIAGNOSTICS",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = colorScheme.primary,
            modifier = Modifier.padding(start = if (isMaterial2) 16.dp else 4.dp, top = 12.dp, bottom = 2.dp)
        )

        val serviceStatusColor = if (allowedCount >= totalCount) {
            if (!isDark) Color(0xFF2E7D32) else Color(0xFF4CAF50)
        } else {
            nonGrantedRed
        }
        val serviceCardBg = if (isMaterial2) {
            Color.Transparent
        } else {
            serviceStatusColor.copy(alpha = if (isDark) 0.16f else 0.10f)
        }

        Card(
            shape = if (isMaterial2) RectangleShape else AppStatusCardShapes.SingleCard,
            colors = CardDefaults.cardColors(containerColor = serviceCardBg),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("app_status_service_health_card")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 14.dp, horizontal = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Top Row: Icon + Title + Subtitle on Left, Radial Counter on Right
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(com.example.ui.theme.settingsOptionIconBackground(serviceStatusColor.copy(alpha = 0.2f))),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Security,
                                contentDescription = null,
                                tint = serviceStatusColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        SettingsTitleDescription(
                            title = "Permissions & Service Health",
                            titleFontSize = 15.sp,
                            titleColor = if (isDark) Color.White else Color.Black,
                            description = if (allowedCount >= totalCount) "All required permissions granted & active"
                            else "Allow the required permissions",
                            descriptionColor = if (isDark) Color.White.copy(alpha = 0.85f) else Color.Black.copy(alpha = 0.75f)
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    RadialPermissionCounter(
                        allowedCount = allowedCount,
                        totalCount = totalCount,
                        statusColor = serviceStatusColor,
                        textColor = if (isDark) Color.White else Color.Black,
                        modifier = Modifier.size(68.dp)
                    )
                }

                if (onNavigateToPrivileges != null && allowedCount < totalCount) {
                    HorizontalDivider(color = serviceStatusColor.copy(alpha = 0.2f))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (allowedCount >= totalCount) "All permissions active" else "Enable the corresponding permissions",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (isDark) Color.White.copy(alpha = 0.9f) else Color.Black.copy(alpha = 0.85f),
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        ExpressiveFilledTonalButton(
                            onClick = onNavigateToPrivileges,
                            restingCorner = 12.dp,
                            pressedCorner = 6.dp,
                            colors = androidx.compose.material3.ButtonDefaults.filledTonalButtonColors(
                                containerColor = serviceStatusColor.copy(alpha = 0.22f),
                                contentColor = if (isDark) Color.White else Color.Black
                            ),
                            modifier = Modifier.testTag("btn_go_to_privileges")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Security,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Privileges Tab",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
        if (isMaterial2) {
            HorizontalDivider(thickness = 0.5.dp, color = colorScheme.outlineVariant.copy(alpha = 0.45f))
        }

        // 4. Quick Stats & System Metric Cards
        Text(
            text = "SYSTEM OVERVIEW",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = colorScheme.primary,
            modifier = Modifier.padding(start = if (isMaterial2) 16.dp else 4.dp, top = 12.dp, bottom = 2.dp)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(if (isMaterial2) 0.dp else AppStatusCardShapes.CardSpacing)
        ) {
            Card(
                shape = if (isMaterial2) RectangleShape else RoundedCornerShape(
                    topStart = AppStatusCardShapes.OuterCorner,
                    bottomStart = AppStatusCardShapes.OuterCorner,
                    topEnd = AppStatusCardShapes.InsideCorner,
                    bottomEnd = AppStatusCardShapes.InsideCorner
                ),
                colors = CardDefaults.cardColors(containerColor = cardBg),
                modifier = Modifier.weight(1f)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Configured Tiles",
                        fontSize = 11.sp,
                        color = colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "$tilesCount Active",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = colorScheme.primary
                    )
                }
            }

            Card(
                shape = if (isMaterial2) RectangleShape else RoundedCornerShape(
                    topStart = AppStatusCardShapes.InsideCorner,
                    bottomStart = AppStatusCardShapes.InsideCorner,
                    topEnd = AppStatusCardShapes.OuterCorner,
                    bottomEnd = AppStatusCardShapes.OuterCorner
                ),
                colors = CardDefaults.cardColors(containerColor = cardBg),
                modifier = Modifier.weight(1f)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Notifications",
                        fontSize = 11.sp,
                        color = colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "$notificationsCount Intercepted",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = colorScheme.tertiary
                    )
                }
            }
        }
        if (isMaterial2) {
            HorizontalDivider(thickness = 0.5.dp, color = colorScheme.outlineVariant.copy(alpha = 0.45f))
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

private data class StatusPillData(
    val text: String,
    val containerColor: Color,
    val contentColor: Color,
    val icon: ImageVector
)

/**
 * Top Trigger Strip Bar with Clear Master ON / OFF Switch & Floating Overlay Trigger
 */
@Composable
fun TopTriggerStripBar(
    isOverlayEnabled: Boolean,
    isOverlayRunning: Boolean,
    hasOverlayPermission: Boolean,
    isAccessibilityRunning: Boolean,
    onToggleOverlay: (Boolean) -> Unit,
    onTestFloatingOverlay: () -> Unit,
    onRequestPermission: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onSimulateSwipeDown: () -> Unit = {},
    shape: androidx.compose.ui.graphics.Shape = AppStatusCardShapes.BottomCard
) {
    val colorScheme = MaterialTheme.colorScheme
    val isDark = com.example.ui.theme.LocalIsDarkTheme.current
    val isMaterial2 = com.example.ui.theme.LocalIsMaterial2Settings.current
    val cardBg = com.example.ui.theme.getSettingsCardBackgroundColor(isDark)
    val screenBg = com.example.ui.theme.getSettingsScreenBackgroundColor(isDark)
    val inputBg = com.example.ui.theme.getSettingsInputContainerColor(isDark)

    Column(modifier = Modifier.fillMaxWidth()) {
        Card(
            shape = if (isMaterial2) RectangleShape else shape,
            colors = CardDefaults.cardColors(containerColor = cardBg),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("top_trigger_strip_card")
        ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Master Overlay Switch Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(
                                com.example.ui.theme.settingsOptionIconBackground(
                                    if (isOverlayEnabled && isOverlayRunning) colorScheme.primary
                                    else if (isOverlayEnabled) colorScheme.primaryContainer
                                    else colorScheme.surfaceVariant
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.PowerSettingsNew,
                            contentDescription = null,
                            tint = com.example.ui.theme.settingsOptionIconTint(
                                material3Tint = if (isOverlayEnabled && isOverlayRunning) colorScheme.onPrimary
                                else if (isOverlayEnabled) colorScheme.onPrimaryContainer
                                else colorScheme.onSurfaceVariant,
                                material2Tint = if (isOverlayEnabled) colorScheme.primary else colorScheme.onSurfaceVariant
                            ),
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    SettingsTitleDescription(
                        title = if (isOverlayEnabled) "Quick Settings Overlay: ON" else "Quick Settings Overlay: OFF",
                        titleFontSize = 13.sp,
                        titleColor = colorScheme.onSurface,
                        description = if (isAccessibilityRunning) "Accessibility Interceptor Ready" else if (hasOverlayPermission) "Overlay Service Ready" else "Requires Overlay / Accessibility Perm",
                        descriptionFontSize = 10.sp,
                        descriptionColor = if (isOverlayEnabled) colorScheme.primary else colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Switch(
                        checked = isOverlayEnabled,
                        onCheckedChange = onToggleOverlay,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = colorScheme.onPrimary,
                            checkedTrackColor = colorScheme.primary,
                            uncheckedThumbColor = colorScheme.outline,
                            uncheckedTrackColor = colorScheme.surfaceVariant
                        ),
                        modifier = Modifier.testTag("master_overlay_switch")
                    )
                }
            }

            // Action row: Permissions or Open Floating QS button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!hasOverlayPermission && !isAccessibilityRunning) {
                    Surface(
                        onClick = onRequestPermission,
                        shape = RoundedCornerShape(if (isMaterial2) 4.dp else 8.dp),
                        color = if (isMaterial2) inputBg else screenBg,
                        border = if (isMaterial2) BorderStroke(1.dp, colorScheme.error.copy(alpha = 0.5f)) else null,
                        modifier = Modifier.testTag("grant_overlay_perm_btn")
                    ) {
                        Text(
                            text = "Grant Overlay Permission",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = colorScheme.error,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                } else {
                    Text(
                        text = "Swipe down from top edge to trigger",
                        fontSize = 11.sp,
                        color = colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    onClick = onTestFloatingOverlay,
                    shape = RoundedCornerShape(if (isMaterial2) 4.dp else 8.dp),
                    color = if (isMaterial2) inputBg else screenBg,
                    border = if (isMaterial2) BorderStroke(1.dp, colorScheme.outlineVariant) else null,
                    modifier = Modifier.testTag("open_floating_qs_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.OpenInNew,
                            contentDescription = null,
                            tint = if (isMaterial2) colorScheme.primary else colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "Open Floating QS",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isMaterial2) colorScheme.primary else colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        }
        }
        if (isMaterial2) {
            HorizontalDivider(thickness = 0.5.dp, color = colorScheme.outlineVariant.copy(alpha = 0.45f))
        }
    }
}


