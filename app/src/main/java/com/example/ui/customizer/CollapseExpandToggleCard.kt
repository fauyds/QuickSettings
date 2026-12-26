package com.example.ui.customizer

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.UnfoldLess
import androidx.compose.material.icons.filled.UnfoldMore
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.PanelPreferences

@Composable
fun CollapseExpandToggleCard(
    shape: androidx.compose.ui.graphics.Shape = CustomizeCardShapes.CenterCard
) {
    val context = LocalContext.current
    val collapseExpandEnabled by PanelPreferences.collapseExpandOptions.collectAsState()

    SettingsCard(
        shape = shape,
        modifier = Modifier.testTag("collapse_expand_options_card"),
        featureId = FavoriteFeature.BASIC_COLLAPSE_OPTIONS.id
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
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
                        imageVector = if (collapseExpandEnabled) Icons.Default.UnfoldLess else Icons.Default.UnfoldMore,
                        contentDescription = null,
                        tint = com.example.ui.theme.settingsOptionIconTint(MaterialTheme.colorScheme.onPrimaryContainer),
                        modifier = Modifier.size(20.dp)
                    )
                }

                SettingsTitleDescription(
                    title = "Collapse Options With Sliders & Buttons",
                    description = "Allows collapsing and expanding settings options that contain secondary controls like sliders, buttons, and toggles (ignoring single toggles).",
                    titleFontSize = 14.sp,
                    descriptionFontSize = 12.sp
                )
            }

            Switch(
                checked = collapseExpandEnabled,
                onCheckedChange = { PanelPreferences.setCollapseExpandOptions(context, it) },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = MaterialTheme.colorScheme.primary,
                    checkedTrackColor = MaterialTheme.colorScheme.primaryContainer,
                    uncheckedThumbColor = MaterialTheme.colorScheme.outline,
                    uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant
                ),
                modifier = Modifier.testTag("collapse_expand_options_switch")
            )
        }
    }
}

@Composable
fun CollapseExpandSubheadersCard(
    shape: androidx.compose.ui.graphics.Shape = CustomizeCardShapes.BottomCard,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val collapseSubheadersEnabled by PanelPreferences.collapseExpandSubheaders.collectAsState()

    SettingsCard(
        shape = shape,
        modifier = modifier.testTag("collapse_expand_subheaders_card"),
        featureId = FavoriteFeature.BASIC_COLLAPSE_SUBHEADERS.id
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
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
                        imageVector = if (collapseSubheadersEnabled) Icons.Default.UnfoldLess else Icons.Default.UnfoldMore,
                        contentDescription = null,
                        tint = com.example.ui.theme.settingsOptionIconTint(MaterialTheme.colorScheme.onPrimaryContainer),
                        modifier = Modifier.size(20.dp)
                    )
                }

                SettingsTitleDescription(
                    title = "Collapse & Expand List Subheaders",
                    description = "Allows collapsing and expanding section groups under list subheaders across settings screens.",
                    titleFontSize = 14.sp,
                    descriptionFontSize = 12.sp
                )
            }

            Switch(
                checked = collapseSubheadersEnabled,
                onCheckedChange = { PanelPreferences.setCollapseExpandSubheaders(context, it) },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = MaterialTheme.colorScheme.primary,
                    checkedTrackColor = MaterialTheme.colorScheme.primaryContainer,
                    uncheckedThumbColor = MaterialTheme.colorScheme.outline,
                    uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant
                ),
                modifier = Modifier.testTag("collapse_expand_subheaders_switch")
            )
        }
    }
}
