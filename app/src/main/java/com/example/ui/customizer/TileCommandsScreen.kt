package com.example.ui.customizer

import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.util.lerp
import com.example.ui.theme.ExpressiveButton
import com.example.ui.theme.ExpressiveFilledTonalButton
import com.example.ui.theme.ExpressiveIconButton
import com.example.ui.theme.ExpressiveMotion
import com.example.ui.theme.SegmentedButtonShapes
import com.example.ui.theme.expressivePressScale
import com.example.ui.theme.rememberExpressivePressProgress
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AirplanemodeActive
import androidx.compose.material.icons.filled.BatterySaver
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Brightness4
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Nfc
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.SignalCellular4Bar
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Delete
import com.example.data.local.QuickPanelDatabase
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import com.example.ui.theme.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ComplicationCommandRepository
import com.example.data.TileCommandRepository
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.DoNotDisturb
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.TouchApp
import com.example.model.CommandExecutionMode
import com.example.model.ComplicationTriggerBehavior
import com.example.model.TileCommandConfig
import com.example.system.PrivilegeEngine
import com.example.model.PrivilegeMode
import com.example.ui.theme.ExpressiveCardShapes
import kotlinx.coroutines.launch
import androidx.compose.runtime.Immutable

@Immutable
data class TileInfo(
    val id: String,
    val title: String,
    val icon: ImageVector
)

private val KnownTilesList = listOf(
    TileInfo("wifi", "Wi-Fi", Icons.Default.Wifi),
    TileInfo("bluetooth", "Bluetooth", Icons.Default.Bluetooth),
    TileInfo("torch", "Flashlight", Icons.Default.FlashlightOn),
    TileInfo("cellular", "Mobile Data", Icons.Default.SignalCellular4Bar),
    TileInfo("nfc", "NFC", Icons.Default.Nfc),
    TileInfo("airplane", "Airplane Mode", Icons.Default.AirplanemodeActive),
    TileInfo("location", "Location", Icons.Default.LocationOn),
    TileInfo("autorotate", "Auto-Rotate", Icons.Default.RotateRight),
    TileInfo("hotspot", "Hotspot / Wi-Fi Tethering", Icons.Default.WifiTethering),
    TileInfo("battery_saver", "Battery Saver", Icons.Default.BatterySaver),
    TileInfo("dnd", "Do Not Disturb", Icons.Default.DoNotDisturb),
    TileInfo("sound_mode", "Sound Mode", Icons.Default.VolumeUp),
    TileInfo("sound_profile", "Sound Profile", Icons.Default.VolumeUp),
    TileInfo("dark_mode", "Dark Mode", Icons.Default.Brightness4),
    TileInfo("aod", "Always-On Display", Icons.Default.Wallpaper),
    TileInfo("ambient_display", "Ambient Display", Icons.Default.Visibility),
    TileInfo("caffeine", "Caffeine", Icons.Default.LocalCafe),
    TileInfo("heads_up", "Heads Up", Icons.Default.NotificationsActive),
    TileInfo("screenshot", "Screenshot", Icons.Default.CameraAlt),
    TileInfo("screenrecord", "Screen Record", Icons.Default.Videocam),
    TileInfo("fps_info", "FPS Info", Icons.Default.Speed),
    TileInfo("cpu_info", "CPU Info", Icons.Default.Memory),
    TileInfo("settings", "Settings", Icons.Default.Settings),
    TileInfo("customize", "Customize", Icons.Default.Layers)
)

@Composable
fun TileCommandsScreen(
    privilegeEngine: PrivilegeEngine
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val configs by TileCommandRepository.tileConfigs.collectAsStateWithLifecycle()
    val complicationConfigs by ComplicationCommandRepository.configs.collectAsStateWithLifecycle()

    var showCreateDialog by remember { mutableStateOf(false) }
    var editingConfig by remember { mutableStateOf<TileCommandConfig?>(null) }
    val tileRepo = remember(context) {
        com.example.data.repository.TileRepository(
            com.example.data.local.QuickPanelDatabase.getInstance(context).tileDao()
        )
    }

    val customTileConfigs = remember(configs) {
        configs.filterKeys { key -> key.startsWith("custom_") || KnownTilesList.none { kt -> kt.id == key } }
    }

    // Also include custom / third-party tiles with configurations
    val allDisplayTiles = remember(configs) {
        val customTileIds = configs.keys.filter { key -> KnownTilesList.none { it.id == key } }
        KnownTilesList + customTileIds.map { id ->
            val iconVec = com.example.ui.tile.GoogleIconLibrary.findIconByName(configs[id]?.iconName ?: "Terminal")
            val displayTitle = configs[id]?.labelOn?.ifBlank { id.substringAfterLast('.').ifBlank { id } } ?: id.substringAfterLast('.').ifBlank { id }
            TileInfo(id, displayTitle, iconVec)
        }
    }

    val activeMode by privilegeEngine.currentMode.collectAsStateWithLifecycle()
    val areAllOverridesEnabled = remember(configs, allDisplayTiles) {
        allDisplayTiles.all { tile -> configs[tile.id]?.isOverrideEnabled == true }
    }

    val colorScheme = MaterialTheme.colorScheme
    val isDark = com.example.ui.theme.LocalIsDarkTheme.current
    val isMaterial2 = com.example.ui.theme.LocalIsMaterial2Settings.current
    val screenBg = com.example.ui.theme.getSettingsScreenBackgroundColor(isDark)

    if (showCreateDialog || editingConfig != null) {
        CustomQsTileEditorDialog(
            initialConfig = editingConfig,
            onDismiss = {
                showCreateDialog = false
                editingConfig = null
            },
            onSave = { label, subtitle, config ->
                TileCommandRepository.createCustomTile(
                    context = context,
                    repository = tileRepo,
                    label = label,
                    subtitle = subtitle,
                    config = config,
                    scope = coroutineScope
                )
                Toast.makeText(context, "Saved Custom Tile '${label}'!", Toast.LENGTH_SHORT).show()
                showCreateDialog = false
                editingConfig = null
            }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(screenBg)
            .padding(
                horizontal = if (isMaterial2) 0.dp else 14.dp,
                vertical = if (isMaterial2) 6.dp else 12.dp
            )
            .testTag("tile_commands_screen"),
        verticalArrangement = Arrangement.spacedBy(if (isMaterial2) 0.dp else 10.dp)
    ) {
        // Complication Actions Editor Intent Card
        item {
            val customizedComplicationCount = remember(complicationConfigs) {
                complicationConfigs.values.count {
                    it.tapBehavior != ComplicationTriggerBehavior.DEFAULT ||
                        it.longPressBehavior != ComplicationTriggerBehavior.DEFAULT
                }
            }
            SettingsCard(
                shape = ExpressiveCardShapes.SingleCard,
                canPin = false,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(if (isMaterial2) RectangleShape else ExpressiveCardShapes.SingleCard)
                    .clickable {
                        ComplicationCommandRepository.init(context)
                        context.startActivity(Intent(context, ComplicationCommandsActivity::class.java))
                    }
                    .testTag("complication_commands_entry_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(com.example.ui.theme.settingsOptionIconBackground(colorScheme.primaryContainer)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.TouchApp,
                                contentDescription = "Complication Actions",
                                tint = com.example.ui.theme.settingsOptionIconTint(colorScheme.onPrimaryContainer),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        SettingsTitleDescription(
                            title = "Complication Actions",
                            description = if (customizedComplicationCount > 0) {
                                "$customizedComplicationCount customized • Single tap & long press commands"
                            } else {
                                "Edit single tap & long press menus or Standard/Root/Shizuku commands."
                            },
                            titleFontSize = 16.sp,
                            descriptionFontSize = 11.5.sp
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    ExpressiveFilledTonalButton(
                        onClick = {
                            ComplicationCommandRepository.init(context)
                            context.startActivity(Intent(context, ComplicationCommandsActivity::class.java))
                        },
                        restingCorner = 50.dp,
                        pressedCorner = 12.dp,
                        modifier = Modifier.testTag("btn_open_complication_commands")
                    ) {
                        Text("Edit", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.width(2.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Open Complication Actions",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // Custom QS Tiles Manager & Creator Card
        item {
            SettingsCard(
                shape = ExpressiveCardShapes.SingleCard,
                canPin = false,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("custom_qs_manager_card")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(com.example.ui.theme.settingsOptionIconBackground(colorScheme.primaryContainer)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = androidx.compose.material.icons.Icons.Default.Add,
                                    contentDescription = null,
                                    tint = com.example.ui.theme.settingsOptionIconTint(colorScheme.onPrimaryContainer),
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            SettingsTitleDescription(
                                title = "Custom QS Tiles Creator",
                                description = "Create custom QS tiles for apps, URLs, commands & action chains with 500+ icons.",
                                titleFontSize = 16.sp,
                                descriptionFontSize = 11.5.sp
                            )
                        }

                        ExpressiveButton(
                            onClick = { showCreateDialog = true },
                            restingCorner = 50.dp,
                            pressedCorner = 12.dp,
                            modifier = Modifier.testTag("btn_create_custom_qs_tile")
                        ) {
                            Text("+ Create Tile", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    if (customTileConfigs.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "CREATED CUSTOM TILES (${customTileConfigs.size})",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            color = colorScheme.primary
                        )

                        customTileConfigs.forEach { (id, cfg) ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    val iconVec = com.example.ui.tile.GoogleIconLibrary.findIconByName(cfg.iconName)
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(com.example.ui.theme.settingsOptionIconBackground(colorScheme.primary)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = iconVec,
                                            contentDescription = cfg.iconName,
                                            tint = com.example.ui.theme.settingsOptionIconTint(colorScheme.onPrimary),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }

                                    SettingsTitleDescription(
                                        title = cfg.labelOn.ifBlank { id },
                                        description = "${cfg.overrideType.displayName} • ${cfg.iconName}",
                                        titleFontSize = 13.5.sp,
                                        titleMaxLines = 1,
                                        titleOverflow = TextOverflow.Ellipsis,
                                        descriptionFontSize = 11.sp,
                                        descriptionMaxLines = 1,
                                        descriptionOverflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    ExpressiveIconButton(
                                        onClick = { editingConfig = cfg },
                                        modifier = Modifier.testTag("btn_edit_custom_tile_$id")
                                    ) {
                                        Icon(
                                            imageVector = androidx.compose.material.icons.Icons.Default.Edit,
                                            contentDescription = "Edit",
                                            tint = colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }

                                    ExpressiveIconButton(
                                        onClick = {
                                            TileCommandRepository.deleteCustomTile(context, tileRepo, id, coroutineScope)
                                            Toast.makeText(context, "Deleted custom tile", Toast.LENGTH_SHORT).show()
                                        },
                                        modifier = Modifier.testTag("btn_delete_custom_tile_$id")
                                    ) {
                                        Icon(
                                            imageVector = androidx.compose.material.icons.Icons.Default.Delete,
                                            contentDescription = "Delete",
                                            tint = colorScheme.error,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        item {
            SettingsCard(
                shape = ExpressiveCardShapes.SingleCard,
                canPin = false,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(com.example.ui.theme.settingsOptionIconBackground(colorScheme.primary)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Terminal,
                                contentDescription = "Tile Commands",
                                tint = com.example.ui.theme.settingsOptionIconTint(colorScheme.onPrimary),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        SettingsTitleDescription(
                            title = "Tile Commands Customization",
                            description = "Override default system toggles and third-party tile launches with custom shell commands, media keys, or direct broadcast intents.",
                            titleFontSize = 17.sp,
                            descriptionFontSize = 12.sp,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    when (activeMode) {
                        PrivilegeMode.STANDARD -> {
                            // Standard API mode requires no ADB or Root daemon
                        }
                        PrivilegeMode.SHIZUKU -> {
                            val shizukuStatus by privilegeEngine.shizukuStatus.collectAsStateWithLifecycle()
                            com.example.ui.onboarding.ShizukuPermissionRow(
                                statusState = shizukuStatus,
                                onRequestAccess = {
                                    val msg = privilegeEngine.requestShizukuPermission()
                                    privilegeEngine.refreshPermissions()
                                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                },
                                showBorder = false
                            )
                        }
                        PrivilegeMode.ROOT -> {
                            val isRootActive by privilegeEngine.isRootAvailable.collectAsStateWithLifecycle()
                            com.example.ui.onboarding.RootPermissionRow(
                                isRootGranted = isRootActive,
                                onRequestAccess = {
                                    val granted = privilegeEngine.requestRootPermission()
                                    privilegeEngine.refreshPermissions()
                                    val msg = if (granted) "Root access granted!" else "Root request failed. Please check root manager."
                                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                }
                            )
                        }
                    }
                }
            }
        }

        // Target Execution Engine Mode Selector Card
        item {
            SettingsCard(
                shape = ExpressiveCardShapes.SingleCard,
                canPin = false,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tile_cmd_engine_card")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "TARGET EXECUTION ENGINE",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.1.sp,
                            color = colorScheme.primary
                        )
                        Surface(
                            color = colorScheme.primaryContainer,
                            shape = if (isMaterial2) RoundedCornerShape(4.dp) else CircleShape
                        ) {
                            Text(
                                text = activeMode.title,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Text(
                        text = if (activeMode == PrivilegeMode.STANDARD)
                            "Standard option shows Intent action settings for launching system activities."
                        else
                            "${activeMode.title} option shows promptless shell commands for ON and OFF execution.",
                        fontSize = 12.sp,
                        style = SettingsTypographyDefaults.textStyle(12.sp),
                        color = colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val modes = PrivilegeMode.entries
                        modes.forEachIndexed { index, mode ->
                            val isSelected = activeMode == mode
                            val interactionSource = remember { MutableInteractionSource() }
                            val pressProgress = rememberExpressivePressProgress(interactionSource)
                            val shape = SegmentedButtonShapes.animateShape(
                                index = index,
                                count = modes.size,
                                isSelected = isSelected,
                                pressProgress = pressProgress,
                                innerCorner = 8.dp,
                                outerCorner = 24.dp,
                                pressedCorner = 12.dp
                            )
                            val containerColor by animateColorAsState(
                                targetValue = com.example.ui.theme.settingsChooserContainerColor(
                                    isSelected = isSelected,
                                    material3Selected = colorScheme.primary,
                                    material3Unselected = colorScheme.surfaceContainerHigh
                                ),
                                animationSpec = ExpressiveMotion.effectsFast(),
                                label = "tile_cmd_mode_bg"
                            )
                            val contentColor by animateColorAsState(
                                targetValue = com.example.ui.theme.settingsChooserContentColor(
                                    isSelected = isSelected,
                                    material3Selected = colorScheme.onPrimary,
                                    material3Unselected = colorScheme.onSurfaceVariant
                                ),
                                animationSpec = ExpressiveMotion.effectsFast(),
                                label = "tile_cmd_mode_fg"
                            )
                            val scale = lerp(1f, 0.93f, pressProgress).coerceIn(0.84f, 1.07f)

                            Button(
                                onClick = {
                                    privilegeEngine.setMode(mode)
                                },
                                shape = shape,
                                border = com.example.ui.theme.settingsChooserBorder(isSelected),
                                elevation = null,
                                interactionSource = interactionSource,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = containerColor,
                                    contentColor = contentColor
                                ),
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(38.dp)
                                    .graphicsLayer {
                                        scaleX = scale
                                        scaleY = scale
                                    }
                                    .testTag("tile_cmd_mode_btn_${mode.name.lowercase()}")
                            ) {
                                Text(
                                    text = mode.title,
                                    fontSize = 11.5.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
        }

        // Master Enable All Overrides Card
        item {
            SettingsCard(
                shape = ExpressiveCardShapes.SingleCard,
                canPin = false,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tile_cmd_enable_all_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(com.example.ui.theme.settingsOptionIconBackground(colorScheme.primaryContainer)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = com.example.ui.theme.settingsOptionIconTint(colorScheme.onPrimaryContainer),
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        SettingsTitleDescription(
                            title = "Enable All Tile Overrides",
                            description = if (areAllOverridesEnabled) "All tile overrides are active" else "Turn on custom command overrides for all tiles",
                            titleFontSize = 14.sp,
                            descriptionFontSize = 11.5.sp
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Switch(
                        checked = areAllOverridesEnabled,
                        onCheckedChange = { enable ->
                            val currentExecMode = when (activeMode) {
                                PrivilegeMode.ROOT -> CommandExecutionMode.ROOT
                                PrivilegeMode.SHIZUKU -> CommandExecutionMode.SHIZUKU
                                PrivilegeMode.STANDARD -> CommandExecutionMode.STANDARD
                            }
                            TileCommandRepository.setAllOverridesEnabled(context, enable, currentExecMode)
                        },
                        modifier = Modifier.testTag("tile_cmd_toggle_all_commands")
                    )
                }
            }
        }

        itemsIndexed(
            items = allDisplayTiles,
            key = { _, tile -> tile.id },
            contentType = { _, _ -> "tile_command_item" }
        ) { _, tile ->
            val config = configs[tile.id] ?: remember(tile.id) { TileCommandConfig(tileId = tile.id) }
            val onConfigChange = remember(tile.id, context) {
                { updatedConfig: TileCommandConfig ->
                    TileCommandRepository.saveConfig(context, updatedConfig)
                }
            }
            val onReset = remember(tile.id, tile.title, context) {
                {
                    TileCommandRepository.resetConfig(context, tile.id)
                    Toast.makeText(context, "Reset ${tile.title} to default commands", Toast.LENGTH_SHORT).show()
                }
            }
            val onTestCommand = remember(tile.id, context, privilegeEngine, coroutineScope) {
                { cmd: String, mode: CommandExecutionMode ->
                    coroutineScope.launch {
                        Toast.makeText(context, "Executing via ${mode.displayName}...", Toast.LENGTH_SHORT).show()
                        val ok = privilegeEngine.executeCommandWithMode(cmd, mode, null)
                        if (ok) {
                            Toast.makeText(context, "Command executed successfully!", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(context, "Command failed or permission missing", Toast.LENGTH_SHORT).show()
                        }
                    }
                    Unit
                }
            }
            TileCommandCardItem(
                tile = tile,
                config = config,
                shape = ExpressiveCardShapes.SingleCard,
                onConfigChange = onConfigChange,
                onReset = onReset,
                onTestCommand = onTestCommand
            )
        }
    }
}

@Composable
fun TileCommandCardItem(
    tile: TileInfo,
    config: TileCommandConfig,
    shape: androidx.compose.ui.graphics.Shape = ExpressiveCardShapes.SingleCard,
    onConfigChange: (TileCommandConfig) -> Unit,
    onReset: () -> Unit,
    onTestCommand: (String, CommandExecutionMode) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val isDark = com.example.ui.theme.LocalIsDarkTheme.current
    var isExpanded by remember { mutableStateOf(false) }
    val rotationAngle by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        label = "expand_rotation"
    )

    val innerContainerBg = com.example.ui.theme.getSettingsScreenBackgroundColor(isDark)

    SettingsCard(
        shape = shape,
        canPin = false,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("tile_cmd_card_${tile.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header Row: Icon, Title, Master Override Switch, Expand Chevron
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                        indication = null
                    ) { isExpanded = !isExpanded },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(
                                com.example.ui.theme.settingsOptionIconBackground(
                                    if (config.isOverrideEnabled) colorScheme.primary
                                    else colorScheme.surfaceContainerHigh
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = tile.icon,
                            contentDescription = tile.title,
                            tint = com.example.ui.theme.settingsOptionIconTint(
                                material3Tint = if (config.isOverrideEnabled) colorScheme.onPrimary
                                else colorScheme.onSurfaceVariant,
                                material2Tint = if (config.isOverrideEnabled) colorScheme.primary
                                else colorScheme.onSurfaceVariant
                            ),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    SettingsTitleDescription(
                        title = tile.title,
                        description = if (config.isOverrideEnabled) "Custom command enabled" else "Standard system action",
                        titleFontSize = 15.sp,
                        descriptionFontSize = 11.5.sp,
                        descriptionColor = if (config.isOverrideEnabled) colorScheme.primary else colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Switch(
                        checked = config.isOverrideEnabled,
                        onCheckedChange = { isChecked ->
                            onConfigChange(config.copy(isOverrideEnabled = isChecked))
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = colorScheme.onPrimary,
                            checkedTrackColor = colorScheme.primary,
                            uncheckedThumbColor = colorScheme.outline,
                            uncheckedTrackColor = colorScheme.surfaceContainerHighest
                        ),
                        modifier = Modifier.testTag("switch_override_${tile.id}")
                    )

                    val expandInteraction = remember { MutableInteractionSource() }
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .expressivePressScale(expandInteraction, pressedScale = 0.86f)
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = expandInteraction,
                                indication = null
                            ) { isExpanded = !isExpanded },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.ExpandMore,
                            contentDescription = if (isExpanded) "Collapse" else "Expand",
                            tint = colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .size(22.dp)
                                .rotate(rotationAngle)
                        )
                    }
                }
            }

            // Expandable Options Section
            AnimatedVisibility(visible = isExpanded) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Spacer(modifier = Modifier.height(2.dp))

                    // Inner Group of Toggles with Inner and Outer Corners
                    val isMaterial2Inner = com.example.ui.theme.LocalIsMaterial2Settings.current
                    val inputContainerBg = com.example.ui.theme.getSettingsInputContainerColor(isDark)
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(if (isMaterial2Inner) 0.dp else 3.dp)
                    ) {
                        // Close panel on press toggle (Top Card in Group)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(if (isMaterial2Inner) RectangleShape else ExpressiveCardShapes.TopCard)
                                .background(if (isMaterial2Inner) Color.Transparent else innerContainerBg)
                                .padding(horizontal = if (isMaterial2Inner) 0.dp else 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SettingsTitleDescription(
                                title = "Close panel on press",
                                description = "Dismisses the overlay after clicking this tile",
                                titleFontSize = 13.5.sp,
                                titleFontWeight = FontWeight.Medium,
                                descriptionFontSize = 11.sp,
                                modifier = Modifier.weight(1f)
                            )
                            Switch(
                                checked = config.closePanelOnPress,
                                onCheckedChange = { isChecked ->
                                    onConfigChange(config.copy(closePanelOnPress = isChecked))
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = colorScheme.onPrimary,
                                    checkedTrackColor = colorScheme.primary,
                                    uncheckedThumbColor = colorScheme.outline,
                                    uncheckedTrackColor = colorScheme.surfaceContainerHighest
                                ),
                                modifier = Modifier.testTag("switch_close_panel_${tile.id}")
                            )
                        }

                        // Force state change toggle (Center Card in Group)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(if (isMaterial2Inner) RectangleShape else ExpressiveCardShapes.CenterCard)
                                .background(if (isMaterial2Inner) Color.Transparent else innerContainerBg)
                                .padding(horizontal = if (isMaterial2Inner) 0.dp else 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SettingsTitleDescription(
                                title = "Force state change anyway",
                                description = "Instantly flips the visual state locally on tap",
                                titleFontSize = 13.5.sp,
                                titleFontWeight = FontWeight.Medium,
                                descriptionFontSize = 11.sp,
                                modifier = Modifier.weight(1f)
                            )
                            Switch(
                                checked = config.forceStateChangeAnyway,
                                onCheckedChange = { isChecked ->
                                    onConfigChange(config.copy(forceStateChangeAnyway = isChecked))
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = colorScheme.onPrimary,
                                    checkedTrackColor = colorScheme.primary,
                                    uncheckedThumbColor = colorScheme.outline,
                                    uncheckedTrackColor = colorScheme.surfaceContainerHighest
                                ),
                                modifier = Modifier.testTag("switch_force_state_${tile.id}")
                            )
                        }

                        // Block state changing toggle (Center Card in Group)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(if (isMaterial2Inner) RectangleShape else ExpressiveCardShapes.CenterCard)
                                .background(if (isMaterial2Inner) Color.Transparent else innerContainerBg)
                                .padding(horizontal = if (isMaterial2Inner) 0.dp else 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SettingsTitleDescription(
                                title = "Block state changing",
                                description = "Freezes the current state and ignores clicks",
                                titleFontSize = 13.5.sp,
                                titleFontWeight = FontWeight.Medium,
                                descriptionFontSize = 11.sp,
                                modifier = Modifier.weight(1f)
                            )
                            Switch(
                                checked = config.blockStateChanging,
                                onCheckedChange = { isChecked ->
                                    onConfigChange(config.copy(blockStateChanging = isChecked))
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = colorScheme.onPrimary,
                                    checkedTrackColor = colorScheme.primary,
                                    uncheckedThumbColor = colorScheme.outline,
                                    uncheckedTrackColor = colorScheme.surfaceContainerHighest
                                ),
                                modifier = Modifier.testTag("switch_block_state_${tile.id}")
                            )
                        }

                        // Always Active toggle (Bottom Card in Group)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(if (isMaterial2Inner) RectangleShape else ExpressiveCardShapes.BottomCard)
                                .background(if (isMaterial2Inner) Color.Transparent else innerContainerBg)
                                .padding(horizontal = if (isMaterial2Inner) 0.dp else 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SettingsTitleDescription(
                                title = "Always Active",
                                description = "Locks the tile state to ACTIVE permanently",
                                titleFontSize = 13.5.sp,
                                titleFontWeight = FontWeight.Medium,
                                descriptionFontSize = 11.sp,
                                modifier = Modifier.weight(1f)
                            )
                            Switch(
                                checked = config.alwaysActive,
                                onCheckedChange = { isChecked ->
                                    onConfigChange(config.copy(alwaysActive = isChecked))
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = colorScheme.onPrimary,
                                    checkedTrackColor = colorScheme.primary,
                                    uncheckedThumbColor = colorScheme.outline,
                                    uncheckedTrackColor = colorScheme.surfaceContainerHighest
                                ),
                                modifier = Modifier.testTag("switch_always_active_${tile.id}")
                            )
                        }
                    }

                    // Mode & Custom Commands Card Container
                    AnimatedVisibility(visible = config.isOverrideEnabled) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(if (isMaterial2Inner) RoundedCornerShape(4.dp) else ExpressiveCardShapes.SingleCard)
                                .background(if (isMaterial2Inner) Color.Transparent else innerContainerBg)
                                .padding(if (isMaterial2Inner) 0.dp else 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Execution Mode:",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colorScheme.onSurfaceVariant
                            )

                            // Execution Mode Selector (Standard API / Shizuku / Root)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                val allModes = CommandExecutionMode.entries
                                allModes.forEach { mode ->
                                    val isSelected = config.executionMode == mode
                                    val modeInteraction = remember { MutableInteractionSource() }
                                    val pressProgress = rememberExpressivePressProgress(modeInteraction)
                                    val modeShape = SegmentedButtonShapes.animateShape(
                                        item = mode,
                                        items = allModes,
                                        selectedItem = config.executionMode,
                                        pressProgress = pressProgress,
                                        pressedCorner = 10.dp
                                    )
                                    val modeBg by animateColorAsState(
                                        targetValue = com.example.ui.theme.settingsChooserContainerColor(
                                            isSelected = isSelected,
                                            material3Selected = colorScheme.primaryContainer,
                                            material3Unselected = inputContainerBg
                                        ),
                                        animationSpec = ExpressiveMotion.effectsFast(),
                                        label = "tile_exec_mode_bg"
                                    )
                                    val modeFg by animateColorAsState(
                                        targetValue = com.example.ui.theme.settingsChooserContentColor(
                                            isSelected = isSelected,
                                            material3Selected = colorScheme.onPrimaryContainer,
                                            material3Unselected = colorScheme.onSurfaceVariant
                                        ),
                                        animationSpec = ExpressiveMotion.effectsFast(),
                                        label = "tile_exec_mode_fg"
                                    )
                                    val scale = lerp(1f, 0.92f, pressProgress).coerceIn(0.84f, 1.07f)
                                    val m2Border = com.example.ui.theme.settingsChooserBorder(isSelected)
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .graphicsLayer {
                                                scaleX = scale
                                                scaleY = scale
                                            }
                                            .clip(modeShape)
                                            .background(modeBg)
                                            .then(
                                                if (m2Border != null) {
                                                    Modifier.border(
                                                        border = m2Border,
                                                        shape = modeShape
                                                    )
                                                } else {
                                                    Modifier
                                                }
                                            )
                                            .clickable(
                                                interactionSource = modeInteraction,
                                                indication = null
                                            ) {
                                                onConfigChange(config.copy(executionMode = mode))
                                            }
                                            .padding(vertical = 8.dp)
                                            .testTag("mode_${mode.id}_${tile.id}"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = mode.displayName,
                                            fontSize = 12.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                            color = modeFg
                                        )
                                    }
                                }
                            }

                            val fieldShape = RoundedCornerShape(if (isMaterial2Inner) 4.dp else 10.dp)
                            val fieldBorderMod = if (isMaterial2Inner) {
                                Modifier.border(1.dp, colorScheme.outlineVariant, fieldShape)
                            } else {
                                Modifier
                            }

                            // Mode-Dependent Dynamic Settings Fields
                            if (config.executionMode == CommandExecutionMode.STANDARD) {
                                Text(
                                    text = "SYSTEM API / INTENT ACTION SETTINGS",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.5.sp,
                                    color = colorScheme.tertiary
                                )

                                // Custom Intent / Action
                                TextField(
                                    value = config.customIntentAction,
                                    onValueChange = { onConfigChange(config.copy(customIntentAction = it)) },
                                    label = { Text("Custom Intent / Action", fontSize = 12.sp) },
                                    placeholder = { Text("e.g. android.settings.DISPLAY_SETTINGS or com.example.app/.MyActivity", fontSize = 11.5.sp) },
                                    singleLine = true,
                                    shape = fieldShape,
                                    colors = TextFieldDefaults.colors(
                                        focusedIndicatorColor = Color.Transparent,
                                        unfocusedIndicatorColor = Color.Transparent,
                                        disabledIndicatorColor = Color.Transparent,
                                        focusedContainerColor = inputContainerBg,
                                        unfocusedContainerColor = inputContainerBg,
                                        focusedLabelColor = colorScheme.primary,
                                        unfocusedLabelColor = colorScheme.onSurfaceVariant,
                                        focusedTextColor = colorScheme.onSurface,
                                        unfocusedTextColor = colorScheme.onSurface
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .then(fieldBorderMod)
                                        .testTag("field_intent_action_${tile.id}")
                                )

                                // Target Package Name
                                TextField(
                                    value = config.customIntentPackage,
                                    onValueChange = { onConfigChange(config.copy(customIntentPackage = it)) },
                                    label = { Text("Target Package Name", fontSize = 12.sp) },
                                    placeholder = { Text("e.g. com.android.settings", fontSize = 11.5.sp) },
                                    singleLine = true,
                                    shape = fieldShape,
                                    colors = TextFieldDefaults.colors(
                                        focusedIndicatorColor = Color.Transparent,
                                        unfocusedIndicatorColor = Color.Transparent,
                                        disabledIndicatorColor = Color.Transparent,
                                        focusedContainerColor = inputContainerBg,
                                        unfocusedContainerColor = inputContainerBg,
                                        focusedLabelColor = colorScheme.primary,
                                        unfocusedLabelColor = colorScheme.onSurfaceVariant,
                                        focusedTextColor = colorScheme.onSurface,
                                        unfocusedTextColor = colorScheme.onSurface
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .then(fieldBorderMod)
                                        .testTag("field_intent_package_${tile.id}")
                                )

                                // Activity / Service Component
                                TextField(
                                    value = config.customIntentComponent,
                                    onValueChange = { onConfigChange(config.copy(customIntentComponent = it)) },
                                    label = { Text("Activity / Service Component", fontSize = 12.sp) },
                                    placeholder = { Text("e.g. .DisplaySettings or com.example.app.MyService", fontSize = 11.5.sp) },
                                    singleLine = true,
                                    shape = fieldShape,
                                    colors = TextFieldDefaults.colors(
                                        focusedIndicatorColor = Color.Transparent,
                                        unfocusedIndicatorColor = Color.Transparent,
                                        disabledIndicatorColor = Color.Transparent,
                                        focusedContainerColor = inputContainerBg,
                                        unfocusedContainerColor = inputContainerBg,
                                        focusedLabelColor = colorScheme.primary,
                                        unfocusedLabelColor = colorScheme.onSurfaceVariant,
                                        focusedTextColor = colorScheme.onSurface,
                                        unfocusedTextColor = colorScheme.onSurface
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .then(fieldBorderMod)
                                        .testTag("field_intent_component_${tile.id}")
                                )

                                // Input validation warning
                                if (config.customIntentAction.isBlank() && config.customIntentPackage.isBlank() && config.customIntentComponent.isBlank()) {
                                    Text(
                                        text = "⚠️ Standard mode requires a valid Intent Action (e.g. android.settings.DISPLAY_SETTINGS) or Component string.",
                                        fontSize = 11.sp,
                                        color = colorScheme.error
                                    )
                                }
                            } else {
                                Text(
                                    text = "ADVANCED SHELL / API COMMAND SETTINGS",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.5.sp,
                                    color = colorScheme.tertiary
                                )

                                // Custom ON Command Text Field
                                TextField(
                                    value = config.commandOn,
                                    onValueChange = { onConfigChange(config.copy(commandOn = it)) },
                                    label = { Text("Custom ON Shell Command", fontSize = 12.sp) },
                                    placeholder = { Text("e.g. cmd statusbar expand-notifications or svc wifi enable", fontSize = 11.5.sp) },
                                    singleLine = true,
                                    shape = fieldShape,
                                    colors = TextFieldDefaults.colors(
                                        focusedIndicatorColor = Color.Transparent,
                                        unfocusedIndicatorColor = Color.Transparent,
                                        disabledIndicatorColor = Color.Transparent,
                                        focusedContainerColor = inputContainerBg,
                                        unfocusedContainerColor = inputContainerBg,
                                        focusedLabelColor = colorScheme.primary,
                                        unfocusedLabelColor = colorScheme.onSurfaceVariant,
                                        focusedTextColor = colorScheme.onSurface,
                                        unfocusedTextColor = colorScheme.onSurface
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .then(fieldBorderMod)
                                        .testTag("field_cmd_on_${tile.id}")
                                )

                                // Custom OFF Command Text Field
                                TextField(
                                    value = config.commandOff,
                                    onValueChange = { onConfigChange(config.copy(commandOff = it)) },
                                    label = { Text("Custom OFF Shell Command", fontSize = 12.sp) },
                                    placeholder = { Text("e.g. svc wifi disable", fontSize = 11.5.sp) },
                                    singleLine = true,
                                    shape = fieldShape,
                                    colors = TextFieldDefaults.colors(
                                        focusedIndicatorColor = Color.Transparent,
                                        unfocusedIndicatorColor = Color.Transparent,
                                        disabledIndicatorColor = Color.Transparent,
                                        focusedContainerColor = inputContainerBg,
                                        unfocusedContainerColor = inputContainerBg,
                                        focusedLabelColor = colorScheme.primary,
                                        unfocusedLabelColor = colorScheme.onSurfaceVariant,
                                        focusedTextColor = colorScheme.onSurface,
                                        unfocusedTextColor = colorScheme.onSurface
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .then(fieldBorderMod)
                                        .testTag("field_cmd_off_${tile.id}")
                                )

                                // Input validation warning
                                if (config.commandOn.isBlank() && config.commandOff.isBlank()) {
                                    Text(
                                        text = "⚠️ Shell mode requires a valid ON or OFF shell command (e.g. cmd statusbar ...).",
                                        fontSize = 11.sp,
                                        color = colorScheme.error
                                    )
                                }
                            }

                            // Test Action Buttons
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                ExpressiveFilledTonalButton(
                                    onClick = {
                                        if (config.executionMode == CommandExecutionMode.STANDARD) {
                                            if (config.customIntentAction.isNotBlank() || config.customIntentPackage.isNotBlank() || config.customIntentComponent.isNotBlank()) {
                                                onTestCommand(config.customIntentAction.ifBlank { config.customIntentComponent }, config.executionMode)
                                            }
                                        } else {
                                            if (config.commandOn.isNotBlank()) {
                                                onTestCommand(config.commandOn, config.executionMode)
                                            }
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("btn_test_on_${tile.id}"),
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = colorScheme.surfaceContainerHigh,
                                        contentColor = colorScheme.primary
                                    )
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PlayArrow,
                                        contentDescription = "Test Action",
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Test Action", fontSize = 11.5.sp)
                                }

                                if (config.executionMode != CommandExecutionMode.STANDARD) {
                                    ExpressiveFilledTonalButton(
                                        onClick = {
                                            if (config.commandOff.isNotBlank()) {
                                                onTestCommand(config.commandOff, config.executionMode)
                                            }
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("btn_test_off_${tile.id}"),
                                        colors = ButtonDefaults.filledTonalButtonColors(
                                            containerColor = colorScheme.surfaceContainerHigh,
                                            contentColor = colorScheme.primary
                                        )
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.PlayArrow,
                                            contentDescription = "Test OFF",
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Test OFF", fontSize = 11.5.sp)
                                    }
                                }

                                ExpressiveFilledTonalButton(
                                    onClick = onReset,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("btn_reset_${tile.id}"),
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = colorScheme.surfaceContainerHigh,
                                        contentColor = colorScheme.onSurfaceVariant
                                    )
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.RestartAlt,
                                        contentDescription = "Reset",
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Reset", fontSize = 11.5.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
