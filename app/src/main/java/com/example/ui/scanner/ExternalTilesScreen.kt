package com.example.ui.scanner

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import com.example.ui.theme.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.TileCommandRepository
import com.example.model.CommandExecutionMode
import com.example.model.QsTileModel
import com.example.model.TileActionOverrideType
import com.example.model.TileCommandConfig
import com.example.system.ExternalTileScanner
import com.example.ui.customizer.SettingsTitleDescription
import com.example.ui.customizer.SettingsTypographyDefaults
import com.example.ui.theme.ExpressiveCardShapes
import com.example.ui.theme.ExpressiveIconButton
import com.example.ui.theme.ExpressiveMotion
import com.example.ui.theme.ExpressiveOutlinedButton
import com.example.ui.theme.ExpressiveSurfaceButton
import com.example.ui.theme.MonetOnPrimary
import com.example.ui.theme.MonetPrimary
import com.example.ui.theme.MonetTertiary
import com.example.ui.theme.SegmentedButtonShapes
import com.example.ui.theme.rememberExpressivePressProgress
import kotlinx.coroutines.launch

@Composable
fun ExternalTilesScreen(
    scanner: ExternalTileScanner,
    scannedTiles: List<QsTileModel>,
    isScanning: Boolean,
    onAddTileToPanel: (QsTileModel) -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val configs by TileCommandRepository.tileConfigs.collectAsStateWithLifecycle()
    val isMaterial2 = com.example.ui.theme.LocalIsMaterial2Settings.current
    val primaryAccent = if (isMaterial2) MaterialTheme.colorScheme.primary else MonetPrimary
    val tertiaryAccent = if (isMaterial2) MaterialTheme.colorScheme.tertiary else MonetTertiary
    val cardContainerColor = if (isMaterial2) Color.Transparent else MaterialTheme.colorScheme.surfaceVariant
    val dividerColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(scrollState)
            .padding(horizontal = if (isMaterial2) 0.dp else 14.dp, vertical = if (isMaterial2) 8.dp else 12.dp),
        verticalArrangement = Arrangement.spacedBy(if (isMaterial2) 0.dp else ExpressiveCardShapes.CardSpacing) // 4.dp
    ) {
        // TOP CARD: top corners 32dp, bottom corners 8dp
        Card(
            shape = if (isMaterial2) androidx.compose.ui.graphics.RectangleShape else ExpressiveCardShapes.TopCard,
            colors = CardDefaults.cardColors(containerColor = cardContainerColor),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = if (isMaterial2) 16.dp else 20.dp, vertical = if (isMaterial2) 14.dp else 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(SettingsTypographyDefaults.TitleDescriptionSpacing)) {
                        Text(
                            text = "EXTERNAL TILE SCANNER",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.1.sp,
                            lineHeight = SettingsTypographyDefaults.compactLineHeight(11.sp),
                            style = SettingsTypographyDefaults.CompactTextStyle,
                            color = primaryAccent
                        )
                        Text(
                            text = "Discovers third-party TileService integrations",
                            fontSize = 13.sp,
                            lineHeight = SettingsTypographyDefaults.compactLineHeight(13.sp),
                            style = SettingsTypographyDefaults.CompactTextStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (isScanning) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), color = primaryAccent, strokeWidth = 2.dp)
                    } else {
                        ExpressiveIconButton(
                            onClick = { scope.launch { scanner.scanThirdPartyTiles() } },
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(com.example.ui.theme.settingsOptionIconBackground(MaterialTheme.colorScheme.surface))
                                .testTag("scan_tiles_button")
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = "Scan", tint = primaryAccent, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                Text(
                    text = "Scans Android PackageManager for installed apps declaring TileService. You can override tile tap behavior to bind media commands (e.g. input keyevent 127) or direct intents without launching foreground app UI.",
                    fontSize = 12.sp,
                    lineHeight = SettingsTypographyDefaults.compactLineHeight(12.sp),
                    style = SettingsTypographyDefaults.CompactTextStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (isMaterial2) {
            androidx.compose.material3.HorizontalDivider(thickness = 0.5.dp, color = dividerColor)
        }

        // CENTER CARD: top corners 8dp, bottom corners 8dp
        Card(
            shape = if (isMaterial2) androidx.compose.ui.graphics.RectangleShape else ExpressiveCardShapes.CenterCard,
            colors = CardDefaults.cardColors(containerColor = cardContainerColor),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = if (isMaterial2) 12.dp else 16.dp),
                verticalArrangement = Arrangement.spacedBy(if (isMaterial2) 0.dp else 10.dp)
            ) {
                Text(
                    text = "DISCOVERED APPS & TILES (${scannedTiles.size})",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    color = tertiaryAccent,
                    modifier = Modifier.padding(bottom = if (isMaterial2) 4.dp else 0.dp)
                )

                if (scannedTiles.isEmpty() && !isScanning) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Apps, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(40.dp))
                        Text(
                            text = "No third-party TileService found yet.",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        ExpressiveSurfaceButton(
                            onClick = { scope.launch { scanner.scanThirdPartyTiles() } },
                            restingCorner = 50.dp,
                            pressedCorner = 12.dp,
                            color = primaryAccent.copy(alpha = 0.15f),
                            border = androidx.compose.foundation.BorderStroke(1.dp, primaryAccent.copy(alpha = 0.4f))
                        ) {
                            Text(
                                "Scan Installed Apps",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = primaryAccent,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                } else {
                    scannedTiles.forEach { tile ->
                        val config = configs[tile.id] ?: TileCommandRepository.getConfig(tile.id)
                        ExternalTileCardItem(
                            tile = tile,
                            config = config,
                            onConfigChange = { updated ->
                                TileCommandRepository.saveConfig(context, updated)
                            },
                            onAdd = { onAddTileToPanel(tile) },
                            onLaunchApp = { scanner.dispatchTileClick(tile, config) },
                            onAppInfo = { scanner.dispatchTileLongClick(tile) }
                        )
                    }
                }
            }
        }
        if (isMaterial2) {
            androidx.compose.material3.HorizontalDivider(thickness = 0.5.dp, color = dividerColor)
        }

        // BOTTOM CARD: top corners 8dp, bottom corners 32dp
        Card(
            shape = if (isMaterial2) androidx.compose.ui.graphics.RectangleShape else ExpressiveCardShapes.BottomCard,
            colors = CardDefaults.cardColors(containerColor = cardContainerColor),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = if (isMaterial2) 16.dp else 18.dp, vertical = if (isMaterial2) 14.dp else 18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "ACTION OVERRIDE & SILENT DISPATCH",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    color = primaryAccent
                )

                Text(
                    text = "Third-party tiles can execute background keyevents (e.g. Media Pause 127) or direct system broadcasts under Standard, Shizuku, or Root modes silently without collapsing the Quick Settings panel.",
                    fontSize = 12.sp,
                    lineHeight = SettingsTypographyDefaults.compactLineHeight(12.sp),
                    style = SettingsTypographyDefaults.CompactTextStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun ExternalTileCardItem(
    tile: QsTileModel,
    config: TileCommandConfig,
    onConfigChange: (TileCommandConfig) -> Unit,
    onAdd: () -> Unit,
    onLaunchApp: () -> Unit,
    onAppInfo: () -> Unit
) {
    var isExpanded by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val isMaterial2 = com.example.ui.theme.LocalIsMaterial2Settings.current
    val primaryAccent = if (isMaterial2) MaterialTheme.colorScheme.primary else MonetPrimary
    val onPrimaryAccent = if (isMaterial2) MaterialTheme.colorScheme.onPrimary else MonetOnPrimary
    val tertiaryAccent = if (isMaterial2) MaterialTheme.colorScheme.tertiary else MonetTertiary
    val isDark = com.example.ui.theme.LocalIsDarkTheme.current
    val inputBg = com.example.ui.theme.getSettingsInputContainerColor(isDark)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (isMaterial2) {
                    Modifier.padding(vertical = 8.dp)
                } else {
                    Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                }
            ),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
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
                        .background(com.example.ui.theme.settingsOptionIconBackground(MaterialTheme.colorScheme.primary)),
                    contentAlignment = Alignment.Center
                ) {
                    val pkg = tile.packageName ?: if (tile.id.contains("/")) tile.id.substringBefore('/') else null
                    val cls = tile.serviceClassName ?: if (tile.id.contains("/")) tile.id.substringAfter('/') else null
                    com.example.system.ExternalTileIcon(
                        packageName = pkg,
                        serviceClassName = cls,
                        tintColor = com.example.ui.theme.settingsOptionIconTint(MaterialTheme.colorScheme.onPrimary),
                        contentDescription = tile.label,
                        fallbackDrawable = tile.externalDrawable,
                        modifier = Modifier.size(20.dp)
                    )
                }

                SettingsTitleDescription(
                    title = tile.label,
                    titleFontSize = 13.sp,
                    titleFontWeight = FontWeight.SemiBold,
                    description = if (config.isOverrideEnabled) "Action Overridden (${config.overrideType.displayName})" else tile.subtitle,
                    descriptionColor = if (config.isOverrideEnabled) tertiaryAccent else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                ExpressiveIconButton(
                    onClick = { isExpanded = !isExpanded },
                    modifier = Modifier.size(32.dp).testTag("override_btn_${tile.id}")
                ) {
                    Icon(
                        Icons.Default.Tune,
                        contentDescription = "Action Override",
                        tint = if (config.isOverrideEnabled) primaryAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }

                ExpressiveIconButton(onClick = onAppInfo, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.Info, contentDescription = "App Info", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                }

                ExpressiveIconButton(onClick = onLaunchApp, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.OpenInNew, contentDescription = "Launch", tint = primaryAccent, modifier = Modifier.size(16.dp))
                }

                ExpressiveSurfaceButton(
                    onClick = onAdd,
                    restingCorner = 50.dp,
                    pressedCorner = 10.dp,
                    color = primaryAccent,
                    modifier = Modifier.testTag("add_external_${tile.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, tint = if (isMaterial2) onPrimaryAccent else Color(0xFF003732), modifier = Modifier.size(14.dp))
                        Text("Add", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (isMaterial2) onPrimaryAccent else Color(0xFF003732))
                    }
                }
            }
        }

        // Action Override Details Engine
        AnimatedVisibility(visible = isExpanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(if (isMaterial2) androidx.compose.ui.graphics.RectangleShape else RoundedCornerShape(10.dp))
                    .background(if (isMaterial2) Color.Transparent else MaterialTheme.colorScheme.surfaceContainerHigh)
                    .padding(if (isMaterial2) 0.dp else 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "ACTION OVERRIDE ENGINE",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp,
                    color = primaryAccent
                )

                // Master override switch
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SettingsTitleDescription(
                        title = "Override default tap action",
                        titleFontSize = 13.sp,
                        titleFontWeight = FontWeight.Medium,
                        description = "Bypass app activity launch and execute direct command/intent",
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = config.isOverrideEnabled,
                        onCheckedChange = { onConfigChange(config.copy(isOverrideEnabled = it)) },
                        colors = SwitchDefaults.colors(checkedThumbColor = onPrimaryAccent, checkedTrackColor = primaryAccent),
                        modifier = Modifier.testTag("switch_ext_override_${tile.id}")
                    )
                }

                if (config.isOverrideEnabled) {
                    // Bypass app launch toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SettingsTitleDescription(
                            title = "Bypass parent app UI launch",
                            titleFontSize = 12.5.sp,
                            titleFontWeight = FontWeight.Medium,
                            description = "Prevent opening the app interface in foreground",
                            descriptionFontSize = 10.5.sp,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = config.bypassAppLaunch,
                            onCheckedChange = { onConfigChange(config.copy(bypassAppLaunch = it)) },
                            colors = SwitchDefaults.colors(checkedThumbColor = MonetOnPrimary, checkedTrackColor = MonetPrimary)
                        )
                    }

                    // Action Type Selection
                    Text("Select Action Binding", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MonetTertiary)

                    val actionTypes = listOf(
                        TileActionOverrideType.MEDIA_PLAY_PAUSE,
                        TileActionOverrideType.MEDIA_PAUSE,
                        TileActionOverrideType.MEDIA_PLAY,
                        TileActionOverrideType.MEDIA_NEXT,
                        TileActionOverrideType.MEDIA_PREV,
                        TileActionOverrideType.SYSTEM_COMMAND,
                        TileActionOverrideType.DIRECT_INTENT
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        actionTypes.forEach { type ->
                            val isSelected = config.overrideType == type
                            val rowShape = RoundedCornerShape(if (isMaterial2) 4.dp else 8.dp)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(rowShape)
                                    .background(if (isSelected) primaryAccent.copy(alpha = 0.16f) else if (isMaterial2) inputBg else Color.White.copy(alpha = 0.04f))
                                    .border(1.dp, if (isSelected) primaryAccent else if (isMaterial2) MaterialTheme.colorScheme.outlineVariant else Color.Transparent, rowShape)
                                    .clickable(
                                        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                                        indication = null
                                    ) { onConfigChange(config.copy(overrideType = type)) }
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = type.displayName,
                                    fontSize = 12.sp,
                                    color = if (isSelected) primaryAccent else if (isMaterial2) MaterialTheme.colorScheme.onSurface else Color.White
                                )
                                if (isSelected) {
                                    Icon(Icons.Default.Tune, contentDescription = null, tint = primaryAccent, modifier = Modifier.size(14.dp))
                                }
                            }
                        }
                    }

                    // Execution Mode Selector
                    Text("Execution Mode", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = tertiaryAccent)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        val execModes = CommandExecutionMode.entries
                        execModes.forEach { mode ->
                            val isSelected = config.executionMode == mode
                            val modeInteraction = remember { MutableInteractionSource() }
                            val pressProgress = rememberExpressivePressProgress(modeInteraction)
                            val modeShape = SegmentedButtonShapes.animateShape(
                                item = mode,
                                items = execModes,
                                selectedItem = config.executionMode,
                                pressProgress = pressProgress,
                                innerCorner = 4.dp,
                                pressedCorner = 10.dp
                            )
                            val modeColor by animateColorAsState(
                                targetValue = com.example.ui.theme.settingsChooserContainerColor(
                                    isSelected = isSelected,
                                    material3Selected = primaryAccent,
                                    material3Unselected = Color.White.copy(alpha = 0.05f)
                                ),
                                animationSpec = ExpressiveMotion.effectsFast(),
                                label = "ext_mode_bg"
                            )
                            val modeFg = com.example.ui.theme.settingsChooserContentColor(
                                isSelected = isSelected,
                                material3Selected = onPrimaryAccent,
                                material3Unselected = if (isMaterial2) MaterialTheme.colorScheme.onSurface else Color.White
                            )
                            val scale = lerp(1f, 0.92f, pressProgress).coerceIn(0.84f, 1.07f)
                            Surface(
                                onClick = { onConfigChange(config.copy(executionMode = mode)) },
                                shape = modeShape,
                                color = modeColor,
                                border = com.example.ui.theme.settingsChooserBorder(isSelected),
                                interactionSource = modeInteraction,
                                modifier = Modifier
                                    .weight(1f)
                                    .graphicsLayer {
                                        scaleX = scale
                                        scaleY = scale
                                    }
                            ) {
                                Box(modifier = Modifier.padding(vertical = 6.dp), contentAlignment = Alignment.Center) {
                                    Text(
                                        text = mode.displayName,
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        color = modeFg
                                    )
                                }
                            }
                        }
                    }

                    val fieldTextColor = if (isMaterial2) MaterialTheme.colorScheme.onSurface else Color.White
                    val fieldUnfocusedBorder = if (isMaterial2) MaterialTheme.colorScheme.outlineVariant else Color.Gray
                    val fieldShape = RoundedCornerShape(4.dp)

                    // Mode-Dependent Dynamic Fields
                    if (config.executionMode == CommandExecutionMode.STANDARD) {
                        if (config.overrideType == TileActionOverrideType.DIRECT_INTENT || config.overrideType == TileActionOverrideType.DEFAULT || config.overrideType == TileActionOverrideType.SYSTEM_COMMAND) {
                            Text("System API / Intent Settings", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = tertiaryAccent)

                            OutlinedTextField(
                                value = config.customIntentAction,
                                onValueChange = { onConfigChange(config.copy(customIntentAction = it)) },
                                label = { Text("Custom Intent / Action", fontSize = 11.sp) },
                                placeholder = { Text("e.g. android.settings.DISPLAY_SETTINGS or com.example.app/.MyActivity", fontSize = 10.5.sp) },
                                singleLine = true,
                                shape = fieldShape,
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = primaryAccent,
                                    unfocusedBorderColor = fieldUnfocusedBorder,
                                    focusedTextColor = fieldTextColor,
                                    unfocusedTextColor = fieldTextColor
                                )
                            )

                            OutlinedTextField(
                                value = config.customIntentPackage,
                                onValueChange = { onConfigChange(config.copy(customIntentPackage = it)) },
                                label = { Text("Target Package Name", fontSize = 11.sp) },
                                placeholder = { Text("e.g. com.example.app", fontSize = 10.5.sp) },
                                singleLine = true,
                                shape = fieldShape,
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = primaryAccent,
                                    unfocusedBorderColor = fieldUnfocusedBorder,
                                    focusedTextColor = fieldTextColor,
                                    unfocusedTextColor = fieldTextColor
                                )
                            )

                            OutlinedTextField(
                                value = config.customIntentComponent,
                                onValueChange = { onConfigChange(config.copy(customIntentComponent = it)) },
                                label = { Text("Activity / Service Component", fontSize = 11.sp) },
                                placeholder = { Text("e.g. .MyService or com.example.app.MyActivity", fontSize = 10.5.sp) },
                                singleLine = true,
                                shape = fieldShape,
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = primaryAccent,
                                    unfocusedBorderColor = fieldUnfocusedBorder,
                                    focusedTextColor = fieldTextColor,
                                    unfocusedTextColor = fieldTextColor
                                )
                            )

                            if (config.overrideType == TileActionOverrideType.DIRECT_INTENT &&
                                config.customIntentAction.isBlank() && config.customIntentPackage.isBlank() && config.customIntentComponent.isBlank()) {
                                Text(
                                    text = "⚠️ Please enter an Action (e.g. android.settings.DISPLAY_SETTINGS) or Component string.",
                                    fontSize = 10.5.sp,
                                    color = Color(0xFFFFB74D)
                                )
                            }
                        }
                    } else {
                        // Shizuku / Root Mode Advanced Shell Settings
                        if (config.overrideType == TileActionOverrideType.SYSTEM_COMMAND || config.overrideType == TileActionOverrideType.DEFAULT) {
                            Text("Advanced Shell / API Settings", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = tertiaryAccent)

                            OutlinedTextField(
                                value = config.commandOn,
                                onValueChange = { onConfigChange(config.copy(commandOn = it)) },
                                label = { Text("Shell Command ON (e.g. cmd statusbar ...)", fontSize = 11.sp) },
                                singleLine = true,
                                shape = fieldShape,
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = primaryAccent,
                                    unfocusedBorderColor = fieldUnfocusedBorder,
                                    focusedTextColor = fieldTextColor,
                                    unfocusedTextColor = fieldTextColor
                                )
                            )

                            OutlinedTextField(
                                value = config.commandOff,
                                onValueChange = { onConfigChange(config.copy(commandOff = it)) },
                                label = { Text("Shell Command OFF (optional)", fontSize = 11.sp) },
                                singleLine = true,
                                shape = fieldShape,
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = primaryAccent,
                                    unfocusedBorderColor = fieldUnfocusedBorder,
                                    focusedTextColor = fieldTextColor,
                                    unfocusedTextColor = fieldTextColor
                                )
                            )

                            if (config.commandOn.isBlank() && config.commandOff.isBlank()) {
                                Text(
                                    text = "⚠️ Enter a valid shell command (e.g. input keyevent 127 or cmd statusbar ...).",
                                    fontSize = 10.5.sp,
                                    color = Color(0xFFFFB74D)
                                )
                            }
                        }
                    }

                    // Close Panel Toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Close panel on press", fontSize = 12.sp, color = if (isMaterial2) MaterialTheme.colorScheme.onSurface else Color.White)
                        Switch(
                            checked = config.closePanelOnPress,
                            onCheckedChange = { onConfigChange(config.copy(closePanelOnPress = it)) },
                            colors = SwitchDefaults.colors(checkedThumbColor = onPrimaryAccent, checkedTrackColor = primaryAccent)
                        )
                    }

                    // Action buttons: Save & Done
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        ExpressiveOutlinedButton(
                            onClick = {
                                isExpanded = false
                                Toast.makeText(context, "Action override saved for ${tile.label}", Toast.LENGTH_SHORT).show()
                            },
                            restingCorner = 12.dp,
                            pressedCorner = 8.dp,
                            border = androidx.compose.foundation.BorderStroke(1.dp, primaryAccent)
                        ) {
                            Text("Done", fontSize = 11.sp, color = primaryAccent)
                        }
                    }
                }
            }
        }
        if (isMaterial2) {
            androidx.compose.material3.HorizontalDivider(
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
            )
        }
    }
}

