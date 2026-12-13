package com.example.ui.overlay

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BorderOuter
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.example.ui.customizer.TwoTabColorPicker
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import android.media.AudioManager
import com.example.data.PanelPreferences
import com.example.model.BrightnessTileSliderStyle
import com.example.model.LargeTileCustomStyle
import com.example.model.LargeTileStylePreset
import com.example.model.Media4x1Config
import com.example.model.MediaState
import com.example.model.QsTileModel
import com.example.model.TileCornerStyle
import com.example.model.TileIconBgStyle
import com.example.model.TileInsideIconPosition
import com.example.model.TileInsideLabelPosition
import com.example.model.TileInsideStyle
import com.example.model.Volume2x2Variant
import com.example.system.ComplicationDataHub
import com.example.system.ComplicationMicroWindowType
import com.example.system.QsAppWidgetHostManager
import com.example.ui.shape.QsShapeItem
import com.example.ui.shape.QsShapeManager
import com.example.ui.shape.insideShapeBorder
import com.example.ui.theme.ExpressiveTheme
import com.example.ui.theme.LocalIsDarkTheme
import kotlin.math.roundToInt

private enum class TileCustomizeTab(val id: String, val label: String, val compactLabel: String) {
    SLIDER("slider", "Slider Style", "Slider"),
    MEDIA_4X1("media_4x1", "Media 4×1", "Media"),
    SHAPE("shape", "Shape & Corners", "Shape"),
    STYLE("style", "Tile Style", "Style"),
    INSIDE("inside", "Inside", "Inside")
}

internal enum class PerTileShapeTarget(val id: String, val label: String) {
    BOTH("both", "Both"),
    ACTIVE("active", "On"),
    INACTIVE("inactive", "Off")
}

private data class AccentSwatchOption(
    val label: String,
    val argb: Int?
)

/**
 * Single unified per-tile customization popup triggered from the top-left customize icon
 * on EVERY tile in Advanced Edit Mode.
 * Consolidates all per-tile options (XML shapes for 1:1 tiles, rounded corner radius overrides,
 * large-tile visual presets/accent/rim, and 2x1/1x2 Brightness slider styles) in one place.
 */
@Composable
fun UnifiedTileCustomizePopup(
    tile: QsTileModel,
    colSpan: Int,
    rowSpan: Int,
    currentPerTileShapeId: String?,
    globalShapeId: String,
    currentLargeStyle: LargeTileCustomStyle?,
    currentCornerStyle: TileCornerStyle?,
    currentInsideStyle: TileInsideStyle? = null,
    currentBrightnessSliderStyle: BrightnessTileSliderStyle,
    currentVolume2x2Variant: Volume2x2Variant = Volume2x2Variant.SLIDER_STEPPER,
    currentMedia4x1Config: Media4x1Config = Media4x1Config(),
    globalReplaceXmlWithRounded: Boolean,
    globalActiveCornerDp: Float,
    globalInactiveCornerDp: Float,
    hasCustomRowHeight: Boolean = false,
    onSelectShape: (String?) -> Unit,
    onLargeStyleChange: (LargeTileCustomStyle?) -> Unit,
    onCornerStyleChange: (TileCornerStyle?) -> Unit,
    onInsideStyleChange: (TileInsideStyle?) -> Unit = {},
    onSelectBrightnessSliderStyle: (BrightnessTileSliderStyle) -> Unit,
    onSelectVolume2x2Variant: (Volume2x2Variant) -> Unit = {},
    onMedia4x1ConfigChange: (Media4x1Config) -> Unit = {},
    onDismiss: () -> Unit,
    currentPerTileInactiveShapeId: String? = currentPerTileShapeId,
    globalInactiveShapeId: String = globalShapeId,
    onSelectActiveShape: ((String?) -> Unit)? = null,
    onSelectInactiveShape: ((String?) -> Unit)? = null
) {
    val isDark = LocalIsDarkTheme.current
    val scheme = MaterialTheme.colorScheme
    val allShapes by QsShapeManager.allShapes.collectAsState()

    val globalInsideIconPos by PanelPreferences.tileInsideIconPosition.collectAsState()
    val globalIconBgEnabled by PanelPreferences.tileIconBgEnabled.collectAsState()
    val globalIconBgUseRounded by PanelPreferences.tileIconBgUseRounded.collectAsState()
    val globalIconBgCornerDp by PanelPreferences.tileIconBgCornerDp.collectAsState()
    val globalIconBgShapeId by PanelPreferences.tileIconBgShapeId.collectAsState()
    val globalIconBgStyle by PanelPreferences.tileIconBgStyle.collectAsState()
    val globalHideLabels by PanelPreferences.disableLabelsInExpanded.collectAsState()
    val globalLabelsInside by PanelPreferences.tileLabelsInside.collectAsState()
    val globalHideSubtitles by PanelPreferences.hideTileSubtitles.collectAsState()
    val globalSubtitlesInside by PanelPreferences.tileSubtitlesInside.collectAsState()
    val globalInsideLabelPos by PanelPreferences.tileInsideLabelPosition.collectAsState()
    val globalInsideIconSizeDp by PanelPreferences.tileInsideIconSizeDp.collectAsState()
    val globalInsideLabelSizeSp by PanelPreferences.tileInsideLabelSizeSp.collectAsState()
    val globalInsideIconOffsetPaddingDp by PanelPreferences.tileInsideIconOffsetPaddingDp.collectAsState()
    val globalInsideLabelOffsetPaddingDp by PanelPreferences.tileInsideLabelOffsetPaddingDp.collectAsState()

    val effectiveIconPos = currentInsideStyle?.iconPosition ?: globalInsideIconPos
    val effectiveIconBgEnabled = currentInsideStyle?.iconBgEnabled ?: globalIconBgEnabled
    val effectiveIconBgUseRounded = currentInsideStyle?.iconBgUseRounded ?: globalIconBgUseRounded
    val effectiveIconBgCornerDp = (currentInsideStyle?.iconBgCornerDp ?: globalIconBgCornerDp).coerceIn(0f, 28f)
    val effectiveIconBgShapeId = currentInsideStyle?.iconBgShapeId?.takeIf { it.isNotBlank() } ?: globalIconBgShapeId
    val effectiveIconBgStyle = currentInsideStyle?.iconBgStyle ?: globalIconBgStyle
    val effectiveHideLabels = currentInsideStyle?.hideLabel ?: globalHideLabels
    val effectiveLabelsInside = currentInsideStyle?.labelsInside ?: globalLabelsInside
    val effectiveHideSubtitles = currentInsideStyle?.hideSubtitle ?: globalHideSubtitles
    val effectiveSubtitlesInside = currentInsideStyle?.subtitlesInside ?: globalSubtitlesInside
    val effectiveLabelPos = currentInsideStyle?.labelPosition ?: globalInsideLabelPos
    val effectiveIconSizeDp = (currentInsideStyle?.iconSizeDp ?: globalInsideIconSizeDp)
        .coerceIn(TileInsideStyle.MIN_ICON_SIZE_DP, TileInsideStyle.MAX_ICON_SIZE_DP)
    val effectiveLabelSizeSp = (currentInsideStyle?.labelSizeSp ?: globalInsideLabelSizeSp)
        .coerceIn(TileInsideStyle.MIN_LABEL_SIZE_SP, TileInsideStyle.MAX_LABEL_SIZE_SP)
    val effectiveIconOffsetPaddingDp = (currentInsideStyle?.iconOffsetPaddingDp ?: globalInsideIconOffsetPaddingDp)
        .coerceIn(TileInsideStyle.MIN_OFFSET_PADDING_DP, TileInsideStyle.MAX_OFFSET_PADDING_DP)
    val effectiveLabelOffsetPaddingDp = (currentInsideStyle?.labelOffsetPaddingDp ?: globalInsideLabelOffsetPaddingDp)
        .coerceIn(TileInsideStyle.MIN_OFFSET_PADDING_DP, TileInsideStyle.MAX_OFFSET_PADDING_DP)

    val isSquareAspect = isTileXmlShapeAllowed(colSpan, rowSpan, hasCustomRowHeight)
    val isLargeTile = colSpan > 1 || rowSpan > 1
    val isBrightnessSlider = isBrightnessSliderTile(tile.id, colSpan, rowSpan)
    val isBrightness2x2 = isBrightness2x2Tile(tile.id, colSpan, rowSpan)
    val isVolumeSlider = isVolumeSliderTile(tile.id, colSpan, rowSpan)
    val isVolume2x2 = isVolume2x2Tile(tile.id, colSpan, rowSpan)
    val isMedia4x1 = isMedia4x1Tile(tile.id, colSpan, rowSpan)
    val isMedia2x2 = isMedia2x2Tile(tile.id, colSpan, rowSpan)
    val isMedia4x2 = isMedia4x2Tile(tile.id, colSpan, rowSpan)
    val isMediaWidget = isMedia4x1 || isMedia2x2 || isMedia4x2
    val context = LocalContext.current
    val isBatteryWidget = isBatteryWidgetTile(tile.id, colSpan, rowSpan)
    val isBatteryVertical = isBattery1x2Tile(tile.id, colSpan, rowSpan)
    val richCompKind = resolveRichComplicationWidgetKind(tile.id, colSpan, rowSpan)
    val isAppWidget = isAppWidgetTileId(tile.id)
    val appWidgetId = remember(tile.id) { extractAppWidgetId(tile.id) }
    val appWidgetConfigurable = remember(appWidgetId, context) {
        appWidgetId?.let { id ->
            QsAppWidgetHostManager.getProviderInfo(context, id)?.let { info ->
                QsAppWidgetHostManager.supportsReconfiguration(info)
            } ?: false
        } ?: false
    }
    val isComplicationSlider = isBrightnessSlider || isBrightness2x2 || isVolumeSlider || isVolume2x2
    val isVerticalSlider = isVerticalComplicationSliderTile(colSpan, rowSpan)

    val effectiveShapeId = currentPerTileShapeId?.takeIf { it.isNotBlank() } ?: globalShapeId
    val effectiveInactiveShapeId = currentPerTileInactiveShapeId?.takeIf { it.isNotBlank() } ?: globalInactiveShapeId
    val selectedShapeItem = remember(effectiveShapeId, allShapes) {
        QsShapeManager.getShapeItem(effectiveShapeId)
    }
    val selectedInactiveShapeItem = remember(effectiveInactiveShapeId, allShapes) {
        QsShapeManager.getShapeItem(effectiveInactiveShapeId)
    }
    var shapeTarget by remember(tile.id) {
        mutableStateOf(
            if (currentPerTileShapeId != currentPerTileInactiveShapeId) {
                PerTileShapeTarget.ACTIVE
            } else {
                PerTileShapeTarget.BOTH
            }
        )
    }
    val usesRounded = resolveTileUsesRoundedShape(
        allowCustomShapeByAspect = isSquareAspect,
        globalReplaceXmlWithRounded = globalReplaceXmlWithRounded,
        perTileReplaceXmlWithRounded = currentCornerStyle?.replaceXmlWithRounded
    )
    val effectiveActiveCornerDp = resolveEffectiveTileCornerDp(
        isActive = true,
        perTileCornerStyle = currentCornerStyle,
        globalActiveCornerDp = globalActiveCornerDp,
        globalInactiveCornerDp = globalInactiveCornerDp
    )
    val effectiveInactiveCornerDp = resolveEffectiveTileCornerDp(
        isActive = false,
        perTileCornerStyle = currentCornerStyle,
        globalActiveCornerDp = globalActiveCornerDp,
        globalInactiveCornerDp = globalInactiveCornerDp
    )
    val resolvedLargeStyle = currentLargeStyle ?: LargeTileCustomStyle()

    val availableTabs = remember(isComplicationSlider, isMedia4x1, isMediaWidget, isBatteryWidget, richCompKind, isAppWidget, isSquareAspect, isLargeTile) {
        buildList {
            if (isComplicationSlider) {
                add(TileCustomizeTab.SLIDER)
                add(TileCustomizeTab.STYLE)
            } else if (isMedia4x1) {
                add(TileCustomizeTab.MEDIA_4X1)
                add(TileCustomizeTab.STYLE)
            } else if (isMediaWidget || isBatteryWidget || richCompKind != null || isAppWidget) {
                add(TileCustomizeTab.STYLE)
            } else if (isSquareAspect && isLargeTile) {
                add(TileCustomizeTab.SHAPE)
                add(TileCustomizeTab.STYLE)
            } else if (isSquareAspect) {
                add(TileCustomizeTab.SHAPE)
            } else {
                add(TileCustomizeTab.STYLE)
            }
            add(TileCustomizeTab.INSIDE)
        }
    }
    var selectedTab by remember(tile.id, colSpan, rowSpan) {
        mutableStateOf(availableTabs.first())
    }
    if (selectedTab !in availableTabs) {
        selectedTab = availableTabs.first()
    }

    var previewSliderValue by remember(tile.id, isVolumeSlider, isVolume2x2) {
        mutableIntStateOf(if (isVolumeSlider || isVolume2x2) 650 else 1280)
    }
    var previewRingerMode by remember(tile.id) {
        mutableIntStateOf(AudioManager.RINGER_MODE_NORMAL)
    }
    val liveMediaForPreview by com.example.service.MediaSessionManagerHelper.mediaState.collectAsState()
    var previewMediaState by remember(tile.id, liveMediaForPreview) {
        mutableStateOf(liveMediaForPreview ?: MediaState.Preview.copy(isPlaying = true, progress = 0.42f))
    }
    val batteryInnerCornerDp by PanelPreferences.batteryComplicationCornerDp.collectAsState()
    val (liveBatteryPct, liveBatteryCharging, liveBatterySaver) = rememberBatteryComplicationSnapshot(tile)
    var previewBatteryMode by remember(tile.id, liveBatteryCharging, liveBatterySaver) {
        mutableIntStateOf(
            when {
                liveBatteryCharging -> 1
                liveBatterySaver -> 2
                else -> 0
            }
        )
    }

    Popup(
        alignment = Alignment.Center,
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.56f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .padding(horizontal = 20.dp, vertical = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = ExpressiveTheme.colors.cardSurface,
                tonalElevation = 6.dp,
                shadowElevation = 18.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 396.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .testTag("unified_tile_customize_dialog")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "CUSTOMIZE TILE (${colSpan}×${rowSpan})",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp,
                                color = scheme.primary
                            )
                            Text(
                                text = tile.label,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = scheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("unified_tile_customize_close_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close tile customizer",
                                tint = scheme.onSurfaceVariant
                            )
                        }
                    }

                    // Live Preview Banner
                    if (isComplicationSlider) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(ExpressiveTheme.colors.nestedElementSurface)
                                .padding(14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            val previewWidth = if (isVerticalSlider) {
                                74.dp
                            } else {
                                when (colSpan) {
                                    2 -> 196.dp
                                    3 -> 244.dp
                                    else -> 292.dp
                                }
                            }
                            val previewHeight = if (isVerticalSlider) {
                                when (rowSpan) {
                                    2 -> 136.dp
                                    3 -> 166.dp
                                    else -> 196.dp
                                }
                            } else {
                                62.dp
                            }
                            val previewLabel = tile.label.ifBlank {
                                if (isVolumeSlider || isVolume2x2) "Volume" else "Brightness"
                            }
                            val previewHideOutside = effectiveHideLabels || effectiveLabelsInside
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (isBrightness2x2) {
                                    Brightness2x2ComplicationTile(
                                        brightness = previewSliderValue,
                                        minBrightness = 1,
                                        maxBrightness = 2047,
                                        style = currentBrightnessSliderStyle,
                                        cornerDp = effectiveActiveCornerDp,
                                        accentColor = scheme.primary,
                                        inactiveTrackColor = if (isDark) Color(0xFF2C2F36) else Color(0xFFE5E7EB),
                                        isInteractive = true,
                                        largeTileStyle = resolvedLargeStyle.takeIf { !it.isDefault },
                                        label = previewLabel,
                                        showLabelInside = false,
                                        onBrightnessChange = { previewSliderValue = it },
                                        modifier = Modifier.size(156.dp)
                                    )
                                } else if (isVolume2x2) {
                                    Volume2x2ComplicationTile(
                                        volume = (previewSliderValue / 1000f).coerceIn(0f, 1f),
                                        ringerMode = previewRingerMode,
                                        variant = currentVolume2x2Variant,
                                        style = currentBrightnessSliderStyle,
                                        cornerDp = effectiveActiveCornerDp,
                                        accentColor = scheme.primary,
                                        inactiveTrackColor = if (isDark) Color(0xFF2C2F36) else Color(0xFFE5E7EB),
                                        isInteractive = true,
                                        largeTileStyle = resolvedLargeStyle.takeIf { !it.isDefault },
                                        label = previewLabel,
                                        showLabelInside = false,
                                        onVolumeChange = { nextFrac ->
                                            previewSliderValue = (nextFrac * 1000f).roundToInt().coerceIn(0, 1000)
                                        },
                                        onRingerModeChange = { nextMode ->
                                            previewRingerMode = nextMode
                                        },
                                        modifier = Modifier.size(156.dp)
                                    )
                                } else {
                                    BrightnessComplicationSliderTile(
                                        brightness = previewSliderValue,
                                        minBrightness = if (isVolumeSlider) 0 else 1,
                                        maxBrightness = if (isVolumeSlider) 1000 else 2047,
                                        isVertical = isVerticalSlider,
                                        style = currentBrightnessSliderStyle,
                                        cornerDp = effectiveActiveCornerDp,
                                        accentColor = scheme.primary,
                                        inactiveTrackColor = if (isDark) Color(0xFF2C2F36) else Color(0xFFE5E7EB),
                                        isInteractive = true,
                                        largeTileStyle = resolvedLargeStyle.takeIf { !it.isDefault },
                                        label = previewLabel,
                                        showLabelInside = false,
                                        hasOutsideLabel = !previewHideOutside,
                                        sliderKind = if (isVolumeSlider) ComplicationSliderKind.VOLUME else ComplicationSliderKind.BRIGHTNESS,
                                        onBrightnessChange = { previewSliderValue = it },
                                        modifier = Modifier.size(width = previewWidth, height = previewHeight)
                                    )
                                }
                                if (!previewHideOutside) {
                                    Text(
                                        text = previewLabel,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = scheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    } else if (isMediaWidget) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(ExpressiveTheme.colors.nestedElementSurface)
                                .padding(12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            val previewHideOutside = effectiveHideLabels || effectiveLabelsInside
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                when {
                                    isMedia4x1 -> {
                                        Media4x1ComplicationTile(
                                            mediaState = previewMediaState,
                                            config = currentMedia4x1Config,
                                            cornerDp = effectiveActiveCornerDp,
                                            accentColor = scheme.primary,
                                            inactiveTrackColor = if (isDark) Color(0xFF2C2F36) else Color(0xFFE5E7EB),
                                            isInteractive = true,
                                            largeTileStyle = resolvedLargeStyle.takeIf { !it.isDefault },
                                            onPlayPauseClick = {
                                                previewMediaState = previewMediaState.copy(isPlaying = !previewMediaState.isPlaying)
                                            },
                                            onPreviousClick = {
                                                previewMediaState = previewMediaState.copy(progress = 0f, currentPositionMs = 0L)
                                            },
                                            onNextClick = {
                                                previewMediaState = previewMediaState.copy(progress = 0.15f)
                                            },
                                            onSeek = { frac ->
                                                previewMediaState = previewMediaState.copy(
                                                    progress = frac,
                                                    currentPositionMs = (frac * previewMediaState.totalDurationMs).toLong()
                                                )
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(56.dp)
                                        )
                                    }
                                    isMedia2x2 -> {
                                        Media2x2ComplicationTile(
                                            mediaState = previewMediaState,
                                            cornerDp = effectiveActiveCornerDp,
                                            accentColor = scheme.primary,
                                            inactiveTrackColor = if (isDark) Color(0xFF2C2F36) else Color(0xFFE5E7EB),
                                            isInteractive = true,
                                            largeTileStyle = resolvedLargeStyle.takeIf { !it.isDefault },
                                            onPlayPauseClick = {
                                                previewMediaState = previewMediaState.copy(isPlaying = !previewMediaState.isPlaying)
                                            },
                                            onPreviousClick = {
                                                previewMediaState = previewMediaState.copy(progress = 0f, currentPositionMs = 0L)
                                            },
                                            onNextClick = {
                                                previewMediaState = previewMediaState.copy(progress = 0.15f)
                                            },
                                            modifier = Modifier.size(144.dp)
                                        )
                                    }
                                    else -> {
                                        Media4x2ComplicationTile(
                                            mediaState = previewMediaState,
                                            cornerDp = effectiveActiveCornerDp,
                                            accentColor = scheme.primary,
                                            inactiveTrackColor = if (isDark) Color(0xFF2C2F36) else Color(0xFFE5E7EB),
                                            isInteractive = true,
                                            largeTileStyle = resolvedLargeStyle.takeIf { !it.isDefault },
                                            onPlayPauseClick = {
                                                previewMediaState = previewMediaState.copy(isPlaying = !previewMediaState.isPlaying)
                                            },
                                            onPreviousClick = {
                                                previewMediaState = previewMediaState.copy(progress = 0f, currentPositionMs = 0L)
                                            },
                                            onNextClick = {
                                                previewMediaState = previewMediaState.copy(progress = 0.15f)
                                            },
                                            onShuffleClick = {
                                                previewMediaState = previewMediaState.copy(
                                                    shuffleMode = if (previewMediaState.shuffleMode == 1) 0 else 1
                                                )
                                            },
                                            onRepeatClick = {
                                                previewMediaState = previewMediaState.copy(
                                                    repeatMode = (previewMediaState.repeatMode + 1) % 3
                                                )
                                            },
                                            onFavoriteClick = {
                                                previewMediaState = previewMediaState.copy(isFavorite = !previewMediaState.isFavorite)
                                            },
                                            onSeek = { frac ->
                                                previewMediaState = previewMediaState.copy(
                                                    progress = frac,
                                                    currentPositionMs = (frac * previewMediaState.totalDurationMs).toLong()
                                                )
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(136.dp)
                                        )
                                    }
                                }
                                if (!previewHideOutside) {
                                    Text(
                                        text = tile.label.ifBlank { "Media" },
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = scheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    } else if (isBatteryWidget) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(ExpressiveTheme.colors.nestedElementSurface)
                                .padding(14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            val previewHideOutside = effectiveHideLabels || effectiveLabelsInside
                            val previewW = if (isBatteryVertical) 56.dp else 152.dp
                            val previewH = if (isBatteryVertical) 148.dp else 56.dp
                            val previewSubtitle = when (previewBatteryMode) {
                                1 -> "Charging"
                                2 -> "Saver On"
                                else -> "$liveBatteryPct%"
                            }
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Android16BatteryComplicationTile(
                                    batteryPct = liveBatteryPct,
                                    isCharging = previewBatteryMode == 1,
                                    isBatterySaver = previewBatteryMode == 2,
                                    isVertical = isBatteryVertical,
                                    cornerDp = effectiveActiveCornerDp,
                                    accentColor = scheme.primary,
                                    inactiveTrackColor = if (isDark) Color(0xFF2C2F36) else Color(0xFFE5E7EB),
                                    isInteractive = true,
                                    largeTileStyle = resolvedLargeStyle.takeIf { !it.isDefault },
                                    batteryCornerDp = batteryInnerCornerDp,
                                    onClick = { previewBatteryMode = (previewBatteryMode + 1) % 3 },
                                    modifier = Modifier.size(width = previewW, height = previewH)
                                )
                                if (!previewHideOutside) {
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = tile.label.ifBlank { "Battery" },
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = scheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = previewSubtitle,
                                        fontSize = 10.sp,
                                        color = scheme.primary.copy(alpha = 0.85f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    } else if (richCompKind != null) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(ExpressiveTheme.colors.nestedElementSurface)
                                .padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            val previewHideOutside = effectiveHideLabels || effectiveLabelsInside
                            val previewW = when {
                                colSpan > rowSpan -> when (colSpan) {
                                    2 -> 184.dp
                                    3 -> 244.dp
                                    else -> 296.dp
                                }
                                rowSpan > colSpan -> if (colSpan >= 2) 156.dp else 74.dp
                                else -> 168.dp
                            }
                            val previewH = when {
                                colSpan > rowSpan -> if (rowSpan >= 2) 136.dp else 72.dp
                                rowSpan > colSpan -> when (rowSpan) {
                                    2 -> 152.dp
                                    3 -> 196.dp
                                    else -> 220.dp
                                }
                                else -> 152.dp
                            }
                            RichComplicationWidgetCell(
                                kind = richCompKind,
                                tile = tile,
                                colSpan = colSpan,
                                rowSpan = rowSpan,
                                cornerDp = effectiveActiveCornerDp,
                                accentColor = scheme.primary,
                                inactiveTrackColor = if (isDark) Color(0xFF2C2F36) else Color(0xFFE5E7EB),
                                isInteractive = true,
                                largeTileStyle = resolvedLargeStyle.takeIf { !it.isDefault },
                                tileWidth = previewW,
                                tileHeight = previewH + if (previewHideOutside) 0.dp else 36.dp,
                                shapeWidth = previewW,
                                shapeHeight = previewH
                            )
                            val microType = when (richCompKind) {
                                RichComplicationWidgetKind.TIMER -> ComplicationMicroWindowType.TIMER
                                RichComplicationWidgetKind.STOPWATCH -> ComplicationMicroWindowType.STOPWATCH
                                RichComplicationWidgetKind.TARGET_EVENT -> ComplicationMicroWindowType.EVENT_COUNTDOWN
                                RichComplicationWidgetKind.CPU -> ComplicationMicroWindowType.CPU_MONITOR
                                RichComplicationWidgetKind.RAM -> ComplicationMicroWindowType.RAM_MONITOR
                                else -> null
                            }
                            if (microType != null) {
                                OutlinedButton(
                                    onClick = {
                                        onDismiss()
                                        ComplicationDataHub.openMicroWindow(microType)
                                    },
                                    shape = RoundedCornerShape(percent = 50),
                                    modifier = Modifier
                                        .heightIn(min = 42.dp)
                                        .testTag("rich_comp_open_config_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Settings,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = when (richCompKind) {
                                            RichComplicationWidgetKind.TARGET_EVENT -> "Configure Target Event"
                                            RichComplicationWidgetKind.TIMER -> "Open Timer Picker"
                                            RichComplicationWidgetKind.STOPWATCH -> "Open Stopwatch"
                                            else -> "Open Monitor"
                                        },
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                    } else if (isAppWidget) {
                        val globalPreviewWidgetPaddingDp by PanelPreferences.appWidgetContentPaddingDp.collectAsState()
                        val effectivePreviewWidgetPaddingDp = (
                            resolvedLargeStyle.contentPaddingDp ?: globalPreviewWidgetPaddingDp
                        ).coerceIn(
                            PanelPreferences.MIN_APP_WIDGET_CONTENT_PADDING_DP,
                            PanelPreferences.MAX_APP_WIDGET_CONTENT_PADDING_DP
                        )
                        val previewExpandPadDp = (-effectivePreviewWidgetPaddingDp).coerceAtLeast(0f).dp
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    color = ExpressiveTheme.colors.nestedElementSurface,
                                    shape = RoundedCornerShape(16.dp)
                                )
                                .padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp + previewExpandPadDp)
                        ) {
                            val previewHideOutside = effectiveHideLabels || effectiveLabelsInside
                            val previewW = when (colSpan) {
                                1 -> 74.dp
                                2 -> 176.dp
                                3 -> 244.dp
                                else -> 296.dp
                            }
                            val previewH = when (rowSpan) {
                                1 -> 72.dp
                                2 -> 148.dp
                                else -> 184.dp
                            }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(top = previewExpandPadDp)
                            ) {
                                AppWidgetTileCell(
                                    tile = tile,
                                    cornerDp = effectiveActiveCornerDp,
                                    accentColor = scheme.primary,
                                    inactiveTrackColor = if (isDark) Color(0xFF2C2F36) else Color(0xFFE5E7EB),
                                    isInteractive = false,
                                    largeTileStyle = resolvedLargeStyle.takeIf { !it.isDefault },
                                    tileWidth = previewW,
                                    tileHeight = previewH + if (previewHideOutside) 0.dp else 36.dp,
                                    shapeWidth = previewW,
                                    shapeHeight = previewH
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (appWidgetConfigurable && appWidgetId != null) {
                                    OutlinedButton(
                                        onClick = {
                                            onDismiss()
                                            AppWidgetPickerActivity.start(
                                                context = context,
                                                reconfigureWidgetId = appWidgetId
                                            )
                                        },
                                        shape = RoundedCornerShape(percent = 50),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 42.dp)
                                            .testTag("app_widget_reconfigure_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Settings,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Configure", fontSize = 12.sp)
                                    }
                                }
                                if (appWidgetId != null) {
                                    OutlinedButton(
                                        onClick = {
                                            QsAppWidgetHostManager.deleteWidgetTile(context, appWidgetId)
                                            onDismiss()
                                        },
                                        shape = RoundedCornerShape(percent = 50),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 42.dp)
                                            .testTag("app_widget_delete_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = null,
                                            tint = Color(0xFFFF6B6B),
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Delete", fontSize = 12.sp, color = Color(0xFFFF6B6B))
                                    }
                                }
                            }
                        }
                    } else {
                        val previewAccent = if (isLargeTile) {
                            resolvedLargeStyle.customAccentArgb?.let { Color(it) } ?: when (resolvedLargeStyle.preset) {
                                LargeTileStylePreset.SECONDARY -> scheme.secondary
                                LargeTileStylePreset.TERTIARY -> scheme.tertiary
                                else -> scheme.primary
                            }
                        } else {
                            scheme.primary
                        }
                        val previewOnAccent = if (isLargeTile && resolvedLargeStyle.customAccentArgb != null) {
                            if (previewAccent.luminance() > 0.5f) Color(0xFF111111) else Color.White
                        } else if (isLargeTile) {
                            when (resolvedLargeStyle.preset) {
                                LargeTileStylePreset.SECONDARY -> scheme.onSecondary
                                LargeTileStylePreset.TERTIARY -> scheme.onTertiary
                                else -> scheme.onPrimary
                            }
                        } else {
                            scheme.onPrimary
                        }
                        val previewShape = remember(selectedShapeItem.id, usesRounded, effectiveActiveCornerDp, isSquareAspect) {
                            if (!isSquareAspect || usesRounded) {
                                RoundedCornerShape(effectiveActiveCornerDp.dp)
                            } else {
                                QsShapeManager.getComposeShape(selectedShapeItem.id)
                            }
                        }
                        val previewInactiveShape = remember(selectedInactiveShapeItem.id, usesRounded, effectiveInactiveCornerDp, isSquareAspect) {
                            if (!isSquareAspect || usesRounded) {
                                RoundedCornerShape(effectiveInactiveCornerDp.dp)
                            } else {
                                QsShapeManager.getComposeShape(selectedInactiveShapeItem.id)
                            }
                        }
                        val activePreset = if (isLargeTile) resolvedLargeStyle.preset else LargeTileStylePreset.DEFAULT

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(ExpressiveTheme.colors.nestedElementSurface)
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            val boxMod = Modifier.size(width = if (isSquareAspect) 56.dp else 98.dp, height = if (isSquareAspect) 56.dp else 66.dp)
                            val styledMod = when (activePreset) {
                                LargeTileStylePreset.OUTLINE -> boxMod
                                    .insideShapeBorder(2.dp, previewAccent, previewShape)
                                    .clip(previewShape)
                                    .background(Color.Transparent)
                                LargeTileStylePreset.GRADIENT -> boxMod
                                    .clip(previewShape)
                                    .background(Brush.linearGradient(listOf(previewAccent, scheme.tertiary)))
                                LargeTileStylePreset.TONAL -> boxMod
                                    .insideShapeBorder(1.dp, previewAccent.copy(alpha = 0.35f), previewShape)
                                    .clip(previewShape)
                                    .background(previewAccent.copy(alpha = if (isDark) 0.32f else 0.20f))
                                LargeTileStylePreset.GLASS -> boxMod
                                    .insideShapeBorder(
                                        1.dp,
                                        (if (isDark) Color.White else Color.Black).copy(alpha = 0.30f),
                                        previewShape
                                    )
                                    .clip(previewShape)
                                    .background(previewAccent.copy(alpha = 0.24f))
                                LargeTileStylePreset.CONTRAST -> boxMod
                                    .clip(previewShape)
                                    .background(if (isDark) Color(0xFFF3F4F6) else Color(0xFF18181B))
                                else -> boxMod
                                    .clip(previewShape)
                                    .background(previewAccent)
                            }
                            val previewIconTint = when (activePreset) {
                                LargeTileStylePreset.OUTLINE -> previewAccent
                                LargeTileStylePreset.TONAL, LargeTileStylePreset.GLASS ->
                                    if (isDark) Color.White else previewAccent
                                LargeTileStylePreset.CONTRAST ->
                                    if (isDark) Color(0xFF111827) else Color(0xFFF9FAFB)
                                else -> previewOnAccent
                            }
                            val previewSubtitleText = tile.subtitle.ifBlank { if (tile.state == com.example.model.TileState.ACTIVE) "On" else "Off" }
                            val previewShowInsideLabel = !effectiveHideLabels && effectiveLabelsInside && tile.label.isNotBlank()
                            val previewShowInsideSubtitle = !effectiveHideLabels && !effectiveHideSubtitles && effectiveSubtitlesInside && previewSubtitleText.isNotBlank()
                            val previewShowOutsideLabel = !effectiveHideLabels && !effectiveLabelsInside && tile.label.isNotBlank()
                            val previewShowOutsideSubtitle = !effectiveHideLabels && !effectiveHideSubtitles && !effectiveSubtitlesInside && previewSubtitleText.isNotBlank()
                            val previewIconBgShape = remember(
                                effectiveIconBgUseRounded,
                                effectiveIconBgCornerDp,
                                effectiveIconBgShapeId
                            ) {
                                if (effectiveIconBgUseRounded) {
                                    RoundedCornerShape(effectiveIconBgCornerDp.dp)
                                } else {
                                    QsShapeManager.getComposeShape(effectiveIconBgShapeId)
                                }
                            }
                            val previewIconDp = (effectiveIconSizeDp * 0.80f).coerceIn(11f, 34f).dp
                            val previewBgDp = (previewIconDp * 1.45f).coerceIn(20.dp, 44.dp)
                            val previewLabelSp = (effectiveLabelSizeSp * 0.88f).coerceIn(6.5f, 15f).sp
                            val previewSubtitleSp = (effectiveLabelSizeSp * 0.74f).coerceIn(6.0f, 12f).sp
                            val previewIconPadDp = (effectiveIconOffsetPaddingDp * 0.80f).coerceIn(0f, 18f).dp
                            val previewLabelPadDp = (effectiveLabelOffsetPaddingDp * 0.80f).coerceIn(0f, 18f).dp
                            val previewIconInBgTint = resolveTileIconBgForegroundTint(
                                iconBgEnabled = effectiveIconBgEnabled,
                                iconBgStyle = effectiveIconBgStyle,
                                baseFgColor = previewIconTint,
                                gradientStart = previewAccent,
                                gradientEnd = scheme.tertiary
                            )

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Box(modifier = styledMod) {
                                        TileInsideIconAndLabelLayout(
                                            showInsideLabel = previewShowInsideLabel,
                                            iconPosition = effectiveIconPos,
                                            labelPosition = effectiveLabelPos,
                                            iconPadding = previewIconPadDp,
                                            labelPadding = previewLabelPadDp,
                                            labelText = tile.label,
                                            labelFontSize = previewLabelSp,
                                            labelFontWeight = FontWeight.Bold,
                                            labelColor = previewIconTint,
                                            showInsideSubtitle = previewShowInsideSubtitle,
                                            subtitleText = previewSubtitleText,
                                            subtitleFontSize = previewSubtitleSp,
                                            subtitleColor = previewIconTint.copy(alpha = 0.80f)
                                        ) {
                                            Box(
                                                modifier = Modifier.tileIconBackdropModifier(
                                                    enabled = effectiveIconBgEnabled,
                                                    size = previewBgDp,
                                                    shape = previewIconBgShape,
                                                    style = effectiveIconBgStyle,
                                                    fgColor = previewIconTint,
                                                    gradientStart = previewAccent,
                                                    gradientEnd = scheme.tertiary
                                                ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = tile.iconVector ?: tile.complicationSpec?.icon ?: Icons.Default.Palette,
                                                    contentDescription = null,
                                                    tint = previewIconInBgTint,
                                                    modifier = Modifier.size(previewIconDp)
                                                )
                                            }
                                        }
                                    }
                                    if (previewShowOutsideLabel) {
                                        Text(
                                            text = tile.label,
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = scheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.widthIn(max = if (isSquareAspect) 64.dp else 104.dp)
                                        )
                                    }
                                    if (previewShowOutsideSubtitle) {
                                        Text(
                                            text = previewSubtitleText,
                                            fontSize = 8.sp,
                                            color = scheme.primary.copy(alpha = 0.85f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.widthIn(max = if (isSquareAspect) 64.dp else 104.dp)
                                        )
                                    }
                                }

                                // Dual OFF state preview for 1:1 tiles so custom ON vs OFF shapes are immediately visible
                                if (isSquareAspect && !isLargeTile) {
                                    val inactiveBg = if (isDark) Color(0xFF2B2E36) else Color(0xFFE4E7EE)
                                    val inactiveFg = if (isDark) Color.White.copy(alpha = 0.86f) else Color(0xFF1E293B)
                                    val inactiveIconInBgTint = resolveTileIconBgForegroundTint(
                                        iconBgEnabled = effectiveIconBgEnabled,
                                        iconBgStyle = effectiveIconBgStyle,
                                        baseFgColor = inactiveFg,
                                        gradientStart = previewAccent,
                                        gradientEnd = scheme.tertiary,
                                        isDark = isDark,
                                        isActive = false
                                    )
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(56.dp)
                                                .clip(previewInactiveShape)
                                                .background(inactiveBg)
                                        ) {
                                            TileInsideIconAndLabelLayout(
                                                showInsideLabel = previewShowInsideLabel,
                                                iconPosition = effectiveIconPos,
                                                labelPosition = effectiveLabelPos,
                                                iconPadding = previewIconPadDp,
                                                labelPadding = previewLabelPadDp,
                                                labelText = tile.label,
                                                labelFontSize = previewLabelSp,
                                                labelFontWeight = FontWeight.SemiBold,
                                                labelColor = inactiveFg,
                                                showInsideSubtitle = previewShowInsideSubtitle,
                                                subtitleText = "Off",
                                                subtitleFontSize = previewSubtitleSp,
                                                subtitleColor = inactiveFg.copy(alpha = 0.72f)
                                            ) {
                                                Box(
                                                    modifier = Modifier.tileIconBackdropModifier(
                                                        enabled = effectiveIconBgEnabled,
                                                        size = previewBgDp,
                                                        shape = previewIconBgShape,
                                                        style = effectiveIconBgStyle,
                                                        fgColor = inactiveFg,
                                                        gradientStart = previewAccent,
                                                        gradientEnd = scheme.tertiary,
                                                        isDark = isDark,
                                                        isActive = false
                                                    ),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = tile.iconVector ?: tile.complicationSpec?.icon ?: Icons.Default.Palette,
                                                        contentDescription = null,
                                                        tint = inactiveIconInBgTint,
                                                        modifier = Modifier.size(previewIconDp)
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = "Off",
                                            fontSize = 8.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = scheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = when {
                                        isLargeTile && activePreset != LargeTileStylePreset.DEFAULT ->
                                            "${activePreset.label} Style"
                                        !isSquareAspect || usesRounded ->
                                            "Rounded (${effectiveActiveCornerDp.roundToInt()} dp)"
                                        selectedShapeItem.id != selectedInactiveShapeItem.id ->
                                            "${selectedShapeItem.label} / ${selectedInactiveShapeItem.label}"
                                        else -> selectedShapeItem.label
                                    },
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = scheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = when {
                                        currentInsideStyle != null && !currentInsideStyle.isDefault ->
                                            "Custom inside style • Icon: ${effectiveIconPos.label}"
                                        !isSquareAspect -> "Non-1:1 tile • Rounded (${effectiveActiveCornerDp.roundToInt()} dp)"
                                        usesRounded -> "1:1 tile • Rounded corners replacing XML"
                                        currentPerTileShapeId.isNullOrBlank() && currentPerTileInactiveShapeId.isNullOrBlank() ->
                                            "1:1 tile • Following global XML shape"
                                        currentPerTileShapeId != currentPerTileInactiveShapeId ->
                                            "1:1 tile • Custom On/Off shapes saved"
                                        else -> "1:1 tile • Custom XML shape saved"
                                    },
                                    fontSize = 11.5.sp,
                                    color = scheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Dynamic Segmented Section Tabs (shown only when >1 section applies)
                    if (availableTabs.size > 1) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("unified_tile_customize_tabs"),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            availableTabs.forEachIndexed { idx, tab ->
                                val isSelected = selectedTab == tab
                                val segShape = when {
                                    isSelected -> RoundedCornerShape(percent = 50)
                                    idx == 0 -> RoundedCornerShape(
                                        topStart = CornerSize(50),
                                        bottomStart = CornerSize(50),
                                        topEnd = CornerSize(4.dp),
                                        bottomEnd = CornerSize(4.dp)
                                    )
                                    idx == availableTabs.lastIndex -> RoundedCornerShape(
                                        topStart = CornerSize(4.dp),
                                        bottomStart = CornerSize(4.dp),
                                        topEnd = CornerSize(50),
                                        bottomEnd = CornerSize(50)
                                    )
                                    else -> RoundedCornerShape(4.dp)
                                }
                                Surface(
                                    onClick = { selectedTab = tab },
                                    shape = segShape,
                                    color = if (isSelected) {
                                        ExpressiveTheme.colors.selectorSelected
                                    } else {
                                        ExpressiveTheme.colors.nestedElementSurface
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 42.dp)
                                        .testTag("unified_tile_tab_${tab.id}")
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                    ) {
                                        Text(
                                            text = if (availableTabs.size >= 3) tab.compactLabel else tab.label,
                                            fontSize = 12.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) scheme.onPrimary else scheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Active Section Body
                    when (selectedTab) {
                        TileCustomizeTab.SLIDER -> {
                            if (isVolume2x2) {
                                Volume2x2VariantSection(
                                    currentVariant = currentVolume2x2Variant,
                                    onSelectVariant = onSelectVolume2x2Variant
                                )
                            }
                            if (!isVolume2x2 || currentVolume2x2Variant == Volume2x2Variant.SLIDER_STEPPER) {
                                BrightnessSliderStyleSection(
                                    currentStyle = currentBrightnessSliderStyle,
                                    onSelectStyle = onSelectBrightnessSliderStyle
                                )
                            }
                        }

                        TileCustomizeTab.MEDIA_4X1 -> {
                            Media4x1SettingsSection(
                                config = currentMedia4x1Config,
                                onConfigChange = onMedia4x1ConfigChange
                            )
                        }

                        TileCustomizeTab.SHAPE -> {
                            PerTileCornerControlsSection(
                                isSquareAspect = isSquareAspect,
                                currentCornerStyle = currentCornerStyle,
                                globalReplaceXmlWithRounded = globalReplaceXmlWithRounded,
                                globalActiveCornerDp = globalActiveCornerDp,
                                globalInactiveCornerDp = globalInactiveCornerDp,
                                onCornerStyleChange = onCornerStyleChange,
                                tagPrefix = "per_tile_shape"
                            )
                            PerTileXmlShapePickerSection(
                                tileId = tile.id,
                                allShapes = allShapes,
                                shapeTarget = shapeTarget,
                                onShapeTargetChange = { shapeTarget = it },
                                selectedShapeItem = if (shapeTarget == PerTileShapeTarget.INACTIVE) {
                                    selectedInactiveShapeItem
                                } else {
                                    selectedShapeItem
                                },
                                currentPerTileActiveShapeId = currentPerTileShapeId,
                                currentPerTileInactiveShapeId = currentPerTileInactiveShapeId,
                                globalActiveShapeId = globalShapeId,
                                globalInactiveShapeId = globalInactiveShapeId,
                                onSelectShapeForTarget = { target, shapeId ->
                                    when (target) {
                                        PerTileShapeTarget.BOTH -> onSelectShape(shapeId)
                                        PerTileShapeTarget.ACTIVE -> (onSelectActiveShape ?: onSelectShape)(shapeId)
                                        PerTileShapeTarget.INACTIVE -> (onSelectInactiveShape ?: onSelectShape)(shapeId)
                                    }
                                }
                            )
                        }

                        TileCustomizeTab.STYLE -> {
                            // For non-square large tiles (or 2x2/4x2 complication widgets / app widgets), show corner controls here
                            if (!isSquareAspect || isBrightness2x2 || isVolume2x2 || isMedia2x2 || isMedia4x2 || richCompKind != null || isAppWidget) {
                                PerTileCornerControlsSection(
                                    isSquareAspect = false,
                                    currentCornerStyle = currentCornerStyle,
                                    globalReplaceXmlWithRounded = globalReplaceXmlWithRounded,
                                    globalActiveCornerDp = globalActiveCornerDp,
                                    globalInactiveCornerDp = globalInactiveCornerDp,
                                    onCornerStyleChange = onCornerStyleChange,
                                    tagPrefix = "large_tile_corner"
                                )
                            }
                            if (isBatteryWidget) {
                                BatteryInnerCornerControlsSection(
                                    cornerDp = batteryInnerCornerDp,
                                    onCornerDpChange = { nextCorner ->
                                        PanelPreferences.setBatteryComplicationCornerDp(context, nextCorner)
                                    }
                                )
                            }
                            if (isAppWidget) {
                                val globalRemoveBg by PanelPreferences.appWidgetRemoveBackground.collectAsState()
                                val globalWidgetPaddingDp by PanelPreferences.appWidgetContentPaddingDp.collectAsState()
                                val isRemoved = resolvedLargeStyle.removeBackground ?: globalRemoveBg
                                val effectiveWidgetPaddingDp = (resolvedLargeStyle.contentPaddingDp ?: globalWidgetPaddingDp)
                                    .coerceIn(
                                        PanelPreferences.MIN_APP_WIDGET_CONTENT_PADDING_DP,
                                        PanelPreferences.MAX_APP_WIDGET_CONTENT_PADDING_DP
                                    )
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = ExpressiveTheme.colors.nestedElementSurface,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Remove Background",
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = "Render widget transparently without container background, outline or top rim",
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Switch(
                                            checked = isRemoved,
                                            onCheckedChange = { nextVal ->
                                                val updated = resolvedLargeStyle.copy(removeBackground = nextVal)
                                                onLargeStyleChange(updated.takeIf { !it.isDefault })
                                            },
                                            colors = SwitchDefaults.colors(
                                                checkedThumbColor = MaterialTheme.colorScheme.primary,
                                                checkedTrackColor = MaterialTheme.colorScheme.primaryContainer
                                            ),
                                            modifier = Modifier.testTag("app_widget_remove_background_switch")
                                        )
                                    }
                                }
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(ExpressiveTheme.colors.nestedElementSurface)
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(end = 10.dp)
                                        ) {
                                            Text(
                                                text = "Around Padding",
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = "Negative expands widget bigger; positive adds space around it",
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            text = "${effectiveWidgetPaddingDp.roundToInt()} dp",
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Slider(
                                        value = effectiveWidgetPaddingDp,
                                        onValueChange = { nextVal ->
                                            val snapped = nextVal.roundToInt().toFloat().coerceIn(
                                                PanelPreferences.MIN_APP_WIDGET_CONTENT_PADDING_DP,
                                                PanelPreferences.MAX_APP_WIDGET_CONTENT_PADDING_DP
                                            )
                                            val nextOverride = if (
                                                snapped == PanelPreferences.DEFAULT_APP_WIDGET_CONTENT_PADDING_DP &&
                                                kotlin.math.abs(globalWidgetPaddingDp - PanelPreferences.DEFAULT_APP_WIDGET_CONTENT_PADDING_DP) < 0.05f
                                            ) {
                                                null
                                            } else {
                                                snapped
                                            }
                                            val updated = resolvedLargeStyle.copy(contentPaddingDp = nextOverride)
                                            onLargeStyleChange(updated.takeIf { !it.isDefault })
                                        },
                                        valueRange = PanelPreferences.MIN_APP_WIDGET_CONTENT_PADDING_DP..PanelPreferences.MAX_APP_WIDGET_CONTENT_PADDING_DP,
                                        colors = SliderDefaults.colors(
                                            thumbColor = MaterialTheme.colorScheme.primary,
                                            activeTrackColor = MaterialTheme.colorScheme.primary,
                                            inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.16f)
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("app_widget_content_padding_slider")
                                    )
                                }
                            }
                            LargeTileAppearanceSection(
                                resolved = resolvedLargeStyle,
                                onStyleChange = onLargeStyleChange
                            )
                        }

                        TileCustomizeTab.INSIDE -> {
                            PerTileInsideStyleSection(
                                tileId = tile.id,
                                currentInsideStyle = currentInsideStyle,
                                globalIconPosition = globalInsideIconPos,
                                globalIconBgEnabled = globalIconBgEnabled,
                                globalIconBgUseRounded = globalIconBgUseRounded,
                                globalIconBgCornerDp = globalIconBgCornerDp,
                                globalIconBgShapeId = globalIconBgShapeId,
                                globalIconBgStyle = globalIconBgStyle,
                                globalHideLabels = globalHideLabels,
                                globalLabelsInside = globalLabelsInside,
                                globalHideSubtitles = globalHideSubtitles,
                                globalSubtitlesInside = globalSubtitlesInside,
                                globalLabelPosition = globalInsideLabelPos,
                                globalIconSizeDp = globalInsideIconSizeDp,
                                globalLabelSizeSp = globalInsideLabelSizeSp,
                                globalIconOffsetPaddingDp = globalInsideIconOffsetPaddingDp,
                                globalLabelOffsetPaddingDp = globalInsideLabelOffsetPaddingDp,
                                allShapes = allShapes,
                                onInsideStyleChange = onInsideStyleChange
                            )
                        }
                    }

                    // Footer Actions (Unified Reset + Done)
                    val hasCustomBatteryCorner = isBatteryWidget &&
                        kotlin.math.abs(batteryInnerCornerDp - PanelPreferences.DEFAULT_BATTERY_COMPLICATION_CORNER_DP) > 0.05f
                    val hasAnyCustomXmlShape = !currentPerTileShapeId.isNullOrBlank() || !currentPerTileInactiveShapeId.isNullOrBlank()
                    val hasAnyOverride =
                        (isSquareAspect && !isBrightness2x2 && !isVolume2x2 && !isMedia2x2 && !isMedia4x2 && richCompKind == null && !isAppWidget && hasAnyCustomXmlShape) ||
                            ((isLargeTile || richCompKind != null || isAppWidget) && !resolvedLargeStyle.isDefault) ||
                            (currentCornerStyle != null && !currentCornerStyle.isDefault) ||
                            (currentInsideStyle != null && !currentInsideStyle.isDefault) ||
                            (isComplicationSlider && currentBrightnessSliderStyle != BrightnessTileSliderStyle.MATERIAL_3) ||
                            (isVolume2x2 && currentVolume2x2Variant != Volume2x2Variant.SLIDER_STEPPER) ||
                            (isMedia4x1 && !currentMedia4x1Config.isDefault) ||
                            hasCustomBatteryCorner

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (hasAnyOverride) {
                            OutlinedButton(
                                onClick = {
                                    if (isSquareAspect && !isBrightness2x2 && !isVolume2x2 && !isMedia2x2 && !isMedia4x2 && richCompKind == null && !isAppWidget) onSelectShape(null)
                                    if (isLargeTile || richCompKind != null || isAppWidget) onLargeStyleChange(null)
                                    onCornerStyleChange(null)
                                    onInsideStyleChange(null)
                                    if (isComplicationSlider) {
                                        onSelectBrightnessSliderStyle(BrightnessTileSliderStyle.MATERIAL_3)
                                    }
                                    if (isVolume2x2) {
                                        onSelectVolume2x2Variant(Volume2x2Variant.SLIDER_STEPPER)
                                    }
                                    if (isMedia4x1) {
                                        onMedia4x1ConfigChange(Media4x1Config())
                                    }
                                    if (isBatteryWidget) {
                                        PanelPreferences.setBatteryComplicationCornerDp(
                                            context,
                                            PanelPreferences.DEFAULT_BATTERY_COMPLICATION_CORNER_DP
                                        )
                                    }
                                },
                                shape = RoundedCornerShape(percent = 50),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("unified_tile_customize_reset_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Reset", fontSize = 12.5.sp)
                            }
                        }
                        Button(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(percent = 50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ExpressiveTheme.colors.buttonPrimary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("unified_tile_customize_done_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Done", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BrightnessSliderStyleSection(
    currentStyle: BrightnessTileSliderStyle,
    onSelectStyle: (BrightnessTileSliderStyle) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        val styles = BrightnessTileSliderStyle.entries
        styles.forEachIndexed { idx, style ->
            val isSelected = currentStyle == style
            val shape = when {
                isSelected -> RoundedCornerShape(16.dp)
                idx == 0 -> RoundedCornerShape(
                    topStart = 16.dp,
                    topEnd = 16.dp,
                    bottomStart = 4.dp,
                    bottomEnd = 4.dp
                )
                idx == styles.lastIndex -> RoundedCornerShape(
                    topStart = 4.dp,
                    topEnd = 4.dp,
                    bottomStart = 16.dp,
                    bottomEnd = 16.dp
                )
                else -> RoundedCornerShape(4.dp)
            }
            Surface(
                onClick = { onSelectStyle(style) },
                shape = shape,
                color = if (isSelected) {
                    ExpressiveTheme.colors.selectorSelected
                } else {
                    ExpressiveTheme.colors.nestedElementSurface
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .testTag("brightness_slider_style_item_${style.id}")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = style.label,
                            fontSize = 13.5.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
                        )
                        Text(
                            text = style.description,
                            fontSize = 11.5.sp,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Selected",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun PerTileXmlShapePickerSection(
    tileId: String,
    allShapes: List<QsShapeItem>,
    selectedShapeItem: QsShapeItem,
    currentPerTileShapeId: String?,
    globalShapeId: String,
    onSelectShape: (String?) -> Unit
) {
    PerTileXmlShapePickerSection(
        tileId = tileId,
        allShapes = allShapes,
        shapeTarget = PerTileShapeTarget.BOTH,
        onShapeTargetChange = {},
        selectedShapeItem = selectedShapeItem,
        currentPerTileActiveShapeId = currentPerTileShapeId,
        currentPerTileInactiveShapeId = currentPerTileShapeId,
        globalActiveShapeId = globalShapeId,
        globalInactiveShapeId = globalShapeId,
        onSelectShapeForTarget = { _, pickedId -> onSelectShape(pickedId) },
        showTargetSelector = false
    )
}

@Composable
internal fun PerTileXmlShapePickerSection(
    tileId: String,
    allShapes: List<QsShapeItem>,
    shapeTarget: PerTileShapeTarget,
    onShapeTargetChange: (PerTileShapeTarget) -> Unit,
    selectedShapeItem: QsShapeItem,
    currentPerTileActiveShapeId: String?,
    currentPerTileInactiveShapeId: String?,
    globalActiveShapeId: String,
    globalInactiveShapeId: String,
    onSelectShapeForTarget: (PerTileShapeTarget, String?) -> Unit,
    showTargetSelector: Boolean = true
) {
    val scheme = MaterialTheme.colorScheme
    val builtInShapes = remember(allShapes) { allShapes.filter { !it.isCustom } }
    val customShapes = remember(allShapes) { allShapes.filter { it.isCustom } }

    var activeTab by remember(tileId) {
        mutableStateOf(if (selectedShapeItem.isCustom && customShapes.isNotEmpty()) "custom" else "builtin")
    }
    val displayedShapes = if (activeTab == "custom") customShapes else builtInShapes

    val expandedSections = remember { mutableStateMapOf<String, Boolean>() }
    val isPickerExp = expandedSections.getOrDefault("per_tile_shape_picker", true)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(ExpressiveTheme.colors.nestedElementSurface)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .clickable { expandedSections["per_tile_shape_picker"] = !isPickerExp }
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f, fill = false)
            ) {
                Icon(
                    imageVector = Icons.Default.Widgets,
                    contentDescription = null,
                    tint = scheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "XML SHAPE PICKER",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.7.sp,
                    color = scheme.primary
                )
            }
            Icon(
                imageVector = if (isPickerExp) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                contentDescription = if (isPickerExp) "Collapse" else "Expand",
                tint = scheme.primary,
                modifier = Modifier.size(18.dp)
            )
        }

        AnimatedVisibility(visible = isPickerExp) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Expressive 3-way State Target Selector (Both / On / Off)
                if (showTargetSelector) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "APPLY SHAPE TO",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp,
                        color = scheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("per_tile_shape_target_selector"),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val targets = PerTileShapeTarget.entries
                        targets.forEachIndexed { idx, target ->
                            val isSelected = shapeTarget == target
                            val segShape = when {
                                isSelected -> RoundedCornerShape(percent = 50)
                                idx == 0 -> RoundedCornerShape(
                                    topStart = CornerSize(50),
                                    bottomStart = CornerSize(50),
                                    topEnd = CornerSize(4.dp),
                                    bottomEnd = CornerSize(4.dp)
                                )
                                idx == targets.lastIndex -> RoundedCornerShape(
                                    topStart = CornerSize(4.dp),
                                    bottomStart = CornerSize(4.dp),
                                    topEnd = CornerSize(50),
                                    bottomEnd = CornerSize(50)
                                )
                                else -> RoundedCornerShape(4.dp)
                            }
                            Surface(
                                onClick = { onShapeTargetChange(target) },
                                shape = segShape,
                                color = if (isSelected) {
                                    ExpressiveTheme.colors.selectorSelected
                                } else {
                                    ExpressiveTheme.colors.cardSurface
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 42.dp)
                                    .testTag("per_tile_shape_target_${target.id}")
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(6.dp)) {
                                    Text(
                                        text = target.label,
                                        fontSize = 12.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) scheme.onPrimary else scheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
                }

                // Segmented Category Selector (Built-In / Custom XML)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val tabs = listOf(
                        "builtin" to "Built-In (${builtInShapes.size})",
                        "custom" to "Custom XML (${customShapes.size})"
                    )
                    tabs.forEachIndexed { idx, (tabId, tabLabel) ->
                        val isSelected = activeTab == tabId
                        val segShape = when {
                            isSelected -> RoundedCornerShape(percent = 50)
                            idx == 0 -> RoundedCornerShape(
                                topStart = CornerSize(50),
                                bottomStart = CornerSize(50),
                                topEnd = CornerSize(4.dp),
                                bottomEnd = CornerSize(4.dp)
                            )
                            else -> RoundedCornerShape(
                                topStart = CornerSize(4.dp),
                                bottomStart = CornerSize(4.dp),
                                topEnd = CornerSize(50),
                                bottomEnd = CornerSize(50)
                            )
                        }
                        Surface(
                            onClick = { activeTab = tabId },
                            shape = segShape,
                            color = if (isSelected) {
                                ExpressiveTheme.colors.selectorSelected
                            } else {
                                ExpressiveTheme.colors.cardSurface
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 42.dp)
                                .testTag("per_tile_shape_tab_$tabId")
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(8.dp)) {
                                Text(
                                    text = tabLabel,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                if (displayedShapes.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(ExpressiveTheme.colors.cardSurface)
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No custom XML shapes imported yet. Import XML shapes in Tile Customization.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    val effectiveActiveId = currentPerTileActiveShapeId?.takeIf { it.isNotBlank() } ?: globalActiveShapeId
                    val effectiveInactiveId = currentPerTileInactiveShapeId?.takeIf { it.isNotBlank() } ?: globalInactiveShapeId
                    val shapeRows = remember(displayedShapes) { displayedShapes.chunked(3) }
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 240.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(shapeRows) { rowShapes ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowShapes.forEach { shapeItem ->
                                    val isChosen = when (shapeTarget) {
                                        PerTileShapeTarget.BOTH ->
                                            effectiveActiveId == shapeItem.id && effectiveInactiveId == shapeItem.id
                                        PerTileShapeTarget.ACTIVE ->
                                            effectiveActiveId == shapeItem.id
                                        PerTileShapeTarget.INACTIVE ->
                                            effectiveInactiveId == shapeItem.id
                                    }
                                    val isExplicitOverride = when (shapeTarget) {
                                        PerTileShapeTarget.BOTH ->
                                            currentPerTileActiveShapeId == shapeItem.id && currentPerTileInactiveShapeId == shapeItem.id
                                        PerTileShapeTarget.ACTIVE ->
                                            currentPerTileActiveShapeId == shapeItem.id
                                        PerTileShapeTarget.INACTIVE ->
                                            currentPerTileInactiveShapeId == shapeItem.id
                                    }
                                    ShapeGridOptionItem(
                                        shapeItem = shapeItem,
                                        isSelected = isChosen,
                                        isPerTileExplicit = isExplicitOverride,
                                        onClick = { onSelectShapeForTarget(shapeTarget, shapeItem.id) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                repeat(3 - rowShapes.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TileAccentColorPickerDialog(
    initialColor: Int,
    onColorPicked: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    var currentColor by remember(initialColor) { mutableIntStateOf(initialColor) }
    Popup(
        alignment = Alignment.Center,
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.56f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .padding(horizontal = 20.dp, vertical = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = ExpressiveTheme.colors.cardSurface,
                tonalElevation = 6.dp,
                shadowElevation = 18.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 396.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Palette,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Tile Accent Tint",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    TwoTabColorPicker(
                        selectedColor = currentColor,
                        onColorSelected = { currentColor = it },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("tile_accent_picker_cancel_btn")
                        ) {
                            Text("Cancel")
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                onColorPicked(currentColor)
                                onDismiss()
                            },
                            shape = RoundedCornerShape(percent = 50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ExpressiveTheme.colors.buttonPrimary
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("tile_accent_picker_confirm_btn")
                        ) {
                            Text("Apply")
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun LargeTileAppearanceSection(
    resolved: LargeTileCustomStyle,
    showOutlineAndGradientPresets: Boolean = true,
    showTopRimControl: Boolean = true,
    onStyleChange: (LargeTileCustomStyle?) -> Unit
) {
    var showCustomColorPicker by remember { mutableStateOf(false) }
    val expandedSections = remember { mutableStateMapOf<String, Boolean>() }
    fun isSecExp(key: String): Boolean = expandedSections.getOrDefault(key, true)
    fun toggleSec(key: String) { expandedSections[key] = !isSecExp(key) }

    val swatchOptions = remember {
        listOf(
            AccentSwatchOption("Theme", null),
            AccentSwatchOption("Ocean", Color(0xFF0EA5E9).toArgb()),
            AccentSwatchOption("Emerald", Color(0xFF10B981).toArgb()),
            AccentSwatchOption("Amber", Color(0xFFF59E0B).toArgb()),
            AccentSwatchOption("Coral", Color(0xFFEF4444).toArgb()),
            AccentSwatchOption("Violet", Color(0xFF8B5CF6).toArgb()),
            AccentSwatchOption("Rose", Color(0xFFEC4899).toArgb())
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Visual Preset Section
        val isPresetExp = isSecExp("visual_preset")
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(ExpressiveTheme.colors.nestedElementSurface.copy(alpha = 0.5f))
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { toggleSec("visual_preset") }
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    Icon(
                        imageVector = Icons.Default.Tune,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "VISUAL PRESET",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Icon(
                    imageVector = if (isPresetExp) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = if (isPresetExp) "Collapse" else "Expand",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }

            AnimatedVisibility(visible = isPresetExp) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    val visiblePresets = remember(showOutlineAndGradientPresets) {
                        if (showOutlineAndGradientPresets) {
                            LargeTileStylePreset.entries
                        } else {
                            LargeTileStylePreset.entries.filter {
                                it != LargeTileStylePreset.OUTLINE && it != LargeTileStylePreset.GRADIENT
                            }
                        }
                    }
                    val presetRows = remember(visiblePresets) { visiblePresets.chunked(2) }
                    presetRows.forEachIndexed { rowIdx, rowPresets ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            rowPresets.forEachIndexed { colIdx, preset ->
                                val isSelected = resolved.preset == preset
                                val topStart = if (rowIdx == 0 && colIdx == 0) 16.dp else 4.dp
                                val topEnd = if (rowIdx == 0 && colIdx == 1) 16.dp else 4.dp
                                val bottomStart = if (rowIdx == presetRows.lastIndex && colIdx == 0) 16.dp else 4.dp
                                val bottomEnd = if (rowIdx == presetRows.lastIndex && colIdx == 1) 16.dp else 4.dp
                                val cardShape = if (isSelected) {
                                    RoundedCornerShape(14.dp)
                                } else {
                                    RoundedCornerShape(topStart, topEnd, bottomEnd, bottomStart)
                                }
                                Surface(
                                    onClick = {
                                        val updated = resolved.copy(preset = preset)
                                        onStyleChange(updated.takeIf { !it.isDefault })
                                    },
                                    shape = cardShape,
                                    color = if (isSelected) {
                                        ExpressiveTheme.colors.selectorSelected
                                    } else {
                                        ExpressiveTheme.colors.nestedElementSurface
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("large_tile_preset_${preset.id}")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = preset.label,
                                            fontSize = 12.5.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) {
                                                MaterialTheme.colorScheme.onPrimary
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            },
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onPrimary,
                                                modifier = Modifier.size(15.dp)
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

        // Tile Accent Tint Section
        val isTintExp = isSecExp("accent_tint")
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(ExpressiveTheme.colors.nestedElementSurface.copy(alpha = 0.5f))
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { toggleSec("accent_tint") }
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    Icon(
                        imageVector = Icons.Default.Palette,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "TILE ACCENT TINT",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Icon(
                    imageVector = if (isTintExp) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = if (isTintExp) "Collapse" else "Expand",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }

            AnimatedVisibility(visible = isTintExp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    swatchOptions.forEachIndexed { idx, opt ->
                        val isChosen = resolved.customAccentArgb == opt.argb
                        val dotColor = opt.argb?.let { Color(it) } ?: MaterialTheme.colorScheme.primary
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isChosen) dotColor.copy(alpha = 0.22f)
                                    else Color.Transparent
                                )
                                .clickable {
                                    val updated = resolved.copy(customAccentArgb = opt.argb)
                                    onStyleChange(updated.takeIf { !it.isDefault })
                                }
                                .testTag("large_tile_accent_$idx"),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(dotColor)
                                    .border(
                                        width = if (isChosen) 2.dp else 1.dp,
                                        color = if (isChosen) MaterialTheme.colorScheme.onSurface else Color.White.copy(alpha = 0.35f),
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (opt.argb == null) {
                                    Text(
                                        text = "A",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                } else if (isChosen) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = opt.label,
                                        tint = if (dotColor.luminance() > 0.5f) Color.Black else Color.White,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                        }
                    }

                    val isCustomChosen = resolved.customAccentArgb != null &&
                        swatchOptions.none { it.argb == resolved.customAccentArgb }
                    val customDotColor = if (isCustomChosen) Color(resolved.customAccentArgb!!) else MaterialTheme.colorScheme.primary

                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(
                                if (isCustomChosen) customDotColor.copy(alpha = 0.22f)
                                else Color.Transparent
                            )
                            .clickable {
                                showCustomColorPicker = !showCustomColorPicker
                            }
                            .testTag("large_tile_accent_custom_color_picker"),
                        contentAlignment = Alignment.Center
                    ) {
                        val dotBgModifier = if (isCustomChosen) {
                            Modifier.background(customDotColor)
                        } else {
                            Modifier.background(
                                Brush.sweepGradient(
                                    listOf(
                                        Color(0xFFEF4444),
                                        Color(0xFFF59E0B),
                                        Color(0xFF10B981),
                                        Color(0xFF0EA5E9),
                                        Color(0xFF8B5CF6),
                                        Color(0xFFEC4899),
                                        Color(0xFFEF4444)
                                    )
                                )
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .then(dotBgModifier)
                                .border(
                                    width = if (isCustomChosen) 2.dp else 1.dp,
                                    color = if (isCustomChosen) MaterialTheme.colorScheme.onSurface else Color.White.copy(alpha = 0.35f),
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isCustomChosen) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Custom Accent",
                                    tint = if (customDotColor.luminance() > 0.5f) Color.Black else Color.White,
                                    modifier = Modifier.size(13.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Palette,
                                    contentDescription = "Pick Custom Color",
                                    tint = Color.White,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(visible = showCustomColorPicker) {
                val primaryArgb = MaterialTheme.colorScheme.primary.toArgb()
                var pendingColor by remember(showCustomColorPicker, resolved.customAccentArgb) {
                    mutableIntStateOf(resolved.customAccentArgb ?: primaryArgb)
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ExpressiveTheme.colors.cardSurface,
                    tonalElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Custom Accent Tint",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            IconButton(
                                onClick = { showCustomColorPicker = false },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("tile_accent_picker_close_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Close color picker",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        TwoTabColorPicker(
                            selectedColor = pendingColor,
                            onColorSelected = { pendingColor = it },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = { showCustomColorPicker = false },
                                shape = RoundedCornerShape(percent = 50),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("tile_accent_picker_cancel_btn")
                            ) {
                                Text("Cancel", fontSize = 12.5.sp)
                            }
                            Button(
                                onClick = {
                                    val updated = resolved.copy(customAccentArgb = pendingColor)
                                    onStyleChange(updated.takeIf { !it.isDefault })
                                    showCustomColorPicker = false
                                },
                                shape = RoundedCornerShape(percent = 50),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ExpressiveTheme.colors.buttonPrimary
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("tile_accent_picker_confirm_btn")
                            ) {
                                Text("Apply", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }

        // Top Rim Highlight Section
        if (showTopRimControl) {
            val isRimExp = isSecExp("top_rim")
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(ExpressiveTheme.colors.nestedElementSurface.copy(alpha = 0.5f))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { toggleSec("top_rim") }
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "TOP RIM HIGHLIGHT",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Icon(
                        imageVector = if (isRimExp) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = if (isRimExp) "Collapse" else "Expand",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }

                AnimatedVisibility(visible = isRimExp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val rimOptions = listOf(
                            Triple(null, "Auto", "auto"),
                            Triple(true, "On", "on"),
                            Triple(false, "Off", "off")
                        )
                        rimOptions.forEachIndexed { idx, (value, label, tagSuffix) ->
                            val isSelected = resolved.topRimOverride == value
                            val shape = when {
                                isSelected -> RoundedCornerShape(percent = 50)
                                idx == 0 -> RoundedCornerShape(
                                    topStart = CornerSize(50),
                                    bottomStart = CornerSize(50),
                                    topEnd = CornerSize(4.dp),
                                    bottomEnd = CornerSize(4.dp)
                                )
                                idx == rimOptions.lastIndex -> RoundedCornerShape(
                                    topStart = CornerSize(4.dp),
                                    bottomStart = CornerSize(4.dp),
                                    topEnd = CornerSize(50),
                                    bottomEnd = CornerSize(50)
                                )
                                else -> RoundedCornerShape(4.dp)
                            }
                            Surface(
                                onClick = {
                                    val updated = resolved.copy(topRimOverride = value)
                                    onStyleChange(updated.takeIf { !it.isDefault })
                                },
                                shape = shape,
                                color = if (isSelected) {
                                    ExpressiveTheme.colors.selectorSelected
                                } else {
                                    ExpressiveTheme.colors.nestedElementSurface
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 42.dp)
                                    .testTag("large_tile_rim_$tagSuffix")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = label,
                                        fontSize = 12.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.onPrimary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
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

@Composable
private fun ShapeGridOptionItem(
    shapeItem: QsShapeItem,
    isSelected: Boolean,
    isPerTileExplicit: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor by animateColorAsState(
        targetValue = if (isSelected) {
            ExpressiveTheme.colors.selectorSelected
        } else {
            ExpressiveTheme.colors.nestedElementSurface
        },
        label = "per_tile_shape_bg_${shapeItem.id}"
    )
    val composeShape = remember(shapeItem.id) { QsShapeManager.getComposeShape(shapeItem.id) }
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = bgColor,
        modifier = modifier
            .heightIn(min = 84.dp)
            .testTag("per_tile_shape_item_${shapeItem.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(composeShape)
                    .background(
                        if (isSelected) MaterialTheme.colorScheme.onPrimary
                        else MaterialTheme.colorScheme.primaryContainer
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (shapeItem.drawableRes != null) {
                    Icon(
                        painter = painterResource(id = shapeItem.drawableRes),
                        contentDescription = shapeItem.label,
                        tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(22.dp)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(composeShape)
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onPrimaryContainer
                            )
                    )
                }
            }
            Text(
                text = if (isPerTileExplicit) "${shapeItem.label} ✓" else shapeItem.label,
                fontSize = 11.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

/**
 * Reusable per-tile rounded-shape toggle + Active / Inactive corner radius sliders.
 */
@Composable
fun PerTileCornerControlsSection(
    isSquareAspect: Boolean,
    currentCornerStyle: TileCornerStyle?,
    globalReplaceXmlWithRounded: Boolean,
    globalActiveCornerDp: Float,
    globalInactiveCornerDp: Float,
    onCornerStyleChange: (TileCornerStyle?) -> Unit,
    tagPrefix: String
) {
    val scheme = MaterialTheme.colorScheme
    val activeCornerDp = resolveEffectiveTileCornerDp(
        isActive = true,
        perTileCornerStyle = currentCornerStyle,
        globalActiveCornerDp = globalActiveCornerDp,
        globalInactiveCornerDp = globalInactiveCornerDp
    )
    val inactiveCornerDp = resolveEffectiveTileCornerDp(
        isActive = false,
        perTileCornerStyle = currentCornerStyle,
        globalActiveCornerDp = globalActiveCornerDp,
        globalInactiveCornerDp = globalInactiveCornerDp
    )
    val resolvedReplaceRounded = resolveTileUsesRoundedShape(
        allowCustomShapeByAspect = isSquareAspect,
        globalReplaceXmlWithRounded = globalReplaceXmlWithRounded,
        perTileReplaceXmlWithRounded = currentCornerStyle?.replaceXmlWithRounded
    )
    val baseStyle = currentCornerStyle ?: TileCornerStyle(
        activeCornerDp = globalActiveCornerDp,
        inactiveCornerDp = globalInactiveCornerDp,
        replaceXmlWithRounded = null
    )

    val expandedSections = remember { mutableStateMapOf<String, Boolean>() }
    val isCornerExp = expandedSections.getOrDefault("per_tile_corner", true)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(ExpressiveTheme.colors.nestedElementSurface)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .clickable { expandedSections["per_tile_corner"] = !isCornerExp }
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f, fill = false)
            ) {
                Icon(
                    imageVector = Icons.Default.BorderOuter,
                    contentDescription = null,
                    tint = scheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "ROUNDED SHAPE & CORNERS",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.7.sp,
                    color = scheme.primary
                )
            }
            Icon(
                imageVector = if (isCornerExp) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                contentDescription = if (isCornerExp) "Collapse" else "Expand",
                tint = scheme.primary,
                modifier = Modifier.size(18.dp)
            )
        }

        AnimatedVisibility(visible = isCornerExp) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (isSquareAspect) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                    Text(
                        text = "Rounded Shape (Replace XML)",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (globalReplaceXmlWithRounded && currentCornerStyle?.replaceXmlWithRounded == null) {
                            "Following global rounded mode"
                        } else {
                            "Use adjustable rounded corners instead of XML"
                        },
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = resolvedReplaceRounded,
                    onCheckedChange = { checked ->
                        val nextOverride: Boolean? = if (checked == globalReplaceXmlWithRounded) null else checked
                        val updated = baseStyle.copy(replaceXmlWithRounded = nextOverride)
                        onCornerStyleChange(updated.takeIf { !it.isDefault })
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                        checkedTrackColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier.testTag("${tagPrefix}_rounded_toggle")
                )
            }
        }

        // Active Corner Radius Slider
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Active Corner Radius",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${activeCornerDp.roundToInt()} dp",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Slider(
                value = activeCornerDp,
                onValueChange = { nextVal ->
                    val updated = baseStyle.copy(activeCornerDp = nextVal.roundToInt().toFloat().coerceIn(0f, 48f))
                    onCornerStyleChange(updated.takeIf { !it.isDefault })
                },
                valueRange = 0f..48f,
                colors = SliderDefaults.colors(
                    thumbColor = MaterialTheme.colorScheme.primary,
                    activeTrackColor = MaterialTheme.colorScheme.primary,
                    inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.16f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("${tagPrefix}_active_corner_slider")
            )
        }

        // Inactive Corner Radius Slider
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Inactive Corner Radius",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${inactiveCornerDp.roundToInt()} dp",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Slider(
                value = inactiveCornerDp,
                onValueChange = { nextVal ->
                    val updated = baseStyle.copy(inactiveCornerDp = nextVal.roundToInt().toFloat().coerceIn(0f, 48f))
                    onCornerStyleChange(updated.takeIf { !it.isDefault })
                },
                valueRange = 0f..48f,
                colors = SliderDefaults.colors(
                    thumbColor = MaterialTheme.colorScheme.primary,
                    activeTrackColor = MaterialTheme.colorScheme.primary,
                    inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.16f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("${tagPrefix}_inactive_corner_slider")
            )
        }
            }
        }
    }
}

@Composable
private fun BatteryInnerCornerControlsSection(
    cornerDp: Float,
    onCornerDpChange: (Float) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(ExpressiveTheme.colors.nestedElementSurface)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                Text(
                    text = "Battery Icon Corners",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Adjust corner roundness of the inner battery",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = "${cornerDp.roundToInt()} dp",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Slider(
            value = cornerDp.coerceIn(0f, 20f),
            onValueChange = { nextVal ->
                onCornerDpChange(nextVal.roundToInt().toFloat().coerceIn(0f, 20f))
            },
            valueRange = 0f..20f,
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.16f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("battery_inner_corner_slider")
        )
    }
}

@Composable
private fun Volume2x2VariantSection(
    currentVariant: Volume2x2Variant,
    onSelectVariant: (Volume2x2Variant) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("volume_2x2_variant_section"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "2×2 VOLUME LAYOUT VARIANT",
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.7.sp,
            color = scheme.onSurfaceVariant
        )
        Volume2x2Variant.entries.forEachIndexed { idx, variant ->
            val selected = variant == currentVariant
            val bg by animateColorAsState(
                targetValue = if (selected) scheme.primary.copy(alpha = 0.16f) else ExpressiveTheme.colors.nestedElementSurface,
                label = "vol2x2VariantBg_${variant.id}"
            )
            val borderColor by animateColorAsState(
                targetValue = if (selected) scheme.primary else Color.Transparent,
                label = "vol2x2VariantBorder_${variant.id}"
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(bg)
                    .border(
                        width = if (selected) 1.5.dp else 1.dp,
                        color = borderColor,
                        shape = RoundedCornerShape(14.dp)
                    )
                    .clickable { onSelectVariant(variant) }
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .testTag("volume_2x2_variant_${variant.id}"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Variant ${idx + 1} • ${variant.label}",
                        fontSize = 13.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                        color = if (selected) scheme.primary else scheme.onSurface
                    )
                    Text(
                        text = variant.description,
                        fontSize = 11.sp,
                        color = scheme.onSurfaceVariant
                    )
                }
                if (selected) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(scheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Selected",
                            tint = scheme.onPrimary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Media4x1SettingsSection(
    config: Media4x1Config,
    onConfigChange: (Media4x1Config) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(ExpressiveTheme.colors.nestedElementSurface)
            .padding(12.dp)
            .testTag("media_4x1_settings_section"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "4×1 MEDIA STRIP OPTIONS",
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.7.sp,
            color = scheme.onSurfaceVariant
        )

        // Hide Artwork toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                Text(
                    text = "Hide Artwork",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.onSurface
                )
                Text(
                    text = "Remove album artwork from the left side",
                    fontSize = 11.sp,
                    color = scheme.onSurfaceVariant
                )
            }
            Switch(
                checked = config.hideArtwork,
                onCheckedChange = { checked ->
                    onConfigChange(config.copy(hideArtwork = checked))
                },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = scheme.onPrimary,
                    checkedTrackColor = scheme.primary
                ),
                modifier = Modifier.testTag("media_4x1_hide_artwork_toggle")
            )
        }

        Text(
            text = "BUTTON TOGGLES",
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.6.sp,
            color = scheme.onSurfaceVariant
        )

        // Previous button toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                Text(
                    text = "Previous Button",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.onSurface
                )
                Text(
                    text = "Show previous track button on the right",
                    fontSize = 11.sp,
                    color = scheme.onSurfaceVariant
                )
            }
            Switch(
                checked = config.showPrevButton,
                onCheckedChange = { checked ->
                    onConfigChange(config.copy(showPrevButton = checked))
                },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = scheme.onPrimary,
                    checkedTrackColor = scheme.primary
                ),
                modifier = Modifier.testTag("media_4x1_show_prev_toggle")
            )
        }

        // Play / Pause button toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                Text(
                    text = "Play / Pause Button",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.onSurface
                )
                Text(
                    text = "Show play/pause control on the right",
                    fontSize = 11.sp,
                    color = scheme.onSurfaceVariant
                )
            }
            Switch(
                checked = config.showPlayPauseButton,
                onCheckedChange = { checked ->
                    onConfigChange(config.copy(showPlayPauseButton = checked))
                },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = scheme.onPrimary,
                    checkedTrackColor = scheme.primary
                ),
                modifier = Modifier.testTag("media_4x1_show_play_pause_toggle")
            )
        }

        // Next button toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                Text(
                    text = "Next Button",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.onSurface
                )
                Text(
                    text = "Show next track button on the right",
                    fontSize = 11.sp,
                    color = scheme.onSurfaceVariant
                )
            }
            Switch(
                checked = config.showNextButton,
                onCheckedChange = { checked ->
                    onConfigChange(config.copy(showNextButton = checked))
                },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = scheme.onPrimary,
                    checkedTrackColor = scheme.primary
                ),
                modifier = Modifier.testTag("media_4x1_show_next_toggle")
            )
        }
    }
}


