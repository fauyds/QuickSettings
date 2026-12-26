package com.example.ui.customizer

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.ColorUtils
import com.example.R
import com.example.data.PanelPreferences
import com.example.system.SystemThemeObserver
import com.example.ui.theme.LegacySystemAccentResolver
import com.example.ui.theme.LocalIsDarkTheme

/**
 * Toggle shown ONLY on Android 11 (API 30) and lower to follow the system accent color
 * selected in the Android 9, 10, or 11 "Styles & Wallpapers" app.
 */
@Composable
fun LegacySystemAccentToggleCard(
    shape: Shape = CustomizeCardShapes.CenterCard,
    modifier: Modifier = Modifier,
    sdkInt: Int = Build.VERSION.SDK_INT,
    previewDark: Boolean? = null,
    canPin: Boolean = true
) {
    if (!LegacySystemAccentResolver.isLegacySystemAccentSupported(sdkInt)) return

    val context = LocalContext.current
    val isDark = previewDark ?: LocalIsDarkTheme.current
    val followLegacyAccent by PanelPreferences.followLegacySystemAccent.collectAsState()
    val accentRevision by SystemThemeObserver.legacyAccentRevision.collectAsState()

    val detectedAccentColor = remember(context, isDark, accentRevision) {
        LegacySystemAccentResolver.resolveLegacySystemAccentArgb(context, isDark)?.let { Color(it) }
    }
    val badgeBg = detectedAccentColor ?: MaterialTheme.colorScheme.primaryContainer
    val badgeFg = if (detectedAccentColor != null) {
        if (ColorUtils.calculateLuminance(detectedAccentColor.toArgb()) > 0.36) {
            Color(0xFF111318)
        } else {
            Color.White
        }
    } else {
        MaterialTheme.colorScheme.onPrimaryContainer
    }

    SettingsCard(
        shape = shape,
        canPin = canPin,
        modifier = modifier.testTag("legacy_system_accent_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val isMaterial2 = com.example.ui.theme.LocalIsMaterial2Settings.current
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(com.example.ui.theme.settingsOptionIconBackground(badgeBg))
                        .then(
                            if (isMaterial2) Modifier else Modifier.border(
                                width = 1.dp,
                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                                shape = CircleShape
                            )
                        )
                        .testTag("legacy_system_accent_swatch"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.ColorLens,
                        contentDescription = null,
                        tint = com.example.ui.theme.settingsOptionIconTint(
                            material3Tint = badgeFg,
                            material2Tint = detectedAccentColor ?: MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier.size(if (isMaterial2) 24.dp else 20.dp)
                    )
                }

                SettingsTitleDescription(
                    title = stringResource(R.string.pref_legacy_system_accent_title),
                    description = stringResource(R.string.pref_legacy_system_accent_desc),
                    titleFontSize = 14.sp,
                    descriptionFontSize = 12.sp
                )
            }

            Switch(
                checked = followLegacyAccent,
                onCheckedChange = { enabled ->
                    PanelPreferences.setFollowLegacySystemAccent(context, enabled)
                    SystemThemeObserver.notifyLegacyAccentChanged()
                },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = MaterialTheme.colorScheme.primary,
                    checkedTrackColor = MaterialTheme.colorScheme.primaryContainer,
                    uncheckedThumbColor = MaterialTheme.colorScheme.outline,
                    uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant
                ),
                modifier = Modifier.testTag("legacy_system_accent_switch")
            )
        }
    }
}

/**
 * Toggle shown ONLY on Android 11 (API 30) and lower that allows the Quick Settings overlay
 * window to sit directly over both the navigation bar and status bar.
 */
@Composable
fun LegacyOverlayOverSystemBarsToggleCard(
    shape: Shape = CustomizeCardShapes.CenterCard,
    modifier: Modifier = Modifier,
    sdkInt: Int = Build.VERSION.SDK_INT,
    canPin: Boolean = true
) {
    if (!com.example.service.LegacyOverlayWindowHelper.isLegacyOverlayOverSystemBarsSupported(sdkInt)) return

    val context = LocalContext.current
    val overlayOverSystemBars by PanelPreferences.legacyOverlayOverSystemBars.collectAsState()

    SettingsCard(
        shape = shape,
        canPin = canPin,
        modifier = modifier.testTag("legacy_overlay_over_system_bars_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(com.example.ui.theme.settingsOptionIconBackground(MaterialTheme.colorScheme.primaryContainer)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = androidx.compose.material.icons.Icons.Default.Fullscreen,
                        contentDescription = null,
                        tint = com.example.ui.theme.settingsOptionIconTint(MaterialTheme.colorScheme.onPrimaryContainer),
                        modifier = Modifier.size(20.dp)
                    )
                }

                SettingsTitleDescription(
                    title = stringResource(R.string.pref_legacy_overlay_over_system_bars_title),
                    description = stringResource(R.string.pref_legacy_overlay_over_system_bars_desc),
                    titleFontSize = 14.sp,
                    descriptionFontSize = 12.sp
                )
            }

            Switch(
                checked = overlayOverSystemBars,
                onCheckedChange = { enabled ->
                    PanelPreferences.setLegacyOverlayOverSystemBars(context, enabled)
                },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = MaterialTheme.colorScheme.primary,
                    checkedTrackColor = MaterialTheme.colorScheme.primaryContainer,
                    uncheckedThumbColor = MaterialTheme.colorScheme.outline,
                    uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant
                ),
                modifier = Modifier.testTag("legacy_overlay_over_system_bars_switch")
            )
        }
    }
}

/**
 * Toggle in Basic/General Settings that switches ONLY the Settings app UI to classic Material Design 2
 * (4dp corners, hairline borders, elevated Material 2 surfaces & navigation) without changing the Quick Settings panel.
 */
@Composable
fun Material2SettingsDesignToggleCard(
    shape: Shape = CustomizeCardShapes.CenterCard,
    modifier: Modifier = Modifier,
    canPin: Boolean = true
) {
    val context = LocalContext.current
    val isMaterial2 by PanelPreferences.material2SettingsDesign.collectAsState()

    SettingsCard(
        shape = shape,
        canPin = canPin,
        modifier = modifier.testTag("material2_settings_design_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (com.example.ui.theme.LocalIsMaterial2Settings.current) {
                    Icon(
                        imageVector = androidx.compose.material.icons.Icons.Default.Style,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = androidx.compose.material.icons.Icons.Default.Style,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                SettingsTitleDescription(
                    title = stringResource(R.string.pref_material2_settings_design_title),
                    description = stringResource(R.string.pref_material2_settings_design_desc),
                    titleFontSize = 14.sp,
                    descriptionFontSize = 12.sp
                )
            }

            Switch(
                checked = isMaterial2,
                onCheckedChange = { enabled ->
                    PanelPreferences.setMaterial2SettingsDesign(context, enabled)
                },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = MaterialTheme.colorScheme.primary,
                    checkedTrackColor = MaterialTheme.colorScheme.primaryContainer,
                    uncheckedThumbColor = MaterialTheme.colorScheme.outline,
                    uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant
                ),
                modifier = Modifier.testTag("material2_settings_design_switch")
            )
        }
    }
}
