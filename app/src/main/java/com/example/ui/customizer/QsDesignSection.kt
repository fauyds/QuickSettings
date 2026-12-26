package com.example.ui.customizer

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import com.example.ui.theme.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import com.example.ui.theme.Slider
import androidx.compose.material3.SliderDefaults
import com.example.ui.theme.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.TextButton
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import com.example.data.PanelPreferences
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.text.style.TextAlign
import com.example.data.GlassBackdropMode
import com.example.data.HeaderClockCategory
import com.example.data.HeaderClockStyle
import com.example.data.HeaderDateCategory
import com.example.data.HeaderDateStyle
import com.example.data.RefractionStyle
import com.example.data.ProgressBarStyle
import com.example.data.QsPageIndicatorStyle
import com.example.data.QsSliderTarget
import com.example.data.TileShape
import com.example.data.ClearAllFabPosition
import com.example.data.ClearAllFabShape
import com.example.data.ClearAllFabIcon
import com.example.data.BatteryIndicatorStyle
import com.example.ui.overlay.HeaderClockDisplay
import com.example.ui.overlay.HeaderDateDisplay
import com.example.ui.overlay.isAndroid16FrostedGlassSupported
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.NotificationsOff
import com.example.ui.components.QsProgressSlider
import com.example.ui.overlay.QsPageIndicator
import com.example.ui.theme.ExpressiveButton
import com.example.ui.theme.ExpressiveCardShapes
import com.example.ui.theme.ExpressiveFilledTonalButton
import com.example.ui.theme.ExpressiveFilterChip
import com.example.ui.theme.ExpressiveIconButton
import com.example.ui.theme.ExpressiveMotion
import com.example.ui.theme.ExpressiveOutlinedButton
import com.example.ui.theme.ExpressiveSegmentedFilterChip
import com.example.ui.theme.ExpressiveTextButton
import com.example.ui.theme.LocalIsMaterial2Settings
import com.example.ui.theme.SegmentedButtonShapes
import com.example.ui.theme.MonetPrimary
import com.example.ui.theme.animateExpressiveFourCornerShape
import com.example.ui.theme.material2TabIndicator
import com.example.ui.theme.rememberExpressivePressProgress
import com.example.ui.theme.settingsChooserBorder
import com.example.ui.theme.settingsChooserContainerColor
import com.example.ui.theme.settingsChooserContentColor
import com.example.ui.theme.settingsChooserSubtitleColor
import com.example.ui.theme.settingsChooserTabContainerColor
import com.example.ui.theme.settingsChooserTabContentColor
import com.example.ui.theme.settingsChooserTitleColor
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.util.lerp

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BorderStyle
import androidx.compose.material.icons.filled.BrightnessMedium
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.CropFree
import androidx.compose.material.icons.filled.Gradient
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.RoundedCorner
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.Layers
import androidx.compose.ui.res.stringResource
import com.example.R
import com.example.data.ComplicationCommandRepository
import com.example.data.MediaNotificationStyle
import com.example.ui.theme.ExpressiveTheme
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Star
import com.example.ui.shape.QsShapeItem
import com.example.ui.shape.QsShapeManager
import com.example.ui.shape.insideShapeBorder
import kotlin.math.roundToInt

@Composable
fun QsDesignSection(
    modifier: Modifier = Modifier,
    subPage: QsDesignSubPage? = null
) {
    val context = LocalContext.current
    val qqsTileSizeValue by PanelPreferences.qqsTileSize.collectAsState()
    val qqsTileCount by PanelPreferences.qqsTileCount.collectAsState()
    val enableQqsComplicationsRow by PanelPreferences.enableQqsComplicationsRow.collectAsState()
    val qqs2x1ComplicationIds by PanelPreferences.qqs2x1ComplicationIds.collectAsState()
    val qqs2x1HorizontalLine by PanelPreferences.qqs2x1HorizontalLine.collectAsState()
    val qqs2x1PerimeterProgress by PanelPreferences.qqs2x1PerimeterProgress.collectAsState()
    val qqs2x1ActiveCornerDp by PanelPreferences.qqs2x1ActiveCornerDp.collectAsState()
    val qqs2x1InactiveCornerDp by PanelPreferences.qqs2x1InactiveCornerDp.collectAsState()
    val qqs2x1TileHeightDp by PanelPreferences.qqs2x1TileHeightDp.collectAsState()
    val currentEnabledTileShapeId by PanelPreferences.enabledTileShapeId.collectAsState()
    val currentDisabledTileShapeId by PanelPreferences.disabledTileShapeId.collectAsState()
    val tileOutlineEnabled by PanelPreferences.tileOutlineEnabled.collectAsState()
    val tileOutlineThicknessDp by PanelPreferences.tileOutlineThicknessDp.collectAsState()
    val complicationOutlineEnabled by PanelPreferences.complicationOutlineEnabled.collectAsState()
    val allShapes by QsShapeManager.allShapes.collectAsState()
    val pageIndicatorStyle by PanelPreferences.qsPageIndicatorStyle.collectAsState()
    val brightnessInQqs by PanelPreferences.brightnessInQqs.collectAsState()
    val showBrightnessGradient by PanelPreferences.showBrightnessGradient.collectAsState()
    val showBrightnessControlsBackground by PanelPreferences.showBrightnessControlsBackground.collectAsState()
    val showCustomHeaderImage by PanelPreferences.showCustomHeaderImage.collectAsState()
    val customHeaderImageUri by PanelPreferences.customHeaderImageUri.collectAsState()
    val customHeaderImageHeight by PanelPreferences.customHeaderImageHeight.collectAsState()
    val customHeaderImageOpacity by PanelPreferences.customHeaderImageOpacity.collectAsState()
    val showCustomHeaderMonetGradient by PanelPreferences.showCustomHeaderMonetGradient.collectAsState()
    val customHeaderMonetGradientHeight by PanelPreferences.customHeaderMonetGradientHeight.collectAsState()
    val showMonetSurfaceBackground by PanelPreferences.showMonetSurfaceBackground.collectAsState()
    val showQsTileGradient by PanelPreferences.showQsTileGradient.collectAsState()
    val panelGlobalCornerEnabled by PanelPreferences.panelGlobalCornerEnabled.collectAsState()
    val panelOuterCorner by PanelPreferences.panelOuterCorner.collectAsState()
    val panelInnerCorner by PanelPreferences.panelInnerCorner.collectAsState()
    val panelSidePadding by PanelPreferences.panelSidePadding.collectAsState()
    val removeNotificationSpacing by PanelPreferences.removeNotificationSpacing.collectAsState()
    val enablePanelTopRim by PanelPreferences.enablePanelTopRim.collectAsState()
    val enableTileTopRim by PanelPreferences.enableTileTopRim.collectAsState()
    val topRimAlpha by PanelPreferences.topRimAlpha.collectAsState()
    val topRimPercent = kotlin.math.round(topRimAlpha * 100f).toInt().coerceIn(5, 30)
    val enablePanelBottomAccentLine by PanelPreferences.enablePanelBottomAccentLine.collectAsState()
    val panelBottomAccentThickness by PanelPreferences.panelBottomAccentThickness.collectAsState()
    val panelBottomAccentLength by PanelPreferences.panelBottomAccentLength.collectAsState()
    val panelBottomAccentSideExt by PanelPreferences.panelBottomAccentSideExt.collectAsState()
    val panelBottomAccentAlpha by PanelPreferences.panelBottomAccentAlpha.collectAsState()
    val collapseExpandOptions by PanelPreferences.collapseExpandOptions.collectAsState()
    val useClearAllFab by PanelPreferences.useClearAllFab.collectAsState()
    val clearAllFabPosition by PanelPreferences.clearAllFabPosition.collectAsState()
    val clearAllFabShapeId by PanelPreferences.clearAllFabShapeId.collectAsState()
    val clearAllFabShape by PanelPreferences.clearAllFabShape.collectAsState()
    val clearAllFabIcon by PanelPreferences.clearAllFabIcon.collectAsState()
    val showMediaInNotifContainer by PanelPreferences.showMediaInNotificationContainer.collectAsState()
    val mediaNotificationStyle by PanelPreferences.mediaNotificationStyle.collectAsState()
    val currentPanelStyle by PanelPreferences.panelStyle.collectAsState()
    val isAndroidOreoStyle by PanelPreferences.isAndroidOreoStyle.collectAsState()
    val isAndroidMarshmallowStyle by PanelPreferences.isAndroidMarshmallowStyle.collectAsState()
    val isAndroidKitKatStyle by PanelPreferences.isAndroidKitKatStyle.collectAsState()
    val enableLegacyTileShapes by PanelPreferences.enableLegacyTileShapes.collectAsState()

    var tileShapesExpanded by rememberSaveable { mutableStateOf(false) }
    var complicationShapesExpanded by rememberSaveable { mutableStateOf(false) }
    var progressBarSliderExpanded by rememberSaveable { mutableStateOf(false) }
    var panelCornersExpanded by rememberSaveable { mutableStateOf(false) }
    var panelTopRimExpanded by rememberSaveable { mutableStateOf(false) }
    var panelBottomAccentExpanded by rememberSaveable { mutableStateOf(false) }
    var footerIconBgExpanded by rememberSaveable { mutableStateOf(false) }
    var frostedGlassExpanded by rememberSaveable { mutableStateOf(false) }
    var containerTransparencyExpanded by rememberSaveable { mutableStateOf(false) }
    var headerClockExpanded by rememberSaveable { mutableStateOf(false) }
    var headerDateExpanded by rememberSaveable { mutableStateOf(false) }
    var batteryIndicatorExpanded by rememberSaveable { mutableStateOf(false) }
    var indicatorIconsExpanded by rememberSaveable { mutableStateOf(false) }
    var headerStatusBgExpanded by rememberSaveable { mutableStateOf(false) }
    var pageIndicatorExpanded by rememberSaveable { mutableStateOf(false) }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                try {
                    val takeFlags = Intent.FLAG_GRANT_READ_URI_PERMISSION
                    context.contentResolver.takePersistableUriPermission(uri, takeFlags)
                } catch (_: Exception) {}

                val headerDir = java.io.File(context.filesDir, "header_images").apply { mkdirs() }
                val destFile = java.io.File(headerDir, "custom_header_image.jpg")
                context.contentResolver.openInputStream(uri)?.use { inputStream ->
                    java.io.FileOutputStream(destFile).use { outputStream ->
                        inputStream.copyTo(outputStream)
                    }
                }
                val localUriStr = Uri.fromFile(destFile).toString()
                PanelPreferences.setCustomHeaderImageUri(context, localUriStr)
                PanelPreferences.setShowCustomHeaderImage(context, true)
                Toast.makeText(context, "Header image selected!", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                PanelPreferences.setCustomHeaderImageUri(context, uri.toString())
                PanelPreferences.setShowCustomHeaderImage(context, true)
                Toast.makeText(context, "Header image selected!", Toast.LENGTH_SHORT).show()
            }
        }
    }

    var showImportDialog by remember { mutableStateOf(false) }
    var showComplicationImportDialog by remember { mutableStateOf(false) }
    var showFabImportDialog by remember { mutableStateOf(false) }

    val pinnedIds by PinnedCardsManager.getPinnedCardIds(CustomizeCategory.QS_DESIGN, context).collectAsState()
    val hiddenIds by PinnedCardsManager.getHiddenCardIds().collectAsState()
    val isUserHidden = { id: String -> HiddenFeatureCatalog.isCardHidden(id, hiddenIds) }

    // --- 1. TILE SHAPES & LAYOUT CARDS ---

    // 0. Quick Settings Style Selector Card
    val panelStyleCard = @Composable { shape: androidx.compose.ui.graphics.Shape ->
        PinnableCardWrapper("panel_style_card", CustomizeCategory.QS_DESIGN, "Quick Settings Panel Style") {
            SettingsCard(shape = shape) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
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
                                imageVector = Icons.Default.Apps,
                                contentDescription = null,
                                tint = com.example.ui.theme.settingsOptionIconTint(MaterialTheme.colorScheme.onPrimaryContainer),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        SettingsTitleDescription(
                            title = "Quick Settings Style",
                            description = "Select layout style: Modern, Android 8.0 Oreo, Android 6.0 Marshmallow, or Android 4.4 KitKat.",
                            descriptionFontSize = 12.sp
                        )
                    }

                    val allStyles = com.example.data.QsPanelStyle.entries
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        allStyles.forEach { style ->
                            val isSelected = (currentPanelStyle == style)
                            ExpressiveSegmentedFilterChip(
                                item = style,
                                items = allStyles,
                                selectedItem = currentPanelStyle,
                                onClick = { PanelPreferences.setPanelStyle(context, style) },
                                label = {
                                    Text(
                                        text = style.displayName,
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        style = TextStyle(
                                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                                            lineHeightStyle = LineHeightStyle(
                                                alignment = LineHeightStyle.Alignment.Center,
                                                trim = LineHeightStyle.Trim.Both
                                            )
                                        )
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = com.example.ui.theme.getSettingsScreenBackgroundColor(isSystemInDarkTheme()),
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    labelColor = MaterialTheme.colorScheme.onSurface
                                )
                            )
                        }
                    }

                    // Chips row ends here
                }
            }
        }
    }

    val androidOreoStyleCard = panelStyleCard

    // 1. QQS Icon Size Card
    val qqsIconSizeCard = @Composable { shape: androidx.compose.ui.graphics.Shape ->
        PinnableCardWrapper("qqs_icon_size_card", CustomizeCategory.QS_DESIGN, "QQS Icon Size") {
            SettingsCard(
                shape = shape
            ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, top = 36.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(SettingsTypographyDefaults.TitleDescriptionSpacing)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .offset(y = (-16).dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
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
                                    imageVector = Icons.Default.Tune,
                                    contentDescription = null,
                                    tint = com.example.ui.theme.settingsOptionIconTint(MaterialTheme.colorScheme.onPrimaryContainer),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Text(
                                text = "QQS Icon Size",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                lineHeight = SettingsTypographyDefaults.compactLineHeight(14.sp),
                                style = SettingsTypographyDefaults.CompactTextStyle,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = "$qqsTileSizeValue dp",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            lineHeight = SettingsTypographyDefaults.compactLineHeight(13.sp),
                            style = SettingsTypographyDefaults.CompactTextStyle,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Text(
                        text = "Adjust the size of the circular icons in the compact Quick Quick Settings (QQS) panel.",
                        fontSize = 12.sp,
                        lineHeight = SettingsTypographyDefaults.compactLineHeight(12.sp),
                        style = SettingsTypographyDefaults.CompactTextStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Slider(
                    value = qqsTileSizeValue.toFloat(),
                    onValueChange = { PanelPreferences.setQqsTileSize(context, it.toInt()) },
                    valueRange = 32f..64f,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("qqs_tile_size_slider"),
                    colors = SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.primary,
                        activeTrackColor = MaterialTheme.colorScheme.primary,
                        inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f)
                    )
                )
                }
            }
        }
    }

    // 2. QQS Icon Quantity Card
    val qqsIconQuantityCard = @Composable { shape: androidx.compose.ui.graphics.Shape ->
        PinnableCardWrapper("qqs_icon_quantity_card", CustomizeCategory.QS_DESIGN, "QQS Icon Quantity") {
            SettingsCard(
                shape = shape
            ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, top = 36.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(SettingsTypographyDefaults.TitleDescriptionSpacing)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .offset(y = (-16).dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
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
                                    imageVector = Icons.Default.Apps,
                                    contentDescription = null,
                                    tint = com.example.ui.theme.settingsOptionIconTint(MaterialTheme.colorScheme.onPrimaryContainer),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Text(
                                text = "QQS Icon Quantity",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                lineHeight = SettingsTypographyDefaults.compactLineHeight(14.sp),
                                style = SettingsTypographyDefaults.CompactTextStyle,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = "$qqsTileCount icons",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            lineHeight = SettingsTypographyDefaults.compactLineHeight(13.sp),
                            style = SettingsTypographyDefaults.CompactTextStyle,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Text(
                        text = "Set the number of quick toggle circular icons shown in the collapsed header row (from 2 to 6).",
                        fontSize = 12.sp,
                        lineHeight = SettingsTypographyDefaults.compactLineHeight(12.sp),
                        style = SettingsTypographyDefaults.CompactTextStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Slider(
                    value = qqsTileCount.toFloat(),
                    onValueChange = { PanelPreferences.setQqsTileCount(context, it.toInt()) },
                    valueRange = 2f..6f,
                    steps = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("qqs_tile_count_slider"),
                    colors = SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.primary,
                        activeTrackColor = MaterialTheme.colorScheme.primary,
                        inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f)
                    )
                )
            }
        }
    }
    }

    // 2.4b. Additional 2x1 Complications QQS Row Card
    val qqsComplicationsRowCard = @Composable { shape: androidx.compose.ui.graphics.Shape ->
        PinnableCardWrapper("qqs_complications_row_card", CustomizeCategory.QS_DESIGN, "QQS 2x1 Complications Row") {
            SettingsCard(
                shape = shape,
                modifier = Modifier.testTag("qqs_complications_row_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(com.example.ui.theme.settingsOptionIconBackground(MaterialTheme.colorScheme.primaryContainer)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ViewAgenda,
                                    contentDescription = null,
                                    tint = com.example.ui.theme.settingsOptionIconTint(MaterialTheme.colorScheme.onPrimaryContainer),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            SettingsTitleDescription(
                                title = "2x1 Complications Row",
                                description = "Show an additional QQS row with 2x1 live complication tiles beneath quick toggles.",
                                modifier = Modifier.weight(1f),
                                descriptionFontSize = 12.sp
                            )
                        }
                        Switch(
                            checked = enableQqsComplicationsRow,
                            onCheckedChange = { PanelPreferences.setEnableQqsComplicationsRow(context, it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                checkedTrackColor = MaterialTheme.colorScheme.primary,
                                uncheckedThumbColor = MaterialTheme.colorScheme.outline,
                                uncheckedTrackColor = MaterialTheme.colorScheme.surface
                            ),
                            modifier = Modifier.testTag("enable_qqs_complications_row_switch")
                        )
                    }

                    AnimatedVisibility(
                        visible = enableQqsComplicationsRow,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(ExpressiveTheme.colors.nestedElementSurface)
                                    .pinnableClickable { PanelPreferences.setQqs2x1HorizontalLine(context, !qqs2x1HorizontalLine) }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SettingsTitleDescription(
                                    title = "Horizontal Progress Line",
                                    description = "Replace the circular progress arc with a horizontal line in the 2x1 complication row.",
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 12.dp),
                                    titleFontSize = 13.sp,
                                    descriptionFontSize = 11.sp
                                )
                                Switch(
                                    checked = qqs2x1HorizontalLine,
                                    onCheckedChange = { PanelPreferences.setQqs2x1HorizontalLine(context, it) },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                        checkedTrackColor = MaterialTheme.colorScheme.primary,
                                        uncheckedThumbColor = MaterialTheme.colorScheme.outline,
                                        uncheckedTrackColor = MaterialTheme.colorScheme.surface
                                    ),
                                    modifier = Modifier.testTag("qqs_2x1_horizontal_line_switch")
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(ExpressiveTheme.colors.nestedElementSurface)
                                    .pinnableClickable { PanelPreferences.setQqs2x1PerimeterProgress(context, !qqs2x1PerimeterProgress) }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SettingsTitleDescription(
                                    title = "Progress Bar Around 2x1 Tiles",
                                    description = "Draw a progress bar tracing the outer perimeter of each 2x1 complication card.",
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 12.dp),
                                    titleFontSize = 13.sp,
                                    descriptionFontSize = 11.sp
                                )
                                Switch(
                                    checked = qqs2x1PerimeterProgress,
                                    onCheckedChange = { PanelPreferences.setQqs2x1PerimeterProgress(context, it) },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                        checkedTrackColor = MaterialTheme.colorScheme.primary,
                                        uncheckedThumbColor = MaterialTheme.colorScheme.outline,
                                        uncheckedTrackColor = MaterialTheme.colorScheme.surface
                                    ),
                                    modifier = Modifier.testTag("qqs_2x1_perimeter_progress_switch")
                                )
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(ExpressiveTheme.colors.nestedElementSurface)
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "2x1 Tile Height",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                                        )
                                        Text(
                                            text = "$qqs2x1TileHeightDp dp",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary,
                                            style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                                        )
                                    }
                                    Slider(
                                        value = qqs2x1TileHeightDp.toFloat(),
                                        onValueChange = {
                                            PanelPreferences.setQqs2x1TileHeightDp(context, kotlin.math.round(it).toInt())
                                        },
                                        valueRange = 40f..84f,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("qqs_2x1_tile_height_slider"),
                                        colors = SliderDefaults.colors(
                                            thumbColor = MaterialTheme.colorScheme.primary,
                                            activeTrackColor = MaterialTheme.colorScheme.primary,
                                            inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f)
                                        )
                                    )
                                }

                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Active 2x1 Corner Radius",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                                        )
                                        Text(
                                            text = "${kotlin.math.round(qqs2x1ActiveCornerDp).toInt()} dp",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary,
                                            style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                                        )
                                    }
                                    Slider(
                                        value = qqs2x1ActiveCornerDp,
                                        onValueChange = {
                                            PanelPreferences.setQqs2x1ActiveCornerDp(context, kotlin.math.round(it))
                                        },
                                        valueRange = 0f..40f,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("qqs_2x1_active_corner_slider"),
                                        colors = SliderDefaults.colors(
                                            thumbColor = MaterialTheme.colorScheme.primary,
                                            activeTrackColor = MaterialTheme.colorScheme.primary,
                                            inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f)
                                        )
                                    )
                                }

                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Inactive 2x1 Corner Radius",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                                        )
                                        Text(
                                            text = "${kotlin.math.round(qqs2x1InactiveCornerDp).toInt()} dp",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary,
                                            style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                                        )
                                    }
                                    Slider(
                                        value = qqs2x1InactiveCornerDp,
                                        onValueChange = {
                                            PanelPreferences.setQqs2x1InactiveCornerDp(context, kotlin.math.round(it))
                                        },
                                        valueRange = 0f..40f,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("qqs_2x1_inactive_corner_slider"),
                                        colors = SliderDefaults.colors(
                                            thumbColor = MaterialTheme.colorScheme.primary,
                                            activeTrackColor = MaterialTheme.colorScheme.primary,
                                            inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f)
                                        )
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "2x1 ROW COMPLICATIONS",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp,
                                    color = MaterialTheme.colorScheme.primary,
                                    style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                                )
                                Text(
                                    text = "${qqs2x1ComplicationIds.size} selected",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                                )
                            }
                            Text(
                                text = "Two 2x1 tiles appear side by side; selecting more scrolls horizontally in the same row.",
                                fontSize = 11.sp,
                                lineHeight = SettingsTypographyDefaults.compactLineHeight(11.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = SettingsTypographyDefaults.CompactTextStyle
                            )
                            @OptIn(ExperimentalLayoutApi::class)
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                ComplicationCommandRepository.knownComplications.forEach { def ->
                                    val isSelected = qqs2x1ComplicationIds.contains(def.id)
                                    val pillBg = if (isSelected) {
                                        ExpressiveTheme.colors.selectorSelected
                                    } else {
                                        ExpressiveTheme.colors.nestedElementSurface
                                    }
                                    val pillFg = if (isSelected) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                    Row(
                                        modifier = Modifier
                                            .heightIn(min = 38.dp)
                                            .clip(RoundedCornerShape(percent = 50))
                                            .background(pillBg)
                                            .clickable {
                                                PanelPreferences.toggleQqs2x1ComplicationId(context, def.id)
                                            }
                                            .padding(horizontal = 12.dp, vertical = 8.dp)
                                            .testTag("qqs_2x1_picker_${def.id}"),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = def.icon,
                                            contentDescription = def.title,
                                            tint = pillFg,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = def.title,
                                            fontSize = 12.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = pillFg,
                                            style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                                        )
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = "Selected",
                                                tint = pillFg,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // 2.5. Legacy Tile Background / Shape Support Card
    val legacyTileShapesSupportCard = @Composable { shape: androidx.compose.ui.graphics.Shape ->
        PinnableCardWrapper("legacy_tile_shapes_support_card", CustomizeCategory.QS_DESIGN, "QS Tile Background Support") {
            SettingsCard(
                shape = shape,
                modifier = Modifier.testTag("legacy_tile_shapes_support_card")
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
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(com.example.ui.theme.settingsOptionIconBackground(MaterialTheme.colorScheme.primaryContainer)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Layers,
                                contentDescription = null,
                                tint = com.example.ui.theme.settingsOptionIconTint(MaterialTheme.colorScheme.onPrimaryContainer),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        SettingsTitleDescription(
                            title = "QS Tile Background Support",
                            description = "Enable tile shapes & backgrounds for Android 8, Android 6, and Android 4.4.4 styles.",
                            modifier = Modifier.weight(1f),
                            descriptionFontSize = 12.sp
                        )
                    }
                    Switch(
                        checked = enableLegacyTileShapes,
                        onCheckedChange = { PanelPreferences.setEnableLegacyTileShapes(context, it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                            checkedTrackColor = MaterialTheme.colorScheme.primary,
                            uncheckedThumbColor = MaterialTheme.colorScheme.outline,
                            uncheckedTrackColor = MaterialTheme.colorScheme.surface
                        ),
                        modifier = Modifier.testTag("legacy_tile_shapes_support_toggle")
                    )
                }
            }
        }
    }

    // 3. Tile Shape Customization (XML Paths)
    val tileShapeSelectionCard = @Composable { shape: androidx.compose.ui.graphics.Shape ->
        PinnableCardWrapper("tile_shape_selection_card", CustomizeCategory.QS_DESIGN, "Tile Shape Customization") {
            SettingsCard(
                shape = shape,
                modifier = Modifier.testTag("tile_shape_selection_card")
            ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .then(
                                if (collapseExpandOptions) Modifier.pinnableClickable { tileShapesExpanded = !tileShapesExpanded } else Modifier
                            )
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(com.example.ui.theme.settingsOptionIconBackground(MaterialTheme.colorScheme.primaryContainer)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Palette,
                                contentDescription = null,
                                tint = com.example.ui.theme.settingsOptionIconTint(MaterialTheme.colorScheme.onPrimaryContainer),
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        SettingsTitleDescription(
                            title = "Tile Shapes (XML Paths)",
                            description = "All QS shapes are rendered via vector XML drawable paths. You can paste path data, XML, or import files.",
                            titleFontSize = 15.sp,
                            descriptionFontSize = 12.sp
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        ExpressiveIconButton(
                            onClick = { showImportDialog = true },
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(com.example.ui.theme.getSettingsScreenBackgroundColor(isSystemInDarkTheme()))
                                .testTag("import_xml_shape_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Add Shape",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (collapseExpandOptions) {
                            val chevronRotation by animateFloatAsState(
                                targetValue = if (tileShapesExpanded) 180f else 0f,
                                animationSpec = ExpressiveMotion.spatialFast(),
                                label = "tile_shapes_chevron"
                            )
                            ExpressiveIconButton(
                                onClick = { tileShapesExpanded = !tileShapesExpanded },
                                modifier = Modifier.size(36.dp).testTag("toggle_expand_tile_shapes")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ExpandMore,
                                    contentDescription = if (tileShapesExpanded) "Collapse" else "Expand",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.graphicsLayer { rotationZ = chevronRotation }
                                )
                            }
                        }
                    }
                }

                AnimatedVisibility(
                    visible = !collapseExpandOptions || tileShapesExpanded,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                        // Enabled Tile Shape
                        ShapeSelectorRow(
                            title = "Enabled Tile Shape",
                            description = "Choose the shape when a tile is active/ON",
                            currentShapeId = currentEnabledTileShapeId,
                            onSelectShape = { PanelPreferences.setEnabledTileShapeId(context, it) },
                            allShapes = allShapes,
                            testTagPrefix = "enabled_tile_shape"
                        )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                // Disabled Tile Shape
                ShapeSelectorRow(
                    title = "Disabled Tile Shape",
                    description = "Choose the shape when a tile is inactive/OFF",
                    currentShapeId = currentDisabledTileShapeId,
                    onSelectShape = { PanelPreferences.setDisabledTileShapeId(context, it) },
                    allShapes = allShapes,
                    testTagPrefix = "disabled_tile_shape"
                )

                // Custom Imported Shapes Management
                val customShapes = allShapes.filter { it.isCustom }
                if (customShapes.isNotEmpty()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Imported Custom Shapes (${customShapes.size})",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false)),
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        customShapes.forEach { customShape ->
                            val customComposeShape = remember(customShape.id) {
                                QsShapeManager.getComposeShape(customShape.id)
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                        RoundedCornerShape(8.dp)
                                    )
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(customComposeShape)
                                            .background(MaterialTheme.colorScheme.primary)
                                    )
                                    SettingsTitleDescription(
                                        title = customShape.label,
                                        description = "Viewport: ${customShape.viewportWidth.toInt()}x${customShape.viewportHeight.toInt()}",
                                        titleFontSize = 13.sp,
                                        titleFontWeight = FontWeight.Medium,
                                        descriptionFontSize = 11.sp
                                    )
                                }

                                ExpressiveIconButton(
                                    onClick = {
                                        QsShapeManager.deleteImportedShape(context, customShape.id)
                                        if (currentEnabledTileShapeId == customShape.id) {
                                            PanelPreferences.setEnabledTileShapeId(context, "circle")
                                        }
                                        if (currentDisabledTileShapeId == customShape.id) {
                                            PanelPreferences.setDisabledTileShapeId(context, "circle")
                                        }
                                        Toast.makeText(context, "Removed shape \"${customShape.label}\"", Toast.LENGTH_SHORT).show()
                                    },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Delete custom shape",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                    }
                }
            }
        }
    }
    }
    }

    // 3b. Complication Tile Shape Customization (XML Paths — Complications Only)
    val complicationTileShapeSelectionCard = @Composable { shape: androidx.compose.ui.graphics.Shape ->
        val currentComplicationShapeId by PanelPreferences.complicationTileShapeId.collectAsState()
        val currentInactiveComplicationShapeId by PanelPreferences.inactiveComplicationTileShapeId.collectAsState()
        PinnableCardWrapper("complication_tile_shape_selection_card", CustomizeCategory.QS_DESIGN, "Complication Shapes (XML Paths)") {
            SettingsCard(
                shape = shape,
                modifier = Modifier.testTag("complication_tile_shape_selection_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .then(
                                    if (collapseExpandOptions) Modifier.pinnableClickable { complicationShapesExpanded = !complicationShapesExpanded } else Modifier
                                )
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(com.example.ui.theme.settingsOptionIconBackground(MaterialTheme.colorScheme.primaryContainer)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Star,
                                    contentDescription = null,
                                    tint = com.example.ui.theme.settingsOptionIconTint(MaterialTheme.colorScheme.onPrimaryContainer),
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            SettingsTitleDescription(
                                title = "Complication Shapes (XML Paths)",
                                description = "Active and inactive complication tile shapes rendered via vector XML paths.",
                                titleFontSize = 15.sp,
                                descriptionFontSize = 12.sp
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            ExpressiveIconButton(
                                onClick = { showComplicationImportDialog = true },
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(com.example.ui.theme.getSettingsScreenBackgroundColor(isSystemInDarkTheme()))
                                    .testTag("import_complication_xml_shape_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "Add Complication Shape",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            if (collapseExpandOptions) {
                                val compChevronRotation by animateFloatAsState(
                                    targetValue = if (complicationShapesExpanded) 180f else 0f,
                                    animationSpec = ExpressiveMotion.spatialFast(),
                                    label = "comp_shapes_chevron"
                                )
                                ExpressiveIconButton(
                                    onClick = { complicationShapesExpanded = !complicationShapesExpanded },
                                    modifier = Modifier.size(36.dp).testTag("toggle_expand_complication_tile_shapes")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ExpandMore,
                                        contentDescription = if (complicationShapesExpanded) "Collapse" else "Expand",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.graphicsLayer { rotationZ = compChevronRotation }
                                    )
                                }
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = !collapseExpandOptions || complicationShapesExpanded,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                            // Active Complication Tile Shape
                            ShapeSelectorRow(
                                title = "Complication Tile Shape",
                                description = "Choose the shape when a complication is active/ON",
                                currentShapeId = currentComplicationShapeId,
                                onSelectShape = { PanelPreferences.setComplicationTileShapeId(context, it) },
                                allShapes = allShapes,
                                testTagPrefix = "complication_tile_shape"
                            )

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                            // Inactive Complication Shape
                            ShapeSelectorRow(
                                title = "Inactive Complication Shape",
                                description = "Choose the shape when a complication is inactive/OFF",
                                currentShapeId = currentInactiveComplicationShapeId,
                                onSelectShape = { PanelPreferences.setInactiveComplicationTileShapeId(context, it) },
                                allShapes = allShapes,
                                testTagPrefix = "inactive_complication_tile_shape"
                            )

                            val customShapes = allShapes.filter { it.isCustom }
                            if (customShapes.isNotEmpty()) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = "Imported Custom Shapes (${customShapes.size})",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false)),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )

                                    customShapes.forEach { customShape ->
                                        val customComposeShape = remember(customShape.id) {
                                            QsShapeManager.getComposeShape(customShape.id)
                                        }
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(
                                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                                    RoundedCornerShape(8.dp)
                                                )
                                                .padding(horizontal = 12.dp, vertical = 8.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(24.dp)
                                                        .clip(customComposeShape)
                                                        .background(MaterialTheme.colorScheme.primary)
                                                )
                                                SettingsTitleDescription(
                                                    title = customShape.label,
                                                    description = "Viewport: ${customShape.viewportWidth.toInt()}x${customShape.viewportHeight.toInt()}",
                                                    titleFontSize = 13.sp,
                                                    titleFontWeight = FontWeight.Medium,
                                                    descriptionFontSize = 11.sp
                                                )
                                            }

                                            ExpressiveIconButton(
                                                onClick = {
                                                    QsShapeManager.deleteImportedShape(context, customShape.id)
                                                    if (currentComplicationShapeId == customShape.id) {
                                                        PanelPreferences.setComplicationTileShapeId(context, "circle")
                                                    }
                                                    if (currentInactiveComplicationShapeId == customShape.id) {
                                                        PanelPreferences.setInactiveComplicationTileShapeId(context, "circle")
                                                    }
                                                    Toast.makeText(context, "Removed shape \"${customShape.label}\"", Toast.LENGTH_SHORT).show()
                                                },
                                                modifier = Modifier.size(32.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Delete,
                                                    contentDescription = "Delete custom shape",
                                                    tint = MaterialTheme.colorScheme.error,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // 3.5. Complication Arc Thickness Card
    val complicationArcThicknessCard = @Composable { shape: androidx.compose.ui.graphics.Shape ->
        val complicationArcThicknessDp by PanelPreferences.complicationArcThicknessDp.collectAsState()
        val formattedThickness = remember(complicationArcThicknessDp) {
            String.format(java.util.Locale.US, "%.1f dp", complicationArcThicknessDp)
        }
        PinnableCardWrapper("complication_arc_thickness_card", CustomizeCategory.QS_DESIGN, "Complication Arc Thickness") {
            SettingsCard(
                shape = shape,
                modifier = Modifier.testTag("complication_arc_thickness_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 20.dp, top = 36.dp, bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(SettingsTypographyDefaults.TitleDescriptionSpacing)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .offset(y = (-16).dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                val badgeArcColor = com.example.ui.theme.settingsOptionIconTint(MaterialTheme.colorScheme.onPrimaryContainer)
                                val badgeTrackColor = badgeArcColor.copy(alpha = 0.22f)
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(com.example.ui.theme.settingsOptionIconBackground(MaterialTheme.colorScheme.primaryContainer)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Canvas(modifier = Modifier.size(22.dp)) {
                                        val strokePx = (complicationArcThicknessDp * 0.65f).coerceIn(1f, 5.5f).dp.toPx()
                                        val inset = strokePx / 2f
                                        val arcSize = androidx.compose.ui.geometry.Size(
                                            width = size.width - inset * 2f,
                                            height = size.height - inset * 2f
                                        )
                                        val topLeft = Offset(inset, inset)
                                        drawArc(
                                            color = badgeTrackColor,
                                            startAngle = 0f,
                                            sweepAngle = 360f,
                                            useCenter = false,
                                            topLeft = topLeft,
                                            size = arcSize,
                                            style = Stroke(width = strokePx, cap = StrokeCap.Round)
                                        )
                                        drawArc(
                                            color = badgeArcColor,
                                            startAngle = -90f,
                                            sweepAngle = 250f,
                                            useCenter = false,
                                            topLeft = topLeft,
                                            size = arcSize,
                                            style = Stroke(width = strokePx, cap = StrokeCap.Round)
                                        )
                                    }
                                }
                                Text(
                                    text = "Complication Arc Thickness",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    lineHeight = SettingsTypographyDefaults.compactLineHeight(14.sp),
                                    style = SettingsTypographyDefaults.CompactTextStyle,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Text(
                                text = formattedThickness,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                lineHeight = SettingsTypographyDefaults.compactLineHeight(13.sp),
                                style = SettingsTypographyDefaults.CompactTextStyle,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Text(
                            text = "Adjust the stroke width of progress rings on complication tiles.",
                            fontSize = 12.sp,
                            lineHeight = SettingsTypographyDefaults.compactLineHeight(12.sp),
                            style = SettingsTypographyDefaults.CompactTextStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Slider(
                        value = complicationArcThicknessDp,
                        onValueChange = { PanelPreferences.setComplicationArcThicknessDp(context, it) },
                        valueRange = 1.0f..8.0f,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("complication_arc_thickness_slider"),
                        colors = SliderDefaults.colors(
                            thumbColor = MaterialTheme.colorScheme.primary,
                            activeTrackColor = MaterialTheme.colorScheme.primary,
                            inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f)
                        )
                    )
                }
            }
        }
    }

    // 4. Tile Outline Card (Basic Tiles Only)
    val tileOutlineCard = @Composable { shape: androidx.compose.ui.graphics.Shape ->
        val formattedThickness = remember(tileOutlineThicknessDp) {
            String.format(java.util.Locale.US, "%.1f dp", tileOutlineThicknessDp)
        }
        PinnableCardWrapper("tile_outline_card", CustomizeCategory.QS_DESIGN, "Tile Outline") {
            SettingsCard(
                shape = shape,
                modifier = Modifier.testTag("tile_outline_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(com.example.ui.theme.settingsOptionIconBackground(MaterialTheme.colorScheme.primaryContainer)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CropFree,
                                    contentDescription = null,
                                    tint = com.example.ui.theme.settingsOptionIconTint(MaterialTheme.colorScheme.onPrimaryContainer),
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            SettingsTitleDescription(
                                title = "Tile Outline",
                                description = "Enable a stroke outline on Quick Settings tiles with the inner background hidden.",
                                modifier = Modifier.weight(1f),
                                descriptionFontSize = 12.sp
                            )
                        }

                        Switch(
                            checked = tileOutlineEnabled,
                            onCheckedChange = { PanelPreferences.setTileOutlineEnabled(context, it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                checkedTrackColor = MaterialTheme.colorScheme.primary,
                                uncheckedThumbColor = MaterialTheme.colorScheme.outline,
                                uncheckedTrackColor = MaterialTheme.colorScheme.surface
                            ),
                            modifier = Modifier.testTag("tile_outline_toggle")
                        )
                    }

                    AnimatedVisibility(
                        visible = tileOutlineEnabled,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        val enabledComposeShape = remember(currentEnabledTileShapeId) {
                            QsShapeManager.getComposeShape(currentEnabledTileShapeId)
                        }
                        val disabledComposeShape = remember(currentDisabledTileShapeId) {
                            QsShapeManager.getComposeShape(currentDisabledTileShapeId)
                        }
                        val isDark = isSystemInDarkTheme()

                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Outline Thickness",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false)),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = formattedThickness,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false)),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Slider(
                                    value = tileOutlineThicknessDp,
                                    onValueChange = { PanelPreferences.setTileOutlineThicknessDp(context, it) },
                                    valueRange = 0.5f..6.0f,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("tile_outline_thickness_slider"),
                                    colors = SliderDefaults.colors(
                                        thumbColor = MaterialTheme.colorScheme.primary,
                                        activeTrackColor = MaterialTheme.colorScheme.primary,
                                        inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f)
                                    )
                                )
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                        RoundedCornerShape(12.dp)
                                    )
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Active Tile Preview
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(52.dp)
                                            .clip(enabledComposeShape)
                                            .background(Color.Transparent)
                                            .insideShapeBorder(
                                                tileOutlineThicknessDp.dp,
                                                MaterialTheme.colorScheme.primary,
                                                enabledComposeShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Wifi,
                                            contentDescription = "Active Tile Preview",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                    Text(
                                        text = "Active ($formattedThickness)",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }

                                // Inactive Tile Preview
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    val inactiveOutline = if (isDark) Color(0xFF262B30) else Color.White
                                    val inactiveIconTint = if (isDark) Color.White.copy(alpha = 0.85f) else Color(0xFF1E293B)
                                    Box(
                                        modifier = Modifier
                                            .size(52.dp)
                                            .clip(disabledComposeShape)
                                            .background(Color.Transparent)
                                            .insideShapeBorder(
                                                tileOutlineThicknessDp.dp,
                                                inactiveOutline,
                                                disabledComposeShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Wifi,
                                            contentDescription = "Inactive Tile Preview",
                                            tint = inactiveIconTint,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                    Text(
                                        text = "Inactive ($formattedThickness)",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // 4b. Complication Outline Card (Complications Only)
    val complicationOutlineCard = @Composable { shape: androidx.compose.ui.graphics.Shape ->
        val complicationShapeId by PanelPreferences.complicationTileShapeId.collectAsState()
        val formattedThickness = remember(tileOutlineThicknessDp) {
            String.format(java.util.Locale.US, "%.1f dp", tileOutlineThicknessDp)
        }
        PinnableCardWrapper("complication_outline_card", CustomizeCategory.QS_DESIGN, "Complication Outline") {
            SettingsCard(
                shape = shape,
                modifier = Modifier.testTag("complication_outline_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(com.example.ui.theme.settingsOptionIconBackground(MaterialTheme.colorScheme.secondaryContainer)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Speed,
                                    contentDescription = null,
                                    tint = com.example.ui.theme.settingsOptionIconTint(MaterialTheme.colorScheme.onSecondaryContainer),
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            SettingsTitleDescription(
                                title = "Complication Outline",
                                description = "Show an inside stroke outline instead of a filled background on complications.",
                                modifier = Modifier.weight(1f),
                                descriptionFontSize = 12.sp
                            )
                        }

                        Switch(
                            checked = complicationOutlineEnabled,
                            onCheckedChange = { PanelPreferences.setComplicationOutlineEnabled(context, it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                checkedTrackColor = MaterialTheme.colorScheme.primary,
                                uncheckedThumbColor = MaterialTheme.colorScheme.outline,
                                uncheckedTrackColor = MaterialTheme.colorScheme.surface
                            ),
                            modifier = Modifier.testTag("complication_outline_toggle")
                        )
                    }

                    AnimatedVisibility(
                        visible = complicationOutlineEnabled,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        val complicationComposeShape = remember(complicationShapeId) {
                            QsShapeManager.getComposeShape(complicationShapeId)
                        }
                        val previewPrimary = MaterialTheme.colorScheme.primary
                        val previewTrack = previewPrimary.copy(alpha = 0.22f)

                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Outline Thickness",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false)),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = formattedThickness,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false)),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Slider(
                                    value = tileOutlineThicknessDp,
                                    onValueChange = { PanelPreferences.setTileOutlineThicknessDp(context, it) },
                                    valueRange = 0.5f..6.0f,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("complication_outline_thickness_slider"),
                                    colors = SliderDefaults.colors(
                                        thumbColor = MaterialTheme.colorScheme.primary,
                                        activeTrackColor = MaterialTheme.colorScheme.primary,
                                        inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f)
                                    )
                                )
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                        RoundedCornerShape(12.dp)
                                    )
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(52.dp)
                                            .clip(complicationComposeShape)
                                            .background(Color.Transparent)
                                            .insideShapeBorder(
                                                tileOutlineThicknessDp.dp,
                                                previewPrimary,
                                                complicationComposeShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Canvas(modifier = Modifier.fillMaxSize()) {
                                            val insetFromOutline = tileOutlineThicknessDp.dp.toPx() + 1.5.dp.toPx()
                                            val arcStrokePx = 3.dp.toPx()
                                            val totalInset = insetFromOutline + arcStrokePx / 2f
                                            val arcSide = (minOf(size.width, size.height) - totalInset * 2f).coerceAtLeast(4f)
                                            val topLeft = Offset((size.width - arcSide) / 2f, (size.height - arcSide) / 2f)
                                            val arcSize = androidx.compose.ui.geometry.Size(arcSide, arcSide)
                                            drawArc(
                                                color = previewTrack,
                                                startAngle = 0f,
                                                sweepAngle = 360f,
                                                useCenter = false,
                                                topLeft = topLeft,
                                                size = arcSize,
                                                style = Stroke(width = arcStrokePx, cap = StrokeCap.Round)
                                            )
                                            drawArc(
                                                color = previewPrimary,
                                                startAngle = -90f,
                                                sweepAngle = 240f,
                                                useCenter = false,
                                                topLeft = topLeft,
                                                size = arcSize,
                                                style = Stroke(width = arcStrokePx, cap = StrokeCap.Round)
                                            )
                                        }
                                        Icon(
                                            imageVector = Icons.Default.Speed,
                                            contentDescription = "Complication Outline Preview",
                                            tint = previewPrimary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Text(
                                        text = "Complication ($formattedThickness)",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = previewPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // 5b. QS Tile Press Animation Card
    val qsTilePressAnimationCard = @Composable { shape: androidx.compose.ui.graphics.Shape ->
        QsTilePressAnimationCard(shape = shape, collapseExpandOptions = collapseExpandOptions)
    }

    // 5c. QS Tile Ripple Effect Chooser Card
    val qsTileRippleEffectCard = @Composable { shape: androidx.compose.ui.graphics.Shape ->
        QsTileRippleEffectCard(shape = shape, collapseExpandOptions = collapseExpandOptions)
    }

    // 5d. Notification Expand/Collapse Style Chooser Card
    val notificationExpandStyleCard = @Composable { shape: androidx.compose.ui.graphics.Shape ->
        NotificationExpandStyleCard(shape = shape, collapseExpandOptions = collapseExpandOptions)
    }

    // 5e. Notification Quick Response Buttons Style Chooser Card
    val notificationQuickActionStyleCard = @Composable { shape: androidx.compose.ui.graphics.Shape ->
        NotificationQuickActionStyleCard(shape = shape, collapseExpandOptions = collapseExpandOptions)
    }

    // 5. QS Tile Diagonal Gradient Card
    val qsTileGradientCard = @Composable { shape: androidx.compose.ui.graphics.Shape ->
        PinnableCardWrapper("qs_tile_gradient_card", CustomizeCategory.QS_DESIGN, "Tile Gradient") {
            SettingsCard(
                shape = shape,
                modifier = Modifier.testTag("qs_tile_gradient_card")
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
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(com.example.ui.theme.settingsOptionIconBackground(MaterialTheme.colorScheme.primaryContainer)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Gradient,
                            contentDescription = null,
                            tint = com.example.ui.theme.settingsOptionIconTint(MaterialTheme.colorScheme.onPrimaryContainer),
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    SettingsTitleDescription(
                        title = "QS Tile Diagonal Gradient",
                        description = "Enable a smooth diagonal gradient from Primary to Tertiary Monet accent color across active tiles.",
                        modifier = Modifier.weight(1f),
                        descriptionFontSize = 12.sp
                    )
                }

                Switch(
                    checked = showQsTileGradient,
                    onCheckedChange = { PanelPreferences.setShowQsTileGradient(context, it) },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                        checkedTrackColor = MaterialTheme.colorScheme.primary,
                        uncheckedThumbColor = MaterialTheme.colorScheme.outline,
                        uncheckedTrackColor = MaterialTheme.colorScheme.surface
                    ),
                    modifier = Modifier.testTag("qs_tile_gradient_toggle")
                )
            }
        }
    }
    }

    // --- 2. HEADER & BACKGROUNDS CARDS ---

    // Custom Header Image Banner Card
    val customHeaderImageCard = @Composable { shape: androidx.compose.ui.graphics.Shape ->
        PinnableCardWrapper("custom_header_image_card", CustomizeCategory.QS_DESIGN, "Custom Header Image") {
            SettingsCard(
                shape = shape,
                modifier = Modifier.testTag("custom_header_image_card")
            ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(com.example.ui.theme.settingsOptionIconBackground(MaterialTheme.colorScheme.primaryContainer)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Image,
                                contentDescription = null,
                                tint = com.example.ui.theme.settingsOptionIconTint(MaterialTheme.colorScheme.onPrimaryContainer),
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        SettingsTitleDescription(
                            title = "Custom Header Image Card",
                            description = "Display a custom image banner card at the top of the Quick Settings panel.",
                            modifier = Modifier.weight(1f),
                            descriptionFontSize = 12.sp
                        )
                    }

                    Switch(
                        checked = showCustomHeaderImage,
                        onCheckedChange = { PanelPreferences.setShowCustomHeaderImage(context, it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                            checkedTrackColor = MaterialTheme.colorScheme.primary,
                            uncheckedThumbColor = MaterialTheme.colorScheme.outline,
                            uncheckedTrackColor = MaterialTheme.colorScheme.surface
                        ),
                        modifier = Modifier.testTag("custom_header_image_toggle")
                    )
                }

                AnimatedVisibility(
                    visible = showCustomHeaderImage,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ExpressiveOutlinedButton(
                                onClick = {
                                    imagePickerLauncher.launch("image/*")
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.UploadFile,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (customHeaderImageUri.isBlank()) "Select Image" else "Change Image")
                            }

                            if (customHeaderImageUri.isNotBlank()) {
                                ExpressiveOutlinedButton(
                                    onClick = {
                                        PanelPreferences.setCustomHeaderImageUri(context, "")
                                        try {
                                            val destFile = java.io.File(context.filesDir, "header_images/custom_header_image.jpg")
                                            if (destFile.exists()) destFile.delete()
                                        } catch (_: Exception) {}
                                    },
                                    colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
                                        contentColor = MaterialTheme.colorScheme.error
                                    )
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }

                        if (customHeaderImageUri.isNotBlank()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(100.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                coil.compose.AsyncImage(
                                    model = customHeaderImageUri,
                                    contentDescription = "Header Preview",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = androidx.compose.ui.layout.ContentScale.Crop
                                )
                            }

                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Header Height",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "${customHeaderImageHeight.toInt()} dp",
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Slider(
                                        value = customHeaderImageHeight,
                                        onValueChange = { PanelPreferences.setCustomHeaderImageHeight(context, it) },
                                        valueRange = 60f..180f,
                                        modifier = Modifier.testTag("custom_header_height_slider")
                                    )
                                }

                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Image Opacity",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "${(customHeaderImageOpacity * 100).toInt()}%",
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Slider(
                                        value = customHeaderImageOpacity,
                                        onValueChange = { PanelPreferences.setCustomHeaderImageOpacity(context, it) },
                                        valueRange = 0.1f..1f,
                                        modifier = Modifier.testTag("custom_header_opacity_slider")
                                    )
                                }
                            }
                    }
                }
            }
        }
    }
    }
    }

    // Header Monet Gradient Card
    val customHeaderMonetGradientCard = @Composable { shape: androidx.compose.ui.graphics.Shape ->
        PinnableCardWrapper("custom_header_monet_gradient_card", CustomizeCategory.QS_DESIGN, "Header Monet Gradient") {
            SettingsCard(
                shape = shape,
                modifier = Modifier.testTag("header_monet_gradient_card")
            ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(com.example.ui.theme.settingsOptionIconBackground(MaterialTheme.colorScheme.primaryContainer)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = com.example.ui.theme.settingsOptionIconTint(MaterialTheme.colorScheme.onPrimaryContainer),
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        SettingsTitleDescription(
                            title = "Header Monet Gradient",
                            description = "Add a dynamic Monet color gradient background to the header.",
                            modifier = Modifier.weight(1f),
                            descriptionFontSize = 12.sp
                        )
                    }

                    Switch(
                        checked = showCustomHeaderMonetGradient,
                        onCheckedChange = { PanelPreferences.setShowCustomHeaderMonetGradient(context, it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                            checkedTrackColor = MaterialTheme.colorScheme.primary,
                            uncheckedThumbColor = MaterialTheme.colorScheme.outline,
                            uncheckedTrackColor = MaterialTheme.colorScheme.surface
                        ),
                        modifier = Modifier.testTag("custom_header_monet_gradient_toggle")
                    )
                }

                AnimatedVisibility(
                    visible = showCustomHeaderMonetGradient,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Gradient Height",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                                style = TextStyle(
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                    lineHeightStyle = LineHeightStyle(
                                        alignment = LineHeightStyle.Alignment.Center,
                                        trim = LineHeightStyle.Trim.Both
                                    )
                                )
                            )
                            Text(
                                text = "${customHeaderMonetGradientHeight.toInt()} dp",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = TextStyle(
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                    lineHeightStyle = LineHeightStyle(
                                        alignment = LineHeightStyle.Alignment.Center,
                                        trim = LineHeightStyle.Trim.Both
                                    )
                                )
                            )
                        }
                        Slider(
                            value = customHeaderMonetGradientHeight,
                            onValueChange = { PanelPreferences.setCustomHeaderMonetGradientHeight(context, it) },
                            valueRange = 40f..180f,
                            modifier = Modifier.testTag("custom_header_monet_gradient_height_slider")
                        )
                    }
                }
            }
        }
    }
    }

    // Solid Monet Surface Card (Standalone in QQS)
    val solidMonetSurfaceCard = @Composable { shape: androidx.compose.ui.graphics.Shape ->
        val monetSurfaceTransparency by PanelPreferences.monetSurfaceTransparency.collectAsState()
        val monetSurfaceTransparencyPercent = kotlin.math.round(monetSurfaceTransparency * 100f).toInt().coerceIn(0, 95)

        PinnableCardWrapper("solid_monet_surface_card", CustomizeCategory.QS_DESIGN, "Solid Monet Surface") {
            SettingsCard(
                shape = shape,
                modifier = Modifier.testTag("solid_monet_surface_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(com.example.ui.theme.settingsOptionIconBackground(MaterialTheme.colorScheme.primaryContainer)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Layers,
                                    contentDescription = null,
                                    tint = com.example.ui.theme.settingsOptionIconTint(MaterialTheme.colorScheme.onPrimaryContainer),
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            SettingsTitleDescription(
                                title = "Solid Monet Surface",
                                description = "Enables dynamic Monet color on the surface behind everything and removes transparency.",
                                modifier = Modifier.weight(1f),
                                descriptionFontSize = 12.sp
                            )
                        }

                        Switch(
                            checked = showMonetSurfaceBackground,
                            onCheckedChange = { PanelPreferences.setShowMonetSurfaceBackground(context, it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                checkedTrackColor = MaterialTheme.colorScheme.primary,
                                uncheckedThumbColor = MaterialTheme.colorScheme.outline,
                                uncheckedTrackColor = MaterialTheme.colorScheme.surface
                            ),
                            modifier = Modifier.testTag("monet_surface_background_toggle")
                        )
                    }

                    AnimatedVisibility(
                        visible = showMonetSurfaceBackground,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(ExpressiveTheme.colors.nestedElementSurface)
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SettingsTitleDescription(
                                    title = "Solid Monet Transparency",
                                    description = "See-through amount for Monet background surface (0% – 95%)",
                                    modifier = Modifier.weight(1f),
                                    titleFontSize = 13.sp,
                                    descriptionFontSize = 11.sp
                                )
                                Text(
                                    text = "$monetSurfaceTransparencyPercent%",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.testTag("monet_surface_transparency_value")
                                )
                            }
                            Slider(
                                value = monetSurfaceTransparencyPercent.toFloat(),
                                onValueChange = {
                                    PanelPreferences.setMonetSurfaceTransparency(
                                        context,
                                        kotlin.math.round(it).coerceIn(0f, 95f) / 100f
                                    )
                                },
                                valueRange = 0f..95f,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("monet_surface_transparency_slider"),
                                colors = SliderDefaults.colors(
                                    thumbColor = MaterialTheme.colorScheme.primary,
                                    activeTrackColor = MaterialTheme.colorScheme.primary,
                                    inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f)
                                )
                            )
                        }
                    }
                }
            }
        }
    }

    // Per-Element Accent Colors Preference Card
    val elementColorsPreferenceCard = @Composable { shape: androidx.compose.ui.graphics.Shape ->
        PinnableCardWrapper("element_colors_preference_card", CustomizeCategory.QS_DESIGN, "Per-Element Accent Colors") {
            SettingsCard(
                shape = shape,
                onClick = {
                    val intent = Intent(context, ElementColorsActivity::class.java)
                    context.startActivity(intent)
                },
                modifier = Modifier.testTag("element_colors_preference_card")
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
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(com.example.ui.theme.settingsOptionIconBackground(MaterialTheme.colorScheme.primaryContainer)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Palette,
                            contentDescription = null,
                            tint = com.example.ui.theme.settingsOptionIconTint(MaterialTheme.colorScheme.onPrimaryContainer),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    SettingsTitleDescription(
                        title = "Per-Element Accent Colors",
                        description = "Configure Primary or Tertiary Monet accent color for each UI element individually",
                        modifier = Modifier.weight(1f),
                        titleFontSize = 15.sp,
                        descriptionFontSize = 12.sp
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
    }

    // Complication QS Tiles Card (Wear OS Complication + QS Hybrid integrated inside QS Tiles)
    val headerComplicationTilesCard = @Composable { shape: androidx.compose.ui.graphics.Shape ->
        val complicationSublinePlacement by PanelPreferences.complicationSublinePlacement.collectAsState()
        var previewInGridMode by rememberSaveable { mutableStateOf(false) }
        var simulatedStepsProgress by rememberSaveable { mutableFloatStateOf(0.75f) }
        var simulatedWeatherProgress by rememberSaveable { mutableFloatStateOf(0.62f) }
        var expandedConfig by rememberSaveable { mutableStateOf(true) }

        PinnableCardWrapper("header_complication_tiles_card", CustomizeCategory.QS_DESIGN, "Complication QS Tiles") {
            SettingsCard(
                shape = shape,
                modifier = Modifier.testTag("header_complication_tiles_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .pinnableClickable { expandedConfig = !expandedConfig },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(com.example.ui.theme.settingsOptionIconBackground(MaterialTheme.colorScheme.primaryContainer)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = com.example.ui.theme.settingsOptionIconTint(MaterialTheme.colorScheme.onPrimaryContainer),
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            SettingsTitleDescription(
                                title = "Complication QS Tiles",
                                description = "Live circular Wear OS progress rings movable inside the QS grid & editor",
                                modifier = Modifier.weight(1f),
                                titleFontSize = 15.sp,
                                descriptionFontSize = 12.sp
                            )
                        }

                        Icon(
                            imageVector = if (expandedConfig) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = if (expandedConfig) "Collapse" else "Expand",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    AnimatedVisibility(
                        visible = expandedConfig,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Battery, Storage, Brightness, and Volume complication tiles can be added, removed, or reordered directly in the Quick Settings Editor.",
                                fontSize = 11.5.sp,
                                lineHeight = SettingsTypographyDefaults.compactLineHeight(11.5.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = SettingsTypographyDefaults.CompactTextStyle
                            )

                            // Subline placement selector (Inside Ring vs Below Ring)
                            Text(
                                text = "SUBLINE PLACEMENT",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp,
                                color = MaterialTheme.colorScheme.primary
                            )

                            val placements = com.example.model.ComplicationSublinePlacement.entries
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                placements.forEachIndexed { idx, placement ->
                                    val isSelected = complicationSublinePlacement == placement
                                    val segInteraction = remember { MutableInteractionSource() }
                                    val segPress = rememberExpressivePressProgress(segInteraction)
                                    val segScale = lerp(1f, 0.93f, segPress).coerceIn(0.85f, 1.07f)
                                    val segShape = SegmentedButtonShapes.animateShape(
                                        index = idx,
                                        count = placements.size,
                                        isSelected = isSelected,
                                        pressProgress = segPress,
                                        pressedCorner = 10.dp
                                    )
                                    val segBg by animateColorAsState(
                                        targetValue = settingsChooserContainerColor(
                                            isSelected = isSelected,
                                            material3Selected = MaterialTheme.colorScheme.primary,
                                            material3Unselected = com.example.ui.theme.getSettingsScreenBackgroundColor(com.example.ui.theme.LocalIsDarkTheme.current)
                                        ),
                                        animationSpec = ExpressiveMotion.effectsFast(),
                                        label = "subline_bg"
                                    )
                                    val segFg by animateColorAsState(
                                        targetValue = settingsChooserTitleColor(isSelected),
                                        animationSpec = ExpressiveMotion.effectsFast(),
                                        label = "subline_fg"
                                    )

                                    Surface(
                                        onClick = {
                                            PanelPreferences.setComplicationSublinePlacement(context, placement)
                                        },
                                        shape = segShape,
                                        color = segBg,
                                        border = settingsChooserBorder(isSelected),
                                        interactionSource = segInteraction,
                                        modifier = Modifier
                                            .weight(1f)
                                            .graphicsLayer {
                                                scaleX = segScale
                                                scaleY = segScale
                                            }
                                            .testTag("seg_complication_${placement.id}")
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 10.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = placement.label,
                                                fontSize = 12.sp,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                color = segFg
                                            )
                                        }
                                    }
                                }
                            }

                            // Adaptive preview mode switcher (Header Row vs Grid Tile)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "LIVE PREVIEW (TAP TO ACTIVATE • HOLD FOR SETTINGS)",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.6.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                                ExpressiveFilterChip(
                                    selected = previewInGridMode,
                                    onClick = { previewInGridMode = !previewInGridMode },
                                    label = {
                                        Text(
                                            text = if (previewInGridMode) "Grid Layout" else "Header Row",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    },
                                    modifier = Modifier.testTag("chip_complication_preview_mode")
                                )
                            }

                            val previewBg = com.example.ui.theme.getSettingsScreenBackgroundColor(com.example.ui.theme.LocalIsDarkTheme.current)
                            val liveItems = com.example.ui.tile.rememberLiveComplicationTiles(
                                sublinePlacement = complicationSublinePlacement,
                                layoutMode = if (previewInGridMode) com.example.model.ComplicationLayoutMode.GRID_TILE else com.example.model.ComplicationLayoutMode.HEADER_ROW
                            )
                            val stepK = (simulatedStepsProgress * 16f).toInt().coerceAtLeast(1)
                            val tempDeg = (12 + simulatedWeatherProgress * 22f).toInt()
                            val showcaseItems = remember(liveItems, simulatedStepsProgress, simulatedWeatherProgress, previewInGridMode, complicationSublinePlacement) {
                                if (!previewInGridMode) {
                                    liveItems
                                } else {
                                    listOf(
                                        liveItems[0],
                                        com.example.model.ComplicationTileModel(
                                            id = "preview_steps",
                                            title = "Step Goal",
                                            subline = "${stepK}k",
                                            progress = simulatedStepsProgress,
                                            icon = Icons.Default.AutoAwesome,
                                            accentColor = Color(0xFF00BFA5),
                                            isActive = simulatedStepsProgress >= 0.8f,
                                            sublinePlacement = complicationSublinePlacement,
                                            layoutMode = com.example.model.ComplicationLayoutMode.GRID_TILE,
                                            tapAction = com.example.model.ComplicationAction.Shortcut(
                                                shortcutId = "step_boost",
                                                onInvoke = {
                                                    simulatedStepsProgress = if (simulatedStepsProgress >= 0.95f) 0.25f else (simulatedStepsProgress + 0.2f).coerceAtMost(1f)
                                                }
                                            ),
                                            settingsAction = android.provider.Settings.ACTION_SETTINGS
                                        ),
                                        com.example.model.ComplicationTileModel(
                                            id = "preview_weather",
                                            title = "Weather",
                                            subline = "${tempDeg}°",
                                            progress = simulatedWeatherProgress,
                                            icon = Icons.Default.BrightnessMedium,
                                            accentColor = Color(0xFFFF7043),
                                            isActive = true,
                                            sublinePlacement = complicationSublinePlacement,
                                            layoutMode = com.example.model.ComplicationLayoutMode.GRID_TILE,
                                            tapAction = com.example.model.ComplicationAction.Shortcut(
                                                shortcutId = "weather_cycle",
                                                onInvoke = {
                                                    simulatedWeatherProgress = if (simulatedWeatherProgress >= 0.92f) 0.2f else (simulatedWeatherProgress + 0.18f).coerceAtMost(1f)
                                                }
                                            ),
                                            settingsAction = android.provider.Settings.ACTION_LOCATION_SOURCE_SETTINGS
                                        ),
                                        liveItems[1]
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(previewBg)
                                    .padding(10.dp)
                            ) {
                                if (!previewInGridMode) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceEvenly,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        showcaseItems.forEach { item ->
                                            com.example.ui.tile.ComplicationTileView(
                                                model = item,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                } else {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        showcaseItems.chunked(2).forEach { pair ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                pair.forEach { item ->
                                                    com.example.ui.tile.ComplicationTileView(
                                                        model = item,
                                                        showGridCardContainer = true,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // --- 4. BRIGHTNESS & SLIDERS CARDS ---

    // Show Brightness Slider in QQS Card
    val brightnessInQqsCard = @Composable { shape: androidx.compose.ui.graphics.Shape ->
        PinnableCardWrapper("brightness_in_qqs_card", CustomizeCategory.QS_DESIGN, "Brightness Slider in QQS") {
            SettingsCard(
                shape = shape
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
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(com.example.ui.theme.settingsOptionIconBackground(MaterialTheme.colorScheme.primaryContainer)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.BrightnessMedium,
                            contentDescription = null,
                            tint = com.example.ui.theme.settingsOptionIconTint(MaterialTheme.colorScheme.onPrimaryContainer),
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    SettingsTitleDescription(
                        title = "Show Brightness Slider in QQS",
                        description = if (isAndroidOreoStyle) "Disabled for Android 8.0 Oreo QS panel style." else "Show the brightness slider inside the compact QQS container view (always visible).",
                        modifier = Modifier.weight(1f),
                        titleColor = if (isAndroidOreoStyle) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f) else MaterialTheme.colorScheme.onSurface,
                        descriptionFontSize = 12.sp
                    )
                }

                Switch(
                    checked = if (isAndroidOreoStyle) false else brightnessInQqs,
                    enabled = !isAndroidOreoStyle,
                    onCheckedChange = { PanelPreferences.setBrightnessInQqs(context, it) },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                        checkedTrackColor = MaterialTheme.colorScheme.primary,
                        uncheckedThumbColor = MaterialTheme.colorScheme.outline,
                        uncheckedTrackColor = MaterialTheme.colorScheme.surface
                    ),
                    modifier = Modifier.testTag("brightness_in_qqs_toggle")
                )
            }
        }
    }
    }

    // Brightness Bar Gradient Card
    val brightnessGradientCard = @Composable { shape: androidx.compose.ui.graphics.Shape ->
        PinnableCardWrapper("brightness_gradient_card", CustomizeCategory.QS_DESIGN, "Brightness Bar Gradient") {
            SettingsCard(
                shape = shape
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
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(com.example.ui.theme.settingsOptionIconBackground(MaterialTheme.colorScheme.primaryContainer)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Gradient,
                            contentDescription = null,
                            tint = com.example.ui.theme.settingsOptionIconTint(MaterialTheme.colorScheme.onPrimaryContainer),
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    SettingsTitleDescription(
                        title = "Brightness Bar Gradient",
                        description = "Apply a smooth horizontal Monet accent gradient across the active track of the brightness slider.",
                        modifier = Modifier.weight(1f),
                        descriptionFontSize = 12.sp
                    )
                }

                Switch(
                    checked = showBrightnessGradient,
                    onCheckedChange = { PanelPreferences.setShowBrightnessGradient(context, it) },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                        checkedTrackColor = MaterialTheme.colorScheme.primary,
                        uncheckedThumbColor = MaterialTheme.colorScheme.outline,
                        uncheckedTrackColor = MaterialTheme.colorScheme.surface
                    ),
                    modifier = Modifier.testTag("brightness_gradient_toggle")
                )
            }
        }
    }
    }

    // Progress Bar & Slider Style Card
    val progressBarSliderStyleCard = @Composable { shape: androidx.compose.ui.graphics.Shape ->
        var previewSliderValue by remember { mutableFloatStateOf(0.65f) }
        var selectedSliderTarget by remember { mutableStateOf(QsSliderTarget.BRIGHTNESS) }

        val sliderSyncAll by PanelPreferences.sliderSyncAll.collectAsState()
        val globalProgressBarStyle by PanelPreferences.progressBarStyle.collectAsState()
        val brightnessSliderStyle by PanelPreferences.brightnessSliderStyle.collectAsState()
        val volumeSliderStyle by PanelPreferences.volumeSliderStyle.collectAsState()
        val mediaSliderStyle by PanelPreferences.mediaSliderStyle.collectAsState()

        val wavyThickness by PanelPreferences.wavyThickness.collectAsState()
        val wavyWobbliness by PanelPreferences.wavyWobbliness.collectAsState()
        val wavyWavelength by PanelPreferences.wavyWavelength.collectAsState()
        val wavyThumbRadius by PanelPreferences.wavyThumbRadius.collectAsState()
        val wavyThumbHeight by PanelPreferences.wavyThumbHeight.collectAsState()
        val wavyThumbLength by PanelPreferences.wavyThumbLength.collectAsState()
        val wavySpeed by PanelPreferences.wavySpeed.collectAsState()
        val wavyInactiveThickness by PanelPreferences.wavyInactiveTrackThickness.collectAsState()
        val wavyCornerRadius by PanelPreferences.wavyCornerRadius.collectAsState()

        val a12InactiveThickness by PanelPreferences.a12InactiveTrackThickness.collectAsState()
        val a12CornerRadius by PanelPreferences.a12CornerRadius.collectAsState()

        val straightThickness by PanelPreferences.straightThickness.collectAsState()
        val straightInactiveThickness by PanelPreferences.straightInactiveTrackThickness.collectAsState()
        val straightCornerRadius by PanelPreferences.straightCornerRadius.collectAsState()
        val straightThumbRadius by PanelPreferences.straightThumbRadius.collectAsState()
        val straightThumbHeight by PanelPreferences.straightThumbHeight.collectAsState()
        val straightThumbLength by PanelPreferences.straightThumbLength.collectAsState()

        val m3TrackHeight by PanelPreferences.m3TrackHeight.collectAsState()
        val m3InactiveTrackHeight by PanelPreferences.m3InactiveTrackHeight.collectAsState()
        val m3OuterCornerRadius by PanelPreferences.m3OuterCornerRadius.collectAsState()
        val m3InnerCornerRadius by PanelPreferences.m3InnerCornerRadius.collectAsState()
        val m3ThumbWidth by PanelPreferences.m3ThumbWidth.collectAsState()
        val m3ThumbHeight by PanelPreferences.m3ThumbHeight.collectAsState()
        val m3ThumbGap by PanelPreferences.m3ThumbGap.collectAsState()
        val m3ShowStopIndicator by PanelPreferences.m3ShowStopIndicator.collectAsState()

        val currentProgressBarStyle = when (selectedSliderTarget) {
            QsSliderTarget.BRIGHTNESS -> if (sliderSyncAll) globalProgressBarStyle else brightnessSliderStyle
            QsSliderTarget.VOLUME -> if (sliderSyncAll) globalProgressBarStyle else volumeSliderStyle
            QsSliderTarget.MEDIA -> if (sliderSyncAll) globalProgressBarStyle else mediaSliderStyle
        }

        PinnableCardWrapper("progress_bar_slider_style_card", CustomizeCategory.QS_DESIGN, "Progress Bar & Slider Style") {
            SettingsCard(
                shape = shape
            ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .then(
                                if (collapseExpandOptions) Modifier.pinnableClickable { progressBarSliderExpanded = !progressBarSliderExpanded } else Modifier
                            ),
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
                                imageVector = Icons.Default.GraphicEq,
                                contentDescription = null,
                                tint = com.example.ui.theme.settingsOptionIconTint(MaterialTheme.colorScheme.onPrimaryContainer),
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        SettingsTitleDescription(
                            title = "Progress Bar & Slider Style",
                            description = "Customize the progress bar and slider appearance for Brightness, Volume, and Media Player. Configure all sliders together or customize each slider separately.",
                            modifier = Modifier.weight(1f),
                            descriptionFontSize = 12.sp
                        )
                    }

                    if (collapseExpandOptions) {
                        val progChevronRotation by animateFloatAsState(
                            targetValue = if (progressBarSliderExpanded) 180f else 0f,
                            animationSpec = ExpressiveMotion.spatialFast(),
                            label = "prog_chevron"
                        )
                        ExpressiveIconButton(
                            onClick = { progressBarSliderExpanded = !progressBarSliderExpanded },
                            modifier = Modifier.size(36.dp).testTag("toggle_expand_progress_bar_slider")
                        ) {
                            Icon(
                                imageVector = Icons.Default.ExpandMore,
                                contentDescription = if (progressBarSliderExpanded) "Collapse" else "Expand",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.graphicsLayer { rotationZ = progChevronRotation }
                            )
                        }
                    }
                }

                AnimatedVisibility(
                    visible = !collapseExpandOptions || progressBarSliderExpanded,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Target Selector
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Slider Configuration Target",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            style = TextStyle(
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                                lineHeightStyle = LineHeightStyle(
                                    alignment = LineHeightStyle.Alignment.Center,
                                    trim = LineHeightStyle.Trim.Both
                                )
                            )
                        )
                        if (!sliderSyncAll) {
                            ExpressiveTextButton(
                                onClick = {
                                    PanelPreferences.setSliderSyncAll(context, true)
                                    Toast.makeText(context, "All sliders synced together", Toast.LENGTH_SHORT).show()
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    "Sync All",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    style = TextStyle(
                                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                                        lineHeightStyle = LineHeightStyle(
                                            alignment = LineHeightStyle.Alignment.Center,
                                            trim = LineHeightStyle.Trim.Both
                                        )
                                    )
                                )
                            }
                        }
                    }

                    val allTargets = QsSliderTarget.entries.filter { it != QsSliderTarget.VOLUME }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        allTargets.forEach { target ->
                            val isTargetSelected = (selectedSliderTarget == target)
                            ExpressiveSegmentedFilterChip(
                                item = target,
                                items = allTargets,
                                selectedItem = selectedSliderTarget,
                                onClick = { selectedSliderTarget = target },
                                label = {
                                    Text(
                                        text = target.label,
                                        fontSize = 11.sp,
                                        fontWeight = if (isTargetSelected) FontWeight.Bold else FontWeight.Medium,
                                        style = TextStyle(
                                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                                            lineHeightStyle = LineHeightStyle(
                                                alignment = LineHeightStyle.Alignment.Center,
                                                trim = LineHeightStyle.Trim.Both
                                            )
                                        )
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = when (target) {
                                            QsSliderTarget.BRIGHTNESS -> Icons.Default.BrightnessMedium
                                            QsSliderTarget.VOLUME -> Icons.Default.VolumeUp
                                            QsSliderTarget.MEDIA -> Icons.Default.PlayArrow
                                        },
                                        contentDescription = null,
                                        modifier = Modifier.size(13.dp)
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = com.example.ui.theme.getSettingsScreenBackgroundColor(isSystemInDarkTheme()),
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    labelColor = MaterialTheme.colorScheme.onSurface
                                )
                            )
                        }
                    }

                    Text(
                        text = when (selectedSliderTarget) {
                            QsSliderTarget.BRIGHTNESS -> "Customizing Brightness Slider (separate style & settings)."
                            QsSliderTarget.VOLUME -> "Customizing Volume Slider (separate style & settings)."
                            QsSliderTarget.MEDIA -> "Customizing Media Player Progress Bar (separate style & settings)."
                        },
                        fontSize = 11.sp,
                        lineHeight = SettingsTypographyDefaults.compactLineHeight(11.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = SettingsTypographyDefaults.CompactTextStyle
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

                // Style Selector Row
                val allStyles = ProgressBarStyle.entries
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    allStyles.forEach { style ->
                        val selected = (currentProgressBarStyle == style)
                        ExpressiveSegmentedFilterChip(
                            item = style,
                            items = allStyles,
                            selectedItem = currentProgressBarStyle,
                            onClick = {
                                if (sliderSyncAll) {
                                    PanelPreferences.setSliderSyncAll(context, false)
                                }
                                PanelPreferences.setSliderStyleForTarget(context, selectedSliderTarget, style)
                            },
                            label = {
                                Text(
                                    text = style.label,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            leadingIcon = {
                                Box(
                                    modifier = Modifier.size(16.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    val iconColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary
                                    when (style) {
                                        ProgressBarStyle.DEFAULT -> {
                                            Canvas(modifier = Modifier.size(14.dp, 8.dp)) {
                                                drawRoundRect(
                                                    color = iconColor.copy(alpha = 0.35f),
                                                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(4.dp.toPx(), 4.dp.toPx())
                                                )
                                                drawRoundRect(
                                                    color = iconColor,
                                                    size = androidx.compose.ui.geometry.Size(size.width * 0.55f, size.height),
                                                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(4.dp.toPx(), 4.dp.toPx())
                                                )
                                                drawCircle(
                                                    color = iconColor,
                                                    radius = 3.8.dp.toPx(),
                                                    center = Offset(size.width * 0.55f, size.height / 2f)
                                                )
                                            }
                                        }
                                        ProgressBarStyle.STRAIGHT -> {
                                            Canvas(modifier = Modifier.size(14.dp, 8.dp)) {
                                                drawLine(
                                                    color = iconColor.copy(alpha = 0.35f),
                                                    start = Offset(0f, size.height / 2f),
                                                    end = Offset(size.width, size.height / 2f),
                                                    strokeWidth = 2.2.dp.toPx(),
                                                    cap = StrokeCap.Round
                                                )
                                                drawLine(
                                                    color = iconColor,
                                                    start = Offset(0f, size.height / 2f),
                                                    end = Offset(size.width * 0.6f, size.height / 2f),
                                                    strokeWidth = 2.2.dp.toPx(),
                                                    cap = StrokeCap.Round
                                                )
                                                drawCircle(
                                                    color = iconColor,
                                                    radius = 3.dp.toPx(),
                                                    center = Offset(size.width * 0.6f, size.height / 2f)
                                                )
                                            }
                                        }
                                        ProgressBarStyle.WAVY -> {
                                            Canvas(modifier = Modifier.size(14.dp, 8.dp)) {
                                                val wavePath = Path()
                                                val cy = size.height / 2f
                                                wavePath.moveTo(0f, cy)
                                                val step = size.width / 4f
                                                wavePath.quadraticBezierTo(step * 0.5f, cy - 2.8.dp.toPx(), step, cy)
                                                wavePath.quadraticBezierTo(step * 1.5f, cy + 2.8.dp.toPx(), step * 2f, cy)
                                                wavePath.quadraticBezierTo(step * 2.5f, cy - 2.8.dp.toPx(), step * 3f, cy)
                                                wavePath.lineTo(size.width, cy)
                                                drawPath(
                                                    path = wavePath,
                                                    color = iconColor,
                                                    style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
                                                )
                                            }
                                        }
                                        ProgressBarStyle.ANDROID_12 -> {
                                            Canvas(modifier = Modifier.size(14.dp, 8.dp)) {
                                                drawRoundRect(
                                                    color = iconColor.copy(alpha = 0.35f),
                                                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(4.dp.toPx(), 4.dp.toPx())
                                                )
                                                drawRoundRect(
                                                    color = iconColor,
                                                    size = androidx.compose.ui.geometry.Size(size.width * 0.65f, size.height),
                                                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(4.dp.toPx(), 4.dp.toPx())
                                                )
                                            }
                                        }
                                    }
                                }
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary,
                                containerColor = MaterialTheme.colorScheme.background,
                                labelColor = MaterialTheme.colorScheme.onSurface
                            ),
                            modifier = Modifier.testTag("progress_bar_style_${style.id}")
                        )
                    }
                }

                // Interactive live preview
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.background)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Interactive Preview",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "${selectedSliderTarget.label} • " + when (currentProgressBarStyle) {
                                ProgressBarStyle.DEFAULT -> "M3 Slider"
                                ProgressBarStyle.STRAIGHT -> "Straight Progress Bar"
                                ProgressBarStyle.WAVY -> "Squiggly Wave Active"
                                ProgressBarStyle.ANDROID_12 -> "Android 12 Thick Pill"
                            },
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    QsProgressSlider(
                        value = previewSliderValue,
                        onValueChange = { previewSliderValue = it },
                        style = currentProgressBarStyle,
                        sliderTarget = selectedSliderTarget,
                        isPlaying = (currentProgressBarStyle == ProgressBarStyle.WAVY),
                        activeColor = MaterialTheme.colorScheme.primary,
                        inactiveColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                        thumbColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("wavy_progress_bars_preview_slider")
                    )
                }

                // Wave & Slider Customization Parameters
                AnimatedVisibility(
                    visible = true,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                        Text(
                            text = when (currentProgressBarStyle) {
                                ProgressBarStyle.DEFAULT -> "M3 Slider Parameters"
                                ProgressBarStyle.ANDROID_12 -> "Android 12 Slider Parameters"
                                ProgressBarStyle.WAVY -> "Wave & Slider Parameters"
                                ProgressBarStyle.STRAIGHT -> "Straight Slider Parameters"
                            },
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )

                        if (currentProgressBarStyle == ProgressBarStyle.DEFAULT) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Active Track Thickness",
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${String.format("%.1f", m3TrackHeight)} dp",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Slider(
                                    value = m3TrackHeight.coerceIn(4.0f, 32.0f),
                                    onValueChange = { PanelPreferences.setM3TrackHeight(context, it) },
                                    valueRange = 4.0f..32.0f,
                                    steps = 27,
                                    modifier = Modifier.fillMaxWidth().testTag("m3_track_height_slider"),
                                    colors = SliderDefaults.colors(
                                        thumbColor = MaterialTheme.colorScheme.primary,
                                        activeTrackColor = MaterialTheme.colorScheme.primary
                                    )
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Inactive Track Thickness",
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${String.format("%.1f", m3InactiveTrackHeight)} dp",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Slider(
                                    value = m3InactiveTrackHeight.coerceIn(4.0f, 32.0f),
                                    onValueChange = { PanelPreferences.setM3InactiveTrackHeight(context, it) },
                                    valueRange = 4.0f..32.0f,
                                    steps = 27,
                                    modifier = Modifier.fillMaxWidth().testTag("m3_inactive_track_height_slider"),
                                    colors = SliderDefaults.colors(
                                        thumbColor = MaterialTheme.colorScheme.primary,
                                        activeTrackColor = MaterialTheme.colorScheme.primary
                                    )
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Outer Corner Radius",
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${m3OuterCornerRadius.toInt()} dp",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Slider(
                                    value = m3OuterCornerRadius.coerceIn(0.0f, 16.0f),
                                    onValueChange = { PanelPreferences.setM3OuterCornerRadius(context, it) },
                                    valueRange = 0.0f..16.0f,
                                    steps = 15,
                                    modifier = Modifier.fillMaxWidth().testTag("m3_outer_corner_radius_slider"),
                                    colors = SliderDefaults.colors(
                                        thumbColor = MaterialTheme.colorScheme.primary,
                                        activeTrackColor = MaterialTheme.colorScheme.primary
                                    )
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Inner Corner Radius",
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${m3InnerCornerRadius.toInt()} dp",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Slider(
                                    value = m3InnerCornerRadius.coerceIn(0.0f, 16.0f),
                                    onValueChange = { PanelPreferences.setM3InnerCornerRadius(context, it) },
                                    valueRange = 0.0f..16.0f,
                                    steps = 15,
                                    modifier = Modifier.fillMaxWidth().testTag("m3_inner_corner_radius_slider"),
                                    colors = SliderDefaults.colors(
                                        thumbColor = MaterialTheme.colorScheme.primary,
                                        activeTrackColor = MaterialTheme.colorScheme.primary
                                    )
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Drag Handle Width",
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${String.format("%.1f", m3ThumbWidth)} dp",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Slider(
                                    value = m3ThumbWidth.coerceIn(2.0f, 12.0f),
                                    onValueChange = { PanelPreferences.setM3ThumbWidth(context, it) },
                                    valueRange = 2.0f..12.0f,
                                    steps = 19,
                                    modifier = Modifier.fillMaxWidth().testTag("m3_thumb_width_slider"),
                                    colors = SliderDefaults.colors(
                                        thumbColor = MaterialTheme.colorScheme.primary,
                                        activeTrackColor = MaterialTheme.colorScheme.primary
                                    )
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Drag Handle Height",
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${String.format("%.1f", m3ThumbHeight)} dp",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Slider(
                                    value = m3ThumbHeight.coerceIn(14.0f, 40.0f),
                                    onValueChange = { PanelPreferences.setM3ThumbHeight(context, it) },
                                    valueRange = 14.0f..40.0f,
                                    steps = 25,
                                    modifier = Modifier.fillMaxWidth().testTag("m3_thumb_height_slider"),
                                    colors = SliderDefaults.colors(
                                        thumbColor = MaterialTheme.colorScheme.primary,
                                        activeTrackColor = MaterialTheme.colorScheme.primary
                                    )
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Handle-Track Gap",
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${String.format("%.1f", m3ThumbGap)} dp",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Slider(
                                    value = m3ThumbGap.coerceIn(0.0f, 12.0f),
                                    onValueChange = { PanelPreferences.setM3ThumbGap(context, it) },
                                    valueRange = 0.0f..12.0f,
                                    steps = 23,
                                    modifier = Modifier.fillMaxWidth().testTag("m3_thumb_gap_slider"),
                                    colors = SliderDefaults.colors(
                                        thumbColor = MaterialTheme.colorScheme.primary,
                                        activeTrackColor = MaterialTheme.colorScheme.primary
                                    )
                                )
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SettingsTitleDescription(
                                    title = "Show End Stop Indicator",
                                    description = "Display a subtle dot at the far end of the inactive track.",
                                    modifier = Modifier.weight(1f).padding(end = 12.dp),
                                    titleFontSize = 12.5.sp,
                                    titleFontWeight = FontWeight.SemiBold,
                                    descriptionFontSize = 11.sp
                                )
                                Switch(
                                    checked = m3ShowStopIndicator,
                                    onCheckedChange = { PanelPreferences.setM3ShowStopIndicator(context, it) },
                                    modifier = Modifier.testTag("m3_show_stop_indicator_toggle")
                                )
                            }
                        }

                        if (currentProgressBarStyle == ProgressBarStyle.ANDROID_12) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Inactive Track Thickness",
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${String.format("%.1f", a12InactiveThickness)} dp",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Slider(
                                    value = a12InactiveThickness.coerceIn(2.0f, 38.0f),
                                    onValueChange = { PanelPreferences.setA12InactiveTrackThickness(context, it) },
                                    valueRange = 2.0f..38.0f,
                                    steps = 35,
                                    modifier = Modifier.fillMaxWidth().testTag("a12_inactive_thickness_slider"),
                                    colors = SliderDefaults.colors(
                                        thumbColor = MaterialTheme.colorScheme.primary,
                                        activeTrackColor = MaterialTheme.colorScheme.primary
                                    )
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Slider Corner Radius",
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${a12CornerRadius.toInt()} dp",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Slider(
                                    value = a12CornerRadius,
                                    onValueChange = { PanelPreferences.setA12CornerRadius(context, it) },
                                    valueRange = 0.0f..24.0f,
                                    steps = 23,
                                    modifier = Modifier.fillMaxWidth().testTag("a12_corner_radius_slider"),
                                    colors = SliderDefaults.colors(
                                        thumbColor = MaterialTheme.colorScheme.primary,
                                        activeTrackColor = MaterialTheme.colorScheme.primary
                                    )
                                )
                            }
                        }

                        if (currentProgressBarStyle == ProgressBarStyle.WAVY) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Active Track Thickness",
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${String.format("%.1f", wavyThickness)} dp",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Slider(
                                    value = wavyThickness,
                                    onValueChange = { PanelPreferences.setWavyThickness(context, it) },
                                    valueRange = 1.0f..10.0f,
                                    steps = 17,
                                    modifier = Modifier.fillMaxWidth().testTag("wavy_thickness_slider"),
                                    colors = SliderDefaults.colors(
                                        thumbColor = MaterialTheme.colorScheme.primary,
                                        activeTrackColor = MaterialTheme.colorScheme.primary
                                    )
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Inactive Track Thickness",
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${String.format("%.1f", wavyInactiveThickness)} dp",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Slider(
                                    value = wavyInactiveThickness.coerceIn(1.0f, 16.0f),
                                    onValueChange = { PanelPreferences.setWavyInactiveTrackThickness(context, it) },
                                    valueRange = 1.0f..16.0f,
                                    steps = 14,
                                    modifier = Modifier.fillMaxWidth().testTag("wavy_inactive_track_thickness_slider"),
                                    colors = SliderDefaults.colors(
                                        thumbColor = MaterialTheme.colorScheme.primary,
                                        activeTrackColor = MaterialTheme.colorScheme.primary
                                    )
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Slider Corner Radius",
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${wavyCornerRadius.toInt()} dp",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Slider(
                                    value = wavyCornerRadius,
                                    onValueChange = { PanelPreferences.setWavyCornerRadius(context, it) },
                                    valueRange = 0.0f..24.0f,
                                    steps = 23,
                                    modifier = Modifier.fillMaxWidth().testTag("wavy_corner_radius_slider"),
                                    colors = SliderDefaults.colors(
                                        thumbColor = MaterialTheme.colorScheme.primary,
                                        activeTrackColor = MaterialTheme.colorScheme.primary
                                    )
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Wobbliness (Wave Amplitude)",
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${String.format("%.1f", wavyWobbliness)} dp",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Slider(
                                    value = wavyWobbliness,
                                    onValueChange = { PanelPreferences.setWavyWobbliness(context, it) },
                                    valueRange = 0.5f..10.0f,
                                    steps = 18,
                                    modifier = Modifier.fillMaxWidth().testTag("wavy_wobbliness_slider"),
                                    colors = SliderDefaults.colors(
                                        thumbColor = MaterialTheme.colorScheme.primary,
                                        activeTrackColor = MaterialTheme.colorScheme.primary
                                    )
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Wavelength (Cycle Length)",
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${String.format("%.1f", wavyWavelength)} dp",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Slider(
                                    value = wavyWavelength,
                                    onValueChange = { PanelPreferences.setWavyWavelength(context, it) },
                                    valueRange = 10.0f..60.0f,
                                    steps = 24,
                                    modifier = Modifier.fillMaxWidth().testTag("wavy_wavelength_slider"),
                                    colors = SliderDefaults.colors(
                                        thumbColor = MaterialTheme.colorScheme.primary,
                                        activeTrackColor = MaterialTheme.colorScheme.primary
                                    )
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Thumb Size (Radius)",
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${String.format("%.1f", wavyThumbRadius)} dp",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Slider(
                                    value = wavyThumbRadius,
                                    onValueChange = { PanelPreferences.setWavyThumbRadius(context, it) },
                                    valueRange = 2.0f..12.0f,
                                    steps = 19,
                                    modifier = Modifier.fillMaxWidth().testTag("wavy_thumb_radius_slider"),
                                    colors = SliderDefaults.colors(
                                        thumbColor = MaterialTheme.colorScheme.primary,
                                        activeTrackColor = MaterialTheme.colorScheme.primary
                                    )
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Thumb Height",
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${String.format("%.1f", wavyThumbHeight)} dp",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Slider(
                                    value = wavyThumbHeight.coerceIn(2.0f, 40.0f),
                                    onValueChange = { PanelPreferences.setWavyThumbHeight(context, it) },
                                    valueRange = 2.0f..40.0f,
                                    steps = 75,
                                    modifier = Modifier.fillMaxWidth().testTag("wavy_thumb_height_slider"),
                                    colors = SliderDefaults.colors(
                                        thumbColor = MaterialTheme.colorScheme.primary,
                                        activeTrackColor = MaterialTheme.colorScheme.primary
                                    )
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Thumb Length",
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${String.format("%.1f", wavyThumbLength)} dp",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Slider(
                                    value = wavyThumbLength.coerceIn(2.0f, 40.0f),
                                    onValueChange = { PanelPreferences.setWavyThumbLength(context, it) },
                                    valueRange = 2.0f..40.0f,
                                    steps = 75,
                                    modifier = Modifier.fillMaxWidth().testTag("wavy_thumb_length_slider"),
                                    colors = SliderDefaults.colors(
                                        thumbColor = MaterialTheme.colorScheme.primary,
                                        activeTrackColor = MaterialTheme.colorScheme.primary
                                    )
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Wave Ripple Speed",
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${wavySpeed} ms",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Slider(
                                    value = wavySpeed.toFloat(),
                                    onValueChange = { PanelPreferences.setWavySpeed(context, it.toInt()) },
                                    valueRange = 300f..3000f,
                                    steps = 26,
                                    modifier = Modifier.fillMaxWidth().testTag("wavy_speed_slider"),
                                    colors = SliderDefaults.colors(
                                        thumbColor = MaterialTheme.colorScheme.primary,
                                        activeTrackColor = MaterialTheme.colorScheme.primary
                                    )
                                )
                            }
                        }

                        if (currentProgressBarStyle == ProgressBarStyle.STRAIGHT) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Active Track Thickness",
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${String.format("%.1f", straightThickness)} dp",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Slider(
                                    value = straightThickness,
                                    onValueChange = { PanelPreferences.setStraightThickness(context, it) },
                                    valueRange = 1.0f..12.0f,
                                    steps = 21,
                                    modifier = Modifier.fillMaxWidth().testTag("straight_thickness_slider"),
                                    colors = SliderDefaults.colors(
                                        thumbColor = MaterialTheme.colorScheme.primary,
                                        activeTrackColor = MaterialTheme.colorScheme.primary
                                    )
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Inactive Track Thickness",
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${String.format("%.1f", straightInactiveThickness)} dp",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Slider(
                                    value = straightInactiveThickness.coerceIn(1.0f, 16.0f),
                                    onValueChange = { PanelPreferences.setStraightInactiveTrackThickness(context, it) },
                                    valueRange = 1.0f..16.0f,
                                    steps = 14,
                                    modifier = Modifier.fillMaxWidth().testTag("straight_inactive_thickness_slider"),
                                    colors = SliderDefaults.colors(
                                        thumbColor = MaterialTheme.colorScheme.primary,
                                        activeTrackColor = MaterialTheme.colorScheme.primary
                                    )
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Slider Corner Radius",
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${straightCornerRadius.toInt()} dp",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Slider(
                                    value = straightCornerRadius,
                                    onValueChange = { PanelPreferences.setStraightCornerRadius(context, it) },
                                    valueRange = 0.0f..24.0f,
                                    steps = 23,
                                    modifier = Modifier.fillMaxWidth().testTag("straight_corner_radius_slider"),
                                    colors = SliderDefaults.colors(
                                        thumbColor = MaterialTheme.colorScheme.primary,
                                        activeTrackColor = MaterialTheme.colorScheme.primary
                                    )
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Thumb Size (Radius)",
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${String.format("%.1f", straightThumbRadius)} dp",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Slider(
                                    value = straightThumbRadius,
                                    onValueChange = { PanelPreferences.setStraightThumbRadius(context, it) },
                                    valueRange = 2.0f..12.0f,
                                    steps = 19,
                                    modifier = Modifier.fillMaxWidth().testTag("straight_thumb_radius_slider"),
                                    colors = SliderDefaults.colors(
                                        thumbColor = MaterialTheme.colorScheme.primary,
                                        activeTrackColor = MaterialTheme.colorScheme.primary
                                    )
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Thumb Height",
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${String.format("%.1f", straightThumbHeight)} dp",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Slider(
                                    value = straightThumbHeight.coerceIn(2.0f, 40.0f),
                                    onValueChange = { PanelPreferences.setStraightThumbHeight(context, it) },
                                    valueRange = 2.0f..40.0f,
                                    steps = 75,
                                    modifier = Modifier.fillMaxWidth().testTag("straight_thumb_height_slider"),
                                    colors = SliderDefaults.colors(
                                        thumbColor = MaterialTheme.colorScheme.primary,
                                        activeTrackColor = MaterialTheme.colorScheme.primary
                                    )
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Thumb Length",
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${String.format("%.1f", straightThumbLength)} dp",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Slider(
                                    value = straightThumbLength.coerceIn(2.0f, 40.0f),
                                    onValueChange = { PanelPreferences.setStraightThumbLength(context, it) },
                                    valueRange = 2.0f..40.0f,
                                    steps = 75,
                                    modifier = Modifier.fillMaxWidth().testTag("straight_thumb_length_slider"),
                                    colors = SliderDefaults.colors(
                                        thumbColor = MaterialTheme.colorScheme.primary,
                                        activeTrackColor = MaterialTheme.colorScheme.primary
                                    )
                                )
                            }
                        }

                        ExpressiveTextButton(
                            onClick = {
                                PanelPreferences.resetWavyParamsToDefault(context)
                                Toast.makeText(context, "Slider settings reset to defaults", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier
                                .align(Alignment.End)
                                .testTag("reset_wavy_params_button")
                        ) {
                            Text(
                                text = "Reset to Defaults",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    }
                }
            }
        }
    }
    }
    }

    // --- 5. PANEL CORNER STYLING CARDS ---

    // QS, QQS & Notifications Panel Corners Card
    val panelCornerStylingCard = @Composable { shape: androidx.compose.ui.graphics.Shape ->
        PinnableCardWrapper("panel_corner_styling_card", CustomizeCategory.QS_DESIGN, "Panel Corners") {
            SettingsCard(
                shape = shape
            ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .then(
                                if (collapseExpandOptions) Modifier.pinnableClickable { panelCornersExpanded = !panelCornersExpanded } else Modifier
                            ),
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
                                imageVector = Icons.Default.RoundedCorner,
                                contentDescription = null,
                                tint = com.example.ui.theme.settingsOptionIconTint(MaterialTheme.colorScheme.onPrimaryContainer),
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        SettingsTitleDescription(
                            title = "QS, QQS & Notifications Panel Corners",
                            description = "Customize inner and outer corner radii and toggle global panel corner sizing for Quick Settings, QQS and notification panels only.",
                            modifier = Modifier.weight(1f),
                            descriptionFontSize = 12.sp
                        )
                    }

                    if (collapseExpandOptions) {
                        val panelCornersChevron by animateFloatAsState(
                            targetValue = if (panelCornersExpanded) 180f else 0f,
                            animationSpec = ExpressiveMotion.spatialFast(),
                            label = "panel_corners_chevron"
                        )
                        ExpressiveIconButton(
                            onClick = { panelCornersExpanded = !panelCornersExpanded },
                            modifier = Modifier.size(36.dp).testTag("toggle_expand_panel_corners")
                        ) {
                            Icon(
                                imageVector = Icons.Default.ExpandMore,
                                contentDescription = if (panelCornersExpanded) "Collapse" else "Expand",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.graphicsLayer { rotationZ = panelCornersChevron }
                            )
                        }
                    }
                }

                AnimatedVisibility(
                    visible = !collapseExpandOptions || panelCornersExpanded,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SettingsTitleDescription(
                        title = "Global Corner Size",
                        description = "Sync inner corner size automatically with outer corner size",
                        modifier = Modifier.weight(1f),
                        titleFontSize = 13.sp,
                        titleFontWeight = FontWeight.SemiBold,
                        descriptionFontSize = 11.sp
                    )
                    Switch(
                        checked = panelGlobalCornerEnabled,
                        onCheckedChange = { PanelPreferences.setPanelGlobalCornerEnabled(context, it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MaterialTheme.colorScheme.primary,
                            checkedTrackColor = MaterialTheme.colorScheme.primaryContainer
                        ),
                        modifier = Modifier.testTag("panel_global_corner_toggle")
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Outer Corner Size",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                style = TextStyle(
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                    lineHeightStyle = LineHeightStyle(
                                        alignment = LineHeightStyle.Alignment.Center,
                                        trim = LineHeightStyle.Trim.Both
                                    )
                                )
                            )
                            Text(
                                text = "${panelOuterCorner.toInt()} dp",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                style = TextStyle(
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                    lineHeightStyle = LineHeightStyle(
                                        alignment = LineHeightStyle.Alignment.Center,
                                        trim = LineHeightStyle.Trim.Both
                                    )
                                )
                            )
                        }
                        Slider(
                            value = panelOuterCorner,
                            onValueChange = { PanelPreferences.setPanelOuterCorner(context, it) },
                            valueRange = 0.0f..36.0f,
                            steps = 36,
                            modifier = Modifier.fillMaxWidth().testTag("panel_outer_corner_slider"),
                            colors = SliderDefaults.colors(
                                thumbColor = MaterialTheme.colorScheme.primary,
                                activeTrackColor = MaterialTheme.colorScheme.primary
                            )
                        )
                    }

                    if (panelGlobalCornerEnabled) {
                        Text(
                            text = "Inner corner size is synced to outer corner size (${panelOuterCorner.toInt()} dp)",
                            fontSize = 11.5.sp,
                            lineHeight = SettingsTypographyDefaults.compactLineHeight(11.5.sp),
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                            style = SettingsTypographyDefaults.CompactTextStyle
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Inner Corner Size",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    style = TextStyle(
                                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                                        lineHeightStyle = LineHeightStyle(
                                            alignment = LineHeightStyle.Alignment.Center,
                                            trim = LineHeightStyle.Trim.Both
                                        )
                                    )
                                )
                                Text(
                                    text = "${panelInnerCorner.toInt()} dp",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    style = TextStyle(
                                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                                        lineHeightStyle = LineHeightStyle(
                                            alignment = LineHeightStyle.Alignment.Center,
                                            trim = LineHeightStyle.Trim.Both
                                        )
                                    )
                                )
                            }
                            Slider(
                                value = panelInnerCorner,
                                onValueChange = { PanelPreferences.setPanelInnerCorner(context, it) },
                                valueRange = 0.0f..36.0f,
                                steps = 36,
                                modifier = Modifier.fillMaxWidth().testTag("panel_inner_corner_slider"),
                                colors = SliderDefaults.colors(
                                    thumbColor = MaterialTheme.colorScheme.primary,
                                    activeTrackColor = MaterialTheme.colorScheme.primary
                                )
                            )
                        }
                    }
                }
                    }
                }
            }
        }
    }
    }

    val panelSidePaddingCard = @Composable { shape: androidx.compose.ui.graphics.Shape ->
        val sidePaddingTitle = stringResource(R.string.pref_panel_side_padding_title)
        val sidePaddingDesc = stringResource(R.string.pref_panel_side_padding_desc)
        PinnableCardWrapper("panel_side_padding_card", CustomizeCategory.QS_DESIGN, sidePaddingTitle) {
            SettingsCard(
                shape = shape,
                modifier = Modifier.testTag("panel_side_padding_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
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
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(com.example.ui.theme.settingsOptionIconBackground(MaterialTheme.colorScheme.primaryContainer)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AspectRatio,
                                    contentDescription = null,
                                    tint = com.example.ui.theme.settingsOptionIconTint(MaterialTheme.colorScheme.onPrimaryContainer),
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            SettingsTitleDescription(
                                title = sidePaddingTitle,
                                description = sidePaddingDesc,
                                modifier = Modifier.weight(1f),
                                descriptionFontSize = 12.sp
                            )
                        }

                        Text(
                            text = "${panelSidePadding.roundToInt()} dp",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.testTag("panel_side_padding_value"),
                            style = TextStyle(
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                                lineHeightStyle = LineHeightStyle(
                                    alignment = LineHeightStyle.Alignment.Center,
                                    trim = LineHeightStyle.Trim.Both
                                )
                            )
                        )
                    }

                    Slider(
                        value = panelSidePadding.coerceIn(0f, 32f),
                        onValueChange = { value ->
                            PanelPreferences.setPanelSidePadding(
                                context,
                                kotlin.math.round(value).coerceIn(0f, 32f)
                            )
                        },
                        valueRange = 0f..32f,
                        steps = 31,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("panel_side_padding_slider"),
                        colors = SliderDefaults.colors(
                            thumbColor = MaterialTheme.colorScheme.primary,
                            activeTrackColor = MaterialTheme.colorScheme.primary,
                            inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f)
                        )
                    )
                }
            }
        }
    }

    val removeNotificationSpacingCard = @Composable { shape: androidx.compose.ui.graphics.Shape ->
        val joinNotifTitle = stringResource(R.string.pref_remove_notification_spacing_title)
        val joinNotifDesc = stringResource(R.string.pref_remove_notification_spacing_desc)
        PinnableCardWrapper("remove_notification_spacing_card", CustomizeCategory.QS_DESIGN, joinNotifTitle) {
            SettingsCard(
                shape = shape,
                modifier = Modifier.testTag("remove_notification_spacing_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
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
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(com.example.ui.theme.settingsOptionIconBackground(MaterialTheme.colorScheme.primaryContainer)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.ViewAgenda,
                                contentDescription = null,
                                tint = com.example.ui.theme.settingsOptionIconTint(MaterialTheme.colorScheme.onPrimaryContainer),
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        SettingsTitleDescription(
                            title = joinNotifTitle,
                            description = joinNotifDesc,
                            modifier = Modifier.weight(1f),
                            descriptionFontSize = 12.sp
                        )
                    }

                    Switch(
                        checked = removeNotificationSpacing,
                        onCheckedChange = { PanelPreferences.setRemoveNotificationSpacing(context, it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                            checkedTrackColor = MaterialTheme.colorScheme.primary,
                            uncheckedThumbColor = MaterialTheme.colorScheme.outline,
                            uncheckedTrackColor = MaterialTheme.colorScheme.surface
                        ),
                        modifier = Modifier.testTag("remove_notification_spacing_toggle")
                    )
                }
            }
        }
    }

    val panelTopRimCard = @Composable { shape: androidx.compose.ui.graphics.Shape ->
        PinnableCardWrapper("panel_top_rim_card", CustomizeCategory.QS_DESIGN, "Panel Top Rim") {
            SettingsCard(
                shape = shape,
                modifier = Modifier.testTag("panel_top_rim_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .then(
                                    if (collapseExpandOptions) Modifier.pinnableClickable { panelTopRimExpanded = !panelTopRimExpanded } else Modifier
                                )
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(com.example.ui.theme.settingsOptionIconBackground(MaterialTheme.colorScheme.primaryContainer)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = com.example.ui.theme.settingsOptionIconTint(MaterialTheme.colorScheme.onPrimaryContainer),
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            SettingsTitleDescription(
                                title = "Panel Top Rim",
                                description = "Draw a rim highlight and top-to-bottom panel background gradient fading from top to bottom.",
                                descriptionFontSize = 12.sp
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (collapseExpandOptions) {
                                val topRimChevron by animateFloatAsState(
                                    targetValue = if (panelTopRimExpanded) 180f else 0f,
                                    animationSpec = ExpressiveMotion.spatialFast(),
                                    label = "panel_top_rim_chevron"
                                )
                                ExpressiveIconButton(
                                    onClick = { panelTopRimExpanded = !panelTopRimExpanded },
                                    modifier = Modifier.size(36.dp).testTag("toggle_expand_panel_top_rim")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ExpandMore,
                                        contentDescription = if (panelTopRimExpanded) "Collapse" else "Expand",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.graphicsLayer { rotationZ = topRimChevron }
                                    )
                                }
                            }

                            Switch(
                                checked = enablePanelTopRim,
                                onCheckedChange = { PanelPreferences.setEnablePanelTopRim(context, it) },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                    checkedTrackColor = MaterialTheme.colorScheme.primary,
                                    uncheckedThumbColor = MaterialTheme.colorScheme.outline,
                                    uncheckedTrackColor = MaterialTheme.colorScheme.surface
                                ),
                                modifier = Modifier.testTag("panel_top_rim_toggle")
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = !collapseExpandOptions || panelTopRimExpanded,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SettingsTitleDescription(
                                title = "Rim Sensitivity",
                                description = "Top highlight opacity (5% – 30%)",
                                titleFontSize = 13.sp,
                                titleFontWeight = FontWeight.SemiBold,
                                descriptionFontSize = 11.sp
                            )
                            Text(
                                text = "${topRimPercent}%",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.testTag("rim_sensitivity_value_text")
                            )
                        }
                        Slider(
                            value = topRimPercent.toFloat(),
                            onValueChange = {
                                PanelPreferences.setTopRimAlpha(context, kotlin.math.round(it).coerceIn(5f, 30f) / 100f)
                            },
                            valueRange = 5f..30f,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("rim_sensitivity_slider"),
                            colors = SliderDefaults.colors(
                                thumbColor = MaterialTheme.colorScheme.primary,
                                activeTrackColor = MaterialTheme.colorScheme.primary,
                                inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f)
                            )
                        )
                    }
                        }
                    }
                }
            }
        }
    }

    val panelBottomAccentCard = @Composable { shape: androidx.compose.ui.graphics.Shape ->
        PinnableCardWrapper("panel_bottom_accent_card", CustomizeCategory.QS_DESIGN, "Bottom Accent Line") {
            SettingsCard(
                shape = shape,
                modifier = Modifier.testTag("panel_bottom_accent_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .then(
                                    if (collapseExpandOptions) Modifier.pinnableClickable { panelBottomAccentExpanded = !panelBottomAccentExpanded } else Modifier
                                )
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(com.example.ui.theme.settingsOptionIconBackground(MaterialTheme.colorScheme.primaryContainer)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.BorderStyle,
                                    contentDescription = null,
                                    tint = com.example.ui.theme.settingsOptionIconTint(MaterialTheme.colorScheme.onPrimaryContainer),
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            SettingsTitleDescription(
                                title = "Bottom Accent Line",
                                description = "Draw an accent line curving along the bottom edge and corners of the QS and QQS panel.",
                                descriptionFontSize = 12.sp
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (collapseExpandOptions) {
                                val bottomAccentChevron by animateFloatAsState(
                                    targetValue = if (panelBottomAccentExpanded) 180f else 0f,
                                    animationSpec = ExpressiveMotion.spatialFast(),
                                    label = "panel_bottom_accent_chevron"
                                )
                                ExpressiveIconButton(
                                    onClick = { panelBottomAccentExpanded = !panelBottomAccentExpanded },
                                    modifier = Modifier.size(36.dp).testTag("toggle_expand_panel_bottom_accent")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ExpandMore,
                                        contentDescription = if (panelBottomAccentExpanded) "Collapse" else "Expand",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.graphicsLayer { rotationZ = bottomAccentChevron }
                                    )
                                }
                            }

                            Switch(
                                checked = enablePanelBottomAccentLine,
                                onCheckedChange = { PanelPreferences.setEnablePanelBottomAccentLine(context, it) },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                    checkedTrackColor = MaterialTheme.colorScheme.primary,
                                    uncheckedThumbColor = MaterialTheme.colorScheme.outline,
                                    uncheckedTrackColor = MaterialTheme.colorScheme.surface
                                ),
                                modifier = Modifier.testTag("panel_bottom_accent_toggle")
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = !collapseExpandOptions || panelBottomAccentExpanded,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SettingsTitleDescription(
                                title = "Line Thickness",
                                description = "Bottom accent stroke width (1.0dp – 14.0dp)",
                                titleFontSize = 13.sp,
                                titleFontWeight = FontWeight.SemiBold,
                                descriptionFontSize = 11.sp
                            )
                            Text(
                                text = String.format(java.util.Locale.US, "%.1fdp", panelBottomAccentThickness),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.testTag("panel_bottom_accent_thickness_value_text")
                            )
                        }
                        Slider(
                            value = panelBottomAccentThickness,
                            onValueChange = {
                                val snapped = (kotlin.math.round(it * 2f) / 2f).coerceIn(1.0f, 14.0f)
                                PanelPreferences.setPanelBottomAccentThickness(context, snapped)
                            },
                            valueRange = 1.0f..14.0f,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("panel_bottom_accent_thickness_slider"),
                            colors = SliderDefaults.colors(
                                thumbColor = MaterialTheme.colorScheme.primary,
                                activeTrackColor = MaterialTheme.colorScheme.primary,
                                inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f)
                            )
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        val lengthPercent = kotlin.math.round(panelBottomAccentLength * 100f).toInt().coerceIn(20, 100)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SettingsTitleDescription(
                                title = "Line Length",
                                description = "Horizontal span across bottom edge & corners (20% – 100%)",
                                titleFontSize = 13.sp,
                                titleFontWeight = FontWeight.SemiBold,
                                descriptionFontSize = 11.sp
                            )
                            Text(
                                text = "${lengthPercent}%",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.testTag("panel_bottom_accent_length_value_text")
                            )
                        }
                        Slider(
                            value = lengthPercent.toFloat(),
                            onValueChange = {
                                val snapped = kotlin.math.round(it).coerceIn(20f, 100f) / 100f
                                PanelPreferences.setPanelBottomAccentLength(context, snapped)
                            },
                            valueRange = 20f..100f,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("panel_bottom_accent_length_slider"),
                            colors = SliderDefaults.colors(
                                thumbColor = MaterialTheme.colorScheme.primary,
                                activeTrackColor = MaterialTheme.colorScheme.primary,
                                inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f)
                            )
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SettingsTitleDescription(
                                title = "Side Extension",
                                description = "Extend accent upward along left and right edges (0dp – 32dp)",
                                titleFontSize = 13.sp,
                                titleFontWeight = FontWeight.SemiBold,
                                descriptionFontSize = 11.sp
                            )
                            Text(
                                text = String.format(java.util.Locale.US, "%.1fdp", panelBottomAccentSideExt),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.testTag("panel_bottom_accent_side_ext_value_text")
                            )
                        }
                        Slider(
                            value = panelBottomAccentSideExt,
                            onValueChange = {
                                val snapped = (kotlin.math.round(it * 2f) / 2f).coerceIn(0.0f, 32.0f)
                                PanelPreferences.setPanelBottomAccentSideExt(context, snapped)
                            },
                            valueRange = 0.0f..32.0f,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("panel_bottom_accent_side_ext_slider"),
                            colors = SliderDefaults.colors(
                                thumbColor = MaterialTheme.colorScheme.primary,
                                activeTrackColor = MaterialTheme.colorScheme.primary,
                                inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f)
                            )
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        val alphaPercent = kotlin.math.round(panelBottomAccentAlpha * 100f).toInt().coerceIn(10, 100)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SettingsTitleDescription(
                                title = "Line Opacity",
                                description = "Accent line transparency (10% – 100%)",
                                titleFontSize = 13.sp,
                                titleFontWeight = FontWeight.SemiBold,
                                descriptionFontSize = 11.sp
                            )
                            Text(
                                text = "${alphaPercent}%",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.testTag("panel_bottom_accent_alpha_value_text")
                            )
                        }
                        Slider(
                            value = alphaPercent.toFloat(),
                            onValueChange = {
                                val snapped = kotlin.math.round(it).coerceIn(10f, 100f) / 100f
                                PanelPreferences.setPanelBottomAccentAlpha(context, snapped)
                            },
                            valueRange = 10f..100f,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("panel_bottom_accent_alpha_slider"),
                            colors = SliderDefaults.colors(
                                thumbColor = MaterialTheme.colorScheme.primary,
                                activeTrackColor = MaterialTheme.colorScheme.primary,
                                inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f)
                            )
                        )
                    }
                        }
                    }
                }
            }
        }
    }

    val tileTopRimCard = @Composable { shape: androidx.compose.ui.graphics.Shape ->
        PinnableCardWrapper("tile_top_rim_card", CustomizeCategory.QS_DESIGN, "Tile & Complication Top Rim") {
            SettingsCard(
                shape = shape,
                modifier = Modifier.testTag("tile_top_rim_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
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
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(com.example.ui.theme.settingsOptionIconBackground(MaterialTheme.colorScheme.primaryContainer)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = com.example.ui.theme.settingsOptionIconTint(MaterialTheme.colorScheme.onPrimaryContainer),
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            SettingsTitleDescription(
                                title = "Tile & Complication Top Rim",
                                description = "Draw a rim highlight and top-to-bottom background gradient on QS tiles and complications.",
                                descriptionFontSize = 12.sp
                            )
                        }

                        Switch(
                            checked = enableTileTopRim,
                            onCheckedChange = { PanelPreferences.setEnableTileTopRim(context, it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                checkedTrackColor = MaterialTheme.colorScheme.primary,
                                uncheckedThumbColor = MaterialTheme.colorScheme.outline,
                                uncheckedTrackColor = MaterialTheme.colorScheme.surface
                            ),
                            modifier = Modifier.testTag("tile_top_rim_toggle")
                        )
                    }

                    AnimatedVisibility(visible = enableTileTopRim) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    SettingsTitleDescription(
                                        title = "Rim Sensitivity",
                                        description = "Top highlight opacity (5% – 30%)",
                                        titleFontSize = 13.sp,
                                        titleFontWeight = FontWeight.SemiBold,
                                        descriptionFontSize = 11.sp
                                    )
                                    Text(
                                        text = "${topRimPercent}%",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Slider(
                                    value = topRimPercent.toFloat(),
                                    onValueChange = {
                                        PanelPreferences.setTopRimAlpha(context, kotlin.math.round(it).coerceIn(5f, 30f) / 100f)
                                    },
                                    valueRange = 5f..30f,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("tile_rim_sensitivity_slider"),
                                    colors = SliderDefaults.colors(
                                        thumbColor = MaterialTheme.colorScheme.primary,
                                        activeTrackColor = MaterialTheme.colorScheme.primary,
                                        inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f)
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    val clearAllFabCard = @Composable { shape: androidx.compose.ui.graphics.Shape ->
        var clearAllFabExpanded by rememberSaveable { mutableStateOf(false) }
        PinnableCardWrapper("clear_all_fab_card", CustomizeCategory.QS_DESIGN, "Clear All FAB Button") {
            SettingsCard(
                shape = shape,
                modifier = Modifier.testTag("clear_all_fab_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .then(
                                    if (collapseExpandOptions) Modifier.pinnableClickable { clearAllFabExpanded = !clearAllFabExpanded } else Modifier
                                )
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(com.example.ui.theme.settingsOptionIconBackground(MaterialTheme.colorScheme.primaryContainer)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.NotificationsOff,
                                    contentDescription = null,
                                    tint = com.example.ui.theme.settingsOptionIconTint(MaterialTheme.colorScheme.onPrimaryContainer),
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            SettingsTitleDescription(
                                title = "Clear All FAB Button",
                                description = "Replace the text pill clear all button with a customizable FAB button.",
                                descriptionFontSize = 12.sp
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (collapseExpandOptions) {
                                val fabChevron by animateFloatAsState(
                                    targetValue = if (clearAllFabExpanded) 180f else 0f,
                                    animationSpec = ExpressiveMotion.spatialFast(),
                                    label = "clear_fab_chevron"
                                )
                                ExpressiveIconButton(
                                    onClick = { clearAllFabExpanded = !clearAllFabExpanded },
                                    modifier = Modifier
                                        .size(36.dp)
                                        .testTag("toggle_expand_clear_all_fab")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ExpandMore,
                                        contentDescription = if (clearAllFabExpanded) "Collapse" else "Expand",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.graphicsLayer { rotationZ = fabChevron }
                                    )
                                }
                            }

                            Switch(
                                checked = useClearAllFab,
                                onCheckedChange = { PanelPreferences.setUseClearAllFab(context, it) },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                    checkedTrackColor = MaterialTheme.colorScheme.primary,
                                    uncheckedThumbColor = MaterialTheme.colorScheme.outline,
                                    uncheckedTrackColor = MaterialTheme.colorScheme.surface
                                ),
                                modifier = Modifier.testTag("use_clear_all_fab_toggle")
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = !collapseExpandOptions || clearAllFabExpanded,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            if (useClearAllFab) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                                // 1. FAB Alignment Position
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = "FAB Position",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        val allPositions = ClearAllFabPosition.entries
                                        allPositions.forEach { pos ->
                                            ExpressiveSegmentedFilterChip(
                                                item = pos,
                                                items = allPositions,
                                                selectedItem = clearAllFabPosition,
                                                onClick = { PanelPreferences.setClearAllFabPosition(context, pos) },
                                                label = { Text(pos.label, fontSize = 11.sp) },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                                    containerColor = MaterialTheme.colorScheme.background,
                                                    labelColor = MaterialTheme.colorScheme.onSurface
                                                ),
                                                modifier = Modifier.testTag("clear_all_fab_pos_${pos.id}")
                                            )
                                        }
                                    }
                                }

                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                                // 2. Custom FAB Shape Selection (XML Paths from QsShapeManager)
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        SettingsTitleDescription(
                                            title = "FAB Shape (XML Paths)",
                                            description = "Tile-style vector XML shapes applied to the FAB",
                                            modifier = Modifier.weight(1f),
                                            titleFontSize = 13.sp,
                                            descriptionFontSize = 11.sp
                                        )
                                        ExpressiveOutlinedButton(
                                            onClick = { showFabImportDialog = true },
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            modifier = Modifier.testTag("import_fab_xml_shape_button"),
                                            colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
                                                containerColor = com.example.ui.theme.getSettingsScreenBackgroundColor(isSystemInDarkTheme())
                                            )
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Add,
                                                contentDescription = "Add Shape",
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = "Add Shape",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(start = 4.dp)
                                            )
                                        }
                                    }
                                    ShapeSelectorRow(
                                        title = "",
                                        description = "",
                                        currentShapeId = clearAllFabShapeId,
                                        onSelectShape = { PanelPreferences.setClearAllFabShapeId(context, it) },
                                        allShapes = allShapes,
                                        testTagPrefix = "clear_all_fab_shape"
                                    )
                                }
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                            // Single Unified Clear All Icon Selection
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                SettingsTitleDescription(
                                    title = "Clear All Icon",
                                    description = "Choose the icon displayed on the Clear All button",
                                    titleFontSize = 13.sp,
                                    descriptionFontSize = 11.sp
                                )
                                val allIcons = ClearAllFabIcon.entries
                                ExpressiveFourColScrollChooser(
                                    items = allIcons,
                                    selectedItem = clearAllFabIcon,
                                    itemKey = { it.id },
                                    itemLabel = { it.label },
                                    itemTestTag = { "clear_all_icon_choice_${it.id}" },
                                    onSelect = { PanelPreferences.setClearAllFabIcon(context, it) },
                                    listTestTag = "clear_all_icon_chooser_row"
                                ) { iconItem, isSelected ->
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (isSelected) MaterialTheme.colorScheme.onPrimary
                                                else MaterialTheme.colorScheme.primaryContainer
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            painter = androidx.compose.ui.res.painterResource(id = iconItem.drawableRes),
                                            contentDescription = iconItem.label,
                                            tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val showMediaInNotifContainerCard = @Composable { shape: androidx.compose.ui.graphics.Shape ->
        PinnableCardWrapper("show_media_in_notif_container_card", CustomizeCategory.QS_DESIGN, "Music Player Notification") {
            SettingsCard(
                shape = shape,
                modifier = Modifier.testTag("show_media_in_notif_container_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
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
                                imageVector = Icons.Default.GraphicEq,
                                contentDescription = null,
                                tint = com.example.ui.theme.settingsOptionIconTint(MaterialTheme.colorScheme.onPrimaryContainer),
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        SettingsTitleDescription(
                            title = "Media Player Style",
                            description = "Select media player notification style",
                            descriptionFontSize = 12.sp
                        )
                    }

                    val currentOption = when {
                        !showMediaInNotifContainer -> "Android 11"
                        mediaNotificationStyle == MediaNotificationStyle.COMPACT -> "Android 6"
                        else -> "Android 10"
                    }

                    val allOptions = listOf("Android 11", "Android 10", "Android 6")

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        allOptions.forEach { option ->
                            val isSelected = (currentOption == option)
                            ExpressiveSegmentedFilterChip(
                                item = option,
                                items = allOptions,
                                selectedItem = currentOption,
                                onClick = {
                                    when (option) {
                                        "Android 11" -> {
                                            PanelPreferences.setShowMediaInNotificationContainer(context, false)
                                            PanelPreferences.setMediaNotificationStyle(context, MediaNotificationStyle.ANDROID_10)
                                        }
                                        "Android 10" -> {
                                            PanelPreferences.setShowMediaInNotificationContainer(context, true)
                                            PanelPreferences.setMediaNotificationStyle(context, MediaNotificationStyle.ANDROID_10)
                                        }
                                        "Android 6" -> {
                                            PanelPreferences.setShowMediaInNotificationContainer(context, true)
                                            PanelPreferences.setMediaNotificationStyle(context, MediaNotificationStyle.COMPACT)
                                        }
                                    }
                                },
                                label = {
                                    Text(
                                        text = option,
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        style = TextStyle(
                                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                                            lineHeightStyle = LineHeightStyle(
                                                alignment = LineHeightStyle.Alignment.Center,
                                                trim = LineHeightStyle.Trim.Both
                                            )
                                        )
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = com.example.ui.theme.getSettingsScreenBackgroundColor(isSystemInDarkTheme()),
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    labelColor = MaterialTheme.colorScheme.onSurface
                                )
                            )
                        }
                    }
                }
            }
        }
    }

    val compactMediaNotificationCard = showMediaInNotifContainerCard

    val footerIconBackgroundCard = @Composable { shape: androidx.compose.ui.graphics.Shape ->
        PinnableCardWrapper("footer_icon_background_card", CustomizeCategory.QS_DESIGN, "Footer Icon Backgrounds") {
            SettingsCard(
                shape = shape,
                modifier = Modifier.testTag("footer_icon_background_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .then(
                                    if (collapseExpandOptions) Modifier.pinnableClickable { footerIconBgExpanded = !footerIconBgExpanded } else Modifier
                                )
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(com.example.ui.theme.settingsOptionIconBackground(MaterialTheme.colorScheme.primaryContainer)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Tune,
                                    contentDescription = null,
                                    tint = com.example.ui.theme.settingsOptionIconTint(MaterialTheme.colorScheme.onPrimaryContainer),
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            SettingsTitleDescription(
                                title = "Footer Icon Backgrounds",
                                description = "Enable M3 rounded backgrounds for QS footer action buttons with 10dp outer and 3dp inner corners.",
                                modifier = Modifier.weight(1f),
                                descriptionFontSize = 12.sp
                            )
                        }

                        if (collapseExpandOptions) {
                            val footerBgChevron by animateFloatAsState(
                                targetValue = if (footerIconBgExpanded) 180f else 0f,
                                animationSpec = ExpressiveMotion.spatialFast(),
                                label = "footer_icon_bg_chevron"
                            )
                            ExpressiveIconButton(
                                onClick = { footerIconBgExpanded = !footerIconBgExpanded },
                                modifier = Modifier.size(36.dp).testTag("toggle_expand_footer_icon_bg")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ExpandMore,
                                    contentDescription = if (footerIconBgExpanded) "Collapse" else "Expand",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.graphicsLayer { rotationZ = footerBgChevron }
                                )
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = !collapseExpandOptions || footerIconBgExpanded,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                    val footerIconBgEnabled by PanelPreferences.footerIconBackground.collectAsState()
                    val footerOuterSpacingEnabled by PanelPreferences.footerOuterSpacing.collectAsState()

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Enable Footer Icon Backgrounds",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Switch(
                            checked = footerIconBgEnabled,
                            onCheckedChange = { PanelPreferences.setFooterIconBackground(context, it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                checkedTrackColor = MaterialTheme.colorScheme.primary,
                                uncheckedThumbColor = MaterialTheme.colorScheme.outline,
                                uncheckedTrackColor = MaterialTheme.colorScheme.surface
                            ),
                            modifier = Modifier.testTag("footer_icon_bg_toggle")
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SettingsTitleDescription(
                            title = "Outer 3dp Spacing Between Buttons",
                            description = "Adds 3dp spacing with 3dp inner corners. When disabled, spacing and inner corners are 0dp.",
                            modifier = Modifier.weight(1f),
                            titleFontSize = 13.sp,
                            titleFontWeight = FontWeight.Medium,
                            descriptionFontSize = 11.5.sp
                        )
                        Switch(
                            checked = footerOuterSpacingEnabled,
                            onCheckedChange = { PanelPreferences.setFooterOuterSpacing(context, it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                checkedTrackColor = MaterialTheme.colorScheme.primary,
                                uncheckedThumbColor = MaterialTheme.colorScheme.outline,
                                uncheckedTrackColor = MaterialTheme.colorScheme.surface
                            ),
                            modifier = Modifier.testTag("footer_outer_spacing_toggle")
                        )
                    }

                    if (footerIconBgEnabled) {
                        val footerOuterCorner by PanelPreferences.footerOuterCorner.collectAsState()
                        val footerInnerCorner by PanelPreferences.footerInnerCorner.collectAsState()
                        val footerSpacing by PanelPreferences.footerSpacing.collectAsState()

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                        // 1. Outer Corner Radius Slider
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SettingsTitleDescription(
                                    title = "Outer Corner Radius",
                                    description = "Exposed ends corner curvature",
                                    titleFontSize = 13.sp,
                                    titleFontWeight = FontWeight.SemiBold,
                                    descriptionFontSize = 11.sp
                                )
                                Text(
                                    text = "${footerOuterCorner.toInt()} dp",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Slider(
                                value = footerOuterCorner,
                                onValueChange = { PanelPreferences.setFooterOuterCorner(context, Math.round(it).toFloat()) },
                                valueRange = 0f..24f,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("footer_outer_corner_slider"),
                                colors = SliderDefaults.colors(
                                    thumbColor = MaterialTheme.colorScheme.primary,
                                    activeTrackColor = MaterialTheme.colorScheme.primary,
                                    inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f)
                                )
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                        // 2. Inner Corner Radius Slider
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SettingsTitleDescription(
                                    title = "Inner Corner Radius",
                                    description = "Adjacent inner edges curvature",
                                    titleFontSize = 13.sp,
                                    titleFontWeight = FontWeight.SemiBold,
                                    descriptionFontSize = 11.sp
                                )
                                Text(
                                    text = "${footerInnerCorner.toInt()} dp",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Slider(
                                value = footerInnerCorner,
                                onValueChange = { PanelPreferences.setFooterInnerCorner(context, Math.round(it).toFloat()) },
                                valueRange = 0f..20f,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("footer_inner_corner_slider"),
                                colors = SliderDefaults.colors(
                                    thumbColor = MaterialTheme.colorScheme.primary,
                                    activeTrackColor = MaterialTheme.colorScheme.primary,
                                    inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f)
                                )
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                        // 3. Spacing Between Buttons Slider
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SettingsTitleDescription(
                                    title = "Button Spacing",
                                    description = "Gap between footer button backgrounds",
                                    titleFontSize = 13.sp,
                                    titleFontWeight = FontWeight.SemiBold,
                                    descriptionFontSize = 11.sp
                                )
                                Text(
                                    text = "${footerSpacing.toInt()} dp",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Slider(
                                value = footerSpacing,
                                onValueChange = { PanelPreferences.setFooterSpacing(context, Math.round(it).toFloat()) },
                                valueRange = 0f..20f,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("footer_spacing_slider"),
                                colors = SliderDefaults.colors(
                                    thumbColor = MaterialTheme.colorScheme.primary,
                                    activeTrackColor = MaterialTheme.colorScheme.primary,
                                    inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f)
                                )
                            )
                        }
                    }
                        }
                    }
                }
            }
        }
    }

    val frostedGlassCard = @Composable { shape: androidx.compose.ui.graphics.Shape ->
        if (isAndroid16FrostedGlassSupported()) {
            PinnableCardWrapper("frosted_glass_panel_card", CustomizeCategory.QS_DESIGN, "Glass Backdrop Effect") {
            SettingsCard(
                shape = shape,
                modifier = Modifier.testTag("frosted_glass_panel_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .then(
                                    if (collapseExpandOptions) Modifier.pinnableClickable { frostedGlassExpanded = !frostedGlassExpanded } else Modifier
                                )
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(com.example.ui.theme.settingsOptionIconBackground(MaterialTheme.colorScheme.primaryContainer)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = com.example.ui.theme.settingsOptionIconTint(MaterialTheme.colorScheme.onPrimaryContainer),
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            SettingsTitleDescription(
                                title = "Glass Backdrop Effect",
                                description = "Choose between Frosted Glass blur or optical Liquid Glass refraction for QS panels, notifications, and surface cards.",
                                modifier = Modifier.weight(1f),
                                descriptionFontSize = 12.sp
                            )
                        }

                        if (collapseExpandOptions) {
                            val frostedGlassChevron by animateFloatAsState(
                                targetValue = if (frostedGlassExpanded) 180f else 0f,
                                animationSpec = ExpressiveMotion.spatialFast(),
                                label = "frosted_glass_chevron"
                            )
                            ExpressiveIconButton(
                                onClick = { frostedGlassExpanded = !frostedGlassExpanded },
                                modifier = Modifier.size(36.dp).testTag("toggle_expand_frosted_glass")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ExpandMore,
                                    contentDescription = if (frostedGlassExpanded) "Collapse" else "Expand",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.graphicsLayer { rotationZ = frostedGlassChevron }
                                )
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = !collapseExpandOptions || frostedGlassExpanded,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                    val glassMode by PanelPreferences.glassBackdropMode.collectAsState()
                    val blurOnlyBehindQsCard by PanelPreferences.blurOnlyBehindQsCard.collectAsState()
                    val notificationBlurEnabled by PanelPreferences.enableNotificationBlur.collectAsState()
                    val glassPerformanceMode by PanelPreferences.glassPerformanceMode.collectAsState()
                    val containerBlurRadiusDp by PanelPreferences.containerBlurRadiusDp.collectAsState()
                    val qsTransparency by PanelPreferences.qsTransparency.collectAsState()
                    val notificationTransparency by PanelPreferences.notificationTransparency.collectAsState()
                    val refractionSensitivity by PanelPreferences.glassRefractionSensitivity.collectAsState()
                    val bevelSensitivity by PanelPreferences.glassBevelSensitivity.collectAsState()
                    val refractionStyle by PanelPreferences.refractionStyle.collectAsState()
                    val refractionScale by PanelPreferences.glassRefractionScale.collectAsState()
                    val refractionDispersion by PanelPreferences.glassRefractionDispersion.collectAsState()
                    val refractionCustomParam by PanelPreferences.glassRefractionCustomParam.collectAsState()
                    val diamondCrossedCut by PanelPreferences.diamondCrossedCut.collectAsState()
                    val qsTransparencyPercent = kotlin.math.round(qsTransparency * 100f).toInt().coerceIn(0, 100)
                    val notificationTransparencyPercent = kotlin.math.round(notificationTransparency * 100f).toInt().coerceIn(0, 100)
                    val blurPercent = kotlin.math.round((containerBlurRadiusDp / 60f) * 100f).toInt().coerceIn(0, 100)
                    val refractionPercent = kotlin.math.round(refractionSensitivity * 100f).toInt().coerceIn(10, 100)
                    val bevelPercent = kotlin.math.round(bevelSensitivity * 100f).toInt().coerceIn(0, 100)
                    val scalePercent = kotlin.math.round(refractionScale * 100f).toInt().coerceIn(10, 100)
                    val dispersionPercent = kotlin.math.round(refractionDispersion * 100f).toInt().coerceIn(0, 100)
                    val customParamPercent = kotlin.math.round(refractionCustomParam * 100f).toInt().coerceIn(0, 100)

                    val modes = GlassBackdropMode.entries
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        modes.forEachIndexed { index, mode ->
                            val isSelected = glassMode == mode
                            val segInteraction = remember { MutableInteractionSource() }
                            val segPress = rememberExpressivePressProgress(segInteraction)
                            val segScale = lerp(1f, 0.93f, segPress).coerceIn(0.84f, 1.07f)
                            val segmentShape = SegmentedButtonShapes.animateShape(
                                index = index,
                                count = modes.size,
                                isSelected = isSelected,
                                pressProgress = segPress,
                                pressedCorner = 10.dp
                            )
                            val segColor by animateColorAsState(
                                targetValue = settingsChooserContainerColor(isSelected),
                                animationSpec = ExpressiveMotion.effectsFast(),
                                label = "glass_mode_bg"
                            )
                            Surface(
                                onClick = { PanelPreferences.setGlassBackdropMode(context, mode) },
                                shape = segmentShape,
                                color = segColor,
                                border = settingsChooserBorder(isSelected),
                                interactionSource = segInteraction,
                                modifier = Modifier
                                    .weight(1f)
                                    .graphicsLayer {
                                        scaleX = segScale
                                        scaleY = segScale
                                    }
                                    .heightIn(min = 48.dp)
                                    .testTag("glass_mode_${mode.id}")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = mode.label,
                                        fontSize = 12.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = settingsChooserTitleColor(isSelected),
                                        style = TextStyle(
                                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                                            lineHeightStyle = LineHeightStyle(
                                                alignment = LineHeightStyle.Alignment.Center,
                                                trim = LineHeightStyle.Trim.Both
                                            )
                                        )
                                    )
                                }
                            }
                        }
                    }

                    var refractionControlsExpanded by rememberSaveable { mutableStateOf(true) }
                    var blurSensitivityExpanded by rememberSaveable { mutableStateOf(true) }
                    var transparencyExpanded by rememberSaveable { mutableStateOf(true) }

                    AnimatedVisibility(
                        visible = glassMode == GlassBackdropMode.LIQUID,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                                // Refraction Style Selector Grid (Liquid + 13 patterned optical styles)
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Refraction Style",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = refractionStyle.label,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.testTag("selected_refraction_style_label")
                                        )
                                    }

                                    val styleRows = RefractionStyle.entries.chunked(4)
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        styleRows.forEachIndexed { rowIndex, rowStyles ->
                                            val isFirstRow = rowIndex == 0
                                            val isLastRow = rowIndex == styleRows.lastIndex
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                rowStyles.forEachIndexed { colIndex, style ->
                                                    val isSelected = refractionStyle == style
                                                    val isFirstCol = colIndex == 0
                                                    val isLastCol = colIndex == rowStyles.lastIndex
                                                    val chipShape = if (isSelected) {
                                                        CircleShape
                                                    } else {
                                                        RoundedCornerShape(
                                                            topStart = if (isFirstRow && isFirstCol) 16.dp else 4.dp,
                                                            topEnd = if (isFirstRow && isLastCol) 16.dp else 4.dp,
                                                            bottomStart = if (isLastRow && isFirstCol) 16.dp else 4.dp,
                                                            bottomEnd = if (isLastRow && isLastCol) 16.dp else 4.dp
                                                        )
                                                    }
                                                    Surface(
                                                        onClick = { PanelPreferences.setRefractionStyle(context, style) },
                                                        shape = chipShape,
                                                        color = if (isSelected) {
                                                            ExpressiveTheme.colors.selectorSelected
                                                        } else {
                                                            ExpressiveTheme.colors.nestedElementSurface
                                                        },
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .heightIn(min = 48.dp)
                                                            .testTag("refraction_style_${style.id}")
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .padding(horizontal = 6.dp, vertical = 12.dp),
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            Text(
                                                                text = style.label,
                                                                fontSize = 11.5.sp,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis,
                                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                                color = if (isSelected) {
                                                                    MaterialTheme.colorScheme.onPrimary
                                                                } else {
                                                                    MaterialTheme.colorScheme.onSurface
                                                                },
                                                                style = TextStyle(
                                                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                                                    lineHeightStyle = LineHeightStyle(
                                                                        alignment = LineHeightStyle.Alignment.Center,
                                                                        trim = LineHeightStyle.Trim.Both
                                                                    )
                                                                )
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            val hasLiquidControls = glassMode == GlassBackdropMode.LIQUID
                            val hasBlurControls = glassMode != GlassBackdropMode.OFF
                            val refractionCardShape = ExpressiveCardShapes.TopCard
                            val blurCardShape = if (hasLiquidControls) {
                                ExpressiveCardShapes.CenterCard
                            } else {
                                ExpressiveCardShapes.TopCard
                            }
                            val transparencyCardShape = if (!hasBlurControls) {
                                ExpressiveCardShapes.SingleCard
                            } else {
                                ExpressiveCardShapes.BottomCard
                            }

                            // Grouped expandable/collapsible slider cards (4dp spacing, 16dp outer / 4dp inner corners)
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("glass_controls_grouped_stack"),
                                verticalArrangement = Arrangement.spacedBy(com.example.ui.theme.settingsCardSpacing())
                            ) {
                                AnimatedVisibility(
                                    visible = hasLiquidControls,
                                    enter = fadeIn() + expandVertically(),
                                    exit = fadeOut() + shrinkVertically()
                                ) {
                                    // Active Style Sliders (Strength, Scale, Chromatic Dispersion, & Style-Specific Controls)
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(refractionCardShape)
                                            .background(ExpressiveTheme.colors.nestedElementSurface)
                                            .testTag("glass_refraction_controls_card")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .clickable { refractionControlsExpanded = !refractionControlsExpanded }
                                                .padding(horizontal = 14.dp, vertical = 10.dp)
                                                .testTag("glass_refraction_controls_header"),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            SettingsTitleDescription(
                                                title = "Refraction Controls (${refractionStyle.label})",
                                                description = "Strength $refractionPercent% • Bevel $bevelPercent% • Scale $scalePercent% • Prism $dispersionPercent%",
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .padding(end = 8.dp),
                                                titleFontSize = 13.sp,
                                                descriptionFontSize = 11.sp
                                            )
                                            Icon(
                                                imageVector = if (refractionControlsExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                                contentDescription = if (refractionControlsExpanded) {
                                                    "Collapse refraction controls"
                                                } else {
                                                    "Expand refraction controls"
                                                },
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }

                                        AnimatedVisibility(
                                            visible = refractionControlsExpanded,
                                            enter = fadeIn() + expandVertically(),
                                            exit = fadeOut() + shrinkVertically()
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(start = 14.dp, end = 14.dp, bottom = 12.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        SettingsTitleDescription(
                                                            title = "Refraction Sensitivity (${refractionStyle.label})",
                                                            description = "Optical lens warp & edge distortion strength (10% – 100%)",
                                                            modifier = Modifier.weight(1f),
                                                            titleFontSize = 13.sp,
                                                            descriptionFontSize = 11.sp
                                                        )
                                                        Text(
                                                            text = "$refractionPercent%",
                                                            fontSize = 13.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = MaterialTheme.colorScheme.primary,
                                                            modifier = Modifier.testTag("glass_refraction_sensitivity_value")
                                                        )
                                                    }
                                                    Slider(
                                                        value = refractionPercent.toFloat(),
                                                        onValueChange = {
                                                            PanelPreferences.setGlassRefractionSensitivity(
                                                                context,
                                                                kotlin.math.round(it).coerceIn(10f, 100f) / 100f
                                                            )
                                                        },
                                                        valueRange = 10f..100f,
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .testTag("glass_refraction_sensitivity_slider"),
                                                        colors = SliderDefaults.colors(
                                                            thumbColor = MaterialTheme.colorScheme.primary,
                                                            activeTrackColor = MaterialTheme.colorScheme.primary,
                                                            inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f)
                                                        )
                                                    )
                                                }

                                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        SettingsTitleDescription(
                                                            title = "Bevel Sensitivity",
                                                            description = "Edge bevel chamfer warp, Fresnel rim glow, and caustic highlights (0% – 100%)",
                                                            modifier = Modifier.weight(1f),
                                                            titleFontSize = 13.sp,
                                                            descriptionFontSize = 11.sp
                                                        )
                                                        Text(
                                                            text = "$bevelPercent%",
                                                            fontSize = 13.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = MaterialTheme.colorScheme.primary,
                                                            modifier = Modifier.testTag("glass_bevel_sensitivity_value")
                                                        )
                                                    }
                                                    Slider(
                                                        value = bevelPercent.toFloat(),
                                                        onValueChange = {
                                                            PanelPreferences.setGlassBevelSensitivity(
                                                                context,
                                                                kotlin.math.round(it).coerceIn(0f, 100f) / 100f
                                                            )
                                                        },
                                                        valueRange = 0f..100f,
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .testTag("glass_bevel_sensitivity_slider"),
                                                        colors = SliderDefaults.colors(
                                                            thumbColor = MaterialTheme.colorScheme.primary,
                                                            activeTrackColor = MaterialTheme.colorScheme.primary,
                                                            inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f)
                                                        )
                                                    )
                                                }

                                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        SettingsTitleDescription(
                                                            title = "Pattern Scale (${refractionStyle.label})",
                                                            description = if (refractionStyle == RefractionStyle.LIQUID) {
                                                                "Peripheral bezel & dome curvature size (10% – 100%)"
                                                            } else {
                                                                "Cell, rib, or wave size for ${refractionStyle.label} refraction (10% – 100%)"
                                                            },
                                                            modifier = Modifier.weight(1f),
                                                            titleFontSize = 13.sp,
                                                            descriptionFontSize = 11.sp
                                                        )
                                                        Text(
                                                            text = "$scalePercent%",
                                                            fontSize = 13.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = MaterialTheme.colorScheme.primary,
                                                            modifier = Modifier.testTag("glass_refraction_scale_value")
                                                        )
                                                    }
                                                    Slider(
                                                        value = scalePercent.toFloat(),
                                                        onValueChange = {
                                                            PanelPreferences.setRefractionStyleScale(
                                                                context,
                                                                refractionStyle,
                                                                kotlin.math.round(it).coerceIn(10f, 100f) / 100f
                                                            )
                                                        },
                                                        valueRange = 10f..100f,
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .testTag("glass_refraction_scale_slider"),
                                                        colors = SliderDefaults.colors(
                                                            thumbColor = MaterialTheme.colorScheme.primary,
                                                            activeTrackColor = MaterialTheme.colorScheme.primary,
                                                            inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f)
                                                        )
                                                    )
                                                }

                                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        SettingsTitleDescription(
                                                            title = "Chromatic Split (${refractionStyle.label})",
                                                            description = "RGB prism color separation intensity (0% – 100%)",
                                                            modifier = Modifier.weight(1f),
                                                            titleFontSize = 13.sp,
                                                            descriptionFontSize = 11.sp
                                                        )
                                                        Text(
                                                            text = "$dispersionPercent%",
                                                            fontSize = 13.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = MaterialTheme.colorScheme.primary,
                                                            modifier = Modifier.testTag("glass_refraction_dispersion_value")
                                                        )
                                                    }
                                                    Slider(
                                                        value = dispersionPercent.toFloat(),
                                                        onValueChange = {
                                                            PanelPreferences.setRefractionStyleDispersion(
                                                                context,
                                                                refractionStyle,
                                                                kotlin.math.round(it).coerceIn(0f, 100f) / 100f
                                                            )
                                                        },
                                                        valueRange = 0f..100f,
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .testTag("glass_refraction_dispersion_slider"),
                                                        colors = SliderDefaults.colors(
                                                            thumbColor = MaterialTheme.colorScheme.primary,
                                                            activeTrackColor = MaterialTheme.colorScheme.primary,
                                                            inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f)
                                                        )
                                                    )
                                                }

                                                val styleCustomTitle = refractionStyle.customSliderTitle
                                                if (styleCustomTitle != null) {
                                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            SettingsTitleDescription(
                                                                title = styleCustomTitle,
                                                                description = refractionStyle.customSliderDescription.orEmpty(),
                                                                modifier = Modifier.weight(1f),
                                                                titleFontSize = 13.sp,
                                                                descriptionFontSize = 11.sp
                                                            )
                                                            Text(
                                                                text = "$customParamPercent%",
                                                                fontSize = 13.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                color = MaterialTheme.colorScheme.primary,
                                                                modifier = Modifier.testTag("glass_refraction_custom_param_value")
                                                            )
                                                        }
                                                        Slider(
                                                            value = customParamPercent.toFloat(),
                                                            onValueChange = {
                                                                PanelPreferences.setRefractionStyleCustomParam(
                                                                    context,
                                                                    refractionStyle,
                                                                    kotlin.math.round(it).coerceIn(0f, 100f) / 100f
                                                                )
                                                            },
                                                            valueRange = 0f..100f,
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .testTag("glass_refraction_custom_param_slider"),
                                                            colors = SliderDefaults.colors(
                                                                thumbColor = MaterialTheme.colorScheme.primary,
                                                                activeTrackColor = MaterialTheme.colorScheme.primary,
                                                                inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f)
                                                            )
                                                        )
                                                    }
                                                }

                                                if (refractionStyle == RefractionStyle.DIAMOND) {
                                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .heightIn(min = 48.dp)
                                                            .clip(RoundedCornerShape(12.dp))
                                                            .clickable {
                                                                PanelPreferences.setDiamondCrossedCut(context, !diamondCrossedCut)
                                                            }
                                                            .padding(vertical = 4.dp),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        SettingsTitleDescription(
                                                            title = "Crossed (+) Cut Inside",
                                                            description = "Add internal \"+\" prism cut refraction inside each diamond",
                                                            modifier = Modifier
                                                                .weight(1f)
                                                                .padding(end = 12.dp),
                                                            titleFontSize = 13.sp,
                                                            descriptionFontSize = 11.sp
                                                        )
                                                        Switch(
                                                            checked = diamondCrossedCut,
                                                            onCheckedChange = {
                                                                PanelPreferences.setDiamondCrossedCut(context, it)
                                                            },
                                                            modifier = Modifier.testTag("glass_refraction_diamond_crossed_toggle")
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                AnimatedVisibility(
                                    visible = hasBlurControls,
                                    enter = fadeIn() + expandVertically(),
                                    exit = fadeOut() + shrinkVertically()
                                ) {
                                    // Blur Sensitivity Card
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(blurCardShape)
                                            .background(ExpressiveTheme.colors.nestedElementSurface)
                                            .testTag("frosted_glass_blur_sensitivity_card")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .clickable { blurSensitivityExpanded = !blurSensitivityExpanded }
                                                .padding(horizontal = 14.dp, vertical = 10.dp)
                                                .testTag("frosted_glass_blur_sensitivity_header"),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            SettingsTitleDescription(
                                                title = "Blur Sensitivity",
                                                description = "Backdrop blur intensity (0% – 100%)",
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .padding(end = 8.dp),
                                                titleFontSize = 13.sp,
                                                descriptionFontSize = 11.sp
                                            )
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "$blurPercent%",
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.testTag("frosted_glass_blur_sensitivity_value")
                                                )
                                                Icon(
                                                    imageVector = if (blurSensitivityExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                                    contentDescription = if (blurSensitivityExpanded) {
                                                        "Collapse blur sensitivity"
                                                    } else {
                                                        "Expand blur sensitivity"
                                                    },
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }

                                        AnimatedVisibility(
                                            visible = blurSensitivityExpanded,
                                            enter = fadeIn() + expandVertically(),
                                            exit = fadeOut() + shrinkVertically()
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(start = 14.dp, end = 14.dp, bottom = 12.dp)
                                            ) {
                                                Slider(
                                                    value = blurPercent.toFloat(),
                                                    onValueChange = {
                                                        PanelPreferences.setContainerBlurRadiusDp(
                                                            context,
                                                            (kotlin.math.round(it).coerceIn(0f, 100f) / 100f) * 60f
                                                        )
                                                    },
                                                    valueRange = 0f..100f,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .testTag("frosted_glass_blur_sensitivity_slider"),
                                                    colors = SliderDefaults.colors(
                                                        thumbColor = MaterialTheme.colorScheme.primary,
                                                        activeTrackColor = MaterialTheme.colorScheme.primary,
                                                        inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f)
                                                    )
                                                )
                                            }
                                        }
                                    }
                                }

                                // Transparency Card
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(transparencyCardShape)
                                        .background(ExpressiveTheme.colors.nestedElementSurface)
                                        .testTag("frosted_glass_transparency_card")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .clickable { transparencyExpanded = !transparencyExpanded }
                                            .padding(horizontal = 14.dp, vertical = 10.dp)
                                            .testTag("frosted_glass_transparency_header"),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        SettingsTitleDescription(
                                            title = "Transparency",
                                            description = "QS $qsTransparencyPercent% • Notifications $notificationTransparencyPercent% (0% – 100%)",
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(end = 8.dp),
                                            titleFontSize = 13.sp,
                                            descriptionFontSize = 11.sp
                                        )
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "$qsTransparencyPercent% / $notificationTransparencyPercent%",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.testTag("frosted_glass_transparency_value")
                                            )
                                            Icon(
                                                imageVector = if (transparencyExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                                contentDescription = if (transparencyExpanded) {
                                                    "Collapse transparency"
                                                } else {
                                                    "Expand transparency"
                                                },
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    AnimatedVisibility(
                                        visible = transparencyExpanded,
                                        enter = fadeIn() + expandVertically(),
                                        exit = fadeOut() + shrinkVertically()
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = 14.dp, end = 14.dp, bottom = 12.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    SettingsTitleDescription(
                                                        title = "QS Transparency",
                                                        description = "Quick Settings panel, header, and control container glass see-through (0% – 100%)",
                                                        modifier = Modifier.weight(1f),
                                                        titleFontSize = 13.sp,
                                                        descriptionFontSize = 11.sp
                                                    )
                                                    Text(
                                                        text = "$qsTransparencyPercent%",
                                                        fontSize = 13.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.testTag("qs_transparency_value")
                                                    )
                                                }
                                                Slider(
                                                    value = qsTransparencyPercent.toFloat(),
                                                    onValueChange = {
                                                        PanelPreferences.setQsTransparency(
                                                            context,
                                                            kotlin.math.round(it).coerceIn(0f, 100f) / 100f
                                                        )
                                                    },
                                                    valueRange = 0f..100f,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .testTag("qs_transparency_slider"),
                                                    colors = SliderDefaults.colors(
                                                        thumbColor = MaterialTheme.colorScheme.primary,
                                                        activeTrackColor = MaterialTheme.colorScheme.primary,
                                                        inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f)
                                                    )
                                                )
                                            }

                                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    SettingsTitleDescription(
                                                        title = "Notification Transparency",
                                                        description = "Notification cards and shade media glass see-through (0% – 100%)",
                                                        modifier = Modifier.weight(1f),
                                                        titleFontSize = 13.sp,
                                                        descriptionFontSize = 11.sp
                                                    )
                                                    Text(
                                                        text = "$notificationTransparencyPercent%",
                                                        fontSize = 13.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.testTag("notification_transparency_value")
                                                    )
                                                }
                                                Slider(
                                                    value = notificationTransparencyPercent.toFloat(),
                                                    onValueChange = {
                                                        PanelPreferences.setNotificationTransparency(
                                                            context,
                                                            kotlin.math.round(it).coerceIn(0f, 100f) / 100f
                                                        )
                                                    },
                                                    valueRange = 0f..100f,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .testTag("notification_transparency_slider"),
                                                    colors = SliderDefaults.colors(
                                                        thumbColor = MaterialTheme.colorScheme.primary,
                                                        activeTrackColor = MaterialTheme.colorScheme.primary,
                                                        inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f)
                                                    )
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            AnimatedVisibility(
                                visible = hasBlurControls,
                                enter = fadeIn() + expandVertically(),
                                exit = fadeOut() + shrinkVertically()
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        SettingsTitleDescription(
                                            title = "Blur Behind QS/QQS Only",
                                            description = "Keep the rest of the screen sharp and apply blur only directly underneath the QS/QQS panel.",
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(end = 12.dp),
                                            titleFontSize = 13.sp,
                                            titleFontWeight = FontWeight.Medium,
                                            descriptionFontSize = 11.5.sp
                                        )
                                        Switch(
                                            checked = blurOnlyBehindQsCard,
                                            onCheckedChange = { PanelPreferences.setBlurOnlyBehindQsCard(context, it) },
                                            colors = SwitchDefaults.colors(
                                                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                                checkedTrackColor = MaterialTheme.colorScheme.primary,
                                                uncheckedThumbColor = MaterialTheme.colorScheme.outline,
                                                uncheckedTrackColor = MaterialTheme.colorScheme.surface
                                            ),
                                            modifier = Modifier.testTag("frosted_glass_qs_only_toggle")
                                        )
                                    }

                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        SettingsTitleDescription(
                                            title = "Optimize Glass & Blur",
                                            description = "Performance mode — downscale blur passes, skip zero blur, and cache static frames to reduce GPU load.",
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(end = 12.dp),
                                            titleFontSize = 13.sp,
                                            titleFontWeight = FontWeight.Medium,
                                            descriptionFontSize = 11.5.sp
                                        )
                                        Switch(
                                            checked = glassPerformanceMode,
                                            onCheckedChange = { PanelPreferences.setGlassPerformanceMode(context, it) },
                                            colors = SwitchDefaults.colors(
                                                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                                checkedTrackColor = MaterialTheme.colorScheme.primary,
                                                uncheckedThumbColor = MaterialTheme.colorScheme.outline,
                                                uncheckedTrackColor = MaterialTheme.colorScheme.surface
                                            ),
                                            modifier = Modifier.testTag("glass_performance_mode_toggle")
                                        )
                                    }

                                    AnimatedVisibility(
                                        visible = glassMode == GlassBackdropMode.LIQUID || blurOnlyBehindQsCard,
                                        enter = fadeIn() + expandVertically(),
                                        exit = fadeOut() + shrinkVertically()
                                    ) {
                                        Column(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                SettingsTitleDescription(
                                                    title = "Notification Card Blur",
                                                    description = if (glassMode == GlassBackdropMode.LIQUID) {
                                                        "Apply optical liquid glass refraction and bounded blur behind individual notification cards."
                                                    } else {
                                                        "Apply frosted glass and bounded backdrop blur directly behind individual notification cards."
                                                    },
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .padding(end = 12.dp),
                                                    titleFontSize = 13.sp,
                                                    titleFontWeight = FontWeight.Medium,
                                                    descriptionFontSize = 11.5.sp
                                                )
                                                Switch(
                                                    checked = notificationBlurEnabled,
                                                    onCheckedChange = { PanelPreferences.setEnableNotificationBlur(context, it) },
                                                    colors = SwitchDefaults.colors(
                                                        checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                                        checkedTrackColor = MaterialTheme.colorScheme.primary,
                                                        uncheckedThumbColor = MaterialTheme.colorScheme.outline,
                                                        uncheckedTrackColor = MaterialTheme.colorScheme.surface
                                                    ),
                                                    modifier = Modifier.testTag("notification_card_blur_toggle")
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        }
    }

    val containerTransparencyCard = @Composable { shape: androidx.compose.ui.graphics.Shape ->
        if (!isAndroid16FrostedGlassSupported()) {
            PinnableCardWrapper("container_transparency_card", CustomizeCategory.QS_DESIGN, "QS & Notification Transparency") {
                SettingsCard(
                    shape = shape,
                    modifier = Modifier.testTag("container_transparency_card")
                ) {
                    val qsTransparency by PanelPreferences.qsTransparency.collectAsState()
                    val notificationTransparency by PanelPreferences.notificationTransparency.collectAsState()
                    val qsTransparencyPercent = kotlin.math.round(qsTransparency * 100f).toInt().coerceIn(0, 100)
                    val notificationTransparencyPercent = kotlin.math.round(notificationTransparency * 100f).toInt().coerceIn(0, 100)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .then(
                                        if (collapseExpandOptions) Modifier.pinnableClickable { containerTransparencyExpanded = !containerTransparencyExpanded } else Modifier
                                    )
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(com.example.ui.theme.settingsOptionIconBackground(MaterialTheme.colorScheme.primaryContainer)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Layers,
                                        contentDescription = null,
                                        tint = com.example.ui.theme.settingsOptionIconTint(MaterialTheme.colorScheme.onPrimaryContainer),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }

                                SettingsTitleDescription(
                                    title = "QS & Notification Transparency",
                                    description = "Adjust transparency for QS containers and notification cards independently (0% – 100%).",
                                    modifier = Modifier.weight(1f),
                                    descriptionFontSize = 12.sp
                                )
                            }

                            if (collapseExpandOptions) {
                                val transparencyCardChevron by animateFloatAsState(
                                    targetValue = if (containerTransparencyExpanded) 180f else 0f,
                                    animationSpec = ExpressiveMotion.spatialFast(),
                                    label = "container_transparency_chevron"
                                )
                                ExpressiveIconButton(
                                    onClick = { containerTransparencyExpanded = !containerTransparencyExpanded },
                                    modifier = Modifier.size(36.dp).testTag("toggle_expand_container_transparency")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ExpandMore,
                                        contentDescription = if (containerTransparencyExpanded) "Collapse" else "Expand",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.graphicsLayer { rotationZ = transparencyCardChevron }
                                    )
                                }
                            }
                        }

                        AnimatedVisibility(
                            visible = !collapseExpandOptions || containerTransparencyExpanded,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(ExpressiveCardShapes.SingleCard)
                                .background(ExpressiveTheme.colors.nestedElementSurface)
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    SettingsTitleDescription(
                                        title = "QS Transparency",
                                        description = "Quick Settings panel, header, and control container see-through (0% – 100%)",
                                        modifier = Modifier.weight(1f),
                                        titleFontSize = 13.sp,
                                        descriptionFontSize = 11.sp
                                    )
                                    Text(
                                        text = "$qsTransparencyPercent%",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.testTag("qs_transparency_value")
                                    )
                                }
                                Slider(
                                    value = qsTransparencyPercent.toFloat(),
                                    onValueChange = {
                                        PanelPreferences.setQsTransparency(
                                            context,
                                            kotlin.math.round(it).coerceIn(0f, 100f) / 100f
                                        )
                                    },
                                    valueRange = 0f..100f,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("qs_transparency_slider"),
                                    colors = SliderDefaults.colors(
                                        thumbColor = MaterialTheme.colorScheme.primary,
                                        activeTrackColor = MaterialTheme.colorScheme.primary,
                                        inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f)
                                    )
                                )
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    SettingsTitleDescription(
                                        title = "Notification Transparency",
                                        description = "Notification cards and shade media see-through (0% – 100%)",
                                        modifier = Modifier.weight(1f),
                                        titleFontSize = 13.sp,
                                        descriptionFontSize = 11.sp
                                    )
                                    Text(
                                        text = "$notificationTransparencyPercent%",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.testTag("notification_transparency_value")
                                    )
                                }
                                Slider(
                                    value = notificationTransparencyPercent.toFloat(),
                                    onValueChange = {
                                        PanelPreferences.setNotificationTransparency(
                                            context,
                                            kotlin.math.round(it).coerceIn(0f, 100f) / 100f
                                        )
                                    },
                                    valueRange = 0f..100f,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("notification_transparency_slider"),
                                    colors = SliderDefaults.colors(
                                        thumbColor = MaterialTheme.colorScheme.primary,
                                        activeTrackColor = MaterialTheme.colorScheme.primary,
                                        inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f)
                                    )
                                )
                            }
                        }
                        }
                    }
                }
            }
        }
    }

    val headerClockDesignCard = @Composable { shape: androidx.compose.ui.graphics.Shape ->
        PinnableCardWrapper("header_clock_design_card", CustomizeCategory.QS_DESIGN, "Header Clock Style") {
            SettingsCard(
                shape = shape,
                modifier = Modifier.testTag("header_clock_design_card")
            ) {
                val clockStyle by PanelPreferences.headerClockStyle.collectAsState()
                val clockSizeScale by PanelPreferences.headerClockSizeScale.collectAsState()
                val analogShowDigital by PanelPreferences.headerAnalogShowDigital.collectAsState()
                val clockSizePercent = Math.round(clockSizeScale * 100f)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .then(
                                    if (collapseExpandOptions) Modifier.pinnableClickable { headerClockExpanded = !headerClockExpanded } else Modifier
                                )
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(com.example.ui.theme.settingsOptionIconBackground(MaterialTheme.colorScheme.primaryContainer)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Timer,
                                    contentDescription = null,
                                    tint = com.example.ui.theme.settingsOptionIconTint(MaterialTheme.colorScheme.onPrimaryContainer),
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            SettingsTitleDescription(
                                title = "Header Clock Style",
                                description = "Choose a layout and typography design for the Quick Settings header clock.",
                                modifier = Modifier.weight(1f),
                                descriptionFontSize = 12.sp
                            )
                        }

                        if (collapseExpandOptions) {
                            val headerClockChevron by animateFloatAsState(
                                targetValue = if (headerClockExpanded) 180f else 0f,
                                animationSpec = ExpressiveMotion.spatialFast(),
                                label = "header_clock_chevron"
                            )
                            ExpressiveIconButton(
                                onClick = { headerClockExpanded = !headerClockExpanded },
                                modifier = Modifier.size(36.dp).testTag("toggle_expand_header_clock")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ExpandMore,
                                    contentDescription = if (headerClockExpanded) "Collapse" else "Expand",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.graphicsLayer { rotationZ = headerClockChevron }
                                )
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = !collapseExpandOptions || headerClockExpanded,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                    TabbedHeaderClockChooser(
                        selectedStyle = clockStyle,
                        onSelectStyle = { PanelPreferences.setHeaderClockStyle(context, it) },
                        tabTagPrefix = "header_clock_tab",
                        pagerTag = "header_clock_pager",
                        itemTagPrefix = "header_clock_style",
                        showDigitalWithAnalog = analogShowDigital
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SettingsTitleDescription(
                            title = "Digital Time With Analog",
                            description = "Show digital time alongside analog clock dials.",
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 12.dp),
                            titleFontSize = 13.sp,
                            descriptionFontSize = 11.5.sp
                        )
                        Switch(
                            checked = analogShowDigital,
                            onCheckedChange = { PanelPreferences.setHeaderAnalogShowDigital(context, it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                checkedTrackColor = MaterialTheme.colorScheme.primary,
                                uncheckedThumbColor = MaterialTheme.colorScheme.outline,
                                uncheckedTrackColor = MaterialTheme.colorScheme.surface
                            ),
                            modifier = Modifier.testTag("header_analog_show_digital_switch")
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Header Clock Size",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (clockSizePercent != 100) {
                                    ExpressiveTextButton(
                                        onClick = { PanelPreferences.setHeaderClockSizeScale(context, 1.0f) },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                        modifier = Modifier.heightIn(min = 28.dp)
                                    ) {
                                        Text(
                                            text = "Reset",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                                Text(
                                    text = "$clockSizePercent%",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Slider(
                            value = clockSizeScale,
                            onValueChange = { PanelPreferences.setHeaderClockSizeScale(context, it) },
                            valueRange = 0.65f..1.50f,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("header_clock_size_slider"),
                            colors = SliderDefaults.colors(
                                thumbColor = MaterialTheme.colorScheme.primary,
                                activeTrackColor = MaterialTheme.colorScheme.primary,
                                inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f)
                            )
                        )
                    }
                        }
                    }
                }
            }
        }
    }

    val headerDateDesignCard = @Composable { shape: androidx.compose.ui.graphics.Shape ->
        PinnableCardWrapper("header_date_design_card", CustomizeCategory.QS_DESIGN, "Header Date Style") {
            SettingsCard(
                shape = shape,
                modifier = Modifier.testTag("header_date_design_card")
            ) {
                val dateStyle by PanelPreferences.headerDateStyle.collectAsState()
                val dateSizeScale by PanelPreferences.headerDateSizeScale.collectAsState()
                val clockDateSpacing by PanelPreferences.headerClockDateSpacingDp.collectAsState()
                val dateSizePercent = Math.round(dateSizeScale * 100f)
                val clockDateSpacingInt = Math.round(clockDateSpacing)
                val previewDate = remember {
                    java.util.Calendar.getInstance().apply {
                        set(2026, java.util.Calendar.DECEMBER, 3, 12, 35, 0)
                    }.time
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .then(
                                    if (collapseExpandOptions) Modifier.pinnableClickable { headerDateExpanded = !headerDateExpanded } else Modifier
                                )
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(com.example.ui.theme.settingsOptionIconBackground(MaterialTheme.colorScheme.primaryContainer)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CalendarToday,
                                    contentDescription = null,
                                    tint = com.example.ui.theme.settingsOptionIconTint(MaterialTheme.colorScheme.onPrimaryContainer),
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            SettingsTitleDescription(
                                title = "Header Date Style",
                                description = "Choose how the date renders and scale its size in your Quick Settings header.",
                                modifier = Modifier.weight(1f),
                                descriptionFontSize = 12.sp
                            )
                        }

                        if (collapseExpandOptions) {
                            val headerDateChevron by animateFloatAsState(
                                targetValue = if (headerDateExpanded) 180f else 0f,
                                animationSpec = ExpressiveMotion.spatialFast(),
                                label = "header_date_chevron"
                            )
                            ExpressiveIconButton(
                                onClick = { headerDateExpanded = !headerDateExpanded },
                                modifier = Modifier.size(36.dp).testTag("toggle_expand_header_date")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ExpandMore,
                                    contentDescription = if (headerDateExpanded) "Collapse" else "Expand",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.graphicsLayer { rotationZ = headerDateChevron }
                                )
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = !collapseExpandOptions || headerDateExpanded,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                    TabbedHeaderDateChooser(
                        selectedStyle = dateStyle,
                        onSelectStyle = { PanelPreferences.setHeaderDateStyle(context, it) },
                        previewDate = previewDate,
                        tabTagPrefix = "header_date_tab",
                        pagerTag = "header_date_pager",
                        itemTagPrefix = "header_date_style"
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Header Date Size",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (dateSizePercent != 100) {
                                    ExpressiveTextButton(
                                        onClick = { PanelPreferences.setHeaderDateSizeScale(context, 1.0f) },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                        modifier = Modifier.heightIn(min = 28.dp)
                                    ) {
                                        Text(
                                            text = "Reset",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                                Text(
                                    text = "$dateSizePercent%",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Slider(
                            value = dateSizeScale,
                            onValueChange = { PanelPreferences.setHeaderDateSizeScale(context, it) },
                            valueRange = 0.65f..1.50f,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("header_date_size_slider"),
                            colors = SliderDefaults.colors(
                                thumbColor = MaterialTheme.colorScheme.primary,
                                activeTrackColor = MaterialTheme.colorScheme.primary,
                                inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f)
                            )
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Date & Clock Distance",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (clockDateSpacingInt != 4) {
                                    ExpressiveTextButton(
                                        onClick = { PanelPreferences.setHeaderClockDateSpacingDp(context, 4.0f) },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                        modifier = Modifier.heightIn(min = 28.dp)
                                    ) {
                                        Text(
                                            text = "Reset",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                                Text(
                                    text = "$clockDateSpacingInt dp",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Slider(
                            value = clockDateSpacing,
                            onValueChange = { PanelPreferences.setHeaderClockDateSpacingDp(context, Math.round(it).toFloat()) },
                            valueRange = 0f..32f,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("header_clock_date_spacing_slider"),
                            colors = SliderDefaults.colors(
                                thumbColor = MaterialTheme.colorScheme.primary,
                                activeTrackColor = MaterialTheme.colorScheme.primary,
                                inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f)
                            )
                        )
                    }
                        }
                    }
                }
            }
        }
    }

    val batteryIndicatorDesignCard = @Composable { shape: androidx.compose.ui.graphics.Shape ->
        PinnableCardWrapper("battery_indicator_design_card", CustomizeCategory.QS_DESIGN, "Battery Indicator Style") {
            SettingsCard(
                shape = shape,
                modifier = Modifier.testTag("battery_indicator_design_card")
            ) {
                val batteryStyle by PanelPreferences.batteryIndicatorStyle.collectAsState()
                val batterySizeScale by PanelPreferences.batteryIndicatorSizeScale.collectAsState()
                val batterySizePercent = Math.round(batterySizeScale * 100f)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .then(
                                    if (collapseExpandOptions) Modifier.pinnableClickable { batteryIndicatorExpanded = !batteryIndicatorExpanded } else Modifier
                                )
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(com.example.ui.theme.settingsOptionIconBackground(MaterialTheme.colorScheme.primaryContainer)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.BatteryFull,
                                    contentDescription = null,
                                    tint = com.example.ui.theme.settingsOptionIconTint(MaterialTheme.colorScheme.onPrimaryContainer),
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            SettingsTitleDescription(
                                title = "Battery Indicator Style",
                                description = "Choose from 44 classic, capsule, ring, and meter battery styles, and adjust indicator size.",
                                modifier = Modifier.weight(1f),
                                descriptionFontSize = 12.sp
                            )
                        }

                        if (collapseExpandOptions) {
                            val batteryChevron by animateFloatAsState(
                                targetValue = if (batteryIndicatorExpanded) 180f else 0f,
                                animationSpec = ExpressiveMotion.spatialFast(),
                                label = "battery_indicator_chevron"
                            )
                            ExpressiveIconButton(
                                onClick = { batteryIndicatorExpanded = !batteryIndicatorExpanded },
                                modifier = Modifier.size(36.dp).testTag("toggle_expand_battery_indicator")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ExpandMore,
                                    contentDescription = if (batteryIndicatorExpanded) "Collapse" else "Expand",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.graphicsLayer { rotationZ = batteryChevron }
                                )
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = !collapseExpandOptions || batteryIndicatorExpanded,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                    TabbedBatteryStyleChooser(
                        selectedStyle = batteryStyle,
                        onSelectStyle = { PanelPreferences.setBatteryIndicatorStyle(context, it) },
                        tabTagPrefix = "battery_style_tab",
                        pagerTag = "battery_style_pager",
                        itemTagPrefix = "battery_style"
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Battery Indicator Size",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (batterySizePercent != 100) {
                                    ExpressiveTextButton(
                                        onClick = { PanelPreferences.setBatteryIndicatorSizeScale(context, 1.0f) },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                        modifier = Modifier.heightIn(min = 28.dp)
                                    ) {
                                        Text(
                                            text = "Reset",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                                Text(
                                    text = "$batterySizePercent%",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Slider(
                            value = batterySizeScale,
                            onValueChange = { PanelPreferences.setBatteryIndicatorSizeScale(context, it) },
                            valueRange = 0.65f..1.50f,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("battery_indicator_size_slider"),
                            colors = SliderDefaults.colors(
                                thumbColor = MaterialTheme.colorScheme.primary,
                                activeTrackColor = MaterialTheme.colorScheme.primary,
                                inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f)
                            )
                        )
                    }
                        }
                    }
                }
            }
        }
    }

    val indicatorIconsDesignCard = @Composable { shape: androidx.compose.ui.graphics.Shape ->
        PinnableCardWrapper("indicator_icons_design_card", CustomizeCategory.QS_DESIGN, "Indicator Icons Style & Distance") {
            SettingsCard(
                shape = shape,
                modifier = Modifier.testTag("indicator_icons_design_card")
            ) {
                val indicatorStyle by PanelPreferences.indicatorIconsStyle.collectAsState()
                val indicatorSizeScale by PanelPreferences.indicatorIconsSizeScale.collectAsState()
                val indicatorSizePercent = kotlin.math.round(indicatorSizeScale * 100f).toInt()
                val distanceDp by PanelPreferences.batteryIndicatorIconsDistanceDp.collectAsState()
                val distanceInt = Math.round(distanceDp)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .then(
                                    if (collapseExpandOptions) Modifier.pinnableClickable { indicatorIconsExpanded = !indicatorIconsExpanded } else Modifier
                                )
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(com.example.ui.theme.settingsOptionIconBackground(MaterialTheme.colorScheme.primaryContainer)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Wifi,
                                    contentDescription = null,
                                    tint = com.example.ui.theme.settingsOptionIconTint(MaterialTheme.colorScheme.onPrimaryContainer),
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            SettingsTitleDescription(
                                title = "Indicator Icons Style",
                                description = "Choose a visual style for Bluetooth, Mobile Data, Hotspot, Ringer Mode, and Wi-Fi icons, and adjust their size and distance from the battery indicator.",
                                modifier = Modifier.weight(1f),
                                descriptionFontSize = 12.sp
                            )
                        }

                        if (collapseExpandOptions) {
                            val indicatorIconsChevron by animateFloatAsState(
                                targetValue = if (indicatorIconsExpanded) 180f else 0f,
                                animationSpec = ExpressiveMotion.spatialFast(),
                                label = "indicator_icons_chevron"
                            )
                            ExpressiveIconButton(
                                onClick = { indicatorIconsExpanded = !indicatorIconsExpanded },
                                modifier = Modifier.size(36.dp).testTag("toggle_expand_indicator_icons")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ExpandMore,
                                    contentDescription = if (indicatorIconsExpanded) "Collapse" else "Expand",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.graphicsLayer { rotationZ = indicatorIconsChevron }
                                )
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = !collapseExpandOptions || indicatorIconsExpanded,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                    IndicatorIconsStyleChooser(
                        selectedStyle = indicatorStyle,
                        onSelectStyle = { PanelPreferences.setIndicatorIconsStyle(context, it) },
                        itemTagPrefix = "indicator_icons_style"
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Indicator Size",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (indicatorSizePercent != 100) {
                                    ExpressiveTextButton(
                                        onClick = { PanelPreferences.setIndicatorIconsSizeScale(context, 1.0f) },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                        modifier = Modifier.heightIn(min = 28.dp)
                                    ) {
                                        Text(
                                            text = "Reset",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                                Text(
                                    text = "$indicatorSizePercent%",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Slider(
                            value = indicatorSizeScale,
                            onValueChange = { PanelPreferences.setIndicatorIconsSizeScale(context, it) },
                            valueRange = 0.65f..1.50f,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("indicator_icons_size_slider"),
                            colors = SliderDefaults.colors(
                                thumbColor = MaterialTheme.colorScheme.primary,
                                activeTrackColor = MaterialTheme.colorScheme.primary,
                                inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f)
                            )
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Battery Indicator & Indicator Icons Distance",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (distanceInt != 2) {
                                    ExpressiveTextButton(
                                        onClick = { PanelPreferences.setBatteryIndicatorIconsDistanceDp(context, 2.0f) },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                        modifier = Modifier.heightIn(min = 28.dp)
                                    ) {
                                        Text(
                                            text = "Reset",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                                Text(
                                    text = "$distanceInt dp",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Slider(
                            value = distanceDp,
                            onValueChange = { PanelPreferences.setBatteryIndicatorIconsDistanceDp(context, Math.round(it).toFloat()) },
                            valueRange = 0f..24f,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("battery_indicator_icons_distance_slider"),
                            colors = SliderDefaults.colors(
                                thumbColor = MaterialTheme.colorScheme.primary,
                                activeTrackColor = MaterialTheme.colorScheme.primary,
                                inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f)
                            )
                        )
                    }
                        }
                    }
                }
            }
        }
    }

    val headerStatusBackgroundCard = @Composable { shape: androidx.compose.ui.graphics.Shape ->
        PinnableCardWrapper("header_status_background_card", CustomizeCategory.QS_DESIGN, "Header & Status Backgrounds") {
            SettingsCard(
                shape = shape,
                modifier = Modifier.testTag("header_status_background_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .then(
                                    if (collapseExpandOptions) Modifier.pinnableClickable { headerStatusBgExpanded = !headerStatusBgExpanded } else Modifier
                                )
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(com.example.ui.theme.settingsOptionIconBackground(MaterialTheme.colorScheme.primaryContainer)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Tune,
                                    contentDescription = null,
                                    tint = com.example.ui.theme.settingsOptionIconTint(MaterialTheme.colorScheme.onPrimaryContainer),
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            SettingsTitleDescription(
                                title = "Header & Status Backgrounds",
                                description = "Toggle rounded backgrounds and corner radius separately for date, battery, clock, carrier, and indicator icons.",
                                modifier = Modifier.weight(1f),
                                descriptionFontSize = 12.sp
                            )
                        }

                        if (collapseExpandOptions) {
                            val headerStatusBgChevron by animateFloatAsState(
                                targetValue = if (headerStatusBgExpanded) 180f else 0f,
                                animationSpec = ExpressiveMotion.spatialFast(),
                                label = "header_status_bg_chevron"
                            )
                            ExpressiveIconButton(
                                onClick = { headerStatusBgExpanded = !headerStatusBgExpanded },
                                modifier = Modifier.size(36.dp).testTag("toggle_expand_header_status_bg")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ExpandMore,
                                    contentDescription = if (headerStatusBgExpanded) "Collapse" else "Expand",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.graphicsLayer { rotationZ = headerStatusBgChevron }
                                )
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = !collapseExpandOptions || headerStatusBgExpanded,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                    val dateBgEnabled by PanelPreferences.dateBackgroundEnabled.collectAsState()
                    val dateBgCorner by PanelPreferences.dateBackgroundCorner.collectAsState()
                    val batteryBgEnabled by PanelPreferences.batteryBackgroundEnabled.collectAsState()
                    val batteryBgCorner by PanelPreferences.batteryBackgroundCorner.collectAsState()
                    val clockBgEnabled by PanelPreferences.clockBackgroundEnabled.collectAsState()
                    val clockBgCorner by PanelPreferences.clockBackgroundCorner.collectAsState()
                    val carrierBgEnabled by PanelPreferences.carrierBackgroundEnabled.collectAsState()
                    val carrierBgCorner by PanelPreferences.carrierBackgroundCorner.collectAsState()
                    val indicatorBgEnabled by PanelPreferences.indicatorIconsBackgroundEnabled.collectAsState()
                    val indicatorBgCorner by PanelPreferences.indicatorIconsBackgroundCorner.collectAsState()

                    // 1. Date Background & Corner
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Date Background",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Switch(
                            checked = dateBgEnabled,
                            onCheckedChange = { PanelPreferences.setDateBackgroundEnabled(context, it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                checkedTrackColor = MaterialTheme.colorScheme.primary,
                                uncheckedThumbColor = MaterialTheme.colorScheme.outline,
                                uncheckedTrackColor = MaterialTheme.colorScheme.surface
                            ),
                            modifier = Modifier.testTag("date_bg_toggle")
                        )
                    }
                    AnimatedVisibility(visible = dateBgEnabled) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Date Corner Radius",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${dateBgCorner.toInt()} dp",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Slider(
                                value = dateBgCorner,
                                onValueChange = { PanelPreferences.setDateBackgroundCorner(context, Math.round(it).toFloat()) },
                                valueRange = 0f..24f,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("date_bg_corner_slider"),
                                colors = SliderDefaults.colors(
                                    thumbColor = MaterialTheme.colorScheme.primary,
                                    activeTrackColor = MaterialTheme.colorScheme.primary,
                                    inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f)
                                )
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    // 2. Battery Background & Corner
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Battery Background",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Switch(
                            checked = batteryBgEnabled,
                            onCheckedChange = { PanelPreferences.setBatteryBackgroundEnabled(context, it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                checkedTrackColor = MaterialTheme.colorScheme.primary,
                                uncheckedThumbColor = MaterialTheme.colorScheme.outline,
                                uncheckedTrackColor = MaterialTheme.colorScheme.surface
                            ),
                            modifier = Modifier.testTag("battery_bg_toggle")
                        )
                    }
                    AnimatedVisibility(visible = batteryBgEnabled) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Battery Corner Radius",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${batteryBgCorner.toInt()} dp",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Slider(
                                value = batteryBgCorner,
                                onValueChange = { PanelPreferences.setBatteryBackgroundCorner(context, Math.round(it).toFloat()) },
                                valueRange = 0f..24f,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("battery_bg_corner_slider"),
                                colors = SliderDefaults.colors(
                                    thumbColor = MaterialTheme.colorScheme.primary,
                                    activeTrackColor = MaterialTheme.colorScheme.primary,
                                    inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f)
                                )
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    // 3. Clock Background & Corner
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Clock Background",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Switch(
                            checked = clockBgEnabled,
                            onCheckedChange = { PanelPreferences.setClockBackgroundEnabled(context, it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                checkedTrackColor = MaterialTheme.colorScheme.primary,
                                uncheckedThumbColor = MaterialTheme.colorScheme.outline,
                                uncheckedTrackColor = MaterialTheme.colorScheme.surface
                            ),
                            modifier = Modifier.testTag("clock_bg_toggle")
                        )
                    }
                    AnimatedVisibility(visible = clockBgEnabled) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Clock Corner Radius",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${clockBgCorner.toInt()} dp",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Slider(
                                value = clockBgCorner,
                                onValueChange = { PanelPreferences.setClockBackgroundCorner(context, Math.round(it).toFloat()) },
                                valueRange = 0f..24f,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("clock_bg_corner_slider"),
                                colors = SliderDefaults.colors(
                                    thumbColor = MaterialTheme.colorScheme.primary,
                                    activeTrackColor = MaterialTheme.colorScheme.primary,
                                    inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f)
                                )
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    // 4. Carrier Label Background & Corner
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Carrier Label Background",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Switch(
                            checked = carrierBgEnabled,
                            onCheckedChange = { PanelPreferences.setCarrierBackgroundEnabled(context, it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                checkedTrackColor = MaterialTheme.colorScheme.primary,
                                uncheckedThumbColor = MaterialTheme.colorScheme.outline,
                                uncheckedTrackColor = MaterialTheme.colorScheme.surface
                            ),
                            modifier = Modifier.testTag("carrier_bg_toggle")
                        )
                    }
                    AnimatedVisibility(visible = carrierBgEnabled) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Carrier Label Corner Radius",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${carrierBgCorner.toInt()} dp",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Slider(
                                value = carrierBgCorner,
                                onValueChange = { PanelPreferences.setCarrierBackgroundCorner(context, Math.round(it).toFloat()) },
                                valueRange = 0f..24f,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("carrier_bg_corner_slider"),
                                colors = SliderDefaults.colors(
                                    thumbColor = MaterialTheme.colorScheme.primary,
                                    activeTrackColor = MaterialTheme.colorScheme.primary,
                                    inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f)
                                )
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    // 5. Indicator Icons Background & Corner
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Indicator Icons Background",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Switch(
                            checked = indicatorBgEnabled,
                            onCheckedChange = { PanelPreferences.setIndicatorIconsBackgroundEnabled(context, it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                checkedTrackColor = MaterialTheme.colorScheme.primary,
                                uncheckedThumbColor = MaterialTheme.colorScheme.outline,
                                uncheckedTrackColor = MaterialTheme.colorScheme.surface
                            ),
                            modifier = Modifier.testTag("indicator_icons_bg_toggle")
                        )
                    }
                    AnimatedVisibility(visible = indicatorBgEnabled) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Indicator Icons Corner Radius",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${indicatorBgCorner.toInt()} dp",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Slider(
                                value = indicatorBgCorner,
                                onValueChange = { PanelPreferences.setIndicatorIconsBackgroundCorner(context, Math.round(it).toFloat()) },
                                valueRange = 0f..24f,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("indicator_icons_bg_corner_slider"),
                                colors = SliderDefaults.colors(
                                    thumbColor = MaterialTheme.colorScheme.primary,
                                    activeTrackColor = MaterialTheme.colorScheme.primary,
                                    inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f)
                                )
                            )
                        }
                    }
                        }
                    }
                }
            }
        }
    }

    val pageIndicatorStyleCard = @Composable { shape: androidx.compose.ui.graphics.Shape ->
        PinnableCardWrapper("qs_page_indicator_style_card", CustomizeCategory.QS_DESIGN, "QS Page Indicator Style") {
            SettingsCard(
                shape = shape,
                modifier = Modifier.testTag("qs_page_indicator_style_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .then(
                                    if (collapseExpandOptions) Modifier.pinnableClickable { pageIndicatorExpanded = !pageIndicatorExpanded } else Modifier
                                )
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(com.example.ui.theme.settingsOptionIconBackground(MaterialTheme.colorScheme.primaryContainer)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DragHandle,
                                    contentDescription = null,
                                    tint = com.example.ui.theme.settingsOptionIconTint(MaterialTheme.colorScheme.onPrimaryContainer),
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            SettingsTitleDescription(
                                title = "QS Page Indicator Style",
                                description = pageIndicatorStyle.description,
                                modifier = Modifier.weight(1f),
                                descriptionFontSize = 12.sp
                            )
                        }

                        if (collapseExpandOptions) {
                            val pageIndicatorChevron by animateFloatAsState(
                                targetValue = if (pageIndicatorExpanded) 180f else 0f,
                                animationSpec = ExpressiveMotion.spatialFast(),
                                label = "page_indicator_chevron"
                            )
                            ExpressiveIconButton(
                                onClick = { pageIndicatorExpanded = !pageIndicatorExpanded },
                                modifier = Modifier.size(36.dp).testTag("toggle_expand_page_indicator")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ExpandMore,
                                    contentDescription = if (pageIndicatorExpanded) "Collapse" else "Expand",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.graphicsLayer { rotationZ = pageIndicatorChevron }
                                )
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = !collapseExpandOptions || pageIndicatorExpanded,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                    val piActiveLineThickness by PanelPreferences.piActiveLineThickness.collectAsState()
                    val piInactiveLineThickness by PanelPreferences.piInactiveLineThickness.collectAsState()
                    val piActiveLineWidth by PanelPreferences.piActiveLineWidth.collectAsState()
                    val piInactiveLineWidth by PanelPreferences.piInactiveLineWidth.collectAsState()
                    val piActiveDotRadius by PanelPreferences.piActiveDotRadius.collectAsState()
                    val piInactiveDotRadius by PanelPreferences.piInactiveDotRadius.collectAsState()
                    val piActiveSlidingThickness by PanelPreferences.piActiveSlidingThickness.collectAsState()
                    val piInactiveSlidingThickness by PanelPreferences.piInactiveSlidingThickness.collectAsState()

                    var demoPage by remember { mutableIntStateOf(0) }

                    fun remap(v: Float, inMin: Float, inMax: Float, outMin: Float, outMax: Float): Float {
                        val t = ((v - inMin) / (inMax - inMin)).coerceIn(0f, 1f)
                        return outMin + t * (outMax - outMin)
                    }

                    val previewActiveDotDiam = remap(piActiveDotRadius, 1.5f, 8f, 3.5f, 9.5f).dp
                    val previewInactiveDotDiam = remap(piInactiveDotRadius, 1f, 6f, 2.5f, 7.0f).dp
                    val previewActiveLineW = remap(piActiveLineWidth, 8f, 48f, 6.0f, 14.0f).dp
                    val previewInactiveLineW = remap(piInactiveLineWidth, 4f, 32f, 3.0f, 7.0f).dp
                    val previewActiveLineT = remap(piActiveLineThickness, 1f, 10f, 2.0f, 6.5f).dp
                    val previewInactiveLineT = remap(piInactiveLineThickness, 1f, 10f, 1.5f, 5.5f).dp
                    val previewActiveSlidingT = remap(piActiveSlidingThickness, 1f, 12f, 2.0f, 7.5f).dp
                    val previewInactiveSlidingT = remap(piInactiveSlidingThickness, 1f, 12f, 1.5f, 7.5f).dp

                    val allIndicatorStyles = QsPageIndicatorStyle.entries
                    ExpressiveFourColScrollChooser(
                        items = allIndicatorStyles,
                        selectedItem = pageIndicatorStyle,
                        itemKey = { it.id },
                        itemLabel = { it.label },
                        itemTestTag = { "page_indicator_style_${it.id}" },
                        onSelect = { style ->
                            if (style == pageIndicatorStyle) {
                                demoPage = (demoPage + 1) % 3
                            } else {
                                PanelPreferences.setQsPageIndicatorStyle(context, style)
                                demoPage = 0
                            }
                        },
                        listTestTag = "page_indicator_style_chooser_row"
                    ) { style, isSelected ->
                        val activeTint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onPrimaryContainer
                        val inactiveTint = activeTint.copy(alpha = 0.35f)
                        val activePos = if (isSelected) demoPage.toFloat() else 0f
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.primaryContainer
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            when (style) {
                                QsPageIndicatorStyle.DOTS -> {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        repeat(3) { idx ->
                                            val progress = (1f - kotlin.math.abs(idx - activePos)).coerceIn(0f, 1f)
                                            val dotSize = androidx.compose.ui.unit.lerp(previewInactiveDotDiam, previewActiveDotDiam, progress)
                                            val dotColor = androidx.compose.ui.graphics.lerp(inactiveTint, activeTint, progress)
                                            Box(
                                                modifier = Modifier
                                                    .size(dotSize)
                                                    .clip(CircleShape)
                                                    .background(dotColor)
                                            )
                                        }
                                    }
                                }
                                QsPageIndicatorStyle.HORIZONTAL_LINES -> {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        repeat(3) { idx ->
                                            val progress = (1f - kotlin.math.abs(idx - activePos)).coerceIn(0f, 1f)
                                            val lineW = androidx.compose.ui.unit.lerp(previewInactiveLineW, previewActiveLineW, progress)
                                            val lineH = androidx.compose.ui.unit.lerp(previewInactiveLineT, previewActiveLineT, progress)
                                            val lineColor = androidx.compose.ui.graphics.lerp(inactiveTint, activeTint, progress)
                                            Box(
                                                modifier = Modifier
                                                    .width(lineW)
                                                    .height(lineH)
                                                    .clip(CircleShape)
                                                    .background(lineColor)
                                            )
                                        }
                                    }
                                }
                                QsPageIndicatorStyle.DOTS_WITH_ACTIVE_LINE -> {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        repeat(3) { idx ->
                                            val progress = (1f - kotlin.math.abs(idx - activePos)).coerceIn(0f, 1f)
                                            val itemW = androidx.compose.ui.unit.lerp(previewInactiveDotDiam, previewActiveLineW, progress)
                                            val itemH = androidx.compose.ui.unit.lerp(previewInactiveDotDiam, previewActiveLineT, progress)
                                            val itemColor = androidx.compose.ui.graphics.lerp(inactiveTint, activeTint, progress)
                                            Box(
                                                modifier = Modifier
                                                    .width(itemW)
                                                    .height(itemH)
                                                    .clip(CircleShape)
                                                    .background(itemColor)
                                            )
                                        }
                                    }
                                }
                                QsPageIndicatorStyle.SLIDING_TRACK -> {
                                    Box(
                                        modifier = Modifier
                                            .width(28.dp)
                                            .height(maxOf(previewActiveSlidingT, previewInactiveSlidingT)),
                                        contentAlignment = Alignment.CenterStart
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .width(28.dp)
                                                .height(previewInactiveSlidingT)
                                                .clip(CircleShape)
                                                .background(inactiveTint)
                                        )
                                        Box(
                                            modifier = Modifier
                                                .offset(x = 8.5.dp * activePos)
                                                .width(11.dp)
                                                .height(previewActiveSlidingT)
                                                .clip(CircleShape)
                                                .background(activeTint)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    @Composable
                    fun indicatorSlider(
                        title: String,
                        value: Float,
                        valueRange: ClosedFloatingPointRange<Float>,
                        stepHalfDp: Boolean,
                        testTagName: String,
                        onValueChange: (Float) -> Unit
                    ) {
                        val displayVal = if (value % 1f == 0f) {
                            "${value.toInt()} dp"
                        } else {
                            "${String.format(java.util.Locale.US, "%.1f", value)} dp"
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = title,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = displayVal,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Slider(
                                value = value,
                                onValueChange = { raw ->
                                    val snapped = if (stepHalfDp) {
                                        kotlin.math.round(raw * 2f) / 2f
                                    } else {
                                        kotlin.math.round(raw)
                                    }
                                    onValueChange(snapped)
                                },
                                valueRange = valueRange,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag(testTagName),
                                colors = SliderDefaults.colors(
                                    thumbColor = MaterialTheme.colorScheme.primary,
                                    activeTrackColor = MaterialTheme.colorScheme.primary,
                                    inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f)
                                )
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                    when (pageIndicatorStyle) {
                        QsPageIndicatorStyle.DOTS -> {
                            indicatorSlider(
                                title = "Active Dot Radius",
                                value = piActiveDotRadius,
                                valueRange = 1.5f..8f,
                                stepHalfDp = true,
                                testTagName = "pi_active_dot_radius_slider"
                            ) { PanelPreferences.setPiActiveDotRadius(context, it) }

                            indicatorSlider(
                                title = "Inactive Dot Radius",
                                value = piInactiveDotRadius,
                                valueRange = 1.0f..6f,
                                stepHalfDp = true,
                                testTagName = "pi_inactive_dot_radius_slider"
                            ) { PanelPreferences.setPiInactiveDotRadius(context, it) }
                        }
                        QsPageIndicatorStyle.HORIZONTAL_LINES -> {
                            indicatorSlider(
                                title = "Active Line Thickness",
                                value = piActiveLineThickness,
                                valueRange = 1f..10f,
                                stepHalfDp = true,
                                testTagName = "pi_active_line_thickness_slider"
                            ) { PanelPreferences.setPiActiveLineThickness(context, it) }

                            indicatorSlider(
                                title = "Inactive Line Thickness",
                                value = piInactiveLineThickness,
                                valueRange = 1f..10f,
                                stepHalfDp = true,
                                testTagName = "pi_inactive_line_thickness_slider"
                            ) { PanelPreferences.setPiInactiveLineThickness(context, it) }

                            indicatorSlider(
                                title = "Active Line Width",
                                value = piActiveLineWidth,
                                valueRange = 8f..48f,
                                stepHalfDp = false,
                                testTagName = "pi_active_line_width_slider"
                            ) { PanelPreferences.setPiActiveLineWidth(context, it) }

                            indicatorSlider(
                                title = "Inactive Line Width",
                                value = piInactiveLineWidth,
                                valueRange = 4f..32f,
                                stepHalfDp = false,
                                testTagName = "pi_inactive_line_width_slider"
                            ) { PanelPreferences.setPiInactiveLineWidth(context, it) }
                        }
                        QsPageIndicatorStyle.DOTS_WITH_ACTIVE_LINE -> {
                            indicatorSlider(
                                title = "Active Line Thickness",
                                value = piActiveLineThickness,
                                valueRange = 1f..10f,
                                stepHalfDp = true,
                                testTagName = "pi_active_line_thickness_slider"
                            ) { PanelPreferences.setPiActiveLineThickness(context, it) }

                            indicatorSlider(
                                title = "Active Line Width",
                                value = piActiveLineWidth,
                                valueRange = 8f..48f,
                                stepHalfDp = false,
                                testTagName = "pi_active_line_width_slider"
                            ) { PanelPreferences.setPiActiveLineWidth(context, it) }

                            indicatorSlider(
                                title = "Inactive Dot Radius",
                                value = piInactiveDotRadius,
                                valueRange = 1.0f..6f,
                                stepHalfDp = true,
                                testTagName = "pi_inactive_dot_radius_slider"
                            ) { PanelPreferences.setPiInactiveDotRadius(context, it) }
                        }
                        QsPageIndicatorStyle.SLIDING_TRACK -> {
                            indicatorSlider(
                                title = "Active Sliding Line Thickness",
                                value = piActiveSlidingThickness,
                                valueRange = 1f..12f,
                                stepHalfDp = true,
                                testTagName = "pi_active_sliding_thickness_slider"
                            ) { PanelPreferences.setPiActiveSlidingThickness(context, it) }

                            indicatorSlider(
                                title = "Inactive Sliding Line Thickness",
                                value = piInactiveSlidingThickness,
                                valueRange = 1f..12f,
                                stepHalfDp = true,
                                testTagName = "pi_inactive_sliding_thickness_slider"
                            ) { PanelPreferences.setPiInactiveSlidingThickness(context, it) }
                        }
                    }
                        }
                    }
                }
            }
        }
    }

    val showBrightnessControlsBackgroundCard = @Composable { shape: androidx.compose.ui.graphics.Shape ->
        PinnableCardWrapper("show_brightness_controls_background_card", CustomizeCategory.QS_DESIGN, "Brightness Controls Background") {
            SettingsCard(
                shape = shape,
                modifier = Modifier.testTag("show_brightness_controls_background_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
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
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(com.example.ui.theme.settingsOptionIconBackground(MaterialTheme.colorScheme.primaryContainer)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.BrightnessMedium,
                                contentDescription = null,
                                tint = com.example.ui.theme.settingsOptionIconTint(MaterialTheme.colorScheme.onPrimaryContainer),
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Column(
                            verticalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            Text(
                                text = "Brightness Controls Background",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                lineHeight = 17.sp,
                                style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false)),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Place the brightness icon, -/+ buttons, and percentage inside pill backgrounds.",
                                fontSize = 12.sp,
                                lineHeight = 15.sp,
                                style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false)),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Switch(
                        checked = showBrightnessControlsBackground,
                        onCheckedChange = { PanelPreferences.setShowBrightnessControlsBackground(context, it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                            checkedTrackColor = MaterialTheme.colorScheme.primary,
                            uncheckedThumbColor = MaterialTheme.colorScheme.outline,
                            uncheckedTrackColor = MaterialTheme.colorScheme.surface
                        ),
                        modifier = Modifier.testTag("show_brightness_controls_background_toggle")
                    )
                }
            }
        }
    }

    val pinnedCardsMap = mapOf<String, @Composable (androidx.compose.ui.graphics.Shape) -> Unit>(
        "panel_style_card" to panelStyleCard,
        "android_oreo_style_card" to androidOreoStyleCard,
        "qqs_icon_size_card" to qqsIconSizeCard,
        "qqs_icon_quantity_card" to qqsIconQuantityCard,
        "qqs_complications_row_card" to qqsComplicationsRowCard,
        "legacy_tile_shapes_support_card" to legacyTileShapesSupportCard,
        "tile_shape_selection_card" to tileShapeSelectionCard,
        "complication_tile_shape_selection_card" to complicationTileShapeSelectionCard,
        "complication_arc_thickness_card" to complicationArcThicknessCard,
        "tile_outline_card" to tileOutlineCard,
        "complication_outline_card" to complicationOutlineCard,
        "qs_tile_gradient_card" to qsTileGradientCard,
        "qs_tile_press_animation_card" to qsTilePressAnimationCard,
        "qs_tile_ripple_effect_card" to qsTileRippleEffectCard,
        "qs_page_indicator_style_card" to pageIndicatorStyleCard,
        "clear_all_fab_card" to clearAllFabCard,
        "show_media_in_notif_container_card" to showMediaInNotifContainerCard,
        "compact_media_notification_card" to compactMediaNotificationCard,
        "custom_header_image_card" to customHeaderImageCard,
        "custom_header_monet_gradient_card" to customHeaderMonetGradientCard,
        "solid_monet_surface_card" to solidMonetSurfaceCard,
        "element_colors_preference_card" to elementColorsPreferenceCard,
        "header_status_background_card" to headerStatusBackgroundCard,
        "header_clock_design_card" to headerClockDesignCard,
        "header_date_design_card" to headerDateDesignCard,
        "battery_indicator_design_card" to batteryIndicatorDesignCard,
        "indicator_icons_design_card" to indicatorIconsDesignCard,
        "footer_icon_background_card" to footerIconBackgroundCard,
        "frosted_glass_panel_card" to frostedGlassCard,
        "container_transparency_card" to containerTransparencyCard,
        "header_complication_tiles_card" to headerComplicationTilesCard,
        "brightness_in_qqs_card" to brightnessInQqsCard,
        "brightness_gradient_card" to brightnessGradientCard,
        "show_brightness_controls_background_card" to showBrightnessControlsBackgroundCard,
        "progress_bar_slider_style_card" to progressBarSliderStyleCard,
        "panel_corner_styling_card" to panelCornerStylingCard,
        "panel_side_padding_card" to panelSidePaddingCard,
        "remove_notification_spacing_card" to removeNotificationSpacingCard,
        "panel_top_rim_card" to panelTopRimCard,
        "panel_bottom_accent_card" to panelBottomAccentCard,
        "tile_top_rim_card" to tileTopRimCard,
        "notification_expand_style_card" to notificationExpandStyleCard,
        "notification_quick_action_style_card" to notificationQuickActionStyleCard
    )

    val hiddenDesignIds = buildSet {
        add("header_complication_tiles_card")
        if (!isAndroid16FrostedGlassSupported()) {
            add("frosted_glass_panel_card")
        } else {
            add("container_transparency_card")
        }
        if (isAndroidOreoStyle) {
            val list = mutableListOf(
                "tile_outline_card",
                "complication_outline_card",
                "qs_tile_gradient_card",
                "panel_corner_styling_card",
                "remove_notification_spacing_card"
            )
            if (!enableLegacyTileShapes) {
                list.add("tile_shape_selection_card")
                list.add("complication_tile_shape_selection_card")
            }
            addAll(list)
        }
        if (isAndroidMarshmallowStyle) {
            val list = mutableListOf(
                "tile_outline_card",
                "complication_outline_card",
                "qs_tile_gradient_card",
                "qqs_icon_size_card",
                "qqs_icon_quantity_card",
                "qqs_complications_row_card",
                "qs_page_indicator_style_card"
            )
            if (!enableLegacyTileShapes) {
                list.add("tile_shape_selection_card")
                list.add("complication_tile_shape_selection_card")
            }
            addAll(list)
        }
        if (isAndroidKitKatStyle) {
            val list = mutableListOf(
                "tile_outline_card",
                "complication_outline_card",
                "qs_tile_gradient_card",
                "qqs_icon_size_card",
                "qqs_icon_quantity_card",
                "qqs_complications_row_card",
                "qs_page_indicator_style_card",
                "clear_all_fab_card",
                "custom_header_monet_gradient_card",
                "solid_monet_surface_card",
                "element_colors_preference_card",
                "indicator_icons_design_card",
                "panel_side_padding_card",
                "remove_notification_spacing_card"
            )
            if (!enableLegacyTileShapes) {
                list.add("tile_shape_selection_card")
                list.add("complication_tile_shape_selection_card")
            }
            addAll(list)
        }
    }

    val canonicalPinKey: (String) -> String = { id ->
        when (id) {
            "android_oreo_style_card" -> "panel_style_card"
            "compact_media_notification_card" -> "show_media_in_notif_container_card"
            else -> id
        }
    }

    val subPageForCardId: (String) -> QsDesignSubPage? = { id ->
        when (canonicalPinKey(id)) {
            "qqs_icon_size_card",
            "qqs_icon_quantity_card",
            "legacy_tile_shapes_support_card",
            "tile_shape_selection_card",
            "tile_outline_card",
            "qs_tile_gradient_card",
            "qs_tile_press_animation_card",
            "qs_tile_ripple_effect_card" -> QsDesignSubPage.QS_QQS_ICONS

            "qqs_complications_row_card",
            "complication_tile_shape_selection_card",
            "complication_arc_thickness_card",
            "complication_outline_card" -> QsDesignSubPage.QS_QQS_COMPLICATIONS

            "qs_page_indicator_style_card",
            "show_media_in_notif_container_card",
            "panel_style_card" -> QsDesignSubPage.QS

            "clear_all_fab_card",
            "custom_header_image_card",
            "custom_header_monet_gradient_card",
            "solid_monet_surface_card",
            "header_status_background_card",
            "header_clock_design_card",
            "header_date_design_card",
            "battery_indicator_design_card",
            "indicator_icons_design_card",
            "footer_icon_background_card",
            "brightness_in_qqs_card" -> QsDesignSubPage.QQS

            "element_colors_preference_card",
            "frosted_glass_panel_card",
            "container_transparency_card",
            "progress_bar_slider_style_card",
            "brightness_gradient_card",
            "show_brightness_controls_background_card",
            "panel_corner_styling_card",
            "panel_side_padding_card",
            "remove_notification_spacing_card",
            "panel_top_rim_card",
            "panel_bottom_accent_card",
            "tile_top_rim_card",
            "notification_expand_style_card",
            "notification_quick_action_style_card" -> QsDesignSubPage.OVERALL

            else -> null
        }
    }

    val isVisibleUnpinned: (String, String?) -> Boolean = { cardId, aliasId ->
        val pinned = pinnedIds.contains(cardId) || (aliasId != null && pinnedIds.contains(aliasId))
        val sysHidden = hiddenDesignIds.contains(cardId) || (aliasId != null && hiddenDesignIds.contains(aliasId))
        !sysHidden && !isUserHidden(cardId) && !pinned
    }

    val unpinnedIcons = buildList {
        if (isVisibleUnpinned("qqs_icon_size_card", null)) add(qqsIconSizeCard)
        if (isVisibleUnpinned("qqs_icon_quantity_card", null)) add(qqsIconQuantityCard)
        if (isVisibleUnpinned("legacy_tile_shapes_support_card", null)) add(legacyTileShapesSupportCard)
        if (isVisibleUnpinned("tile_shape_selection_card", null)) add(tileShapeSelectionCard)
        if (isVisibleUnpinned("tile_outline_card", null)) add(tileOutlineCard)
        if (isVisibleUnpinned("qs_tile_gradient_card", null)) add(qsTileGradientCard)
        if (isVisibleUnpinned("qs_tile_press_animation_card", null)) add(qsTilePressAnimationCard)
        if (isVisibleUnpinned("qs_tile_ripple_effect_card", null)) add(qsTileRippleEffectCard)
    }

    val unpinnedComplications = buildList {
        if (isVisibleUnpinned("qqs_complications_row_card", null)) add(qqsComplicationsRowCard)
        if (isVisibleUnpinned("complication_tile_shape_selection_card", null)) add(complicationTileShapeSelectionCard)
        if (isVisibleUnpinned("complication_arc_thickness_card", null)) add(complicationArcThicknessCard)
        if (isVisibleUnpinned("complication_outline_card", null)) add(complicationOutlineCard)
    }

    val unpinnedQs = buildList {
        if (isVisibleUnpinned("qs_page_indicator_style_card", null)) add(pageIndicatorStyleCard)
        if (isVisibleUnpinned("show_media_in_notif_container_card", "compact_media_notification_card")) add(showMediaInNotifContainerCard)
        if (isVisibleUnpinned("panel_style_card", "android_oreo_style_card")) add(panelStyleCard)
    }

    val unpinnedQqs = buildList {
        if (isVisibleUnpinned("clear_all_fab_card", null)) add(clearAllFabCard)
        if (isVisibleUnpinned("custom_header_image_card", null)) add(customHeaderImageCard)
        if (isVisibleUnpinned("custom_header_monet_gradient_card", null)) add(customHeaderMonetGradientCard)
        if (isVisibleUnpinned("solid_monet_surface_card", null)) add(solidMonetSurfaceCard)
        if (isVisibleUnpinned("header_status_background_card", null)) add(headerStatusBackgroundCard)
        if (isVisibleUnpinned("header_clock_design_card", null)) add(headerClockDesignCard)
        if (isVisibleUnpinned("header_date_design_card", null)) add(headerDateDesignCard)
        if (isVisibleUnpinned("battery_indicator_design_card", null)) add(batteryIndicatorDesignCard)
        if (isVisibleUnpinned("indicator_icons_design_card", null)) add(indicatorIconsDesignCard)
        if (isVisibleUnpinned("footer_icon_background_card", null)) add(footerIconBackgroundCard)
        if (isVisibleUnpinned("brightness_in_qqs_card", null)) add(brightnessInQqsCard)
    }

    val unpinnedOverall = buildList {
        if (isVisibleUnpinned("element_colors_preference_card", null)) add(elementColorsPreferenceCard)
        if (isVisibleUnpinned("frosted_glass_panel_card", null)) add(frostedGlassCard)
        if (isVisibleUnpinned("container_transparency_card", null)) add(containerTransparencyCard)
        if (isVisibleUnpinned("progress_bar_slider_style_card", null)) add(progressBarSliderStyleCard)
        if (isVisibleUnpinned("brightness_gradient_card", null)) add(brightnessGradientCard)
        if (isVisibleUnpinned("show_brightness_controls_background_card", null)) add(showBrightnessControlsBackgroundCard)
        if (!isAndroidOreoStyle && isVisibleUnpinned("panel_corner_styling_card", null)) add(panelCornerStylingCard)
        if (isVisibleUnpinned("panel_side_padding_card", null)) add(panelSidePaddingCard)
        if (isVisibleUnpinned("remove_notification_spacing_card", null)) add(removeNotificationSpacingCard)
        if (isVisibleUnpinned("panel_top_rim_card", null)) add(panelTopRimCard)
        if (isVisibleUnpinned("panel_bottom_accent_card", null)) add(panelBottomAccentCard)
        if (isVisibleUnpinned("tile_top_rim_card", null)) add(tileTopRimCard)
        if (isVisibleUnpinned("notification_expand_style_card", null)) add(notificationExpandStyleCard)
        if (isVisibleUnpinned("notification_quick_action_style_card", null)) add(notificationQuickActionStyleCard)
    }

    val pinnedCards = pinnedIds
        .filter { !hiddenDesignIds.contains(it) && !isUserHidden(it) && (subPage == null || subPageForCardId(it) == subPage) }
        .distinctBy(canonicalPinKey)
        .mapNotNull { pinnedCardsMap[it] }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(com.example.ui.theme.settingsCardSpacing())
    ) {
        if (pinnedCards.isNotEmpty()) {
            ListSubheader(
                text = "Pinned",
                icon = Icons.Default.PushPin
            )
            pinnedCards.forEachIndexed { index, card ->
                card(CustomizeCardShapes.getShapeForIndex(index, pinnedCards.size))
            }
        }

        if (subPage != null) {
            val activeUnpinned = when (subPage) {
                QsDesignSubPage.QS_QQS_ICONS -> unpinnedIcons
                QsDesignSubPage.QS_QQS_COMPLICATIONS -> unpinnedComplications
                QsDesignSubPage.QS -> unpinnedQs
                QsDesignSubPage.QQS -> unpinnedQqs
                QsDesignSubPage.OVERALL -> unpinnedOverall
            }

            if (activeUnpinned.isNotEmpty()) {
                activeUnpinned.forEachIndexed { index, card ->
                    card(CustomizeCardShapes.getShapeForIndex(index, activeUnpinned.size))
                }
            } else if (pinnedCards.isEmpty()) {
                AllSectionFeaturesHiddenCard(sectionTitle = subPage.title)
            }
        } else {
            if (unpinnedIcons.isNotEmpty()) {
                CollapsibleSubheaderSection(
                    title = QsDesignSubPage.QS_QQS_ICONS.title,
                    icon = QsDesignSubPage.QS_QQS_ICONS.icon
                ) {
                    unpinnedIcons.forEachIndexed { index, card ->
                        card(CustomizeCardShapes.getShapeForIndex(index, unpinnedIcons.size))
                    }
                }
            }

            if (unpinnedComplications.isNotEmpty()) {
                CollapsibleSubheaderSection(
                    title = QsDesignSubPage.QS_QQS_COMPLICATIONS.title,
                    icon = QsDesignSubPage.QS_QQS_COMPLICATIONS.icon
                ) {
                    unpinnedComplications.forEachIndexed { index, card ->
                        card(CustomizeCardShapes.getShapeForIndex(index, unpinnedComplications.size))
                    }
                }
            }

            if (unpinnedQs.isNotEmpty()) {
                CollapsibleSubheaderSection(
                    title = QsDesignSubPage.QS.title,
                    icon = QsDesignSubPage.QS.icon
                ) {
                    unpinnedQs.forEachIndexed { index, card ->
                        card(CustomizeCardShapes.getShapeForIndex(index, unpinnedQs.size))
                    }
                }
            }

            if (unpinnedQqs.isNotEmpty()) {
                CollapsibleSubheaderSection(
                    title = QsDesignSubPage.QQS.title,
                    icon = QsDesignSubPage.QQS.icon
                ) {
                    unpinnedQqs.forEachIndexed { index, card ->
                        card(CustomizeCardShapes.getShapeForIndex(index, unpinnedQqs.size))
                    }
                }
            }

            if (unpinnedOverall.isNotEmpty()) {
                CollapsibleSubheaderSection(
                    title = QsDesignSubPage.OVERALL.title,
                    icon = QsDesignSubPage.OVERALL.icon
                ) {
                    unpinnedOverall.forEachIndexed { index, card ->
                        card(CustomizeCardShapes.getShapeForIndex(index, unpinnedOverall.size))
                    }
                }
            }

            if (pinnedCards.isEmpty() &&
                unpinnedIcons.isEmpty() &&
                unpinnedComplications.isEmpty() &&
                unpinnedQs.isEmpty() &&
                unpinnedQqs.isEmpty() &&
                unpinnedOverall.isEmpty()
            ) {
                AllSectionFeaturesHiddenCard(sectionTitle = "Quick Settings Design")
            }
        }
    }

    if (showImportDialog) {
        ImportXmlShapeDialog(
            onDismiss = { showImportDialog = false },
            onShapeImported = { importedItem ->
                PanelPreferences.setEnabledTileShapeId(context, importedItem.id)
                showImportDialog = false
            }
        )
    }

    if (showComplicationImportDialog) {
        ImportXmlShapeDialog(
            onDismiss = { showComplicationImportDialog = false },
            onShapeImported = { importedItem ->
                PanelPreferences.setComplicationTileShapeId(context, importedItem.id)
                showComplicationImportDialog = false
            }
        )
    }

    if (showFabImportDialog) {
        ImportXmlShapeDialog(
            onDismiss = { showFabImportDialog = false },
            onShapeImported = { importedItem ->
                PanelPreferences.setClearAllFabShapeId(context, importedItem.id)
                showFabImportDialog = false
            }
        )
    }
}

@Composable
fun ImportXmlShapeDialog(
    onDismiss: () -> Unit,
    onShapeImported: (QsShapeItem) -> Unit
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var pathInput by remember { mutableStateOf("") }
    var xmlInput by remember { mutableStateOf("") }
    var shapeLabel by remember { mutableStateOf("") }
    var vpWidthInput by remember { mutableStateOf("100") }
    var vpHeightInput by remember { mutableStateOf("100") }
    var showVpSettings by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var pickedFileName by remember { mutableStateOf<String?>(null) }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val inputStream = context.contentResolver.openInputStream(uri)
                if (inputStream != null) {
                    val content = inputStream.bufferedReader().use { it.readText() }
                    xmlInput = content
                    var fileName: String? = null
                    context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                        if (cursor.moveToFirst()) {
                            val nameIdx = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                            if (nameIdx >= 0) fileName = cursor.getString(nameIdx)
                        }
                    }
                    pickedFileName = fileName
                    if (shapeLabel.isBlank()) {
                        shapeLabel = fileName?.removeSuffix(".xml")?.replace('_', ' ')?.replace('-', ' ')?.trim()?.split(" ")?.joinToString(" ") { word ->
                            word.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
                        } ?: "Custom Shape"
                    }
                    errorMessage = null
                }
            } catch (e: Exception) {
                errorMessage = "Failed to read file: ${e.message}"
            }
        }
    }

    val parsedShape: QsShapeItem? = remember(selectedTab, pathInput, xmlInput, vpWidthInput, vpHeightInput, shapeLabel) {
        val vpW = vpWidthInput.toFloatOrNull() ?: 100f
        val vpH = vpHeightInput.toFloatOrNull() ?: 100f
        when (selectedTab) {
            0 -> {
                if (pathInput.isNotBlank()) {
                    try {
                        errorMessage = null
                        QsShapeManager.parseShapeInput(pathInput, shapeLabel.ifBlank { "Preview" }, vpW, vpH)
                    } catch (e: Exception) {
                        errorMessage = e.message
                        null
                    }
                } else {
                    errorMessage = null
                    null
                }
            }
            else -> {
                if (xmlInput.isNotBlank()) {
                    try {
                        errorMessage = null
                        QsShapeManager.parseShapeInput(xmlInput, shapeLabel.ifBlank { "Preview" }, vpW, vpH)
                    } catch (e: Exception) {
                        errorMessage = e.message
                        null
                    }
                } else {
                    errorMessage = null
                    null
                }
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.55f))
                .imePadding()
                .padding(horizontal = 16.dp, vertical = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .heightIn(max = 760.dp),
                shape = RoundedCornerShape(32.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = 8.dp,
                shadowElevation = 20.dp
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 24.dp, end = 16.dp, top = 20.dp, bottom = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            SettingsTitleDescription(
                                title = "Add Custom Tile Shape",
                                description = "Vector path & XML drawable styling",
                                titleFontSize = 19.sp,
                                descriptionFontSize = 12.sp
                            )
                        }

                        ExpressiveIconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close",
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                        thickness = 1.dp
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 24.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHighest,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                val tabs = listOf(
                                    Triple(0, "Paste Path", Icons.Default.Draw),
                                    Triple(1, "Paste XML", Icons.Default.Code),
                                    Triple(2, "Pick File", Icons.Default.UploadFile)
                                )
                                val tabTags = listOf("tab_paste_path", "tab_paste_xml", "tab_pick_file")

                                tabs.forEachIndexed { index, (tabIndex, title, icon) ->
                                    val isSelected = selectedTab == tabIndex
                                    val tabInteraction = remember { MutableInteractionSource() }
                                    val tabPress = rememberExpressivePressProgress(tabInteraction)
                                    val tabScale = lerp(1f, 0.93f, tabPress).coerceIn(0.84f, 1.07f)
                                    val tabShape = SegmentedButtonShapes.animateShape(
                                        index = index,
                                        count = tabs.size,
                                        isSelected = isSelected,
                                        pressProgress = tabPress,
                                        pressedCorner = 10.dp
                                    )
                                    val bgCol by animateColorAsState(
                                        settingsChooserTabContainerColor(
                                            isTabActive = isSelected,
                                            material3Selected = MaterialTheme.colorScheme.primary,
                                            material3Unselected = Color.Transparent
                                        ),
                                        animationSpec = ExpressiveMotion.effectsFast(),
                                        label = "tab_bg"
                                    )
                                    val contentCol by animateColorAsState(
                                        settingsChooserTabContentColor(isSelected),
                                        animationSpec = ExpressiveMotion.effectsFast(),
                                        label = "tab_content"
                                    )

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .graphicsLayer {
                                                scaleX = tabScale
                                                scaleY = tabScale
                                            }
                                            .clip(tabShape)
                                            .background(bgCol)
                                            .material2TabIndicator(isSelected)
                                            .clickable(
                                                interactionSource = tabInteraction,
                                                indication = null
                                            ) { selectedTab = tabIndex }
                                            .padding(vertical = 10.dp)
                                            .testTag(tabTags[index]),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = icon,
                                                contentDescription = null,
                                                tint = contentCol,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = title,
                                                fontSize = 12.sp,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                color = contentCol
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        when (selectedTab) {
                            0 -> {
                                Card(
                                    shape = RoundedCornerShape(22.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Draw,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Text(
                                                    text = "Vector Path Data",
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            }

                                            ExpressiveFilterChip(
                                                selected = showVpSettings,
                                                onClick = { showVpSettings = !showVpSettings },
                                                label = {
                                                    Text(
                                                        text = "Viewport: ${vpWidthInput}×${vpHeightInput}",
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                },
                                                leadingIcon = {
                                                    Icon(
                                                        imageVector = Icons.Default.Tune,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(13.dp)
                                                    )
                                                }
                                            )
                                        }

                                        AnimatedVisibility(visible = showVpSettings) {
                                            Surface(
                                                shape = RoundedCornerShape(14.dp),
                                                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(10.dp),
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                ) {
                                                    OutlinedTextField(
                                                        value = vpWidthInput,
                                                        onValueChange = { vpWidthInput = it },
                                                        label = { Text("Viewport Width", fontSize = 11.sp) },
                                                        modifier = Modifier.weight(1f),
                                                        singleLine = true,
                                                        shape = RoundedCornerShape(12.dp),
                                                        textStyle = TextStyle(fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                                                    )
                                                    OutlinedTextField(
                                                        value = vpHeightInput,
                                                        onValueChange = { vpHeightInput = it },
                                                        label = { Text("Viewport Height", fontSize = 11.sp) },
                                                        modifier = Modifier.weight(1f),
                                                        singleLine = true,
                                                        shape = RoundedCornerShape(12.dp),
                                                        textStyle = TextStyle(fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                                                    )
                                                }
                                            }
                                        }

                                        OutlinedTextField(
                                            value = pathInput,
                                            onValueChange = { pathInput = it },
                                            placeholder = {
                                                Text(
                                                    "Paste raw SVG or Vector path data here...\n(e.g., M 50,0 C 77.6,0 100,22.4 100,50 ... Z)",
                                                    fontSize = 12.sp,
                                                    fontFamily = FontFamily.Monospace,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                                )
                                            },
                                            shape = RoundedCornerShape(16.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 100.dp, max = 150.dp)
                                                .testTag("shape_path_input"),
                                            textStyle = TextStyle(fontSize = 12.sp, fontFamily = FontFamily.Monospace),
                                            maxLines = 6
                                        )

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.End,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (pathInput.isNotBlank()) {
                                                ExpressiveTextButton(
                                                    onClick = { pathInput = "" },
                                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Clear,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text("Clear", fontSize = 11.sp)
                                                }
                                                Spacer(modifier = Modifier.width(6.dp))
                                            }

                                            ExpressiveFilledTonalButton(
                                                onClick = {
                                                    val clipText = clipboardManager.getText()?.text
                                                    if (!clipText.isNullOrBlank()) {
                                                        pathInput = clipText
                                                    } else {
                                                        Toast.makeText(context, "Clipboard is empty", Toast.LENGTH_SHORT).show()
                                                    }
                                                },
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.ContentPaste,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Paste Clipboard", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                            }
                                        }
                                    }
                                }
                            }
                            1 -> {
                                Card(
                                    shape = RoundedCornerShape(22.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Code,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Text(
                                                    text = "Vector XML Code",
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        }

                                        OutlinedTextField(
                                            value = xmlInput,
                                            onValueChange = { xmlInput = it },
                                            placeholder = {
                                                Text(
                                                    "Paste full <vector> XML or <path android:pathData=\"...\" /> here...",
                                                    fontSize = 12.sp,
                                                    fontFamily = FontFamily.Monospace,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                                )
                                            },
                                            shape = RoundedCornerShape(16.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 100.dp, max = 150.dp)
                                                .testTag("shape_xml_input"),
                                            textStyle = TextStyle(fontSize = 12.sp, fontFamily = FontFamily.Monospace),
                                            maxLines = 6
                                        )

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.End,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (xmlInput.isNotBlank()) {
                                                ExpressiveTextButton(
                                                    onClick = { xmlInput = "" },
                                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Clear,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text("Clear", fontSize = 11.sp)
                                                }
                                                Spacer(modifier = Modifier.width(6.dp))
                                            }

                                            ExpressiveFilledTonalButton(
                                                onClick = {
                                                    val clipText = clipboardManager.getText()?.text
                                                    if (!clipText.isNullOrBlank()) {
                                                        xmlInput = clipText
                                                    } else {
                                                        Toast.makeText(context, "Clipboard is empty", Toast.LENGTH_SHORT).show()
                                                    }
                                                },
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.ContentPaste,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Paste Clipboard", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                            }
                                        }
                                    }
                                }
                            }
                            else -> {
                                Card(
                                    shape = RoundedCornerShape(22.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.UploadFile,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = "Import XML Drawable File",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }

                                        ExpressiveOutlinedButton(
                                            onClick = { filePickerLauncher.launch("*/*") },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("pick_xml_file_button"),
                                            restingCorner = 14.dp,
                                            pressedCorner = 8.dp
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.UploadFile,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(pickedFileName ?: "Choose XML File (.xml)")
                                        }

                                        if (xmlInput.isNotBlank()) {
                                            Text(
                                                text = "Loaded ${xmlInput.length} characters of XML data.",
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Shape Label Input
                        OutlinedTextField(
                            value = shapeLabel,
                            onValueChange = { shapeLabel = it },
                            label = { Text("Shape Name / Label") },
                            placeholder = { Text("e.g. Hexagon, Shield, Star") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("shape_label_input"),
                            textStyle = TextStyle(fontSize = 13.sp)
                        )

                        // Live Preview Card
                        if (parsedShape != null) {
                            Card(
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHighest)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        val previewComposeShape = remember(parsedShape.id) {
                                            QsShapeManager.getComposeShape(parsedShape.id)
                                        }
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(previewComposeShape)
                                                .background(MaterialTheme.colorScheme.primary),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onPrimary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        SettingsTitleDescription(
                                            title = shapeLabel.ifBlank { "Custom Shape" },
                                            description = "Valid Path • Viewport ${parsedShape.viewportWidth.toInt()}×${parsedShape.viewportHeight.toInt()}",
                                            titleFontSize = 13.sp,
                                            descriptionFontSize = 11.sp,
                                            descriptionColor = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }

                        if (errorMessage != null) {
                            Text(
                                text = errorMessage ?: "",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }

                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                        thickness = 1.dp
                    )

                    // Footer actions
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 16.dp),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ExpressiveTextButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("cancel_import_shape_button")
                        ) {
                            Text("Cancel")
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        ExpressiveButton(
                            onClick = {
                                if (parsedShape != null) {
                                    val result = QsShapeManager.importShape(
                                        context,
                                        parsedShape.pathData,
                                        parsedShape.label,
                                        parsedShape.viewportWidth,
                                        parsedShape.viewportHeight
                                    )
                                    if (result.isSuccess) {
                                        val importedItem = result.getOrNull()!!
                                        onShapeImported(importedItem)
                                        Toast.makeText(context, "Successfully added custom shape \"${importedItem.label}\"", Toast.LENGTH_SHORT).show()
                                    } else {
                                        errorMessage = "Failed to save shape: ${result.exceptionOrNull()?.message}"
                                    }
                                } else {
                                    errorMessage = "Please enter valid path data or XML first."
                                }
                            },
                            enabled = (parsedShape != null),
                            modifier = Modifier.testTag("save_custom_shape_button")
                        ) {
                            Icon(imageVector = Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Save Shape")
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun TabbedHeaderClockChooser(
    selectedStyle: HeaderClockStyle,
    onSelectStyle: (HeaderClockStyle) -> Unit,
    tabTagPrefix: String,
    pagerTag: String,
    itemTagPrefix: String,
    showDigitalWithAnalog: Boolean = false,
    modifier: Modifier = Modifier
) {
    val categories = HeaderClockCategory.entries
    val pages = remember {
        categories.flatMap { cat ->
            HeaderClockStyle.entries
                .filter { it.category == cat }
                .chunked(4)
                .map { cat to it }
        }
    }
    val initialPage = remember { pages.indexOfFirst { selectedStyle in it.second }.coerceAtLeast(0) }
    val pagerState = rememberPagerState(initialPage = initialPage, pageCount = { pages.size })
    val scope = rememberCoroutineScope()

    LaunchedEffect(selectedStyle) {
        val targetPage = pages.indexOfFirst { selectedStyle in it.second }
        if (targetPage >= 0 && targetPage != pagerState.currentPage) {
            pagerState.animateScrollToPage(targetPage)
        }
    }

    val targetPageSafe = pagerState.targetPage.coerceIn(0, pages.lastIndex)
    val activeCategory = pages[targetPageSafe].first
    val activeCategoryPageIndices = remember(activeCategory) {
        pages.mapIndexedNotNull { idx, (cat, _) -> if (cat == activeCategory) idx else null }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            categories.forEachIndexed { idx, category ->
                val isTabActive = activeCategory == category
                val ownsSelectedStyle = selectedStyle.category == category
                val tabColor by animateColorAsState(
                    targetValue = settingsChooserTabContainerColor(isTabActive),
                    label = "clock_tab_bg_${category.id}"
                )
                val tabTextColor by animateColorAsState(
                    targetValue = settingsChooserTabContentColor(isTabActive),
                    label = "clock_tab_fg_${category.id}"
                )
                val tabInteraction = remember { MutableInteractionSource() }
                val tabPress = rememberExpressivePressProgress(tabInteraction)
                val tabScale = lerp(1f, 0.92f, tabPress).coerceIn(0.84f, 1.07f)
                val tabShape = SegmentedButtonShapes.animateShape(
                    index = idx,
                    count = categories.size,
                    isSelected = isTabActive,
                    pressProgress = tabPress,
                    pressedCorner = 10.dp
                )
                Surface(
                    onClick = {
                        val catPages = pages.mapIndexedNotNull { pIdx, (c, _) -> if (c == category) pIdx else null }
                        if (catPages.isNotEmpty()) {
                            val nextTarget = if (isTabActive && catPages.size > 1) {
                                val curSub = catPages.indexOf(targetPageSafe)
                                catPages[(curSub + 1) % catPages.size]
                            } else {
                                catPages.first()
                            }
                            scope.launch { pagerState.animateScrollToPage(nextTarget) }
                        }
                    },
                    shape = tabShape,
                    color = tabColor,
                    interactionSource = tabInteraction,
                    modifier = Modifier
                        .weight(1f)
                        .graphicsLayer {
                            scaleX = tabScale
                            scaleY = tabScale
                        }
                        .material2TabIndicator(isTabActive)
                        .heightIn(min = 42.dp)
                        .testTag("${tabTagPrefix}_${category.id}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (!isTabActive && ownsSelectedStyle) {
                            Box(
                                modifier = Modifier
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary)
                            )
                        }
                        Text(
                            text = category.label,
                            fontSize = 11.5.sp,
                            fontWeight = if (isTabActive) FontWeight.Bold else FontWeight.Medium,
                            color = tabTextColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                        )
                    }
                }
            }
        }

        // Isolate HorizontalPager scroll semantics from enclosing SettingsCard(combinedClickable)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .semantics(mergeDescendants = true) {}
        ) {
        HorizontalPager(
            state = pagerState,
            pageSpacing = 8.dp,
            beyondViewportPageCount = 1,
            modifier = Modifier
                .fillMaxWidth()
                .testTag(pagerTag)
        ) { pageIndex ->
            val pageStyles = pages[pageIndex].second
            val rows = remember(pageStyles) { pageStyles.chunked(2) }
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                rows.forEachIndexed { rowIndex, rowStyles ->
                    val isFirstRow = rowIndex == 0
                    val isLastRow = rowIndex == rows.lastIndex
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        rowStyles.forEachIndexed { colIndex, style ->
                            val isSelected = selectedStyle == style
                            val isFirstCol = colIndex == 0
                            val isLastCol = colIndex == rowStyles.lastIndex
                            val tileInteraction = remember { MutableInteractionSource() }
                            val tilePress = rememberExpressivePressProgress(tileInteraction)
                            val tileScale = lerp(1f, 0.94f, tilePress).coerceIn(0.85f, 1.06f)
                            val tileShape = animateExpressiveFourCornerShape(
                                topStart = if (isSelected) 48.dp else if (isFirstRow && isFirstCol) 16.dp else 4.dp,
                                topEnd = if (isSelected) 48.dp else if (isFirstRow && isLastCol) 16.dp else 4.dp,
                                bottomEnd = if (isSelected) 48.dp else if (isLastRow && isLastCol) 16.dp else 4.dp,
                                bottomStart = if (isSelected) 48.dp else if (isLastRow && isFirstCol) 16.dp else 4.dp,
                                pressProgress = tilePress,
                                pressedCorner = 12.dp
                            )
                            val tileColor by animateColorAsState(
                                targetValue = settingsChooserContainerColor(isSelected),
                                animationSpec = ExpressiveMotion.effectsFast(),
                                label = "clock_tile_bg_${style.id}"
                            )
                            val isMaterial2 = LocalIsMaterial2Settings.current
                            val useInvertedClock = isSelected && !isMaterial2
                            Surface(
                                onClick = { onSelectStyle(style) },
                                shape = tileShape,
                                color = tileColor,
                                border = settingsChooserBorder(isSelected),
                                interactionSource = tileInteraction,
                                modifier = Modifier
                                    .weight(1f)
                                    .graphicsLayer {
                                        scaleX = tileScale
                                        scaleY = tileScale
                                    }
                                    .heightIn(min = 84.dp)
                                    .testTag("${itemTagPrefix}_${style.id}")
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically)
                                ) {
                                    val previewTextColor = if (useInvertedClock) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else if (isSelected && isMaterial2) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                    val isDarkPreviewClock = androidx.compose.foundation.isSystemInDarkTheme()
                                    val unifiedClockAccent = com.example.ui.theme.getHeaderIndicatorsElementColor(isDarkPreviewClock)
                                    val unifiedClockOnAccent = com.example.ui.theme.getHeaderIndicatorsOnElementColor(isDarkPreviewClock)
                                    val previewAccentColor = if (useInvertedClock) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else if (isSelected && isMaterial2) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        unifiedClockAccent
                                    }
                                    HeaderClockDisplay(
                                        hours = "12",
                                        minutes = "35",
                                        amPm = "PM",
                                        is24Hour = false,
                                        style = style,
                                        textColor = previewTextColor,
                                        accentColor = previewAccentColor,
                                        pillPrimaryColor = if (useInvertedClock) MaterialTheme.colorScheme.onPrimary else if (isSelected && isMaterial2) MaterialTheme.colorScheme.primary else unifiedClockAccent,
                                        pillPrimaryTextColor = if (useInvertedClock) MaterialTheme.colorScheme.primary else if (isSelected && isMaterial2) MaterialTheme.colorScheme.onPrimary else unifiedClockOnAccent,
                                        pillSecondaryColor = previewTextColor.copy(alpha = 0.16f),
                                        pillSecondaryTextColor = previewTextColor,
                                        isPreview = true,
                                        showDigitalWithAnalog = showDigitalWithAnalog
                                    )
                                    Text(
                                        text = style.label,
                                        fontSize = 11.5.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = settingsChooserSubtitleColor(
                                            isSelected = isSelected,
                                            material3Selected = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.92f)
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        }

        if (activeCategoryPageIndices.size > 1) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                activeCategoryPageIndices.forEachIndexed { subIdx, globalPageIdx ->
                    val isSubActive = targetPageSafe == globalPageIdx
                    val ownsStyleOnSubPage = selectedStyle in pages[globalPageIdx].second
                    val subInteraction = remember { MutableInteractionSource() }
                    val subPress = rememberExpressivePressProgress(subInteraction)
                    val subScale = lerp(1f, 0.92f, subPress).coerceIn(0.84f, 1.07f)
                    val subShape = SegmentedButtonShapes.animateShape(
                        index = subIdx,
                        count = activeCategoryPageIndices.size,
                        isSelected = isSubActive,
                        pressProgress = subPress,
                        pressedCorner = 10.dp
                    )
                    Surface(
                        onClick = { scope.launch { pagerState.animateScrollToPage(globalPageIdx) } },
                        shape = subShape,
                        color = settingsChooserContainerColor(isSubActive),
                        border = settingsChooserBorder(isSubActive),
                        interactionSource = subInteraction,
                        modifier = Modifier
                            .graphicsLayer {
                                scaleX = subScale
                                scaleY = subScale
                            }
                            .widthIn(min = 56.dp)
                            .heightIn(min = 32.dp)
                            .testTag("${tabTagPrefix}_subpage_${subIdx}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (!isSubActive && ownsStyleOnSubPage) {
                                Box(
                                    modifier = Modifier
                                        .size(4.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary)
                                )
                            }
                            Text(
                                text = "${subIdx + 1}",
                                fontSize = 11.sp,
                                fontWeight = if (isSubActive) FontWeight.Bold else FontWeight.Medium,
                                color = settingsChooserContentColor(isSubActive),
                                style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun TabbedHeaderDateChooser(
    selectedStyle: HeaderDateStyle,
    onSelectStyle: (HeaderDateStyle) -> Unit,
    previewDate: java.util.Date,
    tabTagPrefix: String,
    pagerTag: String,
    itemTagPrefix: String,
    modifier: Modifier = Modifier
) {
    val categories = HeaderDateCategory.entries
    val pages = remember {
        categories.flatMap { cat ->
            HeaderDateStyle.entries
                .filter { it.category == cat }
                .chunked(4)
                .map { cat to it }
        }
    }
    val initialPage = remember { pages.indexOfFirst { selectedStyle in it.second }.coerceAtLeast(0) }
    val pagerState = rememberPagerState(initialPage = initialPage, pageCount = { pages.size })
    val scope = rememberCoroutineScope()

    LaunchedEffect(selectedStyle) {
        val targetPage = pages.indexOfFirst { selectedStyle in it.second }
        if (targetPage >= 0 && targetPage != pagerState.currentPage) {
            pagerState.animateScrollToPage(targetPage)
        }
    }

    val targetPageSafe = pagerState.targetPage.coerceIn(0, pages.lastIndex)
    val activeCategory = pages[targetPageSafe].first
    val activeCategoryPageIndices = remember(activeCategory) {
        pages.mapIndexedNotNull { idx, (cat, _) -> if (cat == activeCategory) idx else null }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            categories.forEachIndexed { idx, category ->
                val isTabActive = activeCategory == category
                val ownsSelectedStyle = selectedStyle.category == category
                val tabColor by animateColorAsState(
                    targetValue = settingsChooserTabContainerColor(isTabActive),
                    label = "date_tab_bg_${category.id}"
                )
                val tabTextColor by animateColorAsState(
                    targetValue = settingsChooserTabContentColor(isTabActive),
                    label = "date_tab_fg_${category.id}"
                )
                val tabInteraction = remember { MutableInteractionSource() }
                val tabPress = rememberExpressivePressProgress(tabInteraction)
                val tabScale = lerp(1f, 0.92f, tabPress).coerceIn(0.84f, 1.07f)
                val tabShape = SegmentedButtonShapes.animateShape(
                    index = idx,
                    count = categories.size,
                    isSelected = isTabActive,
                    pressProgress = tabPress,
                    pressedCorner = 10.dp
                )
                Surface(
                    onClick = {
                        val catPages = pages.mapIndexedNotNull { pIdx, (c, _) -> if (c == category) pIdx else null }
                        if (catPages.isNotEmpty()) {
                            val nextTarget = if (isTabActive && catPages.size > 1) {
                                val curSub = catPages.indexOf(targetPageSafe)
                                catPages[(curSub + 1) % catPages.size]
                            } else {
                                catPages.first()
                            }
                            scope.launch { pagerState.animateScrollToPage(nextTarget) }
                        }
                    },
                    shape = tabShape,
                    color = tabColor,
                    interactionSource = tabInteraction,
                    modifier = Modifier
                        .weight(1f)
                        .graphicsLayer {
                            scaleX = tabScale
                            scaleY = tabScale
                        }
                        .material2TabIndicator(isTabActive)
                        .heightIn(min = 42.dp)
                        .testTag("${tabTagPrefix}_${category.id}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (!isTabActive && ownsSelectedStyle) {
                            Box(
                                modifier = Modifier
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary)
                            )
                        }
                        Text(
                            text = category.label,
                            fontSize = 11.5.sp,
                            fontWeight = if (isTabActive) FontWeight.Bold else FontWeight.Medium,
                            color = tabTextColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                        )
                    }
                }
            }
        }

        // Isolate HorizontalPager scroll semantics from enclosing SettingsCard(combinedClickable)
        // so card children keep vertical performScrollTo() and clean TalkBack boundaries.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .semantics(mergeDescendants = true) {}
        ) {
            HorizontalPager(
                state = pagerState,
                pageSpacing = 8.dp,
                beyondViewportPageCount = 1,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(pagerTag)
            ) { pageIndex ->
                val pageStyles = pages[pageIndex].second
                val rows = remember(pageStyles) { pageStyles.chunked(2) }
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    rows.forEachIndexed { rowIndex, rowStyles ->
                        val isFirstRow = rowIndex == 0
                        val isLastRow = rowIndex == rows.lastIndex
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            rowStyles.forEachIndexed { colIndex, style ->
                                val isSelected = selectedStyle == style
                                val isFirstCol = colIndex == 0
                                val isLastCol = colIndex == rowStyles.lastIndex
                                val tileInteraction = remember { MutableInteractionSource() }
                                val tilePress = rememberExpressivePressProgress(tileInteraction)
                                val tileScale = lerp(1f, 0.94f, tilePress).coerceIn(0.85f, 1.06f)
                                val tileShape = animateExpressiveFourCornerShape(
                                    topStart = if (isSelected) 48.dp else if (isFirstRow && isFirstCol) 16.dp else 4.dp,
                                    topEnd = if (isSelected) 48.dp else if (isFirstRow && isLastCol) 16.dp else 4.dp,
                                    bottomEnd = if (isSelected) 48.dp else if (isLastRow && isLastCol) 16.dp else 4.dp,
                                    bottomStart = if (isSelected) 48.dp else if (isLastRow && isFirstCol) 16.dp else 4.dp,
                                    pressProgress = tilePress,
                                    pressedCorner = 12.dp
                                )
                                val tileColor by animateColorAsState(
                                    targetValue = settingsChooserContainerColor(isSelected),
                                    animationSpec = ExpressiveMotion.effectsFast(),
                                    label = "date_tile_bg_${style.id}"
                                )
                                val isMaterial2 = LocalIsMaterial2Settings.current
                                val useInvertedDate = isSelected && !isMaterial2
                                Surface(
                                    onClick = { onSelectStyle(style) },
                                    shape = tileShape,
                                    color = tileColor,
                                    border = settingsChooserBorder(isSelected),
                                    interactionSource = tileInteraction,
                                    modifier = Modifier
                                        .weight(1f)
                                        .graphicsLayer {
                                            scaleX = tileScale
                                            scaleY = tileScale
                                        }
                                        .heightIn(min = 76.dp)
                                        .testTag("${itemTagPrefix}_${style.id}")
                                ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 11.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically)
                                ) {
                                    val previewTextColor = if (useInvertedDate) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else if (isSelected && isMaterial2) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                    val isDarkPreviewDate = androidx.compose.foundation.isSystemInDarkTheme()
                                    val unifiedDateAccent = com.example.ui.theme.getHeaderIndicatorsElementColor(isDarkPreviewDate)
                                    val unifiedDateOnAccent = com.example.ui.theme.getHeaderIndicatorsOnElementColor(isDarkPreviewDate)
                                    val previewAccentColor = if (useInvertedDate) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else if (isSelected && isMaterial2) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        unifiedDateAccent
                                    }
                                    HeaderDateDisplay(
                                        date = previewDate,
                                        style = style,
                                        textColor = previewTextColor,
                                        accentColor = previewAccentColor,
                                        pillPrimaryColor = if (useInvertedDate) MaterialTheme.colorScheme.onPrimary else if (isSelected && isMaterial2) MaterialTheme.colorScheme.primary else unifiedDateAccent,
                                        pillPrimaryTextColor = if (useInvertedDate) MaterialTheme.colorScheme.primary else if (isSelected && isMaterial2) MaterialTheme.colorScheme.onPrimary else unifiedDateOnAccent,
                                        pillSecondaryColor = previewTextColor.copy(alpha = 0.16f),
                                        baseFontSize = 13.sp,
                                        isPreview = true
                                    )
                                    Text(
                                        text = style.label,
                                        fontSize = 11.5.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = settingsChooserSubtitleColor(
                                            isSelected = isSelected,
                                            material3Selected = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.92f)
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        }

        if (activeCategoryPageIndices.size > 1) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                activeCategoryPageIndices.forEachIndexed { subIdx, globalPageIdx ->
                    val isSubActive = targetPageSafe == globalPageIdx
                    val ownsStyleOnSubPage = selectedStyle in pages[globalPageIdx].second
                    val subInteraction = remember { MutableInteractionSource() }
                    val subPress = rememberExpressivePressProgress(subInteraction)
                    val subScale = lerp(1f, 0.92f, subPress).coerceIn(0.84f, 1.07f)
                    val subShape = SegmentedButtonShapes.animateShape(
                        index = subIdx,
                        count = activeCategoryPageIndices.size,
                        isSelected = isSubActive,
                        pressProgress = subPress,
                        pressedCorner = 10.dp
                    )
                    Surface(
                        onClick = { scope.launch { pagerState.animateScrollToPage(globalPageIdx) } },
                        shape = subShape,
                        color = settingsChooserContainerColor(isSubActive),
                        border = settingsChooserBorder(isSubActive),
                        interactionSource = subInteraction,
                        modifier = Modifier
                            .graphicsLayer {
                                scaleX = subScale
                                scaleY = subScale
                            }
                            .widthIn(min = 56.dp)
                            .heightIn(min = 32.dp)
                            .testTag("${tabTagPrefix}_subpage_${subIdx}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (!isSubActive && ownsStyleOnSubPage) {
                                Box(
                                    modifier = Modifier
                                        .size(4.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary)
                                )
                            }
                            Text(
                                text = "${subIdx + 1}",
                                fontSize = 11.sp,
                                fontWeight = if (isSubActive) FontWeight.Bold else FontWeight.Medium,
                                color = settingsChooserContentColor(isSubActive),
                                style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ShapeSelectorRow(
    title: String,
    description: String,
    currentShapeId: String,
    onSelectShape: (String) -> Unit,
    allShapes: List<QsShapeItem>,
    testTagPrefix: String
) {
    val builtInShapes = remember(allShapes) { allShapes.filter { !it.isCustom } }
    val customShapes = remember(allShapes) { allShapes.filter { it.isCustom } }

    val categories = listOf(
        Pair("builtin", "Built-In (${builtInShapes.size})"),
        Pair("custom", "Custom (${customShapes.size})")
    )

    val selectedShapeItem = remember(currentShapeId, allShapes) {
        allShapes.firstOrNull {
            it.id.equals(currentShapeId, ignoreCase = true) ||
                (it.id == "pill" && (currentShapeId.equals("12dp_square", true) || currentShapeId.equals("12dp", true)))
        } ?: allShapes.firstOrNull()
    }

    var activeCategory by rememberSaveable(testTagPrefix) {
        mutableStateOf(if (selectedShapeItem?.isCustom == true) "custom" else "builtin")
    }

    LaunchedEffect(selectedShapeItem?.id) {
        if (selectedShapeItem != null) {
            activeCategory = if (selectedShapeItem.isCustom) "custom" else "builtin"
        }
    }

    val displayedShapes = if (activeCategory == "custom") customShapes else builtInShapes
    val listState = rememberLazyListState()

    LaunchedEffect(activeCategory, selectedShapeItem?.id) {
        if (selectedShapeItem != null) {
            val idx = displayedShapes.indexOfFirst { it.id == selectedShapeItem.id }
            if (idx >= 0) {
                listState.animateScrollToItem(idx)
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (title.isNotEmpty()) {
            Column(modifier = Modifier.padding(horizontal = 4.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (description.isNotEmpty()) {
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Category Tabs (Built-In vs Custom)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            categories.forEachIndexed { idx, (catId, catLabel) ->
                val isTabActive = activeCategory == catId
                val ownsSelectedShape = selectedShapeItem != null &&
                    ((catId == "custom" && selectedShapeItem.isCustom) ||
                        (catId == "builtin" && !selectedShapeItem.isCustom))
                val tabColor by animateColorAsState(
                    targetValue = settingsChooserTabContainerColor(isTabActive),
                    label = "shape_tab_bg_$catId"
                )
                val tabTextColor by animateColorAsState(
                    targetValue = settingsChooserTabContentColor(isTabActive),
                    label = "shape_tab_fg_$catId"
                )
                val tabInteraction = remember { MutableInteractionSource() }
                val tabPress = rememberExpressivePressProgress(tabInteraction)
                val tabScale = lerp(1f, 0.92f, tabPress).coerceIn(0.84f, 1.07f)
                val tabShape = SegmentedButtonShapes.animateShape(
                    index = idx,
                    count = categories.size,
                    isSelected = isTabActive,
                    pressProgress = tabPress,
                    pressedCorner = 10.dp
                )
                Surface(
                    onClick = { activeCategory = catId },
                    shape = tabShape,
                    color = tabColor,
                    interactionSource = tabInteraction,
                    modifier = Modifier
                        .weight(1f)
                        .graphicsLayer {
                            scaleX = tabScale
                            scaleY = tabScale
                        }
                        .material2TabIndicator(isTabActive)
                        .heightIn(min = 42.dp)
                        .testTag("${testTagPrefix}_tab_$catId")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (!isTabActive && ownsSelectedShape) {
                            Box(
                                modifier = Modifier
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary)
                            )
                        }
                        Text(
                            text = catLabel,
                            fontSize = 11.5.sp,
                            fontWeight = if (isTabActive) FontWeight.Bold else FontWeight.Medium,
                            color = tabTextColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                        )
                    }
                }
            }
        }

        // Scrollable 4x1 Shape Chooser
        if (displayedShapes.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = ExpressiveTheme.colors.nestedElementSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 96.dp)
                    .testTag("${testTagPrefix}_empty")
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No custom shapes imported yet. Tap + above to paste XML or path data.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                    )
                }
            }
        } else {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val itemWidth = ((maxWidth - 12.dp) / 4f).coerceAtLeast(64.dp)
                LazyRow(
                    state = listState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("${testTagPrefix}_pager"),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    itemsIndexed(displayedShapes, key = { _, item -> item.id }) { index, shape ->
                        val isSelected = selectedShapeItem?.id == shape.id
                        val isFirst = index == 0
                        val isLast = index == displayedShapes.lastIndex
                        val tileInteraction = remember { MutableInteractionSource() }
                        val tilePress = rememberExpressivePressProgress(tileInteraction)
                        val tileScale = lerp(1f, 0.92f, tilePress).coerceIn(0.84f, 1.07f)
                        val tileShape = animateExpressiveFourCornerShape(
                            topStart = if (isSelected) 12.dp else if (isFirst) 16.dp else 4.dp,
                            topEnd = if (isSelected) 12.dp else if (isLast) 16.dp else 4.dp,
                            bottomEnd = if (isSelected) 12.dp else if (isLast) 16.dp else 4.dp,
                            bottomStart = if (isSelected) 12.dp else if (isFirst) 16.dp else 4.dp,
                            pressProgress = tilePress,
                            pressedCorner = 8.dp
                        )
                        val tileColor by animateColorAsState(
                            targetValue = settingsChooserContainerColor(isSelected),
                            animationSpec = ExpressiveMotion.effectsFast(),
                            label = "shape_tile_bg_${shape.id}"
                        )
                        val isMaterial2 = LocalIsMaterial2Settings.current

                        val shapeCompose = remember(shape.id) {
                            QsShapeManager.getComposeShape(shape.id)
                        }

                        Surface(
                            onClick = { onSelectShape(shape.id) },
                            shape = tileShape,
                            color = tileColor,
                            border = settingsChooserBorder(isSelected),
                            interactionSource = tileInteraction,
                            modifier = Modifier
                                .width(itemWidth)
                                .graphicsLayer {
                                    scaleX = tileScale
                                    scaleY = tileScale
                                }
                                .heightIn(min = 96.dp)
                                .testTag("${testTagPrefix}_${shape.id}")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 6.dp, vertical = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically)
                            ) {
                                // 44.dp Shape Preview Box
                                val useInvertedShapePreview = isSelected && !isMaterial2
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(shapeCompose)
                                        .background(
                                            if (useInvertedShapePreview) MaterialTheme.colorScheme.onPrimary
                                            else if (isSelected && isMaterial2) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.primaryContainer
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    val shapeIconTint = if (useInvertedShapePreview) {
                                        MaterialTheme.colorScheme.primary
                                    } else if (isSelected && isMaterial2) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    }
                                    if (shape.drawableRes != null) {
                                        Icon(
                                            painter = androidx.compose.ui.res.painterResource(id = shape.drawableRes),
                                            contentDescription = shape.label,
                                            tint = shapeIconTint,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    } else {
                                        Text(
                                            text = shape.label.take(2).uppercase(),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = shapeIconTint
                                        )
                                    }
                                }

                                // Label text at bottom
                                Text(
                                    text = shape.label,
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = settingsChooserSubtitleColor(
                                        isSelected = isSelected,
                                        material3Selected = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.92f)
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center,
                                    style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun <T> ExpressiveFourColScrollChooser(
    items: List<T>,
    selectedItem: T,
    itemKey: (T) -> Any,
    itemLabel: (T) -> String,
    itemTestTag: (T) -> String,
    onSelect: (T) -> Unit,
    listTestTag: String,
    previewContent: @Composable (item: T, isSelected: Boolean) -> Unit
) {
    val listState = rememberLazyListState()

    LaunchedEffect(selectedItem) {
        val idx = items.indexOf(selectedItem)
        if (idx >= 0) {
            listState.animateScrollToItem(idx)
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val itemWidth = ((maxWidth - 12.dp) / 4f).coerceAtLeast(64.dp)
        LazyRow(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .testTag(listTestTag),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            itemsIndexed(items, key = { _, item -> itemKey(item) }) { index, item ->
                val isSelected = item == selectedItem
                val isFirst = index == 0
                val isLast = index == items.lastIndex
                val tileInteraction = remember { MutableInteractionSource() }
                val tilePress = rememberExpressivePressProgress(tileInteraction)
                val tileScale = lerp(1f, 0.92f, tilePress).coerceIn(0.84f, 1.07f)
                val tileShape = animateExpressiveFourCornerShape(
                    topStart = if (isSelected) 12.dp else if (isFirst) 16.dp else 4.dp,
                    topEnd = if (isSelected) 12.dp else if (isLast) 16.dp else 4.dp,
                    bottomEnd = if (isSelected) 12.dp else if (isLast) 16.dp else 4.dp,
                    bottomStart = if (isSelected) 12.dp else if (isFirst) 16.dp else 4.dp,
                    pressProgress = tilePress,
                    pressedCorner = 8.dp
                )
                val tileColor by animateColorAsState(
                    targetValue = settingsChooserContainerColor(isSelected),
                    animationSpec = ExpressiveMotion.effectsFast(),
                    label = "four_col_bg_${itemKey(item)}"
                )
                val isMaterial2 = LocalIsMaterial2Settings.current

                Surface(
                    onClick = { onSelect(item) },
                    shape = tileShape,
                    color = tileColor,
                    border = settingsChooserBorder(isSelected),
                    interactionSource = tileInteraction,
                    modifier = Modifier
                        .width(itemWidth)
                        .graphicsLayer {
                            scaleX = tileScale
                            scaleY = tileScale
                        }
                        .heightIn(min = 96.dp)
                        .testTag(itemTestTag(item))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically)
                    ) {
                        previewContent(item, isSelected && !isMaterial2)

                        Text(
                            text = itemLabel(item),
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = settingsChooserSubtitleColor(
                                isSelected = isSelected,
                                material3Selected = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.92f)
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                        )
                    }
                }
            }
        }
    }
}


